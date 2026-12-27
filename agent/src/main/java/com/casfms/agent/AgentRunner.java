package com.casfms.agent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.PromptBuilder.Prompt;
import com.casfms.agent.TargetSelector.Selection;
import com.casfms.agent.TargetSelector.Skipped;

/**
 * AI Agent: JaCoCo raporundan kapsanmamış kodu bulur, testini Gemini'ye yazdırır, dener ve sonucu raporlar.
 *
 * <pre>java -jar agent.jar [--max-targets N] [--retry-rejected] [--dry-run | --ping]</pre>
 *
 * Çıkış kodu (pipeline buna göre karar verir):
 * 0 tamamlandı,
 * 1 hata: eksik girdi, geçersiz anahtar veya model, sondaki "mvnw verify" kaldı, --ping başarısız, beklenmeyen hata,
 * 2 Gemini'ye ulaşılamadı (kota, sunucu hatası, zaman aşımı); o ana kadar eklenen testler geçerlidir.
 */
public final class AgentRunner {

    static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    static final String DEFAULT_FALLBACK_MODEL = "gemini-3.1-flash-lite";
    static final int DEFAULT_MAX_TARGETS = 3;
    static final int EXIT_OK = 0;
    static final int EXIT_ERROR = 1;
    static final int EXIT_LLM_UNREACHABLE = 2;
    private static final Consumer<String> PROGRESS = message -> System.out.println("  " + message);

    private AgentRunner() {
    }

    /** Kullanıcının düzeltebileceği başlatma hatası; stack trace olmadan yazılır. */
    static class UsageException extends Exception {
        UsageException(String message) {
            super(message);
        }
    }

    record Options(int maxTargets, boolean dryRun, boolean ping, boolean retryRejected) {

