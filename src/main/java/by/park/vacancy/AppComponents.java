package by.park.vacancy;

import by.park.vacancy.career.CareerPageFinder;
import by.park.vacancy.config.AppConfig;
import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.config.SearchFiltersLoader;
import by.park.vacancy.crawler.CrawlerEngine;
import by.park.vacancy.export.CsvExporter;
import by.park.vacancy.history.HistoryRepository;
import by.park.vacancy.http.JsoupPageFetcher;
import by.park.vacancy.http.PageFetcher;
import by.park.vacancy.http.RawHttpClient;
import by.park.vacancy.notify.HttpTelegramClient;
import by.park.vacancy.notify.TelegramNotifier;
import by.park.vacancy.park.ActiveCareerUrlCache;
import by.park.vacancy.park.ParkByScraper;
import by.park.vacancy.park.PvtCompanyCache;
import by.park.vacancy.source.HhVacancySource;
import by.park.vacancy.source.JobsDevByVacancySource;
import by.park.vacancy.source.ParkCareerSource;
import by.park.vacancy.source.PracaVacancySource;
import by.park.vacancy.source.VacancySource;
import by.park.vacancy.vacancy.RegexTitleMatchStrategy;
import by.park.vacancy.vacancy.VacancyMatcher;

import java.util.List;

/**
 * Factory that wires production collaborators.
 */
public final class AppComponents {

    private AppComponents() {
    }

    public static VacancyRunService createRunService(AppConfig appConfig) {
        long cacheStarted = System.nanoTime();
        SearchFilters filters = SearchFiltersLoader.load(appConfig.getSearchFiltersFile());
        PageFetcher pageFetcher = new JsoupPageFetcher(ScraperConfig.HTTP_RETRY_ATTEMPTS, ScraperConfig.AGGREGATOR_TIMEOUT_MS);
        PageFetcher careerFetcher = new JsoupPageFetcher(ScraperConfig.HTTP_RETRY_ATTEMPTS, ScraperConfig.READ_TIMEOUT_MS);
        PageFetcher catalogFetcher = new JsoupPageFetcher(ScraperConfig.HTTP_RETRY_ATTEMPTS, ScraperConfig.CATALOG_TIMEOUT_MS);
        RawHttpClient rawHttp = new RawHttpClient(ScraperConfig.HTTP_RETRY_ATTEMPTS);
        ParkByScraper parkScraper = new ParkByScraper(appConfig.getParkMaxCatalogPages(), catalogFetcher);
        CareerPageFinder careerPageFinder = new CareerPageFinder(careerFetcher, filters);
        RegexTitleMatchStrategy titleMatchStrategy = new RegexTitleMatchStrategy(filters);
        VacancyMatcher vacancyMatcher = new VacancyMatcher(careerFetcher, filters, titleMatchStrategy);
        CrawlerEngine crawlerEngine = new CrawlerEngine(careerPageFinder, vacancyMatcher);

        PvtCompanyCache pvtCache = new PvtCompanyCache(PvtCompanyCache.defaultPath());
        pvtCache.loadOrRefresh(parkScraper);
        ActiveCareerUrlCache careerCache = new ActiveCareerUrlCache(ActiveCareerUrlCache.defaultPath());
        String cacheStep = String.format(java.util.Locale.ROOT, "STEP pvt-cache: %.2f s",
                (System.nanoTime() - cacheStarted) / 1_000_000_000.0);
        System.out.println(cacheStep);

        List<VacancySource> sources = List.of(
                new HhVacancySource(rawHttp, titleMatchStrategy),
                new JobsDevByVacancySource(pageFetcher, titleMatchStrategy),
                new PracaVacancySource(pageFetcher, titleMatchStrategy),
                new ParkCareerSource(parkScraper, crawlerEngine, pvtCache, careerCache)
        );
        TelegramNotifier telegramNotifier = new TelegramNotifier(appConfig, new HttpTelegramClient(appConfig));
        return new VacancyRunService(
                appConfig,
                pvtCache,
                sources,
                new HistoryRepository(HistoryRepository.defaultPath()),
                new CsvExporter(),
                telegramNotifier,
                CsvExporter.defaultOutputPath());
    }
}
