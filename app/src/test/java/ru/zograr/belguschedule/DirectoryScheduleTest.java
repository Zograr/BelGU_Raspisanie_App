package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.*;

public class DirectoryScheduleTest {
    @Test public void sportsCentreAbbreviationMustBeAWholeWord() {
        assertTrue(ScheduleDataHelper.isHorkinaPlace("УСК им. С. Хоркиной"));
        assertTrue(ScheduleDataHelper.isHorkinaPlace("БелГУ, УСК, зал 3"));
        assertTrue(ScheduleDataHelper.isHorkinaPlace("Универсальный спортивный комплекс"));
        assertFalse(ScheduleDataHelper.isHorkinaPlace("Корпус 10, выпуск 2026"));
        assertFalse(ScheduleDataHelper.isHorkinaPlace("Аудитория для допуска к экзамену"));
    }
    private static final String WEEK = "2812202603012027";
    private static final String DAY = "<tr><td colspan='7'>30.12.2026 Среда</td></tr>";
    private static final String SLOT = "<td id='num' rowspan='2'>2 пара</td><td id='time' rowspan='2'>10:15 - 11:50</td>";
    private static final String GROUP = "<a href='../groups/index.php?group=10000001'>10000001</a>";

    static String page(String reference, String rows) {
        return "<span id='h2'>Расписание</span><a href='index.php?" + reference + "'>Ссылка</a>"
                + "<table id='shedule'>" + rows + "</table>";
    }

    private static String roomRow(String time, String name, String teacher, String group) {
        return "<tr>" + time + "<td id='lesson'>лек.</td><td id='lesson'>" + name + "</td>"
                + "<td id='teacher'>преп. " + teacher + "</td>"
                + "<td id='aud'>гр. <a href='../groups/index.php?group=" + group + "'>" + group + "</a></td></tr>";
    }

    @Test public void roomsKeepEachParallelClassWithItsOwnTeacherAndGroup() throws IOException {
        String table = page("auditory=46", DAY
                + roomRow(SLOT, "История", "Первый", "10000001")
                + roomRow("", "Сети", "Второй", "10000002"));
        String text = ScheduleDataHelper.Directory.ROOM.parse(table, "46", WEEK);
        List<String> pairs = ScheduleDataHelper.splitDays(text).get(0).pairs;
        assertEquals(2, pairs.size());
        assertTrue(pairs.get(0).contains("Первый\nгр. 10000001"));
        assertTrue(pairs.get(1).contains("Второй\nгр. 10000002"));
        assertFalse(pairs.get(0).contains("Сети"));
        assertFalse(pairs.get(1).contains("Ауд.:"));
        assertEquals("10:15 - 11:50", ScheduleDataHelper.parsePair(pairs.get(1)).time);
    }

    @Test public void teacherKeepsRoomAndAllLinkedGroups() throws IOException {
        String other = GROUP.replace("10000001", "20000002");
        String table = page("teacher=23", DAY + "<tr>" + SLOT
                + "<td id='lesson'>лаб. Сети</td><td id='group'>гр. " + GROUP + ", " + other
                + "</td><td id='aud'>ауд. 12-2 корпус 12</td></tr>");
        String text = ScheduleDataHelper.Directory.TEACHER.parse(table, "23", WEEK);
        assertTrue(text.contains("гр. 10000001"));
        assertTrue(text.contains("гр. 20000002"));
        assertTrue(text.contains("Ауд.: 12-2 корпус 12"));
    }

    @Test public void wrongDirectoryWeekOrPartialIdentityCannotBeShown() {
        String table = page("auditory=462", DAY + roomRow(SLOT, "История", "Первый", "10000001"));
        assertThrows(IOException.class, () -> ScheduleDataHelper.Directory.ROOM.parse(table, "46", WEEK));
        assertThrows(IOException.class, () -> ScheduleDataHelper.Directory.TEACHER.parse(table, "462", WEEK));
        assertThrows(IOException.class, () -> ScheduleDataHelper.Directory.ROOM.parse(table, "462", "2112202627122026"));
        assertThrows(IOException.class, () -> ScheduleDataHelper.Directory.ROOM.parse(page("auditory=462", ""), "462", WEEK));
    }

    @Test public void directoryCanDistinguishEmptyFromFailedLoad() throws IOException {
        String empty = page("teacher=23", "").replace("<table", "<b>Нет занятий</b><table");
        assertEquals("", ScheduleDataHelper.Directory.TEACHER.parse(empty, "23", WEEK));
        assertThrows(IOException.class, () -> ScheduleDataHelper.Directory.TEACHER.parse(empty, "24", WEEK));
    }

    @Test public void aLargeRoomKeepsEveryLessonAndDoesNotCountHeadingsAsLessons() {
        StringBuilder text = new StringBuilder("28.12.2026 Понедельник\n");
        for (int i = 1; i <= 74; i++) {
            if (i == 40) text.append("29.12.2026 Вторник\n");
            text.append("2 пара 10:15 - 11:50\nлек. Дисциплина ").append(i).append('\n');
        }
        DirectoryLessons lessons = new DirectoryLessons(text.toString());
        assertEquals(74, lessons.total);
        assertEquals(76, lessons.rows.size());
        assertTrue(lessons.rows.get(0).heading());
        assertTrue(lessons.rows.get(40).heading());
        assertEquals("29.12.2026", lessons.rows.get(41).day.displayDate);
        assertTrue(lessons.rows.get(75).pair.endsWith("Дисциплина 74"));
        assertTrue(new DirectoryLessons("").rows.isEmpty());
    }

    @Test public void adjacentDirectoryWeeksHaveTheSameAnchorAsGroup() {
        assertEquals("0401202710012027", ScheduleDataHelper.shiftWeek(WEEK, 1));
        assertEquals("2112202627122026", ScheduleDataHelper.shiftWeek(WEEK, -1));
        assertEquals(WEEK, ScheduleDataHelper.shiftWeek(WEEK, 0));
        assertEquals(WEEK, ScheduleDataHelper.shiftWeek(ScheduleDataHelper.shiftWeek(WEEK, 1), -1));
    }
}
