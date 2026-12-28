package by.park.vacancy.crawler;

import by.park.vacancy.career.CareerPageFinder;
import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.model.Company;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.park.ActiveCareerUrlCache;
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
    private static final long COMPANY_TIMEOUT_MS = ScraperConfig.READ_TIMEOUT_MS * 3L;

    private final CareerPageFinder careerPageFinder;
    private final VacancyMatcher vacancyMatcher;

    public CrawlerEngine(CareerPageFinder careerPageFinder, VacancyMatcher vacancyMatcher) {
        this.careerPageFinder = careerPageFinder;
        this.vacancyMatcher = vacancyMatcher;
    }

    public CrawlResult crawl(List<Company> companies) {
        return crawlInternal(companies, true);
    }

    public CrawlResult crawlKnown(List<ActiveCareerUrlCache.Entry> entries) {
        List<Company> companies = new ArrayList<>();
        if (entries != null) {
            for (ActiveCareerUrlCache.Entry entry : entries) {
                if (entry == null) {
                    continue;
                }
                companies.add(new Company(
                        entry.company == null ? "" : entry.company,
                        entry.website == null ? "" : entry.website,
                        entry.careerUrl == null ? "" : entry.careerUrl
                ));
            }
        }
        return crawlInternal(companies, false);
    }

    private CrawlResult crawlInternal(List<Company> companies, boolean discover) {
        int total = companies.size();
        AtomicInteger processed = new AtomicInteger();
        List<VacancyResult> results = new ArrayList<>();
        List<ActiveCareerUrlCache.Entry> active = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        ExecutorService executor = Executors.newFixedThreadPool(ScraperConfig.THREAD_POOL_SIZE);
        List<Future<CompanyCrawl>> futures = new ArrayList<>();
        try {
            for (Company company : companies) {
                futures.add(executor.submit(() -> processCompany(company, discover, total, processed)));
            }
            for (Future<CompanyCrawl> future : futures) {
                try {
                    CompanyCrawl crawl = future.get(COMPANY_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                    active.addAll(crawl.active);
                    for (VacancyResult result : crawl.vacancies) {
                        if (seen.add(result.identityKey())) {
                            results.add(result);
                        }
                    }
                } catch (Exception e) {
                    future.cancel(true);
                    log.warn("Worker failed: {}", e.getMessage());
                }
            }
        } finally {
            executor.shutdownNow();
        }
        return new CrawlResult(results, active);
    }

    private CompanyCrawl processCompany(Company company, boolean discover, int total, AtomicInteger processed) {
        List<VacancyResult> local = new ArrayList<>();
        List<ActiveCareerUrlCache.Entry> active = new ArrayList<>();
        try {
            Set<String> careerPages = new LinkedHashSet<>();
            if (discover) {
                if (!company.hasWebsite()) {
                    return new CompanyCrawl(local, active);
                }
                careerPages.addAll(careerPageFinder.findCareerPagesFast(company.getWebsite()));
            } else if (company.getParkProfileUrl() != null && !company.getParkProfileUrl().isBlank()) {
                careerPages.add(company.getParkProfileUrl());
            }
            for (String careerUrl : careerPages) {
                boolean matched = false;
                for (VacancyMatcher.MatchResult match :
                        vacancyMatcher.matchOnCareerPage(careerUrl, company.getWebsite())) {
                    matched = true;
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
                if (matched || careerUrl.toLowerCase().contains("career")) {
                    active.add(new ActiveCareerUrlCache.Entry(company.getName(), company.getWebsite(), careerUrl));
                }
            }
        } catch (Exception e) {
            log.warn("Error processing {}: {}", company.getName(), e.getMessage());
        } finally {
            int done = processed.incrementAndGet();
            if (done % 50 == 0 || done == total) {
                log.info("Crawled {}/{} companies", done, total);
            }
        }
        return new CompanyCrawl(local, active);
    }

    public record CrawlResult(List<VacancyResult> vacancies, List<ActiveCareerUrlCache.Entry> activeUrls) {
    }

    private record CompanyCrawl(List<VacancyResult> vacancies, List<ActiveCareerUrlCache.Entry> active) {
    }
}
