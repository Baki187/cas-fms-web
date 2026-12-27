package com.casfms.agent;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Gemini REST API (generateContent). Anahtar yalnızca x-goog-api-key başlığında bulunur; hiçbir mesaja yazılmaz. */
public final class GeminiClient implements LlmClient {

    public static final URI GOOGLE = URI.create("https://generativelanguage.googleapis.com/");
    public static final Duration TIMEOUT = Duration.ofSeconds(180);
    /** 429, 5xx ve zaman aşımı sonrası beklemeler: en fazla 2 tekrar. */
    public static final List<Duration> BACKOFF = List.of(Duration.ofSeconds(20), Duration.ofSeconds(60));

    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final URI baseUri;
    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final List<Duration> backoff;
    private final Consumer<String> progress;

    public GeminiClient(URI baseUri, String apiKey, String model, Duration timeout, List<Duration> backoff,
                        Consumer<String> progress) {
        // HttpRequest geçersiz başlık değerini hata mesajına yazar; anahtar oraya düşmesin diye önce burada denetlenir
        if (!apiKey.matches("[!-~]+")) {
            throw new IllegalArgumentException("GEMINI_API_KEY geçersiz karakter içeriyor");
        }
        if (!model.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("Model adı geçersiz (GEMINI_MODEL, GEMINI_FALLBACK_MODEL): yalnızca model kodu yazılmalı");
        }
        this.baseUri = baseUri;
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = timeout;
        this.backoff = backoff;
        this.progress = progress;
    }

    @Override
    public String generate(String system, List<Message> conversation) throws LlmException, InterruptedException {
        String body = requestBody(system, conversation);
        for (int attempt = 0; ; attempt++) {
            progress.accept("Gemini'ye istek gönderildi (" + kilobytes(body) + " KB)");
            long start = System.nanoTime();
            String problem;
            Problem kind = Problem.UNAVAILABLE;
            try {
                HttpResponse<String> response = send(body);
                int status = response.statusCode();
                if (status == 200) {
                    progress.accept("yanıt alındı (" + (System.nanoTime() - start) / 1_000_000_000 + " sn)");
                    return text(response.body());
                }
                kind = status == 429 ? Problem.QUOTA : status >= 500 ? Problem.UNAVAILABLE : Problem.REFUSED;
                problem = "Gemini HTTP " + status + (status == 429 ? " (kota aşıldı)" : "") + ": "
                    + errorMessage(response.body());
            } catch (TimeoutException ex) {
                problem = ex.getMessage();
            }
            if (kind == Problem.REFUSED || attempt == backoff.size()) {
                throw new LlmException(kind, problem + (attempt > 0 ? " [" + (attempt + 1) + " deneme yapıldı]" : ""));
            }
            Duration wait = backoff.get(attempt);
            progress.accept(problem);
            progress.accept(wait.toSeconds() + " sn sonra tekrar denenecek (tekrar " + (attempt + 1) + "/"
                + backoff.size() + ")");
            Thread.sleep(wait);
        }
    }

    private static String kilobytes(String body) {
        return String.format(Locale.forLanguageTag("tr-TR"), "%.1f",
            body.getBytes(StandardCharsets.UTF_8).length / 1024.0);
    }

    private HttpResponse<String> send(String body)
            throws LlmException, TimeoutException, InterruptedException {
        HttpRequest request = HttpRequest
            .newBuilder(baseUri.resolve("/v1beta/models/" + model + ":generateContent"))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", apiKey)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        // HttpRequest.timeout yalnızca başlıklar gelene kadar geçerlidir; burada gövde dahil tüm yanıt sınırlanır
        CompletableFuture<HttpResponse<String>> response = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        try {
            return response.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            response.cancel(true);
            throw new TimeoutException("Gemini " + timeout.toSeconds() + " saniye içinde yanıt vermedi (zaman aşımı)");
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof HttpTimeoutException) {
                throw new TimeoutException("Gemini'ye bağlantı kurulamadı (bağlantı zaman aşımı)");
            }
            String reason = ex.getCause() instanceof IOException io ? io.getClass().getSimpleName() : "beklenmeyen hata";
            throw new LlmException(Problem.UNAVAILABLE, "Gemini'ye bağlanılamadı: " + reason);
        }
    }

    private String requestBody(String system, List<Message> conversation) {
        ObjectNode root = JSON.createObjectNode();
        root.putObject("systemInstruction").putArray("parts").addObject().put("text", system);
        var contents = root.putArray("contents");
        for (Message message : conversation) {
            ObjectNode content = contents.addObject().put("role", message.fromModel() ? "model" : "user");
            content.putArray("parts").addObject().put("text", message.text());
        }
        // LOW, Gemini 3 ve sonrasının desteklediği ortak düzeydir (flash-lite varsayılanı MINIMAL; gemini-3.8-flash onu kabul etmez).
        // Gemini 3 öncesi modeller thinkingLevel alanını kabul etmez.
        if (model.matches("gemini-([3-9]|\\d{2,})\\D.*")) {
            root.putObject("generationConfig").putObject("thinkingConfig").put("thinkingLevel", "LOW");
        }
        return root.toString();
    }

    private String text(String body) throws LlmException {
        JsonNode root;
        try {
            root = JSON.readTree(body);
        } catch (JsonProcessingException ex) {
            throw new LlmException(Problem.BAD_REPLY, "Gemini yanıtı okunamadı (geçersiz JSON)");
        }
        JsonNode candidate = root.path("candidates").path(0);
        if (candidate.isMissingNode()) {
            throw new LlmException(Problem.BAD_REPLY, "Gemini aday yanıt üretmedi: "
                + root.path("promptFeedback").path("blockReason").asText("neden belirtilmedi"));
        }
        String finishReason = candidate.path("finishReason").asText("STOP");
        if (!finishReason.equals("STOP")) {
            throw new LlmException(Problem.BAD_REPLY, "Gemini yanıtı tamamlanmadı: " + finishReason);
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (!part.path("thought").asBoolean()) {
                text.append(part.path("text").asText());
            }
        }
        return text.toString();
    }

    private String errorMessage(String body) {
        String message;
        try {
            message = JSON.readTree(body).path("error").path("message").asText("ayrıntı yok");
        } catch (JsonProcessingException ex) {
            message = "ayrıntı yok";
        }
        message = message.replace(apiKey, "***").replaceAll("\\s+", " ");
        return message.length() <= 300 ? message : message.substring(0, 300) + "...";
    }
}
