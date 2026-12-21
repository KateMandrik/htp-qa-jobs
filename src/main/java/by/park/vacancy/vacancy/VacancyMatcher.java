package by.park.vacancy.vacancy;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.http.PageFetcher;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class VacancyMatcher {

    private static final Logger log = LoggerFactory.getLogger(VacancyMatcher.class);

    private final PageFetcher pageFetcher;
    private final SearchFilters filters;
    private final TitleMatchStrategy titleMatchStrategy;

    public VacancyMatcher(PageFetcher pageFetcher, SearchFilters filters, TitleMatchStrategy titleMatchStrategy) {
        this.pageFetcher = pageFetcher;
        this.filters = filters;
        this.titleMatchStrategy = titleMatchStrategy;
    }

    public List<MatchResult> matchOnCareerPage(String careerUrl, String baseWebsite) {
        try {
            Document doc = pageFetcher.get(careerUrl);
            List<MatchResult> fromPage = matchDocument(doc, careerUrl);
            if (!fromPage.isEmpty()) {
                return fromPage;
            }
            return scanVacancyLinksOnly(doc, careerUrl, baseWebsite);
        } catch (Exception e) {
            log.debug("Vacancy scan failed for {}: {}", careerUrl, e.getMessage());
            return List.of();
        }
    }

    List<MatchResult> matchDocument(Document doc, String pageUrl) {
        List<MatchResult> results = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        for (Element heading : doc.select("h1, h2, h3, h4")) {
            collectCandidate(heading.text(), pageUrl, results, seen);
        }

        for (Element anchor : doc.select("a[href]")) {
            String href = anchor.attr("abs:href");
            if (href.isBlank() || isExcludedPath(href)) {
                continue;
            }
            String linkText = anchor.text().trim();
            if (linkText.isEmpty()) {
                continue;
            }
            String targetUrl = looksLikeVacancyUrl(href) ? href : pageUrl;
            collectCandidate(linkText, targetUrl, results, seen);
        }

        return results;
    }

    private List<MatchResult> scanVacancyLinksOnly(Document doc, String careerUrl, String baseWebsite) {
        String baseHost = hostOf(baseWebsite);
        List<MatchResult> results = new ArrayList<>();
        for (Element anchor : doc.select("a[href]")) {
            String href = anchor.attr("abs:href");
            if (href.isBlank() || !sameDomain(href, baseHost)) {
                continue;
            }
            if (href.equals(careerUrl) || isExcludedPath(href)) {
                continue;
            }
            if (!looksLikeVacancyUrl(href)) {
                continue;
            }
            titleMatchStrategy.match(anchor.text().trim(), href).ifPresent(results::add);
        }
        return results;
    }

    private void collectCandidate(String rawTitle, String vacancyUrl, List<MatchResult> results, Set<String> seen) {
        String title = RegexTitleMatchStrategy.normalizeTitle(rawTitle);
        if (title.isEmpty()) {
            return;
        }
        String dedupeKey = title.toLowerCase(Locale.ROOT) + "|" + vacancyUrl;
        if (!seen.add(dedupeKey)) {
            return;
        }
        titleMatchStrategy.match(title, vacancyUrl).ifPresent(results::add);
    }

    private boolean looksLikeVacancyUrl(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        for (String hint : filters.getVacancyUrlHints()) {
            if (lower.contains(hint.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean isExcludedPath(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        for (String segment : filters.getExcludedPathSegments()) {
            if (lower.contains(segment.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String hostOf(String url) {
        try {
            return URI.create(url).getHost();
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean sameDomain(String url, String baseHost) {
        String host = hostOf(url);
        return host != null && !host.isBlank() && host.equalsIgnoreCase(baseHost);
    }

    public record MatchResult(String priority, Set<String> matchedKeywords, String jobTitle, String vacancyUrl) {
    }
}
