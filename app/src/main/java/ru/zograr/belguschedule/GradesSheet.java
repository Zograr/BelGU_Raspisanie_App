package ru.zograr.belguschedule;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

final class GradesSheet extends StudySheet {
    interface Source {
        void load(GradesSheet sheet);
        default void resume(GradesSheet sheet) { load(sheet); }
        void cancel();
    }
    private final Source source;
    private static final Locale RU = new Locale("ru");
    private final TextView hint;
    private final TextView resume;
    private final ImageButton refresh;
    private final LinearLayout details;
    private final ProgressBar loading;
    private GradesReport data;
    private String subject = "";
    private int goal = 45;
    private int future = 5;

    GradesSheet(Activity host, ScheduleTheme colors, String semester, Source source) {
        super(host, colors, "Статистика");
        this.source = source;
        refresh = icon(R.drawable.ic_refresh, "Обновить все недели", () -> source.load(this));
        if (source != null) header.addView(refresh, 1, square());
        TextView status = text(GradesWeek.termLabel(semester), 15, colors.accentText, true);
        body.addView(status, gap(5));
        hint = note("");
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(hint, gap(4));
        loading = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
        loading.setProgressTintList(ColorStateList.valueOf(colors.accentText));
        loading.setIndeterminateTintList(ColorStateList.valueOf(colors.accentText));
        body.addView(loading, gap(6));
        resume = action("Дочитать пропущенные недели", false, () -> source.resume(this));
        resume.setVisibility(View.GONE);
        if (source != null) body.addView(resume, gap(8));
        details = column();
        body.addView(details, gap(0));
    }

    @Override protected void onStop() {
        if (source != null) source.cancel();
        super.onStop();
    }

    void readingSaved() {
        progress(0, 0);
        hint.setText("Открываю статистику…");
    }

    void progress(int read, int total) {
        resume.setVisibility(View.GONE);
        boolean busy = read < total || total == 0;
        loading.setVisibility(busy ? View.VISIBLE : View.GONE);
        refresh.setEnabled(!busy);
        if (busy != Boolean.TRUE.equals(refresh.getTag())) {
            refresh.setTag(busy);
            UiIcons.loading(refresh, busy);
        }
        loading.setIndeterminate(total == 0);
        if (total > 0) {
            loading.setMax(total);
            loading.setProgress(read);
        }
        hint.setText(total == 0 ? "Открываю журнал…" : "Проверено недель · " + read + " из " + total);
    }

    void display(GradesReport report, int expected, String message) {
        loading.setVisibility(View.GONE);
        refresh.setEnabled(true);
        refresh.setTag(false);
        UiIcons.loading(refresh, false);
        resume.setVisibility(source != null && !report.weeks.isEmpty() && expected > report.weeks.size()
                ? View.VISIBLE : View.GONE);
        if (report.weeks.isEmpty()) {
            hint.setText(data == null ? message : host.getString(R.string.grades_previous, message));
            return;
        }
        data = report;
        String coverage = expected == 0 ? "Выбранная неделя" : "Недель с данными · " + report.weeks.size() + " из " + expected;
        hint.setText(message.isEmpty() ? coverage : host.getString(R.string.grades_detail, coverage, message));
        if (!subject.isEmpty() && data.stats(subject).lessons == 0) subject = "";
        render();
    }

    private static String score(double value) {
        return Double.isNaN(value) ? "—" : String.format(RU, "%.2f", value);
    }

    private void render() {
        details.removeAllViews();
        GradesReport.Stats stats = data.stats(subject);
        LinearLayout summary = card(true);
        summary.addView(text(subject.isEmpty() ? "Все предметы" : subject, 17, colors.text, true));
        summary.addView(text("Средний балл · " + score(stats.average()), 20, colors.accentText, true), gap(5));
        summary.addView(note(metrics("Числовых оценок", stats.count, "Пар", stats.lessons)), gap(3));
        summary.addView(text("Пропусков · " + stats.missed, 15, colors.text, true), gap(9));
        summary.addView(note(metrics("Закрыто", stats.closed, "Осталось", stats.missed - stats.closed)), gap(2));
        if (!subject.isEmpty()) summary.addView(action("Все предметы", false, () -> select("")), gap(9));
        details.addView(summary, gap(10));
        if (stats.count != 0) {
            addChart(stats.points);
            addCalculator(stats);
        } else {
            details.addView(note("Числовых оценок пока нет. Зачёты и пропуски не влияют на средний балл."), gap(10));
        }
        details.addView(text("По предметам", 17, colors.text, true), gap(16));
        details.addView(note("Нажми на предмет, чтобы открыть его график и калькулятор."), gap(3));
        for (String name : data.subjects()) {
            GradesReport.Stats one = data.stats(name);
            LinearLayout row = card(subject.equals(name));
            TextView title = text(name + "   ·   " + score(one.average()), 15, colors.text, true);
            row.addView(title);
            row.addView(note(metrics("Оценок", one.count, "Пропусков", one.missed)), gap(4));
            row.setFocusable(true);
            row.setOnClickListener(v -> select(name));
            UiIcons.press(row);
            details.addView(row, gap(7));
        }
    }

