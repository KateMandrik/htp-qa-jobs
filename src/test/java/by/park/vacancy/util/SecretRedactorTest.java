package by.park.vacancy.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretRedactorTest {

    @Test
    void redactsExplicitSecretAndTelegramTokenPattern() {
        String secret = "super-secret-token";
        String raw = "Failed URL https://api.telegram.org/bot123456:AAExampleToken_1/sendMessage and " + secret;
        String redacted = SecretRedactor.redact(raw, secret);
        assertFalse(redacted.contains(secret));
        assertFalse(redacted.contains("AAExampleToken_1"));
        assertTrue(redacted.contains("bot***"));
    }
}
