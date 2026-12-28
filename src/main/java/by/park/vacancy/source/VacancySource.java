package by.park.vacancy.source;

import by.park.vacancy.model.VacancyResult;

import java.util.List;
import java.util.function.Predicate;

public interface VacancySource {

    String sourceName();

    List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed);

    default VacancyResult fetchDetails(VacancyResult preview) {
        return preview;
    }
}
