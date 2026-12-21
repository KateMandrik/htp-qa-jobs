package by.park.vacancy.crawler;

import by.park.vacancy.career.CareerPageFinder;
import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.model.Company;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.vacancy.VacancyMatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class CrawlerEngine {

    private static final Logger log = LoggerFactory.getLogger(CrawlerEngine.class);

    private final CareerPageFinder careerPageFinder;
    private final VacancyMatcher vacancyMatcher;

    public CrawlerEngine(CareerPageFinder careerPageFinder, VacancyMatcher vacancyMatcher) {
        this.careerPageFinder = careerPageFinder;
        this.vacancyMatcher = vacancyMatcher;
    }

    public List<VacancyResult> crawl(List<Company> companies) {
        int total = companies.size();
        AtomicInteger processed = new AtomicInteger();
        List<VacancyResult> results = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        ExecutorService executor = Executors.newFixedThreadPool(ScraperConfig.THREAD_POOL_SIZE);
        List<Future<List<VacancyResult>>> futures = new ArrayList<>();

        try {
            for (Company company : companies) {
                futures.add(executor.submit(() -> processCompany(company, total, processed)));
            }

            for (Future<List<VacancyResult>> future : futures) {
                try {
                    for (VacancyResult result : future.get()) {
                        if (seen.add(result.identityKey())) {
                            results.add(result);
                        }
                    }
                } catch (Exception e) {
                    log.warn("Worker failed: {}", e.getMessage());
                }
            }
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.MINUTES)) {
                    log.warn("Crawler did not finish in time, forcing shutdown");
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        return results;
    }

    private List<VacancyResult> processCompany(Company company, int total, AtomicInteger processed) {
        List<VacancyResult> local = new ArrayList<>();
        if (!company.hasWebsite()) {
            processed.incrementAndGet();
            return local;
        }
        try {
            Set<String> careerPages = careerPageFinder.findCareerPages(company.getWebsite());
            for (String careerUrl : careerPages) {
                for (VacancyMatcher.MatchResult match :
                        vacancyMatcher.matchOnCareerPage(careerUrl, company.getWebsite())) {
                    local.add(new VacancyResult(
                            company.getName(),
                            company.getWebsite(),
                            careerUrl,
                            match.jobTitle(),
                            match.vacancyUrl(),
                            match.priority(),
                            match.matchedKeywords()
                    ));
                }
            }
        } catch (Exception e) {
            log.warn("Error processing {}: {}", company.getName(), e.getMessage());
        } finally {
            int done = processed.incrementAndGet();
            if (done % 25 == 0 || done == total) {
                log.info("Crawled {}/{} companies", done, total);
            }
        }
        return local;
    }
}
