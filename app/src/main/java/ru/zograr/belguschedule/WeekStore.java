package ru.zograr.belguschedule;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only verified, parsed timetables. Group and directory budgets are independent. */
final class WeekStore {
    private static final String DIRECTORY = "directory_weeks";
    private static final String PREFIX = "week/";
    private static final String CLEANED = "weeks_cleaned";
    private static final Pattern OLD = Pattern.compile(
            "(last_text|last_date|last_updated|preview_week|preview_text|preview_updated|browsed_weeks)"
                    + "_(?:([0-9]{16})_)?([0-9]{1,15})_week");
    private static final Pattern ID = Pattern.compile("[0-9]{1,15}");
    private static final Pattern WEEK = Pattern.compile("[0-9]{16}");
    private static final Pattern KEY = Pattern.compile("week/(GROUP|TEACHER|ROOM)/[0-9]{1,15}/([0-9]{16})");
    static final int MAX_ENTRIES = 40;
    static final int MAX_CHARS = 256 * 1024;
    private static final int MAX_WEEK_CHARS = 64 * 1024;

    private WeekStore() {}

    static String key(ScheduleDataHelper.Directory type, String id, String week) {
        return PREFIX + (type == null ? "GROUP" : type.name()) + "/" + id + "/" + week;
    }

    private static SharedPreferences file(Context context, boolean groups) {
        return groups ? ScheduleDataHelper.prefs(context)
                : context.getSharedPreferences(DIRECTORY, Context.MODE_PRIVATE);
    }

    static synchronized void cleanDirectory(Context context) {
        prepare(context, false, ScheduleDataHelper.currentWeekKey());
    }

    private static SharedPreferences prepare(Context context, boolean groups, String current) {
        SharedPreferences prefs = file(context, groups);
        if (!current.equals(prefs.getString(CLEANED, ""))) {
            update(prefs, current, groups ? ScheduleDataHelper.group(context) : "", null, null);
        }
        return prefs;
    }

    static synchronized ScheduleDataHelper.CachedSchedule read(Context context, ScheduleDataHelper.Directory type,
                                                               String id, String week) {
        String current = ScheduleDataHelper.currentWeekKey();
        SharedPreferences prefs = prepare(context, type == null, current);
        String value = prefs.getString(key(type, id, week), null);
        return unpack(value, week, type != null);
    }

    static synchronized void save(Context context, ScheduleDataHelper.Directory type, String id,
                                  String week, String text) {
        String current = ScheduleDataHelper.currentWeekKey();
        if (!ID.matcher(id).matches() || !retained(week, current) || !week.equals(ScheduleDataHelper.shiftWeek(week, 0))
                || !valid(text, week, type != null)) return;
        SharedPreferences prefs = file(context, type == null);
        update(prefs, current, type == null ? ScheduleDataHelper.group(context) : "",
                key(type, id, week), System.currentTimeMillis() + "\n" + text);
    }

    private static void update(SharedPreferences prefs, String current, String group, String key, String value) {
        Map<String, ?> before = prefs.getAll();
        Map<String, String> weeks = new HashMap<>();
        SharedPreferences.Editor edit = prefs.edit();
        boolean migrate = !group.isEmpty() && !before.containsKey(CLEANED);
        for (Map.Entry<String, ?> item : before.entrySet()) {
            String name = item.getKey();
            if (name.startsWith(PREFIX)) {
                if (item.getValue() instanceof String) weeks.put(name, (String) item.getValue());
                else edit.remove(name);
            } else if (migrate && name.startsWith("schedule_cache_revision_")) {
                edit.remove(name);
            } else if (migrate && OLD.matcher(name).matches()) {
                migrate(before, weeks, name, current);
                edit.remove(name);
            }
        }
        if (key != null) weeks.put(key, value);
        trim(weeks, current, group, key);
        for (String name : before.keySet()) {
            if (name.startsWith(PREFIX) && !weeks.containsKey(name)) edit.remove(name);
        }
        for (Map.Entry<String, String> entry : weeks.entrySet()) {
            if (!entry.getValue().equals(before.get(entry.getKey()))) edit.putString(entry.getKey(), entry.getValue());
        }
        edit.putString(CLEANED, current).apply();
    }

