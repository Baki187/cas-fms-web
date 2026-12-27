package com.casfms.agent;

import static com.casfms.agent.Fixtures.GOOD_CODE;
import static com.casfms.agent.Fixtures.block;
import static com.casfms.agent.Fixtures.sampleService;
import static com.casfms.agent.Fixtures.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.Coverage.Counts;
import com.casfms.agent.LlmClient.LlmException;
import com.casfms.agent.LlmClient.Message;
import com.casfms.agent.LlmClient.Problem;
import com.casfms.agent.ProjectFiles.Target;
import com.casfms.agent.TargetResult.Outcome;
import com.casfms.agent.TargetSelector.Selection;
import com.casfms.agent.TestRunner.Kind;
import com.casfms.agent.TestRunner.Result;
import com.casfms.agent.TestRunner.VerifyResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Üretim döngüsü ve raporlar; Gemini ve Maven taklit edilir. */
class TestGeneratorTest {

    private static final String TEST_FILE =
        "backend/src/test/java/com/casfms/aigen/service/SampleServiceAiGenTest.java";
    private static final String TEST_CLASS =
        "backend/target/test-classes/com/casfms/aigen/service/SampleServiceAiGenTest.class";

    @TempDir Path root;
    private ProjectFiles files;
    private final Deque<Result> results = new ArrayDeque<>();
    private final List<String> executedCode = new ArrayList<>();
    private final List<List<Message>> conversations = new ArrayList<>();
    private final List<String> progress = new ArrayList<>();
    private int verifyCalls;
    private boolean verifyPasses = true;

    private final TestRunner runner = new TestRunner() {
        @Override
        public Result runSingle(Target test) throws IOException {
            assertTrue(files.exists(TEST_FILE), "test çalıştırılırken dosya yerinde olmalı");
            write(root, TEST_CLASS, "derlenmiş");
            executedCode.add(Files.readString(root.resolve(TEST_FILE)));
            return results.remove();
        }

        @Override
        public VerifyResult verify() {
            verifyCalls++;
            return new VerifyResult(verifyPasses, true, "");
        }
    };

    @BeforeEach
    void createProject() throws IOException {
        write(root, "backend/src/main/java/com/casfms/service/SampleService.java", "public class SampleService {}\n");
        write(root, "backend/target/site/jacoco-merged/jacoco.xml", "<report name=\"x\"/>");
        files = new ProjectFiles(root);
    }

    private TargetResult generate(String... replies) throws Exception {
        Deque<String> queue = new ArrayDeque<>(List.of(replies));
        LlmClient llm = (system, conversation) -> {
            conversations.add(List.copyOf(conversation));
            if (queue.isEmpty()) {
                throw new LlmException(Problem.QUOTA, "Gemini HTTP 429");
            }
            return queue.remove();
        };
        return new TestGenerator(files, llm, runner, "zaman", progress::add).generate(sampleService());
    }

    private void assertNotInCodebase() {
        assertFalse(files.exists(TEST_FILE));
        assertFalse(files.exists(TEST_CLASS), "derlenmiş dosya kalırsa verify onu çalıştırır");
    }

