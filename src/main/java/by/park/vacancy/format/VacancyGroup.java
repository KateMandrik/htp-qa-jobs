package by.park.vacancy.format;

public enum VacancyGroup {
    JUNIOR("✅", "Junior / Стажировка"),
    AUTOMATION("⚙️", "Automation QA / SDET"),
    MOBILE_PERF("📱", "Mobile & Performance QA"),
    MANUAL("🔵", "Middle / Senior Manual QA");

    private final String emoji;
    private final String title;

    VacancyGroup(String emoji, String title) {
        this.emoji = emoji;
        this.title = title;
    }

    public String emoji() {
        return emoji;
    }

    public String title() {
        return title;
    }
}
