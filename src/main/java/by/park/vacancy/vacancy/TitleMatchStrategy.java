package by.park.vacancy.vacancy;

import java.util.Optional;

/**
 * Strategy for deciding whether a candidate string is a QA vacancy title.
 */
public interface TitleMatchStrategy {

    Optional<VacancyMatcher.MatchResult> match(String title, String vacancyUrl);
}
