package app.linksweeper;

import android.app.Application;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import app.linksweeper.core.Rules;
import app.linksweeper.core.ScanResult;
import app.linksweeper.core.Scrubber;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import rikka.shizuku.Shizuku;

public final class App extends Application {
    static final String ACTION_CLIP = "app.linksweeper.CLIP", ACTION_HELLO = "app.linksweeper.HELLO";
    static final String EXTRA_TEXT = "text", EXTRA_VERSION = "version", EXTRA_DAEMON = "daemon", EXTRA_SOURCE = "source", EXTRA_ROOT = "root";

    static App get;
    final Handler main = new Handler(Looper.getMainLooper());
    /** Checks copied text, so nothing slow may run here. */
    final ExecutorService work = Executors.newSingleThreadExecutor();
    /** Everything that waits for the network. */
    final ExecutorService net = Executors.newSingleThreadExecutor();
    private final java.util.concurrent.atomic.AtomicInteger rulesVersion = new java.util.concurrent.atomic.AtomicInteger();
    Store store;
    Popup popup;
    Runnable onStatus = () -> { };
    volatile boolean listening;
    private volatile Scrubber scrubber;
    volatile IClipDaemon daemon;
    private String lastText;
    private long lastTime;

    @Override public void onCreate() {
        super.onCreate();
        get = this;
        store = new Store(this);
        popup = new Popup(this);
        Shizuku.addBinderReceivedListenerSticky(this::connect);
        Shizuku.addBinderDeadListener(() -> { if (store.root()) return; listening = false; daemon = null; main.post(() -> onStatus.run()); });
        Shizuku.addRequestPermissionResultListener((code, result) -> connect());
        KeepAliveJob.schedule(this);
        AutoUpdate.arm(this, store); // a forced stop takes the alarm away
    }

    /** Built on first use and after every rule change. Not for the main thread. */
    synchronized Scrubber scrubber() throws Exception {
        Scrubber s = scrubber;
        if (s != null) return s;
        int version = rulesVersion.get();
        s = new Scrubber(Rules.load(store.officialRules(), store.extraRules(), store.customRules(), store.sharedRules()));
        scrubber = s;
        if (version != rulesVersion.get()) scrubber = null; // the rules changed while they were being read
        return s;
    }

    void rulesChanged() { rulesVersion.incrementAndGet(); scrubber = null; }

    static boolean shizukuRunning() { return Shizuku.pingBinder() && !Shizuku.isPreV11(); }

    static boolean shizukuGranted() {
        return shizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }

    void connect() {
        main.post(() -> {
            try {
                if (!store.active()) { listening = false; onStatus.run(); return; }
                if (store.root()) { connectRoot(false); return; }
                boolean ok = shizukuGranted();
                android.util.Log.i("LinkSweeper", "connect: granted=" + ok);
                if (ok) Shizuku.bindUserService(args(), connection);
                else if (Services.next(getPackageName())) return;
            } catch (Throwable t) { android.util.Log.w("LinkSweeper", "bind failed, will retry", t); }
            onStatus.run();
        });
    }

    /** 0 nothing yet, 1 waiting for the root manager, 2 refused. */
    volatile int rootState;

    /** Starts the listener through su, unless one of this version is still there. fresh: also when only its connection is missing. */
    void connectRoot(boolean fresh) {
        if (rootState == 1) return;
        if (daemon != null && daemon.asBinder().pingBinder() || !fresh && store.rootListener() && RootStart.alive(store.rootPid())) { listening = true; onStatus.run(); return; }
        listening = false;
        if (rootState == 2 && !fresh) { onStatus.run(); return; } // asked once, so it does not ask again by itself
        rootState = 1;
        onStatus.run();
        new Thread(() -> {
            boolean ok = RootStart.start(getApplicationInfo().sourceDir, Process.myUid());
            main.post(() -> { rootState = ok ? 0 : 2; onStatus.run(); });
        }, "root").start();
    }

    /** A listener started by su has reported itself or sent a link. */
    void adopt(IBinder binder, int pid) {
        if (binder == null || daemon != null && daemon.asBinder() == binder) return;
        try { binder.linkToDeath(() -> main.post(() -> { if (daemon != null && daemon.asBinder() == binder) { daemon = null; listening = false; onStatus.run(); } }), 0); }
        catch (android.os.RemoteException e) { return; }
        daemon = IClipDaemon.Stub.asInterface(binder);
        store.rootPid(pid);
        rootState = 0;
        listening = true;
        pushExclusions();
        onStatus.run();
    }

