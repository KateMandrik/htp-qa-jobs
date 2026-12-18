package by.park.vacancy.http;

import by.park.vacancy.config.ScraperConfig;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;

public final class HttpFetcher {

    private static final SSLContext TRUST_ALL_SSL = createTrustAllSslContext();
    private static final SSLSocketFactory TRUST_ALL_FACTORY =
            TRUST_ALL_SSL != null ? TRUST_ALL_SSL.getSocketFactory() : null;
    private HttpFetcher() {
    }

    static {
        if (TRUST_ALL_FACTORY != null) {
            HttpsURLConnection.setDefaultSSLSocketFactory(TRUST_ALL_FACTORY);
            HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
        }
    }

    public static Connection connect(String url) {
        Connection connection = Jsoup.connect(url)
                .userAgent(ScraperConfig.USER_AGENT)
                .timeout(ScraperConfig.READ_TIMEOUT_MS)
                .ignoreHttpErrors(true)
                .followRedirects(true)
                .maxBodySize(0);

        if (TRUST_ALL_FACTORY != null) {
            connection.sslSocketFactory(TRUST_ALL_FACTORY);
        }
        return connection;
    }

    public static Document get(String url) throws IOException {
        return connect(url).get();
    }

    public static int headStatus(String url) {
        try {
            Connection.Response response = connect(url).method(Connection.Method.HEAD).execute();
            return response.statusCode();
        } catch (IOException e) {
            try {
                Connection.Response response = connect(url).method(Connection.Method.GET).execute();
                return response.statusCode();
            } catch (IOException ignored) {
                return -1;
            }
        }
    }

    private static SSLContext createTrustAllSslContext() {
        try {
            TrustManager[] trustManagers = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
            };
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustManagers, new SecureRandom());
            return context;
        } catch (Exception e) {
            return null;
        }
    }
}