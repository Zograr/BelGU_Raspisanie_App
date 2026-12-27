package ru.zograr.belguschedule;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.webkit.WebMessage;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Website presentation and the narrow, user-initiated handoff to the official login form. */
final class PegasPage {
    private final String css;
    private final String layout;
    final String prepareLogin;
    private final String deadlines;

    PegasPage(Context context, ScheduleTheme palette) throws IOException {
        prepareLogin = asset(context, "pegas_login.js");
        deadlines = asset(context, "pegas_deadlines.js");
        layout = "var layout=document.getElementById('belgu-app-layout');"
                + "if(!layout){layout=document.createElement('style');layout.id='belgu-app-layout';"
                + "layout.textContent=" + JSONObject.quote(asset(context, "pegas_layout.css")) + ";"
                + "document.head.appendChild(layout);"
                + asset(context, "pegas_layout.js") + "}";
        css = ":root{"
                + "--app-scheme:" + (palette.isDark() ? "dark" : "light") + ";"
                + "--app-icon-filter:" + (palette.isDark() ? "invert(1)" : "none") + ";"
                + "--app-bg:" + hex(palette.background) + ";"
                + "--app-panel:" + hex(palette.surface) + ";"
                + "--app-text:" + hex(palette.text) + ";"
                + "--app-muted:" + hex(palette.muted) + ";"
                + "--app-border:" + hex(palette.border) + ";"
                + "--app-primary:" + hex(palette.primary) + ";"
                + "--app-link:" + hex(palette.accentText) + ";"
                + "--app-soft:" + hex(palette.accentSurface) + ";}\n"
                + asset(context, "pegas.css");
    }

    String requestDeadlines(int id) {
        return "(function(){if(location.origin!=='" + PegasLinks.ORIGIN + "'||!document.body"
                + "||document.body.classList.contains('notloggedin')||document.body.classList.contains('guestuser'))return false;"
                + deadlines
                + "var task={id:" + id + "};document.__belguTasks=task;"
                + "belguReadDeadlines(Math.floor(Date.now()/1000),function(items){"
                + "if(document.__belguTasks===task)task.result=items;});return true;})()";
    }

    static String readDeadlines(int id) {
        return "(function(){if(location.origin!=='" + PegasLinks.ORIGIN + "')return null;"
                + "var t=document.__belguTasks;if(!t||t.id!==" + id + ")return null;"
                + "if(t.result===undefined)return false;delete document.__belguTasks;return t.result;})()";
    }

    private static String asset(Context context, String file) throws IOException {
        StringBuilder text = new StringBuilder();
        try (BufferedReader input = new BufferedReader(new InputStreamReader(
                context.getAssets().open(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) text.append(line).append('\n');
        }
        return text.toString();
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", Color.red(color), Color.green(color), Color.blue(color));
    }

    String decorate(boolean themed) {
        return "(function(){if(location.origin!=='" + PegasLinks.ORIGIN + "'||!document.head)return;"
                + layout
                + "var s=document.getElementById('belgu-app-palette');"
                + (themed ? "if(!s){s=document.createElement('style');s.id='belgu-app-palette';"
                        + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);}"
                        : "if(s)s.remove();")
                + "return true;})()";
    }

    // Keep Moodle's own drawer behaviour, focus handling and close buttons.
    // Only the two floating openers move to the native menu.
    static final String CLOSE_DRAWER = "location.origin==='" + PegasLinks.ORIGIN
            + "'&&!document.dispatchEvent(new Event('belgu-pegas-back',{cancelable:true}))";

    static String drawers(int toggle) {
        return "(function(){if(location.origin!=='" + PegasLinks.ORIGIN + "')return 0;"
                + "var left=document.querySelector('.drawer-left-toggle button[data-action=toggle],"
                + "button[data-action=toggle][data-target$=\"-courseindex\"]');"
                + "var right=document.querySelector('.drawer-right-toggle button[data-action=toggle],"
                + "button[data-action=toggle][data-target$=\"-blocks\"]');"
                + (toggle == 1 ? "if(left)left.click();" : toggle == 2 ? "if(right)right.click();" : "")
                + "return (left?1:0)+(right?2:0);})()";
    }

    // Only classification crosses back to Android, never form values, page text or session data.
    static final String STATE = "(function(){"
            + "if(location.origin!=='" + PegasLinks.ORIGIN + "'||!document.body)return 'unknown';"
            + "var b=document.body;"
            + "if(location.pathname==='/login/index.php'&&document.querySelector('form#login input#password'))"
            + "return document.querySelector('#loginerrormessage,.loginerrors,.loginform .alert-danger')?'rejected':'login';"
            + "if(!b.classList.contains('notloggedin')&&!b.classList.contains('guestuser')&&"
            + "(document.querySelector('a[href*=\"/login/logout.php\"]')||"
            + "document.querySelector('.usermenu #user-menu-toggle, .usermenu .userpicture, [data-region=\"user-menu\"]')))"
            + "return 'signed';return 'page';})()";

    static void sendToOfficialForm(WebView web, PegasAccountStore.Account account) {
        if (!PegasLinks.isLogin(web.getUrl())) throw new IllegalStateException("Sign-in page changed");
        // Avoid interpolating either field into executable JavaScript, the URL or Android intents.
        String message = "belgu-pegas-login:" + new JSONArray().put(account.username).put(account.password);
        web.postWebMessage(new WebMessage(message), Uri.parse(PegasLinks.ORIGIN));
    }
}
