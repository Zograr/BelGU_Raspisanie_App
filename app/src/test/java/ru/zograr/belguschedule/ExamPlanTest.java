package ru.zograr.belguschedule;

import org.junit.Test;
import java.io.IOException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import static org.junit.Assert.*;

public class ExamPlanTest {
    private static final SemesterDates TERM = SemesterDates.of("25.12.2026", 20270114, 20270705);
    private static final String DATA = "v1\n"
            + "11.01.2027\t8:30 - 10:05\tпер. Алгебра\t9-6\t\n"
            + "28.12.2026\t12:20 - 13:05\tконс. Алгебра\t12-2\t\n"
            + "28.12.2026\t12:20 - 13:05\tконс. Алгебра\t12-2\t\n"
            + "29.12.2026\t9:00 - 11:30\tэкз. (п/г 1) Алгебра\t4-9\t\n"
            + "29.12.2026\t9:00 - 11:30\tэкз. (п/г 2) Алгебра\t9-6\t\n"
            + "29.12.2026\t11:35 - 13:50\tдиф. зачёт Сети\t12-2\t\n"
            + "30.12.2026\t9:00 - 10:35\tлек. Практика\t5-0-1\t\n";
    @Test public void assessmentsRespectSubgroupAndDoNotCountConsultationsOrRetakesTwice() throws IOException {
        ExamPlan plan = new ExamPlan(SubjectSchedule.decode(DATA, TERM), "2");
        assertEquals(4, plan.events.size());
        assertEquals("Консультация", plan.events.get(0).kind);
        assertEquals("9-6", plan.events.get(1).place);
        assertEquals("Дифф. зачёт", plan.events.get(2).kind);
        assertEquals("Пересдача", plan.events.get(3).kind);
        assertEquals(2, plan.subjects.size());
        assertEquals(1, plan.passed(new HashSet<>(Arrays.asList("алгебра", "неизвестный"))));
        assertEquals(5, new ExamPlan(SubjectSchedule.decode(DATA, TERM), "all").events.size());
        assertEquals(0, plan.passed(Collections.emptySet()));
    }

    @Test public void assessmentNamesCanBeSpelledOutWithoutMatchingPartOfAWord() throws IOException {
        String data = "v1\n28.12.2026\t8:30 - 10:05\tЭкзамен Информатика\t12-2\t\n"
                + "28.12.2026\t10:15 - 11:50\tКонсультация Информатика\t12-2\t\n"
                + "28.12.2026\t12:20 - 13:55\tЗачетная ведомость\t1\t\n"
                + "28.12.2026\t14:05 - 15:40\tЗач. Физика\t1\t\n";
        ExamPlan plan = new ExamPlan(SubjectSchedule.decode(data, TERM), "1");
        assertEquals(3, plan.events.size());
        assertEquals("Экзамен", plan.events.get(0).kind);
        assertEquals("информатика", plan.events.get(0).subject);
        assertEquals("Консультация", plan.events.get(1).kind);
        assertEquals("Зачёт", plan.events.get(2).kind);
        assertEquals(2, plan.subjects.size());
    }

    @Test public void countdownChangesAtStartAndEndAndRollsOverNewYear() throws IOException {
        SubjectSchedule.Lesson event = new ExamPlan(SubjectSchedule.decode(DATA, TERM), "1").events.get(3);
        Calendar now = SemesterDates.calendar(20261231);
        assertEquals("Через 11 дней", ExamPlan.countdown(event, now));
        now = SemesterDates.calendar(20270110);
        assertEquals("Завтра", ExamPlan.countdown(event, now));
        now = SemesterDates.calendar(20270111);
        now.set(Calendar.HOUR_OF_DAY, 8);
        now.set(Calendar.MINUTE, 29);
        assertEquals("Через 1 мин", ExamPlan.countdown(event, now));
        now.set(Calendar.MINUTE, 30);
        assertEquals("Сейчас", ExamPlan.countdown(event, now));
        now.set(Calendar.HOUR_OF_DAY, 10);
        now.set(Calendar.MINUTE, 5);
        assertEquals("Завершено", ExamPlan.countdown(event, now));
    }

    @Test public void overnightEventEndsOnTheFollowingCalendarDay() {
        SubjectSchedule.Lesson event = new SubjectSchedule.Lesson("31.12.2026", 20261231, "23:00 - 00:30",
                1380, 30, "экз. Тест", "", "");
        Calendar now = SemesterDates.calendar(20261231);
        now.set(Calendar.HOUR_OF_DAY, 22);
        assertEquals("Через 1 ч", ExamPlan.countdown(event, now));
        now.add(Calendar.HOUR_OF_DAY, 2);
        assertEquals("Сейчас", ExamPlan.countdown(event, now));
        now.set(Calendar.MINUTE, 30);
        assertEquals("Завершено", ExamPlan.countdown(event, now));
    }

    @Test public void progressBelongsToOneGroupSectionAndSemester() {
        String key = ExamPlan.progressKey("11111111", "1", TERM);
        assertNotEquals(key, ExamPlan.progressKey("11111111", "2", TERM));
        assertNotEquals(key, ExamPlan.progressKey("22222222", "1", TERM));
        assertNotEquals(key, ExamPlan.progressKey("11111111", "1",
                SemesterDates.of("01.03.2027", 20270114, 20270705)));
        assertEquals(key, ExamPlan.progressKey("11111111", "1",
                SemesterDates.of("01.12.2026", 20270110, 20270705)));
    }

    @Test public void previousAndNextSemesterFollowCustomDatesIncludingVacation() {
        assertEquals("15.01.2027", ExamPlan.step(TERM, 1));
        assertEquals("31.08.2026", ExamPlan.step(TERM, -1));
        SemesterDates spring = SemesterDates.of("12.03.2027", 20270114, 20270705);
        assertEquals("14.01.2027", ExamPlan.step(spring, -1));
        assertEquals("01.09.2027", ExamPlan.step(spring, 1));
    }
}
