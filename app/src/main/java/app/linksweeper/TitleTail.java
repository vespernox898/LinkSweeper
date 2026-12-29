package app.linksweeper;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.PowerManager;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import java.util.Random;

/**
 * The title on the home page, drawn as a link. A tracking tail slides out behind the name, a light sweeps it off
 * letter by letter, and the clean link is underlined. Without animations only the underlined name is left.
 */
final class TitleTail extends TextView {
    private static final String[] TAILS = {"?utm_source=share", "?igsh=MWx0c2Vj", "?vd_source=7f3a9c", "?fbclid=IwAR0kQ", "?si=Q8xKf2Lw"};
    private static final int OUT = 420, SWEEP = 950, SWEPT = 1750, LINE = 2150, END = 2350, FALL = 520;
    private static int turn = new Random().nextInt(TAILS.length);

    private final Paint tail = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final int ink, glow;
    private View[] aside = {};
    private ValueAnimator run;
    private Runnable done;
    private String text = "";
    private float at = END;

    TitleTail(Context c, Theme t) {
        super(c);
        dp = t.density;
        ink = t.danger;
        glow = t.accent;
        tail.setTypeface(Typeface.MONOSPACE);
        tail.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 14, c.getResources().getDisplayMetrics()));
        line.setColor(glow);
        line.setStrokeWidth(2 * dp);
        line.setStrokeCap(Paint.Cap.ROUND);
        setMaxLines(1);
        setOnClickListener(v -> { Haptics.tick(); play(); });
    }

    /** These make room for the tail and come back when it is gone. */
    void aside(View... views) { aside = views; }

    /** Plays by itself shortly after the page appears; done is called only if it was seen to the end. */
    void greet(Runnable done) {
        this.done = done;
        postDelayed(this::play, 450);
    }

    void play() {
        stop();
        if (!isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled() || getContext().getSystemService(PowerManager.class).isPowerSaveMode()) return;
        float room = ((View) getParent()).getWidth() - getLeft() - nameEnd() - 6 * dp;
        text = TextUtils.ellipsize(TAILS[turn++ % TAILS.length], new android.text.TextPaint(tail), room, TextUtils.TruncateAt.END).toString();
        if (text.length() < 4) return;
        for (View v : aside) v.setAlpha(0);
        run = ValueAnimator.ofFloat(0, END).setDuration(END);
        run.setInterpolator(null);
        run.addUpdateListener(a -> { at = (float) a.getAnimatedValue(); invalidate(); });
        run.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (at >= END && done != null) done.run();
                rest();
            }
        });
        run.start();
    }

    private void stop() {
        if (run != null) run.cancel(); // ends in rest()
        run = null;
    }

    private void rest() {
        at = END;
        for (View v : aside) v.animate().alpha(1).setDuration(260).start();
        invalidate();
    }

    private float nameEnd() { return getPaddingLeft() + getPaint().measureText(getText().toString()); }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float start = getPaddingLeft(), end = nameEnd(), base = getBaseline();
        float drawn = ease((at - SWEPT) / (LINE - SWEPT));
        if (drawn > 0) c.drawLine(start, base + 6 * dp, start + (end - start) * drawn, base + 6 * dp, line);
        if (at >= END) return;

        float x0 = end + 2 * dp, width = tail.measureText(text), step = width / text.length();
        float shift = -width * (1 - ease(at / OUT)), broom = x0 + width * (1 - (at - SWEEP) / (SWEPT - SWEEP));
        c.save();
        c.clipRect(x0, -20 * dp, x0 + width + 40 * dp, getHeight() + 40 * dp); // it comes out from behind the name
        for (int i = 0; i < text.length(); i++) {
            float x = x0 + i * step + shift, hit = SWEEP + (SWEPT - SWEEP) * (1 - (i + 0.5f) / text.length()), gone = (at - hit) / FALL;
            if (gone >= 1) continue;
            tail.setColor(ink);
            if (gone <= 0) { c.drawText(text, i, i + 1, x, base, tail); continue; }
            int way = i * 7 % 5 - 2; // each letter tumbles its own way, the same on every frame
            tail.setAlpha((int) (255 * (1 - gone) * (1 - gone)));
            c.save();
            c.translate(x + step / 2 + (10 + way * 3) * dp * gone, base - 14 * dp * gone + 34 * dp * gone * gone);
            c.rotate(way * 50 * gone + 25 * gone);
            c.drawText(text, i, i + 1, -step / 2, 0, tail);
            c.restore();
        }
        c.restore();
        if (at > SWEEP && at < SWEPT) {
            light.setShader(new LinearGradient(broom, 0, broom + 26 * dp, 0, glow & 0xFFFFFF | 0x66000000, glow & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(broom, base - 19 * dp, broom + 26 * dp, base + 7 * dp, light);
            c.drawLine(broom, base - 19 * dp, broom, base + 7 * dp, line);
        }
    }

    private static float ease(float f) {
        f = Math.max(0, Math.min(1, f));
        return 1 - (1 - f) * (1 - f) * (1 - f);
    }

    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
}
