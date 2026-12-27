package ru.zograr.belguschedule;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All entry points run on the main thread. A stopped reader cannot deliver a later account's data. */
final class GradeAlerts {
    static final String OPEN = "ru.zograr.belguschedule.GRADES";
    private static final String CHANNEL = "new_grades";
    private static final int NOTICE = 704;
    private static final String SEMESTER = "semester";
    private static final String ENABLED_DAY = "enabled_day";
    private static final String SEEN = "seen";
    private static final String LAST = "last";
    private static final String OFFSET = "offset";
    private static final String PAUSED = "signed_out";
    // The pending timeout and WebView own the running scan. Keep a cancellation handle only.
    private static final WeakReference<GradesScanner> NONE = new WeakReference<>(null);
    private static WeakReference<GradesScanner> active = NONE;
    private static Runnable completion;
    private static boolean readingReport;

    private GradeAlerts() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("grade_alerts", Context.MODE_PRIVATE);
    }

    static String semester(Context context) {
        return prefs(context).getString(SEMESTER, "");
    }

    static boolean paused(Context context) {
        return prefs(context).getBoolean(PAUSED, false);
    }

    static long lastCheck(Context context) {
        return prefs(context).getLong(LAST, 0);
    }

    static boolean permitted(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || (Build.VERSION.SDK_INT >= 24 && !manager.areNotificationsEnabled())) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
            return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    static boolean enable(Context context, String term) {
        if (term.isEmpty() || !permitted(context)) return false;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26 && manager != null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Новые оценки",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Только новые оценки в выбранном семестре журнала СПО");
            channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            manager.createNotificationChannel(channel);
        }
        if (!GradePollJob.schedule(context)) return false;
        if (!term.equals(semester(context))) {
            stopCheck();
            if (manager != null) manager.cancel(NOTICE);
            prefs(context).edit().clear().putString(SEMESTER, term)
                    .putInt(ENABLED_DAY, GradesScanner.today()).apply();
        } else prefs(context).edit().remove(PAUSED).apply();
        check(context.getApplicationContext(), null);
        return true;
    }

    static void disable(Context context) {
        stopCheck();
        prefs(context).edit().clear().apply();
        GradePollJob.cancel(context);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.cancel(NOTICE);
    }

    static void pause(Context context) {
        if (semester(context).isEmpty()) return;
        stopCheck();
        prefs(context).edit().putBoolean(PAUSED, true).apply();
        GradePollJob.cancel(context);
    }

    static void signedIn(Context context) {
        if (semester(context).isEmpty() || !permitted(context)) return;
        if (GradePollJob.schedule(context) && prefs(context).getBoolean(PAUSED, false)) {
            prefs(context).edit().remove(PAUSED).apply();
            check(context.getApplicationContext(), null);
        }
    }

    static void readingReport(boolean value) {
        readingReport = value;
        if (value) stopCheck();
    }

    static void stopCheck() {
        GradesScanner reader = active.get();
        active = NONE;
        if (reader != null) reader.cancel();
        Runnable done = completion;
        completion = null;
        if (done != null) done.run();
    }

    static void check(Context context, Runnable done) {
        SharedPreferences state = prefs(context);
        String term = semester(context);
        if (term.isEmpty() || readingReport || active.get() != null || state.getBoolean(PAUSED, false)
                || !permitted(context) || !new DekanatAccountStore(
                        context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)).remembered()) {
            if (done != null) done.run();
            return;
        }
        int offset = state.getInt(OFFSET, 0);
        completion = done;
        GradesScanner reader = new GradesScanner(term, true, offset, new GradesScanner.Listener() {
            @Override public void progress(int read, int total) {}

            @Override public void finished(GradesReport report, int expected, GradesScanner.Result result) {
                if (term.equals(semester(context))) {
                    if (result == GradesScanner.Result.SIGN_IN) {
                        pause(context);
                        return;
                    }
                    if (!report.weeks.isEmpty()) {
                        observe(context, term, report);
                        new GradesCache(context).update(term, report);
                        state.edit().putInt(OFFSET, offset + 1).apply();
                    }
                }
                stopCheck();
            }
        });
        active = new WeakReference<>(reader);
        reader.start(context);
    }

    static void observe(Context context, String term, GradesReport report) {
        SharedPreferences state = prefs(context);
        if (term.isEmpty() || !term.equals(semester(context)) || state.getBoolean(PAUSED, false)
                || report.weeks.isEmpty() || !permitted(context)) return;
        Set<String> seen = new HashSet<>(state.getStringSet(SEEN, Collections.emptySet()));
        int before = seen.size();
        int since = state.getInt(ENABLED_DAY, Integer.MAX_VALUE);
        List<String> changes = new ArrayList<>();
        for (Map.Entry<String, List<GradesReport.Row>> week : report.weeks.entrySet()) {
            changes.addAll(GradeChanges.observe(seen, week.getKey(), week.getValue(), since));
        }
        if (before != 0 && !changes.isEmpty()) {
            try {
                notifyChanges(context, changes);
            } catch (SecurityException denied) {
                // Permission can be revoked while the background check is in progress.
                return;
            }
        }
        SharedPreferences.Editor edit = state.edit().putLong(LAST, System.currentTimeMillis());
        if (before != seen.size()) edit.putStringSet(SEEN, seen);
        edit.apply();
    }

    @SuppressLint("MissingPermission") // checked by permitted() on entry and handled on revocation
    @SuppressWarnings("deprecation")
    private static void notifyChanges(Context context, List<String> changes) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;
        Intent intent = new Intent(context, MainActivity.class).setAction(OPEN)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open = PendingIntent.getActivity(context, NOTICE, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        String title = changes.size() == 1 ? "Новая оценка" : "Новых оценок · " + changes.size();
        Notification.InboxStyle details = new Notification.InboxStyle();
        for (int i = 0; i < Math.min(6, changes.size()); i++) details.addLine(changes.get(i));
        manager.notify(NOTICE, builder.setSmallIcon(R.drawable.ic_grade_notification)
                .setContentTitle(title).setContentText(changes.get(0)).setStyle(details)
                .setContentIntent(open).setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_SECRET).build());
    }
}
