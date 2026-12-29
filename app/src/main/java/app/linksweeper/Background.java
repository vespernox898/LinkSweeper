package app.linksweeper;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.PowerManager;
import android.provider.Settings;

/** What the system says about running in the background. Only reads; every change is made by the user. */
final class Background {
    /** An app many people use to stop others in the background. */
    private static final String BREVENT = "me.piebridge.brevent";

    final boolean root = App.get.store.root(), service = root || App.shizukuRunning(), granted = root ? App.get.rootState != 2 : App.shizukuGranted(), listening = App.get.listening, overlay;
    final boolean restricted, batteryFree, rare, brevent;
    /** Times the app was stopped by force in the last seven days, and when last. */
    final int stops;
    final long lastStop;

    Background(Context c) {
        overlay = Settings.canDrawOverlays(c);
        ActivityManager am = c.getSystemService(ActivityManager.class);
        restricted = am.isBackgroundRestricted();
        batteryFree = c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName());
        rare = c.getSystemService(UsageStatsManager.class).getAppStandbyBucket() >= UsageStatsManager.STANDBY_BUCKET_RESTRICTED;
        brevent = c.getPackageManager().getLaunchIntentForPackage(BREVENT) != null;
        int n = 0;
        long last = 0, week = System.currentTimeMillis() - 7 * 86_400_000L;
        for (ApplicationExitInfo e : am.getHistoricalProcessExitReasons(null, 0, 0)) {
            String why = e.getDescription();
            if (e.getTimestamp() < week || e.getReason() != ApplicationExitInfo.REASON_USER_REQUESTED || why == null || !why.contains("due to from pid")) continue;
            n++;
            last = Math.max(last, e.getTimestamp());
        }
        stops = n;
        lastStop = last;
    }

    /** Without these nothing happens after a copy. */
    int missing() { return (service ? 0 : 1) + (service && !granted ? 1 : 0) + (granted && !listening ? 1 : 0) + (overlay ? 0 : 1); }

    /** Things that may get in the way later. */
    int doubtful() { return (restricted || rare ? 1 : 0) + (batteryFree ? 0 : 1) + (stops > 0 ? 1 : 0); }
}