    @Test
    @DisplayName("Geçen test kod tabanında kalır")
    void passingTestIsAdded() throws Exception {
        results.add(new Result(Kind.PASSED, 1, ""));

        TargetResult result = generate(block(GOOD_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(TEST_FILE, result.testFile());
        assertEquals(GOOD_CODE, Files.readString(root.resolve(TEST_FILE)));
    }

    @Test
    @DisplayName("Derleme hatası geri gönderilir, düzeltilmiş test eklenir")
    void compileErrorIsSentBack() throws Exception {
        results.add(new Result(Kind.COMPILE_ERROR, 0, "cannot find symbol, değer: Test1234!"));
        results.add(new Result(Kind.PASSED, 2, ""));

        TargetResult result = generate(block(GOOD_CODE), block(GOOD_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(2, result.attempts().size());
        assertTrue(conversations.get(1).getLast().text().contains("cannot find symbol"));
        assertEquals(3, result.requests().get(1).sent().size()); // kaynak + önceki yanıt + hata çıktısı
        assertFalse(conversations.get(1).getLast().text().contains("Test1234"));
        assertEquals(0, result.requests().get(0).redactedValues());
        assertEquals(1, result.requests().get(1).redactedValues());
        assertTrue(result.notes().isEmpty());
        assertEquals(List.of("test çalıştırılıyor", "test sonucu: derleme hatası", "düzeltme 1/2 (derleme hatası)",
            "test çalıştırılıyor", "test sonucu: geçti"), progress);
    }

    @Test
    @DisplayName("Assert başarısızlığından sonra düzeltilip geçen test, insan incelemesi için işaretlenir")
    void changedAssertionIsFlagged() throws Exception {
        results.add(new Result(Kind.ASSERTION_FAILED, 1, "expected 3"));
        results.add(new Result(Kind.PASSED, 1, ""));

        assertEquals(1, generate(block(GOOD_CODE), block(GOOD_CODE)).notes().size());
    }

    @Test
    @DisplayName("3 denemede de derlenmeyen test reddedilir, rejected altına saklanır")
    void uncompilableTestIsRejected() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(new Result(Kind.COMPILE_ERROR, 0, "hata"));
        }
        TargetResult result = generate(block(GOOD_CODE), block(GOOD_CODE), block(GOOD_CODE), block(GOOD_CODE));

        assertEquals(Outcome.REJECTED, result.outcome());
        assertEquals(3, conversations.size());
        assertNotInCodebase();
        assertTrue(files.exists(result.rejectedFile()));
    }

    @Test
    @DisplayName("Son hata assert başarısızlığıysa OLASI HATA olarak işaretlenir")
    void assertionFailureIsPossibleBug() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(new Result(Kind.ASSERTION_FAILED, 1, "expected: 409 but was: 500"));
        }
        TargetResult result = generate(block(GOOD_CODE), block(GOOD_CODE), block(GOOD_CODE));

        assertEquals(Outcome.POSSIBLE_BUG, result.outcome());
        assertNotInCodebase();
        assertNotNull(result.rejectedFile());
    }

    private static final String WEAK_CODE = GOOD_CODE.replace("assertEquals(3, 1 + 2);", "assertNotNull(this);");

