package by.park.vacancy.vacancy;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.FixtureLoader;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutomationDetectorTest {

    @Test
    void detectsAutomationMarkersFromFiltersFixture() throws Exception {
        AutomationDetector detector = new AutomationDetector(
                FixtureLoader.filters("filters/test-search-filters.txt"));

        assertTrue(detector.isAutomation(vacancy("AQA automation")));
        assertFalse(detector.isAutomation(vacancy("Alpha-QA")));
    }

    private static VacancyResult vacancy(String title) {
        return new VacancyResult(
                "Acme",
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                "https://acme.example/jobs/1",
                "GENERAL_QA",
                Set.of(title)
        );
    }
}
