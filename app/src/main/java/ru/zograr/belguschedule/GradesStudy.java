package ru.zograr.belguschedule;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.Date;

/** Owns the dialogs and the short-lived, in-memory report for a single journal session. */
final class GradesStudy implements GradesSheet.Source {
    static final int REQUEST_NOTIFICATIONS = 122;
    private static final long CACHE_MS = 3 * 60 * 1000L;
    private final Activity host;
    private GradesSheet reportSheet;
    private StudySheet options;
    private GradesScanner scanner;
    private String term = "";
    private String pendingTerm = "";
    private String cachedTerm = "";
    private GradesReport cached;
    private int expected;
    private long checkedAt;

    GradesStudy(Activity host) {
        this.host = host;
    }

    void reset() {
        dismiss();
        cached = null;
        cachedTerm = "";
        term = "";
    }

    void dismiss() {
        pendingTerm = "";
        if (reportSheet != null) reportSheet.dismiss();
        if (options != null) options.dismiss();
        cancel();
    }

    void updateWeek(String semester, String label, JSONArray rows) {
        GradesReport one = week(label, rows);
        GradeAlerts.observe(host, semester, one);
        if (cached != null && cachedTerm.equals(semester)) cached.put(label, one.weeks.get(label));
    }

    private static GradesReport week(String label, JSONArray rows) {
        GradesReport report = new GradesReport();
        report.put(label, GradeJournal.rows(rows));
        return report;
    }

    void showWeek(ScheduleTheme theme, String semester, String label, JSONArray rows) {
        if (reportSheet != null && reportSheet.isShowing()) return;
        reportSheet = new GradesSheet(host, theme, semester, null);
        showReport();
        reportSheet.display(week(label, rows), 0, label);
    }

    void showSemester(ScheduleTheme theme, String semester) {
        if (reportSheet != null && reportSheet.isShowing()) return;
        term = semester;
        reportSheet = new GradesSheet(host, theme, semester, this);
        showReport();
        if (semester.equals(cachedTerm) && cached != null && SystemClock.elapsedRealtime() - checkedAt < CACHE_MS) {
            reportSheet.display(cached, expected, "Обновить данные можно кнопкой вверху.");
        } else load(reportSheet);
    }

    private void showReport() {
        reportSheet.setOnDismissListener(dialog -> { if (dialog == reportSheet) reportSheet = null; });
        reportSheet.show();
    }

    @Override public void cancel() {
        if (scanner != null) {
            scanner.cancel();
            scanner = null;
            GradeAlerts.readingReport(false);
        }
    }

    @Override public void load(GradesSheet sheet) {
        if (sheet != reportSheet || !sheet.isShowing() || scanner != null) return;
        sheet.progress(0, 0);
        GradeAlerts.readingReport(true);
        scanner = new GradesScanner(term, false, 0, new GradesScanner.Listener() {
            @Override public void progress(int read, int total) { sheet.progress(read, total); }

            @Override public void finished(GradesReport report, int total, GradesScanner.Result result) {
                scanner = null;
                GradeAlerts.readingReport(false);
                if (sheet != reportSheet || !sheet.isShowing()) return;
                String message;
                switch (result) {
                    case OK: message = ""; break;
                    case NO_WEEKS: message = "В этом семестре пока нет прошедших недель."; break;
                    case PARTIAL: message = "Некоторые недели пусты или не загрузились. Средний балл рассчитан по доступным данным."; break;
                    case SIGN_IN: message = "Сессия истекла. Войди в журнал заново."; break;
                    default: message = "Не удалось прочитать журнал. Проверь подключение и повтори попытку.";
                }
                if (!report.weeks.isEmpty()) GradeAlerts.observe(host, term, report);
                if (result == GradesScanner.Result.OK) {
                    cached = report;
                    cachedTerm = term;
                    checkedAt = SystemClock.elapsedRealtime();
                    expected = total;
                } else cached = null;
                sheet.display(report, total, message);
            }
        });
        scanner.start(host);
    }

