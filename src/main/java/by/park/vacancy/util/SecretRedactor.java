package by.park.vacancy.util;

/**
 * Removes secrets from log and exception text.
 */
public final class SecretRedactor {

    private SecretRedactor() {
    }

    public static String redact(String text, String... secrets) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String result = text;
        if (secrets != null) {
            for (String secret : secrets) {
                if (secret != null && secret.length() >= 4) {
                    result = result.replace(secret, "***");
                }
            }
        }
        return result.replaceAll("bot\\d+:[A-Za-z0-9_-]+", "bot***");
    }
}
