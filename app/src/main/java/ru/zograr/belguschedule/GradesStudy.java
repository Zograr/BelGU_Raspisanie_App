package ru.zograr.belguschedule;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Only freshly read weeks reach notifications. Cached reports never drive alerts. */
final class GradesStudy implements GradesSheet.Source {
    static final int REQUEST_NOTIFICATIONS = 122;
    private final Activity host;
    private GradesSheet reportSheet;
    private StudySheet options;
    private GradesScanner scanner;
    private String term = "";
    private String pendingTerm = "";
    private GradesArchive memory = new GradesArchive();
    private long revision;
    private int request;

    GradesStudy(Activity host) {
        this.host = host;
    }

    void reset() {
        dismiss();
        memory = new GradesArchive();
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
        memory.put(GradesArchive.merge(memory.get(semester), semester, one, Collections.emptyList(),
                System.currentTimeMillis()));
        new GradesCache(host).update(semester, one);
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
        GradesSheet sheet = new GradesSheet(host, theme, semester, this);
        reportSheet = sheet;
        showReport();
        sheet.readingSaved();
        GradesCache cache = new GradesCache(host);
        long session = cache.revision();
        revision = session;
        int token = ++request;
        DekanatAccountStore.IO.execute(() -> {
            GradesArchive.Entry saved = cache.load(session, false).get(semester);
            host.runOnUiThread(() -> {
                if (token != request || sheet != reportSheet || !sheet.isShowing() || session != cache.revision()) return;
                GradesArchive.Entry local = memory.get(semester);
                if (saved != null && (local == null || saved.updated >= local.updated)) {
                    memory.put(saved);
                    local = saved;
                }
                if (local != null) display(sheet, local, "");
                if (local == null || !local.current(System.currentTimeMillis())) resume(sheet);
            });
        });
    }

    void showSaved(ScheduleTheme theme) {
        if (reportSheet != null || options != null) return;
        GradesCache cache = new GradesCache(host);
        long session = cache.revision();
        int token = ++request;
        DekanatAccountStore.IO.execute(() -> {
            List<GradesArchive.Entry> saved = cache.load(session, true).newestFirst();
            host.runOnUiThread(() -> {
                if (token != request || session != cache.revision() || host.isDestroyed() || host.isFinishing()) return;
                if (saved.isEmpty()) {
                    toast("Сохранённая статистика недоступна. Открой семестр после входа в журнал.");
                } else if (saved.size() == 1) {
                    showSavedReport(theme, saved.get(0));
                } else {
                    StudySheet picker = new StudySheet(host, theme, "Сохранённая статистика");
                    options = picker;
                    picker.setOnDismissListener(dialog -> { if (dialog == options) options = null; });
                    for (GradesArchive.Entry entry : saved) {
                        picker.body.addView(picker.action(GradesWeek.termLabel(entry.term), false, () -> {
                            picker.dismiss();
                            showSavedReport(theme, entry);
                        }), picker.gap(8));
                    }
                    picker.show();
                }
            });
        });
    }

    private void showSavedReport(ScheduleTheme theme, GradesArchive.Entry entry) {
        reportSheet = new GradesSheet(host, theme, entry.term, null);
        showReport();
        display(reportSheet, entry, "Для обновления войди в журнал.");
    }

    private void display(GradesSheet sheet, GradesArchive.Entry entry, String message) {
        String updated = "Данные на " + android.text.format.DateFormat.format("dd.MM.yyyy в HH:mm", entry.updated);
        sheet.display(entry.report, entry.expected, message.isEmpty() ? updated : updated + "\n" + message);
    }

    private void showReport() {
        reportSheet.setOnDismissListener(dialog -> { if (dialog == reportSheet) reportSheet = null; });
        reportSheet.show();
    }

    @Override public void cancel() {
        request++;
        if (scanner != null) {
            GradesScanner stopped = scanner;
            scanner = null;
            stopped.cancel();
            GradeAlerts.readingReport(false);
            if (!stopped.collected().weeks.isEmpty()) keep(stopped, null);
        }
    }

    @Override public void load(GradesSheet sheet) {
        scan(sheet, false);
    }

    @Override public void resume(GradesSheet sheet) {
        scan(sheet, true);
    }

    private void scan(GradesSheet sheet, boolean reuse) {
        if (sheet != reportSheet || !sheet.isShowing() || scanner != null) return;
        sheet.progress(0, 0);
        GradeAlerts.readingReport(true);
        scanner = new GradesScanner(term, false, 0, new GradesScanner.Listener() {
            @Override public void progress(int read, int total) { sheet.progress(read, total); }

            @Override public void finished(GradesReport report, int total, GradesScanner.Result result) {
                GradesScanner completed = scanner;
                scanner = null;
                GradeAlerts.readingReport(false);
                if (sheet != reportSheet || !sheet.isShowing()) return;
                String message;
                switch (result) {
                    case OK: message = ""; break;
                    case NO_WEEKS: message = "В этом семестре пока нет прошедших недель."; break;
                    case PARTIAL: message = "Часть недель не загрузилась. Сохранённые оценки остались в отчёте."; break;
                    case SIGN_IN: message = "Сессия истекла. Войди в журнал заново."; break;
                    default: message = "Не удалось прочитать журнал. Проверь подключение и повтори попытку.";
                }
                if (!report.weeks.isEmpty()) GradeAlerts.observe(host, term, report);
                GradesArchive.Entry entry = memory.get(term);
                if (!report.weeks.isEmpty() || result == GradesScanner.Result.OK) entry = keep(completed, sheet);
                if (entry == null) sheet.display(report, total, message);
                else display(sheet, entry, message);
            }
        });
        GradesArchive.Entry entry = memory.get(term);
        if (reuse && entry != null) scanner.reuse(entry.report);
        scanner.start(host);
    }

    private GradesArchive.Entry keep(GradesScanner reader, GradesSheet sheet) {
        GradesArchive.Entry entry = GradesArchive.merge(memory.get(term), term, reader.collected(),
                reader.calendar(), System.currentTimeMillis());
        if (entry == null) return null;
        memory.put(entry);
        GradesCache cache = new GradesCache(host);
        long session = revision;
        DekanatAccountStore.IO.execute(() -> {
            if (!cache.save(session, entry) && sheet != null && session == cache.revision()) {
                host.runOnUiThread(() -> {
                    if (sheet == reportSheet && sheet.isShowing() && memory.get(entry.term) == entry && scanner == null) {
                        display(sheet, entry, "Отчёт доступен до выхода. Для сохранения нужен запомненный вход.");
                    }
                });
            }
        });
        return entry;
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
