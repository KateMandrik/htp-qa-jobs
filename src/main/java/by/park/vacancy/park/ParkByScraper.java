package by.park.vacancy.park;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.http.HttpFetcher;
import by.park.vacancy.model.Company;
import org.jsoup.Connection;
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

public final class ParkByScraper {

    private static final Logger log = LoggerFactory.getLogger(ParkByScraper.class);

    private final int maxCatalogPages;

    public ParkByScraper(int maxCatalogPages) {
        this.maxCatalogPages = maxCatalogPages;
    }

    public List<Company> scrapeResidents() throws IOException {
        Map<String, CompanyStub> stubs = new LinkedHashMap<>();
        String nextUrl = ScraperConfig.PARK_RESIDENTS_URL;
        int page = 0;

        while (nextUrl != null) {
            page++;
            log.info("Loading park.by residents page {}", page);
            Document doc = fetchCatalogPage(nextUrl);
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

        log.info("Found {} resident profiles, resolving websites...", stubs.size());
        List<Company> companies = new ArrayList<>();
        for (CompanyStub stub : stubs.values()) {
            try {
                String website = fetchWebsiteFromProfile(stub.profileUrl);
                if (website != null && !ScraperConfig.isSocialUrl(website)) {
                    companies.add(new Company(stub.name, website, stub.profileUrl));
                }
            } catch (Exception e) {
                log.debug("Could not resolve website for {}: {}", stub.name, e.getMessage());
            }
        }
        log.info("Collected {} companies with official websites", companies.size());
        return companies;
    }

    private Document fetchCatalogPage(String url) throws IOException {
        Connection connection = HttpFetcher.connect(url)
                .method(Connection.Method.POST)
                .data("search", "Y")
                .data("IS_AJAX", "Y")
                .data("q", "")
                .data("STAFF", "")
                .data("UNP", "")
                .data("first", "")
                .data("EXPER", "")
                .data("SFERA", "");

        return connection.post();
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
        Document doc = HttpFetcher.get(profileUrl);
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