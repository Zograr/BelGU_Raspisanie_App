package ru.zograr.belguschedule;

import org.junit.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class GradeChangesTest {
    private final Set<String> history = new HashSet<>();
    private static final String WEEK = "21.12.2026 – 27.12.2026";

    private int observe(String week, String date, String subject, String mark) {
        GradesReport.Row row = new GradesReport.Row(date, "1", subject, mark);
        return GradeChanges.observe(history, week, Arrays.asList(row), 20261223).size();
    }

    @Test public void baselineIgnoresOldGradesAndAttendanceButNotAdditionalMarks() {
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", "4"));
        assertEquals(0, observe(WEEK, "22/12/2026", " сети ", "4"));
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", "5"));
        assertEquals(1, observe(WEEK, "22.12.26", "Сети", "5, 5"));
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", "5, 5"));
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", ""));
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", "5, 5"));
        assertEquals(0, observe(WEEK, "23.12.26", "Химия", "НН"));
        assertEquals(1, observe(WEEK, "23.12.26", "Химия", "НН (4)"));
        assertEquals(0, observe(WEEK, "23.12.26", "Химия", "4"));
        for (String id : history) {
            assertFalse(id.contains("Химия"));
            assertFalse(id.contains("22.12."));
        }
    }

    @Test public void newWeekAfterOptInCanAlertEvenOnFirstRead() {
        assertEquals(0, observe(WEEK, "22.12.26", "Сети", "5"));
        assertEquals(1, observe("28.12.26 – 03.01.27", "28.12.26", "Сети", "5"));
        assertEquals(0, observe("28.12.26 – 03.01.27", "28.12.26", "Сети", "5"));
        assertEquals(0, observe("14.12.26 – 20.12.26", "14.12.26", "Сети", "5"));
    }

    @Test public void failedFirstReadMustNotTurnHistoricalGradesIntoNewOnes() {
        assertEquals(0, observe(WEEK, "", "Алгебра", "4"));
        assertEquals(0, observe(WEEK, "22.12.26", "Алгебра", "4"));
        assertEquals(1, observe(WEEK, "22.12.26", "Алгебра", "4, 5"));
    }

    @Test public void invalidAndEmptyCollectionsCannotCreatePhantomGrades() {
        assertEquals(0, observe(WEEK, "", "Физика", "5"));
        assertEquals(0, observe(WEEK, "23.12.26", "Сети", "Тема 3"));
        assertEquals(0, observe(WEEK, "23.12.26", "", "2"));
    }
}
