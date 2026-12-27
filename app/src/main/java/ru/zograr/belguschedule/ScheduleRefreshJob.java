package ru.zograr.belguschedule;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScheduleRefreshJob extends JobService {
    private static final int DAILY_JOB = 702;
    private static final int MANUAL_JOB = 703;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Refresh running;

    static boolean schedule(Context context, boolean manual) {
        JobScheduler jobs = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (jobs == null) return false;

        int id = manual ? MANUAL_JOB : DAILY_JOB;
        for (JobInfo pending : jobs.getAllPendingJobs()) {
            if (pending.getId() == id) return true;
        }

        JobInfo job = new JobInfo.Builder(id, new ComponentName(context, ScheduleRefreshJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(30L * 60L * 1000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setPersisted(!manual)
                .build();
        return jobs.schedule(job) == JobScheduler.RESULT_SUCCESS;
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        if (running == null) {
            running = new Refresh();
            running.active.put(params.getJobId(), params);
            running.worker.start();
        } else {
            // Daily and manual jobs may both become runnable when connectivity returns.
            running.active.put(params.getJobId(), params);
        }
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (running != null && running.active.remove(params.getJobId()) != null) {
            if (running.active.isEmpty()) {
                running.cancelled = true;
                running.worker.interrupt();
                running = null;
            }
        }
        return params.getJobId() == DAILY_JOB;
    }

    private final class Refresh implements Runnable {
        final Map<Integer, JobParameters> active = new HashMap<>();
        final Thread worker = new Thread(this, "BelGUScheduleRefresh");
        volatile boolean cancelled;

        @Override public void run() {
            boolean retry = true;
            try {
                retry = refresh();
            } catch (RuntimeException error) {
                Log.w("BelGUWidgets", "Could not refresh schedule", error);
            } finally {
                if (!cancelled) {
                    boolean failed = retry;
                    WidgetUpdates.enqueue(ScheduleRefreshJob.this, WidgetUpdates.RENDER,
                            () -> main.post(() -> complete(failed)));
                }
            }
        }

        private boolean refresh() {
            Context context = ScheduleRefreshJob.this;
            WeekStore.cleanDirectory(context);
            String group = ScheduleDataHelper.group(context);
            String subgroup = ScheduleDataHelper.subgroup(context);
            Calendar date = Calendar.getInstance();
            String week = ScheduleDataHelper.weekKey(date, false);
            long revision = ScheduleDataHelper.cacheRevision();
            String current = fetchWeek(group, week);
            if (cancelled || !group.equals(ScheduleDataHelper.group(context))) return false;
            if (!week.equals(ScheduleDataHelper.currentWeekKey())) return true;
            if (current != null) {
                ScheduleDataHelper.saveFetchedScheduleIfCurrent(context, group, revision, current);
            }
            String knownCurrent = current != null ? current
                    : ScheduleDataHelper.scheduleCache(context, group, week).text;
            if (!shouldFetchNext(knownCurrent, date, subgroup) || cancelled) return current == null;

            String nextWeek = ScheduleDataHelper.nextWeekKey(date);
            ScheduleDataHelper.CachedSchedule previous =
                    ScheduleDataHelper.scheduleCache(context, group, nextWeek);
            String next = fetchWeek(group, nextWeek);
            if (!cancelled && next != null && group.equals(ScheduleDataHelper.group(context))
                    && week.equals(ScheduleDataHelper.currentWeekKey())) {
                ScheduleDataHelper.CachedSchedule saved =
                        ScheduleDataHelper.scheduleCache(context, group, nextWeek);
                if (saved.text.equals(previous.text) && saved.updated.equals(previous.updated)) {
                    ScheduleDataHelper.saveBrowsedWeek(context, group, nextWeek, next);
                }
            }
            return current == null || next == null;
        }

        private void complete(boolean retry) {
            if (running != this) return;
            running = null;
            for (JobParameters params : active.values()) {
                jobFinished(params, retry && params.getJobId() == DAILY_JOB);
            }
        }
    }

    static boolean shouldFetchNext(String current, Calendar date, String subgroup) {
        int weekday = date.get(Calendar.DAY_OF_WEEK);
        if (weekday == Calendar.FRIDAY || weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY) {
            return true;
        }
        String text = ScheduleDataHelper.cleanupSection(current);
        List<ScheduleDataHelper.DaySchedule> days = ScheduleDataHelper.splitDays(text);
        Calendar tomorrow = (Calendar) date.clone();
        tomorrow.add(Calendar.DATE, 1);
        return ScheduleDataHelper.shouldPreviewNextWeek(text, days, date, subgroup)
                || ScheduleDataHelper.shouldPreviewNextWeek(text, days, tomorrow, subgroup);
    }

    private static String fetchWeek(String group, String week) {
        try {
            return ScheduleDataHelper.fetchScheduleText(group, week);
        } catch (IOException e) {
            return null;
        }
    }
}
