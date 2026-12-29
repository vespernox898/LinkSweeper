package app.linksweeper;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Checks now and then that the clipboard listener is still running, for example after Shizuku restarts. */
public final class KeepAliveJob extends JobService {
    private static final int PERIODIC = 1, SOON = 2;

    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(PERIODIC) == null) {
            js.schedule(new JobInfo.Builder(PERIODIC, new ComponentName(c, KeepAliveJob.class))
                    .setPeriodic(15 * 60_000L).setPersisted(true).build());
        }
    }

    static void soon(Context c) {
        c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(SOON, new ComponentName(c, KeepAliveJob.class))
                .setMinimumLatency(20_000).setOverrideDeadline(60_000).build());
    }

    @Override public boolean onStartJob(JobParameters params) {
        App.get.connect();
        App.get.store.pruneHistory();
        App.get.main.postDelayed(() -> jobFinished(params, params.getJobId() == SOON && !App.get.store.root() && !App.shizukuRunning()), 8_000);
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }
}
