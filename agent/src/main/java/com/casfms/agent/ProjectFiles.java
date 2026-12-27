package com.casfms.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.casfms.agent.Coverage.ClassCoverage;

/**
 * Repodaki dosyalara tek erişim noktası. Gemini'ye gidecek içerik yalnızca {@link #readForPrompt} ile okunur;
 * o da sadece uygulamanın Java kaynaklarına ve unit testlerine izin verir.
 */
public final class ProjectFiles {

    private static final Pattern PROMPT_FILES = Pattern.compile(
        "backend/src/main/java/com/casfms/.+\\.java|backend/src/test/java/com/casfms/.+Test\\.java");

    private final Path root;
    private volatile Target pending;

    public ProjectFiles(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    /** Üretilecek testin adı ve yeri. Paket: com.casfms.service → com.casfms.aigen.service */
    public record Target(String packageName, String className) {

        public static Target of(ClassCoverage target) {
            return new Target(target.packageName().replaceFirst("^com\\.casfms", "com.casfms.aigen"),
                target.simpleName() + "AiGenTest");
        }

        public String fullName() {
            return packageName + "." + className;
        }

        public String path() {
            return "backend/src/test/java/" + fullName().replace('.', '/') + ".java";
        }
    }

    /** Çalışma klasöründen yukarı doğru repo kökünü arar. */
    public static Optional<Path> findRoot(Path start) {
        for (Path dir = start.toAbsolutePath().normalize(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve("backend/pom.xml")) && Files.isDirectory(dir.resolve("agent"))) {
                return Optional.of(dir);
            }
        }
        return Optional.empty();
    }

    public Path root() {
        return root;
    }

    public Path backend() {
        return root.resolve("backend");
    }

    public Path jacocoXml() {
        return backend().resolve("target/site/jacoco-merged/jacoco.xml");
    }

    public Path reports() {
        return root.resolve("agent/reports");
    }

    public static String sourcePath(ClassCoverage target) {
        return "backend/src/main/java/" + target.fullName().replace('.', '/') + ".java";
    }

    public static String existingTestPath(ClassCoverage target) {
        return "backend/src/test/java/" + target.fullName().replace('.', '/') + "Test.java";
    }

    public boolean exists(String relativePath) {
        return Files.isRegularFile(root.resolve(relativePath));
    }

    /** @throws IllegalArgumentException izin listesinde olmayan her dosya için (SQL, yml, .env ...) */
    public String readForPrompt(String relativePath) throws IOException {
        Path file = root.resolve(relativePath).normalize();
        String normalized = file.startsWith(root) ? root.relativize(file).toString().replace('\\', '/') : "";
        if (!PROMPT_FILES.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Bu dosya LLM'e gönderilemez: " + relativePath);
        }
        return Files.readString(file);
    }

    /** Testsiz gereksinim sayısı; dosya yoksa veya satır bulunamazsa null. */
    public Integer untestedRequirements() throws IOException {
        Path matrix = root.resolve("docs/izlenebilirlik.md");
        if (!Files.isRegularFile(matrix)) {
            return null;
        }
        var row = Pattern.compile("\\|\\s*Testsiz REQ\\s*\\|\\s*(\\d+)\\s*\\|").matcher(Files.readString(matrix));
        return row.find() ? Integer.valueOf(row.group(1)) : null;
    }

    /** Test paketinden erişilemeyen veya testi zaten üretilmiş sınıf hedef olamaz. */
    public Optional<String> obstacle(ClassCoverage target) {
        String source = sourcePath(target);
        if (!exists(source)) {
            return Optional.of("kaynak dosyası bulunamadı");
        }
        try {
            Pattern publicType = Pattern.compile("(?m)^public\\s+([\\w-]+\\s+)*(class|record|enum|interface)\\s+"
                + Pattern.quote(target.simpleName()) + "\\b");
            if (!publicType.matcher(readForPrompt(source)).find()) {
                return Optional.of("sınıf public değil, aigen paketinden erişilemez");
            }
        } catch (IOException ex) {
            return Optional.of("kaynak dosyası okunamadı");
        }
        Target test = Target.of(target);
        return exists(test.path())
            ? Optional.of(test.className() + " zaten var (yeniden üretmek için dosyayı silin)")
            : Optional.empty();
    }

    /**
     * Sınıf için daha önce üretilen test reddedildiyse (veya OLASI HATA ise) atlama nedeni. Kayıt, rejected/ altındaki
     * "Sınıf + AiGenTest-zaman.java" dosyasıdır; "-ayrilan" (sınıf eklendi) ve "-yarim" (karar verilmedi) ret sayılmaz.
     */
    public Optional<String> previousRejection(ClassCoverage target) {
        Path folder = reports().resolve("rejected");
        if (!Files.isDirectory(folder)) {
            return Optional.empty();
        }
        Pattern record = Pattern.compile(Pattern.quote(Target.of(target).className()) + "-\\d{8}-\\d{4,6}\\.java");
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                .filter(name -> record.matcher(name).matches())
                .max(Comparator.naturalOrder())
                .map(name -> "önceki ret nedeniyle atlandı: rejected/" + name + " (yeniden denemek için --retry-rejected)");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Denenecek testi yazar. {@link #keepTest} çağrılana kadar geçicidir. */
    public void writeTest(Target test, String code) throws IOException {
        Path file = root.resolve(test.path());
        Files.createDirectories(file.getParent());
        pending = test;
        Files.writeString(file, code);
    }

    public void keepTest() {
        pending = null;
    }

    /**
     * Kabul edilmemiş testi siler. Derlenmiş .class dosyaları da silinir; kalsalardı kaynağı olmayan test
     * sonraki "mvnw verify" sırasında yine çalışırdı.
     */
    public void discardPendingTest() throws IOException {
        Target test = pending;
        if (test == null) {
            return;
        }
        Files.deleteIfExists(root.resolve(test.path()));
        Path classes = backend().resolve("target/test-classes").resolve(test.packageName().replace('.', '/'));
        if (Files.isDirectory(classes)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(classes, test.className() + "{,$*}.class")) {
                for (Path file : files) {
                    Files.delete(file);
                }
            }
        }
        pending = null;
    }

    /** Reddedilen kodu inceleme için saklar, repo köküne göre yolunu döndürür. */
    public String saveRejected(Target test, String code, String timestamp) throws IOException {
        Path file = reports().resolve("rejected").resolve(test.className() + "-" + timestamp + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, code);
        return root.relativize(file).toString().replace('\\', '/');
    }
}
