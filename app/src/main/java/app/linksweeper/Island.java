package app.linksweeper;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * Popup at the top of the screen. It grows out of the camera hole into a small capsule, and the capsule opens
 * into the full card. The window is only as large as what is drawn, so the app underneath keeps its touches.
 * Lengths are in pixels and in screen coordinates.
 */
@SuppressLint("ViewConstructor")
final class Island extends FrameLayout {
    private enum State { HIDDEN, PILL, CARD }

    private final WindowManager wm;
    private final WindowManager.LayoutParams window;
    private final Theme t;
    private final boolean fromHole, liquid, wraps;
    private final int fill;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path(), neck = new Path();
    private final RectF hole = new RectF(), aim = new RectF(), now = new RectF();
    private final int screenWidth, screenHeight, topEdge, pillHeight, below;

    // Springs for centre, top, width, height and corner; the width follows later, which makes the drop fall first
    private final float[] at = new float[5], speed = new float[5], goal = new float[5];
    private View pill, card;
    private float pillAlpha, cardAlpha;
    private State state = State.HIDDEN;
    private boolean moving;
    /** Where the window really is; it changes one frame after {@link #place} asks for it. */
    private int originX, originY;
    private long last;
    private Runnable gone;

    static Island create(Context app, Theme t, boolean fromHole) {
        OverStatusBar over = OverStatusBar.running;
        return new Island(fromHole && over != null ? over : app, t, fromHole, fromHole && over != null);
    }