    @Test
    @DisplayName("Zayıf test geçse bile eklenmez: gerekçesiyle geri gönderilir, düzelirse eklenir")
    void weakTestIsSentBackOnce() throws Exception {
        results.add(new Result(Kind.PASSED, 1, ""));
        results.add(new Result(Kind.PASSED, 1, ""));

        TargetResult result = generate(block(WEAK_CODE), block(GOOD_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals("zayıf test", result.attempts().getFirst().result());
        assertTrue(conversations.get(1).getLast().text().contains("adds(): içerik doğrulaması yok"));
        assertEquals(GOOD_CODE, Files.readString(root.resolve(TEST_FILE)));
    }

    @Test
    @DisplayName("Olası totoloji reddedilmez: test ilk denemede eklenir, uyarı rapora yazılır")
    void possibleTautologyIsOnlyReported() throws Exception {
        results.add(new Result(Kind.PASSED, 1, ""));
        String code = GOOD_CODE.replace("assertEquals(3, 1 + 2);",
            "when(repository.count()).thenReturn(3L);\n        assertEquals(3L, service.count());");

        TargetResult result = generate(block(code));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(1, conversations.size());
        assertTrue(files.exists(TEST_FILE));
        Coverage coverage = new Coverage(new Counts(1, 10, 1, 10), Map.of(), Map.of());
        RunReport report = new RunReport("tarih", "model", 0, List.of(), List.of(result), null, coverage, null);
        assertTrue(ReportWriter.markdown(report).contains("**Dikkat: Olası totoloji: adds."));
    }

    @Test
    @DisplayName("Uyarıya rağmen zayıf kalan test reddedilir")
    void stillWeakTestIsRejected() throws Exception {
        results.add(new Result(Kind.PASSED, 1, ""));
        results.add(new Result(Kind.PASSED, 1, ""));

        TargetResult result = generate(block(WEAK_CODE), block(WEAK_CODE), block(GOOD_CODE));

        assertEquals(Outcome.REJECTED, result.outcome());
        assertTrue(result.reason().contains("zayıf test"));
        assertEquals(2, conversations.size());
        assertNotInCodebase();
        assertTrue(files.exists(result.rejectedFile()));
    }

    @Test
    @DisplayName("Derleme hatalarında silinen doğrulama son denemede yakalanır; düzeltme için bir hak daha verilir")
    void removedAssertionIsNoticedOnLastAttempt() throws Exception {
        String three = GOOD_CODE.replace("assertEquals(3, 1 + 2);",
            "assertEquals(3, 1 + 2);\n        assertEquals(4, 2 + 2);\n        assertEquals(5, 2 + 3);");
        results.add(new Result(Kind.COMPILE_ERROR, 0, "cannot find symbol"));
        results.add(new Result(Kind.COMPILE_ERROR, 0, "protected access"));
        results.add(new Result(Kind.PASSED, 1, ""));
        results.add(new Result(Kind.PASSED, 1, ""));

        TargetResult result = generate(block(three), block(GOOD_CODE), block(GOOD_CODE), block(three));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(4, result.attempts().size());
        assertTrue(conversations.get(3).getLast().text().contains("önceki denemede 3, şimdi 1"));
    }

    private static final String MIXED_CODE = GOOD_CODE.replace("    @Test\n", """
            @Test
            @DisplayName("Kalan test")
            void broken() {
                assertEquals(415, 200);
            }

            @Test
        """.indent(0));

    private static Result failure(String... methods) {
        return new Result(Kind.ASSERTION_FAILED, 2, "expected: <415> but was: <200>", List.of(methods));
    }

    @Test
    @DisplayName("Son denemeden sonra geçmeyen metot ayrılır; kalanlar yeniden çalıştırılıp eklenir")
    void failedMethodsAreSeparated() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(failure("broken"));
        }
        results.add(new Result(Kind.PASSED, 1, ""));

        TargetResult result = generate(block(MIXED_CODE), block(MIXED_CODE), block(MIXED_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(1, result.testCount());
        assertEquals(List.of("broken"), result.separated());
        assertEquals(3, conversations.size());
        assertEquals(4, executedCode.size());
        String added = Files.readString(root.resolve(TEST_FILE));
        assertEquals(added, executedCode.getLast());
        assertTrue(added.contains("void adds()"));
        assertFalse(added.contains("broken"));
        String separated = Files.readString(root.resolve(result.rejectedFile()));
        assertTrue(separated.startsWith("// OLASI HATA — insan incelemeli"));
        assertTrue(separated.contains("void broken()"));
        assertFalse(separated.contains("void adds()"));
    }

    @Test
    @DisplayName("Düzeltme hakkı varken metot ayrılmaz: düzelen sınıf bütün olarak eklenir")
    void correctionComesBeforeSeparation() throws Exception {
        results.add(failure("broken"));
        results.add(new Result(Kind.PASSED, 2, ""));

        TargetResult result = generate(block(MIXED_CODE), block(MIXED_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertEquals(List.of(), result.separated());
        assertEquals(MIXED_CODE, Files.readString(root.resolve(TEST_FILE)));
    }

    @Test
    @DisplayName("Hiçbir metot geçmezse sınıf eklenmez ve yeniden çalıştırılmaz")
    void nothingIsAddedWhenAllFail() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(failure("broken", "adds"));
        }
        TargetResult result = generate(block(MIXED_CODE), block(MIXED_CODE), block(MIXED_CODE));

        assertEquals(Outcome.POSSIBLE_BUG, result.outcome());
        assertEquals(List.of(), result.separated());
        assertEquals(3, executedCode.size());
        assertNotInCodebase();
    }

    @Test
    @DisplayName("Ayırmadan sonra kalanlar geçmezse sınıf eklenmez")
    void remainingMethodsMustPass() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(failure("broken"));
        }
        results.add(failure("adds"));

        TargetResult result = generate(block(MIXED_CODE), block(MIXED_CODE), block(MIXED_CODE));

        assertEquals(Outcome.POSSIBLE_BUG, result.outcome());
        assertTrue(result.reason().contains("kalanlar da geçmedi"));
        assertNotInCodebase();
    }

    @Test
    @DisplayName("Kalan metotlar zayıfsa ayırma yapılmaz, sınıf reddedilir")
    void weakRemainderIsRejected() throws Exception {
        String weak = MIXED_CODE.replace("assertEquals(3, 1 + 2);", "assertNotNull(this);");
        for (int i = 0; i < 3; i++) {
            results.add(failure("broken"));
        }
        TargetResult result = generate(block(weak), block(weak), block(weak));

        assertEquals(Outcome.REJECTED, result.outcome());
        assertTrue(conversations.get(1).getLast().text().contains("Test ayrıca zayıf"));
        assertNotInCodebase();
    }

