package app.linkscrub;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Being started is enough: {@link App} reconnects as soon as Shizuku is up, and the job covers the wait. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) { 
        KeepAliveJob.soon(context);
        AutoUpdate.arm(context, App.get.store);
    }
}
