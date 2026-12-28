package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.RecordingTelegramClient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelegramNotifierTest {

    @Test
    void publishesTwoLevelDigestAndEscapesHtml() {
        RecordingTelegramClient client = new RecordingTelegramClient();
        TelegramNotifier notifier = new TelegramNotifier(telegramConfig(), client);

        VacancyResult freshManual = vacancy("A&B <QA>", "Alpha-QA", true, true);
        VacancyResult oldAutomation = vacancy("Old Co", "AQA automation", false, false);

        assertTrue(notifier.notifyNewVacancies(List.of(freshManual, oldAutomation)));
        assertEquals(2, client.sent().size());
        assertEquals(1, client.edited().size());
        String card = client.sent().get(1);
        assertTrue(card.contains("A&amp;B &lt;QA&gt;"));
        assertTrue(card.contains("ПВТ"));
        assertFalse(card.contains("🇧🇾"));
        assertFalse(card.contains("Приоритет"));
        String mainDigest = client.edited().get(0);
        assertTrue(mainDigest.startsWith("<blockquote>"));
        assertTrue(mainDigest.endsWith("</blockquote>"));
        assertTrue(mainDigest.contains("<b>"));
        assertTrue(mainDigest.contains("<a href=\"https://t.me/channel/"));
        assertTrue(mainDigest.contains("https://t.me/channel/"));
    }

    @Test
    void reportsFailureWhenClientCannotDeliver() {
        RecordingTelegramClient client = new RecordingTelegramClient();
        client.failNext();
        TelegramNotifier notifier = new TelegramNotifier(telegramConfig(), client);
        assertFalse(notifier.notifyNewVacancies(List.of(vacancy("Acme", "Alpha-QA", true, false))));
    }

    @Test
    void skipsSendWhenNothingIsNew() {
        RecordingTelegramClient client = new RecordingTelegramClient();
        TelegramNotifier notifier = new TelegramNotifier(telegramConfig(), client);
        assertTrue(notifier.notifyNewVacancies(List.of(vacancy("Acme", "Alpha-QA", false, false))));
        assertTrue(client.sent().isEmpty());
    }

    private static AppConfig telegramConfig() {
        return new AppConfig(0, true, "test-token-value", "@channel", false, 3, "");
    }

    private static VacancyResult vacancy(String company, String title, boolean isNew, boolean pvt) {
        return new VacancyResult(
                company,
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                "https://acme.example/jobs/1",
                "GENERAL_QA",
                Set.of(title),
                isNew
        ).withPvtResident(pvt);
    }
}
