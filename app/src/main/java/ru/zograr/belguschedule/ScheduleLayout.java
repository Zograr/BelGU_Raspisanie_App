package ru.zograr.belguschedule;

/** Reflow controls before a larger system font squeezes the content between them. */
final class ScheduleLayout {
    final boolean shortFilters;
    final boolean hideRepeatedTitle;
    final boolean splitTabs;
    final boolean stackLesson;
    final boolean singleColumn;
    final boolean scrollHeader;

    ScheduleLayout(int widthDp, int heightDp, float fontScale) {
        float scale = Math.max(1f, fontScale);
        float available = widthDp / scale;
        shortFilters = available < 334;
        hideRepeatedTitle = available < 320;
        splitTabs = available < 252;
        stackLesson = available < 326;
        singleColumn = available < 310;
        scrollHeader = heightDp / scale < 500;
    }

    String group(String number) {
        return (shortFilters ? number : "Группа " + number) + "\u00a0▾";
    }

    String subgroup(String label) {
        return (shortFilters ? label.replace(" подгруппа", " подгр.") : label) + "\u00a0▾";
    }

    String week(String period) {
        if (!stackLesson || !period.matches("\\d{2}\\.\\d{2}\\.\\d{4} — \\d{2}\\.\\d{2}\\.\\d{4}")) return period;
        if (!period.substring(6, 10).equals(period.substring(19))) return period;
        return period.substring(0, 5) + period.substring(10);
    }
}