    void alerts(ScheduleTheme theme, String selectedTerm, boolean remembered) {
        if (options != null && options.isShowing()) return;
        String active = GradeAlerts.semester(host);
        String selected = selectedTerm.isEmpty() ? active : selectedTerm;
        boolean permitted = GradeAlerts.permitted(host);
        StudySheet sheet = new StudySheet(host, theme, "Новые оценки");
        options = sheet;
        sheet.setOnDismissListener(dialog -> { if (dialog == options) options = null; });
        String status = active.isEmpty() ? "Уведомления выключены" : "Включены · " + GradesWeek.termLabel(active);
        sheet.body.addView(sheet.text(status, 17, theme.accentText, true), sheet.gap(7));
        long last = GradeAlerts.lastCheck(host);
        if (!active.isEmpty()) {
            String checked = last == 0 ? "Первая проверка пройдёт без уведомлений."
                    : "Последняя проверка · " + android.text.format.DateFormat.format("dd.MM в HH:mm", new Date(last));
            if (GradeAlerts.paused(host)) checked = "Проверка приостановлена. Для продолжения войди в журнал.";
            sheet.body.addView(sheet.note(checked), sheet.gap(5));
        }
        sheet.body.addView(sheet.note("Только новые оценки. Исправления и пропуски не присылаем. "
                + "При первом чтении запоминаем, какие оценки уже есть."), sheet.gap(10));
        sheet.body.addView(sheet.note("Android проверяет журнал примерно раз в два часа при наличии сети. "
                + "Если вход истечёт, открой «Оценки» и войди снова."), sheet.gap(7));
        if (!remembered) {
            sheet.body.addView(sheet.note("Для проверки в фоне войди с сохранением данных. "
                    + "Проверка использует открытую сессию журнала."), sheet.gap(10));
        } else if (!permitted && (!active.isEmpty() || !canAsk())) {
            sheet.body.addView(sheet.note("Уведомления запрещены в настройках Android."), sheet.gap(10));
            sheet.body.addView(sheet.action("Настройки уведомлений", true, () -> {
                sheet.dismiss();
                openSettings();
            }), sheet.gap(10));
        } else if (!selected.isEmpty() && !selected.equals(active)) {
            String label = (active.isEmpty() ? "Включить" : "Сменить семестр") + " · " + GradesWeek.termLabel(selected);
            sheet.body.addView(sheet.action(label, true, () -> {
                sheet.dismiss();
                if (Build.VERSION.SDK_INT >= 33 && !GradeAlerts.permitted(host)) {
                    pendingTerm = selected;
                    host.getPreferences(Activity.MODE_PRIVATE).edit().putBoolean("asked_grades", true).apply();
                    host.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
                } else enable(selected);
            }), sheet.gap(12));
        }
        if (!active.isEmpty()) {
            sheet.body.addView(sheet.action("Отключить уведомления", false, () -> {
                GradeAlerts.disable(host);
                sheet.dismiss();
                toast("Уведомления об оценках выключены");
            }), sheet.gap(8));
        }
        sheet.show();
    }

    private boolean canAsk() {
        return Build.VERSION.SDK_INT >= 33 && host.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
                && (!host.getPreferences(Activity.MODE_PRIVATE).getBoolean("asked_grades", false)
                || host.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS));
    }

    private void openSettings() {
        Intent settings = Build.VERSION.SDK_INT >= 26
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, host.getPackageName())
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + host.getPackageName()));
        try {
            host.startActivity(settings);
        } catch (android.content.ActivityNotFoundException unavailable) {
            toast("Открой настройки уведомлений приложения в Android");
        }
    }

    void permissionResult(boolean stillSignedIn) {
        String requested = pendingTerm;
        pendingTerm = "";
        if (!stillSignedIn || requested.isEmpty()) return;
        if (GradeAlerts.permitted(host)) enable(requested);
        else {
            toast("Без разрешения Android уведомления останутся выключенными");
        }
    }

    private void enable(String semester) {
        toast(GradeAlerts.enable(host, semester) ? "Уведомления о новых оценках включены"
                : "Не удалось включить уведомления. Проверь разрешения Android.");
    }

    private void toast(String message) {
        Toast.makeText(host, message, Toast.LENGTH_LONG).show();
    }
}
