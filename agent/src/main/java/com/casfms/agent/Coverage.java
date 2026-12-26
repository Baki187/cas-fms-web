package com.casfms.agent;

import java.util.List;
import java.util.Map;

/** Bir JaCoCo raporunun agent'a gereken kısmı. Anahtarlar: paket adı ve üst düzey sınıfın tam adı. */
public record Coverage(Counts total, Map<String, Counts> packages, Map<String, ClassCoverage> classes) {

    /** Kaçırılan ve kapsanan satır/dal sayıları. */
    public record Counts(int missedLines, int coveredLines, int missedBranches, int coveredBranches) {

        public double linePercent() {
            return percent(missedLines, coveredLines);
        }

        public double branchPercent() {
            return percent(missedBranches, coveredBranches);
        }

        /** Ölçülecek satır/dal yoksa eksik de yoktur: 100. */
        private static double percent(int missed, int covered) {
            return missed + covered == 0 ? 100 : 100.0 * covered / (missed + covered);
        }
    }

    /** Bir satırdaki dallardan kaçının kapsanmadığı; missed == total ise hiçbiri. */
    public record BranchGap(int line, int missed, int total) {
    }

    /** İç sınıflar dahil bir kaynak dosyanın kapsamı. */
    public record ClassCoverage(String packageName, String simpleName, Counts counts,
                                List<Integer> uncoveredLines, List<BranchGap> branchGaps) {

        public String fullName() {
            return packageName + "." + simpleName;
        }
    }
}
