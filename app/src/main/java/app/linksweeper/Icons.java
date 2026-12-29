package app.linksweeper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import app.linksweeper.core.Coverage;
import app.linksweeper.core.Hash;
import app.linksweeper.core.Rules;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

/**
 * Site icons for the list of supported platforms. None ship with the app; they are downloaded when the user asks for
 * them and then kept on the device. The same public list is asked for on every phone. Sites that only the user's own
 * or shared rules mention are left out, so the requests say nothing about the user.
 */
final class Icons {
    private static final int BIGGEST = 512, STORED = 96;
    private static final Map<String, Bitmap> READY = new ConcurrentHashMap<>();

    private Icons() { }

    private static File file(Context c, String name) { return new File(new File(c.getFilesDir(), "icons"), Hash.sha256(name) + ".png"); }

    /** The stored icon, or null. */
    static Bitmap get(Context c, String name) {
        Bitmap b = READY.get(name);
        if (b == null) {
            File f = file(c, name);
            if (f.exists() && (b = BitmapFactory.decodeFile(f.getPath())) != null) READY.put(name, b);
        }
        return b;
    }

    static List<Coverage.Site> wanted(List<Coverage.Site> all) {
        List<Coverage.Site> out = new ArrayList<>();
        for (Coverage.Site s : all) if ((s.ownRule() || s.official() > 0 || s.onlyRedirects()) && Coverage.domain(s.name()) != null) out.add(s);
        return out;
    }

    private static final long MONTH = 30L * 24 * 3600 * 1000;

    /** Part of a rule update: asks for icons that are new or a month old. Never called when something is copied. */
    static void refresh(Context c, Store store) {
        if (!store.iconsWithRules() || store.localMode()) return;
        try {
            long old = System.currentTimeMillis() - MONTH;
            List<Coverage.Site> due = wanted(Coverage.of(Rules.load(store.officialRules(), store.extraRules(), "")));
            due.removeIf(s -> file(c, s.name()).lastModified() > old || none(c, s.name()).lastModified() > old);
            if (due.isEmpty() || load(c, store, due, n -> { }) == 0) return; // probably no connection, so try again next time
            for (Coverage.Site s : due) if (get(c, s.name()) == null) none(c, s.name()).createNewFile();
        } catch (InterruptedException e) { Thread.currentThread().interrupt();
        } catch (Exception ignored) { /* the letters stay */ }
    }

    /** Marks a site that had no icon, so it is not asked for at every update. */
    private static File none(Context c, String name) { return new File(file(c, name).getPath() + ".none"); }

    /** Blocks until all are done or a minute has passed; returns how many icons arrived. */
    static int load(Context c, Store store, List<Coverage.Site> sites, IntConsumer progress) throws InterruptedException {
        AtomicInteger done = new AtomicInteger(), got = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(6);
        for (Coverage.Site s : sites) pool.execute(() -> {
            if (!Thread.currentThread().isInterrupted() && one(c, store, s)) got.incrementAndGet();
            progress.accept(done.incrementAndGet());
        });
        pool.shutdown();
        if (!pool.awaitTermination(60, TimeUnit.SECONDS)) pool.shutdownNow();
        return got.get();
    }

    private static boolean one(Context c, Store store, Coverage.Site s) {
        String host = Coverage.domain(s.name());
        if (save(c, store, s.name(), "https://icons.duckduckgo.com/ip3/" + host + ".ico")) return true;
        return s.ownRule() && save(c, store, s.name(), "https://" + host + "/favicon.ico");
    }

    private static boolean save(Context c, Store store, String name, String url) {
        try {
            byte[] raw = Net.icon(url, store);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
            if (o.outWidth < 8 || o.outHeight < 8 || o.outWidth > BIGGEST || o.outHeight > BIGGEST) return false;
            Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (b == null) return false;
            int most = Math.max(b.getWidth(), b.getHeight());
            if (most > STORED) b = Bitmap.createScaledBitmap(b, Math.max(1, b.getWidth() * STORED / most), Math.max(1, b.getHeight() * STORED / most), true);
            File to = file(c, name), part = new File(to.getPath() + ".part");
            Files.createDirectories(to.getParentFile().toPath());
            try (FileOutputStream out = new FileOutputStream(part)) { if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) return false; }
            Files.move(part.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
            none(c, name).delete();
            READY.put(name, b);
            return true;
        } catch (Exception e) { return false; } // the letter stays
    }
}
