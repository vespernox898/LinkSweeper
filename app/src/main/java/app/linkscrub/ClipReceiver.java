package app.linkscrub;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Entry point for text reported by {@link ClipDaemon}. */
public final class ClipReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String text = intent.getStringExtra(App.EXTRA_TEXT);
        if (!App.ACTION_CLIP.equals(intent.getAction()) || text == null) return;
        boolean allowed = App.get.store.active();
        // End a listener that is no longer wanted or was left over from another version.
        if (!allowed || intent.getIntExtra(App.EXTRA_VERSION, 0) != BuildConfig.VERSION_CODE) {
            try {
                IClipDaemon d = IClipDaemon.Stub.asInterface(intent.getExtras().getBinder(App.EXTRA_DAEMON));
                if (d != null) d.destroy();
            } catch (Exception ignored) { /* it ends while answering */ }
            if (!allowed) return;
            App.get.connect();
        }
        PendingResult result = goAsync();
        App.get.handle(text, intent.getStringExtra(App.EXTRA_SOURCE), result::finish);
    }
}
