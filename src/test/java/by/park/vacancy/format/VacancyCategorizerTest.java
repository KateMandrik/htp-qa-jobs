package by.park.vacancy.format;

import by.park.vacancy.model.VacancyResult;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VacancyCategorizerTest {

    @Test
    void groupsByGradeAndTrack() {
        assertEquals(VacancyGroup.JUNIOR, VacancyCategorizer.categorize(vacancy("Junior QA Engineer")));
        assertEquals(VacancyGroup.AUTOMATION, VacancyCategorizer.categorize(vacancy("AQA Engineer")));
        assertEquals(VacancyGroup.MOBILE_PERF, VacancyCategorizer.categorize(vacancy("Mobile QA Android")));
        assertEquals(VacancyGroup.MANUAL, VacancyCategorizer.categorize(vacancy("Middle QA Engineer")));
    }

    private static VacancyResult vacancy(String title) {
        return new VacancyResult("Acme", "", "", title, "https://example/1", "GENERAL_QA", Set.of(title));
    }
}
