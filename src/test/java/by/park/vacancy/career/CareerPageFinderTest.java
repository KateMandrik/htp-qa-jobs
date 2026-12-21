package by.park.vacancy.career;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.support.FakePageFetcher;
import by.park.vacancy.support.FixtureLoader;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CareerPageFinderTest {

    @Test
    void findsCareerLinksAtsHostsAndSitemapEntries() throws Exception {
        SearchFilters filters = FixtureLoader.filters("filters/test-search-filters.txt");
        FakePageFetcher fetcher = new FakePageFetcher()
                .put("https://acme.example/", FixtureLoader.resourceText("fixtures/career-home.html"))
                .put("https://acme.example/sitemap.xml", FixtureLoader.resourceText("fixtures/sitemap.xml"));
        CareerPageFinder finder = new CareerPageFinder(fetcher, filters);

        Set<String> pages = finder.findCareerPages("https://acme.example");

        assertTrue(pages.stream().anyMatch(url -> url.contains("/jobs")));
        assertTrue(pages.stream().anyMatch(url -> url.contains("greenhouse.io")));
        assertTrue(pages.stream().anyMatch(url -> url.contains("/vacancies/qa")));
        assertTrue(pages.stream().noneMatch(url -> url.contains("other.example")));
    }
}
