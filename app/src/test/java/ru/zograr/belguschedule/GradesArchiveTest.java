package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class GradesArchiveTest {
    private static final String A = "21.12.2026 — 27.12.2026";
    private static final String B = "28.12.2026 — 03.01.2027";
    private static final String C = "04.01.2027 — 10.01.2027";
    private static final List<String> ALL = Arrays.asList(A, B, C);

    private static GradesReport week(String label, String marks) {
        GradesReport report = new GradesReport();
        report.put(label, Collections.singletonList(new GradesReport.Row(label.substring(0, 10),
                "1", "Тестовый предмет", marks)));
        return report;
    }

    private static long at(int year, int month, int day, int hour) {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
        date.clear();
        date.set(year, month - 1, day, hour, 0);
        return date.getTimeInMillis();
    }

    @Test public void resumeAfterRestartReadsOnlyMissingWeeksAndKeepsMarks() throws Exception {
        GradesArchive archive = new GradesArchive();
        long sunday = at(2026, 12, 27, 23);
        GradesReport first = week(A, "Н (5), зач., незач., 4");
        archive.put(GradesArchive.merge(null, "3", first, ALL, sunday));
        GradesArchive.Entry saved = GradesArchive.decode(archive.encode()).get("3");
        assertTrue(saved.partial());
        assertEquals(Arrays.asList(B, C), GradesArchive.missing(ALL, saved.report));
        assertEquals(1, saved.report.stats("").missed);
        assertEquals(1, saved.report.stats("").closed);
        assertEquals(4.5, saved.report.stats("").average(), .001);
        assertEquals(Arrays.asList("5", "зачёт", "незачёт", "4"), saved.report.weeks.get(A).get(0).marks);
        assertTrue(saved.current(sunday + 1000));
        assertFalse(saved.current(at(2026, 12, 28, 0)));
        assertFalse(saved.current(sunday - 1));
        GradesArchive.Entry next = GradesArchive.merge(saved, "3", week(B, "3"), ALL, at(2026, 12, 28, 1));
        assertTrue(next.current(at(2027, 1, 3, 23)));
        assertFalse(next.current(at(2027, 1, 4, 0)));
        assertEquals(Collections.singletonList(C), GradesArchive.missing(ALL, next.report));
        assertEquals(4.0, next.report.stats("").average(), .001);
        assertEquals(1, saved.report.weeks.size());
    }

    @Test public void weeklyCorrectionsReplaceOldMarksWithoutDuplicatesOrNewFullScan() {
        GradesArchive.Entry saved = GradesArchive.merge(null, "3", week(A, "2"), ALL, 10);
        GradesReport corrected = week("21/12/2026 - 27/12/2026", "5");
        GradesArchive.Entry changed = GradesArchive.merge(saved, "3", corrected, Collections.emptyList(), 20);
        assertEquals(1, changed.report.weeks.size());
        assertEquals(5.0, changed.report.stats("").average(), .001);
        assertEquals(10, changed.scanned);
        assertEquals(20, changed.updated);
        assertEquals(Arrays.asList(B, C), GradesArchive.missing(ALL, changed.report));
        assertEquals(2.0, saved.report.stats("").average(), .001);
        GradesReport empty = new GradesReport();
        empty.put(A, Collections.emptyList());
        GradesArchive.Entry kept = GradesArchive.merge(changed, "3", empty, ALL, 30);
        assertEquals(5.0, kept.report.stats("").average(), .001);
        assertNull(GradesArchive.merge(kept, "4", empty, ALL, 40));
    }

    @Test public void partialRefreshCannotEraseGoodWeeksOrDoubleCount() {
        GradesArchive.Entry old = GradesArchive.merge(null, "3", week(A, "5"), ALL, 1);
        old = GradesArchive.merge(old, "3", week(B, "4"), ALL, 2);
        old = GradesArchive.merge(old, "3", week(C, "Н"), ALL, 3);
        assertFalse(old.partial());
        assertTrue(GradesArchive.missing(ALL, old.report).isEmpty());
        GradesArchive.Entry partial = GradesArchive.merge(old, "3", week(A, "2"), ALL, 4);
        assertEquals(3, partial.report.stats("").lessons);
        assertEquals(3, partial.report.stats("").average(), .001);
        assertEquals(1, partial.report.stats("").missed);
        assertEquals(2, partial.report.stats("").points.size());
    }

    @Test public void shortPickerListKeepsKnownWeeksButDoesNotMixAcademicYears() {
        GradesArchive.Entry saved = GradesArchive.merge(null, "3", week(A, "2"), ALL, 10);
        saved = GradesArchive.merge(saved, "3", week(B, "4"), ALL, 20);
        GradesArchive.Entry shortList = GradesArchive.merge(saved, "3", week(A, "5"),
                Collections.singletonList(A), 30);
        assertEquals(2, shortList.report.weeks.size());
        assertEquals(3, shortList.expected);
        assertEquals(4.5, shortList.report.stats("").average(), .001);
        assertEquals(Collections.singletonList(C), GradesArchive.missing(ALL, shortList.report));
        String nextYear = "06.09.2027 — 12.09.2027";
        GradesArchive.Entry other = GradesArchive.merge(shortList, "3", week(nextYear, "3"),
                Collections.singletonList(nextYear), 40);
        assertEquals(1, other.report.weeks.size());
        assertEquals(1, other.expected);
        assertEquals(3, other.report.stats("").average(), .001);
    }

    @Test public void atMostThreeSemestersAndAutomaticExpiry() throws Exception {
        GradesArchive archive = new GradesArchive();
        for (int i = 1; i < 5; i++) archive.put(GradesArchive.merge(null, "" + i, week(A, "5"), ALL, i * 10L));
        GradesArchive read = GradesArchive.decode(archive.encode());
        assertNull(read.get("1"));
        assertEquals("4", read.newestFirst().get(0).term);
        assertFalse(read.prune(GradesArchive.KEEP_MS + 19));
        assertTrue(read.prune(GradesArchive.KEEP_MS + 20));
        assertNull(read.get("2"));
        assertNotNull(read.get("3"));
        assertTrue(read.prune(GradesArchive.KEEP_MS + 40));
        assertTrue(read.newestFirst().isEmpty());
    }

    @Test public void corruptTruncatedOrOversizedInputIsRejected() throws Exception {
        GradesArchive archive = new GradesArchive();
        archive.put(GradesArchive.merge(null, "3", week(A, "5"), ALL, 100));
        byte[] bytes = archive.encode();
        for (byte[] invalid : new byte[][] {
                new byte[0], new byte[GradesArchive.MAX_BYTES + 1], Arrays.copyOf(bytes, bytes.length - 1),
                Arrays.copyOf(bytes, bytes.length + 1), new byte[]{0,0,0,1,127,127,127,127}}) {
            assertThrows(IOException.class, () -> GradesArchive.decode(invalid));
        }
    }
}
