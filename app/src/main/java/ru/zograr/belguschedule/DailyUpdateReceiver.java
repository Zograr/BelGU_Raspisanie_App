package ru.zograr.belguschedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import java.util.Calendar;

public class DailyUpdateReceiver extends BroadcastReceiver {
    private static final String ACTION_DAILY_UPDATE = "ru.zograr.belguschedule.ACTION_DAILY_UPDATE";
    private static final String ACTION_WIDGET_TICK = "ru.zograr.belguschedule.ACTION_WIDGET_TICK";
    static final String ACTION_REFRESH_WIDGETS = "ru.zograr.belguschedule.REFRESH_WIDGETS";
    private static final String KEY_LAST_DAILY_REQUEST = "last_daily_request_date";
    private static final long WIDGET_INTERVAL_MS = 15L * 60L * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        if (ACTION_DAILY_UPDATE.equals(action)) {
            WidgetUpdates.receive(context, goAsync(), WidgetUpdates.DAILY | WidgetUpdates.ALARMS | WidgetUpdates.RENDER);
        } else if (ACTION_REFRESH_WIDGETS.equals(action)) {
            WidgetUpdates.receive(context, goAsync(), WidgetUpdates.MANUAL | WidgetUpdates.RENDER);
        } else if (ACTION_WIDGET_TICK.equals(action)) {
            WidgetUpdates.receive(context, goAsync(), WidgetUpdates.RENDER);
        }
    }

    static void scheduleDailyUpdate(Context context) {
        WidgetUpdates.enqueue(context, WidgetUpdates.ALARMS, null);
    }

    static void updateAlarmsAndJobs(Context context, int actions) {
        boolean submitted = false;
        boolean retry = false;
        if ((actions & WidgetUpdates.DAILY) != 0) {
            String date = ScheduleDataHelper.todayString();
            if (!date.equals(ScheduleDataHelper.prefs(context).getString(KEY_LAST_DAILY_REQUEST, ""))) {
                submitted = requestRefresh(context, false);
                if (submitted) {
                    ScheduleDataHelper.prefs(context).edit().putString(KEY_LAST_DAILY_REQUEST, date).apply();
                } else {
                    retry = true;
                }
            }
        }
        if (!submitted && (actions & WidgetUpdates.MANUAL) != 0) requestRefresh(context, true);
        if ((actions & WidgetUpdates.ALARMS) == 0) return;
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;

        int hour = ScheduleDataHelper.prefs(context).getInt(ScheduleDataHelper.KEY_AUTO_UPDATE_HOUR, 7);
        int minute = ScheduleDataHelper.prefs(context).getInt(ScheduleDataHelper.KEY_AUTO_UPDATE_MINUTE, 0);
        boolean ranToday = ScheduleDataHelper.todayString().equals(
                ScheduleDataHelper.prefs(context).getString(KEY_LAST_DAILY_REQUEST, ""));
        Calendar next = nextAlarm(Calendar.getInstance(), hour, minute, ranToday, retry);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(),
                alarmIntent(context, ACTION_DAILY_UPDATE, 700, PendingIntent.FLAG_UPDATE_CURRENT));

        PendingIntent tick = alarmIntent(context, ACTION_WIDGET_TICK, 701, PendingIntent.FLAG_NO_CREATE);
        if (ScheduleWidgetProvider.hasWidgets(context)) {
            if (tick == null) {
                alarms.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                        SystemClock.elapsedRealtime() + WIDGET_INTERVAL_MS, WIDGET_INTERVAL_MS,
                        alarmIntent(context, ACTION_WIDGET_TICK, 701, PendingIntent.FLAG_UPDATE_CURRENT));
            }
        } else if (tick != null) {
            alarms.cancel(tick);
            tick.cancel();
        }
    }

    static Calendar nextAlarm(Calendar now, int hour, int minute, boolean ranToday, boolean retry) {
        Calendar next = (Calendar) now.clone();
        if (retry) {
            // A rejected job must not immediately re-trigger the same overdue alarm.
            next.add(Calendar.MINUTE, 30);
            return next;
        }
        next.set(Calendar.HOUR_OF_DAY, Math.max(0, Math.min(23, hour)));
        next.set(Calendar.MINUTE, Math.max(0, Math.min(59, minute)));
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (ranToday) next.add(Calendar.DAY_OF_YEAR, 1);
        return next;
    }

    private static boolean requestRefresh(Context context, boolean manual) {
        try {
            return ScheduleRefreshJob.schedule(context, manual);
        } catch (RuntimeException error) {
            Log.w("BelGUWidgets", "Could not schedule refresh", error);
            return false;
        }
    }

    private static PendingIntent alarmIntent(Context context, String action, int code, int flags) {
        return PendingIntent.getBroadcast(context, code,
                new Intent(context, DailyUpdateReceiver.class).setAction(action),
                flags | PendingIntent.FLAG_IMMUTABLE);
    }
}
