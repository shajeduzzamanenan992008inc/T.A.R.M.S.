package com.youtobe.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/* JADX INFO: loaded from: classes.dex */
public class BotWatchdogJobService extends JobService {
    private static final int JOB_ONESHOT = 7789;
    private static final int JOB_PERIODIC = 7788;

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters jobParameters) {
        return true;
    }

    public static void schedule(Context context) {
        try {
            JobScheduler jobScheduler = (JobScheduler) context.getSystemService("jobscheduler");
            if (jobScheduler == null) {
                return;
            }
            JobInfo.Builder persisted = new JobInfo.Builder(JOB_PERIODIC, new ComponentName(context, (Class<?>) BotWatchdogJobService.class)).setRequiredNetworkType(1).setPersisted(true);
            persisted.setPeriodic(900000L, 300000L);
            jobScheduler.schedule(persisted.build());
        } catch (Throwable unused) {
        }
    }

    public static void scheduleOneShot(Context context) {
        try {
            JobScheduler jobScheduler = (JobScheduler) context.getSystemService("jobscheduler");
            if (jobScheduler == null) {
                return;
            }
            jobScheduler.schedule(new JobInfo.Builder(JOB_ONESHOT, new ComponentName(context, (Class<?>) BotWatchdogJobService.class)).setRequiredNetworkType(1).setPersisted(true).setMinimumLatency(2000L).setOverrideDeadline(1200000L).build());
        } catch (Throwable unused) {
        }
    }

    @Override // android.app.job.JobService
    public boolean onStartJob(JobParameters jobParameters) {
        try {
            Intent intent = new Intent(this, (Class<?>) BotService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            RecLog.d("job watchdog: BotService start kora holo");
        } catch (Throwable th) {
            RecLog.d("job watchdog start fail: " + th);
        }
        jobFinished(jobParameters, false);
        return false;
    }
}
