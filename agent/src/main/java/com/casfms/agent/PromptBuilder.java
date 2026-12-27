package com.casfms.agent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.ProjectFiles.Target;

/** Gemini'ye gidecek metinleri oluşturur: kurallar, hedef sınıf, kullandığı tiplerin imzaları,
 * kapsanmamış satır/dal listesi, varsa mevcut test. */
public final class PromptBuilder {

    private final ProjectFiles files;

    public PromptBuilder(ProjectFiles files) {
        this.files = files;
    }

    /** İsteğe konan dosya (veya hata çıktısı), gönderilen hâlinin bayt boyutu ve gizlenen değer sayısı; rapora yazılır. */
    public record SentItem(String name, int bytes, int redacted) {

        static SentItem of(String name, String content, int redacted) {
            return new SentItem(name, content.getBytes(StandardCharsets.UTF_8).length, redacted);
        }
    }

    public record Prompt(String system, String user, List<SentItem> sent) {
    }

    public Prompt build(ClassCoverage target) throws IOException {
        Target test = Target.of(target);
        List<SentItem> sent = new ArrayList<>();
        String sourcePath = ProjectFiles.sourcePath(target);
        String source = readRedacted(sourcePath, sent);

        StringBuilder user = new StringBuilder()
            .append("Hedef sınıf: ").append(target.fullName()).append('\n')
            .append("Yazılacak test: ").append(test.fullName()).append("\n\n")
            .append("## Kapsanmamış satırlar ve dallar\n").append(describeGaps(target)).append('\n')
            .append("## Hedef sınıfın kaynak kodu (baştaki sayılar satır numarasıdır)\n```java\n")
            .append(withLineNumbers(source)).append("```\n");

        String signatures = signatures(target, sent);
        if (!signatures.isEmpty()) {
            user.append("\n## Hedef sınıfın kullandığı proje tipleri (yalnızca imzalar, gövdeler gönderilmedi)\n```java\n")
                .append(signatures).append("```\n");
        }

        String testPath = ProjectFiles.existingTestPath(target);
        if (files.exists(testPath)) {
            String existing = readRedacted(testPath, sent);
            user.append("\n## Bu sınıfın mevcut testi (yalnızca stil örneği)\n")
                .append("Buradaki senaryoları tekrarlama; bu dosyayı ve yardımcılarını import etme.\n```java\n")
                .append(existing.strip()).append("\n```\n");
        }
        user.append("\nYukarıdaki kapsanmamış satırları ve dalları çalıştıran ").append(test.className())
            .append(" sınıfını yaz.\n");
        return new Prompt(rules(test), user.toString(), sent);
    }

    /** Hedefin kullandığı DTO, entity, repository, record, enum ve exception'ların imzaları; her tip raporda ayrı satırdır. */
    private String signatures(ClassCoverage target, List<SentItem> sent) throws IOException {
        StringBuilder text = new StringBuilder();
        Set<String> added = new HashSet<>(); // bir tip hem kendisi hem iç tipiyle kullanılmış olabilir
        for (SignatureExtractor.Reference type : SignatureExtractor.references(
                files.readForPrompt(ProjectFiles.sourcePath(target)))) {
            if (!files.exists(type.path())) {
                continue; // java.lang.String gibi aynı pakette aranan ama projede olmayan ad
            }
            Optional<SignatureExtractor.Signature> signature = SignatureExtractor.signature(files.readForPrompt(type.path()), type);
            if (signature.isPresent() && added.add(signature.get().name())) {
                SecretRedactor.Redacted content = SecretRedactor.redact(signature.get().text());
                sent.add(SentItem.of(signature.get().name() + " (yalnızca imza)", content.text(), content.count()));
                text.append(text.isEmpty() ? "" : "\n").append(content.text());
            }
        }
        return text.toString();
    }

    /** Dosyaların tamamı isteme yalnızca buradan girer: gizli değerler çıkarılmış hâlleriyle. */
    private String readRedacted(String path, List<SentItem> sent) throws IOException {
        SecretRedactor.Redacted content = SecretRedactor.redact(files.readForPrompt(path));
        sent.add(SentItem.of(path, content.text(), content.count()));
        return content.text();
    }

