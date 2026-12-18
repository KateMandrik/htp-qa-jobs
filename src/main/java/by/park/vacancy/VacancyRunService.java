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
    private final Path outputPath;
    private final CsvExporter csvExporter;

    public VacancyRunService(AppConfig appConfig) {
        this.appConfig = appConfig;
        this.outputPath = CsvExporter.defaultOutputPath();
        this.csvExporter = new CsvExporter();
    }

    public void runOnce() throws Exception {
        log.info("Starting vacancy scan (park.by pages limit: {})",
                appConfig.getParkMaxCatalogPages() == 0 ? "all" : appConfig.getParkMaxCatalogPages());

        ParkByScraper parkScraper = new ParkByScraper(appConfig.getParkMaxCatalogPages());
        List<Company> companies = parkScraper.scrapeResidents();

        CrawlerEngine engine = new CrawlerEngine();
        List<VacancyResult> matches = engine.crawl(companies);
        log.info("Found {} QA job title matches across {} companies", matches.size(), companies.size());

        List<VacancyResult> withFlags = csvExporter.markNewAgainstExisting(outputPath, matches);
        new TelegramNotifier(appConfig).notifyNewVacancies(withFlags);
        csvExporter.write(outputPath, withFlags);

        long newCount = withFlags.stream().filter(VacancyResult::isNew).count();
        log.info("Done. New this run: {}", newCount);
    }
}