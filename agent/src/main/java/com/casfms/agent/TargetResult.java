package com.casfms.agent;

import java.util.List;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.PromptBuilder.SentItem;

/**
 * Bir hedefin sonucu.
 *
 * @param testFile     eklenen testin yolu; eklenmediyse null
 * @param rejectedFile saklanan reddedilmiş kodun (veya ayrılan metotların) yolu; yoksa null
 * @param testCount    eklenen test sayısı
 * @param separated    geçmediği için eklenen sınıftan çıkarılan test metotları
 */
public record TargetResult(ClassCoverage target, Outcome outcome, String reason, String testFile, String rejectedFile,
                           int testCount, List<String> separated, List<Attempt> attempts, List<Request> requests, List<String> notes) {

    /** Assert veya çalışma hatası insan kararı bekliyor mu: sınıfın tamamı ya da ayrılan metotlar. */
    public boolean needsHumanDecision() {
        return outcome == Outcome.POSSIBLE_BUG || !separated.isEmpty();
    }

    public enum Outcome {
        ADDED("eklendi"),
        REJECTED("reddedildi"),
        SECURITY_REJECTED("güvenlik nedeniyle reddedildi"),
        POSSIBLE_BUG("OLASI HATA — insan incelemeli"),
        NO_REPLY("üretilemedi (Gemini yanıtı kullanılamadı)"),
        UNREACHABLE("üretilemedi (Gemini'ye ulaşılamadı)"),
        REFUSED("üretilemedi (Gemini isteği reddetti)");

        public final String label;

        Outcome(String label) {
            this.label = label;
        }

        static Outcome of(LlmClient.Problem problem) {
            return switch (problem) {
                case UNAVAILABLE, QUOTA -> UNREACHABLE;
                case REFUSED -> REFUSED;
                case BAD_REPLY -> NO_REPLY;
            };
        }

        /** Gemini'nin kendisi yanıt vermedi: sonraki hedefler de aynı hatayı alır. */
        boolean stopsRun() {
            return this == UNREACHABLE || this == REFUSED;
        }
    }

    public record Attempt(int number, String result, String details) {
    }

    /** @param redactedValues istekte gizlenen değer sayısı */
    public record Request(int number, int redactedValues, List<SentItem> sent) {

        static Request of(int number, List<SentItem> sent) {
            return new Request(number, sent.stream().mapToInt(SentItem::redacted).sum(), List.copyOf(sent));
        }
    }
}
