package ru.zograr.belguschedule;

import java.net.URI;
import java.net.URISyntaxException;

/** Navigation rules shared by the course, search and sign-in screens. */
final class PegasLinks {
    static final String ORIGIN = "https://pegas.bsuedu.ru";
    static final String COURSES = ORIGIN + "/my/courses.php";
    static final String CALENDAR = ORIGIN + "/calendar/view.php?view=upcoming";
    static final String LOGIN = ORIGIN + "/login/index.php";
    static final String RECOVERY = ORIGIN + "/login/forgot_password.php";
    static final String SEARCH = ORIGIN + "/course/search.php";
    static final String COURSE = ORIGIN + "/course/view.php?id=";

    private PegasLinks() {}

    static URI https(String url) {
        if (url == null || url.indexOf('\\') >= 0) return null;
        try {
            URI uri = new URI(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443) ? uri : null;
        } catch (URISyntaxException invalid) {
            return null;
        }
    }

    static boolean isSite(String url) {
        URI uri = https(url);
        return uri != null && ("pegas.bsuedu.ru".equalsIgnoreCase(uri.getRawAuthority())
                || "pegas.bsuedu.ru:443".equalsIgnoreCase(uri.getRawAuthority()));
    }

    static boolean isLogin(String url) {
        return isSite(url) && "/login/index.php".equals(URI.create(url).getRawPath());
    }

    static String start(String url) {
        if (isSite(url)) {
            if (url.startsWith(COURSE) && url.substring(COURSE.length()).matches("[0-9]{1,10}")) return url;
            if (url.equals(SEARCH) || (url.startsWith(SEARCH + "?search=")
                    && url.length() <= 4096 && url.indexOf('&') < 0 && url.indexOf('#') < 0)) return url;
        }
        return COURSES;
    }

    static boolean isTask(String url) {
        return isSite(url) && url.matches("https://pegas\\.bsuedu\\.ru/mod/(?:assign|quiz|workshop|lesson|choice|feedback|forum|data|h5pactivity|scorm)/view\\.php\\?id=[1-9][0-9]{0,9}");
    }

    // Retry an identifiable view, never an action, login redirect, submitted form or quiz attempt.
    static String returnPage(String url, String fallback) {
        if (isSite(url) && (url.equals(start(url)) || CALENDAR.equals(url) || isTask(url)
                || url.matches("https://pegas\\.bsuedu\\.ru/mod/(?:page|book|folder|resource|assign|forum|quiz)/view\\.php\\?id=[0-9]{1,10}"))) {
            return url;
        }
        return start(fallback);
    }
}
