package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.*;

public class ScheduleRegressionTest {
    private static final String MONDAY = "21.12.2026 Понедельник\n";
    private static final String WEEK = "2112202627122026";
    private static final String GROUP = "90002595";

    @Test public void acceptsWeekHeadersWithNarrowSpacesAndRejectsWrongDates() {
        assertTrue(ScheduleDataHelper.matchesWeek("21.12.2026\u202fПонедельник\nНет занятий", WEEK));
        assertTrue(ScheduleDataHelper.matchesWeek("31.12.2026 Четверг\n01.01.2027 Пятница", "2812202603012027"));
        assertFalse(ScheduleDataHelper.matchesWeek("32.12.2026 Четверг", "2812202603012027"));
        assertFalse(ScheduleDataHelper.matchesWeek("29.02.2027 Понедельник", "2202202701032027"));
        assertTrue(ScheduleDataHelper.matchesWeek("29.02.2028 Вторник", "2802202805032028"));
        assertFalse(ScheduleDataHelper.matchesWeek(MONDAY + "04.01.2027 Понедельник", WEEK));
        assertFalse(ScheduleDataHelper.matchesWeek(MONDAY, ""));
        assertFalse(ScheduleDataHelper.matchesWeek(MONDAY, null));
    }

    @Test public void brokenSaturdayCannotLookLikeAnEmptyDay() {
        Calendar saturday = Calendar.getInstance();
        saturday.set(2026, Calendar.DECEMBER, 26, 13, 0);
        String header = MONDAY + "1 пара 8:30 - 10:05\nлек. Сети\n26.12.2026 Суббота\n";
        assertFalse(ScheduleDataHelper.shouldPreviewNextWeek(header + "3 пара 08:90 - 12:00\nлек. История", saturday, "all"));
        assertFalse(ScheduleDataHelper.shouldPreviewNextWeek(header + "Ошибка загрузки", saturday, "all"));
        assertTrue(ScheduleDataHelper.shouldPreviewNextWeek(header + "Нет занятий", saturday, "all"));
    }

    @Test public void aHeadingAloneCannotReplaceTheLastCompleteSchedule() {
        String html = "<span id='h2'>Группа " + GROUP + "</span><table id='shedule'>"
                + "<tr><td colspan='3'>" + MONDAY + "</td></tr><tr><td id='num'>1 пара</td>"
                + "<td id='time'>8:30 - 10:05</td></tr></table>";
        assertThrows(IOException.class, () -> ScheduleDataHelper.parseScheduleResponse(html, GROUP, WEEK, null));
    }

    @Test public void copiedLabelsAreNormalizedOnceAndSplitRoomsSurvive() {
        String text = MONDAY + "10 ПАРА 18:00\u202f–\u00a019:35\nлаб. Тест\n"
                + "Преп.: Иванов А.А.\uFFFC\nАуд.: 12-2 корпус 12\uFFFC";
        List<String> pairs = ScheduleDataHelper.splitDays(ScheduleDataHelper.cleanupSection(text)).get(0).pairs;
        assertEquals(1, pairs.size());
        assertEquals("10 ПАРА  •  18:00 - 19:35\nлаб. Тест\nПреп.: Иванов А.А.\nАуд.: 12-2 корпус 12", pairs.get(0));
        assertEquals("12-2 корпус 12", ScheduleDataHelper.parsePair(pairs.get(0)).place);
    }

    @Test public void aNonstandardDashCannotTriggerAnEarlyWeekend() {
        Calendar saturday = Calendar.getInstance();
        saturday.set(2026, Calendar.DECEMBER, 26, 13, 0);
        String week = MONDAY + "1 пара 8:30 - 10:05\nлек. Сети\n26.12.2026 Суббота\n"
                + "3 пара 12:20 — 13:55\nпр.з. (п/г 2) Сети";
        assertFalse(ScheduleDataHelper.shouldPreviewNextWeek(week, saturday, "2"));
        assertTrue(ScheduleDataHelper.shouldPreviewNextWeek(week, saturday, "1"));
    }

    @Test public void separatesTeacherAndRoomWithoutDuplicateColons() {
        String pair = ScheduleDataHelper.splitPairs("1 пара 8:30 - 10:05\nлек. Сети преп.: Иванов ауд.: 1-3").get(0);
        assertEquals("1 пара  •  8:30 - 10:05\nлек. Сети\nПреп.: Иванов\nАуд.: 1-3", pair);
    }

    @Test public void preservesARealDateMentionedInTheLessonTitle() {
        String text = MONDAY + "1 пара 8:30 - 10:05\nлек. Итоги 01.09.2026\nАуд.: 314";
        assertEquals("314", ScheduleDataHelper.parsePair(ScheduleDataHelper.splitDays(text).get(0).pairs.get(0)).place);
    }

