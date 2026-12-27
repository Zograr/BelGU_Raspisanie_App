package ru.zograr.belguschedule;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class GradesReportTest {
    private static GradesReport.Row row(String date, String slot, String subject, String mark) {
        return new GradesReport.Row(date, slot, subject, mark);
    }
    private static final String A = "21.12.2026 – 27.12.2026";
    private static final String B = "28.12.2026 – 03.01.2027";

    @Test public void totalsCountMarksNotLessonsAndKeepClosedAbsences() {
        GradesReport report = new GradesReport();
        report.put(B, Arrays.asList(row("28.12.26", "1", "Сети", "НН (5)"),
                row("28.12.26", "2", "История", "Н"), row("28.12.26", "3", "Сети", "зач.")));
        report.put(A, Arrays.asList(row("22.12.26", "1", " сети ", "4, 3"),
                row("25.12.26", "1", "История", "Тема 5"), row("26.12.26", "1", "Сети", "")));
        GradesReport.Stats all = report.stats("");
        assertEquals(2, report.subjects().size());
        assertEquals(3, all.count);
        assertEquals(4.0, all.average(), 0.0001);
        assertEquals(2, all.missed);
        assertEquals(1, all.closed);
        assertEquals(6, all.lessons);
        assertEquals(1, report.stats("Сети").missed);
        assertTrue(Double.isNaN(report.stats("История").average()));
        assertEquals(2, all.points.size());
        assertEquals(3.5, all.points.get(0).mean, 0.0001);
        assertEquals(5.0, all.points.get(1).mean, 0.0001);
    }

    @Test public void refreshedWeekReplacesRowsAndEmptyWeekHasNoFalseZero() {
        GradesReport report = new GradesReport();
        report.put(A, Collections.singletonList(row("23.12.26", "1", "Сети", "2")));
        report.put(A, Collections.singletonList(row("23.12.26", "1", "Сети", "4")));
        report.put(B, Collections.emptyList());
        assertEquals(2, report.weeks.size());
        assertEquals(1, report.stats("").count);
        assertEquals(4, report.stats("").sum);
        assertEquals(1, report.stats("").points.size());
    }

    @Test public void calculatorUsesExactThresholdAndHandlesUnattainableTarget() {
        assertEquals(2, GradesReport.needed(8, 2, 45, 5));
        assertEquals(1, GradesReport.needed(7, 2, 40, 5));
        assertEquals(0, GradesReport.needed(9, 2, 45, 5));
        assertEquals(-1, GradesReport.needed(8, 2, 50, 5));
        assertEquals(-1, GradesReport.needed(6, 2, 45, 4));
        assertEquals(1, GradesReport.needed(0, 0, 45, 5));
        assertEquals(4, GradesReport.needed(2, 1, 36, 4));
    }

    @Test public void onlyStandaloneMarksBecomeNumbersOrCredits() {
        assertEquals(Arrays.asList("3","4","5"), row("1.1.26","1","Сети","3, 4 / 5").marks);
        assertEquals(Arrays.asList("5"), row("1.1.26","1","Сети","нн (5)").marks);
        assertEquals(Arrays.asList("зачёт"), row("1.1.26","1","Сети","Зач.").marks);
        for (String value : new String[]{"Тема 5","2025","54","НН","02","4.1","№3",""})
            assertTrue(value, row("1.1.26","1","Сети",value).marks.isEmpty());
    }

    @Test public void backgroundChecksCoverRecentWeeksAndRotateOlderOnes() {
        List<String> weeks = Arrays.asList("1", "2", "3", "4", "5");
        assertEquals(Arrays.asList("4","5","1"), GradesWeek.pollWindow(weeks, 0));
        assertEquals(Arrays.asList("4","5","3"), GradesWeek.pollWindow(weeks, 2));
        assertEquals(Arrays.asList("4","5","1"), GradesWeek.pollWindow(weeks, 3));
        assertEquals(Arrays.asList("1","2"), GradesWeek.pollWindow(weeks.subList(0,2), 8));
        assertEquals(5, weeks.size());
    }

    @Test public void duplicatePeriodsAndMalformedWeeksDoNotInflateStatistics() {
        List<String> options = Arrays.asList(A, "21/12/26 — 27/12/26", B, "31.11.26 – 06.12.26");
        assertEquals(Arrays.asList(A, B), GradesWeek.available(options, 20261228));
        assertEquals(0, GradesWeek.firstDay("29.02.2027"));
        assertEquals(20280229, GradesWeek.firstDay("29.02.2028"));
    }

    @Test public void dateKeysAndScansExcludeFutureWeeksAndUseChronologicalOrder() {
        assertEquals(20261221, GradesWeek.firstDay("21/12/26 — 27/12/26"));
        assertEquals(0, GradesWeek.firstDay("31/02/26 — 07/03/26"));
        assertEquals(0, GradesWeek.firstDay("1-я неделя"));
        List<String> options = Arrays.asList("04.01.27 – 10.01.27", B, A, B);
        assertEquals(Arrays.asList(A, B), GradesWeek.available(options, 20261230));
        assertEquals(Arrays.asList("Неделя 1","Неделя 2"),
                GradesWeek.available(Arrays.asList("Неделя 1","Неделя 2"), 20261230));
    }
}
