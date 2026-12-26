package ru.zograr.belguschedule;

import java.util.GregorianCalendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dates on the journal can use dot or slash separators and two or four year digits. */
final class GradesWeek {
    private static final Pattern DATE = Pattern.compile(
            "(?<!\\d)(\\d{1,2})[./](\\d{1,2})[./](\\d{4}|\\d{2})(?!\\d)");

    static boolean matches(String week, List<String> dates, boolean tableUpdated) {
        if (week == null || week.trim().isEmpty() || dates.isEmpty()) return false;
        Matcher range = DATE.matcher(week);
        // The select changes before the AJAX response. Without dates the table itself must change.
        if (!range.find()) return tableUpdated;
        int from = day(range);
        if (from == 0 || !range.find()) return false;
        int to = day(range);
        if (to < from) return false;
        boolean found = false;
        for (String date : dates) {
            if (date == null || date.trim().isEmpty()) continue;
            Matcher row = DATE.matcher(date.trim());
            if (!row.matches()) return false;
            int current = day(row);
            if (current < from || current > to) return false;
            found = true;
        }
        return found;
    }

    private static int day(Matcher date) {
        int year = Integer.parseInt(date.group(3));
        if (date.group(3).length() == 2) year += 2000;
        int month = Integer.parseInt(date.group(2));
        int day = Integer.parseInt(date.group(1));
        GregorianCalendar calendar = new GregorianCalendar(year, month - 1, day);
        calendar.setLenient(false);
        try {
            calendar.getTimeInMillis();
            return year * 10000 + month * 100 + day;
        } catch (IllegalArgumentException invalidDate) {
            return 0;
        }
    }

    private GradesWeek() {}
}
