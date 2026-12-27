package ru.zograr.belguschedule;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

final class SessionSheet extends StudySheet {
    private static final Locale RU = new Locale("ru");
    private final String group, subgroup;
    private final SharedPreferences progress;
    private final ExecutorService worker;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final TextView period, dates, status;
    private final ImageButton refresh, previous, next;
    private final LinearLayout list;
    private final List<CheckBox> checks = new ArrayList<>();
    private static final TimeZone MOSCOW = TimeZone.getTimeZone("Europe/Moscow");
    private final Map<SubjectSchedule.Lesson, TextView> clocks = new IdentityHashMap<>();
    private final Runnable tick = this::refreshClocks;
    private Future<?> request;
    private int revision;
    private String progressKey;
    private Set<String> done;
    private ExamPlan plan;
    private SemesterDates term;
    private TextView total;
    private ProgressBar bar;
    private int restoreScroll;
    String anchor;

    SessionSheet(Activity host, ScheduleTheme colors, ExecutorService worker, String group,
                 String subgroup, String anchor, int scrollPosition) {
        super(host, colors, "Сессия");
        this.worker = worker;
        this.group = group;
        this.subgroup = subgroup;
        this.anchor = anchor;
        restoreScroll = scrollPosition;
        progress = host.getSharedPreferences("exam_progress", Context.MODE_PRIVATE);
        refresh = icon(R.drawable.ic_refresh, "Обновить сессию", () -> load(true));
        header.addView(refresh, 1, square());
        body.addView(note("Группа " + group + "  ·  " + (ScheduleDataHelper.SUBGROUP_ALL.equals(subgroup)
                ? "Все подгруппы" : subgroup + "-я подгруппа")), gap(4));
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        previous = icon(R.drawable.ic_chevron_left, "Предыдущий семестр", () -> step(-1));
        next = icon(R.drawable.ic_chevron_right, "Следующий семестр", () -> step(1));
        row.addView(previous, square());
        period = text("Семестр", 16, colors.accentText, true);
        period.setGravity(Gravity.CENTER);
        row.addView(period, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(next, square());
        body.addView(row, gap(5));
        dates = note("");
        dates.setGravity(Gravity.CENTER);
        body.addView(dates, gap(0));
        list = column();
        body.addView(list, gap(2));
        status = note("");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status, gap(10));
    }

    @Override protected void onStart() {
        super.onStart();
        load(false);
        refreshClocks();
    }

    @Override protected void onStop() {
        revision++;
        if (request != null) request.cancel(true);
        main.removeCallbacksAndMessages(null);
        super.onStop();
    }

    void pauseClock() {
        main.removeCallbacks(tick);
    }

    void refreshClocks() {
        pauseClock();
        Calendar now = Calendar.getInstance(MOSCOW);
        if (plan != null) {
            for (SubjectSchedule.Lesson event : plan.events) {
                TextView label = clocks.get(event);
                if (ExamPlan.past(event, now) == (label != null)) {
                    // An event has crossed the section boundary, or the system clock changed.
                    restoreScroll = scroll.getScrollY();
                    drawEvents(now);
                    break;
                }
                if (label == null) continue;
                String value = ExamPlan.countdown(event, now);
                if (!value.contentEquals(label.getText())) label.setText(value);
            }
        }
        main.postDelayed(tick, 60000 - System.currentTimeMillis() % 60000 + 50);
    }

    private void step(int direction) {
        if (term == null) return;
        anchor = ExamPlan.step(term, direction);
        restoreScroll = 0;
        scroll.scrollTo(0, 0);
        load(false);
    }

    private void loading(boolean busy) {
        refresh.setEnabled(!busy);
        UiIcons.loading(refresh, busy);
    }

    private boolean active(int version) {
        return version == revision && isShowing() && !host.isDestroyed() && !host.isFinishing();
    }

    private void load(boolean force) {
        if (request != null) request.cancel(true);
        int version = ++revision;
        loading(true);
        if (!force) {
            term = null;
            plan = null;
            previous.setEnabled(false);
            next.setEnabled(false);
            period.setText("Семестр");
            dates.setText("");
            list.removeAllViews();
            clocks.clear();
            checks.clear();
        }
        status.setText("Проверяю расписание за семестр…");
        String date = anchor;
        Context app = host.getApplicationContext();
        request = worker.submit(() -> {
            SemesterRepository data = new SemesterRepository(app, group, date);
            SemesterRepository.Entry cached = data.cached();
            boolean fetch = force || cached == null || !cached.fresh();
            main.post(() -> {
                if (!active(version)) return;
                term = data.dates;
                previous.setEnabled(true);
                next.setEnabled(true);
                period.setText(term.end == term.winterEnd ? "Осень " + term.year : "Весна " + (term.year + 1));
                dates.setText(host.getString(R.string.study_dates, term.estimated ? "Примерно · " : "",
                        SemesterDates.display(term.start), SemesterDates.display(term.end)));
                progressKey = ExamPlan.progressKey(group, subgroup, term);
                if (cached != null) render(cached);
                if (!fetch) loading(false);
                else if (cached != null) status.setText("Проверяю обновления…");
            });
            if (!fetch || Thread.currentThread().isInterrupted()) return;
            try {
                SemesterRepository.Entry fresh = data.fetch();
                main.post(() -> {
                    if (!active(version)) return;
                    loading(false);
                    render(fresh);
                });
            } catch (IOException | RuntimeException unavailable) {
                main.post(() -> {
                    if (!active(version)) return;
                    loading(false);
                    status.setText(cached == null
                            ? "Не удалось получить расписание. Проверь сеть и нажми «Обновить сессию»."
                            : "Не удалось обновить. Показаны данные от " + stamp(cached));
                });
            }
        });
    }

