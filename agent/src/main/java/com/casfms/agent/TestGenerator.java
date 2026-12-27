package com.casfms.agent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.LlmClient.LlmException;
import com.casfms.agent.LlmClient.Message;
import com.casfms.agent.ProjectFiles.Target;
import com.casfms.agent.PromptBuilder.Prompt;
import com.casfms.agent.PromptBuilder.SentItem;
import com.casfms.agent.TargetResult.Attempt;
import com.casfms.agent.TargetResult.Outcome;
import com.casfms.agent.TargetResult.Request;
import com.casfms.agent.TestRunner.Kind;

/**
 * Bir hedef için üretim döngüsü: üret → güvenlik ve kural denetimi → çalıştır → zayıf test denetimi →
 * gerekirse nedenini geri gönderip düzelttir. Son denemede de geçmeyen metotlar ayrılır, geçenler eklenir.
 */
public final class TestGenerator {

    /** İlk üretim + en fazla 2 düzeltme. Son denemede zayıf bulunan test için bir hak daha verilir. */
    static final int MAX_ATTEMPTS = 3;
    private static final String STILL_WEAK = "zayıf test, uyarıya rağmen düzelmedi";

    private final ProjectFiles files;
    private final LlmClient llm;
    private final TestRunner runner;
    private final String timestamp;
    private final Consumer<String> progress;

    public TestGenerator(ProjectFiles files, LlmClient llm, TestRunner runner, String timestamp,
                         Consumer<String> progress) {
        this.files = files;
        this.llm = llm;
        this.runner = runner;
        this.timestamp = timestamp;
        this.progress = progress;
    }

    public TargetResult generate(ClassCoverage target) throws IOException, InterruptedException {
        Target test = Target.of(target);
        Prompt prompt = new PromptBuilder(files).build(target);
        List<Message> conversation = new ArrayList<>(List.of(new Message(false, prompt.user())));
        List<SentItem> sent = new ArrayList<>(prompt.sent());
        List<Attempt> attempts = new ArrayList<>();
        List<Request> requests = new ArrayList<>();
        String lastCode = null;
        TestRunner.Result lastResult = null;
        String lastProblem = "";

        int limit = MAX_ATTEMPTS;
        int mostAssertions = 0;
        boolean fewerAssertions = false;
        boolean weakReported = false;

        for (int number = 1; number <= limit; number++) {
            if (number > 1) {
                progress.accept("düzeltme " + (number - 1) + "/" + (limit - 1) + " ("
                    + attempts.getLast().result() + ")");
            }
            requests.add(Request.of(number, sent));
            String reply;
            try {
                reply = llm.generate(prompt.system(), conversation);
            } catch (LlmException ex) {
                attempts.add(new Attempt(number, "Gemini hatası", ex.getMessage()));
                return finish(target, Outcome.of(ex.problem()), ex.getMessage(), test, lastCode, attempts, requests);
            }

            Optional<String> code = CodeExtractor.extract(reply, test.className());
            lastResult = null;
            if (code.isEmpty()) {
                lastProblem = "Yanıtta " + test.className() + " sınıfını içeren tek bir java kod bloğu bulunamadı";
                attempts.add(new Attempt(number, "kod bloğu bulunamadı", lastProblem));
            } else {
                lastCode = code.get();
                List<String> security = CodeGuard.securityViolations(lastCode);
                if (!security.isEmpty()) {
                    String reason = String.join("; ", security);
                    attempts.add(new Attempt(number, Outcome.SECURITY_REJECTED.label, reason));
                    return finish(target, Outcome.SECURITY_REJECTED, reason, test, lastCode, attempts, requests);
                }
                // En yüksek sayıyla karşılaştırılır: iki düzeltmeye yayılan silme de görülsün
                List<String> weak = WeakTestCheck.problems(lastCode, mostAssertions);
                int assertions = WeakTestCheck.assertionCount(lastCode);
                fewerAssertions = assertions < mostAssertions;
                mostAssertions = Math.max(mostAssertions, assertions);
                List<String> rules = CodeGuard.ruleViolations(lastCode, test);
                if (!rules.isEmpty()) {
                    lastProblem = "Kural ihlali: " + String.join("; ", rules);
                    attempts.add(new Attempt(number, "kural ihlali", lastProblem));
                } else {
                    TestRunner.Result result = tryOut(test, lastCode, weak.isEmpty());
                    boolean passed = result.kind() == Kind.PASSED;
                    boolean isWeak = result.executed() && !weak.isEmpty();
                    String label = result.kind().label;
                    lastResult = result;
                    lastProblem = result.details();
                    if (isWeak) {
                        String reasons = "\n- " + String.join("\n- ", weak);
                        label = passed ? "zayıf test" : label + ", zayıf test";
                        lastProblem = passed ? "Test geçti ama zayıf:" + reasons
                            : lastProblem + "\n\nTest ayrıca zayıf:" + reasons;
                        progress.accept("zayıf test: " + String.join("; ", weak));
                    }
                    attempts.add(new Attempt(number, label, lastProblem));
                    if (passed && !isWeak) {
                        return new TargetResult(target, Outcome.ADDED, "", test.path(), null, result.testCount(),
                            List.of(), attempts, requests, notes(target, attempts, lastCode));
                    }
                    if (passed && weakReported) {
                        return finish(target, Outcome.REJECTED, STILL_WEAK, test, lastCode, attempts, requests);
                    }
                    if (isWeak && !weakReported) {
                        weakReported = true;
                        limit = Math.max(limit, number + 1);
                    }
                }
            }

            SecretRedactor.Redacted problem = SecretRedactor.redact(lastProblem); // hata çıktısında da değer geçebilir
            String correction = PromptBuilder.correction(problem.text());
            conversation.add(new Message(true, reply));
            conversation.add(new Message(false, correction));
            sent.add(SentItem.of("(modelin " + number + ". yanıtı)", reply, 0));
            sent.add(SentItem.of("(" + number + ". denemenin hata çıktısı, kısaltılmış)", correction, problem.count()));
        }

        String afterSplit = "";
        Optional<MethodSplitter.Split> split = lastResult == null ? Optional.empty()
            : MethodSplitter.split(lastCode, lastResult.failedMethods());
        if (split.isPresent()) {
            // Zayıflık yalnızca kalacak metotlarda aranır; silinen doğrulama ise sınıfın tamamında
            if (fewerAssertions || !WeakTestCheck.problems(split.get().kept(), 0).isEmpty()) {
                return finish(target, Outcome.REJECTED, STILL_WEAK, test, lastCode, attempts, requests);
            }
            progress.accept("geçmeyen metotlar ayrılıyor: " + String.join(", ", split.get().names()));
            TestRunner.Result rest = tryOut(test, split.get().kept(), true);
            if (rest.kind() == Kind.PASSED) {
                String file = files.saveRejected(test, separatedFile(split.get(), lastResult), timestamp + "-ayrilan");
                return new TargetResult(target, Outcome.ADDED, "", test.path(), file, rest.testCount(),
                    split.get().names(), attempts, requests, notes(target, attempts, split.get().kept()));
            }
            afterSplit = "; geçmeyen metotlar ayrılınca kalanlar da geçmedi (" + rest.kind().label + ")";
        }

        boolean assertion = lastResult != null && lastResult.kind() == Kind.ASSERTION_FAILED;
        String reason = assertion
            ? "Test derlendi ama assert başarısız: test mi yanlış, kod mu, insan karar vermeli"
            : attempts.size() + " denemede geçerli bir test üretilemedi: " + attempts.getLast().result();
        return finish(target, assertion ? Outcome.POSSIBLE_BUG : Outcome.REJECTED, reason + afterSplit, test, lastCode,
            attempts, requests);
    }

