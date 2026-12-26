package by.park.vacancy.format;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class DigestFormatter {

    public static final int TELEGRAM_SAFE_LIMIT = 3500;
    private static final ZoneId MINSK = ZoneId.of("Europe/Minsk");
    private static final String[] MONTHS = {
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря"
    };

    public List<GroupBucket> group(List<VacancyResult> vacancies) {
        Map<VacancyGroup, GroupBucket> groups = new EnumMap<>(VacancyGroup.class);
        for (VacancyResult vacancy : vacancies) {
            VacancyGroup group = VacancyCategorizer.categorize(vacancy);
            groups.computeIfAbsent(group, GroupBucket::new).vacancies.add(vacancy);
        }
        List<GroupBucket> ordered = new ArrayList<>();
        for (VacancyGroup group : VacancyGroup.values()) {
            GroupBucket bucket = groups.get(group);
            if (bucket != null && !bucket.vacancies.isEmpty()) {
                ordered.add(bucket);
            }
        }
        return ordered;
    }

    public String starterDigest() {
        return "⏳ <b>Формируем свежую подборку QA-вакансий...</b>";
    }

    public String formatMainDigest(List<GroupBucket> groups, List<String> groupPostUrls) {
        return formatMainDigest(groups, groupPostUrls, LocalDate.now(MINSK));
    }

    String formatMainDigest(List<GroupBucket> groups, List<String> groupPostUrls, LocalDate date) {
        if (groups == null || groups.isEmpty()) {
            throw new IllegalArgumentException("Main digest requires at least one group");
        }
        if (groupPostUrls == null || groupPostUrls.size() != groups.size()) {
            throw new IllegalArgumentException("Each group must have a matching post URL");
        }
        int total = 0;
        for (GroupBucket group : groups) {
            total += group.vacancies.size();
        }
        StringBuilder digest = new StringBuilder();
        digest.append("🗓 <b>QA-вакансии на ")
                .append(formatDate(date))
                .append(" • ")
                .append(total)
                .append(' ')
                .append(vacancyWord(total))
                .append("</b>");
        for (int i = 0; i < groups.size(); i++) {
            GroupBucket group = groups.get(i);
            int count = group.vacancies.size();
            digest.append('\n')
                    .append(group.group.emoji())
                    .append(" <a href=\"")
                    .append(Texts.escapeAttribute(groupPostUrls.get(i)))
                    .append("\">")
                    .append(Texts.escapeHtml(group.group.title()))
                    .append("</a> — ")
                    .append(count)
                    .append(' ')
                    .append(vacancyWord(count));
        }
        digest.append("\n\n#QA #AQA #вакансии");
        String html = "<blockquote>" + digest + "</blockquote>";
        if (html.length() > TELEGRAM_SAFE_LIMIT) {
            throw new IllegalStateException("Main digest exceeds Telegram limit: " + html.length());
        }
        return html;
    }

    public List<String> formatGroupPosts(GroupBucket group) {
        List<String> posts = new ArrayList<>();
        String header = group.group.emoji()
                + " <b>"
                + Texts.escapeHtml(group.group.title())
                + " • "
                + group.vacancies.size()
                + " "
                + vacancyWord(group.vacancies.size())
                + "</b>";
        StringBuilder current = new StringBuilder(header);
        for (VacancyResult vacancy : group.vacancies) {
            String block = vacancyBlock(vacancy);
            if (current.length() + 2 + block.length() > TELEGRAM_SAFE_LIMIT && current.length() > header.length()) {
                posts.add(current.toString());
                current = new StringBuilder(header);
            }
            current.append("\n\n").append(block);
        }
        posts.add(current.toString());
        return posts;
    }

    public String vacancyBlock(VacancyResult vacancy) {
        StringBuilder block = new StringBuilder();
        block.append("✅ <b>").append(Texts.escapeHtml(vacancy.getJobTitle())).append("</b>");
        if (vacancy.isPvtResident()) {
            block.append(" · <b>ПВТ</b>");
        }
        block.append('\n');
        block.append("🏢 ").append(Texts.escapeHtml(vacancy.getCompanyName()));
        String extra = joinMeta(vacancy.getSalaryText(), vacancy.getWorkFormat());
        if (!extra.isBlank()) {
            block.append(" · ").append(Texts.escapeHtml(extra));
        }
        block.append('\n');
        block.append("👉 <a href=\"")
                .append(Texts.escapeAttribute(vacancy.getVacancyUrl()))
                .append("\">Откликнуться на вакансию</a>");
        return block.toString();
    }

    static String joinMeta(String salary, String format) {
        String left = Texts.nullToEmpty(salary).trim();
        String right = Texts.nullToEmpty(format).trim();
        if (left.isBlank()) {
            return right;
        }
        if (right.isBlank()) {
            return left;
        }
        return left + " · " + right;
    }

    static String vacancyWord(int count) {
        int mod100 = count % 100;
        int mod10 = count % 10;
        if (mod100 >= 11 && mod100 <= 14) {
            return "вакансий";
        }
        if (mod10 == 1) {
            return "вакансия";
        }
        if (mod10 >= 2 && mod10 <= 4) {
            return "вакансии";
        }
        return "вакансий";
    }

    static String formatDate(LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS[date.getMonthValue() - 1];
    }

    public static final class GroupBucket {
        private final VacancyGroup group;
        private final List<VacancyResult> vacancies = new ArrayList<>();

        private GroupBucket(VacancyGroup group) {
            this.group = group;
        }

        public VacancyGroup group() {
            return group;
        }

        public List<VacancyResult> vacancies() {
            return vacancies;
        }
    }
}
