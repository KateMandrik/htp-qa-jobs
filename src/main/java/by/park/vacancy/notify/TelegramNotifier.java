package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.format.DigestFormatter;
import by.park.vacancy.model.VacancyResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public final class TelegramNotifier {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotifier.class);
    private static final int PAUSE_MS = 1000;

    private final AppConfig config;
    private final TelegramClient telegramClient;
    private final DigestFormatter digestFormatter = new DigestFormatter();

    public TelegramNotifier(AppConfig config, TelegramClient telegramClient) {
        this.config = config;
        this.telegramClient = telegramClient;
    }

    /**
     * Publishes a two-level digest of new vacancies: starter post, group posts, then edited index.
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

        List<VacancyResult> fresh = results.stream().filter(VacancyResult::isNew).toList();
        if (fresh.isEmpty()) {
            log.info("No new vacancies; skipping Telegram");
            return true;
        }

        try {
            List<DigestFormatter.GroupBucket> groups = digestFormatter.group(fresh);
            long mainId = telegramClient.sendHtml(digestFormatter.starterDigest());
            log.info("Posted starter digest message_id={}", mainId);
            pause();

            List<String> links = new ArrayList<>();
            for (DigestFormatter.GroupBucket group : groups) {
                List<String> posts = digestFormatter.formatGroupPosts(group);
                long firstId = 0L;
                for (int part = 0; part < posts.size(); part++) {
                    long messageId = telegramClient.sendHtml(posts.get(part));
                    if (part == 0) {
                        firstId = messageId;
                    }
                    log.info("Published group {} part {}/{} message_id={}",
                            group.group().title(), part + 1, posts.size(), messageId);
                    pause();
                }
                if (firstId <= 0L) {
                    throw new IllegalStateException("Group post id is missing for " + group.group().title());
                }
                links.add(ChannelLinks.messageUrl(config.getTelegramChatId(), firstId));
            }

            String mainDigest = digestFormatter.formatMainDigest(groups, links);
            telegramClient.editHtml(mainId, mainDigest);
            log.info("Updated main digest message_id={} with {} group links", mainId, links.size());
            return true;
        } catch (Exception e) {
            log.error("Telegram digest publish failed: {}", e.getMessage(), e);
            return false;
        }
    }

    private static void pause() {
        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