    private static String separatedFile(MethodSplitter.Split split, TestRunner.Result result) {
        String note = Outcome.POSSIBLE_BUG.label + "\nGeçmeyen test metotları: " + String.join(", ", split.names())
            + "\nGeçen metotlar projeye eklendi. Test mi yanlış, kod mu: insan karar vermeli.\n\n" + result.details();
        return note.lines().map(line -> ("// " + line).stripTrailing()).collect(Collectors.joining("\n")) + "\n\n"
            + split.separated();
    }

    /** Testi yazar ve çalıştırır; geçmezse, zayıfsa (veya çalıştırma kesilirse) dosyayı kod tabanından çıkarır. */
    private TestRunner.Result tryOut(Target test, String code, boolean strong)
            throws IOException, InterruptedException {
        try {
            files.writeTest(test, code);
            progress.accept("test çalıştırılıyor");
            TestRunner.Result result = runner.runSingle(test);
            progress.accept("test sonucu: " + result.kind().label);
            if (result.kind() == Kind.PASSED && strong) {
                files.keepTest();
            }
            return result;
        } finally {
            files.discardPendingTest();
        }
    }

    private TargetResult finish(ClassCoverage target, Outcome outcome, String reason, Target test, String code,
                                List<Attempt> attempts, List<Request> requests) throws IOException {
        // Karar verilmeden kesilen denemenin kodu ayrı ekle saklanır: ret kaydı sayılmaz, sınıf yine hedef olabilir
        boolean unfinished = outcome == Outcome.NO_REPLY || outcome.stopsRun();
        String saved = code != null || unfinished ? code
            : "package " + test.packageName() + ";\n\n// " + reason + "\n"; // kod gelmese de ret kaydı kalsın
        String rejectedFile = saved == null ? null
            : files.saveRejected(test, saved, timestamp + (unfinished ? "-yarim" : ""));
        return new TargetResult(target, outcome, reason, null, rejectedFile, 0, List.of(), attempts, requests, List.of());
    }

    /** Eklenen testte insanın özellikle bakması gereken durumlar. */
    private static List<String> notes(ClassCoverage target, List<Attempt> attempts, String code) {
        List<String> notes = new ArrayList<>();
        if (attempts.stream().anyMatch(a -> a.result().startsWith(Kind.ASSERTION_FAILED.label))) {
            notes.add("Önceki bir denemede assert başarısız oldu. Model beklenen değeri koda uydurmuş olabilir; "
                + "deneme ayrıntısına bakın.");
        }
        if (target.packageName().matches("com\\.casfms\\.(calc|route)(\\..*)?")) {
            notes.add("Hesaplama/rota testi: beklenen değerleri Baki onaylamalı (test oracle kuralı).");
        }
        List<String> suspects = TautologyCheck.suspects(code);
        if (!suspects.isEmpty()) {
            notes.add("Olası totoloji: " + String.join(", ", suspects) + ". Beklenen değerlerin hepsi taklidin (mock) "
                + "döndürdüğü değerden geliyor; test gerçek davranışı doğrulamıyor olabilir.");
        }
        return notes;
    }
}
