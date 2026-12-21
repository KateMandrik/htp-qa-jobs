package by.park.vacancy.export;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.FixtureLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void marksOnlyUnknownVacanciesAsNewUsingFixtureCsv() throws Exception {
        Path csv = tempDir.resolve("known.csv");
        Files.writeString(csv, FixtureLoader.resourceText("fixtures/vacancies-known.csv"));

        VacancyResult known = vacancy("Acme", "https://acme.example/jobs/1", "Alpha-QA");
        VacancyResult fresh = vacancy("Acme", "https://acme.example/jobs/2", "Beta Tester");

        CsvExporter exporter = new CsvExporter();
        List<VacancyResult> marked = exporter.markNewAgainstExisting(csv, List.of(known, fresh));

        assertFalse(marked.get(0).isNew());
        assertTrue(marked.get(1).isNew());
    }

    @Test
    void roundTripWriteAndReadKeepsIdentity() throws Exception {
        Path csv = tempDir.resolve("roundtrip.csv");
        VacancyResult row = vacancy("Acme", "https://acme.example/jobs/9", "Alpha-QA");
        CsvExporter exporter = new CsvExporter();
        exporter.write(csv, List.of(row));

        Set<String> keys = exporter.loadKnownKeys(csv);
        assertEquals(1, keys.size());
        assertTrue(keys.contains(row.identityKey()));
    }

    private static VacancyResult vacancy(String company, String url, String title) {
        return new VacancyResult(
                company,
                "https://acme.example/",
                "https://acme.example/jobs",
                title,
                url,
                "GENERAL_QA",
                Set.of(title)
        );
    }
}
