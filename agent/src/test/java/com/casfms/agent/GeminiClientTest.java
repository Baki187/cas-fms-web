package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.casfms.agent.LlmClient.LlmException;
import com.casfms.agent.LlmClient.Message;
import com.casfms.agent.LlmClient.Problem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

/** Gerçek ağ yerine bu makinede açılan taklit HTTP sunucusu kullanılır. */
class GeminiClientTest {

    private static final String KEY = "gizli-anahtar-123";
    private static final String OK = """
        {"candidates":[{"finishReason":"STOP","content":{"parts":[
          {"text":"düşünce","thought":true},{"text":"merhaba "},{"text":"dünya"}]}}]}""";
    private static final String QUOTA = "{\"error\":{\"message\":\"Quota exceeded for " + KEY + "\"}}";

    private record Reply(int status, String body) {
    }

    private record Received(String path, String query, String key, String body) {
    }

    private final Deque<Reply> replies = new ArrayDeque<>();
    private final List<Received> received = Collections.synchronizedList(new ArrayList<>());
    private final CountDownLatch release = new CountDownLatch(1);
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final List<String> progress = new ArrayList<>();
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            received.add(new Received(exchange.getRequestURI().getPath(), exchange.getRequestURI().getQuery(),
                exchange.getRequestHeaders().getFirst("x-goog-api-key"), body));
            Reply reply = replies.poll();
            if (reply == null) { // yanıt tanımlı değil: istemci zaman aşımına düşene kadar beklet
                try {
                    release.await();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                exchange.close();
                return;
            }
            byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(reply.status(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        release.countDown();
        server.stop(0);
        executor.shutdownNow();
    }

    private GeminiClient client(Duration timeout) {
        URI address = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        return new GeminiClient(address, KEY, "gemini-3.8-flash", timeout, List.of(Duration.ZERO, Duration.ZERO),
            progress::add);
    }

    private String generate() throws LlmException, InterruptedException {
        return client(Duration.ofSeconds(10)).generate("kurallar",
            List.of(new Message(false, "soru"), new Message(true, "yanıt"), new Message(false, "düzelt")));
    }

    @Test
    @DisplayName("200: metin parçaları birleştirilir, düşünce parçaları atılır")
    void successReturnsText() throws Exception {
        replies.add(new Reply(200, OK));
        assertEquals("merhaba dünya", generate());
    }

    @Test
    @DisplayName("Anahtar yalnızca başlıkta; adres, sorgu ve gövdede yok. Gövde generateContent biçiminde")
    void requestFormat() throws Exception {
        replies.add(new Reply(200, OK));
        generate();

        Received request = received.getFirst();
        assertEquals("/v1beta/models/gemini-3.8-flash:generateContent", request.path());
        assertNull(request.query());
        assertEquals(KEY, request.key());
        assertFalse(request.body().contains(KEY));
        JsonNode body = new ObjectMapper().readTree(request.body());
        assertEquals("kurallar", body.at("/systemInstruction/parts/0/text").asText());
        assertEquals("user", body.at("/contents/0/role").asText());
        assertEquals("model", body.at("/contents/1/role").asText());
        assertEquals("düzelt", body.at("/contents/2/parts/0/text").asText());
        assertEquals("LOW", body.at("/generationConfig/thinkingConfig/thinkingLevel").asText());
    }

    @Test
    @DisplayName("429 sonrası yeniden denenir")
    void retriesAfterQuotaError() throws Exception {
        replies.add(new Reply(429, QUOTA));
        replies.add(new Reply(429, QUOTA));
        replies.add(new Reply(200, OK));

        assertEquals("merhaba dünya", generate());
        assertEquals(3, received.size());
    }

    @Test
    @DisplayName("Sürekli 429: 3 denemeden sonra vazgeçilir, anahtar hata mesajında görünmez")
    void givesUpAfterThreeAttempts() {
        for (int i = 0; i < 5; i++) {
            replies.add(new Reply(429, QUOTA));
        }
        LlmException error = assertThrows(LlmException.class, this::generate);

        assertEquals(3, received.size());
        assertEquals(Problem.QUOTA, error.problem());
        assertTrue(error.getMessage().contains("429"));
        assertFalse(error.getMessage().contains(KEY));
    }

    @Test
    @DisplayName("Varsayılan beklemeler artar ve toplam 3 denemeye izin verir")
    void defaultBackoffIncreases() {
        assertEquals(2, GeminiClient.BACKOFF.size());
        assertTrue(GeminiClient.BACKOFF.get(1).compareTo(GeminiClient.BACKOFF.get(0)) > 0);
        assertEquals(Duration.ofSeconds(180), GeminiClient.TIMEOUT);
    }

    @Test
    @DisplayName("Diğer hatalar (400) yeniden denenmez")
    void doesNotRetryClientErrors() {
        replies.add(new Reply(400, "{\"error\":{\"message\":\"API key not valid\"}}"));

        LlmException error = assertThrows(LlmException.class, this::generate);
        assertEquals(Problem.REFUSED, error.problem());
        assertTrue(error.getMessage().contains("API key not valid"));
        assertEquals(1, received.size());
    }

    @Test
    @DisplayName("5xx sonrası yeniden denenir; ilerleme satırları yazılır")
    void retriesAfterServerErrors() throws Exception {
        replies.add(new Reply(500, "{}"));
        replies.add(new Reply(504, "bozuk"));
        replies.add(new Reply(200, OK));

        assertEquals("merhaba dünya", generate());
        assertEquals(3, received.size());
        assertEquals(3, progress.stream().filter(p -> p.matches("Gemini'ye istek gönderildi \\(\\d+,\\d KB\\)")).count());
        assertTrue(progress.stream().anyMatch(p -> p.contains("tekrar 2/2")));
        assertTrue(progress.getLast().matches("yanıt alındı \\(\\d+ sn\\)"));
        assertTrue(progress.stream().noneMatch(p -> p.contains(KEY)));
    }

    @Test
    @DisplayName("Sürekli 503: 3 denemeden sonra 'ulaşılamadı' sayılır")
    void serverErrorIsUnavailable() {
        for (int i = 0; i < 3; i++) {
            replies.add(new Reply(503, "{\"error\":{\"message\":\"overloaded\"}}"));
        }
        assertEquals(Problem.UNAVAILABLE, assertThrows(LlmException.class, this::generate).problem());
        assertEquals(3, received.size());
    }

    @Test
    @DisplayName("Sunucuya bağlanılamazsa 'ulaşılamadı' sayılır")
    void connectionErrorIsUnavailable() {
        server.stop(0);
        assertEquals(Problem.UNAVAILABLE, assertThrows(LlmException.class, this::generate).problem());
    }

    @Test
    @DisplayName("Zaman aşımı: 2 tekrardan sonra vazgeçilir")
    void timesOut() {
        LlmException error = assertThrows(LlmException.class,
            () -> client(Duration.ofMillis(500)).generate("k", List.of(new Message(false, "s"))));
        assertEquals(Problem.UNAVAILABLE, error.problem());
        assertTrue(error.getMessage().contains("zaman aşımı"));
        assertTrue(error.getMessage().contains("3 deneme"));
        assertEquals(3, received.size());
    }

    @Test
    @DisplayName("Yarım kalan (MAX_TOKENS) veya engellenen yanıt kabul edilmez")
    void incompleteRepliesAreErrors() {
        replies.add(new Reply(200, OK.replace("STOP", "MAX_TOKENS")));
        replies.add(new Reply(200, "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}"));

        LlmException error = assertThrows(LlmException.class, this::generate);
        assertEquals(Problem.BAD_REPLY, error.problem());
        assertTrue(error.getMessage().contains("MAX_TOKENS"));
        assertTrue(assertThrows(LlmException.class, this::generate).getMessage().contains("SAFETY"));
    }

    @Test
    @DisplayName("Geçersiz karakterli anahtar, değeri yazılmadan reddedilir")
    void invalidKeyIsNotLeaked() {
        var error = assertThrows(IllegalArgumentException.class, () -> new GeminiClient(GeminiClient.GOOGLE,
            "gizli\nanahtar", "gemini-3.8-flash", Duration.ofSeconds(1), List.of(), message -> { }));
        assertFalse(error.getMessage().contains("gizli"));
    }
}
