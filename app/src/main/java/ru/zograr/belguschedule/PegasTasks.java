package ru.zograr.belguschedule;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** One signed-in, read-only timeline request. No WebView bridge, credentials or disk cache. */
final class PegasTasks extends StudySheet {
    private final PegasActivity activity;
    private final WebView web;
    private final PegasPage page;
    private final String originPage;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final ImageButton refresh;
    private final TextView message;
    private final LinearLayout list;
    private int request;
    private boolean loading;

    PegasTasks(PegasActivity activity, ScheduleTheme colors, WebView web, PegasPage page) {
        super(activity, colors, "Задания");
        this.activity = activity;
        this.web = web;
        this.page = page;
        originPage = web.getUrl();
        refresh = icon(R.drawable.ic_refresh, "Обновить задания", this::reload);
        header.addView(refresh, 1, square());
        message = note("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(message, gap(6));
        list = column();
        body.addView(list, gap(2));
        body.addView(action("Календарь Пегаса", false, () -> open(PegasLinks.CALENDAR)), gap(12));
    }

    private void open(String link) {
        dismiss();
        activity.openTask(link);
    }

    @Override protected void onStart() {
        super.onStart();
        timer.post(this::reload);
    }

    @Override protected void onStop() {
        timer.removeCallbacksAndMessages(null);
        loading = false;
        super.onStop();
    }

    private boolean valid(int id) {
        return request == id && loading && isShowing() && !host.isDestroyed()
                && !host.isFinishing() && originPage.equals(web.getUrl());
    }

    private void reload() {
        if (loading || !isShowing() || !PegasLinks.isSite(originPage) || !originPage.equals(web.getUrl())) return;
        loading = true;
        int id = ++request;
        refresh.setEnabled(false);
        UiIcons.loading(refresh, true);
        message.setText("Проверяю сроки в Пегасе…");
        timer.postDelayed(() -> complete(id, null), 12000);
        web.evaluateJavascript(page.requestDeadlines(id), started -> {
            if (!valid(id)) return;
            if ("true".equals(started)) poll(id, 120);
            else complete(id, null);
        });
    }

    private void poll(int id, int delay) {
        timer.postDelayed(() -> {
            if (!valid(id)) return;
            web.evaluateJavascript(PegasPage.readDeadlines(id), result -> {
                if (!valid(id)) return;
                if ("false".equals(result)) {
                    poll(id, Math.min(800, delay * 2));
                    return;
                }
                try {
                    complete(id, result == null ? null : new JSONArray(result));
                } catch (JSONException invalid) {
                    complete(id, null);
                }
            });
        }, delay);
    }

    private void complete(int id, JSONArray tasks) {
        if (!valid(id)) return;
        timer.removeCallbacksAndMessages(null);
        loading = false;
        refresh.setEnabled(true);
        UiIcons.loading(refresh, false);
        if (tasks == null) {
            message.setText(list.getChildCount() == 0
                    ? "Пегас не вернул список. Повтори попытку или открой календарь сайта."
                    : "Не удалось обновить. Остался предыдущий список.");
            return;
        }
        list.removeAllViews();
        SimpleDateFormat format = new SimpleDateFormat("EEE, d MMMM · HH:mm", new Locale("ru"));
        format.setTimeZone(TimeZone.getTimeZone("Europe/Moscow"));
        long now = System.currentTimeMillis() / 1000;
        for (int i = 0; i < Math.min(tasks.length(), 100); i++) {
            JSONObject task = tasks.optJSONObject(i);
            if (task == null) continue;
            long time = task.optLong("time", 0);
            String name = task.optString("name", "").trim();
            if (time < now || time > now + 30L * 86400 || name.isEmpty()) continue;
            String course = task.optString("course", "");
            String link = task.optString("url", "");
            LinearLayout row = card(time - now < 86400);
            row.addView(text("До " + format.format(new Date(time * 1000)), 14, colors.accentText, true));
            TextView title = text(name, 16, colors.text, true);
            row.addView(title, gap(4));
            if (!course.isEmpty()) row.addView(note(course), gap(3));
            if (PegasLinks.isTask(link)) {
                UiIcons.end(title, R.drawable.ic_chevron_right, 18);
                row.setFocusable(true);
                row.setOnClickListener(v -> open(link));
                UiIcons.press(row);
            }
            list.addView(row, gap(8));
        }
        message.setText(list.getChildCount() == 0
                ? "В календаре нет заданий со сроком сдачи в ближайшие 30 дней."
                : "Сроки на ближайшие 30 дней · Москва");
    }
}
