package com.casfms.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.casfms.agent.Coverage.Counts;
import com.casfms.agent.PromptBuilder.Prompt;
import com.casfms.agent.PromptBuilder.SentItem;
import com.casfms.agent.TargetResult.Attempt;
import com.casfms.agent.TargetResult.Outcome;
import com.casfms.agent.TargetResult.Request;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/** agent/reports altındaki dosyaları yazar. */
public final class ReportWriter {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");
    private static final String HISTORY_HEADER = """
        # AI Agent çalıştırma kaydı

        Her çalıştırma sona bir satır ekler; eski satırlar değiştirilmez.

        | Tarih | Model | Hedef | Eklenen test | Satır kapsamı | Dal kapsamı |
        |---|---|---:|---:|---|---|
        """;

    private final Path folder;

    public ReportWriter(Path folder) {
        this.folder = folder;
    }

    public void write(RunReport report) throws IOException {
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("agent-report.md"), markdown(report));
        new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT)
            .writeValue(folder.resolve("agent-report.json").toFile(), json(report));
        appendHistory(report);
    }

    private void appendHistory(RunReport report) throws IOException {
        Path history = folder.resolve("history.md");
        if (!Files.exists(history)) {
            Files.writeString(history, HISTORY_HEADER);
        }
        Counts before = report.before().total();
        Counts after = report.after() == null ? null : report.after().total();
        Files.writeString(history, "| %s | %s | %d | %d (%d sınıf)%s | %s | %s |\n".formatted(report.date(), report.model(),
            report.results().size(), report.addedTests(), report.addedClasses(),
            report.separatedTests() == 0 ? "" : ", " + report.separatedTests() + " metot ayrıldı", lines(before, after),
            branches(before, after)), StandardOpenOption.APPEND);
    }

    static String markdown(RunReport report) {
        StringBuilder md = new StringBuilder();
        Counts before = report.before().total();
        Counts after = report.after() == null ? null : report.after().total();
        md.append("# AI Agent raporu\n\n| | |\n|---|---|\n")
            .append(row("Tarih", report.date()))
            .append(row("Model", report.model()))
            .append(row("Hedef sayısı", report.results().size()))
            .append(row("Eklenen test", report.addedTests() + " (" + report.addedClasses() + " sınıf)"))
            .append(row("Ayrılan test metodu", report.separatedTests()))
            .append(row("Genel satır kapsamı", lines(before, after)))
            .append(row("Genel dal kapsamı", branches(before, after)))
            .append(row("`mvnw verify`", verifyStatus(report)))
            .append(row("Testsiz gereksinim",
                report.untestedRequirements() == null ? "okunamadı" : report.untestedRequirements()));

        md.append("\n## Özet\n\n| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |\n"
            + "|---|---|---:|---:|---:|---|---|\n");
        for (TargetResult result : report.results()) {
            Counts was = report.beforeOf(result);
            Counts now = report.afterOf(result);
            md.append(row("`" + result.target().simpleName() + "`", result.outcome().label, result.attempts().size(),
                result.testCount(), result.separated().size(), lines(was, now), branches(was, now)));
        }

        if (report.verify() != null && !report.verify().passed()) {
            md.append("\n## Son doğrulama kaldı\n\n").append(report.verify().coverageMeasured() ? ""
                : "Kapsam raporu üretilmediği için sonraki kapsam ölçülemedi.\n\n").append(block(report.verify().details()));
        }
        List<TargetResult> bugs = report.results().stream().filter(TargetResult::needsHumanDecision).toList();
        if (!bugs.isEmpty()) {
            md.append("\n## ").append(Outcome.POSSIBLE_BUG.label).append("\n\n");
            bugs.forEach(r -> md.append("- `").append(r.target().fullName()).append("`: `").append(r.rejectedFile())
                .append('`').append(r.separated().isEmpty() ? "" : " (" + names(r) + ")").append('\n'));
        }

        md.append("\n## Hedefler\n");
        report.results().forEach(result -> appendTarget(md, report, result));

        md.append("\n## Gemini'ye gönderilenler\n\nHer istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. "
            + "Gizlenen değerler (parola, anahtar ...) `" + SecretRedactor.PLACEHOLDER + "` olarak gönderilir; burada yalnızca sayıları yazar.\n\n"
            + "| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |\n|---|---:|---|---:|---:|\n");
        for (TargetResult result : report.results()) {
            for (Request request : result.requests()) {
                for (SentItem item : request.sent()) {
                    md.append(row(result.target().simpleName(), request.number(), item.name(), item.bytes(),
                        item.redacted()));
                }
                md.append(row(result.target().simpleName(), request.number(), "**İstek toplamı**",
                    request.sent().stream().mapToInt(SentItem::bytes).sum(), "**" + request.redactedValues() + "**"));
            }
        }

        md.append("\n## Paketlere göre kapsam (önce → sonra)\n\n| Paket | Satır | Dal |\n|---|---|---|\n");
        report.packagesBefore().forEach((name, was) -> {
            Counts now = report.after() == null ? null : report.after().packages().get(name);
            md.append(row(name, lines(was, now), branches(was, now)));
        });
        if (!report.skipped().isEmpty()) {
            md.append("\n## Sırada olup atlanan sınıflar\n\n");
            report.skipped().forEach(s -> md.append("- `").append(s.className()).append("`: ").append(s.reason()).append('\n'));
        }
        return md.toString();
    }

    private static String verifyStatus(RunReport report) {
        if (report.verify() == null) {
            return "test eklenmedi, verify atlandı";
        }
        return report.verify().passed() ? "geçti" : "**KALDI**";
    }

    private static void appendTarget(StringBuilder md, RunReport report, TargetResult result) {
        md.append("\n### ").append(result.target().fullName()).append("\n\n")
            .append("- Sonuç: **").append(result.outcome().label).append("**");
        if (!result.reason().isEmpty()) {
            md.append(" (").append(result.reason()).append(')');
        }
        md.append('\n');
        if (result.testFile() != null) {
            md.append("- Test dosyası: `").append(result.testFile()).append("` (").append(result.testCount())
                .append(" test)\n");
        }
        if (!result.separated().isEmpty()) {
            md.append("- Ayrılan metotlar (").append(result.separated().size()).append("): ").append(names(result))
                .append(". **").append(Outcome.POSSIBLE_BUG.label).append("**\n");
        }
        if (result.rejectedFile() != null) {
            md.append("- Saklanan kod: `").append(result.rejectedFile()).append("`\n");
        }
        Counts was = report.beforeOf(result);
        Counts now = report.afterOf(result);
        md.append("- Satır kapsamı: ").append(lines(was, now)).append("; dal kapsamı: ").append(branches(was, now))
            .append('\n');
        report.warnings(result).forEach(warning -> md.append("- **Dikkat: ").append(warning).append("**\n"));
        md.append("\nÖnceki eksikler:\n\n").append(PromptBuilder.describeGaps(result.target())).append("\nDenemeler:\n\n");
        for (Attempt attempt : result.attempts()) {
            md.append(attempt.number()).append(". ").append(attempt.result()).append('\n');
            if (!attempt.details().isEmpty()) {
                md.append('\n').append(block(attempt.details()).indent(3)).append('\n');
            }
        }
    }

    private static String names(TargetResult result) {
        return "`" + String.join("`, `", result.separated()) + "`";
    }

    private static Map<String, Object> json(RunReport report) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("date", report.date());
        root.put("model", report.model());
        root.put("targetCount", report.results().size());
        root.put("addedTestClasses", report.addedClasses());
        root.put("addedTests", report.addedTests());
        root.put("separatedTests", report.separatedTests());
        root.put("possibleBugs", report.results().stream().filter(TargetResult::needsHumanDecision).count());
        root.put("verifyPassed", report.verify() == null ? null : report.verify().passed());
        root.put("untestedRequirements", report.untestedRequirements());
        root.put("coverageBefore", counts(report.before().total()));
        root.put("coverageAfter", report.after() == null ? null : counts(report.after().total()));
        root.put("targets", report.results().stream().map(result -> {
            Map<String, Object> target = new LinkedHashMap<>();
            target.put("className", result.target().fullName());
            target.put("outcome", result.outcome().name());
            target.put("outcomeLabel", result.outcome().label);
            target.put("reason", result.reason());
            target.put("testFile", result.testFile());
            target.put("rejectedFile", result.rejectedFile());
            target.put("testCount", result.testCount());
            target.put("separatedMethods", result.separated());
            target.put("uncoveredLines", result.target().uncoveredLines());
            target.put("branchGaps", result.target().branchGaps());
            target.put("coverageBefore", counts(report.beforeOf(result)));
            Counts now = report.afterOf(result);
            target.put("coverageAfter", now == null ? null : counts(now));
            target.put("notes", report.warnings(result));
            target.put("attempts", result.attempts());
            target.put("requests", result.requests());
            return target;
        }).toList());
        root.put("skipped", report.skipped());
        return root;
    }

    private static Map<String, Object> counts(Counts counts) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("missedLines", counts.missedLines());
        map.put("coveredLines", counts.coveredLines());
        map.put("linePercent", Math.round(counts.linePercent() * 100) / 100.0);
        map.put("missedBranches", counts.missedBranches());
        map.put("coveredBranches", counts.coveredBranches());
        map.put("branchPercent", Math.round(counts.branchPercent() * 100) / 100.0);
        return map;
    }

    /** Yalnızca --dry-run: gönderilecek istemi dosyaya yazar. */
    static void writePrompt(Path file, Prompt prompt) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "<!-- Gönderilecek dosyalar: " + prompt.sent().stream()
            .map(item -> item.name() + " (" + item.bytes() + " bayt, " + item.redacted() + " değer gizlendi)").collect(Collectors.joining(", ")) + " -->\n\n"
            + "# Sistem talimatı\n\n" + prompt.system() + "\n# Kullanıcı mesajı\n\n" + prompt.user());
    }

    private static String lines(Counts before, Counts after) {
        return change(before.linePercent(), after == null ? null : after.linePercent());
    }

    private static String branches(Counts before, Counts after) {
        return change(before.branchPercent(), after == null ? null : after.branchPercent());
    }

    static String change(double before, Double after) {
        return percent(before) + " → " + (after == null ? "ölçülemedi" : percent(after));
    }

    static String percent(double value) {
        return "%" + String.format(TURKISH, "%.2f", value);
    }

    private static String row(Object... cells) {
        StringBuilder row = new StringBuilder("|");
        for (Object cell : cells) {
            row.append(' ').append(cell).append(" |");
        }
        return row.append('\n').toString();
    }

    private static String block(String text) {
        return "```text\n" + text.replace("```", "'''") + "\n```\n";
    }
}