    private Island(Context c, Theme t, boolean fromHole, boolean mayCover) {
        super(c);
        this.t = t;
        this.fromHole = fromHole;
        liquid = t.style.equals(Theme.GLASS);
        fill = fromHole ? 0xFF000000 : liquid ? t.dark ? 0xF51C1C1E : 0xF7FFFFFF : t.card;
        setWillNotDraw(false);
        wm = c.getSystemService(WindowManager.class);
        Rect screen = wm.getMaximumWindowMetrics().getBounds();
        screenWidth = screen.width();
        screenHeight = screen.height();
        android.graphics.Insets bars = wm.getMaximumWindowMetrics().getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout());
        wraps = findHole(c, screenWidth, hole) && mayCover;
        int under = Math.max(bars.top, Math.round(hole.bottom)) + t.dp(4);
        pillHeight = wraps ? Math.max(Math.round(hole.height()) + t.dp(10), Math.min(t.dp(44), Math.round(2 * (hole.centerY() - t.dp(2))))) : t.dp(44);
        topEdge = wraps ? Math.max(0, Math.round(hole.centerY() - pillHeight / 2f)) : under;
        below = wraps ? Math.max(0, Math.round(hole.bottom) + t.dp(2) - topEdge) : 0;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1, t.dp(1)));
        window = overlay();
        window.width = window.height = 1;
        if (wraps) window.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
    }

    /** A window over other apps, placed from the top left corner of the screen. */
    static WindowManager.LayoutParams overlay() {
        WindowManager.LayoutParams w = new WindowManager.LayoutParams(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
        w.gravity = Gravity.TOP | Gravity.LEFT;
        w.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        w.setFitInsetsTypes(0);
        w.setTitle("LinkSweeper");
        // The system would slide the window after every resize; what is inside already moves by itself
        if (android.os.Build.VERSION.SDK_INT >= 34) { w.setCanPlayMoveAnimation(false); return w; }
        try { // same switch, not public before Android 14
            java.lang.reflect.Field flags = WindowManager.LayoutParams.class.getField("privateFlags");
            flags.setInt(w, flags.getInt(w) | 0x40);
        } catch (ReflectiveOperationException ignored) { /* the slide is only cosmetic */ }
        return w;
    }

    /** Fills out with the hole or notch at the top edge; without one it is an empty spot in the middle of that edge. */
    static boolean findHole(Context c, int screenWidth, RectF out) {
        out.set(screenWidth / 2f, 0, screenWidth / 2f, 0);
        DisplayCutout cut = c.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY).getCutout();
        if (cut == null || cut.getBoundingRectTop().isEmpty()) return false;
        Rect box = cut.getBoundingRectTop();
        out.set(box);
        Path path = cut.getCutoutPath();
        if (path != null) { // the box reaches up to the edge, the path follows the real outline
            RectF exact = new RectF();
            path.computeBounds(exact, true);
            if (!exact.isEmpty() && RectF.intersects(exact, new RectF(box))) out.set(exact);
        }
        return true;
    }

    /** True on phones whose hole or notch sits in the middle, where an island looks right. */
    static boolean suits(Context c) {
        int w = c.getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds().width();
        RectF r = new RectF();
        return findHole(c, w, r) && Math.abs(r.centerX() - w / 2f) < w * .08f;
    }

    /** Puts in new content and moves to it from wherever the shape is now. */
    void show(View newPill, View newCard, boolean open) {
        boolean first = state == State.HIDDEN && pill == null;
        removeAllViews();
        pill = newPill;
        card = newCard;
        addView(pill);
        if (card != null) addView(card);
        int cardWidth = Math.min(screenWidth - t.dp(24), t.dp(460));
        pill.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(pillHeight, MeasureSpec.EXACTLY));
        if (card != null) card.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(screenHeight - topEdge - t.dp(60), MeasureSpec.AT_MOST));
        if (first) start();
        state = open && card != null ? State.CARD : State.PILL;
        go();
        if (first) wm.addView(this, window);
    }

    /** Width to keep free in the middle of the capsule for the hole, or 0 when the capsule sits below it. */
    int holeGap() { return wraps ? Math.round(hole.width()) + t.dp(12) : 0; }

    /** Extra space the card needs at its top so nothing hides behind the hole. */
    int cardInset() { return below; }

    boolean isOpen() { return state == State.CARD; }

    void open() { if (state == State.PILL && card != null) { state = State.CARD; go(); } }

    /** Shrinks back to where it came from, then removes the window. */
    void leave(Runnable then) {
        if (state == State.HIDDEN) return;
        state = State.HIDDEN;
        gone = then;
        go();
    }

    void remove() {
        state = State.HIDDEN;
        moving = false;
        if (isAttachedToWindow()) wm.removeViewImmediate(this);
    }

    private void start() {
        target(State.HIDDEN);
        System.arraycopy(goal, 0, at, 0, 5);
        measureShape();
    }

    private void target(State s) {
        View v = s == State.CARD ? card : pill;
        float w = v.getMeasuredWidth(), h = v.getMeasuredHeight(), cx = hole.centerX(), top = topEdge, r = s == State.CARD ? t.dp(t.radius) : h / 2;
        if (s == State.HIDDEN) {
            if (fromHole) { w = Math.max(hole.width(), t.dp(6)); h = Math.max(hole.height(), t.dp(6)); top = hole.isEmpty() ? -h : hole.top; r = Math.min(w, h) / 2; }
            else { w *= .7f; top = -h - t.dp(4); }
        } else if (!fromHole) cx = screenWidth / 2f;
        float side = w / 2 + t.dp(12);
        if (s != State.HIDDEN) cx = Math.max(side, Math.min(screenWidth - side, cx));
        goal[0] = cx; goal[1] = top; goal[2] = w; goal[3] = h; goal[4] = r;
        aim.set(cx - w / 2, top, cx + w / 2, top + h);
    }

    private void go() {
        target(state);
        if (!ValueAnimator.areAnimatorsEnabled()) { settle(); return; }
        // Room for the whole movement, including the overshoot
        RectF room = new RectF(now);
        room.union(aim);
        if (fromHole && state != State.CARD) room.union(hole);
        room.inset(-t.dp(14), -t.dp(14));
        place(room);
        if (!moving) { moving = true; last = 0; }
        postInvalidateOnAnimation();
    }

    private void place(RectF r) {
        Rect out = new Rect();
        r.roundOut(out);
        if (out.top < 0) out.top = 0;
        if (window.x == out.left && window.y == out.top && window.width == out.width() && window.height == out.height()) return;
        window.x = out.left;
        window.y = out.top;
        window.width = out.width();
        window.height = out.height();
        if (isAttachedToWindow()) wm.updateViewLayout(this, window);
        requestLayout();
    }

    private void settle() {
        System.arraycopy(goal, 0, at, 0, 5);
        java.util.Arrays.fill(speed, 0);
        moving = false;
        pillAlpha = state == State.PILL ? 1 : 0;
        cardAlpha = state == State.CARD ? 1 : 0;
        measureShape();
        if (state == State.HIDDEN) {
            Runnable then = gone;
            gone = null;
            setVisibility(INVISIBLE);
            post(() -> { remove(); if (then != null) then.run(); });
            return;
        }
        place(now);
        blend();
        invalidate();
    }

    private void step() {
        long time = getDrawingTime();
        float dt = last == 0 ? .008f : Math.max(.001f, Math.min(.034f, (time - last) / 1000f)), q = dt / 6;
        last = time;
        boolean hiding = state == State.HIDDEN;
        float[] stiff = {260, hiding ? 210 : 330, hiding ? 420 : 230, hiding ? 380 : 270, 260};
        float ratio = !liquid || hiding ? 1 : .68f;
        boolean still = true;
        for (int i = 0; i < 5; i++) {
            float damp = 2 * ratio * (float) Math.sqrt(stiff[i]);
            for (int k = 0; k < 6; k++) { speed[i] += ((goal[i] - at[i]) * stiff[i] - speed[i] * damp) * q; at[i] += speed[i] * q; }
            still &= Math.abs(goal[i] - at[i]) < .6f && Math.abs(speed[i]) < 12;
        }
        float w = goal[2] == 0 ? 1 : at[2] / goal[2];
        pillAlpha += ((state == State.PILL && w > .72f ? 1 : 0) - pillAlpha) * Math.min(1, dt * (state == State.PILL ? 16 : 30));
        cardAlpha += ((state == State.CARD && at[3] > goal[3] * .55f ? 1 : 0) - cardAlpha) * Math.min(1, dt * (state == State.CARD ? 15 : 34));
        still &= pillAlpha < .01f || pillAlpha > .99f;
        still &= cardAlpha < .01f || cardAlpha > .99f;
        if (still) settle(); else { measureShape(); blend(); postInvalidateOnAnimation(); }
    }

    private void measureShape() {
        float w = Math.max(1, at[2]), h = Math.max(1, at[3]);
        now.set(at[0] - w / 2, at[1], at[0] + w / 2, at[1] + h);
    }

    private void blend() {
        pill.setAlpha(pillAlpha);
        pill.setVisibility(pillAlpha < .02f && state != State.PILL ? INVISIBLE : VISIBLE);
        slide(pill, now.centerY() - pill.getMeasuredHeight() / 2f);
        if (card == null) return;
        card.setAlpha(cardAlpha);
        card.setVisibility(cardAlpha < .02f && state != State.CARD ? INVISIBLE : VISIBLE);
        slide(card, now.top);
    }

    private void slide(View v, float top) {
        v.setTranslationX(now.centerX() - v.getMeasuredWidth() / 2f - originX);
        v.setTranslationY(top - originY);
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(window.width, window.height); }

    @Override protected void onLayout(boolean changed, int l, int top, int r, int b) {
        originX = window.x;
        originY = window.y;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.isLayoutRequested()) v.measure(MeasureSpec.makeMeasureSpec(v.getMeasuredWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(v.getMeasuredHeight(), MeasureSpec.EXACTLY));
            v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        }
        blend();
    }

    @Override protected void dispatchDraw(Canvas c) {
        c.save();
        c.clipPath(shape);
        super.dispatchDraw(c);
        c.restore();
    }

    @Override protected void onDraw(Canvas c) {
        if (moving) step();
        float x = -originX, y = -originY, corner = Math.min(at[4], Math.min(now.width(), now.height()) / 2);
        shape.reset();
        shape.addRoundRect(now.left + x, now.top + y, now.right + x, now.bottom + y, corner, corner, Path.Direction.CW);
        paint.setColor(fill);
        if (fromHole && !hole.isEmpty()) neck(c, x, y);
        c.drawPath(shape, paint);
        float visible = Math.min(1, now.height() / t.dp(40));
        int top = Theme.faded(liquid ? 0x8CFFFFFF : 0x30FFFFFF, visible), bottom = Theme.faded(liquid ? 0x26FFFFFF : 0x30FFFFFF, visible);
        if (!fromHole && !liquid) top = bottom = t.cardLine;
        rim.setShader(new LinearGradient(0, now.top + y, 0, now.top + y + Math.min(now.height(), t.dp(60)), top, bottom, Shader.TileMode.CLAMP));
        float half = rim.getStrokeWidth() / 2;
        c.drawRoundRect(now.left + x + half, now.top + y + half, now.right + x - half, now.bottom + y - half, corner, corner, rim);
    }

    /** The strand of liquid between the hole and the falling drop; it thins out and breaks. */
    private void neck(Canvas c, float x, float y) {
        float gap = now.top - hole.bottom, reach = t.dp(liquid ? 11 : 5);
        if (wraps || gap >= reach || state == State.CARD) return;
        float r = Math.min(hole.width(), hole.height()) / 2;
        c.drawRoundRect(hole.left + x, hole.top + y, hole.right + x, hole.bottom + y, r, r, paint);
        if (!liquid || gap <= -now.height()) return;
        float k = 1 - Math.max(0, gap) / reach, cx = hole.centerX() + x, from = hole.centerY() + y, to = Math.min(now.top + now.height() / 2, now.top + t.dp(12)) + y;
        float a = hole.width() / 2 * (.55f + .45f * k), b = Math.min(now.width() / 2 * .8f, hole.width() * (.5f + .5f * k)), thin = Math.min(a, b) * k;
        neck.reset();
        neck.moveTo(cx - a, from);
        neck.quadTo(cx - thin, (from + to) / 2, cx - b, to);
        neck.lineTo(cx + b, to);
        neck.quadTo(cx + thin, (from + to) / 2, cx + a, from);
        neck.close();
        c.drawPath(neck, paint);
    }
}
