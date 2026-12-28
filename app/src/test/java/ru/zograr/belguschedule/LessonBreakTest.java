package ru.zograr.belguschedule;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class LessonBreakTest {
    private static String pause(String lesson) {
        return ScheduleDataHelper.parsePair("6 пара • 17:00 - 18:35\n" + lesson).breakTime;
    }

    @Test public void usesActualStartEvenForLateMovedOrUnnumberedClasses() {
        assertEquals("9:15–9:20", LessonBreak.time(510, 605, "Лекция • История"));
        assertEquals("11:00–11:05", LessonBreak.time(615, 710, "пр.з. Сети"));
        assertEquals("11:25–11:30", ScheduleDataHelper.parsePair("2 пара • 10:40 – 12:15\nлаб. Физика").breakTime);
        assertEquals("17:45–17:50", pause("сем. Сети"));
        assertEquals("18:45–18:50", ScheduleDataHelper.parsePair("Пара • 18:00 - 21:55\nлек. Базы данных").breakTime);
        assertEquals("0:00–0:05", LessonBreak.time(23 * 60 + 15, 50, "Практика"));
        assertEquals("23:58–0:03", LessonBreak.time(23 * 60 + 13, 45, "Практика"));
    }

    @Test public void skipsConsultationsCreditsAndExamsBeforeAndAfterFormatting() {
        for (String kind : Arrays.asList("конс.", "КОНС", "Консультация", "консультации", "консульт.",
                "зач.", "зачёт", "Зачет", "ЗАЧЁТ •", "диф. зач.", "дифф.зачёт", "дифф зачет",
                "Дифференцированный зачёт", "Дифф. зачёт •", "(п/г 2) конс.", "1 подгруппа • зачёт",
                "экз.", "ЭКЗ", "Экзамен", "Экзамен •", "(п/г 2) экз.", "1 подгруппа • Экзамен",
                "Госэкзамен", "гос. экз.", "Государственный экзамен", "Квалификационный экзамен")) {
            String label = kind + " Сети";
            assertEquals(kind, "", LessonBreak.time(510, 605, label));
            assertEquals(kind, "", pause(label));
        }
        for (String lesson : Arrays.asList("Лекция • Консультация клиентов", "Конституционное право",
                "Зачисление средств", "пр.з. Подготовка к зачёту", "лек. Экзамен по физике",
                "Экзотические растения", "Экзаменационные задания", "лаб. (п/г 1) Сети")) {
            assertEquals(lesson, "17:45–17:50", pause(lesson));
        }
    }

    @Test public void mustBeInsideTheLessonWithTeachingTimeOnBothSides() {
        for (int length : new int[]{0, 5, 44, 45, 49, 50}) {
            assertEquals("", LessonBreak.time(510, 510 + length, "Лекция"));
        }
        assertEquals("9:15–9:20", LessonBreak.time(510, 561, "Лекция"));
        assertEquals("", LessonBreak.time(-1, 605, "Лекция"));
        assertEquals("", LessonBreak.time(510, 1440, "Лекция"));
        assertEquals("", ScheduleDataHelper.parsePair("1 пара • 25:45 - 26:30\nлек. Сети").breakTime);
        assertEquals("", ScheduleDataHelper.parsePair("1 пара\nлек. Сети").breakTime);
        assertEquals("", ScheduleDataHelper.parsePair("1 пара • 8:30 - 10:05\nПреп.: Иванов\nАуд.: 12-2").breakTime);
    }

    @Test public void onlyTheSelectedSubgroupDeterminesWhetherThereIsAPause() {
        String raw = "6 пара 17:00 - 18:35\nлаб. (п/г 1) Сети\nАуд.: 12-2\n"
                + "конс. (п/г 2) Сети\nАуд.: 7-1";
        List<String> all = ScheduleDataHelper.filterPairsForSubgroup(ScheduleDataHelper.splitPairs(raw), "all");
        assertEquals(2, all.size());
        ScheduleDataHelper.PairInfo first = ScheduleDataHelper.parsePair(all.get(0));
        ScheduleDataHelper.PairInfo second = ScheduleDataHelper.parsePair(all.get(1));
        assertEquals("17:45–17:50", first.breakTime);
        assertEquals("12-2", first.place);
        assertEquals("", second.breakTime);
        assertEquals("7-1", second.place);
        assertEquals("17:00 - 18:35", second.time);
        assertEquals(second.breakTime, ScheduleDataHelper.widgetPair(
                ScheduleDataHelper.filterPairsForSubgroup(ScheduleDataHelper.splitPairs(raw), "2"), 1065, "").breakTime);
    }

    @Test public void theWidgetKeepsTheSameLessonDuringThePauseAndNeverBorrowsAnotherPause() {
        List<String> pairs = ScheduleDataHelper.splitPairs("6 пара 17:00 - 18:35\nлаб. Сети\nАуд.: 12-2 корпус 12\n"
                + "7 пара 18:35 - 20:10\nконс. Сети\n8 пара 20:15 - 21:50\nдифф. зач. Сети");
        for (int now : new int[]{1019, 1020, 1064, 1065, 1069, 1070, 1114}) {
            ScheduleDataHelper.WidgetPair pair = ScheduleDataHelper.widgetPair(pairs, now, "");
            assertEquals(now < 1020 ? "Следующая пара" : "Сейчас идёт", pair.status);
            assertEquals("17:00 - 18:35", pair.time);
            assertEquals("17:45–17:50", pair.breakTime);
            assertEquals("12-2 корпус 12", pair.place);
        }
        for (int now : new int[]{1115, 1160, 1210, 1215, 1310}) {
            assertEquals("", ScheduleDataHelper.widgetPair(pairs, now, "").breakTime);
        }
    }
}