    @Test public void corruptedTimeIsNeverTreatedAsALesson() {
        for (String time : new String[]{"25:00 - 26:00", "08:80 - 12:00", "10:00 - 10:00"}) {
            assertFalse(time, ScheduleDataHelper.parsePair("1 пара • " + time + "\nТест").hasTime());
        }
    }

    @Test public void endMinuteBelongsToTheNextPairOrTheBreak() {
        List<String> pairs = ScheduleDataHelper.splitPairs("1 пара 8:30 - 10:05\nлек. Сети\n"
                + "2 пара 10:05 - 11:50\nлек. История");
        assertTrue(ScheduleDataHelper.isInProgress(510, 605, 510));
        assertFalse(ScheduleDataHelper.isInProgress(510, 605, 605));
        assertEquals("Лекция • Сети", ScheduleDataHelper.widgetPair(pairs, 604, "").lesson);
        assertEquals("Лекция • История", ScheduleDataHelper.widgetPair(pairs, 605, "").lesson);
        assertEquals("Пары закончились", ScheduleDataHelper.widgetPair(pairs, 710, "").status);
    }

    @Test public void widgetUsesTimeRatherThanTheOrderReturnedByTheWebsite() {
        List<String> pairs = Arrays.asList("3 пара • 12:20 - 13:55\nСети", "1 пара • 8:30 - 10:05\nИстория");
        assertEquals("История", ScheduleDataHelper.widgetPair(pairs, 500, "").lesson);
        assertEquals("Сети", ScheduleDataHelper.widgetPair(pairs, 850, "").lesson);
    }

    @Test public void assessmentPrefixesDoNotCutIntoOtherWords() {
        assertEquals("Зачисление средств", ScheduleDataHelper.prettifyLessonLine("Зачисление средств"));
        assertEquals("Зачёт • Сети", ScheduleDataHelper.prettifyLessonLine("зачёт Сети"));
        assertEquals("Дифф. зачёт • Сети", ScheduleDataHelper.prettifyLessonLine("дифф. зач. Сети"));
    }

    @Test public void ambiguousCourseIdDoesNotSendAllSubgroupsToTheLastCourse() throws IOException {
        String data = "v1\n21.12.2026\t8:30 - 10:05\tлаб. (п/г 1) Сети\t1-3\t101\n"
                + "21.12.2026\t8:30 - 10:05\tлаб. (п/г 2) Сети\t1-5\t102\n";
        SubjectSchedule table = SubjectSchedule.decode(data, SemesterDates.of("21.12.2026", 0, 0));
        Calendar day = Calendar.getInstance();
        assertEquals("", table.forSubject("Сети", "all", "21.12.2026", "8:30 - 10:05", day).courseId);
        assertEquals("101", table.forSubject("Сети", "1", "21.12.2026", "8:30 - 10:05", day).courseId);
    }

    @Test public void exactCourseIdDoesNotDependOnLeadingZeroOrSpaces() throws IOException {
        String data = "v1\n21.12.2026\t08:30-10:05\tлек. Сети\t1-3\t101\n"
                + "22.12.2026\t8:30 - 10:05\tлаб. Сети\t1-5\t102\n";
        SubjectSchedule table = SubjectSchedule.decode(data, SemesterDates.of("21.12.2026", 0, 0));
        assertEquals("101", table.forSubject("Сети", "1", "21.12.2026", "8:30 - 10:05", Calendar.getInstance()).courseId);
    }

    @Test public void assessmentAndNormalLessonAtTheSameTimeRemainSeparate() throws IOException {
        String data = "v1\n21.12.2026\t8:30 - 10:05\tконс. Сети\t1-3\t101\n"
                + "21.12.2026\t8:30 - 10:05\tлек. Сети\t1-5\t101\n";
        SubjectSchedule table = SubjectSchedule.decode(data, SemesterDates.of("21.12.2026", 0, 0));
        SubjectSchedule.Summary summary = table.forSubject("Сети", "all", "21.12.2026", "8:30 - 10:05",
                SemesterDates.calendar(20261220));
        assertEquals(1, summary.total);
        assertEquals(1, summary.remaining);
        assertEquals(2, summary.upcoming.size());
    }

    @Test public void invalidServerTimeDoesNotReplaceGoodSchedule() {
        String html = "<span id='h2'>Группа " + GROUP + "</span><table id='shedule'>"
                + "<tr><td colspan='3'>" + MONDAY + "</td></tr><tr><td id='num'>1 пара</td>"
                + "<td id='time'>30:00 - 31:00</td><td id='lesson'>лек. История</td></tr></table>";
        assertThrows(IOException.class, () -> ScheduleDataHelper.parseScheduleResponse(html, GROUP, WEEK, null));
    }
}
