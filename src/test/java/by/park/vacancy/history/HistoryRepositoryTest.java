package by.park.vacancy.history;

import by.park.vacancy.model.VacancyResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void detectsLinkAndCompanyTitleDuplicates() {
        HistoryRepository history = new HistoryRepository(tempDir.resolve("history.json"), true);
        VacancyResult first = vacancy("rabota.by", "1", "https://rabota.by/vacancy/1", "Acme", "QA Engineer");
        history.record(first);

        VacancyResult sameLink = vacancy("rabota.by", "1", "https://rabota.by/vacancy/1", "Acme", "QA Engineer");
        VacancyResult sameTitle = vacancy("praca.by", "9", "https://praca.by/vacancy/9/", "Acme", "QA Engineer");
        VacancyResult other = vacancy("praca.by", "10", "https://praca.by/vacancy/10/", "Beta", "SDET");

        assertTrue(history.isDuplicate(sameLink));
        assertTrue(history.isDuplicate(sameTitle));
        assertFalse(history.isDuplicate(other));
        assertTrue(history.isDuplicate(other, List.of(other)));
    }

    private static VacancyResult vacancy(String source, String id, String url, String company, String title) {
        return new VacancyResult(company, "", url, title, url, "GENERAL_QA", Set.of(title))
                .withSource(source, id);
    }
}
