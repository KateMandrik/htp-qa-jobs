package by.park.vacancy.notify;

import by.park.vacancy.model.VacancyResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VacancyMessageBuilderTest {

    @Test
    void rendersPvtBadgeAndHidesTechnicalFields() {
        VacancyMessageBuilder builder = new VacancyMessageBuilder(4096);
        VacancyResult pvt = vacancy("Acme", "AQA automation", true)
                .withDetails("2000 BYN", "удалёнка", "");
        VacancyResult regular = vacancy("Beta", "Alpha-QA", false);
        String payload = String.join("\n", builder.build(List.of(pvt, regular)));

        assertTrue(payload.contains("✅"));
        assertTrue(payload.contains("ПВТ"));
        assertFalse(payload.contains("🇧🇾"));
        assertFalse(payload.contains("Резидент ПВТ"));
        assertTrue(payload.contains("2000 BYN"));
        assertTrue(payload.contains("Откликнуться на вакансию"));
        assertFalse(payload.contains("Приоритет"));
        assertFalse(payload.contains("Совпадение"));
        assertTrue(payload.contains("Beta"));
    }

    @Test
    void splitsMessagesWhenLimitIsExceeded() {
        VacancyMessageBuilder builder = new VacancyMessageBuilder(120);
        List<String> messages = builder.build(List.of(
                vacancy("One", "Alpha-QA", true),
                vacancy("Two", "Alpha-QA", true)
        ));
        assertTrue(messages.size() >= 2);
    }

    private static VacancyResult vacancy(String company, String title, boolean pvt) {
        return new VacancyResult(
                company,
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                "https://acme.example/jobs/" + company,
                "GENERAL_QA",
                Set.of(title),
                true
        ).withPvtResident(pvt);
    }
}
