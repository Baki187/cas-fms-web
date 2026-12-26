package com.casfms.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.casfms.agent.Coverage.Counts;
import com.casfms.agent.TargetSelector.Skipped;

/**
 * Bir çalıştırmanın tüm verisi; agent-report.md ve agent-report.json bundan üretilir.
 *
 * @param untestedRequirements docs/izlenebilirlik.md'deki testsiz REQ sayısı; okunamadıysa null
 * @param verify               sondaki mvnw verify; hiç test eklenmediği için atlandıysa null
 * @param after                sonraki kapsam; ölçülemediyse null
 */
public record RunReport(String date, String model, Integer untestedRequirements, List<Skipped> skipped,
                        List<TargetResult> results, TestRunner.VerifyResult verify, Coverage before, Coverage after) {

    public long addedClasses() {
        return results.stream().filter(r -> r.outcome() == TargetResult.Outcome.ADDED).count();
    }

    public int addedTests() {
        return results.stream().mapToInt(TargetResult::testCount).sum();
    }

    public int separatedTests() {
        return results.stream().mapToInt(result -> result.separated().size()).sum();
    }

    public Counts beforeOf(TargetResult result) {
        return result.target().counts();
    }

    public Counts afterOf(TargetResult result) {
        var coverage = after == null ? null : after.classes().get(result.target().fullName());
        return coverage == null ? null : coverage.counts();
    }

    /** İnsanın özellikle bakması gereken durumlar: üretimdeki notlar ve kapsamı artırmayan test. */
    public List<String> warnings(TargetResult result) {
        List<String> warnings = new ArrayList<>(result.notes());
        Counts was = beforeOf(result);
        Counts now = afterOf(result);
        if (result.outcome() == TargetResult.Outcome.ADDED && now != null) {
            if (was.missedBranches() > 0 && now.coveredBranches() <= was.coveredBranches()) {
                warnings.add("dal kapsamı artmadı");
            } else if (was.equals(now)) {
                warnings.add("test geçti ama kapsamı artırmadı");
            }
        }
        return warnings;
    }

    public Map<String, Counts> packagesBefore() {
        return before.packages();
    }
}
