package ru.zograr.belguschedule;

import org.junit.Test;

import static org.junit.Assert.*;

public class ScheduleLayoutTest {
    @Test public void regularPhoneKeepsCompactRowsAndFullLabels() {
        ScheduleLayout screen = new ScheduleLayout(400, 890, 1f);
        assertEquals("Группа 90002595\u00a0▾", screen.group("90002595"));
        assertEquals("2 подгруппа\u00a0▾", screen.subgroup("2 подгруппа"));
        assertFalse(screen.stackLesson);
        assertFalse(screen.splitTabs);
        assertFalse(screen.scrollHeader);
        assertEquals("21.12.2026 — 27.12.2026", screen.week("21.12.2026 — 27.12.2026"));
    }

    @Test public void enlargedTypeKeepsGroupNumberAndMakesRoomForLongNames() {
        ScheduleLayout screen = new ScheduleLayout(320, 660, 1.35f);
        assertEquals("90002595\u00a0▾", screen.group("90002595"));
        assertEquals("2 подгр.\u00a0▾", screen.subgroup("2 подгруппа"));
        assertEquals("Все\u00a0▾", screen.subgroup("Все"));
        assertTrue(screen.hideRepeatedTitle);
        assertTrue(screen.splitTabs);
        assertTrue(screen.singleColumn);
        assertTrue(screen.stackLesson);
        assertTrue(screen.scrollHeader);
    }

    @Test public void shortDatesPreserveBothYearsAcrossNewYear() {
        ScheduleLayout screen = new ScheduleLayout(320, 700, 1f);
        assertEquals("21.12 — 27.12.2026", screen.week("21.12.2026 — 27.12.2026"));
        assertEquals("28.12.2026 — 03.01.2027", screen.week("28.12.2026 — 03.01.2027"));
        assertEquals("Сегодня", screen.week("Сегодня"));
        assertFalse(screen.splitTabs);
    }

    @Test public void landscapeKeepsTheEntirePageScrollable() {
        ScheduleLayout screen = new ScheduleLayout(640, 320, 1f);
        assertTrue(screen.scrollHeader);
        assertFalse(screen.stackLesson);
        assertFalse(screen.splitTabs);
    }
}
