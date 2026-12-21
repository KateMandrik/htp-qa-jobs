package by.park.vacancy.vacancy;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.support.FixtureLoader;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegexTitleMatchStrategyTest {

    static Stream<CSVRecord> fixtureCases() throws Exception {
        return FixtureLoader.csv("fixtures/title-match-cases.csv").stream();
    }

    @ParameterizedTest
    @MethodSource("fixtureCases")
    void matchesTitlesFromFixture(CSVRecord row) throws Exception {
        SearchFilters filters = FixtureLoader.filters("filters/test-search-filters.txt");
        RegexTitleMatchStrategy strategy = new RegexTitleMatchStrategy(filters);

        String title = row.get("title");
        boolean expectedMatch = Boolean.parseBoolean(row.get("expectedMatch"));
        Optional<VacancyMatcher.MatchResult> match = strategy.match(title, "https://example.test/jobs/1");

        assertEquals(expectedMatch, match.isPresent(), () -> "Unexpected match result for fixture title");
        if (expectedMatch) {
            String expectedPriority = row.get("expectedPriorityContains");
            assertTrue(match.get().priority().contains(expectedPriority));
        }
    }
}