    @Test
    @DisplayName("Ayrılan metotların sayısı ve adları raporda, JSON'da ve history.md'de")
    void separatedMethodsAreReported() throws Exception {
        for (int i = 0; i < 3; i++) {
            results.add(failure("broken"));
        }
        results.add(new Result(Kind.PASSED, 1, ""));
        ClassCoverage target = sampleService();
        Coverage before = new Coverage(new Counts(1, 9, 1, 3), Map.of("com.casfms.service", target.counts()),
            Map.of(target.fullName(), target));

        AgentRunner.generateAndReport(files, (system, conversation) -> block(MIXED_CODE), runner, () -> "model-x", before, null,
            new Selection(List.of(target), List.of()));

        assertEquals(1, verifyCalls);
        String markdown = Files.readString(files.reports().resolve("agent-report.md"));
        assertTrue(markdown.contains("| `SampleService` | eklendi | 3 | 1 | 1 |"));
        assertTrue(markdown.contains("Ayrılan metotlar (1): `broken`"));
        assertTrue(markdown.contains("## OLASI HATA — insan incelemeli"));
        JsonNode json = new ObjectMapper().readTree(files.reports().resolve("agent-report.json").toFile());
        assertEquals("broken", json.at("/targets/0/separatedMethods/0").asText());
        assertEquals(1, json.path("possibleBugs").asInt());
        assertTrue(Files.readString(files.reports().resolve("history.md")).contains("| 1 (1 sınıf), 1 metot ayrıldı |"));
    }

    @Test
    @DisplayName("Dal kapsamını artırmayan eklenmiş test raporda uyarı alır, artıran almaz")
    void branchCoverageWarning() {
        ClassCoverage before = sampleService();
        assertEquals(List.of("dal kapsamı artmadı"), warnings(before, new Counts(0, 11, 1, 10)));
        assertEquals(List.of(), warnings(before, new Counts(0, 11, 0, 11)));
    }

    private static List<String> warnings(ClassCoverage target, Counts after) {
        TargetResult result = new TargetResult(target, Outcome.ADDED, "", TEST_FILE, null, 1, List.of(), List.of(), List.of(),
            List.of());
        Coverage afterRun = new Coverage(after, Map.of(), Map.of(target.fullName(), new ClassCoverage(target.packageName(),
            target.simpleName(), after, List.of(), List.of())));
        Coverage beforeRun = new Coverage(target.counts(), Map.of(), Map.of(target.fullName(), target));
        RunReport report = new RunReport("t", "m", 0, List.of(), List.of(result), new VerifyResult(true, true, ""),
            beforeRun, afterRun);
        assertEquals(after.missedBranches() > 0, ReportWriter.markdown(report).contains("Dikkat: dal kapsamı artmadı"));
        return report.warnings(result);
    }

    @Test
    @DisplayName("Güvenlik ihlali: test hiç yazılmaz ve çalıştırılmaz, düzeltme istenmez")
    void securityViolationIsNeverExecuted() throws Exception {
        String bad = GOOD_CODE.replace("assertEquals(3, 1 + 2);", "System.exit(0);");

        TargetResult result = generate(block(bad));

        assertEquals(Outcome.SECURITY_REJECTED, result.outcome());
        assertEquals(1, conversations.size());
        assertNotInCodebase();
    }

    @Test
    @DisplayName("Kural ihlali çalıştırılmadan geri gönderilir")
    void ruleViolationIsSentBack() throws Exception {
        results.add(new Result(Kind.PASSED, 1, ""));
        String bad = GOOD_CODE.replace("assertEquals(3, 1 + 2);", "assertEquals(3, 3); Thread.sleep(1);");

        TargetResult result = generate(block(bad), block(GOOD_CODE));

        assertEquals(Outcome.ADDED, result.outcome());
        assertTrue(conversations.get(1).getLast().text().contains("Thread.sleep"));
    }

    @Test
    @DisplayName("Gemini yanıt vermezse hedef üretilemedi olarak kaydedilir")
    void llmErrorIsRecorded() throws Exception {
        assertEquals(Outcome.UNREACHABLE, generate().outcome());
    }

