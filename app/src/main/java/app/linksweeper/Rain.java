package app.linksweeper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.PowerManager;
import android.os.SystemClock;
import java.util.Random;

/**
 * Code storm background: the names of real tracking parameters run down the screen and fade out. A light moves over
 * letters that stand still, so nothing flickers. It pauses out of sight and stays empty in battery saver or when
 * animations are off.
 */
final class Rain extends Drawable {
    private static final int FRAME = 66, TAIL = 15;
    private static final char[][] WORDS = words("utm_source ", "fbclid ", "gclid ", "igshid ", "spm_id_from ", "share_token ", "vd_source ", "xsec_token ", "ttclid ", "msclkid ", "mc_eid ", "?si= ");
    private static final Random random = new Random();
    /** Shared, so the storm goes on where it was when a screen is rebuilt. */
    private static float[] head = {}, speed;
    private static int[] word;
    private static boolean[] red;

    private final Context context;
    private final int back, first, rest;
    private final float cell, line;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable tick = this::tick;
    private boolean running;
    private long last;

    Rain(Context c, Theme t) {
        context = c;
        back = t.bg;
        first = t.tint(0xFFC9FFD8);
        rest = t.tint(0xFF23D160);
        super.setVisible(false, false); // a view only reports changes, so start hidden to be told when it is shown
        float dp = c.getResources().getDisplayMetrics().density;
        cell = 17 * dp;
        line = 17 * dp;
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextSize(13 * dp);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    private static char[][] words(String... s) { char[][] out = new char[s.length][]; for (int i = 0; i < s.length; i++) out[i] = s[i].toCharArray(); return out; }

    /** Forgets the storm, so it starts again from the top edge. */
    static void restart() { head = new float[0]; }

    @Override protected void onBoundsChange(Rect b) { if (b.width() > 0) fill(b); }

    private void fill(Rect b) {
        int n = (int) Math.ceil(b.width() / cell);
        if (head.length == n) return;
        head = new float[n];
        speed = new float[n];
        word = new int[n];
        red = new boolean[n];
        for (int i = 0; i < n; i++) { begin(i); head[i] = -random.nextInt(34); }
    }

    private static void begin(int i) {
        head[i] = -random.nextInt(26);
        speed[i] = 5 + random.nextFloat() * 7; // letters a second
        word[i] = random.nextInt(WORDS.length);
        red[i] = random.nextInt(10) == 0;
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        boolean run = visible && ValueAnimator.areAnimatorsEnabled() && !context.getSystemService(PowerManager.class).isPowerSaveMode();
        if (run != running) {
            running = run;
            unscheduleSelf(tick);
            if (run) { last = SystemClock.uptimeMillis(); scheduleSelf(tick, next(last)); }
        }
        return changed;
    }

    /** The nearest beat about one frame ahead; callbacks may come a little early, which must not add a frame. */
    private static long next(long now) { return (now + FRAME + FRAME / 2) / FRAME * FRAME; }

    private void tick() {
        if (!running || getCallback() == null) { running = false; return; }
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(now - last, 100) / 1000f, end = getBounds().height() / line + TAIL;
        last = now;
        for (int i = 0; i < head.length; i++) if ((head[i] += speed[i] * dt) > end) begin(i);
        invalidateSelf();
        scheduleSelf(tick, next(now));
    }

    @Override public void draw(Canvas c) {
        c.drawColor(back);
        if (!running) return;
        for (int i = 0; i < head.length; i++) {
            int top = (int) Math.floor(head[i]);
            char[] w = WORDS[word[i]];
            for (int k = 0; k < TAIL && top - k >= 0; k++) {
                float a = k == 0 ? .8f : .5f * (1 - k / (float) TAIL);
                paint.setColor(Theme.faded(red[i] ? 0xFFFF4D48 : k == 0 ? first : rest, a));
                c.drawText(w, (top - k) % w.length, 1, (i + .5f) * cell, (top - k + 1) * line, paint);
            }
        }
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
