package by.park.vacancy.source;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.support.FakePageFetcher;
import by.park.vacancy.support.FixtureLoader;
import by.park.vacancy.vacancy.RegexTitleMatchStrategy;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobsDevByVacancySourceTest {

    @Test
    void parsesQaCardsAndSkipsOtherTitles() throws Exception {
        SearchFilters filters = FixtureLoader.filters("filters/test-search-filters.txt");
        JobsDevByVacancySource source = new JobsDevByVacancySource(
                new FakePageFetcher(),
                new RegexTitleMatchStrategy(filters)
        );
        VacancyResult parsed = source.fromCard(
                Jsoup.parse(FixtureLoader.resourceText("fixtures/jobs-devby.html"), "https://jobs.dev.by/vacancies")
                        .selectFirst(".vacancies-list-item")
        );
        assertEquals("EPAM Systems", parsed.getCompanyName());
        assertEquals("Alpha-QA Engineer", parsed.getJobTitle());
        assertEquals("jobs.dev.by", parsed.getSource());

        FakePageFetcher pages = new FakePageFetcher()
                .put("https://jobs.dev.by/vacancies", FixtureLoader.resourceText("fixtures/jobs-devby.html"))
                .put("https://jobs.dev.by/vacancies?filter%5Bsearch%5D=QA", FixtureLoader.resourceText("fixtures/jobs-devby.html"))
                .put("https://jobs.dev.by/vacancies?filter%5Bsearch%5D=%D1%82%D0%B5%D1%81%D1%82%D0%B8%D1%80%D0%BE%D0%B2%D1%89%D0%B8%D0%BA",
                        FixtureLoader.resourceText("fixtures/jobs-devby.html"))
                .put("https://jobs.dev.by/vacancies?filter%5Bsearch%5D=SDET", FixtureLoader.resourceText("fixtures/jobs-devby.html"));
        JobsDevByVacancySource listing = new JobsDevByVacancySource(pages, new RegexTitleMatchStrategy(filters));
        List<VacancyResult> vacancies = listing.fetchLatestVacancies(vacancy -> false);
        assertEquals(1, vacancies.size());
    }
}
