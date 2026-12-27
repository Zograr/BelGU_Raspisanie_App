package ru.zograr.belguschedule;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Read the existing signed-in journal in an independent view. The student's selected week
 * is never changed. Only one request per week is in flight. No password submission here.
 */
final class GradesScanner {
    enum Result { OK, PARTIAL, SIGN_IN, UNAVAILABLE, NO_WEEKS }

    interface Listener {
        void progress(int read, int total);
        void finished(GradesReport report, int expected, Result result);
    }

    private final Handler timer = new Handler(Looper.getMainLooper());
    private final String semester;
    private final boolean recent;
    private final int olderIndex;
    private final Listener listener;
    private final GradesReport report = new GradesReport();
    private WebView web;
    private List<String> weeks = new ArrayList<>();
    private List<String> calendar = new ArrayList<>();
    private GradesReport known;
    private boolean started;
    private int index;
    private int generation;

    GradesScanner(String semester, boolean recent, int olderIndex, Listener listener) {
        this.semester = semester;
        this.recent = recent;
        this.olderIndex = olderIndex;
        this.listener = listener;
    }

    void reuse(GradesReport saved) {
        known = saved;
    }

    List<String> calendar() {
        return calendar;
    }

    GradesReport collected() {
        return report;
    }

    void start(Context context) {
        if (web != null || started || generation != 0) return;
        try {
            read(new WebView(context.getApplicationContext()));
        } catch (RuntimeException unavailable) {
            finish(Result.UNAVAILABLE);
        }
    }

    /** Takes ownership of this view, including disposal on cancellation. */
    @SuppressLint("SetJavaScriptEnabled")
    void read(WebView view) {
        web = view;
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setBlockNetworkImage(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setSaveEnabled(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new Reader());
        timer.postDelayed(() -> finish(report.weeks.isEmpty() ? Result.UNAVAILABLE : Result.PARTIAL),
                recent ? 45000L : 125000L);
        web.loadUrl(GradeJournal.URL);
    }

    private final class Reader extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return request.isForMainFrame() && !GradeJournal.isTrustedDekanatUrl(request.getUrl().toString());
        }

        @SuppressWarnings("deprecation")
        @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return !GradeJournal.isTrustedDekanatUrl(url);
        }

        @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
            if (web != view) return;
            if (GradeJournal.isDekanatLoginPage(url)) finish(Result.SIGN_IN);
            else if (!GradeJournal.isDekanatJournalPage(url) || started) finish(Result.UNAVAILABLE);
        }

        @Override public void onPageFinished(WebView view, String url) {
            if (web != view || started || !GradeJournal.isDekanatJournalPage(url) || !url.equals(view.getUrl())) return;
            started = true;
            chooseSemester(0);
        }

        @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (web == view && request.isForMainFrame()) finish(Result.UNAVAILABLE);
        }

        @Override public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
            if (web == view) {
                web = null;
                view.destroy();
                finish(Result.UNAVAILABLE);
            }
            return true;
        }
    }

    private void evaluate(String script, ValueCallback<String> reply) {
        if (web == null) return;
        if (!GradeJournal.isDekanatJournalPage(web.getUrl())) {
            finish(Result.SIGN_IN);
            return;
        }
        int version = generation;
        WebView view = web;
        view.evaluateJavascript(script, value -> {
            if (view == web && generation == version && GradeJournal.isDekanatJournalPage(view.getUrl())) {
                reply.onReceiveValue(value);
            }
        });
    }

    private void chooseSemester(int attempt) {
        evaluate(GradeJournal.buildApplyGradesPeriodScript(true, "", semester), value -> {
            if ("true".equals(value)) timer.postDelayed(() -> options(0, ""), 400);
            else if (attempt < 12) timer.postDelayed(() -> chooseSemester(attempt + 1), 450);
            else finish(Result.UNAVAILABLE);
        });
    }

    private void options(int attempt, String previous) {
        evaluate(GradeJournal.buildGetWeekOptionsScript(), value -> {
            JSONArray options = GradeJournal.readGradesJsonArray(value);
            if (options.length() == 0 || !previous.equals(value)) {
                if (attempt < 12) timer.postDelayed(() -> options(attempt + 1, value == null ? "" : value), 300);
                else finish(Result.UNAVAILABLE);
                return;
            }
            List<String> labels = new ArrayList<>();
            for (int i = 0; i < options.length(); i++) {
                JSONObject option = options.optJSONObject(i);
                if (option != null) labels.add(option.optString("text", ""));
            }
            calendar = GradesWeek.available(labels, today());
            if (calendar.isEmpty()) { finish(Result.NO_WEEKS); return; }
            weeks = recent ? GradesWeek.pollWindow(calendar, olderIndex) : GradesArchive.missing(calendar, known);
            listener.progress(0, weeks.size());
            next();
        });
    }

    static int today() {
        return SemesterDates.dayKey(Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow")));
    }

    private void next() {
        if (index >= weeks.size()) {
            finish(report.weeks.size() == weeks.size() ? Result.OK
                    : report.weeks.isEmpty() ? Result.UNAVAILABLE : Result.PARTIAL);
            return;
        }
        selectWeek(weeks.get(index), 0);
    }

    private void selectWeek(String week, int attempt) {
        evaluate(GradeJournal.buildApplyGradesPeriodScript(false, "", week), value -> {
            if ("true".equals(value)) {
                String script = GradeJournal.collect(semester, week);
                timer.postDelayed(() -> collect(week, script, 0, null), 300);
            } else if (attempt == 0) {
                // In some journal layouts the table replaces the week picker.
                evaluate(GradeJournal.buildApplyGradesPeriodScript(true, "", semester),
                        applied -> timer.postDelayed(() -> selectWeek(week, 1), 400));
            } else if (attempt < 5) {
                timer.postDelayed(() -> selectWeek(week, attempt + 1), 400);
            } else advance();
        });
    }

    private void collect(String week, String script, int attempt, String last) {
        evaluate(script, value -> {
            JSONArray rows = GradeJournal.readGradesJsonArray(value);
            boolean valid = GradeJournal.rowsMatchGradesWeek(rows, week);
            if (valid && value.equals(last)) {
                report.put(week, GradeJournal.rows(rows));
                advance();
            } else if (attempt < 7) {
                timer.postDelayed(() -> collect(week, script, attempt + 1, valid ? value : null),
                        valid ? 160 : 425);
            } else {
                // A blank, partial, mismatched or timed-out table is never interpreted as a zero.
                advance();
            }
        });
    }

    private void advance() {
        index++;
        listener.progress(index, weeks.size());
        next();
    }

    private void finish(Result result) {
        if (generation != 0) return;
        cancel();
        listener.finished(report, recent ? weeks.size() : calendar.size(), result);
    }

    void cancel() {
        generation++;
        timer.removeCallbacksAndMessages(null);
        WebView view = web;
        web = null;
        if (view != null) {
            view.stopLoading();
            view.setWebViewClient(null);
            view.destroy();
        }
    }
}
