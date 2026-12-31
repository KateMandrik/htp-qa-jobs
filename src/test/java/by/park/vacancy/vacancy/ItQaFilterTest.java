package by.park.vacancy.vacancy;

import by.park.vacancy.model.VacancyResult;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItQaFilterTest {

    @Test
    void keepsSoftwareQaAndDropsFactoryQualityRoles() {
        assertTrue(ItQaFilter.accept(vacancy("QA Engineer", "")));
        assertTrue(ItQaFilter.accept(vacancy("Инженер по тестированию", "")));
        assertTrue(ItQaFilter.accept(vacancy("Quality Assurance Trainee", "Manual testing")));
        assertTrue(ItQaFilter.hasItMarker("QA-специалист"));

        assertFalse(ItQaFilter.accept(vacancy("Инженер по качеству", "")));
        assertFalse(ItQaFilter.accept(vacancy("Ведущий инженер по качеству (ОТК)", "Контроль по ГОСТ и ISO 9001")));
        assertFalse(ItQaFilter.accept(vacancy("QA Engineer", "Нужен опыт ISO 9001 и аудит качества")));
        assertFalse(ItQaFilter.hasItMarker("Инженер по качеству"));
    }

    private static VacancyResult vacancy(String title, String description) {
        return new VacancyResult(
                "Acme",
                "",
                "https://example.test/1",
                title,
                "https://example.test/1",
                "GENERAL_QA",
                Set.of(title),
                false,
                "",
                "",
                false,
                "test",
                "1",
                description
        );
    }
}
