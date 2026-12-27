package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dates on the journal can use dot or slash separators and two or four year digits. */
final class GradesWeek {
    private static final Pattern DATE = Pattern.compile(
            "(?<!\\d)(\\d{1,2})[./](\\d{1,2})[./](\\d{4}|\\d{2})(?!\\d)");

    static String termLabel(String text) {
        return text.length() == 1 && Character.isDigit(text.charAt(0)) ? text + "-й семестр" : text;
    }

    static List<String> pollWindow(List<String> available, int offset) {
        int n = available.size();
        if (n <= 3) return available;
        List<String> result = new ArrayList<>(available.subList(n - 2, n));
        result.add(available.get(Math.max(0, offset) % (n - 2)));
        return result;
    }

    static int firstDay(String label) {
        Matcher match = DATE.matcher(label);
        return match.find() ? day(match) : 0;
    }

    static List<String> available(List<String> labels, int today) {
        Map<String, Integer> dates = new LinkedHashMap<>();
        Set<Integer> starts = new HashSet<>();
        boolean dated = true;
        for (String label : labels) {
            if (label == null || label.trim().isEmpty()) continue;
            Matcher match = DATE.matcher(label);
            int from = 0;
            if (match.find()) {
                from = day(match);
                if (from == 0 || from > today || !starts.add(from)) continue;
            } else dated = false;
            dates.put(label, from);
        }
        List<String> result = new ArrayList<>(dates.keySet());
        if (dated) Collections.sort(result, (a, b) -> Integer.compare(dates.get(a), dates.get(b)));
        return result;
    }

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
        return ScheduleDataHelper.validDate(year, month, day) ? year * 10000 + month * 100 + day : 0;
    }

    private GradesWeek() {}
}
