package ru.zograr.belguschedule;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static ru.zograr.belguschedule.ScheduleDataHelper.Directory.ROOM;
import static ru.zograr.belguschedule.ScheduleDataHelper.Directory.TEACHER;

public class WeekStoreTest {
    private static final String NOW = "2812202603012027";
    private static final String NEXT = "0401202710012027";
    private static final String LATER = "1101202717012027";
    private static final String CURRENT = "28.12.2026 Понедельник\nНет занятий";
    private static final String TEXT = "04.01.2027 Понедельник\n1 пара • 9:00 - 10:30\nэкз. Тест\nАудитория: 12-2";

    @Test public void migratesExistingGroupWidgetAndPreviewWithoutTrustingWrongDates() {
        Map<String, String> old = new HashMap<>();
        old.put("last_text_12_week", CURRENT);
        old.put("last_updated_12_week", "27.12.2026 10:45");
        old.put("last_text_" + NEXT + "_12_week", TEXT);
        old.put("last_updated_" + NEXT + "_12_week", "28.12.2026 15:10");
        old.put("last_text_" + LATER + "_12_week", TEXT);
        old.put("preview_week_15_week", NEXT);
        old.put("preview_text_15_week", TEXT);
        old.put("preview_week_16_week", "bad-input-length");
        old.put("preview_text_16_week", TEXT);
        old.put("last_text_17_week", "21.12.2026 Понедельник\nНет занятий");
        old.put("last_text_18_week", "Ошибка сайта");
        Map<String, String> weeks = new HashMap<>();
        for (String name : old.keySet()) WeekStore.migrate(old, weeks, name, NOW);
        assertEquals(3, weeks.size());
        assertTrue(weeks.containsKey(WeekStore.key(null, "12", NOW)));
        assertTrue(weeks.containsKey(WeekStore.key(null, "15", NEXT)));
        String value = weeks.get(WeekStore.key(null, "12", NEXT));
        assertEquals(TEXT, WeekStore.unpack(value, NEXT, false).text);
        assertEquals("28.12.2026 15:10", WeekStore.unpack(value, NEXT, false).updated);
        assertNull(WeekStore.unpack(value, NOW, false));
    }

    @Test public void deletesCompletedWeeksAtTheNextMondayEvenAcrossYears() {
        Map<String, String> weeks = new HashMap<>();
        for (String date : Arrays.asList(NOW, NEXT, LATER)) {
            weeks.put(WeekStore.key(TEACHER, "78", date), "5\n");
            weeks.put(WeekStore.key(ROOM, "78", date), "6\n");
        }
        WeekStore.trim(weeks, NOW, "", null);
        assertEquals(6, weeks.size());
        WeekStore.trim(weeks, NEXT, "", null);
        assertEquals(4, weeks.size());
        assertFalse(weeks.containsKey(WeekStore.key(TEACHER, "78", NOW)));
        assertTrue(weeks.containsKey(WeekStore.key(TEACHER, "78", NEXT)));
        assertTrue(weeks.containsKey(WeekStore.key(ROOM, "78", NEXT)));
        assertFalse(weeks.containsKey(WeekStore.key(TEACHER, "79", NEXT)));
    }

    @Test public void distinguishesAConfirmedEmptyDirectoryFromMissingOrBrokenContent() {
        assertNull(WeekStore.unpack(null, NEXT, true));
        assertNull(WeekStore.unpack("bad\n", NEXT, true));
        assertNull(WeekStore.unpack("20\nОшибка сайта", NEXT, true));
        assertNull(WeekStore.unpack("20\n", NEXT, false));
        assertEquals("", WeekStore.unpack("20\n", NEXT, true).text);
        assertEquals(TEXT, WeekStore.unpack("30\n" + TEXT, NEXT, true).text);
    }

    @Test public void countLimitProtectsTheWidgetAndTheNewlyViewedWeek() {
        Map<String, String> weeks = new HashMap<>();
        for (int id = 1; id <= 140; id++) weeks.put(WeekStore.key(null, "" + id, NOW), id + "\n" + CURRENT);
        String preview = WeekStore.key(null, "1", NEXT);
        weeks.put(preview, "1\n" + TEXT);
        String newest = WeekStore.key(null, "2", NOW);
        WeekStore.trim(weeks, NOW, "1", newest);
        assertEquals(WeekStore.MAX_ENTRIES, weeks.size());
        for (String id : new String[]{"1", "2", "140"}) assertTrue(weeks.containsKey(WeekStore.key(null, id, NOW)));
        assertTrue(weeks.containsKey(preview));
        assertFalse(weeks.containsKey(WeekStore.key(null, "3", NOW)));
    }

    @Test public void largeEntriesAreLimitedEvenBelowTheCountLimit() {
        Map<String, String> weeks = new HashMap<>();
        char[] chars = new char[40000];
        Arrays.fill(chars, 'я');
        for (int id = 1; id <= 20; id++) weeks.put(WeekStore.key(TEACHER, "" + id, NEXT), id + "\n" + new String(chars));
        WeekStore.trim(weeks, NOW, "", null);
        int size = 0;
        for (String data : weeks.values()) size += data.length();
        assertTrue(size <= WeekStore.MAX_CHARS);
        assertTrue(weeks.containsKey(WeekStore.key(TEACHER, "20", NEXT)));
        assertFalse(weeks.containsKey(WeekStore.key(TEACHER, "1", NEXT)));
    }
}
