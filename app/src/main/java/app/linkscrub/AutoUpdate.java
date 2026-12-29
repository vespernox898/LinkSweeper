package app.linkscrub;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/** Optional rule updates on a schedule. Off until the user picks it; does nothing in local mode. */
final class AutoUpdate {
    private static final int JOB = 3;
    private static final String CHANNEL = "updates";

    private AutoUpdate() { }

    /** Call when the user changes the schedule. */
    static void reschedule(Context c, Store s) {
        s.autoNext(s.autoUpdate().equals("off") ? 0 : next(s, false));
        arm(c, s);
    }

    /** Sets the alarm for the stored time. Inexact on purpose, so no extra permission is needed. */
    static void arm(Context c, Store s) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, new Intent(c, Alarm.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        if (s.autoNext() == 0 || s.localMode() || !s.consented()) am.cancel(pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Math.max(s.autoNext(), System.currentTimeMillis() + 5_000), pi);
    }

    private static long next(Store s, boolean afterRun) {
        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime t = ZonedDateTime.of(LocalDate.now(), LocalTime.of(s.autoMinute() / 60, s.autoMinute() % 60), zone);
        if (afterRun) t = switch (s.autoUpdate()) {
            case "week" -> t.plusWeeks(1);
            case "month" -> t.plusMonths(1);
            default -> t.plusDays(1);
        };
        else if (!t.isAfter(ZonedDateTime.now(zone))) t = t.plusDays(1);
        return t.toInstant().toEpochMilli();
    }

    public static final class Alarm extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(JOB, new ComponentName(c, Job.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
        }
    }

    public static final class Job extends JobService {
        @Override public boolean onStartJob(JobParameters params) {
            App app = App.get;
            Store s = app.store;
            if (s.localMode() || !s.consented() || s.autoUpdate().equals("off")) return false;
            app.work.execute(() -> {
                List<String> failed = Net.updateRules(s, true).failed();
                app.rulesChanged();
                s.autoNext(next(s, true));
                arm(app, s);
                if (s.autoNotify()) tell(app, failed);
                app.main.post(() -> app.onStatus.run());
                new Thread(() -> { // the shared worker also checks copied links, so it must not wait for downloads
                    if (failed.isEmpty()) Icons.refresh(app, s);
                    jobFinished(params, false);
                }, "icons").start();
            });
            return true;
        }

        @Override public boolean onStopJob(JobParameters params) { return true; }
    }

    private static void tell(Context c, List<String> failed) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, c.getString(R.string.auto_channel), NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, Screens.class), PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_shield).setAutoCancel(true).setContentIntent(open)
                .setContentTitle(c.getString(failed.isEmpty() ? R.string.update_ok : R.string.update_failed))
                .setContentText(failed.isEmpty() ? c.getString(R.string.update_ok_detail) : String.join(", ", failed)).build());
    }
}
