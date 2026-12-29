package app.linksweeper;

import android.os.Bundle;
import android.os.IBinder;
import java.util.concurrent.ConcurrentLinkedQueue;
import moe.shizuku.api.BinderContainer;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuProvider;

/**
 * Some phones run two services of the Shizuku kind. Both offer themselves and the library keeps whichever comes first,
 * so the app would seem to lose its permission now and then. The others are kept here, and tried once each when the
 * first turns out not to have been allowed.
 * Only the system, root and adb can call this provider, see its permission in the manifest.
 */
public final class Services extends ShizukuProvider {
    private static final ConcurrentLinkedQueue<IBinder> others = new ConcurrentLinkedQueue<>();

    /** One at a time: two offers in the same moment would mix the answer of one service with the connection of the other. */
    @Override public synchronized Bundle call(String method, String arg, Bundle extras) {
        if (METHOD_SEND_BINDER.equals(method) && extras != null && Shizuku.pingBinder()) {
            extras.setClassLoader(BinderContainer.class.getClassLoader());
            BinderContainer c = extras.getParcelable("moe.shizuku.privileged.api.intent.extra.BINDER");
            if (c != null && c.binder != null && !c.binder.equals(Shizuku.getBinder())) {
                others.add(c.binder);
                if (App.get != null) App.get.connect();
            }
            return new Bundle();
        }
        return super.call(method, arg, extras);
    }

    /** Moves on to a service that has not been tried yet; its answer arrives through the usual listener. */
    static boolean next(String packageName) {
        for (IBinder b; (b = others.poll()) != null; ) if (b.pingBinder()) {
            Shizuku.onBinderReceived(b, packageName);
            return true;
        }
        return false;
    }
}
