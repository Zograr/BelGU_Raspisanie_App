package ru.zograr.belguschedule;

import java.util.Calendar;
import java.util.Locale;

/** BelGU accepts an inclusive date range in the same format as a schedule week. */
final class SemesterDates {
    final int year;
    final int winterEnd;
    final int summerEnd;
    final int start;
    final int end;
    final String query;
    final boolean estimated;

    static SemesterDates of(String lessonDate, int winter, int summer) {
        int selectedDay = Integer.parseInt(ScheduleDataHelper.sortableDate(lessonDate));
        int year = selectedDay / 10000;
        if (selectedDay % 10000 < 901) year--;
        return new SemesterDates(year, selectedDay, winter, summer);
    }

    private SemesterDates(int year, int day, int winter, int summer) {
        this.year = year;
        int following = (year + 1) * 10000;
        winterEnd = winter > 0 ? winter : following + 131;
        summerEnd = summer > 0 ? summer : following + 831;
        if (day <= winterEnd) {
            start = year * 10000 + 901;
            end = winterEnd;
            estimated = winter == 0;
        } else {
            Calendar next = calendar(winterEnd);
            next.add(Calendar.DATE, 1);
            start = dayKey(next);
            end = summerEnd;
            estimated = winter == 0 || summer == 0;
        }
        query = compact(start) + compact(end);
    }

    static int dayKey(Calendar day) {
        return day.get(Calendar.YEAR) * 10000 + (day.get(Calendar.MONTH) + 1) * 100
                + day.get(Calendar.DAY_OF_MONTH);
    }

    static Calendar calendar(int day) {
        Calendar value = Calendar.getInstance();
        value.clear();
        value.set(day / 10000, day / 100 % 100 - 1, day % 100, 12, 0, 0);
        return value;
    }

    private static String compact(int date) {
        return String.format(Locale.ROOT, "%02d%02d%04d", date % 100, date / 100 % 100, date / 10000);
    }

    static String display(int day) {
        return ScheduleDataHelper.weekDate(compact(day), 0);
    }
}
