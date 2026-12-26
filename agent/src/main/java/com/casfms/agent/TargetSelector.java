package com.casfms.agent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.casfms.agent.Coverage.ClassCoverage;

/** Hedef sınıfları seçer: en çok dal kaçıran önce, eşitlikte en çok satır kaçıran. */
public final class TargetSelector {

    private static final Pattern EXCLUDED = Pattern.compile(
        "com\\.casfms\\.(dto|config|aigen)\\..*|com\\.casfms\\.CasFmsApplication");

    private static final Comparator<ClassCoverage> MOST_MISSED_FIRST = Comparator
        .comparingInt((ClassCoverage c) -> c.counts().missedBranches())
        .thenComparingInt(c -> c.counts().missedLines()).reversed()
        .thenComparing(ClassCoverage::fullName);

    private TargetSelector() {
    }

    /** Sıralamada önde olduğu hâlde seçilmeyen sınıf ve nedeni. */
    public record Skipped(String className, String reason) {
    }

    public record Selection(List<ClassCoverage> targets, List<Skipped> skipped) {
    }

    /** @param obstacle sınıf için test üretilmesine engel varsa nedenini döndürür */
    public static Selection select(Coverage coverage, int maxTargets,
                                   Function<ClassCoverage, Optional<String>> obstacle) {
        List<ClassCoverage> targets = new ArrayList<>();
        List<Skipped> skipped = new ArrayList<>();
        List<ClassCoverage> candidates = coverage.classes().values().stream()
            .filter(c -> c.counts().missedBranches() + c.counts().missedLines() > 0)
            .filter(c -> !EXCLUDED.matcher(c.fullName()).matches())
            .sorted(MOST_MISSED_FIRST)
            .toList();
        for (ClassCoverage candidate : candidates) {
            if (targets.size() == maxTargets) {
                break;
            }
            Optional<String> reason = obstacle.apply(candidate);
            if (reason.isPresent()) {
                skipped.add(new Skipped(candidate.fullName(), reason.get()));
            } else {
                targets.add(candidate);
            }
        }
        return new Selection(targets, skipped);
    }
}
