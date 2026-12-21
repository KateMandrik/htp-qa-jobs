package by.park.vacancy.http;

import by.park.vacancy.config.ScraperConfig;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

/**
 * HTTP adapter with retries. Uses default TLS verification (no trust-all).
 */
public final class JsoupPageFetcher implements PageFetcher {

    private static final Logger log = LoggerFactory.getLogger(JsoupPageFetcher.class);

    private final int retryAttempts;

    public JsoupPageFetcher(int retryAttempts) {
        this.retryAttempts = Math.max(1, retryAttempts);
    }

    @Override
    public Document get(String url) throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= retryAttempts; attempt++) {
            try {
                Connection.Response response = connect(url).method(Connection.Method.GET).execute();
                ensureSuccess(url, response.statusCode());
                return response.parse();
            } catch (IOException e) {
                last = e;
                log.debug("GET {} failed on attempt {}/{}: {}", url, attempt, retryAttempts, e.getMessage());
                sleepBackoff(attempt);
            }
        }
        throw last != null ? last : new IOException("GET failed: " + url);
    }

    @Override
    public Document postForm(String url, Map<String, String> form) throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= retryAttempts; attempt++) {
            try {
                Connection connection = connect(url).method(Connection.Method.POST);
                if (form != null) {
                    form.forEach(connection::data);
                }
                Connection.Response response = connection.execute();
                ensureSuccess(url, response.statusCode());
                return response.parse();
            } catch (IOException e) {
                last = e;
                log.debug("POST {} failed on attempt {}/{}: {}", url, attempt, retryAttempts, e.getMessage());
                sleepBackoff(attempt);
            }
        }
        throw last != null ? last : new IOException("POST failed: " + url);
    }

    @Override
    public int status(String url) {
        try {
            Connection.Response response = connect(url).method(Connection.Method.HEAD).execute();
            int code = response.statusCode();
            if (code == 405 || code == 403 || code == 400) {
                return connect(url).method(Connection.Method.GET).execute().statusCode();
            }
            return code;
        } catch (IOException e) {
            try {
                return connect(url).method(Connection.Method.GET).execute().statusCode();
            } catch (IOException ignored) {
                return -1;
            }
        }
    }

    private static Connection connect(String url) {
        return Jsoup.connect(url)
                .userAgent(ScraperConfig.USER_AGENT)
                .timeout(ScraperConfig.READ_TIMEOUT_MS)
                .ignoreHttpErrors(true)
                .followRedirects(true)
                .maxBodySize(0);
    }

    private static void ensureSuccess(String url, int status) throws IOException {
        if (status < 200 || status >= 400) {
            throw new IOException("HTTP " + status + " for " + url);
        }
    }

    private static void sleepBackoff(int attempt) {
        try {
            Thread.sleep(250L * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