        static Options parse(String... args) throws UsageException {
            int maxTargets = DEFAULT_MAX_TARGETS;
            boolean dryRun = false;
            boolean ping = false;
            boolean retryRejected = false;
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--dry-run" -> dryRun = true;
                    case "--ping" -> ping = true;
                    case "--retry-rejected" -> retryRejected = true;
                    case "--max-targets" -> {
                        String value = ++i < args.length ? args[i] : "";
                        if (!value.matches("[1-9]\\d{0,2}")) {
                            throw new UsageException("--max-targets için 1 veya daha büyük bir sayı verin");
                        }
                        maxTargets = Integer.parseInt(value);
                    }
                    default -> throw new UsageException("Bilinmeyen seçenek: " + args[i]
                        + "\nKullanım: java -jar agent.jar [--max-targets N] [--retry-rejected] [--dry-run | --ping]");
                }
            }
            if (dryRun && ping) {
                throw new UsageException("--dry-run ve --ping birlikte kullanılamaz");
            }
            return new Options(maxTargets, dryRun, ping, retryRejected);
        }
    }

    public static void main(String[] args) throws Exception {
        int exitCode;
        try {
            Options options = Options.parse(args);
            if (options.ping()) {
                // Tekrar denenmez: bağlantı sorunu hemen görünsün
                exitCode = ping(createClient(System.getenv(), model(System.getenv()), List.of()), model(System.getenv()));
            } else {
                Path root = ProjectFiles.findRoot(Path.of(""))
                    .orElseThrow(() -> new UsageException("Repo kökü bulunamadı; komutu proje klasöründe çalıştırın"));
                exitCode = run(options, new ProjectFiles(root), System.getenv());
            }
        } catch (UsageException ex) {
            System.err.println(ex.getMessage());
            exitCode = EXIT_ERROR;
        }
        System.exit(exitCode);
    }

    /** Bağlantı ve anahtar denemesi: tek cümlelik istek gönderir; proje dosyası okumaz, rapor yazmaz. */
    static int ping(LlmClient llm, String model) throws InterruptedException {
        System.out.println("Gemini bağlantısı deneniyor (model: " + model + ")");
        long start = System.nanoTime();
        try {
            String reply = llm.generate("Kısa ve Türkçe yanıt ver.",
                List.of(new LlmClient.Message(false, "Bağlantı denemesi: tek cümleyle merhaba de.")));
            System.out.printf("Cevap: %s%nSüre: %.1f sn%n", reply.strip(), (System.nanoTime() - start) / 1e9);
            return EXIT_OK;
        } catch (LlmClient.LlmException ex) {
            System.out.printf("BAŞARISIZ: %s%nSüre: %.1f sn%n", ex.getMessage(), (System.nanoTime() - start) / 1e9);
            return EXIT_ERROR;
        }
    }

    static Duration timeout(Map<String, String> env) throws UsageException {
        String value = valueOr(env.get("GEMINI_TIMEOUT_SECONDS"), String.valueOf(GeminiClient.TIMEOUT.toSeconds()));
        if (!value.matches("[1-9]\\d{0,3}")) {
            throw new UsageException("GEMINI_TIMEOUT_SECONDS 1 ile 9999 arasında bir tam sayı olmalı");
        }
        return Duration.ofSeconds(Integer.parseInt(value));
    }

    private static String model(Map<String, String> env) {
        return valueOr(env.get("GEMINI_MODEL"), DEFAULT_MODEL);
    }

    private static FallbackClient createClientWithFallback(Map<String, String> env) throws UsageException {
        String fallback = valueOr(env.get("GEMINI_FALLBACK_MODEL"), DEFAULT_FALLBACK_MODEL);
        return new FallbackClient(createClient(env, model(env), GeminiClient.BACKOFF), model(env),
            createClient(env, fallback, GeminiClient.BACKOFF), fallback, PROGRESS);
    }

    private static LlmClient createClient(Map<String, String> env, String model, List<Duration> backoff)
            throws UsageException {
        String apiKey = valueOr(env.get("GEMINI_API_KEY"), "");
        if (apiKey.isEmpty()) {
            throw new UsageException("GEMINI_API_KEY ortam değişkeni tanımlı değil (anahtarsız deneme: --dry-run)");
        }
        try {
            return new GeminiClient(GeminiClient.GOOGLE, apiKey, model, timeout(env), backoff, PROGRESS);
        } catch (IllegalArgumentException ex) {
            throw new UsageException(ex.getMessage());
        }
    }

    static int run(Options options, ProjectFiles files, Map<String, String> env)
            throws IOException, InterruptedException, UsageException {
        if (!Files.isRegularFile(files.jacocoXml())) {
            throw new UsageException("Kapsam raporu yok, önce mvnw verify çalıştırın (backend klasöründe): "
                + files.jacocoXml());
        }
        Coverage before = readCoverage(files);
        Integer untested = files.untestedRequirements();
        Selection selection = TargetSelector.select(before, options.maxTargets(),
            target -> files.obstacle(target)
                .or(() -> options.retryRejected() ? Optional.empty() : files.previousRejection(target)));
        printAnalysis(before, untested, selection);

        if (options.dryRun()) {
            writePrompts(files, selection.targets());
            return EXIT_OK;
        }

        FallbackClient llm = createClientWithFallback(env);
        return generateAndReport(files, llm, new MavenRunner(files), llm::usedModels, before, untested, selection);
    }

    /** @param model kullanılan modelin adı; yedeğe geçilip geçilmediği üretimden sonra belli olur */
    static int generateAndReport(ProjectFiles files, LlmClient llm, TestRunner runner, Supplier<String> model,
                                 Coverage before, Integer untested, Selection selection) throws IOException, InterruptedException {
        LocalDateTime now = LocalDateTime.now();
        Thread cleanup = new Thread(() -> discardQuietly(files)); // Ctrl+C: yarım kalan test kod tabanında kalmasın
        Runtime.getRuntime().addShutdownHook(cleanup);

        TestGenerator generator = new TestGenerator(files, llm, runner,
            now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")), PROGRESS);
        List<TargetResult> results = new ArrayList<>();
        List<Skipped> skipped = new ArrayList<>(selection.skipped());
        TargetResult.Outcome stopped = null;
        for (ClassCoverage target : selection.targets()) {
            if (stopped != null) {
                skipped.add(new Skipped(target.fullName(), "önceki hedefte Gemini yanıt vermediği için denenmedi"));
                continue;
            }
            System.out.println("\n" + target.fullName() + ":");
            TargetResult result = generator.generate(target);
            results.add(result);
            System.out.println("  Sonuç: " + result.outcome().label
                + (result.reason().isEmpty() ? "" : " (" + result.reason() + ")")
                + (result.separated().isEmpty() ? "" : ", " + result.testCount() + " metot eklendi, "
                    + result.separated().size() + " metot ayrıldı: " + String.join(", ", result.separated())));
            if (result.outcome().stopsRun()) {
                stopped = result.outcome();
            }
        }

        TestRunner.VerifyResult verify = null;
        Coverage after = before; // test eklenmediyse kod aynı, kapsam da aynı
        if (results.stream().anyMatch(result -> result.outcome() == TargetResult.Outcome.ADDED)) {
            System.out.println("\nTüm testler ve kalite kapısı çalıştırılıyor (mvnw verify, birkaç dakika sürer)...");
            verify = runner.verify();
            after = verify.coverageMeasured() ? readCoverage(files) : null;
        }
        RunReport report = new RunReport(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), model.get(), untested,
            skipped, results, verify, before, after);
        new ReportWriter(files.reports()).write(report);
        Runtime.getRuntime().removeShutdownHook(cleanup);

        System.out.println(verify == null ? "\ntest eklenmedi, verify atlandı"
            : "mvnw verify: " + (verify.passed() ? "geçti" : "KALDI\n" + verify.details()));
        System.out.println("Eklenen test: " + report.addedTests() + " (" + report.addedClasses() + " sınıf)");
        System.out.println("Rapor: " + files.reports().resolve("agent-report.md"));
        if (stopped == TargetResult.Outcome.REFUSED || (verify != null && !verify.passed())) {
            return EXIT_ERROR;
        }
        return stopped == TargetResult.Outcome.UNREACHABLE ? EXIT_LLM_UNREACHABLE : EXIT_OK;
    }

    private static Coverage readCoverage(ProjectFiles files) throws IOException {
        try (InputStream xml = Files.newInputStream(files.jacocoXml())) {
            return JacocoXmlParser.parse(xml);
        }
    }

    private static void printAnalysis(Coverage coverage, Integer untested, Selection selection) {
        System.out.println("Genel kapsam: satır " + ReportWriter.percent(coverage.total().linePercent())
            + ", dal " + ReportWriter.percent(coverage.total().branchPercent()));
        System.out.println("Testsiz gereksinim: " + (untested == null ? "okunamadı" : untested));
        System.out.println("\nPaketler (kaçırılan satır / dal):");
        coverage.packages().forEach((name, counts) ->
            System.out.printf("  %-28s %3d / %3d%n", name, counts.missedLines(), counts.missedBranches()));
        System.out.println("\nHedefler:");
        selection.targets().forEach(target -> System.out.print("  " + target.fullName() + "\n"
            + PromptBuilder.describeGaps(target).indent(4)));
        if (selection.targets().isEmpty()) {
            System.out.println("  Uygun hedef yok.");
        }
        selection.skipped().forEach(s -> System.out.println("  Atlandı: " + s.className() + " (" + s.reason() + ")"));
    }

    private static void writePrompts(ProjectFiles files, List<ClassCoverage> targets) throws IOException {
        Path folder = files.reports().resolve("dry-run");
        Files.createDirectories(folder);
        try (DirectoryStream<Path> old = Files.newDirectoryStream(folder, "*.md")) {
            for (Path file : old) {
                Files.delete(file);
            }
        }
        System.out.println("\nDeneme kipi: Gemini çağrılmadı. İstemler:");
        int number = 1;
        for (ClassCoverage target : targets) {
            Prompt prompt = new PromptBuilder(files).build(target);
            Path file = folder.resolve(number++ + "-" + target.simpleName() + ".md");
            ReportWriter.writePrompt(file, prompt);
            System.out.println("  " + file);
        }
    }

    private static String valueOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    private static void discardQuietly(ProjectFiles files) {
        try {
            files.discardPendingTest();
        } catch (IOException ex) {
            System.err.println("Yarım kalan test silinemedi: " + ex.getMessage());
        }
    }
}