    @Test
    @DisplayName("Reddedilen sınıf hatırlanır; kod hiç gelmese de ret kaydı kalır")
    void rejectionIsRemembered() throws Exception {
        assertTrue(files.previousRejection(sampleService()).isEmpty());
        String timestamped = "20261227-101500";
        LlmClient noCode = (system, conversation) -> "kod yok";

        TargetResult result = new TestGenerator(files, noCode, runner, timestamped, progress::add)
            .generate(sampleService());

        assertEquals(Outcome.REJECTED, result.outcome());
        String reason = files.previousRejection(sampleService()).orElseThrow();
        assertTrue(reason.startsWith("önceki ret nedeniyle atlandı"));
        assertTrue(reason.contains("SampleServiceAiGenTest-20261227-101500.java"));
    }

    @Test
    @DisplayName("Gemini yanıtı kesildiği için yarım kalan kod ve ayrılan metotlar ret sayılmaz")
    void unfinishedOrSeparatedCodeIsNotRejection() throws Exception {
        results.add(new Result(Kind.COMPILE_ERROR, 0, "hata"));
        Deque<String> replies = new ArrayDeque<>(List.of(block(GOOD_CODE)));
        LlmClient llm = (system, conversation) -> {
            if (replies.isEmpty()) {
                throw new LlmException(Problem.UNAVAILABLE, "Gemini HTTP 503");
            }
            return replies.remove();
        };
        TargetResult result = new TestGenerator(files, llm, runner, "20261227-101500", progress::add)
            .generate(sampleService());
        write(root, "agent/reports/rejected/SampleServiceAiGenTest-20261227-101500-ayrilan.java", "// not\n");
        write(root, "agent/reports/rejected/BaskaSampleServiceAiGenTest-20261227-101500.java", "// not\n");

        assertEquals("agent/reports/rejected/SampleServiceAiGenTest-20261227-101500-yarim.java", result.rejectedFile());
        assertTrue(files.previousRejection(sampleService()).isEmpty());
    }

    private int run(LlmClient llm, ClassCoverage... targets) throws Exception {
        Coverage before = new Coverage(new Counts(1, 9, 1, 3), Map.of(), Map.of());
        return AgentRunner.generateAndReport(files, llm, runner, () -> "model-x", before, null,
            new Selection(List.of(targets), List.of()));
    }

    private static LlmClient failing(Problem problem) {
        return (system, conversation) -> {
            throw new LlmException(problem, "hata");
        };
    }

    @Test
    @DisplayName("Çıkış kodu: ulaşılamadı 2, istek reddedildi 1, kullanılamayan yanıt 0")
    void exitCodeDependsOnProblem() throws Exception {
        assertEquals(2, run(failing(Problem.QUOTA), sampleService()));
        assertEquals(2, run(failing(Problem.UNAVAILABLE), sampleService()));
        assertEquals(1, run(failing(Problem.REFUSED), sampleService()));
        assertEquals(0, run(failing(Problem.BAD_REPLY), sampleService()));
    }

    @Test
    @DisplayName("Gemini'ye ulaşılamayınca kalan hedefler denenmez; önce eklenen test korunur, çıkış kodu 2")
    void unreachableStopsRunButKeepsAddedTests() throws Exception {
        write(root, "backend/src/main/java/com/casfms/service/Other.java", "public class Other {}\n");
        ClassCoverage second = Fixtures.coverage("com.casfms.service", "Other", 1, 1);
        ClassCoverage third = Fixtures.coverage("com.casfms.service", "Third", 1, 1);
        results.add(new Result(Kind.PASSED, 1, ""));
        int[] calls = {0};

        int exitCode = run((system, conversation) -> {
            if (++calls[0] > 1) {
                throw new LlmException(Problem.UNAVAILABLE, "Gemini HTTP 503");
            }
            return block(GOOD_CODE);
        }, sampleService(), second, third);

        assertEquals(2, exitCode);
        assertEquals(2, calls[0]);
        assertEquals(1, verifyCalls);
        assertTrue(files.exists(TEST_FILE));
        JsonNode json = new ObjectMapper().readTree(files.reports().resolve("agent-report.json").toFile());
        assertEquals("UNREACHABLE", json.at("/targets/1/outcome").asText());
        assertEquals("com.casfms.service.Third", json.at("/skipped/0/className").asText());
    }

