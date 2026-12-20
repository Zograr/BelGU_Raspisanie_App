package ru.zograr.belguschedule;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Loaded off the UI thread, only when someone opens a subject. */
final class SemesterRepository {
    private static final long MAX_AGE_MS = 60 * 60 * 1000L;
    private final SharedPreferences preferences;
    private final String datesKey;
    private final String group;
    private final String slot;
    private final String cacheKey;
    final SemesterDates dates;
    final boolean custom;

    SemesterRepository(Context context, String group, String date) {
        this.group = group;
        int year = SemesterDates.of(date, 0, 0).year;
        preferences = context.getSharedPreferences("subject_semesters", Context.MODE_PRIVATE);
        datesKey = group + "_" + year;
        custom = preferences.contains(datesKey + "_winter");
        if (custom) {
            dates = SemesterDates.of(date, preferences.getInt(datesKey + "_winter", 0),
                    preferences.getInt(datesKey + "_summer", 0));
        } else {
            dates = publishedDates(context, group, date, year);
        }
        // Looking up a teacher's other groups must not evict the user's own
        // autumn or spring schedule. The full key also guards against stale data.
        slot = !group.equals(ScheduleDataHelper.group(context)) ? "other_"
                : dates.end == dates.winterEnd ? "autumn_" : "spring_";
        cacheKey = group + "_" + dates.query;
    }

    private static SemesterDates publishedDates(Context context, String group, String date, int year) {
        String prefix = year + "\t" + group + "\t";
        try (BufferedReader input = new BufferedReader(new InputStreamReader(
                context.getAssets().open("semester_dates.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) {
                if (!line.startsWith(prefix)) continue;
                String[] columns = line.split("\t");
                if (columns.length == 4) {
                    return SemesterDates.of(date, Integer.parseInt(columns[2]), Integer.parseInt(columns[3]));
                }
            }
        } catch (IOException | NumberFormatException unavailable) {
            // Use editable, explicitly approximate dates for other academic years.
        }
        return SemesterDates.of(date, 0, 0);
    }

    void setDates(int winterEnd, int summerEnd) {
        preferences.edit().putInt(datesKey + "_winter", winterEnd)
                .putInt(datesKey + "_summer", summerEnd).apply();
    }

    void resetDates() {
        preferences.edit().remove(datesKey + "_winter").remove(datesKey + "_summer").apply();
    }

    Entry cached() {
        if (!cacheKey.equals(preferences.getString(slot + "key", ""))) return null;
        try {
            return new Entry(SubjectSchedule.decode(preferences.getString(slot + "data", ""), dates),
                    preferences.getLong(slot + "saved", 0));
        } catch (IOException invalid) {
            return null;
        }
    }

    Entry fetch() throws IOException {
        String html = ScheduleDataHelper.fetchScheduleHtml(group, dates.query);
        SubjectSchedule schedule = SubjectSchedule.parse(html, group, dates);
        Entry entry = new Entry(schedule, System.currentTimeMillis());
        if (!Thread.currentThread().isInterrupted()) {
            preferences.edit().putString(slot + "key", cacheKey).putLong(slot + "saved", entry.saved)
                    .putString(slot + "data", schedule.encode()).apply();
        }
        return entry;
    }

    static final class Entry {
        final SubjectSchedule schedule;
        final long saved;

        Entry(SubjectSchedule schedule, long saved) {
            this.schedule = schedule;
            this.saved = saved;
        }

        boolean fresh() {
            long age = System.currentTimeMillis() - saved;
            return age >= 0 && age < MAX_AGE_MS;
        }
    }
}
