package by.park.vacancy.vacancy;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Keeps only software QA titles and drops factory / construction quality roles.
 */
public final class ItQaFilter {

    private static final Pattern IT_MARKER = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])("
                    + "qa|qc|aqa|sdet|тестировщик\\w*|тестированию|автотест\\w*|"
                    + "test\\s+engineer|quality\\s+assurance"
                    + ")(?![\\p{L}\\p{N}])"
    );
    private static final Pattern BLACKLIST = Pattern.compile(
            "(?iu)("
                    + "(?<![\\p{L}\\p{N}])отк(?![\\p{L}\\p{N}])|"
                    + "(?<![\\p{L}\\p{N}])гост(?![\\p{L}\\p{N}])|"
                    + "iso\\s*9001|исо\\s*9001|"
                    + "пищев|строитель|производств|машиностроен|"
                    + "лаборант|дефектоскопист|сварк|"
                    + "сертификации\\s+продукции|аудит\\s+качества"
                    + ")"
    );

    private ItQaFilter() {
    }

    public static boolean accept(VacancyResult vacancy) {
        if (vacancy == null || !hasItMarker(vacancy.getJobTitle())) {
            return false;
        }
        String haystack = normalize(vacancy.getJobTitle() + " " + vacancy.getDescription());
        return !BLACKLIST.matcher(haystack).find();
    }

    public static boolean hasItMarker(String title) {
        return IT_MARKER.matcher(normalize(title)).find();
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
