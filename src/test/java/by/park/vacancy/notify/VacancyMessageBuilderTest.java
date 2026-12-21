package by.park.vacancy.notify;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.FixtureLoader;
import by.park.vacancy.vacancy.AutomationDetector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class VacancyMessageBuilderTest {

    @Test
    void highlightsNewAndAutomationVacancies() throws Exception {
        AutomationDetector detector = new AutomationDetector(
                FixtureLoader.filters("filters/test-search-filters.txt"));
        VacancyMessageBuilder builder = new VacancyMessageBuilder(4096, detector);

        VacancyResult freshAutomation = sample("Acme", "AQA automation", true);
        VacancyResult oldManual = sample("Beta", "Alpha-QA", false);
        String payload = String.join("\n", builder.build(List.of(freshAutomation, oldManual)));

        assertTrue(payload.contains("🔥🔥"));
        assertTrue(payload.contains("NEW"));
        assertTrue(payload.contains("AQA"));
        assertTrue(payload.contains("Beta"));
    }

    @Test
    void splitsMessagesWhenLimitIsExceeded() throws Exception {
        AutomationDetector detector = new AutomationDetector(
                FixtureLoader.filters("filters/test-search-filters.txt"));
        VacancyMessageBuilder builder = new VacancyMessageBuilder(120, detector);
        List<String> messages = builder.build(List.of(
                sample("One", "Alpha-QA", true),
                sample("Two", "Alpha-QA", true)
        ));
        assertTrue(messages.size() >= 2);
    }

    private static VacancyResult sample(String company, String title, boolean isNew) {
        return new VacancyResult(
                company,
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                "https://acme.example/jobs/" + company,
                "GENERAL_QA",
                Set.of(title),
                isNew
        );
    }
}
