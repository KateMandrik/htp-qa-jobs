package by.park.vacancy.util;

import by.park.vacancy.config.ScraperConfig;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

public final class UrlUtil {

    private UrlUtil() {
    }

    public static String normalizeWebsite(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        return trimmed;
    }

    public static String resolve(String baseUrl, String href) {
        try {
            URI base = new URI(baseUrl);
            return base.resolve(href).toString();
        } catch (URISyntaxException e) {
            return href;
        }
    }

    public static Optional<String> registrableDomain(String url) {
        try {
            URI uri = new URI(normalizeWebsite(url));
            String host = uri.getHost();
            if (host == null) {
                return Optional.empty();
            }
            return Optional.of(host.toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    public static boolean isSameSite(String baseUrl, String linkUrl) {
        Optional<String> baseHost = registrableDomain(baseUrl);
        Optional<String> linkHost = registrableDomain(linkUrl);
        if (baseHost.isEmpty() || linkHost.isEmpty()) {
            return false;
        }
        String base = baseHost.get();
        String link = linkHost.get();
        return link.equals(base) || link.endsWith("." + base) || base.endsWith("." + link);
    }

    public static boolean isAcceptableCompanyWebsite(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        if (ScraperConfig.isSocialUrl(url)) {
            return false;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    public static String stripFragment(String url) {
        int hash = url.indexOf('#');
        return hash >= 0 ? url.substring(0, hash) : url;
    }
}