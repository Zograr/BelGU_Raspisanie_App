package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import ru.zograr.belguschedule.ScheduleDataHelper.DaySchedule;

/** One schedule snapshot. Never retain views, other groups, or previous weeks in this cache. */
final class ScheduleResult {
    final String displayDate;
    final String fullText;
    final List<DaySchedule> days;
    private final Map<DaySchedule, List<String>> filtered = new IdentityHashMap<>();
    private String filter;
    private String clockDate = "";
    private final List<int[]> clockRanges = new ArrayList<>();

    private ScheduleResult(String displayDate, String fullText, List<DaySchedule> days) {
        this.displayDate = displayDate;
        this.fullText = fullText;
        this.days = days;
    }

    static ScheduleResult parse(String displayDate, String section) {
        String clean = ScheduleDataHelper.cleanupSection(section);
        List<DaySchedule> days = ScheduleDataHelper.splitDays(clean);
        if (days.isEmpty()) {
            List<String> pairs = ScheduleDataHelper.splitPairs(clean);
            if (!pairs.isEmpty()) {
                days.add(new DaySchedule(displayDate, "Сегодня", clean, pairs,
                        displayDate.equals(ScheduleDataHelper.todayString())));
            }
        }
        DaySchedule today = ScheduleDataHelper.findToday(days);
        return new ScheduleResult(today == null ? displayDate : today.displayDate, clean, days);
    }

    List<String> visible(DaySchedule day, String subgroup) {
        if (!subgroup.equals(filter)) {
            filtered.clear();
            filter = subgroup;
        }
        List<String> entries = filtered.get(day);
        if (entries == null) {
            entries = Collections.unmodifiableList(ScheduleDataHelper.filterPairsForSubgroup(day.pairs, subgroup));
            filtered.put(day, entries);
        }
        return entries;
    }

    String moment(String today, int minute) {
        if (!today.equals(clockDate)) {
            clockDate = today;
            clockRanges.clear();
            for (DaySchedule day : days) {
                if (!today.equals(day.displayDate)) continue;
                for (String pair : day.pairs) {
                    int end = pair.indexOf('\n');
                    String head = end < 0 ? pair : pair.substring(0, end);
                    int divider = head.indexOf('•');
                    clockRanges.add(divider < 0 ? null : ScheduleDataHelper.lessonTime(head.substring(divider + 1)));
                }
                break;
            }
        }
        StringBuilder state = new StringBuilder(today);
        for (int[] range : clockRanges) {
            state.append(range != null && ScheduleDataHelper.isInProgress(range[0], range[1], minute) ? '1' : '0');
        }
        return state.toString();
    }

    /** Preview depends on the local calendar day and content, never on a hard-coded weekend. */
    static final class WeekChoice {
        private int lastDate;
        private String lastText, lastSubgroup, week;

        String resolve(Calendar date, String current, String text, String subgroup) {
            int today = SemesterDates.dayKey(date);
            if (lastDate != today || !text.equals(lastText) || !subgroup.equals(lastSubgroup)) {
                week = ScheduleDataHelper.shouldPreviewNextWeek(text, date, subgroup)
                        ? ScheduleDataHelper.nextWeekKey(date) : current;
                lastDate = today;
                lastText = text;
                lastSubgroup = subgroup;
            }
            return week;
        }
    }
}
