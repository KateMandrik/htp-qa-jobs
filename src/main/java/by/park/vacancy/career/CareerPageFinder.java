package by.park.vacancy.career;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.http.HttpFetcher;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class CareerPageFinder {

    private static final Logger log = LoggerFactory.getLogger(CareerPageFinder.class);

    public Set<String> findCareerPages(String website) {
        Set<String> urls = new LinkedHashSet<>();
        String normalizedBase = normalizeBaseUrl(website);
        if (normalizedBase == null) {
            return urls;
        }

        try {
            Document home = HttpFetcher.get(normalizedBase);
            collectCareerLinks(home, normalizedBase, urls);
        } catch (Exception e) {
            log.debug("Could not load homepage {}: {}", normalizedBase, e.getMessage());
        }

        if (urls.isEmpty()) {
            for (String path : ScraperConfig.STANDARD_CAREER_PATHS) {
                String candidate = joinUrl(normalizedBase, path);
                if (HttpFetcher.headStatus(candidate) == 200) {
                    urls.add(candidate);
                }
            }
        }
        return urls;
    }

    private void collectCareerLinks(Document doc, String baseUrl, Set<String> urls) {
        String baseHost = hostOf(baseUrl);
        for (Element anchor : doc.select("a[href]")) {
            String href = anchor.attr("abs:href");
            String text = anchor.text();
            if (href.isBlank() || !sameDomain(href, baseHost)) {
                continue;
            }
            String haystack = (text + " " + href).toLowerCase(Locale.ROOT);
            if (matchesCareerHint(haystack)) {
                urls.add(stripFragment(href));
            }
        }
    }

    private static boolean matchesCareerHint(String haystack) {
        for (String hint : ScraperConfig.CAREER_LINK_HINTS) {
            if (haystack.contains(hint.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeBaseUrl(String website) {
        try {
            URI uri = URI.create(website.trim());
            if (uri.getScheme() == null) {
                uri = URI.create("https://" + website.trim());
            }
            if (uri.getHost() == null) {
                return null;
            }
            String scheme = uri.getScheme();
            String host = uri.getHost();
            int port = uri.getPort();
            String portPart = port > 0 && port != 80 && port != 443 ? ":" + port : "";
            return scheme + "://" + host + portPart + "/";
        } catch (Exception e) {
            return null;
        }
    }

    private static String joinUrl(String base, String path) {
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1) + path;
        }
        return base + path;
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

    private static String stripFragment(String url) {
        int idx = url.indexOf('#');
        return idx >= 0 ? url.substring(0, idx) : url;
    }
}