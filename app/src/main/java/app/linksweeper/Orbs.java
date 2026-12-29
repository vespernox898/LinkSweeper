package app.linksweeper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.PowerManager;
import android.os.SystemClock;

/**
 * Colourful background: soft balls drifting behind the frosted cards. The softness is a gradient, not a live blur,
 * and nothing is allocated while it moves. It runs at 30 frames a second only while it can be seen, and stands
 * still in battery saver or when animations are off.
 */
final class Orbs extends Drawable {
    private static final int FRAME = 33;
    private static final int[] DARK = {0xFF1D5CB8, 0xFF6A35B0, 0xFF0B706A, 0xFF9A2F6C, 0xFF8A5316}, LIGHT = {0xFF9CC8FF, 0xFFDCC0FF, 0xFFB2EDDE, 0xFFFFC4DC, 0xFFFFDDB0};
    /** Shared, so the balls carry on where they were when a screen is rebuilt. */
    private static final Drift drift = new Drift();

    private final Context context;
    private final int back;
    private final Paint[] paints = new Paint[drift.count];
    private final Runnable tick = this::tick;
    private boolean running;
    private long last;

    Orbs(Context c, int back, boolean dark) {
        context = c;
        this.back = back;
        super.setVisible(false, false); // a view only reports changes, so start hidden to be told when it is shown
        int[] colors = dark ? DARK : LIGHT;
        for (int i = 0; i < paints.length; i++) {
            int k = colors[i];
            paints[i] = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            paints[i].setShader(new RadialGradient(0, 0, 1, new int[]{Theme.faded(k, .95f), Theme.faded(k, .86f), Theme.faded(k, .42f), Theme.faded(k, .1f), Theme.faded(k, 0)}, new float[]{0, .45f, .7f, .87f, 1}, Shader.TileMode.CLAMP));
        }
    }

    @Override protected void onBoundsChange(Rect b) { drift.size(b.width(), b.height()); }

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
        drift.step(Math.min(now - last, 100) / 1000f);
        last = now;
        invalidateSelf();
        scheduleSelf(tick, next(now));
    }

    @Override public void draw(Canvas c) {
        c.drawColor(back);
        for (int i = 0; i < drift.count; i++) {
            c.save();
            c.translate(drift.x[i], drift.y[i]);
            c.scale(drift.r[i], drift.r[i]);
            c.drawCircle(0, 0, 1, paints[i]);
            c.restore();
        }
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
