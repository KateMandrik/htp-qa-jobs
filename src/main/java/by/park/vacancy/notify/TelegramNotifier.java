package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.vacancy.AutomationDetector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class TelegramNotifier {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotifier.class);
    private static final int TELEGRAM_MAX_MESSAGE_LENGTH = 4096;
    private static final int PAUSE_MS = 300;

    private final AppConfig config;
    private final TelegramClient telegramClient;
    private final VacancyMessageBuilder messageBuilder;

    public TelegramNotifier(AppConfig config, TelegramClient telegramClient, AutomationDetector automationDetector) {
        this.config = config;
        this.telegramClient = telegramClient;
        this.messageBuilder = new VacancyMessageBuilder(TELEGRAM_MAX_MESSAGE_LENGTH, automationDetector);
    }

    /**
     * Publishes the full current match list when at least one vacancy is new.
     * New and automation roles are highlighted in the message body.
     *
     * @return {@code true} when nothing needed to be sent or every message was delivered
     */
    public boolean notifyNewVacancies(List<VacancyResult> results) {
        if (!config.isTelegramEnabled()) {
            return true;
        }
        if (!config.isTelegramConfigured()) {
            log.warn("Telegram enabled but bot token or chat id is missing; skipping notifications");
            return false;
        }

        long newCount = results.stream().filter(VacancyResult::isNew).count();
        if (results.isEmpty() || newCount == 0) {
            log.info("No new vacancies; skipping Telegram");
            return true;
        }

        List<String> messages = messageBuilder.build(results);
        int ok = 0;
        for (String text : messages) {
            if (telegramClient.sendHtml(text)) {
                ok++;
            }
            pause();
        }
        if (ok < messages.size()) {
            log.error("Telegram delivered {}/{} message(s); check TELEGRAM_BOT_TOKEN / TELEGRAM_CHAT_ID",
                    ok, messages.size());
            return false;
        }
        log.info("Sent {} Telegram message(s) for {} vacancy record(s), {} new",
                messages.size(), results.size(), newCount);
        return true;
    }

    private static void pause() {
        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
