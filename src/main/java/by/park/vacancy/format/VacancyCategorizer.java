package by.park.vacancy.format;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;

import java.util.Locale;

public final class VacancyCategorizer {

    private VacancyCategorizer() {
    }

    public static VacancyGroup categorize(VacancyResult vacancy) {
        if (vacancy == null) {
            return VacancyGroup.MANUAL;
        }
        String haystack = normalize(
                vacancy.getJobTitle() + " " + vacancy.getDescription() + " " + vacancy.getMatchedKeywords()
        );
        if (containsAny(haystack,
                "junior", "джуниор", "стажер", "стажёр", "стажиров", "intern", "trainee",
                "без опыта", "entry level", "entry-level")) {
            return VacancyGroup.JUNIOR;
        }
        if (containsAny(haystack,
                "aqa", "sdet", "automation", "автотест", "автоматиз", "test automation")) {
            return VacancyGroup.AUTOMATION;
        }
        if (containsAny(haystack,
                "mobile", "android", "ios", "performance", "нагрузочн", "jmeter", "gatling", "k6")) {
            return VacancyGroup.MOBILE_PERF;
        }
        return VacancyGroup.MANUAL;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String value) {
        return Texts.nullToEmpty(value)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е')
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }
}
