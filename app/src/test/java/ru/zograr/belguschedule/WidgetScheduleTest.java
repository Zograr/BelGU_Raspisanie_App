package ru.zograr.belguschedule;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class WidgetScheduleTest {
    private static final String GROUP = "90002595";
    private static final String CURRENT = "2112202627122026";
    private static final String NEXT = "2812202603012027";
    private static final String MONDAY = "21.12.2026 Понедельник\n1 пара 8:30 - 10:05\nлек. История";
    private static final String NEXT_MONDAY = "28.12.2026 Понедельник\n"
            + "3 пара 12:20 - 13:55\nлек. Сети\n"
            + "1 пара 8:30 - 10:05\nлаб. (п/г 2) Физика\nАуд.: 12-2 корпус 12";
    private final List<String> reads = new ArrayList<>();

    private WidgetSchedule snapshot(int day, int hour, String subgroup, String current, String next) {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));
        date.clear();
        date.set(2026, Calendar.DECEMBER, day, hour, 0);
        return WidgetSchedule.read(date, GROUP, subgroup, "автообновление 07:00", week -> {
            reads.add(week);
            String text = CURRENT.equals(week) ? current : NEXT.equals(week) ? next : "";
            return new ScheduleDataHelper.CachedSchedule("", text, "26.12.2026 16:00");
        });
    }

    @Test public void noCacheOrWrongWeekDoesNotMeanNoClasses() {
        for (String invalid : new String[]{"", NEXT_MONDAY, "повреждено",
                "21.12.2026 Понедельник\n1 пара 27:00 - 27:40\nлек. История",
                "21.12.2026 Понедельник\n1 пара 8:30 - 8:30\nлек. История"}) {
            WidgetSchedule schedule = snapshot(21, 9, "all", invalid, "");
            assertEquals("Нет данных", schedule.pair.status);
            assertEquals("Расписание ещё не загружено", schedule.emptyMessage);
            assertEquals("Группа " + GROUP, schedule.pair.place);
            assertTrue(schedule.pairs.isEmpty());
        }
    }

    @Test public void oneSnapshotServesAllSizesAndKeepsTheSundayPreviewChronological() {
        WidgetSchedule schedule = snapshot(27, 23, "all", MONDAY,
                "30.12.2026 Среда\n1 пара 8:30 - 10:05\nлек. Математика\n" + NEXT_MONDAY);
        assertEquals(Arrays.asList(CURRENT, NEXT), reads);
        assertEquals("Понедельник", schedule.title);
        assertEquals("28.12.2026", schedule.date);
        assertEquals("Понедельник, 28.12", schedule.pair.status);
        assertEquals("9:15–9:20", schedule.pair.breakTime);
        assertEquals(schedule.pairs.get(0).breakTime, schedule.pair.breakTime);
        assertEquals("28.12", schedule.status(false));
        assertEquals("8:30 - 10:05", schedule.pair.time);
        assertEquals(schedule.pair.lesson, schedule.pairs.get(0).lesson);
        assertEquals(2, schedule.pairs.size());
        assertEquals("12-2 корпус 12", schedule.pair.place);
    }

    @Test public void mondayReusesPrefetchedWeekAndShowsCurrentLesson() {
        WidgetSchedule schedule = snapshot(28, 9, "2", MONDAY, NEXT_MONDAY);
        assertEquals(Arrays.asList(NEXT), reads);
        assertEquals("Сейчас идёт", schedule.pair.status);
        assertEquals("9:15–9:20", schedule.pair.breakTime);
        assertEquals("28.12.2026", schedule.date);
        assertEquals("8:30 - 10:05", schedule.pair.time);
    }

    @Test public void assessmentTimesAreKeptWithoutBreaksUntilTheNextLecture() {
        String session = "28.12.2026 Понедельник\n"
                + "3 пара 12:20 - 13:05\nконс. Сети\nАуд.: 12-2 корпус 12\n"
                + "3 пара 13:10 - 14:45\nзач. Право\n"
                + "4 пара 15:00 - 17:30\nэкз. Физика\n"
                + "5 пара 17:30 - 19:05\nлек. Математика";
        WidgetSchedule next = snapshot(27, 21, "all", MONDAY, session);
        assertEquals("12:20 - 13:05", next.pair.time);
        assertEquals("12-2 корпус 12", next.pair.place);
        assertEquals("", next.pair.breakTime);
        for (int i = 0; i < 3; i++) assertEquals("", next.pairs.get(i).breakTime);
        assertEquals("18:15–18:20", next.pairs.get(3).breakTime);
        assertEquals("", snapshot(28, 14, "all", MONDAY, session).pair.breakTime);
        WidgetSchedule exam = snapshot(28, 16, "all", MONDAY, session);
        assertEquals("15:00 - 17:30", exam.pair.time);
        assertEquals("Сейчас идёт", exam.pair.status);
        assertEquals("", exam.pair.breakTime);
        assertEquals("18:15–18:20", snapshot(28, 18, "all", MONDAY, session).pair.breakTime);
    }

    @Test public void noCurrentLessonDoesNotSkipLaterDaysOfThisWeek() {
        WidgetSchedule schedule = snapshot(22, 9, "all", MONDAY
                + "\n23.12.2026 Среда\n1 пара 8:30 - 10:05\nлек. Математика", NEXT_MONDAY);
        assertEquals(Arrays.asList(CURRENT), reads);
        assertEquals("22.12.2026", schedule.date);
        assertEquals("Сегодня пар нет", schedule.emptyMessage);
    }

    @Test public void previewDistinguishesConfirmedEmptyWeekFromUnavailableCache() {
        WidgetSchedule missing = snapshot(27, 17, "all", MONDAY, "");
        assertEquals("Следующая неделя ещё не загружена", missing.emptyMessage);
        assertEquals("Нет данных", missing.pair.time);
        assertEquals("", missing.pair.breakTime);
        WidgetSchedule empty = snapshot(27, 17, "all", MONDAY, "28.12.2026 Понедельник\nНет занятий");
        assertEquals("На следующей неделе пар нет", empty.emptyMessage);
        assertEquals("Пар нет", empty.pair.time);
    }

    @Test public void selectedSubgroupDeterminesFirstDayAndTime() {
        WidgetSchedule schedule = snapshot(27, 9, "1", MONDAY, NEXT_MONDAY);
        assertEquals(1, schedule.pairs.size());
        assertEquals("12:20 - 13:55", schedule.pair.time);
        assertEquals("Лекция • Сети", schedule.pair.lesson);
        assertEquals("13:05–13:10", schedule.pair.breakTime);
    }

    @Test public void prefetchStartsBeforeTheFirstFreeDayAndKeepsSubgroupFilter() {
        Calendar date = Calendar.getInstance();
        date.set(2026, Calendar.DECEMBER, 21, 9, 0);
        String current = MONDAY + "\n22.12.2026 Вторник\n2 пара 10:15 - 11:50\nлаб. (п/г 2) Физика";
        assertTrue(ScheduleRefreshJob.shouldFetchNext(current, date, "1"));
        assertFalse(ScheduleRefreshJob.shouldFetchNext(current, date, "2"));
        assertFalse(ScheduleRefreshJob.shouldFetchNext("", date, "all"));
        date.add(Calendar.DATE, 4);
        assertTrue(ScheduleRefreshJob.shouldFetchNext("", date, "all"));
    }

    @Test public void alarmRollsOverYearAndRejectedJobDoesNotLoop() {
        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));
        now.clear();
        now.set(2026, Calendar.DECEMBER, 31, 23, 45);
        Calendar next = DailyUpdateReceiver.nextAlarm(now, 7, 5, true, false);
        assertEquals(2027, next.get(Calendar.YEAR));
        assertEquals(Calendar.JANUARY, next.get(Calendar.MONTH));
        assertEquals(1, next.get(Calendar.DAY_OF_MONTH));
        assertEquals(7, next.get(Calendar.HOUR_OF_DAY));
        assertEquals(5, next.get(Calendar.MINUTE));
        Calendar retry = DailyUpdateReceiver.nextAlarm(now, 7, 5, false, true);
        assertEquals(30 * 60_000L, retry.getTimeInMillis() - now.getTimeInMillis());
        assertEquals(2026, now.get(Calendar.YEAR));
    }
}
