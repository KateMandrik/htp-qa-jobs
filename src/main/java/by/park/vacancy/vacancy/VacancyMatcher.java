package by.park.vacancy.vacancy;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.http.HttpFetcher;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;

public final class VacancyMatcher {

    private static final Logger log = LoggerFactory.getLogger(VacancyMatcher.class);
    private static final int MAX_TITLE_LENGTH = 280;

    public List<MatchResult> matchOnCareerPage(String careerUrl, String baseWebsite) {
        try {
            Document doc = HttpFetcher.get(careerUrl);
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
            String linkText = anchor.text().trim();
            Optional<MatchResult> match = matchJobTitleText(linkText, href);
            match.ifPresent(results::add);
        }
        return results;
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

    private void collectCandidate(String rawTitle, String vacancyUrl, List<MatchResult> results, Set<String> seen) {
        String title = normalizeTitle(rawTitle);
        if (title.isEmpty()) {
            return;
        }
        String dedupeKey = title.toLowerCase(Locale.ROOT) + "|" + vacancyUrl;
        if (!seen.add(dedupeKey)) {
            return;
        }
        matchJobTitleText(title, vacancyUrl).ifPresent(results::add);
    }

    Optional<MatchResult> matchJobTitleText(String title, String vacancyUrl) {
        if (title == null || title.isBlank()) {
            return Optional.empty();
        }
        String normalized = normalizeTitle(title);
        if (normalized.length() > MAX_TITLE_LENGTH) {
            return Optional.empty();
        }

        Set<String> matchedRoles = new LinkedHashSet<>();
        for (var pattern : ScraperConfig.QA_JOB_TITLE_PATTERNS) {
            Matcher matcher = pattern.matcher(normalized);
            if (matcher.find()) {
                matchedRoles.add(matcher.group().trim());
            }
        }
        if (matchedRoles.isEmpty()) {
            return Optional.empty();
        }

        Set<String> matched = new LinkedHashSet<>(matchedRoles);
        String lower = normalized.toLowerCase(Locale.ROOT);
        boolean stackFound = false;
        for (String stack : ScraperConfig.STACK_KEYWORDS) {
            if (lower.contains(stack.toLowerCase(Locale.ROOT))) {
                stackFound = true;
                matched.add(stack);
            }
        }

        String priority = stackFound ? ScraperConfig.PRIORITY_HIGH : ScraperConfig.PRIORITY_GENERAL;
        return Optional.of(new MatchResult(priority, matched, normalized, vacancyUrl));
    }

    private static String normalizeTitle(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace('\n', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static boolean looksLikeVacancyUrl(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        for (String hint : ScraperConfig.VACANCY_URL_HINTS) {
            if (lower.contains(hint)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isExcludedPath(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        for (String segment : ScraperConfig.NON_VACANCY_PATH_SEGMENTS) {
            if (lower.contains(segment)) {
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