    /** Changes how the listener is started. The one that is running ends first. */
    void useRoot(boolean on) {
        stopListening();
        rootState = 0;
        store.root(on);
        connect();
    }

    /** Consent withdrawn: end the listener. One started through another service is ended by {@link ClipReceiver}. */
    void stopListening() {
        if (store.root()) {
            IClipDaemon d = daemon;
            daemon = null;
            listening = false;
            boolean there = d == null && store.rootListener() && RootStart.alive(store.rootPid());
            store.rootPid(0);
            if (d != null) try { d.destroy(); } catch (Exception ignored) { /* it ends while answering */ }
            else if (there) new Thread(() -> RootStart.stop(Process.myUid()), "root").start();
            return;
        }
        try { if (shizukuGranted()) Shizuku.unbindUserService(args(), connection, true); } catch (Throwable t) { android.util.Log.w("LinkSweeper", "unbind failed", t); }
        daemon = null;
        listening = false;
    }

    private Shizuku.UserServiceArgs args() {
        return new Shizuku.UserServiceArgs(new ComponentName(this, ClipDaemon.class))
                .daemon(true).processNameSuffix("clip").tag("clip").version(BuildConfig.VERSION_CODE).debuggable(false);
    }

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            daemon = IClipDaemon.Stub.asInterface(binder);
            pushExclusions();
            main.postDelayed(() -> { // the listener is attached on the daemon's main thread
                try { listening = daemon != null && daemon.isListening(); } catch (Exception e) { listening = false; }
                onStatus.run();
            }, 600);
        }

        @Override public void onServiceDisconnected(ComponentName name) { daemon = null; listening = false; onStatus.run(); }
    };

    void pushExclusions() {
        try {
            if (daemon == null && store.root() && store.active()) connectRoot(true); // it reports back, and then gets the list
            else if (daemon != null) daemon.start(new ArrayList<>(store.excluded()), Process.myUid() / 100_000);
        } catch (Exception ignored) { /* daemon gone; connect() will run again */ }
    }

    /** Checks copied text off the main thread and shows the popup only when there is something to say. */
    void handle(String text, String source, Runnable done) {
        long now = android.os.SystemClock.elapsedRealtime();
        // Two Shizuku-compatible services can each run a listener; one copy must give one popup.
        if (text.equals(lastText) && now - lastTime < 1500) { done.run(); return; }
        lastText = text;
        lastTime = now;
        store.checkedNow();
        scan(text, r -> {
            if (r != null && !store.justWrote(text)) {
                boolean risky = !Popup.alarms(this, r).isEmpty();
                if (!risky && r.mayClean(store.automatic())) popup.clean(r);
                else if (risky || r.isInteresting()) popup.show(r, source);
            }
            onStatus.run();
            done.run();
        });
    }

    /** Checks text on the worker and answers on the main thread; null when it could not be checked. */
    void scan(String text, java.util.function.Consumer<ScanResult> then) {
        work.execute(() -> {
            java.util.concurrent.atomic.AtomicBoolean finished = new java.util.concurrent.atomic.AtomicBoolean();
            main.postDelayed(() -> watch(finished, 7), 1000);
            ScanResult r = null;
            try { r = scrubber().scan(text); } catch (Throwable ignored) { /* leave the clipboard and the user alone */ }
            finished.set(true);
            ScanResult result = r;
            main.post(() -> then.accept(result));
        });
    }

    /**
     * A bad rule from a download can keep the matcher busy for good, and Java cannot interrupt it. After several
     * seconds the added sources are switched off, or without any the rules that came with the app are used again,
     * and the process restarts on the next copy.
     */
    private void watch(java.util.concurrent.atomic.AtomicBoolean finished, int left) {
        boolean added = !store.extraRules().isEmpty();
        if (finished.get() || !added && store.officialRules() == null) return;
        if (left > 0) { main.postDelayed(() -> watch(finished, left - 1), 1000); return; }
        if (added) store.disableSources(); else store.dropOfficialRules();
        Process.killProcess(Process.myPid());
    }

    static List<String> lines(String s) {
        List<String> out = new ArrayList<>();
        for (String l : s.split("\n")) if (!l.isBlank()) out.add(l.trim());
        return out;
    }
}
