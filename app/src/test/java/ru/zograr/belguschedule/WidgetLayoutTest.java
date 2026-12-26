package ru.zograr.belguschedule;

import org.junit.Test;

import static org.junit.Assert.*;

public class WidgetLayoutTest {
    @Test public void smallWidgetsKeepDatesAndShortenStatusOnlyWhenNeeded() {
        WidgetLayout small = new WidgetLayout(110, 60, 1.35f);
        assertEquals("Сейчас", small.status("Сейчас идёт", false));
        assertEquals("Далее", small.status("Следующая пара", false));
        assertEquals("28.12", small.status("28.12", false));
        assertEquals("28.12", new WidgetLayout(250, 110, 1).status("Понедельник, 28.12", true));
        assertEquals("Понедельник, 28.12", new WidgetLayout(320, 200, 1).status("Понедельник, 28.12", true));
        assertEquals(13, small.timeSize(20, 13), .01f);
    }

    @Test public void visibleRowsRespectHeaderFooterAndSystemFont() {
        assertEquals(3, new WidgetLayout(250, 180, 1).rows());
        assertEquals(2, new WidgetLayout(250, 180, 1.35f).rows());
        assertEquals(4, new WidgetLayout(250, 200, 1).rows());
        assertEquals(1, new WidgetLayout(250, 90, 2).rows());
    }

    @Test public void breakMustBeInsideTheActualLesson() {
        assertEquals("9:15–9:20", WidgetLayout.breakTime(1, 510, 605));
        assertEquals("11:00–11:05", WidgetLayout.breakTime(2, 615, 710));
        assertEquals("", WidgetLayout.breakTime(4, 1080, 1315));
        assertEquals("", WidgetLayout.breakTime(1, 510, 555));
        assertEquals("", WidgetLayout.breakTime(1, -1, -1));
        assertEquals("", WidgetLayout.breakTime(6, 1020, 1115));
    }
}
