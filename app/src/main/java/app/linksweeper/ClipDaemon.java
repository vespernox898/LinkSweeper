package app.linksweeper;

import android.annotation.SuppressLint;
import android.content.AttributionSource;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.system.Os;
import app.linksweeper.core.Scrubber;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs in a separate process started by Shizuku, as the shell user. Its only job is to notice that
 * the clipboard changed and hand text that contains a link to the app. It never writes, stores or sends anything.
 */
@SuppressLint({"PrivateApi", "DiscouragedPrivateApi", "BlockedPrivateApi"})
public final class ClipDaemon extends IClipDaemon.Stub {
    private static final int SHELL_UID = 2000;
    private static final String SHELL = "com.android.shell";
    private static final long UNUSED_MS = 30_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Set<String> excluded = Set.of();
    private volatile int userId, owner;
    private volatile boolean listening;
    /** Started by su, so nobody holds a connection to this process and it has to report itself. */
    private boolean root;
    private ClipboardManager clipboard;
    private String lastText;
    private long lastTime;

    /** Two services can each start one of these. The one the app never talks to would idle on as root, so it ends itself. */
    public ClipDaemon() {
        main.postDelayed(() -> { if (owner == 0) System.exit(0); }, UNUSED_MS);
    }

    /** Used instead of a service connection when su started this process. */
    void serve(int uid, int userId) {
        owner = uid;
        this.userId = userId;
        root = true;
        main.post(() -> {
            listen();
            try { if (listening) tell(new Intent(App.ACTION_HELLO)); }
            catch (Throwable t) { android.util.Log.e("LinkSweeper", "could not report", t); }
            if (!listening) System.exit(1);
        });
    }

    @Override public void destroy() { System.exit(0); }

    @Override public boolean isListening() { return listening; }

    @Override public boolean isOurs() {
        enforceApp();
        long id = clearCallingIdentity();
        try { return clipboard != null && clipboard.getPrimaryClipDescription() != null && BuildConfig.APPLICATION_ID.equals(source()); }
        finally { restoreCallingIdentity(id); }
    }

    @Override public void start(List<String> excludedPackages, int userId) {
        enforceApp();
        excluded = new HashSet<>(excludedPackages);
        this.userId = userId;
        main.post(this::listen);
    }

    /** The binder is only handed to the app that started this service; check anyway. */
    private void enforceApp() {
        int uid = getCallingUid();
        if (uid < Process.FIRST_APPLICATION_UID || owner != 0 && owner != uid) throw new SecurityException();
        owner = uid;
    }

    private void listen() {
        if (listening) return;
        try {
            // Started as root, give root up: shell is enough. Binder calls carry the main thread's uid.
            if (Os.getuid() == 0) { Os.setgid(SHELL_UID); Os.setuid(SHELL_UID); }
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object thread = at.getMethod("currentActivityThread").invoke(null);
            if (thread == null) thread = at.getMethod("systemMain").invoke(null);
            Context system = (Context) at.getMethod("getSystemContext").invoke(thread);
            Context shell = system.createPackageContext(SHELL, 0);
            java.lang.reflect.Constructor<ClipboardManager> make = ClipboardManager.class.getDeclaredConstructor(Context.class, Handler.class);
            make.setAccessible(true);
            clipboard = make.newInstance(new ShellContext(shell), main);
            clipboard.addPrimaryClipChangedListener(this::changed);
            listening = true;
        } catch (Throwable t) {
            android.util.Log.e("LinkSweeper", "listener not started", t);
        }
    }

    private void changed() {
        try {
            ClipDescription d = clipboard.getPrimaryClipDescription();
            if (d == null || !d.hasMimeType("text/*")) return;
            if (d.getExtras() != null && d.getExtras().getBoolean(ClipDescription.EXTRA_IS_SENSITIVE)) return;
            String source = source();
            if (source != null && (excluded.contains(source) || source.equals(BuildConfig.APPLICATION_ID))) return;
            ClipData clip = clipboard.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            CharSequence cs = clip.getItemAt(0).getText();
            if (cs == null || !Scrubber.mayMatter(cs)) return;
            String text = cs.toString();
            long now = System.nanoTime();
            if (text.equals(lastText) && now - lastTime < 1_000_000_000L) return; // some apps copy twice
            lastText = text;
            lastTime = now;
            deliver(text, source);
        } catch (Throwable t) {
            android.util.Log.e("LinkSweeper", "clip not handled: " + t.getClass().getSimpleName());
        }
    }

    private String source() {
        try {
            return (String) ClipboardManager.class.getMethod("getPrimaryClipSource").invoke(clipboard);
        } catch (Throwable t) {
            return null;
        }
    }

    private void deliver(String text, String source) throws Exception {
        tell(new Intent(App.ACTION_CLIP).putExtra(App.EXTRA_TEXT, text).putExtra(App.EXTRA_SOURCE, source));
    }

    /** Explicit broadcast to our own receiver. Reflection because this process is not a registered app. */
    private void tell(Intent i) throws Exception {
        Bundle self = new Bundle();
        self.putBinder(App.EXTRA_DAEMON, asBinder());
        i.setComponent(new ComponentName(BuildConfig.APPLICATION_ID, BuildConfig.APPLICATION_ID + ".ClipReceiver"))
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                .putExtras(self).putExtra(App.EXTRA_VERSION, BuildConfig.VERSION_CODE).putExtra(App.EXTRA_ROOT, root ? android.os.Process.myPid() : 0);
        Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        for (Method m : Class.forName("android.app.IActivityManager").getMethods()) {
            if (!m.getName().equals("broadcastIntentWithFeature")) continue;
            Class<?>[] types = m.getParameterTypes();
            Object[] args = new Object[types.length];
            int ints = 0;
            for (int k = 0; k < types.length; k++) {
                if (types[k] == Intent.class) args[k] = i;
                else if (types[k] == boolean.class) args[k] = false;
                else if (types[k] == int.class) { // resultCode, appOp (none), userId
                    args[k] = ints == 0 ? 0 : ints == 1 ? -1 : userId;
                    ints++;
                }
            }
            m.invoke(am, args);
            return;
        }
        throw new NoSuchMethodException("broadcastIntentWithFeature");
    }

    /** The system context reports itself as "android"; clipboard access is checked against the shell package. */
    private static final class ShellContext extends ContextWrapper {
        ShellContext(Context base) { super(base); }
        @Override public String getPackageName() { return SHELL; }
        @Override public String getOpPackageName() { return SHELL; }
        @Override public String getAttributionTag() { return null; }
        @Override public AttributionSource getAttributionSource() { return new AttributionSource.Builder(SHELL_UID).setPackageName(SHELL).build(); }
    }
}
