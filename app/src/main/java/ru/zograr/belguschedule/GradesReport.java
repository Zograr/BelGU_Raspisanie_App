package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Only the fields needed for local computation. Never keep raw journal HTML or credentials. */
final class GradesReport {
    private static final Pattern BREAKS = Pattern.compile("[,;:/()]");
    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern ABSENCE = Pattern.compile("нн?");
    private static final Pattern CREDIT = Pattern.compile("дифф?\\.?\\s*зач\\.?|зач\\.?|з");
    final Map<String, List<Row>> weeks = new LinkedHashMap<>();
    private final Map<String, Stats> bySubject = new TreeMap<>();
    private final Stats all = new Stats();
    private boolean dirty;

    static final class Row {
        final String date, slot, subject, key;
        final List<String> marks;
        final boolean absent, closed;
        Row(String date, String slot, String subject, String value) {
            this.date = date;
            this.slot = slot.trim();
            this.subject = SPACE.matcher(subject.replace('\u00a0', ' ')).replaceAll(" ").trim();
            key = normalize(this.subject);
            List<String> results = new ArrayList<>();
            boolean missed = false;
            String text = normalize(value);
            for (String part : BREAKS.split(text)) {
                String token = part.trim();
                if (ABSENCE.matcher(token).matches()) missed = true;
                else if (numeric(token)) results.add(token);
                else if (CREDIT.matcher(token).matches()) results.add("зачёт");
                else if ("незач".equals(token) || "незач.".equals(token)) results.add("незачёт");
            }
            marks = results.isEmpty() ? Collections.emptyList() : results;
            absent = missed;
            closed = missed && GradesMark.closedAbsence(text);
        }

        // Rehydrate normalized marks without feeding them back through the website's token grammar.
        Row(String date, String slot, String subject, List<String> marks, boolean absent, boolean closed) {
            this.date = date;
            this.slot = slot;
            this.subject = subject;
            this.key = normalize(subject);
            this.marks = marks;
            this.absent = absent;
            this.closed = closed;
        }
    }

    private static String normalize(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private static boolean numeric(String value) {
        return value.length() == 1 && value.charAt(0) >= '2' && value.charAt(0) <= '5';
    }

    static final class Point {
        final String week;
        final double mean;

        Point(String week, double mean) {
            this.week = week;
            this.mean = mean;
        }
    }

    static final class Stats {
        String title = "";
        int lessons, missed, closed, sum, count;
        final List<Point> points = new ArrayList<>();
        private int weekSum, weekCount;

        void add(Row row) {
            lessons++;
            if (row.absent) missed++;
            if (row.closed) closed++;
            for (String mark : row.marks) {
                if (!numeric(mark)) continue;
                count++;
                sum += mark.charAt(0) - '0';
            }
        }

        void endWeek(String label) {
            if (count > weekCount) points.add(new Point(label, (double) (sum - weekSum) / (count - weekCount)));
            weekSum = sum;
            weekCount = count;
        }

        double average() {
            return count == 0 ? Double.NaN : (double) sum / count;
        }
    }

    void put(String week, List<Row> rows) {
        weeks.put(week, rows);
        dirty = true;
    }

    List<String> subjects() {
        compute();
        List<String> names = new ArrayList<>();
        for (Stats stats : bySubject.values()) names.add(stats.title);
        return names;
    }

    Stats stats(String subject) {
        compute();
        if (subject.isEmpty()) return all;
        Stats stats = bySubject.get(normalize(subject));
        return stats == null ? new Stats() : stats;
    }

    private void compute() {
        if (!dirty) return;
        bySubject.clear();
        all.points.clear();
        all.count = all.sum = all.weekSum = all.weekCount = all.lessons = all.missed = all.closed = 0;
        for (String week : GradesWeek.available(new ArrayList<>(weeks.keySet()), Integer.MAX_VALUE)) {
            for (Row row : weeks.get(week)) {
                if (row.key.isEmpty()) continue;
                Stats stats = bySubject.get(row.key);
                if (stats == null) {
                    stats = new Stats();
                    stats.title = row.subject;
                    bySubject.put(row.key, stats);
                }
                stats.add(row);
                all.add(row);
            }
            all.endWeek(week);
            for (Stats stats : bySubject.values()) stats.endWeek(week);
        }
        dirty = false;
    }

    /** Target in tenths. Solve without rounding the current average or using floating point. */
    static int needed(int sum, int count, int target, int future) {
        if (count > 0 && sum * 10 >= target * count) return 0;
        if (count == 0) return future * 10 >= target ? 1 : -1;
        int gain = future * 10 - target;
        if (gain <= 0) return -1;
        return (target * count - sum * 10 + gain - 1) / gain;
    }
}
