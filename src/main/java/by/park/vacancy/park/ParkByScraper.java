package by.park.vacancy.park;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.http.PageFetcher;
import by.park.vacancy.model.Company;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class ParkByScraper {

    private static final Logger log = LoggerFactory.getLogger(ParkByScraper.class);

    private static final Map<String, String> CATALOG_FORM = Map.of(
            "search", "Y",
            "IS_AJAX", "Y",
            "q", "",
            "STAFF", "",
            "UNP", "",
            "first", "",
            "EXPER", "",
            "SFERA", ""
    );

    private final int maxCatalogPages;
    private final PageFetcher pageFetcher;

    public ParkByScraper(int maxCatalogPages, PageFetcher pageFetcher) {
        this.maxCatalogPages = maxCatalogPages;
        this.pageFetcher = pageFetcher;
    }

    public List<Company> scrapeResidentDirectory() throws IOException {
        Map<String, CompanyStub> stubs = loadCatalogStubs();
        List<Company> companies = new ArrayList<>();
        for (CompanyStub stub : stubs.values()) {
            companies.add(new Company(stub.name, "", stub.profileUrl));
        }
        log.info("Collected {} resident names from park.by catalog", companies.size());
        return companies;
    }

    public List<Company> scrapeResidents() throws IOException {
        return resolveWebsites(scrapeResidentDirectory());
    }

    public List<Company> resolveWebsites(List<Company> residents) {
        List<Company> companies = new ArrayList<>();
        if (residents == null || residents.isEmpty()) {
            return companies;
        }
        log.info("Resolving websites for {} PVT residents with {} threads",
                residents.size(), ScraperConfig.THREAD_POOL_SIZE);
        ExecutorService pool = Executors.newFixedThreadPool(ScraperConfig.THREAD_POOL_SIZE);
        try {
            List<Future<Company>> futures = new ArrayList<>();
            for (Company resident : residents) {
                futures.add(pool.submit(() -> resolveOne(resident)));
            }
            for (Future<Company> future : futures) {
                try {
                    Company company = future.get(ScraperConfig.CATALOG_TIMEOUT_MS + 1_000L, TimeUnit.MILLISECONDS);
                    if (company != null && company.hasWebsite()) {
                        companies.add(company);
                    }
                } catch (Exception e) {
                    future.cancel(true);
                    log.debug("Website resolution timed out: {}", e.getMessage());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        log.info("Collected {} companies with official websites", companies.size());
        return companies;
    }

    private Company resolveOne(Company resident) {
        if (resident == null) {
            return null;
        }
        if (resident.hasWebsite() && !ScraperConfig.isSocialUrl(resident.getWebsite())) {
            return resident;
        }
        if (TextsBlank(resident.getParkProfileUrl())) {
            return null;
        }
        try {
            String website = fetchWebsiteFromProfile(resident.getParkProfileUrl());
            if (website != null && !ScraperConfig.isSocialUrl(website)) {
                return new Company(resident.getName(), website, resident.getParkProfileUrl());
            }
        } catch (Exception e) {
            log.debug("Could not resolve website for {}: {}", resident.getName(), e.getMessage());
        }
        return null;
    }

    private static boolean TextsBlank(String value) {
        return value == null || value.isBlank();
    }

    private Map<String, CompanyStub> loadCatalogStubs() throws IOException {
        Map<String, CompanyStub> stubs = new LinkedHashMap<>();
        String nextUrl = ScraperConfig.PARK_RESIDENTS_URL;
        int page = 0;

        while (nextUrl != null) {
            page++;
            log.info("Loading park.by residents page {}", page);
            Document doc = pageFetcher.postForm(nextUrl, CATALOG_FORM);
            parseCatalogPage(doc, stubs);
            Element next = doc.selectFirst(ScraperConfig.PARK_NEXT_PAGE);
            if (next == null) {
                break;
            }
            if (maxCatalogPages > 0 && page >= maxCatalogPages) {
                log.info("Catalog page limit reached ({}), stopping pagination", maxCatalogPages);
                break;
            }
            String href = next.attr("abs:href");
            nextUrl = href.isBlank() ? null : href;
        }
        return stubs;
    }

    private void parseCatalogPage(Document doc, Map<String, CompanyStub> stubs) {
        for (Element card : doc.select(ScraperConfig.PARK_RESIDENT_CARD)) {
            Element title = card.selectFirst(ScraperConfig.PARK_COMPANY_NAME);
            Element link = card.selectFirst(ScraperConfig.PARK_PROFILE_LINK);
            if (title == null || link == null) {
                continue;
            }
            String name = title.text().trim();
            String profileUrl = link.attr("abs:href");
            if (name.isEmpty() || profileUrl.isEmpty()) {
                continue;
            }
            stubs.putIfAbsent(profileUrl, new CompanyStub(name, profileUrl));
        }
    }

    private String fetchWebsiteFromProfile(String profileUrl) throws IOException {
        Document doc = pageFetcher.get(profileUrl);
        for (Element item : doc.select(ScraperConfig.PARK_INFO_ITEM)) {
            Element titleEl = item.selectFirst(ScraperConfig.PARK_INFO_TITLE);
            if (titleEl == null) {
                continue;
            }
            String title = titleEl.text().toLowerCase(Locale.ROOT);
            if (!title.contains("веб-сайт") && !title.contains("website") && !title.contains("сайт")) {
                continue;
            }
            Element siteLink = item.selectFirst(ScraperConfig.PARK_INFO_VALUE_LINK);
            if (siteLink == null) {
                continue;
            }
            String href = siteLink.attr("abs:href").trim();
            if (href.isEmpty()) {
                href = normalizeUrl(siteLink.text());
            }
            return href.isEmpty() ? null : href;
        }
        return null;
    }

    private static String normalizeUrl(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        try {
            return URI.create(trimmed).toString();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private record CompanyStub(String name, String profileUrl) {
    }
}
