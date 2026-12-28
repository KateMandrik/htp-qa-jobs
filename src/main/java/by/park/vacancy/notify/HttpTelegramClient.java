package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.util.SecretRedactor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class HttpTelegramClient implements TelegramClient {

    private static final Logger log = LoggerFactory.getLogger(HttpTelegramClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final AppConfig config;
    private final HttpClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public HttpTelegramClient(AppConfig config) {
        this.config = config;
        this.client = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .build();
    }

    @Override
    public long sendHtml(String text) {
        JsonNode result = call("sendMessage", payload -> {
            payload.put("chat_id", config.getTelegramChatId());
            payload.put("text", text);
            applyHtmlOptions(payload);
        });
        long messageId = result.path("message_id").asLong(0L);
        if (messageId <= 0L) {
            throw new IllegalStateException("Telegram sendMessage returned no message_id: " + result);
        }
        return messageId;
    }

    @Override
    public void editHtml(long messageId, String text) {
        call("editMessageText", payload -> {
            payload.put("chat_id", config.getTelegramChatId());
            payload.put("message_id", messageId);
            payload.put("text", text);
            applyHtmlOptions(payload);
        });
    }

    private JsonNode call(String method, java.util.function.Consumer<ObjectNode> filler) {
        String token = config.getTelegramBotToken();
        if (token.contains("=") || token.startsWith("TELEGRAM_")) {
            throw new IllegalStateException("TELEGRAM_BOT_TOKEN looks malformed. Use the raw token only.");
        }
        try {
            ObjectNode payload = mapper.createObjectNode();
            filler.accept(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.telegram.org/bot" + token + "/" + method))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = mapper.readTree(response.body());
            if (response.statusCode() != 200 || !root.path("ok").asBoolean(false)) {
                throw new IllegalStateException("Telegram " + method + " HTTP " + response.statusCode()
                        + ": " + SecretRedactor.redact(response.body(), token));
            }
            return root.path("result");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Telegram " + method + " interrupted", e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Telegram {} failed: {}", method, SecretRedactor.redact(e.getMessage(), token));
            throw new IllegalStateException("Telegram " + method + " failed: " + e.getMessage(), e);
        }
    }

    private static void applyHtmlOptions(ObjectNode payload) {
        payload.put("parse_mode", "HTML");
        payload.put("disable_web_page_preview", true);
    }
}
