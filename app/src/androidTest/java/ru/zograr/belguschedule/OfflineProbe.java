package ru.zograr.belguschedule;

import android.app.Instrumentation;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.zograr.belguschedule.ScheduleDataHelper.Directory.ROOM;
import static ru.zograr.belguschedule.ScheduleDataHelper.Directory.TEACHER;

/** Synthetic fixtures have their own preferences, account and directory. No requests to BelGU. */
final class OfflineProbe {
    private final Instrumentation test;
    private final Context isolated;

    OfflineProbe(Instrumentation test) {
        this.test = test;
        isolated = new ContextWrapper(test.getTargetContext()) {
            @Override public Context getApplicationContext() { return this; }
            @Override public File getNoBackupFilesDir() {
                return new File(getCacheDir(), "synthetic-grade-test");
            }
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences("offline_probe_" + name, mode);
            }
        };
    }

    private static void require(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }

    void run() throws Exception {
        SharedPreferences groups = ScheduleDataHelper.prefs(isolated);
        SharedPreferences directory = isolated.getSharedPreferences("directory_weeks", Context.MODE_PRIVATE);
        groups.edit().clear().apply();
        directory.edit().clear().apply();
        try {
            weeks(groups);
            encrypted(groups);
        } finally {
            groups.edit().clear().commit();
            directory.edit().clear().commit();
        }
    }

    private void weeks(SharedPreferences prefs) throws Exception {
        String group = "10000001";
        String now = ScheduleDataHelper.currentWeekKey();
        String next = ScheduleDataHelper.shiftWeek(now, 1);
        String later = ScheduleDataHelper.shiftWeek(now, 2);
        String past = ScheduleDataHelper.shiftWeek(now, -1);
        String current = monday(now);
        String text = monday(next);
        prefs.edit().putString("selected_group", group)
                .putString("last_text_" + group + "_week", current)
                .putString("last_text_" + next + "_" + group + "_week", text)
                .putString("last_text_" + past + "_" + group + "_week", monday(past))
                .putString("browsed_weeks_" + group + "_week", next + "," + past)
                .putString("theme_mode", "amoled_blue").apply();
        require(text.equals(ScheduleDataHelper.scheduleCache(isolated, group, next).text), "Future migration");
        require(current.equals(ScheduleDataHelper.scheduleCache(isolated, group, now).text), "Current migration");
        require(!prefs.contains("last_text_" + group + "_week") && prefs.contains("theme_mode"), "Upgrade");
        require(ScheduleDataHelper.scheduleCache(isolated, group, past).text.isEmpty(), "Past week");
        ScheduleDataHelper.saveBrowsedWeek(isolated, group, later, monday(later));
        ScheduleDataHelper.saveBrowsedWeek(isolated, group, next, monday(later));
        ScheduleDataHelper.saveBrowsedWeek(isolated, group, next, "Not a timetable");
        require(text.equals(ScheduleDataHelper.scheduleCache(isolated, group, next).text), "Invalid overwrite");
        require(ScheduleDataHelper.scheduleCache(isolated, "10000002", next).text.isEmpty(), "Another group");
        require(monday(later).equals(ScheduleDataHelper.scheduleCache(isolated, group, later).text), "Other weeks");
        WeekStore.save(isolated, ROOM, "67", next, "");
        require(WeekStore.read(isolated, ROOM, "67", next).text.isEmpty(), "Confirmed empty room");
        require(WeekStore.read(isolated, TEACHER, "67", next) == null, "Directory collision");
        WeekStore.save(isolated, TEACHER, "67", past, monday(past));
        require(WeekStore.read(isolated, TEACHER, "67", past) == null, "Past teacher week");
        entity(next, text);
    }

    private static String monday(String week) {
        return ScheduleDataHelper.weekDate(week, 0) + " Понедельник\n1 пара 8:30 - 10:05\nлек. Тест\nАуд.: 12-2";
    }

    private void entity(String week, String text) throws Exception {
        ExecutorService worker = Executors.newSingleThreadExecutor();
        ArrayBlockingQueue<String> events = new ArrayBlockingQueue<>(8);
        AtomicBoolean online = new AtomicBoolean(true);
        EntitySchedulePage page = new EntitySchedulePage(isolated, worker, TEACHER, "67", week,
                new EntitySchedulePage.Listener() {
                    @Override public void onSchedule(String range, DirectoryLessons lessons) {
                        events.add((range.contains("Сохранено") ? "saved" : "live") + lessons.total);
                    }
                    @Override public void onFailure(String message) { events.add("error"); }
                }, (id, selected) -> {
                    if (!online.get() || !selected.equals(week)) throw new IOException("offline");
                    return text;
                });
        try {
            test.runOnMainSync(page::open);
            require("live1".equals(events.poll(5, TimeUnit.SECONDS)), "Live teacher");
            online.set(false);
            test.runOnMainSync(() -> page.change(EntitySchedulePage.Action.NEXT));
            require("error".equals(events.poll(5, TimeUnit.SECONDS)), "Unseen week must not borrow a timetable");
            test.runOnMainSync(() -> page.change(EntitySchedulePage.Action.PREVIOUS));
            require("saved1".equals(events.poll(5, TimeUnit.SECONDS)), "Offline teacher");
            worker.submit(() -> {}).get(5, TimeUnit.SECONDS);
            test.waitForIdleSync();
            require(events.isEmpty(), "An error replaced the saved timetable");
            require(WeekStore.read(isolated, TEACHER, "68", week) == null, "Another teacher");
        } finally {
            test.runOnMainSync(page::close);
            worker.shutdownNow();
        }
    }

    private void encrypted(SharedPreferences prefs) throws Exception {
        File dir = isolated.getNoBackupFilesDir();
        require(dir.isDirectory() || dir.mkdirs(), "Test directory");
        GradesCache cache = new GradesCache(isolated);
        cache.clear();
        try {
            DekanatAccountStore account = new DekanatAccountStore(prefs);
            GradesReport single = new GradesReport();
            String label = "02.09.2024 - 08.09.2024";
            single.put(label, Collections.singletonList(new GradesReport.Row("02.09.2024", "1", "Тест", "Н (5)")));
            GradesArchive.Entry entry = GradesArchive.merge(null, "3", single, Collections.singletonList(label),
                    System.currentTimeMillis());
            long revision = cache.revision();
            require(!cache.save(revision, entry), "Unexpected persistence with no saved login");
            DekanatLogin fixture = new DekanatLogin("local-fixture", "test-only", true);
            fixture.submitted();
            require(fixture.confirmJournal(), "Synthetic account");
            account.save(fixture);
            account.journalOpened(revision, true);
            require(cache.save(revision, entry), "Encrypted write");
            GradesCache reopened = new GradesCache(isolated);
            GradesArchive.Entry saved = reopened.load(revision, false).get("3");
            require(saved != null && saved.report.stats("").closed == 1, "Restore encrypted report");
            require(reopened.load(revision, true).get("2") == null, "Mixed semesters");
            GradesReport correction = new GradesReport();
            correction.put(label, Collections.singletonList(new GradesReport.Row("02.09.2024", "1", "Тест", "3")));
            reopened.update("3", correction);
            DekanatAccountStore.IO.submit(() -> {}).get(5, TimeUnit.SECONDS);
            GradesArchive.Entry changed = cache.load(revision, false).get("3");
            require(changed != null && changed.report.stats("").average() == 3 && changed.scanned == saved.scanned,
                    "Fresh weekly grades did not update the existing semester");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(new File(dir, "grades-v1.bin"))) {
                out.write(12);
            }
            require(cache.load(revision, true).get("3") == null, "Truncated file returned a report");
            require(cache.save(revision, entry), "Could not recover after a truncated file");
            account.endSession();
            require(!cache.save(revision, entry), "Stale write after logout");
            require(cache.load(revision, true).get("3") == null, "Stale read after logout");
            require(cache.load(cache.revision(), false).get("3") == null, "No authenticated journal");
            require(cache.load(cache.revision(), true).get("3") != null, "Offline access with saved login");
            cache.clear();
            account.forget();
            require(!reopened.available() && reopened.load(cache.revision(), true).get("3") == null,
                    "Report survived forget");
        } finally {
            cache.clear();
        }
    }
}
