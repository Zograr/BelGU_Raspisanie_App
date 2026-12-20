package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.IOException;
import java.util.Calendar;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class SubjectScheduleTest {
    private static final String GROUP = "90002595";
    private static final String DAY = "21.12.2026";
    private static final String TIME = "8:30 - 10:05";
    private static final SemesterDates TERM = SemesterDates.of(DAY, 20270114, 20270705);

    private static Calendar at(int hour, int minute) {
        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
        now.clear();
        now.set(2026, Calendar.DECEMBER, 21, hour, minute);
        return now;
    }

    private static String html(String rows) {
        return "<span id='h2'>Группа " + GROUP + "</span><table id='shedule'>"
                + "<tr><td colspan='6'><b>" + DAY + " Понедельник</b></td></tr>" + rows + "</table>";
    }

    private static String row(String detail, String time) {
        String header = time.isEmpty() ? "" : "<td id='num'>1 пара</td><td id='time'>" + time + "</td>";
        return "<tr>" + header + "<td id='lesson'><small>пр.з.</small></td>"
                + "<td id='lesson'>" + detail + "</td><td id='aud'>ауд. 1-3, корпус №12-2<img src='i'></td></tr>";
    }

    @Test public void semesterFollowsTappedDayEvenWhenDatesShareOneWeek() {
        assertEquals("0109202614012027", SemesterDates.of("14.01.2027", 20270114, 20270705).query);
        assertEquals("1501202705072027", SemesterDates.of("15.01.2027", 20270114, 20270705).query);
        assertEquals("0101202731082027", SemesterDates.of("01.01.2027", 20261231, 0).query);
        assertEquals("0102202431082024", SemesterDates.of("29.02.2024", 0, 0).query);
        assertTrue(SemesterDates.of(DAY, 0, 0).estimated);
        assertFalse(TERM.estimated);
    }

    @Test public void normalizesOnlyLessonPrefixesAndSubgroups() {
        String title = "Программирование на C++ (часть 2)";
        for (String prefix : new String[] {"пр.з. (п/г 2 подгруппа) ", "Практика • 2 подгруппа • ",
                "Лабораторная • 1 • ", "лек. ", "Дифф. зачёт • ", "диф. зачет ", "экз. ", "конс. "}) {
            assertEquals(title, SubjectSchedule.title(prefix + title));
        }
        assertEquals("Зачисление средств", SubjectSchedule.title("Зачисление средств"));
    }

    @Test public void searchForPracticeUsesCourseNameWithoutMergingItsCount() {
        String title = "Технология разработки программного обеспечения";
        String practice = "Производственная практика " + title + " (практика)";
        assertEquals(title, SubjectSchedule.searchTitle(practice));
        assertEquals(practice, SubjectSchedule.title("практ. " + practice));
        assertEquals("Учебная практика", SubjectSchedule.searchTitle("Учебная практика"));
        assertEquals("Практика речи", SubjectSchedule.searchTitle("Практика речи"));
    }

    @Test public void countsSlotsForTheChosenSubgroupAndKeepsAssessmentsSeparate() throws IOException {
        String text = "v1\n"
                + "03.09.2026\t8:30 - 10:05\tлек. Сети\t1-3\t101\n"
                + "21.12.2026\t8:30 - 10:05\tпр.з. (п/г 1) Сети\t1-3\t101\n"
                + "21.12.2026\t8:30 - 10:05\tпр.з. (п/г 2) Сети\t1-5\t102\n"
                + "21.12.2026\t10:15 - 11:50\tлаб. (п/г 2) Сети\t1-3\t102\n"
                + "21.12.2026\t12:20 - 13:55\tлек. Сети и системы\t1-3\t109\n"
                + "24.12.2026\t14:05 - 15:40\tдифф.зач. Сети\t1-3\t\n"
                + "28.12.2026\t10:15 - 11:50\tконс. Сети\t1-3\t\n"
                + "14.01.2027\t9:00 - 13:30\tэкз. Сети\t1-3\t\n";
        SubjectSchedule schedule = SubjectSchedule.decode(text, TERM);
        assertEquals(text, schedule.encode());
        SubjectSchedule.Summary before = schedule.forSubject("сети", "2", DAY, TIME, at(8, 29));
        assertTrue(before.found);
        assertEquals(3, before.total);
        assertEquals(2, before.remaining);
        assertEquals("102", before.courseId);
        assertEquals(5, before.upcoming.size());
        assertEquals("Дифф. зачёт", before.upcoming.get(2).kind);
        assertEquals("Экзамен", before.upcoming.get(4).kind);
        assertEquals(1, schedule.forSubject("Сети", "1", DAY, TIME, at(7, 0)).remaining);
        assertEquals(2, schedule.forSubject("Сети", "all", DAY, TIME, at(7, 0)).remaining);
        assertEquals(1, schedule.forSubject("Сети", "2", DAY, TIME, at(8, 30)).remaining);
        assertEquals(0, schedule.forSubject("Сети", "2", DAY, TIME, at(11, 50)).remaining);
        assertFalse(schedule.forSubject("Сеть", "2", DAY, TIME, at(9, 0)).found);
    }

    @Test public void readsMergedTableRowsAndOnlyTrustsOfficialCourseLinks() throws IOException {
        String valid = "<a target='_blank' href = '" + ScheduleDataHelper.COURSE_ADDRESS + "312'>История</a>";
        String html = html(row("(п/г 1 подгруппа) " + valid, TIME) + row("(п/г 2 подгруппа) " + valid, ""));
        SubjectSchedule schedule = SubjectSchedule.parse(html, GROUP, TERM);
        SubjectSchedule.Summary second = schedule.forSubject("История", "2", DAY, TIME, at(8, 0));
        assertEquals("312", second.courseId);
        assertEquals(1, second.remaining);
        assertEquals("1-3, корпус №12-2", second.upcoming.get(0).place);
        assertEquals(1, schedule.forSubject("История", "all", DAY, TIME, at(8, 0)).total);
        for (String url : new String[]{"https://pegas.bsuedu.ru.example.org/course/view.php?id=312",
                "https://example.org/course/view.php?id=312", ScheduleDataHelper.COURSE_ADDRESS + "312xyz"}) {
            String table = html(row("<a href='" + url + "'>История</a>", TIME));
            assertEquals("", SubjectSchedule.parse(table, GROUP, TERM)
                    .forSubject("История", "1", DAY, TIME, at(8, 0)).courseId);
        }
    }

    @Test public void weeklyLinksNeverCrossGroupWeekOrConflictingCourseIds() {
        SubjectSchedule.WeekCourses links = new SubjectSchedule.WeekCourses(GROUP, "2112202627122026");
        links.add("лаб. (п/г 1) Сети", "123");
        links.add("Сети", "123");
        assertEquals("123", links.lookup(GROUP, DAY, "Сети"));
        assertEquals("", links.lookup(GROUP, "28.12.2026", "Сети"));
        assertEquals("", links.lookup("90002596", DAY, "Сети"));
        links.add("Сети", "321");
        assertEquals("", links.lookup(GROUP, DAY, "Сети"));
    }

    @Test public void rejectsWrongGroupDatesMissingRowsAndCorruptedCache() {
        String table = html(row("Сети", TIME));
        for (String bad : new String[]{table.replace(GROUP, "12345678"), table.replace(DAY, "01.02.2027"),
                table.replace(DAY, "31.11.2026"), table.replace(TIME, "26:30 - 27:00"), "Ошибка"}) {
            assertThrows(IOException.class, () -> SubjectSchedule.parse(bad, GROUP, TERM));
        }
        assertThrows(IOException.class, () -> SubjectSchedule.decode("v1\nbroken", TERM));
    }
}
