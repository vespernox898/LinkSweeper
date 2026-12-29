package app.linksweeper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Surface;
import android.view.View;
import app.linksweeper.core.Blocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Gravity box: one block for every link cleaned today, with the icon of its app, in a pile that follows the way the
 * phone is held. It draws only while something moves, and listens to the motion sensor only while it can be seen.
 * In battery saver, or with animations off, the pile simply lies there.
 * In the sweeper and Christmas looks somebody comes to collect the blocks; there they just fall down and no sensor is read.
 */
final class Pile extends Drawable implements SensorEventListener {
    private static final float SIZE = 46, SHADOW = 1.35f;
    private static final int MOST = 30, FRAME = 16;
    private static final String OWN = "";
    /** Shared, so the pile stays as it lies when a screen is rebuilt. */
    private static final Blocks blocks = new Blocks(SIZE);
    private static final Crew cleaner = new Sweeper(), santa = new Santa(), puppet = new Puppet();
    private static final Map<String, Bitmap> faces = new HashMap<>();
    private static final Random random = new Random();
    private static boolean facesDark;
    private static long dropped;

    private final Context context;
    private final Theme t;
    private final Map<String, Integer> links;
    private final Bitmap shadow;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), back = new Paint(Paint.DITHER_FLAG);
    private final RectF spot = new RectF(-SIZE / 2, -SIZE / 2, SIZE / 2, SIZE / 2), under = new RectF(-SIZE / 2 * SHADOW, -SIZE / 2 * SHADOW, SIZE / 2 * SHADOW, SIZE / 2 * SHADOW);
    private final Runnable tick = this::tick;
    private final boolean sweeps;
    private final Crew crew;
    private boolean running, scheduled;
    private long last;
    private int foot, cards;
    /** How the phone is held, kept while screens are rebuilt. */
    private static float ax, ay = 9.8f, restX, restY = 9.8f;
    private static java.lang.ref.WeakReference<Pile> shown = new java.lang.ref.WeakReference<>(null);

    Pile(Context c, Theme t, Map<String, Integer> links) {
        context = c;
        this.t = t;
        this.links = links;
        sweeps = t.crewed();
        if (t.style.equals(Theme.CHARACTER)) Puppet.pack(c);
        crew = t.style.equals(Theme.CHRISTMAS) ? santa : t.style.equals(Theme.CHARACTER) ? puppet : cleaner;
        super.setVisible(false, false); // a view only reports changes, so start hidden to be told when it is shown
        if (facesDark != t.dark) { faces.clear(); facesDark = t.dark; }
        int px = Math.round(SIZE * SHADOW * t.density);
        shadow = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(t.dark ? 0x99000000 : 0x55302010);
        p.setMaskFilter(new BlurMaskFilter(t.dp(4), BlurMaskFilter.Blur.NORMAL));
        float edge = (SHADOW - 1) / 2 * SIZE * t.density;
        new Canvas(shadow).drawRoundRect(edge, edge, px - edge, px - edge, t.dp(11), t.dp(11), p);
    }

    /** The next pile falls in again from the top. */
    static void restart() { blocks.clear(); cleaner.reset(); santa.reset(); puppet.reset(); }

    /** A button of the bar was pressed: the blocks standing over it hop. */
    static void knock(View button) {
        int[] at = new int[2];
        button.getLocationInWindow(at);
        blocks.knock((at[0] + button.getWidth() / 2f) / button.getResources().getDisplayMetrics().density);
        dropped = SystemClock.uptimeMillis(); // on a table they come down again too
        Pile p = shown.get();
        if (p != null) p.start();
    }

    /** Height at the bottom that the bar and the system cover; the pile stands on it. */
    void floor(int px) { foot = px; place(); }

    /** Where the cards of the page end on the screen; they lie in front, so nothing worth reading goes behind them. */
    void cards(int px) {
        if (px == cards) return;
        cards = px;
        if (sweeps && crew.done()) invalidateSelf();
    }

    @Override protected void onBoundsChange(Rect b) {
        back.setShader(new LinearGradient(0, 0, 0, Math.max(1, b.height()), t.bg, shade(t.bg, t.dark ? .5f : .88f), Shader.TileMode.CLAMP));
        place();
    }

    private static int shade(int c, float f) { return Color.rgb((int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f)); }

    private void place() {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        blocks.size(b.width() / t.density, (b.height() - foot) / t.density);
        crew.floor = (b.height() - foot) / t.density;
        fill();
        if (running) start(); else if (isVisible()) settle();
        invalidateSelf();
    }

    /** Adds the blocks that are missing; starts again when there are too many, such as on a new day. */
    private void fill() {
        Map<String, Integer> want = new HashMap<>(), have = new HashMap<>();
        if (!sweeps) want.put(OWN, 1);
        for (int left = MOST - 1, before = 0; left > 0 && left != before; ) { // one each in turn, so that every app gets a place
            before = left;
            for (Map.Entry<String, Integer> e : links.entrySet()) if (left > 0 && want.getOrDefault(e.getKey(), 0) < e.getValue()) { want.merge(e.getKey(), 1, Integer::sum); left--; }
        }
        for (Blocks.Block b : blocks.all) have.merge(b.key, 1, Integer::sum);
        if (sweeps) crew.eaten.forEach((k, n) -> have.merge(k, n, Integer::sum));
        for (Map.Entry<String, Integer> e : have.entrySet()) if (e.getValue() > want.getOrDefault(e.getKey(), 0)) { restart(); have.clear(); break; }
        List<String> more = new ArrayList<>();
        for (Map.Entry<String, Integer> e : want.entrySet()) for (int i = have.getOrDefault(e.getKey(), 0); i < e.getValue(); i++) more.add(e.getKey());
        if (more.isEmpty()) return;
        Collections.shuffle(more, random);
        for (String key : more) blocks.drop(key, random.nextFloat(), random.nextFloat() * 6.28f);
        dropped = SystemClock.uptimeMillis();
    }

    private void settle() {
        if (sweeps && !getBounds().isEmpty()) crew.stand(getBounds().width() / t.density);
        for (int i = 0; i < 1500 && !blocks.asleep(); i++) blocks.step(1 / 60f, 0, 9.8f);
    }

    private boolean still() { return blocks.asleep() && (!sweeps || crew.resting() && blocks.all.isEmpty()); }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        boolean run = visible && ValueAnimator.areAnimatorsEnabled() && !context.getSystemService(PowerManager.class).isPowerSaveMode();
        if (run != running) {
            running = run;
            SensorManager m = context.getSystemService(SensorManager.class);
            if (run) {
                shown = new java.lang.ref.WeakReference<>(this);
                Sensor s = sweeps ? null : m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if (s != null) m.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME);
                start();
            } else {
                m.unregisterListener(this);
                unscheduleSelf(tick);
                scheduled = false;
            }
        }
        if (visible && !run) settle();
        return changed;
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (getCallback() == null) { setVisible(false, false); return; }
        // What the sensor feels is the push that holds the phone up; the pull is the other way, and y points down here
        float x = -e.values[0], y = e.values[1];
        switch (context.getDisplay().getRotation()) {
            case Surface.ROTATION_90 -> { float k = x; x = y; y = -k; }
            case Surface.ROTATION_180 -> { x = -x; y = -y; }
            case Surface.ROTATION_270 -> { float k = x; x = -y; y = k; }
            default -> { }
        }
        ax += (x - ax) * .4f;
        ay += (y - ay) * .4f;
        if (blocks.asleep() && Math.abs(ax - restX) + Math.abs(ay - restY) > 1.1f) { blocks.wake(); start(); }
    }

    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }

    private void start() {
        if (scheduled || !running || getBounds().isEmpty() || still()) return;
        scheduled = true;
        last = SystemClock.uptimeMillis();
        scheduleSelf(tick, last + FRAME);
    }

    private void tick() {
        scheduled = false;
        if (!running || getCallback() == null) return;
        long now = SystemClock.uptimeMillis();
        boolean fall = sweeps || now - dropped < 3500 && ax * ax + ay * ay < 9; // a phone on a table still gets its pile
        blocks.step(Math.min(now - last, 50) / 1000f, fall ? 0 : ax, fall ? 9.8f : ay);
        if (sweeps) crew.step(Math.min(now - last, 50) / 1000f, blocks, getBounds().width() / t.density, (getBounds().height() - foot) / t.density);
        last = now;
        invalidateSelf();
        if (still()) { restX = ax; restY = ay; return; }
        scheduled = true;
        scheduleSelf(tick, (now + FRAME + FRAME / 2) / FRAME * FRAME);
    }

    @Override public void draw(Canvas c) {
        c.drawRect(getBounds(), back);
        c.save();
        c.scale(t.density, t.density);
        for (int pass = 0; pass < 2; pass++) for (Blocks.Block b : blocks.all) {
            if (b.y < -SIZE) continue;
            c.save();
            c.translate(b.x, b.y + (pass == 0 ? 3 : 0)); // the light comes from above, however the block has turned
            c.rotate((float) Math.toDegrees(b.angle));
            c.drawBitmap(pass == 0 ? shadow : face(b.key), null, pass == 0 ? under : spot, paint);
            c.restore();
        }
        if (sweeps) crew(c);
        c.restore();
    }

    private void crew(Canvas c) {
        crew.draw(c, t.platformColors(), getBounds().width() / t.density);
        for (Crew.Gulp g : crew.gulps) {
            float k = g.at * g.at, size = 1 - .85f * k;
            c.save();
            c.translate(g.x + (crew.mouthX() - g.x) * k, g.y + (crew.mouthY() - g.y) * k);
            c.rotate((float) Math.toDegrees(g.angle) + 160 * k);
            c.scale(size, size);
            c.drawBitmap(face(g.key), null, spot, paint);
            c.restore();
        }
        if (!crew.done() || !blocks.all.isEmpty()) return;
        int n = crew.count();
        String s = n == 0 ? context.getString(new Ui(context, t).say(R.string.sweep_none)) : context.getResources().getQuantityString(new Ui(context, t).say(R.plurals.sweep_done), n, n);
        String own = t.style.equals(Theme.CHARACTER) ? Puppet.words(context, n) : null;
        if (own != null) s = own;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(13 * context.getResources().getConfiguration().fontScale);
        float w = p.measureText(s) + 24, mid, low, head = crew.floor - crew.tall(), free = cards / t.density;
        Path tail = new Path();
        if (head - 50 >= free) { // over the head
            mid = Math.min(crew.x, getBounds().width() / t.density - 14 - w / 2);
            low = head - 14;
            tail.moveTo(crew.x - 7, low - 1); tail.lineTo(crew.x + 7, low - 1); tail.lineTo(crew.x, low + 7);
        } else { // no room there, so beside it
            float edge = crew.x - 42;
            mid = edge - w / 2;
            low = head + 38;
            if (head + 6 < free || mid - w / 2 < 14) return;
            tail.moveTo(edge - 1, low - 23); tail.lineTo(edge - 1, low - 9); tail.lineTo(edge + 8, low - 16);
        }
        tail.close();
        p.setColor(t.button2);
        c.drawRoundRect(mid - w / 2, low - 32, mid + w / 2, low, 14, 14, p);
        c.drawPath(tail, p);
        p.setColor(t.fg);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, mid, low - 16 - (p.ascent() + p.descent()) / 2, p);
    }

    private Bitmap face(String key) { return faces.computeIfAbsent(key, this::make); }

    /** The app's own icon cut to a square block with a lit edge, or a letter in its chart colour. */
    private Bitmap make(String key) { return block(context, t, key, Math.round(SIZE * t.density)); }

    static Bitmap block(Context context, Theme t, String key, int n) {
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = n * .24f;
        Path cut = new Path();
        cut.addRoundRect(0, 0, n, n, r, r, Path.Direction.CW);
        Ui ui = new Ui(context, t);
        Drawable icon = key.equals(OWN) ? context.getApplicationInfo().loadIcon(context.getPackageManager()) : ui.appIcon(key);
        Bitmap site = icon == null ? Icons.get(context, key) : null;
        if (site != null) icon = new android.graphics.drawable.BitmapDrawable(context.getResources(), site);
        p.setColor(icon == null ? t.platformColors()[App.get.store.colour(key)] : t.dark ? 0xFF3A3F4A : 0xFFFFFFFF);
        c.drawPath(cut, p);
        c.save();
        c.clipPath(cut);
        if (icon instanceof AdaptiveIconDrawable a) {
            for (Drawable d : new Drawable[]{a.getBackground(), a.getForeground()}) if (d != null) { d.setBounds(-n / 4, -n / 4, n + n / 4, n + n / 4); d.draw(c); }
        } else if (icon != null) {
            icon.setBounds(n / 10, n / 10, n - n / 10, n - n / 10);
            icon.draw(c);
        } else {
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextSize(n * .46f);
            c.drawText(ui.letter(key), n / 2f, n / 2f - (p.ascent() + p.descent()) / 2, p);
        }
        p.setShader(new LinearGradient(0, 0, 0, n, new int[]{0x40FFFFFF, 0x0AFFFFFF, 0, 0x26000000}, new float[]{0, .3f, .6f, 1}, Shader.TileMode.CLAMP));
        p.setColor(Color.BLACK);
        c.drawRect(0, 0, n, n, p);
        c.restore();
        p.setShader(new LinearGradient(0, 0, 0, n, 0x99FFFFFF, 0x33000000, Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.STROKE);
        float w = t.density * 1.2f;
        p.setStrokeWidth(w);
        c.drawRoundRect(w / 2, w / 2, n - w / 2, n - w / 2, r - w / 2, r - w / 2, p);
        return b;
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
