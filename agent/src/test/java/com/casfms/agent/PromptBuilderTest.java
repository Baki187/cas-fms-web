package com.casfms.agent;

import static com.casfms.agent.Fixtures.sampleService;
import static com.casfms.agent.Fixtures.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.casfms.agent.PromptBuilder.Prompt;
import com.casfms.agent.PromptBuilder.SentItem;

class PromptBuilderTest {

    private static final String SOURCE = "backend/src/main/java/com/casfms/service/SampleService.java";
    private static final String TEST = "backend/src/test/java/com/casfms/service/SampleServiceTest.java";

    @TempDir Path root;
    private ProjectFiles files;

    @BeforeEach
    void createProject() throws IOException {
        write(root, SOURCE, "package com.casfms.service;\n\npublic class SampleService {\n}\n");
        write(root, "backend/src/main/java/com/casfms/service/OtherService.java", "GIZLI-BASKA-SINIF");
        write(root, "backend/src/main/resources/db/migration/V3__seed.sql", "GIZLI-SQL");
        write(root, "backend/src/main/resources/application.yml", "GIZLI-YML");
        write(root, "backend/src/test/resources/application-test.yml", "GIZLI-TEST-YML");
        write(root, ".env", "GIZLI-ENV");
        files = new ProjectFiles(root);
    }

    @Test
    @DisplayName("İstemde kaynak kod, eksik satırlar ve kurallar bulunur")
    void containsSourceGapsAndRules() throws IOException {
        Prompt prompt = new PromptBuilder(files).build(sampleService());

        assertTrue(prompt.user().contains("3: public class SampleService {"));
        assertTrue(prompt.user().contains("Hiç çalışmayan satırlar: 12"));
        assertTrue(prompt.user().contains("Satır 7: 2 daldan 1 tanesi kapsanmamış"));
        assertTrue(prompt.system().contains("com.casfms.aigen.service"));
        assertTrue(prompt.system().contains("SampleServiceAiGenTest"));
        assertTrue(prompt.system().contains("standaloneSetup"));
        assertTrue(prompt.system().contains("@RequestBody String KULLANMA"));
        assertTrue(prompt.system().contains("\"null\" metninin GEÇMEDİĞİNİ"));
        assertTrue(prompt.system().contains("16. Taklit (mock) nesnenin döndürdüğü değeri doğrulayan test yazma; bu totolojidir. "
            + "Serileştirme/dönüştürme gibi saf işlemlerde gerçek nesne kullan; mock'u yalnızca hata yollarını tetiklemek için kullan."));
    }

    @Test
    @DisplayName("Seed SQL, application.yml, .env ve diğer sınıflar istemde asla yoktur")
    void neverContainsOtherFiles() throws IOException {
        write(root, TEST, "class SampleServiceTest { /* STIL-ORNEGI */ }\n");

        Prompt prompt = new PromptBuilder(files).build(sampleService());

        assertFalse((prompt.system() + prompt.user() + prompt.sent()).contains("GIZLI"));
        assertEquals(List.of(SOURCE, TEST), prompt.sent().stream().map(SentItem::name).toList());
    }

    @Test
    @DisplayName("Mevcut test varsa stil örneği olarak eklenir, yoksa bölüm hiç yazılmaz")
    void includesExistingTestOnlyIfPresent() throws IOException {
        PromptBuilder builder = new PromptBuilder(files);
        assertFalse(builder.build(sampleService()).user().contains("mevcut testi"));

        write(root, TEST, "class SampleServiceTest { /* STIL-ORNEGI */ }\n");
        assertTrue(builder.build(sampleService()).user().contains("STIL-ORNEGI"));
    }

    @Test
    @DisplayName("Gönderilen dosyanın boyutu UTF-8 bayt olarak kaydedilir")
    void recordsSizeInBytes() {
        assertEquals(new SentItem("a", 4, 2), SentItem.of("a", "şğ", 2));
    }

    @Test
    @DisplayName("Test1234! içeren örnek testte parola gizlenir, sayısı kaydedilir")
    void demoPasswordIsRedacted() throws IOException {
        write(root, SOURCE, "public class SampleService {\n    String apiKey = \"abc-gizli\";\n}\n");
        write(root, TEST, """
            class SampleServiceTest {
                static final String CURRENT = "Test1234!";
                void a() { encoder.encode("Test1234!"); }
            }
            """);

        Prompt prompt = new PromptBuilder(files).build(sampleService());

        assertFalse((prompt.system() + prompt.user() + prompt.sent()).contains("Test1234"));
        assertFalse(prompt.user().contains("abc-gizli"));
        assertTrue(prompt.user().contains("String CURRENT = \"<GİZLENDİ>\";"));
        assertEquals(List.of(1, 2), prompt.sent().stream().map(SentItem::redacted).toList());
    }

    @Test
    @DisplayName("Kullanılan tiplerin yalnızca imzası gider, gizlemeden geçer ve ayrı satır olarak kaydedilir")
    void sendsRedactedSignatures() throws IOException {
        String dto = "backend/src/main/java/com/casfms/dto/ErrorResponse.java";
        write(root, SOURCE, """
            package com.casfms.service;
            import com.casfms.dto.ErrorResponse;
            import com.casfms.domain.User;
            public class SampleService {
                ErrorResponse find(User user, OtherService other) { return null; }
            }
            """);
        write(root, "backend/src/main/java/com/casfms/domain/User.java", "public class User { String email = \"ENTITY-DEGERI\"; }");
        write(root, "backend/src/main/java/com/casfms/service/OtherService.java", "public class OtherService { int serviceField; }");
        write(root, dto, """
            package com.casfms.dto;
            public record ErrorResponse(int status, String message) {
                public static final String DEFAULT_PASSWORD = "Test1234!";
                public static String YeniParola1() { return "METOT-GOVDESI"; }
            }
            """);

        Prompt prompt = new PromptBuilder(files).build(sampleService());

        assertTrue(prompt.user().contains("public record ErrorResponse(int status, String message) {"));
        assertTrue(prompt.user().contains("public static final String DEFAULT_PASSWORD;"));
        assertTrue(prompt.user().contains("public static String <GİZLENDİ>();"));
        for (String hidden : List.of("Test1234", "YeniParola1", "METOT-GOVDESI", "ENTITY-DEGERI", "serviceField")) {
            assertFalse(prompt.user().contains(hidden), hidden);
        }
        assertTrue(prompt.user().contains("    String email;"));
        assertEquals(List.of(SOURCE, dto + " (yalnızca imza)",
                "backend/src/main/java/com/casfms/domain/User.java (yalnızca imza)"),
            prompt.sent().stream().map(SentItem::name).toList());
        assertEquals(List.of(0, 1, 0), prompt.sent().stream().map(SentItem::redacted).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "backend/src/main/resources/db/migration/V3__seed.sql", "backend/src/main/resources/application.yml",
        "backend/src/test/resources/application-test.yml", ".env", "../.env", "backend/pom.xml",
        "backend/src/main/java/com/casfms/../../../resources/application.yml",
        "backend/src/test/java/com/casfms/AuthIT.java"
    })
    @DisplayName("İzin listesinde olmayan dosya okunamaz")
    void forbiddenFilesCannotBeRead(String path) {
        assertThrows(IllegalArgumentException.class, () -> files.readForPrompt(path));
    }
}
