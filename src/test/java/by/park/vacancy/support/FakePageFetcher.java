package by.park.vacancy.support;

import by.park.vacancy.http.PageFetcher;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Test double for {@link PageFetcher}.
 */
public final class FakePageFetcher implements PageFetcher {

    private final Map<String, String> pages = new HashMap<>();
    private final Map<String, Integer> statuses = new HashMap<>();

    public FakePageFetcher put(String url, String html) {
        pages.put(url, html);
        statuses.put(url, 200);
        return this;
    }

    public FakePageFetcher status(String url, int code) {
        statuses.put(url, code);
        return this;
    }

    @Override
    public Document get(String url) throws IOException {
        String html = pages.get(url);
        if (html == null) {
            throw new IOException("No fake page for " + url);
        }
        return Jsoup.parse(html, url);
    }

    @Override
    public Document postForm(String url, Map<String, String> form) throws IOException {
        return get(url);
    }

    @Override
    public int status(String url) {
        return statuses.getOrDefault(url, -1);
    }
}
