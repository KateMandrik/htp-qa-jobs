package by.park.vacancy.source;

import by.park.vacancy.crawler.CrawlerEngine;
import by.park.vacancy.model.Company;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.park.ActiveCareerUrlCache;
import by.park.vacancy.park.ParkByScraper;
import by.park.vacancy.park.PvtCompanyCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Career pages of HTP residents. Weekdays reuse cached active URLs; Sundays refresh the full crawl.
 */
public final class ParkCareerSource implements VacancySource {

    private static final Logger log = LoggerFactory.getLogger(ParkCareerSource.class);

    private final ParkByScraper parkScraper;
    private final CrawlerEngine crawlerEngine;
    private final PvtCompanyCache pvtCache;
    private final ActiveCareerUrlCache careerCache;

    public ParkCareerSource(
            ParkByScraper parkScraper,
            CrawlerEngine crawlerEngine,
            PvtCompanyCache pvtCache,
            ActiveCareerUrlCache careerCache) {
        this.parkScraper = parkScraper;
        this.crawlerEngine = crawlerEngine;
        this.pvtCache = pvtCache;
        this.careerCache = careerCache;
    }

    @Override
    public String sourceName() {
        return "park.by";
    }

    @Override
    public List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed) {
        try {
            CrawlerEngine.CrawlResult crawl;
            if (careerCache.shouldRunFullCrawl()) {
                log.info("Sunday full PVT career crawl");
                List<Company> residents = pvtCache.residentCompanies();
                if (residents.isEmpty()) {
                    residents = parkScraper.scrapeResidentDirectory();
                }
                List<Company> withSites = parkScraper.resolveWebsites(residents);
                crawl = crawlerEngine.crawl(withSites);
                careerCache.replaceAll(crawl.activeUrls());
            } else {
                log.info("Weekday crawl of {} cached active PVT career URLs", careerCache.size());
                crawl = crawlerEngine.crawlKnown(careerCache.activeEntries());
                careerCache.remember(crawl.activeUrls());
            }
            List<VacancyResult> filtered = new ArrayList<>();
            Predicate<VacancyResult> processed = alreadyProcessed == null ? vacancy -> false : alreadyProcessed;
            for (VacancyResult match : crawl.vacancies()) {
                VacancyResult withSource = match.withSource(sourceName(), match.getVacancyUrl());
                if (!processed.test(withSource)) {
                    filtered.add(withSource);
                }
            }
            log.info("park.by career crawl kept {} vacancies after early duplicate cutoff", filtered.size());
            return filtered;
        } catch (Exception e) {
            log.error("park.by source failed: {}", e.getMessage(), e);
            return List.of();
        }
    }
}
