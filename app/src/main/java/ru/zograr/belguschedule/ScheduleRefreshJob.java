package ru.zograr.belguschedule;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class ScheduleRefreshJob extends JobService {
    private static final int DAILY_JOB = 702;
    private static final int MANUAL_JOB = 703;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<Integer, JobParameters> active = new HashMap<>();

    static void schedule(Context context, boolean manual) {
        JobScheduler jobs = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (jobs == null) return;

        int id = manual ? MANUAL_JOB : DAILY_JOB;
        for (JobInfo pending : jobs.getAllPendingJobs()) {
            if (pending.getId() == id) return;
        }

        JobInfo job = new JobInfo.Builder(id, new ComponentName(context, ScheduleRefreshJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(30L * 60L * 1000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setPersisted(!manual)
                .build();
        jobs.schedule(job);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        active.put(params.getJobId(), params);
        String group = ScheduleDataHelper.group(this);
        String subgroup = ScheduleDataHelper.subgroup(this);
        Calendar date = Calendar.getInstance();
        String currentWeek = ScheduleDataHelper.weekKey(date, false);
        String nextWeek = ScheduleDataHelper.nextWeekKey(date);
        ScheduleDataHelper.CachedSchedule previousNext =
                ScheduleDataHelper.scheduleCache(this, group, true, nextWeek);
        long revision = ScheduleDataHelper.cacheRevision(this, group);
        new Thread(() -> {
            String current = fetchWeek(group, currentWeek);
            if (current != null) {
                main.post(() -> saveCurrent(params, group, currentWeek, revision, current));
            }
            int weekday = date.get(Calendar.DAY_OF_WEEK);
            String knownCurrent = current != null ? current
                    : ScheduleDataHelper.scheduleCache(this, group, true, currentWeek).text;
            Calendar tomorrow = (Calendar) date.clone();
            tomorrow.add(Calendar.DATE, 1);
            boolean fetchNext = weekday == Calendar.FRIDAY || weekday == Calendar.SATURDAY
                    || weekday == Calendar.SUNDAY
                    || ScheduleDataHelper.shouldPreviewNextWeek(knownCurrent, date, subgroup)
                    || ScheduleDataHelper.shouldPreviewNextWeek(knownCurrent, tomorrow, subgroup);
            String next = fetchNext ? fetchWeek(group, nextWeek) : null;
            boolean retry = current == null || fetchNext && next == null;
            main.post(() -> complete(params, group, nextWeek, previousNext, next, retry));
        }, "BelGUScheduleRefresh").start();
        return true;
    }

    private String fetchWeek(String group, String week) {
        try {
            return ScheduleDataHelper.fetchScheduleText(group, week);
        } catch (IOException e) {
            return null;
        }
    }

    private void saveCurrent(JobParameters params, String group, String week, long revision, String text) {
        if (active.get(params.getJobId()) == params && week.equals(ScheduleDataHelper.currentWeekKey())) {
            ScheduleDataHelper.saveFetchedScheduleIfCurrent(this, group, revision, text);
        }
    }

    private void complete(JobParameters params, String group, String nextWeek,
                          ScheduleDataHelper.CachedSchedule previousNext, String next, boolean retry) {
        if (active.get(params.getJobId()) != params) return;
        active.remove(params.getJobId());
        if (next != null && group.equals(ScheduleDataHelper.group(this))) {
            ScheduleDataHelper.CachedSchedule saved = ScheduleDataHelper.scheduleCache(this, group, true, nextWeek);
            if (saved.text.equals(previousNext.text) && saved.updated.equals(previousNext.updated)) {
                ScheduleDataHelper.saveBrowsedWeek(this, group, nextWeek, next);
            }
        }
        ScheduleWidgetProvider.updateAllWidgets(this);
        jobFinished(params, retry && params.getJobId() == DAILY_JOB);
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        active.remove(params.getJobId());
        return params.getJobId() == DAILY_JOB;
    }
}
