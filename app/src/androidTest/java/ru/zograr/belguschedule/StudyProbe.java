package ru.zograr.belguschedule;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Instrumented WebView checks with no server requests, accounts or stored journal data. */
public final class StudyProbe extends Instrumentation {
    private static final String JOURNAL =
            "<!doctype html><meta charset=utf-8>"
            + "<select id=language><option>1</option></select>"
            + "<select id=semester><option>Выберите семестр</option><option>3</option></select>"
            + "<select id=week><option>Выберите неделю</option></select><table></table>"
            + "<script>var weeks=document.getElementById('week'), table=document.querySelector('table');"
            + "document.getElementById('semester').onchange=function(){setTimeout(function(){"
            + "weeks.disabled=false;weeks.innerHTML='<option>Выберите неделю</option><option>16.09.2024 - 22.09.2024</option>"
            + "<option>09.09.2024 - 15.09.2024</option><option>02.09.2024 - 08.09.2024</option>"
            + "<option>03.01.2095 - 09.01.2095</option>';},120);};"
            + "weeks.onchange=function(){var i=weeks.selectedIndex;setTimeout(function(){"
            + "var d=['','16','09','02'][i],m=['','5','Н, 4','3'][i];"
            + "if(i===2 && window.stale)return;"
            + "if(!window.stale)weeks.disabled=true;"
            + "table.innerHTML='<tr><th>Понедельник '+d+'.09.2024</th></tr>"
            + "<tr><td>1</td><td>Базы данных</td><td>лаб.</td><td>'+m+'</td><td>Запросы</td></tr>';"
            + "}, i===2?690:70);};</script>";

    @Override public void onCreate(Bundle args) {
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            scan(false);
            scan(true);
            cancel();
            deadlines();
            result.putString("stream", "PASS: semesters, delayed table, stale table, cancellation, deadlines");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("stream", android.util.Log.getStackTraceString(failure));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private static void require(boolean valid, String explanation) {
        if (!valid) throw new AssertionError(explanation);
    }

    private WebView journal(boolean stale) {
        WebView browser = new WebView(getTargetContext()) {
            @Override public void loadUrl(String url) {
                require(GradeJournal.URL.equals(url), "Unexpected navigation");
                loadDataWithBaseURL(url, JOURNAL + (stale ? "<script>window.stale=true;</script>" : ""),
                        "text/html", "UTF-8", url);
            }
        };
        browser.getSettings().setBlockNetworkLoads(true);
        return browser;
    }

    private void scan(boolean stale) throws Exception {
        ArrayBlockingQueue<GradesReport> result = new ArrayBlockingQueue<>(1);
        GradesScanner scanner = new GradesScanner("3", false, 0, new GradesScanner.Listener() {
            @Override public void progress(int read, int total) {}
            @Override public void finished(GradesReport report, int expected, GradesScanner.Result state) {
                if (expected == 3 && state == (stale ? GradesScanner.Result.PARTIAL : GradesScanner.Result.OK)) {
                    result.add(report);
                } else result.add(new GradesReport());
            }
        });
        runOnMainSync(() -> scanner.read(journal(stale)));
        GradesReport report = result.poll(25, TimeUnit.SECONDS);
        if (report == null) runOnMainSync(scanner::cancel);
        require(report != null, "Journal timeout");
        GradesReport.Stats all = report.stats("");
        require(all.count == (stale ? 2 : 3) && all.average() == 4, "Wrong weeks or marks: " + all.count);
        require(all.missed == (stale ? 0 : 1), "Wrong attendance");
        require(all.points.get(0).mean == 3 && all.points.get(all.count - 1).mean == 5, "Week order");
    }

    private void cancel() throws Exception {
        AtomicBoolean callback = new AtomicBoolean();
        GradesScanner reader = new GradesScanner("3", true, 0, new GradesScanner.Listener() {
            @Override public void progress(int read, int total) { callback.set(true); }
            @Override public void finished(GradesReport report, int expected, GradesScanner.Result state) {
                callback.set(true);
            }
        });
        runOnMainSync(() -> {
            reader.read(journal(false));
            reader.cancel();
        });
        Thread.sleep(950);
        require(!callback.get(), "Cancelled reader returned a result");
    }

    private String evaluate(WebView browser, String script) throws Exception {
        ArrayBlockingQueue<String> pending = new ArrayBlockingQueue<>(1);
        runOnMainSync(() -> browser.evaluateJavascript(script, value -> pending.add(value == null ? "null" : value)));
        String value = pending.poll(8, TimeUnit.SECONDS);
        require(value != null, "Missing script result");
        return value;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void deadlines() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        String html = "<!doctype html><body><script>window.require=function(deps,ok){ok({call:function(args){"
                + "if(args[0].methodname!=='core_calendar_get_action_events_by_timesort')throw 'method';"
                + "return [Promise.resolve({events:[{name:'Quiz',modulename:'quiz',eventtype:'close',"
                + "url:'/mod/quiz/view.php?id=17',timesort:Math.floor(Date.now()/1000)+3600}]})];}});};</script>";
        WebView[] views = new WebView[1];
        runOnMainSync(() -> {
            WebView web = views[0] = new WebView(getTargetContext());
            web.getSettings().setBlockNetworkLoads(true);
            web.getSettings().setJavaScriptEnabled(true);
            web.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) { ready.countDown(); }
            });
            web.loadDataWithBaseURL(PegasLinks.COURSES, html, "text/html", "UTF-8", PegasLinks.COURSES);
        });
        WebView web = views[0];
        try {
            require(ready.await(10, TimeUnit.SECONDS), "Calendar timeout");
            PegasPage page = new PegasPage(getTargetContext(), ScheduleTheme.find("amoled_blue"));
            require("true".equals(evaluate(web, page.requestDeadlines(1))), "No request");
            String value = evaluate(web, PegasPage.readDeadlines(1));
            JSONArray tasks = new JSONArray(value);
            require(tasks.length() == 1 && tasks.getJSONObject(0).getString("url")
                    .equals(PegasLinks.ORIGIN + "/mod/quiz/view.php?id=17"), "Wrong task");
            require("null".equals(evaluate(web, PegasPage.readDeadlines(1))), "Replayed task");
            evaluate(web, "document.body.className='notloggedin'");
            require("false".equals(evaluate(web, page.requestDeadlines(2))), "Guest access");
        } finally {
            runOnMainSync(web::destroy);
        }
    }
}
