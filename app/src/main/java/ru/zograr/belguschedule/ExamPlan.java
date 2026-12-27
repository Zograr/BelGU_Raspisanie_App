package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Progress counts subjects, while the calendar keeps every distinct appointment. */
final class ExamPlan {
    final List<SubjectSchedule.Lesson> events = new ArrayList<>();
    final Set<String> subjects = new HashSet<>();

    ExamPlan(SubjectSchedule schedule, String subgroup) {
        Set<String> seen = new HashSet<>();
        for (SubjectSchedule.Lesson item : schedule.lessons()) {
            if (item.regular || item.subject.isEmpty()) continue;
            if (item.subgroup != null && !ScheduleDataHelper.SUBGROUP_ALL.equals(subgroup)
                    && !item.subgroup.equals(subgroup)) continue;
            String key = item.day + "/" + item.start + "/" + item.end + "/" + item.kind + "/"
                    + item.subject + "/" + item.subgroup + "/" + item.place;
            if (!seen.add(key)) continue;
            events.add(item);
            if (!consultation(item)) subjects.add(item.subject);
        }
        Collections.sort(events, (a, b) -> a.day == b.day
                ? Integer.compare(a.start, b.start) : Integer.compare(a.day, b.day));
    }

    static boolean consultation(SubjectSchedule.Lesson event) {
        return "Консультация".equals(event.kind);
    }

    static String progressKey(String group, String subgroup, SemesterDates dates) {
        return "passed_" + group + "_" + subgroup + "_" + dates.year
                + (dates.end == dates.winterEnd ? "_winter" : "_summer");
    }

    int passed(Set<String> done) {
        int count = 0;
        for (String subject : subjects) if (done.contains(subject)) count++;
        return count;
    }

    static String step(SemesterDates dates, int direction) {
        if (direction > 0 && dates.end == dates.summerEnd) {
            return SemesterDates.display((dates.year + 1) * 10000 + 901);
        }
        Calendar next = SemesterDates.calendar(direction < 0 ? dates.start : dates.end);
        next.add(Calendar.DATE, direction);
        return SemesterDates.display(SemesterDates.dayKey(next));
    }

    static boolean past(SubjectSchedule.Lesson event, Calendar now) {
        int day = SemesterDates.dayKey(now);
        if (event.end < event.start) {
            if (day <= event.day) return false;
            Calendar end = SemesterDates.calendar(event.day);
            end.add(Calendar.DAY_OF_MONTH, 1);
            return day > SemesterDates.dayKey(end) || minutes(now) >= event.end;
        }
        return event.day < day || event.day == day && minutes(now) >= event.end;
    }

    static String countdown(SubjectSchedule.Lesson event, Calendar now) {
        if (past(event, now)) return "Завершено";
        int today = SemesterDates.dayKey(now);
        if (today > event.day) return "Сейчас";
        if (today == event.day) {
            int left = event.start - minutes(now);
            if (left <= 0) return "Сейчас";
            if (left < 60) return "Через " + left + " мин";
            return "Через " + left / 60 + " ч" + (left % 60 == 0 ? "" : " " + left % 60 + " мин");
        }
        long noon = SemesterDates.calendar(today).getTimeInMillis();
        int days = Math.round((SemesterDates.calendar(event.day).getTimeInMillis() - noon) / 86400000f);
        if (days == 1) return "Завтра";
        int units = days % 10;
        String suffix = days % 100 >= 11 && days % 100 <= 14 ? "дней"
                : units == 1 ? "день" : units >= 2 && units <= 4 ? "дня" : "дней";
        return "Через " + days + " " + suffix;
    }

    private static int minutes(Calendar now) {
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
    }
}
