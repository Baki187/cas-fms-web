package com.casfms.agent;

import static com.casfms.agent.Fixtures.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.casfms.agent.AgentRunner.Options;
import com.casfms.agent.AgentRunner.UsageException;

class AgentRunnerTest {

    private static final String JACOCO = """
        <report name="x"><package name="com/casfms/service"><sourcefile name="SampleService.java">
        <line nr="1" mi="1" ci="0" mb="2" cb="0"/>
        <counter type="BRANCH" missed="2" covered="0"/><counter type="LINE" missed="1" covered="0"/>
        </sourcefile></package></report>""";

    @TempDir Path root;

    private void createProject() throws Exception {
        write(root, "backend/target/site/jacoco-merged/jacoco.xml", JACOCO);
        write(root, "backend/src/main/java/com/casfms/service/SampleService.java", "public class SampleService {}\n");
    }

    @Test
    @DisplayName("Seçenekler: varsayılan 3 hedef; geçersiz değer ve bilinmeyen seçenek reddedilir")
    void parsesOptions() throws UsageException {
        assertEquals(new Options(3, false, false, false), Options.parse());
        assertEquals(new Options(5, true, false, false), Options.parse("--max-targets", "5", "--dry-run"));
        assertEquals(new Options(3, false, true, false), Options.parse("--ping"));
        assertEquals(new Options(2, false, false, true), Options.parse("--max-targets", "2", "--retry-rejected"));
        assertThrows(UsageException.class, () -> Options.parse("--ping", "--dry-run"));
        assertThrows(UsageException.class, () -> Options.parse("--max-targets", "0"));
        assertThrows(UsageException.class, () -> Options.parse("--max-targets"));
        assertThrows(UsageException.class, () -> Options.parse("--baska"));
    }

    @Test
    @DisplayName("Kapsam raporu yoksa önce mvnw verify çalıştırılması istenir")
    void missingCoverageReport() {
        var error = assertThrows(UsageException.class,
            () -> AgentRunner.run(new Options(3, true, false, false), new ProjectFiles(root), Map.of()));
        assertTrue(error.getMessage().contains("önce mvnw verify çalıştırın"));
    }

    @Test
    @DisplayName("--dry-run anahtarsız çalışır: yalnızca istem dosyası yazar")
    void dryRunNeedsNoKey() throws Exception {
        createProject();

        assertEquals(0, AgentRunner.run(new Options(3, true, false, false), new ProjectFiles(root), Map.of()));

        assertTrue(Files.exists(root.resolve("agent/reports/dry-run/1-SampleService.md")));
        assertFalse(Files.exists(root.resolve("agent/reports/history.md")));
    }

    @Test
    @DisplayName("GEMINI_TIMEOUT_SECONDS: varsayılan 180 sn, geçersiz değer reddedilir")
    void timeoutFromEnvironment() throws UsageException {
        assertEquals(Duration.ofSeconds(180), AgentRunner.timeout(Map.of()));
        assertEquals(Duration.ofSeconds(300), AgentRunner.timeout(Map.of("GEMINI_TIMEOUT_SECONDS", "300")));
        for (String invalid : List.of("0", "-5", "abc", "10000")) {
            assertThrows(UsageException.class, () -> AgentRunner.timeout(Map.of("GEMINI_TIMEOUT_SECONDS", invalid)));
        }
    }

    @Test
    @DisplayName("--ping: tek kısa istek; yanıt gelirse 0, gelmezse 1 döner")
    void ping() throws Exception {
        List<LlmClient.Message> sent = new ArrayList<>();
        assertEquals(0, AgentRunner.ping((system, conversation) -> {
            sent.addAll(conversation);
            return "Merhaba.";
        }, "model-x"));
        assertEquals(1, sent.size());
        assertEquals(1, AgentRunner.ping((system, conversation) -> {
            throw new LlmClient.LlmException(LlmClient.Problem.REFUSED, "Gemini HTTP 400");
        }, "model-x"));
    }

    @Test
    @DisplayName("Daha önce reddedilen sınıf hedef seçilmez; --retry-rejected ile yeniden seçilir")
    void rejectedClassIsSkipped() throws Exception {
        createProject();
        write(root, "agent/reports/rejected/SampleServiceAiGenTest-20261226-194341.java", "class X {}\n");
        Path prompt = root.resolve("agent/reports/dry-run/1-SampleService.md");

        assertEquals(0, AgentRunner.run(new Options(3, true, false, false), new ProjectFiles(root), Map.of()));
        assertFalse(Files.exists(prompt));

        assertEquals(0, AgentRunner.run(new Options(3, true, false, true), new ProjectFiles(root), Map.of()));
        assertTrue(Files.exists(prompt));
    }

    @Test
    @DisplayName("Gerçek çalıştırma anahtar ister")
    void realRunNeedsKey() throws Exception {
        createProject();
        assertThrows(UsageException.class,
            () -> AgentRunner.run(new Options(3, false, false, false), new ProjectFiles(root), Map.of()));
    }
}