    static String rules(Target test) {
        return """
            Sen deneyimli bir Java test mühendisisin. Java 21 ve Spring Boot 3.5 kullanan bir projede, verilen sınıfın \
            JaCoCo'ya göre kapsanmamış satır ve dalları için unit test yazarsın.

            Kurallar:
            1. JUnit 5 ve Mockito kullan (AssertJ de var). Başka kütüphane yok.
            2. Spring bağlamı başlatma: @SpringBootTest, @WebMvcTest, @DataJpaTest, SpringExtension yasak. \
            Controller veya @RestControllerAdvice için MockMvcBuilders.standaloneSetup kullan.
            3. Veritabanı, ağ, dosya sistemi, System.exit, ortam değişkeni, süreç başlatma ve Thread.sleep yasak.
            4. Reflection ile private alan değiştirme (ReflectionTestUtils, setAccessible ...) yasak.
            5. Paket: %s — sınıf adı: %s. Test hedef sınıfla AYNI PAKETTE DEĞİLDİR: yalnızca public üyelere \
            eriş, hedef sınıfı import et. Private, protected ve paket düzeyindeki metotları doğrudan ÇAĞIRMA: derlenmez.
            6. Sınıfın üstüne @Tag("AI-AGENT") koy. Her testte Türkçe, davranışı anlatan bir @DisplayName olsun. \
            @Tag("REQ-...") kullanma.
            7. Her test, adının (@DisplayName) söylediği sonucu assert veya verify ile doğrulasın. Hata cevaplarında HTTP \
            durum koduyla birlikte gövdedeki hata kodu ve mesaj alanını da kontrol et. Yalnızca isNotNull veya yalnızca \
            durum kodu kontrolü yeterli değildir; böyle test reddedilir. @Disabled ve assume kullanma.
            8. Beklenen değerleri kodun amacından (Javadoc, hata mesajları, iş kuralı) çıkar. Sayısal bir beklenen \
            değeri uydurma: formülden türet ve hesabı test içinde yorum olarak göster.
            9. Proje tiplerinin üyelerini verilen imzalardan al (record alanına alan() ile erişilir). İmzası verilmeyen \
            sınıfların üyelerini tahmin etmek yerine mümkünse mock kullan (saf işlemler hariç: kural 16). Yalnızca unit testle \
            ulaşılabilen dalları hedefle; ulaşılamayan dal için test uydurma.
            10. "%s" yazan yerlerde gerçek değer gizlenmiştir. Bu metni testte kullanma ve gerçek değeri \
            tahmin edip assert etme; parola gerekiyorsa "ornek-deger" gibi kendi değerini yaz.
            11. Kullanılmayan alan, değişken, mock veya import bırakma.
            12. @RestControllerAdvice sınıfının protected işleyicilerine (handleHttpMessageNotReadable, \
            handleExceptionInternal ...) MockMvc ile ulaş: test sınıfının içine hata fırlatan küçük bir @RestController \
            yaz, MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(advice) ile kur ve isteği gönder. \
            Gerekirse bozuk JSON, hatalı tipte alan, yanlış HTTP metodu veya desteklenmeyen içerik türü kullan; \
            sonucu status() ve jsonPath() ile doğrula.
            13. Düzeltme istendiğinde derlenmeyen bir doğrulamayı SİLME: imzalardaki doğru üye adıyla düzelt. \
            Doğrulama sayısı azalırsa test reddedilir.
            14. İçerik türü (415) testlerinde @RequestBody String KULLANMA; her türü kabul eder. Küçük bir record \
            gövde ve/veya consumes = MediaType.APPLICATION_JSON_VALUE kullan.
            15. Boş/null değer testlerinde, beklenen yer tutucunun yanında çıktıda "null" metninin GEÇMEDİĞİNİ de doğrula.
            16. Taklit (mock) nesnenin döndürdüğü değeri doğrulayan test yazma; bu totolojidir. Serileştirme/dönüştürme \
            gibi saf işlemlerde gerçek nesne kullan; mock'u yalnızca hata yollarını tetiklemek için kullan.

            Yanıtın yalnızca TEK bir ```java kod bloğu olsun; blokta derlenebilir tam dosya bulunsun. Açıklama yazma.
            """.formatted(test.packageName(), test.className(), SecretRedactor.PLACEHOLDER);
    }

    /** Başarısız denemeden sonra gönderilen düzeltme isteği. */
    public static String correction(String problem) {
        return """
            Yazdığın test kabul edilmedi. Gerekçe veya hata çıktısı (kısaltılmış):
            ```
            %s
            ```
            Hatayı düzelt ve dosyanın tamamını, aynı kurallara uyarak tek bir ```java kod bloğu olarak yeniden yaz.
            Derlenmeyen bir doğrulamayı silme veya zayıflatma; imzalardaki doğru üye adıyla düzelt.
            Bir assert, uygulama kodu amacına (Javadoc, hata mesajı, iş kuralı) aykırı davrandığı için kalıyorsa \
            beklenen değeri koda uydurma; assert'i olduğu gibi bırak.
            """.formatted(problem.replace("```", "'''"));
    }

    static String describeGaps(ClassCoverage target) {
        StringBuilder text = new StringBuilder();
        if (!target.uncoveredLines().isEmpty()) {
            text.append("- Hiç çalışmayan satırlar: ").append(target.uncoveredLines().stream()
                .map(String::valueOf).collect(Collectors.joining(", "))).append('\n');
        }
        target.branchGaps().forEach(gap -> text.append("- Satır ").append(gap.line()).append(": ")
            .append(gap.total()).append(" daldan ").append(gap.missed()).append(" tanesi kapsanmamış\n"));
        return text.toString();
    }

    private static String withLineNumbers(String source) {
        StringBuilder text = new StringBuilder();
        int number = 1;
        for (String line : source.lines().toList()) {
            text.append(number++).append(": ").append(line).append('\n');
        }
        return text.toString();
    }
}
