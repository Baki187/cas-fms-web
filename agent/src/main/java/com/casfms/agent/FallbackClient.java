package com.casfms.agent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Ana model tekrar denemelerden sonra da yanıt vermezse (5xx, zaman aşımı) yedek modele geçer.
 * Geçişten sonra çalıştırmanın sonuna kadar yedekte kalır: yanıt vermeyen modelin beklemeleri her istekte yaşanmasın.
 */
public final class FallbackClient implements LlmClient {

    private final LlmClient primary;
    private final String primaryModel;
    private final LlmClient fallback;
    private final String fallbackModel;
    private final Consumer<String> progress;
    private boolean primaryReplied;
    private String primaryProblem;

    public FallbackClient(LlmClient primary, String primaryModel, LlmClient fallback, String fallbackModel,
                          Consumer<String> progress) {
        this.primary = primary;
        this.primaryModel = primaryModel;
        this.fallback = fallback;
        this.fallbackModel = fallbackModel;
        this.progress = progress;
    }

    @Override
    public String generate(String system, List<Message> conversation) throws LlmException, InterruptedException {
        if (primaryProblem == null) {
            try {
                String reply = primary.generate(system, conversation);
                primaryReplied = true;
                return reply;
            } catch (LlmException ex) {
                if (ex.problem() != Problem.UNAVAILABLE) {
                    throw ex;
                }
                primaryProblem = ex.getMessage();
                progress.accept(primaryProblem);
                progress.accept("yedek modele geçiliyor: " + fallbackModel);
            }
        }
        try {
            return fallback.generate(system, conversation);
        } catch (LlmException ex) {
            // Asıl neden ana modele ulaşılamamasıdır: yedeğin reddi (ör. kaldırılmış model) ayar hatası sayılmaz
            Problem problem = ex.problem() == Problem.REFUSED ? Problem.UNAVAILABLE : ex.problem();
            throw new LlmException(problem, primaryModel + ": " + primaryProblem + "; yedek " + fallbackModel + ": "
                + ex.getMessage());
        }
    }

    /** Rapora yazılacak model adı; yedeğe geçildiyse bunu belirtir. */
    public String usedModels() {
        if (primaryProblem == null) {
            return primaryModel;
        }
        return primaryModel + (primaryReplied ? ", sonra " : " yanıt vermedi, ") + fallbackModel + " (yedek)";
    }
}