    private static String stamp(SemesterRepository.Entry entry) {
        return new SimpleDateFormat("dd.MM.yyyy 'в' HH:mm", RU).format(new Date(entry.saved));
    }

    private void render(SemesterRepository.Entry entry) {
        plan = new ExamPlan(entry.schedule, subgroup);
        done = new HashSet<>(progress.getStringSet(progressKey, Collections.emptySet()));
        status.setText(host.getString(R.string.study_checked, stamp(entry)));
        if (restoreScroll == 0) restoreScroll = scroll.getScrollY();
        drawEvents(Calendar.getInstance(MOSCOW));
    }

    private void drawEvents(Calendar now) {
        list.removeAllViews();
        clocks.clear();
        checks.clear();
        if (plan.events.isEmpty()) {
            LinearLayout empty = card(false);
            empty.addView(text("Пока нет дат", 17, colors.text, true));
            empty.addView(note("В расписании за этот семестр нет экзаменов, зачётов и консультаций для выбранной подгруппы."), gap(5));
            list.addView(empty, gap(10));
            return;
        }
        if (!plan.subjects.isEmpty()) {
            LinearLayout summary = card(true);
            total = text("", 17, colors.accentText, true);
            summary.addView(total);
            bar = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(plan.subjects.size());
            bar.setProgressTintList(ColorStateList.valueOf(colors.accentText));
            summary.addView(bar, gap(7));
            summary.addView(note("Отмечай сданные предметы здесь. Журнал БелГУ не изменится."), gap(5));
            list.addView(summary, gap(10));
            updateProgress();
        }
        appendEvents(now, false);
        appendEvents(now, true);
        if (restoreScroll > 0) {
            int position = restoreScroll;
            restoreScroll = 0;
            scroll.post(() -> scroll.scrollTo(0, position));
        }
    }

    private void appendEvents(Calendar now, boolean past) {
        boolean first = true;
        SimpleDateFormat day = new SimpleDateFormat("EEE, d MMMM", RU);
        for (SubjectSchedule.Lesson event : plan.events) {
            if (ExamPlan.past(event, now) != past) continue;
            if (first) {
                list.addView(text(past ? "Прошедшие" : "Ближайшие", 16, colors.text, true), gap(15));
                first = false;
            }
            LinearLayout item = card(false);
            String kind = event.kind;
            if (event.subgroup != null && ScheduleDataHelper.SUBGROUP_ALL.equals(subgroup)) {
                kind += " · " + event.subgroup + "-я подгруппа";
            }
            item.addView(text(kind, 13, colors.accentText, true));
            item.addView(text(SubjectSchedule.title(event.label), 17, colors.text, true), gap(3));
            String date = day.format(SemesterDates.calendar(event.day).getTime());
            item.addView(text(date + "  ·  " + event.time.replace(" - ", "–"), 14, colors.text, true), gap(5));
            if (!event.place.isEmpty()) item.addView(note("Ауд. " + event.place), gap(3));
            TextView remaining = text(ExamPlan.countdown(event, now), 14, past ? colors.muted : colors.accentText, true);
            item.addView(remaining, gap(6));
            if (!past) clocks.put(event, remaining);
            if (!ExamPlan.consultation(event)) {
                CheckBox passed = new CheckBox(host);
                passed.setMinHeight(dp(44));
                passed.setTextSize(14);
                passed.setText("Предмет сдан");
                passed.setTextColor(colors.text);
                passed.setButtonTintList(ColorStateList.valueOf(colors.accentText));
                passed.setTag(event.subject);
                passed.setChecked(done.contains(event.subject));
                passed.setOnClickListener(v -> {
                    if (passed.isChecked()) done.add(event.subject); else done.remove(event.subject);
                    progress.edit().putStringSet(progressKey, new HashSet<>(done)).apply();
                    updateProgress();
                });
                UiIcons.press(passed);
                checks.add(passed);
                item.addView(passed, gap(0));
            }
            list.addView(item, gap(8));
        }
    }

    private void updateProgress() {
        int count = plan.passed(done);
        total.setText(host.getString(R.string.session_passed, count, plan.subjects.size()));
        bar.setProgress(count);
        for (CheckBox check : checks) check.setChecked(done.contains(check.getTag()));
    }
}
