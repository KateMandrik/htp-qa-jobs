package by.park.vacancy.career;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.http.PageFetcher;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CareerPageFinder {

    private static final Logger log = LoggerFactory.getLogger(CareerPageFinder.class);
    private static final Pattern SITEMAP_LOC = Pattern.compile("(?is)<loc>\\s*([^<]+)\\s*</loc>");
    private static final int MAX_SITEMAP_MATCHES = 12;

    private final PageFetcher pageFetcher;
    private final SearchFilters filters;

    public CareerPageFinder(PageFetcher pageFetcher, SearchFilters filters) {
        this.pageFetcher = pageFetcher;
        this.filters = filters;
    }

    public Set<String> findCareerPages(String website) {
        Set<String> urls = new LinkedHashSet<>();
        String normalizedBase = normalizeBaseUrl(website);
        if (normalizedBase == null) {
            return urls;
        }

        try {
            Document home = pageFetcher.get(normalizedBase);
            collectCareerLinks(home, normalizedBase, urls);
        } catch (Exception e) {
            log.debug("Could not load homepage {}: {}", normalizedBase, e.getMessage());
        }

        collectSitemapCareerLinks(normalizedBase, urls);

        for (String path : filters.getStandardCareerPaths()) {
            String candidate = joinUrl(normalizedBase, path);
            if (urls.contains(candidate)) {
                continue;
            }
            if (pageFetcher.status(candidate) == 200) {
                urls.add(candidate);
            }
        }
        return urls;
    }

    /**
     * Fast career discovery for the weekly PVT crawl: homepage links plus a few standard paths.
     */
    public Set<String> findCareerPagesFast(String website) {
        Set<String> urls = new LinkedHashSet<>();
        String normalizedBase = normalizeBaseUrl(website);
        if (normalizedBase == null) {
            return urls;
        }
        try {
            Document home = pageFetcher.get(normalizedBase);
            collectCareerLinks(home, normalizedBase, urls);
        } catch (Exception e) {
            log.debug("Could not load homepage {}: {}", normalizedBase, e.getMessage());
        }
        if (!urls.isEmpty()) {
            return urls;
        }
        for (String path : List.of("/careers", "/career", "/jobs", "/vacancies")) {
            String candidate = joinUrl(normalizedBase, path);
            try {
                pageFetcher.get(candidate);
                urls.add(candidate);
                break;
            } catch (Exception ignored) {
                // try the next standard path
            }
        }
        return urls;
    }

    private void collectCareerLinks(Document doc, String baseUrl, Set<String> urls) {
        String baseHost = hostOf(baseUrl);
        for (Element anchor : doc.select("a[href]")) {
            String href = anchor.attr("abs:href");
            String text = anchor.text();
            if (href.isBlank() || !isAllowedCareerHost(href, baseHost)) {
                continue;
            }
            String haystack = (text + " " + href).toLowerCase(Locale.ROOT);
            if (matchesCareerHint(haystack) || isAllowedExternalHost(href, baseHost)) {
                urls.add(stripFragment(href));
            }
        }
    }

    private void collectSitemapCareerLinks(String baseUrl, Set<String> urls) {
        String sitemapUrl = joinUrl(baseUrl, "/sitemap.xml");
        try {
            Document sitemap = pageFetcher.get(sitemapUrl);
            String xml = sitemap.outerHtml() + "\n" + sitemap.html();
            Matcher matcher = SITEMAP_LOC.matcher(xml);
            String baseHost = hostOf(baseUrl);
            int added = 0;
            while (matcher.find() && added < MAX_SITEMAP_MATCHES) {
                String loc = matcher.group(1).trim();
                if (tryAddSitemapLoc(loc, baseHost, urls)) {
                    added++;
                }
            }
            for (Element locEl : sitemap.select("loc")) {
                if (added >= MAX_SITEMAP_MATCHES) {
                    break;
                }
                if (tryAddSitemapLoc(locEl.text(), baseHost, urls)) {
                    added++;
                }
            }
        } catch (Exception e) {
            log.debug("No sitemap career links for {}: {}", baseUrl, e.getMessage());
        }
    }

    private boolean tryAddSitemapLoc(String loc, String baseHost, Set<String> urls) {
        if (loc == null || loc.isBlank() || !isAllowedCareerHost(loc, baseHost)) {
            return false;
        }
        String haystack = loc.toLowerCase(Locale.ROOT);
        if (matchesCareerHint(haystack) || matchesVacancyHint(haystack)) {
            return urls.add(stripFragment(loc));
        }
        return false;
    }

    private boolean matchesVacancyHint(String haystack) {
        for (String hint : filters.getVacancyUrlHints()) {
            if (haystack.contains(hint.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesCareerHint(String haystack) {
        for (String hint : filters.getCareerLinkHints()) {
            if (haystack.contains(hint.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean isAllowedCareerHost(String url, String baseHost) {
        return sameDomain(url, baseHost) || isAllowedExternalHost(url, baseHost);
    }

    private boolean isAllowedExternalHost(String url, String baseHost) {
        String host = hostOf(url);
        if (host == null || host.isBlank() || host.equalsIgnoreCase(baseHost)) {
            return false;
        }
        String lower = host.toLowerCase(Locale.ROOT);
        for (String allowed : filters.getAllowedCareerHosts()) {
            String needle = allowed.toLowerCase(Locale.ROOT);
            if (lower.equals(needle) || lower.endsWith("." + needle)) {
                return true;
            }
        }
        return false;
    }

    static String normalizeBaseUrl(String website) {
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
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1) + normalizedPath;
        }
        return base + normalizedPath;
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
