package ru.zograr.belguschedule;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import ru.zograr.belguschedule.ScheduleDataHelper.CachedSchedule;
import ru.zograr.belguschedule.ScheduleDataHelper.DaySchedule;
import ru.zograr.belguschedule.ScheduleDataHelper.PairInfo;
import ru.zograr.belguschedule.ScheduleDataHelper.WidgetPair;

/** One local calendar and cache snapshot for every widget in an update. */
final class WidgetSchedule {
    interface Cache {
        CachedSchedule get(String week);
    }

    final String title;
    final String date;
    final String emptyMessage;
    final List<PairInfo> pairs;
    final WidgetPair pair;
    final boolean showSubgroup;
    private final boolean preview;

    private WidgetSchedule(String title, String date, String emptyMessage, List<PairInfo> pairs,
                           WidgetPair pair, String subgroup, boolean preview) {
        this.title = title;
        this.date = date;
        this.emptyMessage = emptyMessage;
        this.pairs = pairs;
        this.pair = pair;
        this.showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(subgroup);
        this.preview = preview;
    }

    static WidgetSchedule load(Context context) {
        String group = ScheduleDataHelper.group(context);
        return read(Calendar.getInstance(), group, ScheduleDataHelper.subgroup(context),
                ScheduleDataHelper.autoUpdateText(context),
                week -> ScheduleDataHelper.scheduleCache(context, group, true, week));
    }

    static WidgetSchedule read(Calendar now, String group, String subgroup, String autoUpdate, Cache cache) {
        String week = ScheduleDataHelper.weekKey(now, false);
        CachedSchedule current = cache.get(week);
        String text = ScheduleDataHelper.cleanupSection(current.text);
        List<DaySchedule> days = ScheduleDataHelper.splitDays(text);
        SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy", Locale.ROOT);
        format.setTimeZone(now.getTimeZone());
        String today = format.format(now.getTime());
        if (!ScheduleDataHelper.matchesWeek(days, week)) {
            return unavailable(today, group, subgroup, autoUpdate);
        }
        if (ScheduleDataHelper.shouldPreviewNextWeek(text, days, now, subgroup)) {
            return preview(now, subgroup, autoUpdate, cache);
        }

        String title = "Сегодня";
        List<PairInfo> pairs = Collections.emptyList();
        boolean hasLessons = false;
        for (DaySchedule day : days) {
            hasLessons |= !day.pairs.isEmpty();
            if (today.equals(day.displayDate)) {
                title = day.dayName;
                List<String> selected = ScheduleDataHelper.filterPairsForSubgroup(day.pairs, subgroup);
                pairs = parse(selected);
                if (!selected.isEmpty() && pairs.isEmpty()) return unavailable(today, group, subgroup, autoUpdate);
            }
        }
        // A confirmed empty week was handled by shouldPreviewNextWeek above.
        if (!hasLessons) return unavailable(today, group, subgroup, autoUpdate);
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        String message = "Сегодня пар нет";
        WidgetPair pair = pairs.isEmpty()
                ? new WidgetPair("Сегодня", "Пар нет", message, "Группа " + group,
                        ScheduleDataHelper.updatedText(current.updated))
                : ScheduleDataHelper.widgetPairFromParsed(pairs, minute, current.updated);
        return new WidgetSchedule(title, today, message, pairs, pair, subgroup, false);
    }

    private static WidgetSchedule unavailable(String today, String group, String subgroup, String autoUpdate) {
        String message = "Расписание ещё не загружено";
        return new WidgetSchedule("Сегодня", today, message, Collections.emptyList(),
                new WidgetPair("Нет данных", "Открой приложение", message, "Группа " + group, autoUpdate),
                subgroup, false);
    }

    private static WidgetSchedule preview(Calendar now, String subgroup, String autoUpdate, Cache cache) {
        String week = ScheduleDataHelper.nextWeekKey(now);
        CachedSchedule next = cache.get(week);
        String text = ScheduleDataHelper.cleanupSection(next.text);
        List<DaySchedule> days = ScheduleDataHelper.splitDays(text);
        boolean knownEmpty = false;
        if (ScheduleDataHelper.matchesWeek(days, week)) {
            Collections.sort(days, (a, b) -> ScheduleDataHelper.sortableDate(a.displayDate)
                    .compareTo(ScheduleDataHelper.sortableDate(b.displayDate)));
            for (DaySchedule day : days) {
                List<PairInfo> pairs = parse(ScheduleDataHelper.filterPairsForSubgroup(day.pairs, subgroup));
                if (pairs.isEmpty()) continue;
                PairInfo first = pairs.get(0);
                String status = day.dayName + ", " + day.displayDate.substring(0, 5);
                WidgetPair pair = new WidgetPair(status, first.time, first.lesson, first.place,
                        ScheduleDataHelper.updatedText(next.updated));
                return new WidgetSchedule(day.dayName, day.displayDate, "", pairs, pair, subgroup, true);
            }
            Calendar monday = ScheduleDataHelper.calendarMonday(now, false);
            monday.add(Calendar.DATE, 7);
            knownEmpty = ScheduleDataHelper.shouldPreviewNextWeek(text, days, monday, subgroup);
        }
        String date = ScheduleDataHelper.weekDate(week, 0);
        String message = knownEmpty ? "На следующей неделе пар нет" : "Следующая неделя ещё не загружена";
        WidgetPair pair = new WidgetPair("С " + date.substring(0, 5), knownEmpty ? "Пар нет" : "Нет данных",
                message, "", knownEmpty ? ScheduleDataHelper.updatedText(next.updated) : autoUpdate);
        return new WidgetSchedule("След. неделя", date, message, Collections.emptyList(), pair, subgroup, true);
    }

    private static List<PairInfo> parse(List<String> selected) {
        List<PairInfo> pairs = new ArrayList<>();
        for (String raw : selected) {
            PairInfo info = ScheduleDataHelper.parsePair(raw);
            if (info.hasTime()) pairs.add(info);
        }
        Collections.sort(pairs, (a, b) -> Integer.compare(a.start, b.start));
        return pairs;
    }

    String status(boolean detailed) {
        return preview && !detailed ? date.substring(0, 5) : pair.status;
    }

    String description() {
        if (!preview) return pair.status;
        return pairs.isEmpty() ? "Следующая неделя с " + date : title + ", " + date;
    }
}
