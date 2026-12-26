package ru.zograr.belguschedule;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Serialize local work. Network requests always run separately in ScheduleRefreshJob. */
final class WidgetUpdates {
    static final int RENDER = 1;
    static final int ALARMS = 2;
    static final int DAILY = 4;
    static final int MANUAL = 8;
    private static final Executor WORKER = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "BelGUWidgetUpdates"));
    private static WidgetUpdates queued;

    private final Set<Integer> ids = new HashSet<>();
    private final List<Runnable> completions = new ArrayList<>();
    private int actions;

    static void receive(Context context, BroadcastReceiver.PendingResult result, int actions) {
        enqueue(context, actions, null, result == null ? null : result::finish);
    }

    static void resize(Context context, BroadcastReceiver.PendingResult result, int id) {
        enqueue(context, 0, id, result == null ? null : result::finish);
    }

    static void enqueue(Context context, int actions, Runnable complete) {
        enqueue(context, actions, null, complete);
    }

    private static synchronized void enqueue(Context context, int actions, Integer id, Runnable complete) {
        boolean start = queued == null;
        if (start) queued = new WidgetUpdates();
        queued.actions |= actions;
        if (id != null) queued.ids.add(id);
        if (complete != null) queued.completions.add(complete);
        if (start) {
            Context app = context.getApplicationContext();
            WORKER.execute(() -> drain(app));
        }
    }

    private static void drain(Context app) {
        WidgetUpdates batch;
        synchronized (WidgetUpdates.class) {
            batch = queued;
            queued = null;
        }
        try {
            if ((batch.actions & (ALARMS | DAILY | MANUAL)) != 0) {
                DailyUpdateReceiver.updateAlarmsAndJobs(app, batch.actions);
            }
        } catch (RuntimeException error) {
            Log.w("BelGUWidgets", "Could not schedule widget updates", error);
        }
        try {
            boolean all = (batch.actions & RENDER) != 0;
            if (all || !batch.ids.isEmpty()) ScheduleWidgetProvider.render(app, all ? null : batch.ids);
        } catch (RuntimeException error) {
            Log.w("BelGUWidgets", "Could not update widgets", error);
        } finally {
            for (Runnable complete : batch.completions) {
                try {
                    complete.run();
                } catch (RuntimeException error) {
                    Log.w("BelGUWidgets", "Could not complete update", error);
                }
            }
        }
    }
}
