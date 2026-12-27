package ru.zograr.belguschedule;

import org.junit.Test;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.*;

public class ScheduleResultTest {
    private static final String FRIDAY = "25.12.2026 Пятница\n1 пара 8:30 - 10:05\nлек. Базы данных\n";
    private static final String WEEK = FRIDAY + "2 пара 10:05 - 11:30\nпр.з. (п/г 1 подгруппа) Математика\n"
            + "Ауд.: 12-2 (корп. 12)\nпр.з. (п/г 2 подгруппа) Архитектура\nАуд.: 11-2\n"
            + "26.12.2026 Суббота\n1 пара 8:30 - 10:05\nлаб. (п/г 1 подгруппа) Программирование\n";

    @Test public void visibleLessonsChangeWithSubgroupWithoutModifyingSource() {
        ScheduleResult result = ScheduleResult.parse("25.12.2026", WEEK);
        ScheduleDataHelper.DaySchedule first = result.days.get(0);
        List<String> one = result.visible(first, "1");
        assertSame(one, result.visible(first, "1"));
        assertTrue(one.get(1).contains("12-2"));
        assertFalse(one.get(1).contains("11-2"));
        assertTrue(result.visible(first, "2").get(1).contains("11-2"));
        assertEquals(3, result.visible(first, "all").size());
        assertEquals(2, first.pairs.size());
        assertEquals(one, result.visible(first, "1"));
        assertTrue(result.visible(result.days.get(1), "2").isEmpty());
    }

    @Test public void clockChangesOnlyAtBoundaryOrMidnight() {
        ScheduleResult result = ScheduleResult.parse("25.12.2026", WEEK);
        String date = "25.12.2026";
        assertEquals(date + "00", result.moment(date, 509));
        assertEquals(date + "10", result.moment(date, 510));
        assertEquals(date + "10", result.moment(date, 604));
        assertEquals(date + "01", result.moment(date, 605));
        assertEquals(date + "00", result.moment(date, 690));
        assertEquals("26.12.20261", result.moment("26.12.2026", 510));
        assertEquals("27.12.2026", result.moment("27.12.2026", 510));
    }

    @Test public void automaticWeekReevaluatesOnDayGroupDataAndSubgroupChanges() {
        Calendar day = Calendar.getInstance();
        day.set(2026, Calendar.DECEMBER, 25, 16, 0);
        ScheduleResult.WeekChoice choice = new ScheduleResult.WeekChoice();
        String current = ScheduleDataHelper.weekKey(day, false);
        String next = ScheduleDataHelper.nextWeekKey(day);
        assertEquals(current, choice.resolve(day, current, WEEK, "2"));
        day.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals(next, choice.resolve(day, current, WEEK, "2"));
        assertEquals(current, choice.resolve(day, current, WEEK, "1"));
        assertEquals(next, choice.resolve(day, current, FRIDAY, "1"));
        assertEquals(current, choice.resolve(day, current, "", "1"));
        assertEquals(current, choice.resolve(day, current, WEEK, "1"));
        day.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals(next, choice.resolve(day, current, WEEK, "1"));
    }

    @Test public void missingDayHeadersStillShowSingleDay() {
        ScheduleResult result = ScheduleResult.parse("25.12.2026", "1 пара 08:30–10:05\nлек. Тест");
        assertEquals(1, result.days.size());
        assertEquals("25.12.20261", result.moment("25.12.2026", 515));
    }
}
