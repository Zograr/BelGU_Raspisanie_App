package ru.zograr.belguschedule;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/** A teacher or room schedule follows its selected week, even on a retry. */
final class EntitySchedulePage {
    enum Action { PREVIOUS, CURRENT, NEXT, REFRESH }

    interface Source {
        String fetch(String id, String week) throws IOException;
    }

    interface Listener {
        void onSchedule(String week, DirectoryLessons lessons);
        void onFailure(String message);
    }

    private final Context context;
    private final ExecutorService loader;
    private final Handler callbacks = new Handler(Looper.getMainLooper());
    private final ScheduleDataHelper.Directory directory;
    private final String entityId;
    private final Listener listener;
    private final Source source;
    private Future<?> running;
    private int request;
    private boolean closed;
    private boolean showingSaved;
    private String week;

    EntitySchedulePage(Context context, ExecutorService loader, ScheduleDataHelper.Directory directory, String id,
                       String initialWeek, Listener listener) {
        this(context, loader, directory, id, initialWeek, listener, directory::fetch);
    }

    EntitySchedulePage(Context context, ExecutorService loader, ScheduleDataHelper.Directory directory, String id,
                       String initialWeek, Listener listener, Source source) {
        this.source = source;
        this.context = context.getApplicationContext();
        this.loader = loader;
        this.directory = directory;
        entityId = id;
        week = ScheduleDataHelper.shiftWeek(initialWeek, 0);
        this.listener = listener;
    }

    String week() {
        return week;
    }

    void open() {
        change(Action.REFRESH);
    }

    void change(Action action) {
        if (closed) return;
        cancel();
        if (action == Action.CURRENT) week = ScheduleDataHelper.currentWeekKey();
        if (action == Action.NEXT || action == Action.PREVIOUS) {
            week = ScheduleDataHelper.shiftWeek(week, action == Action.NEXT ? 1 : -1);
        }
        showingSaved = false;
        int token = ++request;
        String selected = week;
        callbacks.postDelayed(() -> {
            if (closed || token != request) return;
            running = loader.submit(() -> {
                try {
                    ScheduleDataHelper.CachedSchedule saved = WeekStore.read(context, directory, entityId, selected);
                    if (Thread.currentThread().isInterrupted()) return;
                    if (saved != null) {
                        DirectoryLessons local = new DirectoryLessons(saved.text);
                        callbacks.post(() -> {
                            if (closed || token != request) return;
                            showingSaved = true;
                            listener.onSchedule(ScheduleDataHelper.weekLabel(selected) + "\nСохранено " + saved.updated, local);
                        });
                    }
                    String text = source.fetch(entityId, selected);
                    if (Thread.currentThread().isInterrupted()) return;
                    DirectoryLessons result = new DirectoryLessons(text);
                    WeekStore.save(context, directory, entityId, selected, text);
                    if (!Thread.currentThread().isInterrupted()) callbacks.post(() -> complete(token, result));
                } catch (IOException | RuntimeException error) {
                    if (!Thread.currentThread().isInterrupted()) callbacks.post(() -> complete(token, null));
                }
            });
        }, action == Action.PREVIOUS || action == Action.NEXT ? 160L : 0L);
        callbacks.postDelayed(() -> complete(token, null), 23000L);
    }

    private void complete(int token, DirectoryLessons lessons) {
        if (closed || token != request) return;
        request++;
        cancel();
        String range = ScheduleDataHelper.weekLabel(week);
        if (lessons == null) {
            if (!showingSaved) listener.onFailure(range + "\nПроверь подключение и нажми «Обновить».");
        } else {
            listener.onSchedule(range, lessons);
        }
    }

    private void cancel() {
        callbacks.removeCallbacksAndMessages(null);
        if (running != null) {
            running.cancel(true);
            running = null;
        }
    }

    void close() {
        closed = true;
        cancel();
    }
}
