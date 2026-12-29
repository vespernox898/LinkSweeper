package app.linksweeper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import app.linksweeper.core.CharacterPack;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** A character somebody else drew. It walks and collects like the Sweeper, only the pictures come from a pack. */
final class Puppet extends Sweeper {
    private static final String FILE = "character.zip";
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Rect from = new Rect();
    private static final RectF to = new RectF();
    private static CharacterPack pack;
    private static boolean looked;
    private static final Map<CharacterPack.Strip, Bitmap> pictures = new HashMap<>();

    private static File file(Context c) { return new File(c.getFilesDir(), FILE); }

    /** The pack in use, or null. */
    static synchronized CharacterPack pack(Context c) {
        if (looked) return pack;
        looked = true;
        if (file(c).exists()) try (FileInputStream in = new FileInputStream(file(c))) { pack = CharacterPack.read(in); decode(pack, pictures); }
        catch (Exception | OutOfMemoryError e) { pack = null; pictures.clear(); }
        return pack;
    }

    private static void decode(CharacterPack p, Map<CharacterPack.Strip, Bitmap> into) throws CharacterPack.Unusable {
        for (Map.Entry<String, CharacterPack.Strip> e : p.strips().entrySet()) {
            CharacterPack.Strip s = e.getValue();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap b = BitmapFactory.decodeByteArray(s.png(), 0, s.png().length, o);
            if (b == null || b.getWidth() != s.width() || b.getHeight() != s.height()) throw new CharacterPack.Unusable(e.getKey() + ".png cannot be decoded");
            into.put(s, b);
        }
    }

    /** Checks everything, pictures included, before the old pack is replaced. */
    static void install(Context c, byte[] zip) throws IOException, CharacterPack.Unusable {
        CharacterPack fresh = CharacterPack.read(new java.io.ByteArrayInputStream(zip));
        Map<CharacterPack.Strip, Bitmap> decoded = new HashMap<>();
        try { decode(fresh, decoded); } catch (OutOfMemoryError e) { throw new CharacterPack.Unusable("the pictures are too large"); }
        File part = new File(c.getFilesDir(), FILE + ".part");
        try (FileOutputStream out = new FileOutputStream(part)) { out.write(zip); }
        if (!part.renameTo(file(c))) { part.delete(); throw new IOException("not saved"); }
        synchronized (Puppet.class) { pack = fresh; pictures.clear(); pictures.putAll(decoded); looked = true; }
    }

    static synchronized void remove(Context c) { file(c).delete(); pack = null; pictures.clear(); looked = true; }

    /** What it says when the blocks are gone; null to use the app's own words. */
    static String words(Context c, int n) {
        CharacterPack p = pack(c);
        CharacterPack.Words w = p == null ? null : p.words(c.getResources().getConfiguration().getLocales().get(0).toLanguageTag());
        String s = w == null ? "" : n == 0 ? w.none() : w.done().replace("{n}", String.valueOf(n));
        return s.isEmpty() ? null : s;
    }

    @Override float reach() { return pack == null ? super.reach() : pack.mouthX(); }
    @Override float neck() { return pack == null ? super.neck() : pack.mouthY(); }
    @Override float tall() { return pack == null ? TALL : pack.height(); }

    @Override void paint(Canvas c, float walked, float puff, boolean walking, float clock, int[] dust) {
        CharacterPack p = pack;
        if (p == null) return;
        // The steps follow the ground covered, so the feet do not slide; the rest follows the clock
        String what = walking ? CharacterPack.WALK : puff > .3f ? CharacterPack.WORK : CharacterPack.REST;
        CharacterPack.Strip s = p.strip(what);
        frame(c, s, walking ? walked / 60 * p.fps() : clock * p.fps(), p.height(), 0);
    }

    /** One frame, its middle at 0; up: 0 stands on 0, 1 hangs down from 0. */
    private static synchronized void frame(Canvas c, CharacterPack.Strip s, float at, float height, int up) {
        Bitmap b = pictures.get(s);
        if (b == null) return;
        int w = s.width() / s.frames(), i = Math.floorMod((int) Math.floor(at), s.frames());
        float wide = Math.min(170, height * w / s.height()), high = wide * s.height() / w;
        from.set(i * w, 0, i * w + w, s.height());
        to.set(-wide / 2, up == 0 ? -high : 0, wide / 2, up == 0 ? 0 : high);
        c.drawBitmap(b, from, to, paint);
    }

    /** Below the rope, whose end is at 0,0; as tall as the others who hang there. */
    static void dangling(Canvas c, float legs, float clock, float height) {
        CharacterPack p = pack;
        if (p == null) return;
        c.save();
        c.rotate((float) -Math.toDegrees(legs) * .25f);
        c.translate(0, -5);
        frame(c, p.strip(CharacterPack.HANG), clock * p.fps(), height + 5, 1);
        c.restore();
    }

    /** Small, for the style page. */
    static final class Portrait extends Drawable {
        private final float density;
        Portrait(float density) { this.density = density; }
        @Override public void draw(Canvas c) {
            CharacterPack p = pack;
            if (p == null) return;
            c.save();
            c.translate(getBounds().right - 42 * density, getBounds().bottom - 6 * density);
            c.scale(density, density);
            frame(c, p.strip(CharacterPack.REST), 0, 66, 0);
            c.restore();
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
