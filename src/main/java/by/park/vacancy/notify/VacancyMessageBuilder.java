package by.park.vacancy.notify;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.vacancy.AutomationDetector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builder that packs vacancy cards into Telegram-sized messages.
 */
public final class VacancyMessageBuilder {

    private final int maxLength;
    private final AutomationDetector automationDetector;

    public VacancyMessageBuilder(int maxLength, AutomationDetector automationDetector) {
        this.maxLength = maxLength;
        this.automationDetector = automationDetector;
    }

    public List<String> build(List<VacancyResult> entries) {
        List<VacancyResult> ordered = entries.stream()
                .sorted(Comparator
                        .comparing(VacancyResult::isNew).reversed()
                        .thenComparing(automationDetector::isAutomation).reversed())
                .toList();

        List<String> messages = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();

        long newCount = ordered.stream().filter(VacancyResult::isNew).count();
        String header = "📋 <b>QA-вакансии</b>: " + ordered.size()
                + " · 🔥 новых: " + newCount;
        buffer.append(header);

        for (VacancyResult entry : ordered) {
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
        boolean automation = automationDetector.isAutomation(entry);
        String title = highlightTitle(entry.isNew(), automation);
        String jobTitle = escapeHtml(entry.getJobTitle());
        if (entry.isNew() || automation) {
            jobTitle = "🔥 " + jobTitle;
        }
        return title + "\n"
                + "🏢 <b>Компания:</b> " + escapeHtml(entry.getCompanyName()) + "\n"
                + "💼 <b>Вакансия:</b> " + jobTitle + "\n"
                + "🎯 <b>Приоритет:</b> " + escapeHtml(entry.getPriority()) + "\n"
                + "🔑 <b>Совпадение:</b> " + escapeHtml(entry.getMatchedKeywords()) + "\n"
                + "🔗 <a href=\"" + escapeAttribute(entry.getVacancyUrl()) + "\">Открыть вакансию</a>";
    }

    static String highlightTitle(boolean isNew, boolean automation) {
        if (isNew && automation) {
            return "🔥🔥 <b>NEW</b> · <b>AQA</b> · новая вакансия по автоматизации";
        }
        if (isNew) {
            return "🔥 <b>NEW</b> · новая QA-вакансия";
        }
        if (automation) {
            return "🔥 <b>AQA</b> · автоматизация тестирования";
        }
        return "📋 <b>QA-вакансия</b>";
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
