package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.util.SecretRedactor;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public final class HttpTelegramClient implements TelegramClient {

    private static final Logger log = LoggerFactory.getLogger(HttpTelegramClient.class);
    private static final int TIMEOUT_MS = 15_000;

    private final AppConfig config;

    public HttpTelegramClient(AppConfig config) {
        this.config = config;
    }

    @Override
    public boolean sendHtml(String text) {
        String token = config.getTelegramBotToken();
        if (token.contains("=") || token.startsWith("TELEGRAM_")) {
            log.error("TELEGRAM_BOT_TOKEN looks malformed. Use the raw token only.");
            return false;
        }
        String apiUrl = "https://api.telegram.org/bot" + token + "/sendMessage";
        try {
            Connection.Response response = Jsoup.connect(apiUrl)
                    .method(Connection.Method.POST)
                    .ignoreContentType(true)
                    .ignoreHttpErrors(true)
                    .timeout(TIMEOUT_MS)
                    .data("chat_id", config.getTelegramChatId())
                    .data("text", text)
                    .data("parse_mode", "HTML")
                    .execute();

            if (response.statusCode() != 200) {
                log.warn("Telegram API responded with {}: {}",
                        response.statusCode(),
                        SecretRedactor.redact(response.body(), token));
                return false;
            }
            return true;
        } catch (IOException e) {
            log.warn("Failed to send Telegram message: {}", SecretRedactor.redact(e.getMessage(), token));
            return false;
        }
    }
}
