package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class DekanatLoginTest {
    @Test public void clickingLoginAndSubmittingAreInsufficientForSaving() {
        DekanatLogin attempt = new DekanatLogin("sample", "test", true);
        assertThrows(IOException.class, attempt::encodeForStorage);
        attempt.submitted();
        assertThrows(IOException.class, attempt::encodeForStorage);
    }

    @Test public void aJournalOpenedByAnExistingCookieCannotConfirmTypedCredentials() {
        DekanatLogin attempt = new DekanatLogin("other", "test", true);
        assertFalse(attempt.confirmJournal());
        assertThrows(IOException.class, attempt::encodeForStorage);
        attempt.submitted();
        assertThrows(IOException.class, attempt::encodeForStorage);
    }

    @Test public void successfulLoginWithoutConsentIsNeverSaved() {
        DekanatLogin attempt = new DekanatLogin("sample", "test", false);
        attempt.submitted();
        assertTrue(attempt.confirmJournal());
        assertThrows(IOException.class, attempt::encodeForStorage);
    }

    @Test public void bothFieldsSurviveTheNewStorageFormatWithoutTrimmingThePassword() throws IOException {
        DekanatLogin attempt = new DekanatLogin(" образец ", " тест.\t😀 ", true);
        attempt.submitted();
        assertTrue(attempt.confirmJournal());
        DekanatLogin restored = DekanatLogin.decode(attempt.encodeForStorage(), null);
        assertEquals("образец", restored.login);
        assertEquals(" тест.\t😀 ", restored.password);
        assertThrows(IOException.class, restored::encodeForStorage);
    }

    @Test public void theLegacyFormatUsesTheSeparateLoginAndUtf8Password() throws IOException {
        DekanatLogin restored = DekanatLogin.decode(" тест ".getBytes(StandardCharsets.UTF_8), "sample");
        assertEquals("sample", restored.login);
        assertEquals(" тест ", restored.password);
        assertThrows(IOException.class, restored::encodeForStorage);
    }

    @Test public void incompleteFieldsAndDamagedRecordsAreRejected() throws IOException {
        DekanatLogin incomplete = new DekanatLogin("  ", "test", true);
        incomplete.submitted();
        assertFalse(incomplete.confirmJournal());
        assertThrows(IOException.class, () -> DekanatLogin.decode(new byte[]{1, 2}, null));
        assertThrows(IOException.class, () -> DekanatLogin.decode(new byte[0], "sample"));
        DekanatLogin attempt = new DekanatLogin("sample", "test", true);
        attempt.submitted();
        assertTrue(attempt.confirmJournal());
        byte[] valid = attempt.encodeForStorage();
        assertThrows(IOException.class, () -> DekanatLogin.decode(Arrays.copyOf(valid, valid.length + 1), null));
    }

    @Test public void automaticResumeRequiresConsentAndAFreshSession() {
        long start = 123456L;
        assertTrue(DekanatLogin.canResume(true, start, start + DekanatLogin.SESSION_MAX_MS - 1));
        assertFalse(DekanatLogin.canResume(false, start, start));
        assertFalse(DekanatLogin.canResume(true, start, start + DekanatLogin.SESSION_MAX_MS));
        assertFalse(DekanatLogin.canResume(true, start, start - 1));
        assertFalse(DekanatLogin.canResume(true, 0, 0));
    }

    @Test public void oldRowsAndMixedResponsesCannotBeDisplayedAsTheSelectedWeek() {
        String selection = "28.12.26 — 3/1/27";
        assertTrue(GradesWeek.matches(selection, Arrays.asList("28.12.2026", "01.01.27", "3/1/2027"), false));
        assertFalse(GradesWeek.matches(selection, Arrays.asList("28.12.2026", "04.01.2027"), true));
        assertFalse(GradesWeek.matches(selection, Collections.singletonList("27.12.2026"), true));
        assertFalse(GradesWeek.matches(selection, Collections.singletonList(""), true));
    }

    @Test public void aMalformedDateCannotMasqueradeAsAValidRow() {
        String week = "26.02.2026 - 04.03.2026";
        assertFalse(GradesWeek.matches(week, Collections.singletonList("29.02.2026"), true));
        assertFalse(GradesWeek.matches(week, Collections.singletonList("27.02.2026 ошибочный ответ"), true));
        assertFalse(GradesWeek.matches("", Collections.singletonList("27.02.2026"), true));
        assertFalse(GradesWeek.matches("Неделя 4", Collections.emptyList(), true));
    }

    @Test public void aNumberedWeekWaitsForTheTableRatherThanTheDropdown() {
        assertFalse(GradesWeek.matches("Неделя 4", Collections.singletonList("20.02.2026"), false));
        assertTrue(GradesWeek.matches("Неделя 4", Collections.singletonList("27.02.2026"), true));
        assertTrue(GradesWeek.matches("Неделя 4", Collections.singletonList(""), true));
    }

    @Test public void reloadingAnOpenJournalPreservesTheConfirmedSession() {
        DekanatSession session = new DekanatSession();
        long[] time = {0};
        session.journalOpened(session.revision(), true, () -> time[0] = 100);
        session.journalOpened(session.revision(), false, () -> time[0] = 200);
        assertEquals(100, time[0]);
        assertTrue(DekanatLogin.canResume(true, time[0], 300));
    }

    @Test public void cancellingAnotherLoginCannotResumeItsCookieUnderAnEarlierConsent() {
        DekanatSession session = new DekanatSession();
        long[] time = {100};
        long oldSave = session.revision();
        session.end(() -> time[0] = 0);
        session.journalOpened(oldSave, true, () -> time[0] = 200);
        session.journalOpened(session.revision(), false, () -> time[0] = 300);
        assertFalse(DekanatLogin.canResume(true, time[0], 400));
        session.journalOpened(session.revision(), true, () -> time[0] = 500);
        assertTrue(DekanatLogin.canResume(true, time[0], 600));
    }

    @Test public void aFailedRefreshCannotRestoreThePriorResultWhenReopeningThePanel() {
        GradesCollection<String> table = new GradesCollection<>();
        int first = table.begin();
        assertTrue(table.publish(first, "Первая таблица"));
        table.cancel();
        assertEquals("Первая таблица", table.last());
        int retry = table.begin();
        assertNull(table.last());
        table.cancel();
        assertFalse(table.publish(retry, "Запоздалый ответ"));
        assertFalse(table.publish(first, "Предыдущая неделя"));
        assertNull(table.last());
        assertTrue(table.publish(table.begin(), "Свежие оценки"));
        assertEquals("Свежие оценки", table.last());
    }

    @Test public void lessonNumberAndThemeAreNeverTreatedAsFailingMarks() {
        assertEquals("", GradesMark.fromColumns("2 | Физика | лек. | Практика 2", "Физика"));
        assertEquals("", GradesMark.fromColumns("2 | Физика | Н | Задача 2", "Химия"));
        assertEquals("2", GradesMark.fromColumns("1 | Физика | 2 | Практика 3", "Физика"));
        assertFalse(GradesMark.problem("12"));
        assertTrue(GradesMark.problem("2, 4"));
    }

    @Test public void aClosedAbsenceIsNotCountedAsAnOutstandingProblem() {
        String closed = GradesMark.fromColumns("1 | Физика | НН, 4 | Тема 2", "Физика");
        assertEquals("НН, 4", closed);
        assertFalse(GradesMark.problem(closed));
        assertFalse(GradesMark.problem("Н, (зач.)"));
        assertTrue(GradesMark.problem("Н, НН, 4"));
        assertTrue(GradesMark.problem("НН, 2"));
        assertTrue(GradesMark.problem("НН, незач."));
    }
}
