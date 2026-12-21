package by.park.vacancy.notify;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.FixtureLoader;
import by.park.vacancy.support.RecordingTelegramClient;
import by.park.vacancy.vacancy.AutomationDetector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelegramNotifierTest {

    @Test
    void publishesAllVacanciesAndHighlightsNewAndAutomation() throws Exception {
        RecordingTelegramClient client = new RecordingTelegramClient();
        TelegramNotifier notifier = notifier(client);

        VacancyResult freshManual = vacancy("A&B <QA>", "Alpha-QA", true);
        VacancyResult oldAutomation = vacancy("Old Co", "AQA automation", false);

        assertTrue(notifier.notifyNewVacancies(List.of(freshManual, oldAutomation)));
        assertEquals(1, client.sent().size());
        String payload = client.sent().get(0);
        assertTrue(payload.contains("A&amp;B &lt;QA&gt;"));
        assertTrue(payload.contains("Old Co"));
        assertTrue(payload.contains("NEW"));
        assertTrue(payload.contains("AQA"));
        assertTrue(payload.contains("🔥"));
    }

    @Test
    void reportsFailureWhenClientCannotDeliver() throws Exception {
        RecordingTelegramClient client = new RecordingTelegramClient();
        client.failNext();
        TelegramNotifier notifier = notifier(client);
        assertFalse(notifier.notifyNewVacancies(List.of(vacancy("Acme", "Alpha-QA", true))));
    }

    @Test
    void skipsSendWhenNothingIsNew() throws Exception {
        RecordingTelegramClient client = new RecordingTelegramClient();
        TelegramNotifier notifier = notifier(client);
        assertTrue(notifier.notifyNewVacancies(List.of(vacancy("Acme", "Alpha-QA", false))));
        assertTrue(client.sent().isEmpty());
    }

    private static TelegramNotifier notifier(RecordingTelegramClient client) throws Exception {
        SearchFilters filters = FixtureLoader.filters("filters/test-search-filters.txt");
        return new TelegramNotifier(telegramConfig(), client, new AutomationDetector(filters));
    }

    private static AppConfig telegramConfig() {
        return new AppConfig(0, true, "test-token-value", "@channel", false, 3, "");
    }

    private static VacancyResult vacancy(String company, String title, boolean isNew) {
        return new VacancyResult(
                company,
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                "https://acme.example/jobs/1",
                "GENERAL_QA",
                Set.of(title),
                isNew
        );
    }
}