    // Migrate 1.22 in the same preference edit, including already browsed and widget preview weeks.
    static void migrate(Map<String, ?> before, Map<String, String> weeks, String name, String current) {
        Matcher old = OLD.matcher(name);
        if (!old.matches() || !old.group(1).endsWith("_text")) return;
        boolean preview = name.startsWith("preview");
        String id = old.group(3);
        String week = preview ? string(before, ScheduleDataHelper.cacheKey("preview_week", id)) : old.group(2);
        if (week == null) week = current;
        String text = string(before, name);
        if (!retained(week, current) || !week.equals(ScheduleDataHelper.shiftWeek(week, 0))
                || !valid(text, week, false)) return;
        String key = key(null, id, week);
        String updated = string(before, name.replace("_text_", "_updated_"));
        long time = 0;
        try {
            Date parsed = timestamp().parse(updated);
            if (parsed != null) time = parsed.getTime();
        } catch (ParseException ignored) {
            // Very old versions have only a time; don't invent a date for them.
        }
        if (!weeks.containsKey(key) || time > savedAt(weeks.get(key))) weeks.put(key, time + "\n" + text);
    }

    private static String string(Map<String, ?> values, String name) {
        Object value = values.get(name);
        return value instanceof String ? (String) value : "";
    }

    private static SimpleDateFormat timestamp() {
        return new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT);
    }

    private static boolean valid(String text, String week, boolean allowEmpty) {
        return text != null && text.length() <= MAX_WEEK_CHARS
                && (allowEmpty && text.isEmpty() || ScheduleDataHelper.matchesWeek(text, week));
    }

    private static long savedAt(String value) {
        int split = value.indexOf('\n');
        if (split <= 0 || split > 16) return -1;
        try {
            return Long.parseLong(value.substring(0, split));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    static ScheduleDataHelper.CachedSchedule unpack(String value, String week, boolean directory) {
        if (value == null) return null;
        long saved = savedAt(value);
        if (saved < 0) return null;
        String text = value.substring(value.indexOf('\n') + 1);
        if (!valid(text, week, directory)) return null;
        return new ScheduleDataHelper.CachedSchedule(ScheduleDataHelper.weekDate(week, 0), text,
                saved == 0 ? "" : timestamp().format(new Date(saved)));
    }

    private static boolean retained(String week, String current) {
        return week != null && WEEK.matcher(week).matches() && monday(week) >= monday(current);
    }

    private static int monday(String week) {
        return Integer.parseInt(week.substring(4, 8) + week.substring(2, 4) + week.substring(0, 2));
    }

    /** Keep this group's widget weeks first, then the newly fetched and most recently checked entries. */
    static void trim(Map<String, String> weeks, String current, String group, String incoming) {
        String primary = key(null, group, current);
        String preview = group.isEmpty() ? "" : key(null, group, ScheduleDataHelper.shiftWeek(current, 1));
        List<String> order = new ArrayList<>();
        Map<String, Long> ranks = new HashMap<>();
        for (String name : new ArrayList<>(weeks.keySet())) {
            Matcher match = KEY.matcher(name);
            String value = weeks.get(name);
            long time = savedAt(value);
            if (!match.matches() || !retained(match.group(2), current) || time < 0 || value.length() > MAX_WEEK_CHARS + 17) {
                weeks.remove(name);
                continue;
            }
            order.add(name);
            ranks.put(name, name.equals(primary) ? Long.MAX_VALUE : name.equals(preview) ? Long.MAX_VALUE - 1
                    : name.equals(incoming) ? Long.MAX_VALUE - 2 : time);
        }
        Collections.sort(order, (a, b) -> Long.compare(ranks.get(b), ranks.get(a)));
        int count = 0;
        int available = MAX_CHARS;
        for (String name : order) {
            int length = weeks.get(name).length();
            if (count >= MAX_ENTRIES || length > available) weeks.remove(name);
            else {
                available -= length;
                count++;
            }
        }
    }
}
