package ru.zograr.belguschedule;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class AuditoriumIndexTest {
    @Test public void academicBuildingsAreSortedByNumberBeforeAddresses() {
        String[] names = AuditoriumLinks.buildings();
        assertEquals("Учебный корпус №1", names[0]);
        assertEquals("Учебный корпус №2", names[1]);
        assertEquals("Учебный корпус №12", names[11]);
        names[0] = "";
        assertEquals("Учебный корпус №1", AuditoriumLinks.buildings()[0]);
    }

    @Test public void allRoomsRemainSelectableAndDetachedFromTheBundledData() {
        Set<String> ids = new HashSet<>();
        for (String building : AuditoriumLinks.buildings()) {
            String[][] rooms = AuditoriumLinks.roomsForBuilding(building);
            assertTrue(building, rooms.length > 0);
            for (String[] row : rooms) {
                assertTrue(row[2].endsWith("auditory=" + row[4]));
                // The official website reuses a few numeric links at several locations.
                ids.add(building + "|" + row[4]);
            }
        }
        assertEquals(AuditoriumLinks.urlCount(), ids.size());
        String[] first = AuditoriumLinks.roomsForBuilding("Учебный корпус №12")[0];
        String number = first[0];
        first[0] = "";
        assertEquals(number, AuditoriumLinks.roomsForBuilding("Учебный корпус №12")[0][0]);
    }

    @Test public void sameNumberWithDifferentDashesOpensTheSameRoom() {
        for (String name : new String[]{"12-2", "Ауд. 12–2", "12‑2", "12 — 2"}) {
            String[][] found = AuditoriumLinks.scheduleCandidates(name, "№12");
            assertEquals(name, 1, found.length);
            assertEquals("7971", found[0][4]);
        }
        assertEquals(0, AuditoriumLinks.scheduleCandidates("12-2", "№1").length);
    }

    @Test public void severalRoomsMustAllResolveInTheSameBuilding() {
        assertEquals(2, AuditoriumLinks.scheduleCandidates("9-12, 12-2", "12").length);
        assertEquals(0, AuditoriumLinks.scheduleCandidates("9-12, 999999", "12").length);
    }
}
