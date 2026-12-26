package by.park.vacancy.notify;

import by.park.vacancy.format.DigestFormatter;
import by.park.vacancy.model.VacancyResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Packs vacancy cards into Telegram-sized messages without technical match fields.
 */
public final class VacancyMessageBuilder {

    private final int maxLength;
    private final DigestFormatter formatter = new DigestFormatter();

    public VacancyMessageBuilder(int maxLength) {
        this.maxLength = maxLength;
    }

    public List<String> build(List<VacancyResult> entries) {
        List<String> messages = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        for (VacancyResult entry : entries) {
            String block = formatVacancyBlock(entry);
            if (block.length() > maxLength) {
                flush(buffer, messages);
                messages.add(block.substring(0, maxLength));
                continue;
            }
            if (buffer.length() > 0 && buffer.length() + 2 + block.length() > maxLength) {
                flush(buffer, messages);
            }
            if (buffer.length() > 0) {
                buffer.append("\n\n");
            }
            buffer.append(block);
        }
        flush(buffer, messages);
        return messages;
    }

    String formatVacancyBlock(VacancyResult entry) {
        return formatter.vacancyBlock(entry);
    }

    static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    static String escapeAttribute(String url) {
        if (url == null) {
            return "";
        }
        return escapeHtml(url).replace("\"", "&quot;");
    }

    private static void flush(StringBuilder buffer, List<String> messages) {
        if (buffer.length() > 0) {
            messages.add(buffer.toString());
            buffer.setLength(0);
        }
    }
}
