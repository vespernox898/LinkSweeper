package app.linkscrub;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import java.util.function.IntConsumer;

/**
 * Bar of frosted glass with a drop of liquid on the current tab. The drop follows the thumb, bends what is
 * under it like a lens, and settles on the nearer tab. All lengths are in dp; the canvas is scaled once.
 */
@SuppressLint("ViewConstructor")
final class GlassDock extends Dock {
    private static final float BAR = 62, PAD = 30, SIDE = 16, GAP = 10, HEIGHT = BAR + 2 * PAD;

    /** Refraction needs Android 13; before that the drop is a plain translucent shape. */
    private static final boolean LENS = Build.VERSION.SDK_INT >= 33;

    private static final String SHADER = """
            uniform shader content;
            uniform float D, L, O, W;
            uniform float4 P, T;
            uniform float3 F, cText, cAcc, cGrn;
            float ss(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0.0, 1.0); return t * t * (3.0 - 2.0 * t); }
            float box(float2 p, float2 c, float2 h) { float2 q = abs(p - c) - h + h.y; return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - h.y; }
            float drop(float2 p) {
                float a = box(p, P.xy, P.zw), b = box(p, T.xy, T.zw), h = max(16.0 - abs(a - b), 0.0) / 16.0;
                return min(a, b) - h * h * 4.0;
            }
            float3 at(float2 p) { return float3(content.eval(clamp(p, float2(0.5), float2(W, 121.5)) * D).rgb); }
            half4 main(float2 xy) {
                float2 p = xy / D;
                float d = drop(p);
                if (d > 48.0) return half4(0.0);
                float halo = exp(-max(d, 0.0) / 15.0) * L * O * 0.26;
                float shade = exp(-max(drop(p - float2(0.0, 7.0)), 0.0) / 10.0) * L * O * 0.20;
                float oa = halo + shade * (1.0 - halo);
                float4 res = float4(cAcc * halo, oa) * (1.0 - ss(34.0, 48.0, d)) * ss(0.0, 14.0, p.y) * ss(122.0, 112.0, p.y);
                if (d < 1.0) {
                    float2 n = float2(drop(p + float2(0.6, 0.0)) - drop(p - float2(0.6, 0.0)), drop(p + float2(0.0, 0.6)) - drop(p - float2(0.0, 0.6)));
                    n /= max(length(n), 0.0001);
                    float rimK = clamp(1.0 + d / mix(12.0, 20.0, L), 0.0, 1.0);
                    float2 q = P.xy + (p - P.xy) / (1.0 + 0.13 * L);
                    float2 bend = n * rimK * rimK * rimK * mix(3.0, 30.0, L);
                    float3 c = float3(at(q + bend * 0.84).r, at(q + bend).g, at(q + bend * 1.18).b);
                    c = mix(c, cText, mix(0.13, 0.035, L));
                    float2 g = (p - F.xy) / 46.0;
                    c += mix(cAcc, float3(1.0), 0.45) * L * (0.17 * exp(-dot(g, g) * 1.6) + 0.08);
                    float a = dot(n, normalize(float2(-0.45 + F.z, -1.0)));
                    float edge = ss(2.4, 0.3, abs(d + 1.2)), soft = pow(rimK, 3.5);
                    float spec = pow(max(a, 0.0), 3.0) + 0.62 * pow(max(-a, 0.0), 4.0);
                    c += float3(edge * (0.10 + 0.75 * spec) * mix(0.45, 1.0, L) + soft * spec * 0.26 * L);
                    c += mix(cAcc, cGrn, 0.5 + 0.5 * n.x) * soft * 0.20 * L;
                    float cover = ss(0.7, -0.7, d) * O;
                    res = res * (1.0 - cover) + float4(clamp(c, 0.0, 1.0) * cover, cover);
                }
                return half4(res);
            }
            """;

    private final RenderNode scene = new RenderNode("scene"), frost = new RenderNode("frost"), lens = new RenderNode("lens");
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Drawable[] icons = new Drawable[4];
    private final String[] names = new String[4];
    private final RuntimeShader shader;
    private final float density;
    private View behind;
    private int lastScroll;

    private float width, left, barWidth, circle;
    // Springs: place, trailing part, lift, wobble and height of the drop
    private float x, v, goal, tx, tv, lift, liftV, wob, wobV, y, yv, pull, light, shown = 1;
    private boolean held, circleDown, placed, moving;
    private int near;
    private long last;

    GlassDock(Context c, Theme t, int tab, IntConsumer pick) {
        super(c, t, tab, pick);
        density = t.density;
        near = tab;
        setWillNotDraw(false);
        for (int i = 0; i < 4; i++) {
            icons[i] = c.getDrawable(ICONS[i]).mutate();
            names[i] = c.getString(NAMES[i]);
            // Invisible targets for screen readers and keyboards; touches are handled by the bar itself.
            int index = i;
            View target = new View(c);
            target.setContentDescription(names[i]);
            target.setFocusable(true);
            target.setOnClickListener(w -> { if (index != this.tab) { select(index); pick.accept(index); } });
            addView(target);
        }
        label.setTextAlign(Paint.Align.CENTER);
        label.setTextSize(11.5f * c.getResources().getDisplayMetrics().scaledDensity / density);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(1.1f);
        frost.setRenderEffect(RenderEffect.createBlurEffect(t.dp(9), t.dp(9), Shader.TileMode.CLAMP));
        shader = LENS ? new RuntimeShader(SHADER) : null;
        if (LENS) {
            shader.setFloatUniform("D", density);
            colour("cText", t.fg);
            colour("cAcc", t.accent);
            colour("cGrn", 0xFF43B883);
        }
    }

