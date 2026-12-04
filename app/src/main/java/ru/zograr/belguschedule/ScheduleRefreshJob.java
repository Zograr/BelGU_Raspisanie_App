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
        long revision = ScheduleDataHelper.cacheRevision(this, group);
        new Thread(() -> {
            String text;
            try {
                text = ScheduleDataHelper.fetchScheduleText(group);
            } catch (IOException e) {
                main.post(() -> complete(params, group, revision, null));
                return;
            }
            main.post(() -> complete(params, group, revision, text));
        }, "BelGUScheduleRefresh").start();
        return true;
    }

    private void complete(JobParameters params, String group, long revision, String text) {
        if (active.get(params.getJobId()) != params) return;
        active.remove(params.getJobId());
        if (text != null) {
            ScheduleDataHelper.saveFetchedScheduleIfCurrent(this, group, revision, text);
        }
        ScheduleWidgetProvider.updateAllWidgets(this);
        jobFinished(params, text == null && params.getJobId() == DAILY_JOB);
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        active.remove(params.getJobId());
        return params.getJobId() == DAILY_JOB;
    }
}
