package ru.zograr.belguschedule;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;

public class DirectoryChoicesTest {
    private final DirectoryChoices rooms = new DirectoryChoices(new String[]{
            "Ауд. 112", "Ауд. 12-2", "Ауд. 12", "Ауд. 12-2\nДругой вход", "Ауд. 7\nУл. Ленина, 12"
    });

    @Test public void prioritizesExactNumberOverSubstringsAndAddress() {
        assertArrayEquals(new int[]{2, 1, 3, 0, 4}, rooms.filter("№ 12"));
    }

    @Test public void keepsSeparateIdsAndRecognizesDashes() {
        assertArrayEquals(new int[]{1, 3}, rooms.filter("12\u00a0– 2"));
        assertArrayEquals(new int[]{1, 3}, rooms.filter("ауд. 12‑2"));
    }

    @Test public void matchesWordsInAnyOrderRegardlessOfCaseOrYo() {
        DirectoryChoices list = new DirectoryChoices(new String[]{
                "Все кафедры", "Педагогика и психология", "Кафедра учёта и аудита"
        });
        assertArrayEquals(new int[]{2}, list.filter(" АУДИТ  учет "));
        assertArrayEquals(new int[0], list.filter("экономика"));
        assertArrayEquals(new int[]{0, 1, 2}, list.filter(""));
    }

    @Test public void typeOfBuildingAndItsNumberAreBothSearchable() {
        DirectoryChoices list = new DirectoryChoices(new String[]{
                "Корпус №12", "Корпус №2", "Общежитие №2", "Корпус №21"
        });
        assertArrayEquals(new int[]{1, 3, 0}, list.filter("корпус 2"));
        assertArrayEquals(new int[]{2}, list.filter("общеж 2"));
    }

    @Test public void clearingFilterBringsBackOriginalOrder() {
        rooms.filter("вход");
        assertArrayEquals(new int[]{0, 1, 2, 3, 4}, rooms.filter(" "));
        assertArrayEquals(new int[0], new DirectoryChoices(new String[0]).filter(null));
    }
}
