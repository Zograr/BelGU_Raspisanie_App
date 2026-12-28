package ru.zograr.belguschedule;

import java.util.regex.Pattern;

/** One five-minute pause measured from the published start, independent of the slot number. */
final class LessonBreak {
    private static final int DAY = 24 * 60;
    private static final int BEFORE = 45;
    private static final int LENGTH = 5;

    // Both raw site labels ("конс.", "диф. зач.") and formatted card labels ("Зачёт • …").
    // Only the type at the beginning counts, never words inside a course title.
    private static final Pattern EXCLUDED = Pattern.compile(
            "(?iu)^\\s*(?:(?:\\(\\s*п/г\\s*[^)]*\\)|[12]\\s*(?:подгруппа\\s*)?•)\\s*)?"
                    + "(?:конс(?:ульт(?:аци[яи])?)?"
                    + "|(?:дифф?(?:еренцированный)?\\.?\\s*[-–]?\\s*)?зач(?:[её]т)?"
                    + "|(?:(?:гос(?:ударственный)?\\.?|квалификационный|демонстрационный)\\s*)?экз(?:амен[ы]?)?)"
                    + "(?=\\.|\\s|[•:(–-]|$)");

    private LessonBreak() {}

    static String time(int start, int end, String lesson) {
        if (start < 0 || start >= DAY || end < 0 || end >= DAY
                || (end - start + DAY) % DAY <= BEFORE + LENGTH
                || lesson == null || lesson.isEmpty() || EXCLUDED.matcher(lesson).find()) return "";
        return clock(start + BEFORE) + "–" + clock(start + BEFORE + LENGTH);
    }

    private static String clock(int value) {
        int minute = value % 60;
        return (value % DAY) / 60 + (minute < 10 ? ":0" : ":") + minute;
    }
}
