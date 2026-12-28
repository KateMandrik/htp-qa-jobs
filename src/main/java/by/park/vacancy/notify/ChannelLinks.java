package by.park.vacancy.notify;

public final class ChannelLinks {

    private ChannelLinks() {
    }

    public static String messageUrl(String chatId, long messageId) {
        if (chatId == null || chatId.isBlank()) {
            throw new IllegalArgumentException("chatId is required to build a Telegram post URL");
        }
        if (messageId <= 0L) {
            throw new IllegalArgumentException("messageId must be positive, got: " + messageId);
        }
        String id = chatId.trim();
        if (id.startsWith("@")) {
            return "https://t.me/" + id.substring(1) + "/" + messageId;
        }
        if (id.startsWith("-100") && id.length() > 4 && isDigits(id.substring(4))) {
            return "https://t.me/c/" + id.substring(4) + "/" + messageId;
        }
        if (isDigits(id) || (id.startsWith("-") && isDigits(id.substring(1)))) {
            String numeric = id.startsWith("-") ? id.substring(1) : id;
            if (numeric.startsWith("100") && numeric.length() > 3) {
                numeric = numeric.substring(3);
            }
            return "https://t.me/c/" + numeric + "/" + messageId;
        }
        return "https://t.me/" + id + "/" + messageId;
    }

    private static boolean isDigits(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