    private String metrics(String first, int count, String second, int other) {
        android.content.res.Configuration config = host.getResources().getConfiguration();
        boolean narrow = config.screenWidthDp / Math.max(1f, config.fontScale) < 300;
        return first + "\u00a0·\u00a0" + count + (narrow ? "\n" : "     ") + second + "\u00a0·\u00a0" + other;
    }

    private void select(String name) {
        subject = name;
        render();
        scroll.scrollTo(0, 0);
        UiIcons.appear(details);
    }

    private void addChart(List<GradesReport.Point> points) {
        LinearLayout box = card(false);
        box.addView(text("Средний балл по неделям", 16, colors.text, true));
        GradePlot plot = new GradePlot(host, colors, points);
        box.addView(plot, new LinearLayout.LayoutParams(-1, dp(115)));
        LinearLayout selector = new LinearLayout(host);
        selector.setGravity(Gravity.CENTER_VERTICAL);
        TextView current = text("", 14, colors.accentText, true);
        current.setGravity(Gravity.CENTER);
        current.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        class Position {
            int index = points.size() - 1;
            final ImageButton back = icon(R.drawable.ic_chevron_left, "Предыдущая точка", () -> show(index - 1));
            final ImageButton next = icon(R.drawable.ic_chevron_right, "Следующая точка", () -> show(index + 1));
            void show(int i) {
                if (i < 0 || i >= points.size()) return;
                index = i;
                plot.select(i);
                GradesReport.Point point = points.get(i);
                current.setText(host.getString(R.string.grades_detail, point.week, score(point.mean)));
                back.setEnabled(i > 0);
                back.setAlpha(i == 0 ? .35f : 1f);
                next.setEnabled(i + 1 < points.size());
                next.setAlpha(i + 1 == points.size() ? .35f : 1f);
            }
        }
        Position position = new Position();
        if (points.size() > 1) selector.addView(position.back, square());
        selector.addView(current, new LinearLayout.LayoutParams(0, -2, 1));
        if (points.size() > 1) selector.addView(position.next, square());
        position.show(position.index);
        box.addView(selector, gap(2));
        if (points.size() == 1) box.addView(note("Пока есть оценки только за одну неделю."), gap(6));
        details.addView(box, gap(9));
    }

    private void addCalculator(GradesReport.Stats stats) {
        LinearLayout box = card(false);
        box.addView(text("Калькулятор оценок", 16, colors.text, true));
        TextView target = text("", 15, colors.accentText, true);
        box.addView(target, gap(8));
        SeekBar slider = new SeekBar(host);
        slider.setMax(20);
        slider.setProgress(goal - 30);
        slider.setProgressTintList(ColorStateList.valueOf(colors.accentText));
        slider.setThumbTintList(ColorStateList.valueOf(colors.accentText));
        box.addView(slider, new LinearLayout.LayoutParams(-1, dp(48)));
        box.addView(note("Какие оценки планируешь получать?"));
        LinearLayout row = new LinearLayout(host);
        TextView result = text("", 15, colors.text, true);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Runnable update = () -> {
            String label = "Цель · " + goal / 10 + "," + goal % 10;
            target.setText(label);
            slider.setContentDescription("Целевой средний балл " + goal / 10 + "," + goal % 10);
            int need = GradesReport.needed(stats.sum, stats.count, goal, future);
            result.setText(need < 0 ? "С такой оценкой цели не достичь."
                    : need == 0 ? "Цель уже достигнута." : "Ещё оценок «" + future + "» до цели · " + need);
            for (int i = 0; i < row.getChildCount(); i++) {
                TextView choice = (TextView) row.getChildAt(i);
                boolean selected = i + 3 == future;
                if (choice.isSelected() == selected) continue;
                choice.setSelected(selected);
                choice.setBackground(shape(selected ? colors.accentSurface : colors.surface,
                        selected ? colors.accentText : colors.border, 13));
                if (selected) UiIcons.end(choice, R.drawable.ic_check, 14);
                else choice.setCompoundDrawablesRelative(null, null, null, null);
            }
        };
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean user) {
                goal = progress + 30;
                update.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        for (int i = 3; i <= 5; i++) {
            int value = i;
            TextView choice = action(String.valueOf(i), false, () -> { future = value; update.run(); });
            choice.setContentDescription("Будущая оценка " + value);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 3) params.setMarginStart(dp(6));
            row.addView(choice, params);
        }
        box.addView(row, gap(6));
        box.addView(result, gap(9));
        box.addView(note("Простой средний балл без весов. Итоговую оценку ставит преподаватель."), gap(6));
        update.run();
        details.addView(box, gap(9));
    }
}
