package ru.zograr.belguschedule;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/** Android chooses the exact time, including in Doze. No alarms or foreground service. */
public final class GradePollJob extends JobService {
    private static final int ID = 704;
    private static final long INTERVAL = 2L * 60 * 60 * 1000;

    static boolean schedule(Context context) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs == null) return false;
        try {
            for (JobInfo pending : jobs.getAllPendingJobs()) {
                if (pending.getId() == ID) return true;
            }
            return jobs.schedule(new JobInfo.Builder(ID, new ComponentName(context, GradePollJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(INTERVAL)
                    .setPersisted(true)
                    .build()) == JobScheduler.RESULT_SUCCESS;
        } catch (IllegalStateException | SecurityException unavailable) {
            return false;
        }
    }

    static void cancel(Context context) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs != null) jobs.cancel(ID);
    }

    private JobParameters current;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public boolean onStartJob(JobParameters params) {
        current = params;
        // Don't initialise the WebView inside JobService's synchronous start callback.
        main.post(() -> {
            if (params == current) GradeAlerts.check(this, () -> {
                if (params == current) {
                    current = null;
                    jobFinished(params, false);
                }
            });
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        if (params == current) {
            current = null;
            GradeAlerts.stopCheck();
        }
        return false;
    }
}
