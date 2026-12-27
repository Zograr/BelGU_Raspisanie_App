package ru.zograr.belguschedule;

import org.junit.Test;
import static org.junit.Assert.*;

public class StudyTabsTest {
    @Test public void keepsFourOriginalTabsAndDropsOnlyTheRemovedTabOnUpgrade() {
        assertArrayEquals(new String[]{"today", "week", "grades", "pegas"}, StudyTabs.read(""));
        String[] custom = {"pegas", "grades", "today", "week"};
        assertArrayEquals(custom, StudyTabs.read("pegas,grades,session,today,week"));
        assertArrayEquals(custom, StudyTabs.read("session,pegas,grades,today,week"));
        assertArrayEquals(custom, StudyTabs.read("pegas,grades,today,week,session"));
        assertArrayEquals(custom, StudyTabs.read("pegas,grades,today,week"));
        assertArrayEquals(StudyTabs.read(""), StudyTabs.read("today,today,session,week,grades"));
        assertArrayEquals(StudyTabs.read(""), StudyTabs.read("today,week,grades,other,session"));
        assertArrayEquals(StudyTabs.read(""), StudyTabs.read("session,session,week,today,grades,pegas"));
    }

    @Test public void canSwapAnyTwoAndCancelWithASecondTap() {
        String[] order = StudyTabs.read("");
        StudyTabs.swap(order, 0, 3);
        StudyTabs.swap(order, 1, 1);
        StudyTabs.swap(order, 2, -1);
        StudyTabs.swap(order, 4, 1);
        assertArrayEquals(new String[]{"pegas", "week", "grades", "today"}, order);
        assertArrayEquals(order, StudyTabs.read(StudyTabs.encode(order)));
    }
}
