package app.linksweeper;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** Empties the clipboard some time after a copy made here, unless something else was copied since. */
final class ClipClear {
    private static final Runnable DUE = () -> run(null);

    private ClipClear() { }

    /** Each new copy starts the time again. The alarm covers the case that the system has paused this app. */
    static void arm(App app) {
        AlarmManager am = app.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(app, 1, new Intent(app, Alarm.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        app.main.removeCallbacks(DUE);
        am.cancel(pi);
        long wait = app.store.clearAfter() * 60_000L;
        if (wait == 0) return;
        app.main.postDelayed(DUE, wait);
        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + wait + 2_000, pi);
    }

    static void now(App app) { app.getSystemService(ClipboardManager.class).clearPrimaryClip(); }

    /** The listener knows which app the current content came from, so the content itself is not read. */
    private static void run(Runnable done) {
        App app = App.get;
        if (app.daemon == null) { if (app.store.root()) app.connectRoot(true); else app.connect(); }
        app.main.postDelayed(() -> app.work.execute(() -> {
            try { if (app.store.clearAfter() > 0 && app.daemon != null && app.daemon.isOurs()) now(app); }
            catch (Exception e) { android.util.Log.w("LinkSweeper", "clipboard not cleared: " + e.getClass().getSimpleName()); }
            if (done != null) done.run();
        }), app.daemon == null ? 2_000 : 0);
    }

    public static final class Alarm extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) { run(goAsync()::finish); }
    }
}
