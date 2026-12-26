package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.List;

import ru.zograr.belguschedule.ScheduleDataHelper.DaySchedule;

/** Prepared on the schedule worker. A day heading and each lesson are separate list rows. */
final class DirectoryLessons {
    static final class Row {
        final DaySchedule day;
        final String pair;

        Row(DaySchedule day, String pair) {
            this.day = day;
            this.pair = pair;
        }

        boolean heading() { return pair == null; }
    }

    final List<DaySchedule> days;
    final List<Row> rows = new ArrayList<>();
    final int total;

    DirectoryLessons(String text) {
        days = ScheduleDataHelper.splitDays(ScheduleDataHelper.cleanupSection(text));
        int count = 0;
        for (DaySchedule day : days) {
            if (day.pairs.isEmpty()) continue;
            rows.add(new Row(day, null));
            for (String pair : day.pairs) {
                rows.add(new Row(day, pair));
                count++;
            }
        }
        total = count;
    }
}
