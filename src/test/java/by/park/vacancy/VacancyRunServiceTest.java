package by.park.vacancy;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.export.CsvExporter;
import by.park.vacancy.history.HistoryRepository;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.notify.TelegramNotifier;
import by.park.vacancy.park.PvtCompanyCache;
import by.park.vacancy.source.VacancySource;
import by.park.vacancy.support.RecordingTelegramClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VacancyRunServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void publishesNonResidentVacanciesAndMarksPvtBadge() throws Exception {
        Path cacheFile = tempDir.resolve("pvt.json");
        Files.writeString(cacheFile, """
                {
                  "updatedAt": "%s",
                  "companies": [
                    {"name": "Acme Pvt", "website": "", "profileUrl": "https://park.by/residents/acme/"}
                  ]
                }
                """.formatted(Instant.now()), StandardCharsets.UTF_8);

        PvtCompanyCache cache = new PvtCompanyCache(cacheFile, tempDir.resolve("legacy.json"));
        cache.loadOrRefresh(null);

        HistoryRepository history = new HistoryRepository(tempDir.resolve("posted.json"), true);
        RecordingTelegramClient client = new RecordingTelegramClient();
        AppConfig config = new AppConfig(0, true, "test-token-value", "@channel", false, 3, "");
        Path csv = tempDir.resolve("found.csv");

        VacancyRunService service = new VacancyRunService(
                config,
                cache,
                List.of(new FixedSource(
                        vacancy("Acme Pvt", "QA Engineer", "1"),
                        vacancy("Local Soft", "QA Engineer", "2"),
                        vacancy("Factory", "Инженер по качеству", "3")
                )),
                history,
                new CsvExporter(),
                new TelegramNotifier(config, client),
                csv
        );

        service.runOnce();

        String csvText = Files.readString(csv, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("Acme Pvt"));
        assertTrue(csvText.contains("Local Soft"));
        assertFalse(csvText.contains("Factory"));
        assertEquals(2, historyCount(tempDir.resolve("posted.json")));

        String cards = String.join("\n", client.sent());
        assertTrue(cards.contains("Acme Pvt"));
        assertTrue(cards.contains("Local Soft"));
        assertFalse(cards.contains("Factory"));
        assertEquals(1, cards.split("ПВТ", -1).length - 1);
    }

    private static int historyCount(Path historyFile) throws Exception {
        if (!Files.isRegularFile(historyFile)) {
            return 0;
        }
        String json = Files.readString(historyFile, StandardCharsets.UTF_8);
        int count = 0;
        int idx = 0;
        while ((idx = json.indexOf("\"linkKey\"", idx)) >= 0) {
            count++;
            idx += 9;
        }
        return count;
    }

    private static VacancyResult vacancy(String company, String title, String id) {
        return new VacancyResult(
                company,
                "",
                "https://example.test/jobs/" + id,
                title,
                "https://example.test/jobs/" + id,
                "GENERAL_QA",
                Set.of(title),
                false,
                "",
                "",
                false,
                "test",
                id,
                ""
        );
    }

    private record FixedSource(List<VacancyResult> vacancies) implements VacancySource {
        private FixedSource(VacancyResult... vacancies) {
            this(List.of(vacancies));
        }

        @Override
        public String sourceName() {
            return "test";
        }

        @Override
        public List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed) {
            return vacancies;
        }
    }
}
