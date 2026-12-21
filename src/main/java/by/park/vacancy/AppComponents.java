package by.park.vacancy;

import by.park.vacancy.career.CareerPageFinder;
import by.park.vacancy.config.AppConfig;
import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.config.SearchFiltersLoader;
import by.park.vacancy.crawler.CrawlerEngine;
import by.park.vacancy.export.CsvExporter;
import by.park.vacancy.http.JsoupPageFetcher;
import by.park.vacancy.http.PageFetcher;
import by.park.vacancy.notify.HttpTelegramClient;
import by.park.vacancy.notify.TelegramNotifier;
import by.park.vacancy.park.ParkByScraper;
import by.park.vacancy.vacancy.AutomationDetector;
import by.park.vacancy.vacancy.RegexTitleMatchStrategy;
import by.park.vacancy.vacancy.VacancyMatcher;

/**
 * Factory that wires production collaborators.
 */
public final class AppComponents {

    private AppComponents() {
    }

    public static VacancyRunService createRunService(AppConfig appConfig) {
        SearchFilters filters = SearchFiltersLoader.load(appConfig.getSearchFiltersFile());
        PageFetcher pageFetcher = new JsoupPageFetcher(ScraperConfig.HTTP_RETRY_ATTEMPTS);
        ParkByScraper parkScraper = new ParkByScraper(appConfig.getParkMaxCatalogPages(), pageFetcher);
        CareerPageFinder careerPageFinder = new CareerPageFinder(pageFetcher, filters);
        VacancyMatcher vacancyMatcher = new VacancyMatcher(
                pageFetcher, filters, new RegexTitleMatchStrategy(filters));
        CrawlerEngine crawlerEngine = new CrawlerEngine(careerPageFinder, vacancyMatcher);
        TelegramNotifier telegramNotifier = new TelegramNotifier(
                appConfig, new HttpTelegramClient(appConfig), new AutomationDetector(filters));
        return new VacancyRunService(
                appConfig,
                parkScraper,
                crawlerEngine,
                new CsvExporter(),
                telegramNotifier,
                CsvExporter.defaultOutputPath());
    }
}
