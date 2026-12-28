package ru.zograr.belguschedule;

import org.junit.Test;

import static org.junit.Assert.*;

public class WidgetLayoutTest {
    @Test public void roomNumbersAndGroupNumbersRemainDistinct() {
        assertEquals("Группа 90002595", ScheduleWidgetProvider.formatWidgetPlace("Группа 90002595"));
        assertEquals("Ауд. 12-2 • Корп. 12", ScheduleWidgetProvider.formatWidgetPlace("12-2 корпус 12"));
        assertEquals("Ауд. 12-2 • Корп. 12", ScheduleWidgetProvider.formatWidgetPlace("Ауд. 12-2, 12 учебный корпус"));
        assertEquals("Ауд. 12-2 • Корп. 12", ScheduleWidgetProvider.formatWidgetPlace("Корпус 12, 12-2"));
        assertEquals("Ауд. 5-0-1", ScheduleWidgetProvider.formatWidgetPlace("Ауд. 5 – 0 - 1"));
        assertEquals("", ScheduleWidgetProvider.formatWidgetPlace("Аудитория не указана"));
        WidgetLayout small = new WidgetLayout(110, 110, 1.5f);
        assertEquals("Ауд. 12-2 · к. 12", small.place("Ауд. 12-2 • Корп. 12"));
        assertEquals("5 мин с 9:15", small.breakLabel("9:15–9:20", true));
        WidgetLayout largeText = new WidgetLayout(250, 180, 1.5f);
        assertEquals("5 мин · 9:15–9:20", largeText.breakLabel("9:15–9:20", true));
        assertEquals("12-2 · к. 12", largeText.dayPlace("Ауд. 12-2 • Корп. 12", true));
        assertEquals("Ауд. 12-2 • Корп. 12", largeText.dayPlace("Ауд. 12-2 • Корп. 12", false));
    }

    @Test public void narrowStatusLeavesRoomForTheRefreshButton() {
        WidgetLayout small = new WidgetLayout(110, 60, 2);
        assertEquals("Прошла", small.status("Пары закончились", false));
        assertEquals("Нет данных", small.status("Нет данных", false));
        assertEquals("Далее", new WidgetLayout(165, 110, 2).status("Следующая пара", false));
    }

    @Test public void moreLinesAreUsedOnlyWhenTimeAndPlaceStillFit() {
        assertEquals(1, new WidgetLayout(110, 60, 2).lessonLines(true, false, 13, 10, 0, 0, 0));
        assertEquals(1, new WidgetLayout(250, 110, 2).lessonLines(false, true, 19, 14, 12, 0, 0));
        assertEquals(1, new WidgetLayout(250, 150, 2).lessonLines(false, true, 28, 17, 14, 12, 0));
        WidgetLayout large = new WidgetLayout(250, 180, 2);
        assertEquals(2, large.lessonLines(false, true, 28, 17, 14, 12, 0));
        assertEquals(2, large.lessonLines(false, true, 28, 17, 14, 12, 12));
        assertEquals(3, new WidgetLayout(320, 240, 2).lessonLines(false, false, 28, 17, 14, 0, 0));
    }

    @Test public void smallWidgetsKeepDatesAndShortenStatusOnlyWhenNeeded() {
        WidgetLayout small = new WidgetLayout(110, 60, 1.35f);
        assertEquals("Сейчас", small.status("Сейчас идёт", false));
        assertEquals("Далее", small.status("Следующая пара", false));
        assertEquals("28.12", small.status("28.12", false));
        assertEquals("28.12", new WidgetLayout(250, 110, 1).status("Понедельник, 28.12", true));
        assertEquals("Понедельник, 28.12", new WidgetLayout(320, 200, 1).status("Понедельник, 28.12", true));
        assertEquals(13, small.timeSize(20, 13), .01f);
    }

    @Test public void tinyDayUsesShortLabelsWithoutLosingDateOrRemainingCount() {
        WidgetLayout tiny = new WidgetLayout(145, 165, 1.5f);
        assertEquals("Пн", tiny.dayTitle("Понедельник"));
        assertEquals("Вс", tiny.dayTitle("Воскресенье"));
        assertEquals("28.12", tiny.dayDate("28.12.2026"));
        assertEquals("Ещё 3 • 12:00", tiny.footer(3, "обновлено 12:00"));
        assertEquals("Ещё 2", tiny.footer(2, "автообновление включено"));
        assertEquals(1, tiny.rows());
        assertFalse(tiny.showPairTitle());
    }

