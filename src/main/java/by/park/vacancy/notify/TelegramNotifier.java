package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.model.VacancyResult;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class TelegramNotifier {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotifier.class);
    private static final int TELEGRAM_MAX_MESSAGE_LENGTH = 4096;
    private static final int PAUSE_MS = 300;

    private final AppConfig config;

    public TelegramNotifier(AppConfig config) {
        this.config = config;
    }

    public void notifyNewVacancies(List<VacancyResult> results) {
        if (!config.isTelegramEnabled()) {
            return;
        }
        if (!config.isTelegramConfigured()) {
            log.warn("Telegram enabled but bot token or chat id is missing; skipping notifications");
            return;
        }

        List<VacancyResult> toPublish = results.stream().filter(VacancyResult::isNew).toList();
        if (toPublish.isEmpty()) {
            log.info("No new vacancies; skipping Telegram");
            return;
        }

        String header = "🆕 <b>Новые QA-вакансии</b> (" + toPublish.size() + ")";
        sendPlainMessage(header);

        List<String> messages = buildMessages(toPublish);
        dispatchMessages(messages);
        log.info("Sent {} Telegram message(s) for {} new vacancy record(s)", messages.size(), toPublish.size());
    }

    List<String> buildMessages(List<VacancyResult> newEntries) {
        List<String> messages = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();

        for (VacancyResult entry : newEntries) {
            String block = formatVacancyBlock(entry, entry.isNew());
            if (block.length() > TELEGRAM_MAX_MESSAGE_LENGTH) {
                flush(buffer, messages);
                messages.add(block.substring(0, TELEGRAM_MAX_MESSAGE_LENGTH));
                continue;
            }
            if (buffer.length() > 0 && buffer.length() + 2 + block.length() > TELEGRAM_MAX_MESSAGE_LENGTH) {
                flush(buffer, messages);
            }
            if (buffer.length() > 0) {
                buffer.append("\n\n");
            }
            buffer.append(block);
        }
        flush(buffer, messages);
        return messages;
    }

    private static void flush(StringBuilder buffer, List<String> messages) {
        if (buffer.length() > 0) {
            messages.add(buffer.toString());
            buffer.setLength(0);
        }
    }

    private void dispatchMessages(List<String> messages) {
        for (String text : messages) {
            sendPlainMessage(text);
            pause();
        }
    }

    private void sendPlainMessage(String text) {
        String apiUrl = "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/sendMessage";
        try {
            Connection.Response response = Jsoup.connect(apiUrl)
                    .method(Connection.Method.POST)
                    .ignoreContentType(true)
                    .timeout(15_000)
                    .data("chat_id", config.getTelegramChatId())
                    .data("text", text)
                    .data("parse_mode", "HTML")
                    .execute();

            if (response.statusCode() != 200) {
                log.warn("Telegram API responded with {}: {}", response.statusCode(), response.body());
            }
        } catch (IOException e) {
            log.warn("Failed to send Telegram message: {}", e.getMessage());
        }
    }

    String formatVacancyBlock(VacancyResult entry, boolean isNew) {
        String title = isNew ? "🔥 <b>NEW</b> · новая QA-вакансия" : "📋 <b>QA-совпадение</b>";
        return title + "\n"
                + "🏢 <b>Компания:</b> " + escapeHtml(entry.getCompanyName()) + "\n"
                + "💼 <b>Вакансия:</b> " + escapeHtml(entry.getJobTitle()) + "\n"
                + "🎯 <b>Приоритет:</b> " + escapeHtml(entry.getPriority()) + "\n"
                + "🔑 <b>Совпадение:</b> " + escapeHtml(entry.getMatchedKeywords()) + "\n"
                + "🔗 <a href=\"" + escapeAttribute(entry.getVacancyUrl()) + "\">Открыть вакансию</a>";
    }

    static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    static String escapeAttribute(String url) {
        if (url == null) {
            return "";
        }
        return escapeHtml(url).replace("\"", "&quot;");
    }

    private static void pause() {
        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}