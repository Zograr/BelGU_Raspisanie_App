package ru.zograr.belguschedule;

import org.junit.Test;
import static org.junit.Assert.*;

public class PegasDeadlineTest {
    @Test public void acceptsOnlyReadOnlyActivityLinks() {
        for (String kind : new String[]{"assign","quiz","workshop","lesson","feedback","choice","forum","data","h5pactivity"}) {
            String url = PegasLinks.ORIGIN + "/mod/" + kind + "/view.php?id=123";
            assertTrue(url, PegasLinks.isTask(url));
            assertEquals(url, PegasLinks.returnPage(url, PegasLinks.COURSES));
        }
        for (String link : new String[]{null, "", "https://example.org/mod/assign/view.php?id=5",
                "https://pegas.bsuedu.ru/mod/assign/view.php?id=5&action=submit",
                "https://pegas.bsuedu.ru/mod/assign/view.php?id=5#form",
                "https://pegas.bsuedu.ru/mod/quiz/attempt.php?id=5",
                "https://pegas.bsuedu.ru/mod/assign/view.php?id=0",
                "https://pegas.bsuedu.ru/login/logout.php?id=41"}) assertFalse(PegasLinks.isTask(link));
    }
}