    @Test public void widerDayRestoresFullText() {
        WidgetLayout wide = new WidgetLayout(320, 260, 1.5f);
        assertEquals("Понедельник", wide.dayTitle("Понедельник"));
        assertEquals("28.12.2026", wide.dayDate("28.12.2026"));
        assertEquals("обновлено 12:00", wide.footer(0, "обновлено 12:00"));
        assertTrue(wide.showPairTitle());
    }

    @Test public void launcherBoundsDescribeTwoOrientationsNotOneSmallRectangle() {
        WidgetLayout portrait = WidgetLayout.fromBounds(290, 212, 480, 380, 1.5f, false);
        WidgetLayout landscape = WidgetLayout.fromBounds(290, 212, 480, 380, 1.5f, true);
        assertEquals(290, portrait.width);
        assertEquals(380, portrait.height);
        assertEquals(4, Math.min(4, portrait.rows()));
        assertEquals(3, portrait.rowTitleLines(4, true));
        assertEquals(480, landscape.width);
        assertEquals(212, landscape.height);
        assertEquals(3, landscape.rows());
        assertEquals(1, landscape.rowTitleLines(3, true));
    }

    @Test public void missingOrContradictoryMaximumKeepsSmallWidgetsReadable() {
        WidgetLayout portrait = WidgetLayout.fromBounds(145, 165, 0, 0, 1.5f, false);
        WidgetLayout landscape = WidgetLayout.fromBounds(145, 165, 90, 130, 1.5f, true);
        assertEquals(145, portrait.width);
        assertEquals(165, portrait.height);
        assertEquals(1, portrait.rows());
        assertEquals(145, landscape.width);
        assertEquals(165, landscape.height);
        assertEquals(1, landscape.rows());
    }

    @Test public void visibleRowsRespectHeaderFooterAndSystemFont() {
        assertEquals(3, new WidgetLayout(250, 180, 1).rows());
        assertEquals(2, new WidgetLayout(250, 180, 1.35f).rows());
        assertEquals(4, new WidgetLayout(250, 200, 1).rows());
        assertEquals(1, new WidgetLayout(250, 90, 2).rows());
    }

    @Test public void sparseDayCanShowLongerTitlesWithoutCoveringRoomOrBreak() {
        WidgetLayout day = new WidgetLayout(250, 180, 1);
        assertEquals(1, day.rowTitleLines(3, true));
        assertEquals(2, day.rowTitleLines(2, true));
        assertEquals(3, day.rowTitleLines(1, true));
        assertEquals(3, day.rowTitleLines(0, false));
        assertEquals(1, new WidgetLayout(250, 110, 2).rowTitleLines(1, true));
    }

    @Test public void singlePairWidgetsAdaptTheBreakToTheSpaceAvailable() {
        String time = "11:00–11:05";
        WidgetLayout tiny = new WidgetLayout(110, 60, 1.5f);
        assertEquals(WidgetLayout.PausePosition.BADGE, tiny.pausePosition(time, true, false, 13));
        assertEquals("5 мин с 11:00", tiny.pairPause(time, WidgetLayout.PausePosition.BADGE));
        assertEquals(WidgetLayout.PausePosition.NONE, tiny.pausePosition("", true, false, 13));
        assertEquals("", tiny.pairPause("", WidgetLayout.PausePosition.NONE));
        WidgetLayout tall = new WidgetLayout(110, 110, 1);
        assertEquals(WidgetLayout.PausePosition.BELOW, tall.pausePosition(time, false, false, 15));
        assertEquals("5 мин 11:00–11:05", tall.pairPause(time, WidgetLayout.PausePosition.BELOW));
        WidgetLayout standard = new WidgetLayout(250, 110, 1.5f);
        assertEquals(WidgetLayout.PausePosition.BESIDE, standard.pausePosition(time, false, true, 19));
        assertTrue(standard.pauseSize(WidgetLayout.PausePosition.BESIDE, 19) >= 9.5f);
        WidgetLayout wide = new WidgetLayout(330, 125, 1);
        assertEquals(WidgetLayout.PausePosition.BESIDE, wide.pausePosition(time, false, true, 19));
        assertEquals("Перерыв 11:00–11:05", wide.pairPause(time, WidgetLayout.PausePosition.BESIDE));
    }
}
