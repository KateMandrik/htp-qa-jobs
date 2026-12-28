package by.park.vacancy.http;

import by.park.vacancy.config.ScraperConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class RawHttpClient {

    private static final Logger log = LoggerFactory.getLogger(RawHttpClient.class);

    private final HttpClient client;
    private final int retryAttempts;
    private final Duration readTimeout;

    public RawHttpClient(int retryAttempts) {
        this.retryAttempts = Math.max(1, retryAttempts);
        this.readTimeout = Duration.ofMillis(ScraperConfig.READ_TIMEOUT_MS);
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(ScraperConfig.CONNECT_TIMEOUT_MS))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String get(String url) throws IOException {
        return get(url, Map.of());
    }

    public String get(String url, Map<String, String> headers) throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= retryAttempts; attempt++) {
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(readTimeout)
                        .header("User-Agent", ScraperConfig.USER_AGENT)
                        .header("Accept", "application/json,text/html;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                        .GET();
                if (headers != null) {
                    headers.forEach(builder::header);
                }
                HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 200 || response.statusCode() >= 400) {
                    throw new IOException("HTTP " + response.statusCode() + " for " + url);
                }
                return response.body();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while fetching " + url, e);
            } catch (IOException e) {
                last = e;
                log.debug("GET {} failed on attempt {}/{}: {}", url, attempt, retryAttempts, e.getMessage());
            }
        }
        throw last != null ? last : new IOException("GET failed: " + url);
    }
}
