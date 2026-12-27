package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.casfms.agent.LlmClient.LlmException;
import com.casfms.agent.LlmClient.Problem;

class FallbackClientTest {

    /** Sırayla yanıt (String) veya hata (LlmException) veren taklit model. */
    private static final class FakeModel implements LlmClient {
        private final Deque<Object> replies;
        private int calls;

        FakeModel(Object... replies) {
            this.replies = new ArrayDeque<>(List.of(replies));
        }

        @Override
        public String generate(String system, List<Message> conversation) throws LlmException {
            calls++;
            Object reply = replies.remove();
            if (reply instanceof LlmException error) {
                throw error;
            }
            return (String) reply;
        }
    }

    private final List<String> progress = new ArrayList<>();

    private FallbackClient client(FakeModel primary, FakeModel fallback) {
        return new FallbackClient(primary, "ana", fallback, "yedek-model", progress::add);
    }

    private static LlmException error(Problem problem) {
        return new LlmException(problem, "hata " + problem);
    }

    @Test
    @DisplayName("Ana model yanıt verirse yedek hiç çağrılmaz")
    void primaryIsPreferred() throws Exception {
        FakeModel fallback = new FakeModel();
        FallbackClient client = client(new FakeModel("yanıt"), fallback);

        assertEquals("yanıt", client.generate("s", List.of()));
        assertEquals(0, fallback.calls);
        assertEquals("ana", client.usedModels());
    }

    @Test
    @DisplayName("Ana model 503/zaman aşımı verirse yedeğe geçilir ve orada kalınır; model adı raporda belli olur")
    void switchesToFallbackAndStays() throws Exception {
        FakeModel primary = new FakeModel("bir", error(Problem.UNAVAILABLE));
        FallbackClient client = client(primary, new FakeModel("iki", "üç"));

        assertEquals("bir", client.generate("s", List.of()));
        assertEquals("iki", client.generate("s", List.of()));
        assertEquals("üç", client.generate("s", List.of()));

        assertEquals(2, primary.calls);
        assertEquals("ana, sonra yedek-model (yedek)", client.usedModels());
        assertTrue(progress.getLast().contains("yedek modele geçiliyor: yedek-model"));
    }

    @Test
    @DisplayName("İlk istekte geçilirse yalnızca yedeğin yanıt verdiği yazılır")
    void reportsThatPrimaryNeverReplied() throws Exception {
        FallbackClient client = client(new FakeModel(error(Problem.UNAVAILABLE)), new FakeModel("yanıt"));
        client.generate("s", List.of());
        assertEquals("ana yanıt vermedi, yedek-model (yedek)", client.usedModels());
    }

    @ParameterizedTest
    @EnumSource(value = Problem.class, names = "UNAVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Kota, geçersiz anahtar ve kullanılamayan yanıtta yedeğe geçilmez")
    void otherProblemsDoNotSwitch(Problem problem) {
        FakeModel fallback = new FakeModel();
        FallbackClient client = client(new FakeModel(error(problem)), fallback);

        assertEquals(problem, assertThrows(LlmException.class, () -> client.generate("s", List.of())).problem());
        assertEquals(0, fallback.calls);
    }

    @ParameterizedTest
    @EnumSource(value = Problem.class, names = "BAD_REPLY", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Yedek de yanıt vermezse sonuç 'ulaşılamadı' sayılır; mesajda iki modelin hatası da var")
    void bothModelsFail(Problem fallbackProblem) {
        FallbackClient client = client(new FakeModel(error(Problem.UNAVAILABLE)), new FakeModel(error(fallbackProblem)));

        LlmException error = assertThrows(LlmException.class, () -> client.generate("s", List.of()));

        assertEquals(TargetResult.Outcome.UNREACHABLE, TargetResult.Outcome.of(error.problem()));
        assertTrue(error.getMessage().contains("ana: hata UNAVAILABLE"));
        assertTrue(error.getMessage().contains("yedek yedek-model: hata " + fallbackProblem));
    }
}
