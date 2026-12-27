package ru.zograr.belguschedule;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class StudyTabsTest {
    @Test public void keepsOriginalOrderAndAddsSession() {
        assertArrayEquals(new String[]{"today","week","grades","pegas","session"}, StudyTabs.read(""));
        assertArrayEquals(StudyTabs.read(""), StudyTabs.read("today,today,session,week,grades"));
        assertArrayEquals(StudyTabs.read(""), StudyTabs.read("today,week,grades,other,session"));
    }
    @Test public void movePersistsAndBoundariesAreSafe() {
        String[] order = StudyTabs.read("");
        StudyTabs.move(order, 4, -1);
        StudyTabs.move(order, 0, -1);
        StudyTabs.move(order, 4, 1);
        assertEquals("session", order[3]);
        assertArrayEquals(order, StudyTabs.read(StudyTabs.encode(order)));
        assertEquals(5, Arrays.asList(order).size());
        assertEquals("today", order[0]);
    }

    @Test public void largeFontsAndSmallDisplaysGetMultipleRows() {
        assertEquals(5, StudyTabs.columns(400, 1f, 35));
        assertEquals(3, StudyTabs.columns(320, 1.35f, 35));
        assertEquals(2, StudyTabs.columns(320, 1.6f, 23));
    }
}
