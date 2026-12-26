package ru.zograr.belguschedule;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One short-lived fallback for the public current-week page. No login or saved state. */
final class GroupSchedulePage extends WebViewClient {
    interface Success {
        void receive(String text, SubjectSchedule.WeekCourses courses);
    }

    private final String group, week;
    private final Success success;
    private final Runnable failure;
    private final Handler callbacks = new Handler(Looper.getMainLooper());
    private WebView web;
    private int attempts;

    GroupSchedulePage(Context context, String group, String week, Success success, Runnable failure) {
        this.group = group;
        this.week = week;
        this.success = success;
        this.failure = failure;
        web = new WebView(context);
    }

    @SuppressLint("SetJavaScriptEnabled")
    void open() {
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setLoadsImagesAutomatically(false);
        web.getSettings().setBlockNetworkImage(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(this);
        web.loadUrl(ScheduleDataHelper.SCHEDULE_BASE_URL + group);
    }

    void close() {
        callbacks.removeCallbacksAndMessages(null);
        WebView view = web;
        web = null;
        if (view == null) return;
        view.stopLoading();
        view.setWebViewClient(null);
        view.destroy();
    }

    private boolean matches(Uri uri) {
        return uri != null && uri.isHierarchical() && "https".equalsIgnoreCase(uri.getScheme())
                && "bsuedu.ru".equalsIgnoreCase(uri.getEncodedAuthority())
                && ("/bsu/education/schedule/groups/index.php".equals(uri.getPath())
                    || "/bsu/education/schedule/groups/".equals(uri.getPath()))
                && group.equals(uri.getQueryParameter("group"));
    }

    @Override public void onPageFinished(WebView view, String url) {
        if (view != web || attempts > 0) return;
        if (url == null || !matches(Uri.parse(url))) {
            failure.run();
            return;
        }
        poll();
    }

    @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (view == web && request.isForMainFrame()) failure.run();
    }

    @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
        if (view == web) {
            web = null;
            view.destroy();
            failure.run();
        }
        return true;
    }

    private void poll() {
        if (++attempts > 5) {
            failure.run();
            return;
        }
        callbacks.postDelayed(() -> {
            if (web != null) web.evaluateJavascript(extractScript(), this::read);
        }, attempts == 1 ? 300L : 1100L);
    }

    private void read(String data) {
        if (web == null) return;
        try {
            JSONObject result = new JSONObject(data == null ? "" : data);
            boolean empty = result.optBoolean("empty");
            String title = result.optString("title").replace('\u00a0', ' ').trim().replaceAll("\\s+", " ");
            if (!matches(Uri.parse(result.optString("url"))) || !week.equals(result.optString("week"))
                    || !("Группа " + group).equalsIgnoreCase(title) || !(empty || result.optBoolean("ok"))) {
                poll();
                return;
            }
            String text = empty ? ScheduleDataHelper.weekDate(week, 0) + " Понедельник\nНет занятий"
                    : ScheduleDataHelper.cleanupSection(result.optString("text"));
            if (!ScheduleDataHelper.matchesWeek(text, week) || (!empty && ScheduleDataHelper.splitPairs(text).isEmpty())) {
                poll();
                return;
            }
            SubjectSchedule.WeekCourses courses = new SubjectSchedule.WeekCourses(group, week);
            JSONArray links = result.optJSONArray("courses");
            for (int i = 0; links != null && i < links.length(); i++) {
                JSONArray item = links.optJSONArray(i);
                if (item == null) continue;
                String href = item.optString(1);
                if (href.startsWith(ScheduleDataHelper.COURSE_ADDRESS)) {
                    courses.add(item.optString(0), href.substring(ScheduleDataHelper.COURSE_ADDRESS.length()));
                }
            }
            success.receive(text, courses);
        } catch (JSONException ignored) {
            poll();
        }
    }

    private static String extractScript() {
        return "(function(){"
                + "var table=document.querySelector('#schedule #shedule');"
                + "var text=table?(table.innerText||'').trim():'';"
                + "var week=document.getElementById('week');"
                + "var values={url:location.href,text:text,week:week?week.getAttribute('name'):'',ok:/\\d{2}\\.\\d{2}\\.\\d{4}/.test(text)"
                + "&&/\\d\\s*пара/i.test(text),empty:false};"
                + "values.courses=table?Array.from(table.querySelectorAll('td#lesson a[href]'),"
                + "function(a){return [a.textContent,a.href];}):[];"
                + "var box=document.getElementById('schedule');"
                + "values.empty=!!box&&!!table&&!values.ok&&Array.from(box.querySelectorAll('b,strong'))"
                + ".some(function(el){return (el.textContent||'').trim().toLowerCase()==='нет занятий';});"
                + "values.title=(box&&box.querySelector('#h2')||{}).textContent||'';"
                + "return values;})()";
    }
}