    private void colour(String name, int c) { shader.setFloatUniform(name, Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f); }

    @Override int room() { return t.dp(BAR + 24); }
    @Override void behind(View v) { behind = v; invalidate(); }
    @Override void bottomInset(int px) { ((LayoutParams) getLayoutParams()).bottomMargin = Math.max(px - t.dp(PAD - 6), t.dp(12 - PAD)); requestLayout(); }

    @Override void select(int i) {
        tab = near = i;
        if (i < 3) goal = middle(i);
        for (int k = 0; k < getChildCount(); k++) getChildAt(k).setSelected(k == i);
        wake();
    }

    // Redraw when what lies under the glass changes
    private final ViewTreeObserver.OnPreDrawListener watch = () -> {
        if (behind != null && (behind.isDirty() || behind.getScrollY() != lastScroll)) invalidate();
        return true;
    };
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); getViewTreeObserver().addOnPreDrawListener(watch); }
    @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(watch); super.onDetachedFromWindow(); }

    @Override protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        setMeasuredDimension(MeasureSpec.getSize(w), t.dp(HEIGHT));
    }

    @Override protected void onLayout(boolean changed, int l, int top, int r, int b) {
        width = (r - l) / density;
        float total = Math.min(width - 2 * SIDE, 480);
        left = (width - total) / 2;
        barWidth = total - BAR - GAP;
        circle = left + total - BAR / 2;
        for (int i = 0; i < 4; i++) {
            float mid = i < 3 ? middle(i) : circle, half = i < 3 ? barWidth / 6 : BAR / 2;
            getChildAt(i).layout(t.dp(mid - half), t.dp(PAD), t.dp(mid + half), t.dp(PAD + BAR));
        }
        shape.reset();
        shape.addRoundRect(left, PAD, left + barWidth, PAD + BAR, BAR / 2, BAR / 2, Path.Direction.CW);
        shape.addCircle(circle, PAD + BAR / 2, BAR / 2, Path.Direction.CW);
        rim.setShader(new LinearGradient(0, PAD, 0, PAD + BAR, t.dark ? 0x5CFFFFFF : 0x24000000, t.dark ? 0x1EFFFFFF : 0x14000000, Shader.TileMode.CLAMP));
        if (!placed || changed) { placed = true; goal = middle(Math.min(tab, 2)); rest(); }
    }

    private float middle(int i) { return left + barWidth * (i + .5f) / 3; }
    private int nearest(float p) { return Math.max(0, Math.min(2, (int) Math.floor((p - left) / (barWidth / 3)))); }
    private static float clamp(float n, float a, float b) { return Math.max(a, Math.min(b, n)); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        float px = e.getX() / density, py = e.getY() / density;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                if (py < PAD - 4 || py > PAD + BAR + 8) return false;
                circleDown = Math.abs(px - circle) <= BAR / 2 + 4;
                if (circleDown) return true;
                if (px < left || px > left + barWidth) return false;
                held = true;
                if (tab == 3) { x = tx = clamp(px, middle(0), middle(2)); v = tv = 0; }
                near = -1;
                follow(px, py);
            }
            case MotionEvent.ACTION_MOVE -> { if (held) follow(px, py); }
            case MotionEvent.ACTION_UP -> {
                if (held) { held = false; choose(nearest(goal)); }
                else if (circleDown && Math.abs(px - circle) <= BAR / 2 + 12 && py > 0) { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); choose(3); }
                circleDown = false;
            }
            case MotionEvent.ACTION_CANCEL -> { if (held) { held = false; select(tab); } circleDown = false; }
            default -> { }
        }
        return true;
    }

    private void follow(float px, float py) {
        goal = clamp(px, middle(0), middle(2));
        pull = clamp((py - PAD - BAR / 2) * .16f, -6, 6);
        int n = nearest(goal);
        if (n != near) { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); near = n; }
        wake();
    }

    private void choose(int i) {
        boolean other = i != tab;
        select(i);
        if (other) pick.accept(i);
    }

    private void wake() {
        if (!held && !ValueAnimator.areAnimatorsEnabled()) { rest(); invalidate(); return; }
        if (!moving) { moving = true; last = 0; }
        postInvalidateOnAnimation();
    }

    private void rest() {
        x = tx = light = goal;
        v = tv = lift = liftV = wob = wobV = y = yv = 0;
        shown = tab == 3 ? 0 : 1;
        moving = false;
    }

    private void step() {
        long now = getDrawingTime();
        float dt = last == 0 ? .008f : clamp((now - last) / 1000f, .001f, .034f);
        last = now;
        int n = 6;
        float q = dt / n, up = held ? 1 : 0, show = tab == 3 && !held ? 0 : 1;
        for (int i = 0; i < n; i++) {
            float acc = (goal - x) * (held ? 620 : 250) - v * (held ? 34 : 20);
            v += acc * q; x += v * q;
            tv += ((x - tx) * 230 - tv * 19) * q; tx += tv * q;
            liftV += ((up - lift) * (held ? 300 : 150) - liftV * (held ? 17 : 15)) * q; lift += liftV * q;
            wobV += (-wob * 330 - wobV * 11 - acc * .0096f * (v < 0 ? -1 : 1)) * q; wob = clamp(wob + wobV * q, -.16f, .16f);
            yv += (((held ? pull : 0) - y) * 320 - yv * 17) * q; y += yv * q;
        }
        light += ((held ? goal : x) - light) * Math.min(1, dt * 18);
        shown += (show - shown) * Math.min(1, dt * 12);
        boolean still = Math.abs(goal - x) + Math.abs(x - tx) + Math.abs((held ? pull : 0) - y) < .3f && Math.abs(v) + Math.abs(tv) < 3
                && Math.abs(up - lift) + Math.abs(liftV) * .05f < .006f && Math.abs(wob) + Math.abs(wobV) * .05f < .003f && Math.abs(show - shown) < .005f;
        if (!still) postInvalidateOnAnimation();
        else if (held) moving = false;
        else rest();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (behind == null || !canvas.isHardwareAccelerated()) return;
        if (moving) step();
        lastScroll = behind.getScrollY();
        int w = getWidth(), h = getHeight();
        RecordingCanvas r = begin(scene, w, h);
        r.translate(-getLeft() - behind.getScrollX(), -getTop() - lastScroll);
        behind.draw(r);
        scene.endRecording();
        r = begin(frost, w, h);
        r.drawRenderNode(scene);
        frost.endRecording();
        bar(canvas, false);
        if (shown < .004f) return;

        float s = clamp(Math.abs(v) / 3400, 0, .24f) + wob, up = clamp(lift, -.25f, 1.35f);
        float a = (barWidth / 6 - 4) * (1 + .07f * up) * (1 + s), b = (27 + 8.5f * up) * (1 - s * .62f), tail = clamp(tx - x, -34, 34), cy = PAD + BAR / 2;
        if (!LENS) {
            paint.setColor(Theme.faded(t.fg, .14f * shown));
            canvas.save();
            canvas.scale(density, density);
            canvas.drawRoundRect(x - a, cy + y - b, x + a, cy + y + b, b, b, paint);
            icons(canvas, true, x - a, x + a);
            canvas.restore();
            return;
        }
        float tb = b * (1 - .0085f * Math.abs(tail));
        shader.setFloatUniform("W", width - .5f);
        shader.setFloatUniform("P", x, cy + y, Math.max(a, b), b);
        shader.setFloatUniform("T", x + tail * .72f, cy + y * .6f, Math.max(a * .94f, tb), tb);
        shader.setFloatUniform("F", light, cy + y, clamp(v / 1500, -.8f, .8f));
        shader.setFloatUniform("L", clamp(lift, 0, 1));
        shader.setFloatUniform("O", shown);
        r = begin(lens, w, h);
        r.drawRenderNode(scene);
        bar(r, true);
        lens.endRecording();
        lens.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"));
        canvas.drawRenderNode(lens);
    }

    private static RecordingCanvas begin(RenderNode n, int w, int h) { n.setPosition(0, 0, w, h); return n.beginRecording(w, h); }

    /** The glass itself with its icons; inDrop gives the colours seen through the drop. */
    private void bar(Canvas c, boolean inDrop) {
        c.save();
        c.scale(density, density);
        c.save();
        c.clipPath(shape);
        c.save();
        c.scale(1 / density, 1 / density);
        c.drawRenderNode(frost);
        c.restore();
        c.drawColor(t.vivid ? (t.dark ? 0x9A1B2436 : 0x9CF4F7FC) : t.dark ? 0xB02A2A2D : 0xB4FFFFFF);
        c.restore();
        c.drawPath(shape, rim);
        icons(c, inDrop, 0, 0);
        c.restore();
    }

    private void icons(Canvas c, boolean inDrop, float from, float to) {
        for (int i = 0; i < 4; i++) {
            float cx = i < 3 ? middle(i) : circle, top = PAD + (i < 3 ? 8 : 19);
            if (to > from && (cx < from || cx > to)) continue;
            int color = i == 3 ? tab == 3 && !held ? t.accent : t.muted : inDrop ? t.accent : t.muted;
            icons[i].setTint(color);
            c.save();
            c.translate(cx - 12, top);
            c.scale(1 / density, 1 / density);
            icons[i].setBounds(0, 0, t.dp(24), t.dp(24));
            icons[i].draw(c);
            c.restore();
            if (i == 3) continue;
            label.setColor(color);
            c.drawText(names[i], cx, PAD + 48, label);
        }
    }
}
