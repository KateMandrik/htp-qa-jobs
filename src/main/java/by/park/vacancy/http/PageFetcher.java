package by.park.vacancy.http;

import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.Map;

public interface PageFetcher {

    Document get(String url) throws IOException;

    Document postForm(String url, Map<String, String> form) throws IOException;

    int status(String url);
}
