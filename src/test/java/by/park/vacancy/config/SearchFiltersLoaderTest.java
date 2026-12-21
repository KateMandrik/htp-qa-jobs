package by.park.vacancy.config;

import by.park.vacancy.support.FixtureLoader;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchFiltersLoaderTest {

    @Test
    void loadsFiltersFromFixtureWithoutHardcodedPatterns() throws Exception {
        SearchFilters filters = FixtureLoader.filters("filters/test-search-filters.txt");
        assertFalse(filters.getJobTitlePatterns().isEmpty());
        assertTrue(filters.getCareerLinkHints().stream().anyMatch(h -> h.equalsIgnoreCase("career")));
        assertTrue(filters.getExcludedPathSegments().contains("/services/"));
    }

    @Test
    void classpathProductionFiltersAreReadable() {
        SearchFilters filters = SearchFiltersLoader.load("");
        assertFalse(filters.getJobTitlePatterns().isEmpty());
        assertFalse(filters.getStackKeywords().isEmpty());
    }

    @Test
    void rejectsBrokenRegexFromFixtureText() {
        String broken = """
                [job.title.patterns]
                (*broken
                """;
        assertThrows(IllegalStateException.class, () -> SearchFiltersLoader.parse(
                new BufferedReader(new java.io.StringReader(broken)), "broken-fixture"));
    }
}