    @Test
    @DisplayName("Sondaki verify kalırsa çıkış kodu 1: Gemini'ye ulaşılamamış olması hatayı gizlemez")
    void failedVerifyIsError() throws Exception {
        write(root, "backend/src/main/java/com/casfms/service/Other.java", "public class Other {}\n");
        verifyPasses = false;
        results.add(new Result(Kind.PASSED, 1, ""));
        Deque<String> replies = new ArrayDeque<>(List.of(block(GOOD_CODE)));

        assertEquals(1, run((system, conversation) -> {
            if (replies.isEmpty()) {
                throw new LlmException(Problem.UNAVAILABLE, "Gemini HTTP 503");
            }
            return replies.remove();
        }, sampleService(), Fixtures.coverage("com.casfms.service", "Other", 1, 1)));
    }

    @Test
    @DisplayName("Zaten üretilmiş testi olan veya public olmayan sınıf hedef olamaz")
    void obstacles() throws IOException {
        ClassCoverage target = sampleService();
        assertTrue(files.obstacle(target).isEmpty());

        write(root, TEST_FILE, GOOD_CODE);
        assertTrue(files.obstacle(target).orElseThrow().contains("zaten var"));

        write(root, "backend/src/main/java/com/casfms/service/SampleService.java", "final class SampleService {}\n");
        assertTrue(files.obstacle(target).orElseThrow().contains("public değil"));
    }

    @Test
    @DisplayName("Hiç test eklenmediyse verify çalıştırılmaz; rapor bunu yazar, kapsam değişmemiş görünür")
    void verifyIsSkippedWhenNothingAdded() throws Exception {
        ClassCoverage target = sampleService();
        Coverage before = new Coverage(new Counts(1, 9, 1, 3), Map.of("com.casfms.service", target.counts()),
            Map.of(target.fullName(), target));

        int exitCode = AgentRunner.generateAndReport(files, (system, conversation) -> {
            throw new LlmException(Problem.BAD_REPLY, "MAX_TOKENS");
        }, runner, () -> "model-x", before, null, new Selection(List.of(target), List.of()));

        assertEquals(0, exitCode);
        assertEquals(0, verifyCalls);
        String markdown = Files.readString(files.reports().resolve("agent-report.md"));
        assertTrue(markdown.contains("test eklenmedi, verify atlandı"));
        assertTrue(markdown.contains("%90,00 → %90,00"));
        JsonNode json = new ObjectMapper().readTree(files.reports().resolve("agent-report.json").toFile());
        assertTrue(json.get("verifyPassed").isNull());
    }

    @Test
    @DisplayName("Raporlar yazılır; history.md her çalıştırmada bir satır uzar")
    void reportsAreWritten() throws Exception {
        write(root, "docs/izlenebilirlik.md", "| Testsiz REQ | 4 |\n");
        ClassCoverage target = sampleService();
        Coverage before = new Coverage(new Counts(1, 9, 1, 3), Map.of("com.casfms.service", target.counts()),
            Map.of(target.fullName(), target));
        Selection selection = new Selection(List.of(target), List.of());

        for (int run = 0; run < 2; run++) {
            Files.deleteIfExists(root.resolve(TEST_FILE));
            results.add(new Result(Kind.PASSED, 5, ""));
            int exitCode = AgentRunner.generateAndReport(files, (system, conversation) -> block(GOOD_CODE), runner,
                () -> "model-x", before, files.untestedRequirements(), selection);
            assertEquals(0, exitCode);
        }

        assertEquals(2, verifyCalls);
        List<String> history = Files.readAllLines(files.reports().resolve("history.md"));
        assertEquals(2, history.stream().filter(line -> line.contains("| model-x | 1 | 5 (1 sınıf) |")).count());
        JsonNode json = new ObjectMapper().readTree(files.reports().resolve("agent-report.json").toFile());
        assertEquals(5, json.path("addedTests").asInt());
        assertEquals(4, json.path("untestedRequirements").asInt());
        assertEquals(90.0, json.at("/coverageBefore/linePercent").asDouble());
        assertEquals("ADDED", json.at("/targets/0/outcome").asText());
        String markdown = Files.readString(files.reports().resolve("agent-report.md"));
        assertTrue(markdown.contains("%90,00 → "));
        assertTrue(markdown.contains("| Gizlenen değer |"));
        assertEquals(0, json.at("/targets/0/requests/0/redactedValues").asInt(-1));
        assertTrue(markdown.contains("backend/src/main/java/com/casfms/service/SampleService.java"));
    }
}
