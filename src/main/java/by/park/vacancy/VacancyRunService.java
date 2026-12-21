package by.park.vacancy;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.crawler.CrawlerEngine;
import by.park.vacancy.export.CsvExporter;
import by.park.vacancy.model.Company;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.notify.TelegramNotifier;
import by.park.vacancy.park.ParkByScraper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

public final class VacancyRunService {

    private static final Logger log = LoggerFactory.getLogger(VacancyRunService.class);

    private final AppConfig appConfig;
    private final ParkByScraper parkScraper;
    private final CrawlerEngine crawlerEngine;
    private final CsvExporter csvExporter;
    private final TelegramNotifier telegramNotifier;
    private final Path outputPath;

    public VacancyRunService(
            AppConfig appConfig,
            ParkByScraper parkScraper,
            CrawlerEngine crawlerEngine,
            CsvExporter csvExporter,
            TelegramNotifier telegramNotifier,
            Path outputPath) {
        this.appConfig = appConfig;
        this.parkScraper = parkScraper;
        this.crawlerEngine = crawlerEngine;
        this.csvExporter = csvExporter;
        this.telegramNotifier = telegramNotifier;
        this.outputPath = outputPath;
    }

    public void runOnce() throws Exception {
        log.info("Starting vacancy scan (park.by pages limit: {})",
                appConfig.getParkMaxCatalogPages() == 0 ? "all" : appConfig.getParkMaxCatalogPages());

        List<Company> companies = parkScraper.scrapeResidents();
        List<VacancyResult> matches = crawlerEngine.crawl(companies);
        log.info("Found {} QA job title matches across {} companies", matches.size(), companies.size());

        List<VacancyResult> withFlags = csvExporter.markNewAgainstExisting(outputPath, matches);
        boolean notified = telegramNotifier.notifyNewVacancies(withFlags);
        if (!notified && appConfig.isTelegramConfigured()) {
            throw new IllegalStateException(
                    "Telegram delivery failed; CSV was not updated so new vacancies stay unmarked");
        }
        csvExporter.write(outputPath, withFlags);

        long newCount = withFlags.stream().filter(VacancyResult::isNew).count();
        log.info("Done. New this run: {}", newCount);
    }
}
