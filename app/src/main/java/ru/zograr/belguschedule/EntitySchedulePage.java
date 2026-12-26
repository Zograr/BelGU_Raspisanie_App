package ru.zograr.belguschedule;

import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/** A teacher or room schedule follows its selected week, even on a retry. */
final class EntitySchedulePage {
    enum Action { PREVIOUS, CURRENT, NEXT, REFRESH }

    interface Listener {
        void onSchedule(String week, DirectoryLessons lessons);
        void onFailure(String message);
    }

    private final ExecutorService loader;
    private final Handler callbacks = new Handler(Looper.getMainLooper());
    private final ScheduleDataHelper.Directory directory;
    private final String entityId;
    private final Listener listener;
    private Future<?> running;
    private int request;
    private boolean closed;
    private String week;

    EntitySchedulePage(ExecutorService loader, ScheduleDataHelper.Directory directory, String id,
                       String initialWeek, Listener listener) {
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
        int token = ++request;
        String selected = week;
        callbacks.postDelayed(() -> {
            if (closed || token != request) return;
            running = loader.submit(() -> {
                try {
                    String text = directory.fetch(entityId, selected);
                    if (Thread.currentThread().isInterrupted()) return;
                    DirectoryLessons result = new DirectoryLessons(text);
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
            listener.onFailure(range + "\nПроверь подключение и нажми «Обновить».");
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
