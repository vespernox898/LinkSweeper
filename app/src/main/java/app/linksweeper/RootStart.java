package app.linksweeper;

import android.os.Looper;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * The other way to run the listener, for phones with root: su starts this class instead of Shizuku. The listener is
 * the same one, and it gives root up for the shell identity before it touches the clipboard.
 */
public final class RootStart {
    private RootStart() { }

    /** Runs in the process that su starts. */
    public static void main(String[] args) {
        Looper.prepareMainLooper();
        ClipDaemon d = new ClipDaemon();
        d.serve(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
        Looper.loop();
    }

    private static String name(int uid) { return "linksweeper_clip_" + uid; }

    private static String stopScript(int uid) { return "for p in $(pidof " + name(uid) + "); do kill $p; done"; }

    /** Asks the root manager and starts a fresh listener; false when root was refused or is not there. Waits for the user. */
    static boolean start(String apk, int uid) {
        if (apk.indexOf('\'') >= 0) return false;
        return su(stopScript(uid) + "; CLASSPATH='" + apk + "' setsid app_process /system/bin --nice-name=" + name(uid) + " " + RootStart.class.getName()
                + " " + uid + " " + uid / 100_000 + " </dev/null >/dev/null 2>&1 &");
    }

    static void stop(int uid) { su(stopScript(uid)); }

    private static boolean su(String script) {
        java.lang.Process p = null;
        try {
            // The uid is asked for first, because some su programs report success after a refusal
            p = new ProcessBuilder("su", "-c", "[ \"$(id -u)\" = 0 ] || exit 1; " + script).redirectErrorStream(true).redirectOutput(new java.io.File("/dev/null")).start();
            p.getOutputStream().close();
            return p.waitFor(90, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException e) { return false; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        finally { if (p != null) p.destroy(); }
    }

    /** Whether a process is there; signal 0 only asks, and being refused is an answer too. */
    static boolean alive(int pid) {
        if (pid <= 0) return false;
        try { Os.kill(pid, 0); return true; } catch (ErrnoException e) { return e.errno != OsConstants.ESRCH; }
    }
}
