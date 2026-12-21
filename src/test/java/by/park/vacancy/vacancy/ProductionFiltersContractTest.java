package by.park.vacancy.vacancy;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.config.SearchFiltersLoader;
import by.park.vacancy.support.FixtureLoader;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductionFiltersContractTest {

    static Stream<CSVRecord> fixtureCases() throws Exception {
        return FixtureLoader.csv("fixtures/production-title-cases.csv").stream();
    }

    @ParameterizedTest
    @MethodSource("fixtureCases")
    void productionFiltersFollowFixtureContract(CSVRecord row) {
        SearchFilters filters = SearchFiltersLoader.load("");
        RegexTitleMatchStrategy strategy = new RegexTitleMatchStrategy(filters);
        Optional<VacancyMatcher.MatchResult> match =
                strategy.match(row.get("title"), "https://example.test/vacancy");
        boolean expected = Boolean.parseBoolean(row.get("expectedMatch"));
        assertEquals(expected, match.isPresent());
    }
}
