package com.casfms.agent;

import java.util.List;

/** Dil modeli. Gerçeği {@link GeminiClient}; testlerde taklit edilir. */
public interface LlmClient {

    /** @param fromModel true: modelin önceki yanıtı, false: bizim mesajımız */
    record Message(boolean fromModel, String text) {
    }

    String generate(String system, List<Message> conversation) throws LlmException, InterruptedException;

    /** Neden yanıt alınamadı? Çıkış kodunu ve yedek modele geçişi bu belirler. */
    enum Problem {
        /** Sunucu hatası (5xx), zaman aşımı veya bağlantı sorunu: geçici, yedek model denenir. */
        UNAVAILABLE,
        /** Kota (429): geçici, bizim hatamız değil. */
        QUOTA,
        /** Diğer HTTP hataları (geçersiz anahtar, olmayan model ...): ayarın düzeltilmesi gerekir. */
        REFUSED,
        /** Yanıt geldi ama kullanılamıyor (yarım kaldı, engellendi). */
        BAD_REPLY
    }

    /** Yanıt alınamadı. Mesaj rapora yazılır; anahtar içermez. */
    class LlmException extends Exception {

        private final Problem problem;

        public LlmException(Problem problem, String message) {
            super(message);
            this.problem = problem;
        }

        public Problem problem() {
            return problem;
        }
    }
}
