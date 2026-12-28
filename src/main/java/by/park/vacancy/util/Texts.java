package by.park.vacancy.util;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Texts {

    private static final Pattern LEGAL_FORM = Pattern.compile(
            "^(ооо|оао|зао|сооо|чуп|уп|руп|одо|ип|llc|ltd|inc|ooo|zao|oao|"
                    + "частное предприятие|унитарное предприятие|общество с ограниченной ответственностью)\\s+"
    );
    private static final Pattern NON_KEY = Pattern.compile("[^\\p{L}\\p{N}]+");

    private Texts() {
    }

    public static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static String escapeAttribute(String url) {
        return escapeHtml(url).replace("\"", "&quot;");
    }

    public static String normalizeKey(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.toLowerCase(Locale.ROOT)
                .replace('ё', 'е')
                .replace('\u00A0', ' ')
                .trim();
        normalized = LEGAL_FORM.matcher(normalized).replaceFirst("");
        normalized = NON_KEY.matcher(normalized).replaceAll(" ").replaceAll("\\s+", " ").trim();
        return normalized;
    }
}
