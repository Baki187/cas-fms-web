package com.casfms.agent;

import java.util.List;

/** Dil modeli. Gerçeği {@link GeminiClient}; testlerde taklit edilir. */
public interface LlmClient {

    /** @param fromModel true: modelin önceki yanıtı, false: bizim mesajımız */
    record Message(boolean fromModel, String text) {
    }

    String generate(String system, List<Message> conversation) throws LlmException, InterruptedException;

    /** Yanıt alınamadı. Mesaj rapora yazılır; anahtar içermez. */
    class LlmException extends Exception {
        public LlmException(String message) {
            super(message);
        }
    }
}
