package ru.zograr.belguschedule;

import org.junit.Test;

import static org.junit.Assert.*;

public class PegasLinksTest {
    @Test public void onlyOfficialHttpsPagesStayInTheCourseView() {
        assertTrue(PegasLinks.isSite(PegasLinks.COURSES));
        assertTrue(PegasLinks.isSite("https://pegas.bsuedu.ru:443/mod/assign/view.php?id=312"));
        assertTrue(PegasLinks.isSite("https://pegas.bsuedu.ru/course/search.php?search=Сети"));
        for (String url : new String[]{null, "", "/login/index.php", "about:blank",
                "https://pegas.bsuedu.ru.example.org/login/index.php", "http://pegas.bsuedu.ru/",
                "https://pegas.bsuedu.ru:8443/", "https://pegas.bsuedu.ru@example.org/",
                "https://test@pegas.bsuedu.ru/", "https://bsuedu.ru/", "file:///data/example",
                "https://pegas.bsuedu.ru\\@example.org/", "javascript:void(0)"}) {
            assertFalse(url, PegasLinks.isSite(url));
            assertFalse(url, PegasLinks.isLogin(url));
        }
    }

    @Test public void onlyTheLoginFormCanReceiveTheSignInAction() {
        assertTrue(PegasLinks.isLogin(PegasLinks.LOGIN));
        assertTrue(PegasLinks.isLogin(PegasLinks.LOGIN + "?lang=ru"));
        assertFalse(PegasLinks.isLogin(PegasLinks.RECOVERY));
        assertFalse(PegasLinks.isLogin(PegasLinks.LOGIN + "/extra"));
        assertFalse(PegasLinks.isLogin(PegasLinks.ORIGIN + "/course/view.php?next=/login/index.php"));
        assertFalse(PegasLinks.isLogin(PegasLinks.ORIGIN + "/login/%69ndex.php"));
    }

    @Test public void backAndRetryUseTheCurrentReadOnlyPage() {
        String old = PegasLinks.COURSE + "312";
        String material = PegasLinks.ORIGIN + "/mod/page/view.php?id=928";
        assertEquals(material, PegasLinks.returnPage(material, old));
        assertEquals(PegasLinks.COURSES, PegasLinks.returnPage(PegasLinks.COURSES, old));
        assertEquals(PegasLinks.SEARCH, PegasLinks.returnPage(PegasLinks.SEARCH, old));
        assertEquals(old, PegasLinks.returnPage(PegasLinks.LOGIN, old));
        assertEquals(old, PegasLinks.returnPage(PegasLinks.ORIGIN + "/mod/quiz/attempt.php?id=4", old));
        assertEquals(old, PegasLinks.returnPage(material + "&other=1", old));
        assertEquals(old, PegasLinks.returnPage("https://example.org/mod/page/view.php?id=1", old));
        assertEquals(PegasLinks.COURSES, PegasLinks.returnPage(null, "https://example.org/"));
    }

    @Test public void courseAndSearchAreTheOnlySupportedStartingDestinations() {
        assertEquals(PegasLinks.COURSES, PegasLinks.start(null));
        assertEquals(PegasLinks.COURSES, PegasLinks.start("https://example.org"));
        assertEquals(PegasLinks.COURSES, PegasLinks.start(PegasLinks.ORIGIN + "/login/logout.php"));
        assertEquals(PegasLinks.COURSES, PegasLinks.start(PegasLinks.COURSE + "1&redirect=other"));
        assertEquals(PegasLinks.COURSE + "15702", PegasLinks.start(PegasLinks.COURSE + "15702"));
        String query = PegasLinks.SEARCH + "?search=C%2B%2B%20%26%20Java";
        assertEquals(query, PegasLinks.start(query));
        assertEquals(PegasLinks.COURSES, PegasLinks.start(query + "&other=1"));
    }
}
