package app.linksweeper;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

/**
 * The Sweeper's own popup: the cleaner hangs on a rope from the camera hole, swings with the phone, and speaks in a
 * bubble on the side that has more room. Two small windows, one for the figure and one for the bubble, so the app
 * underneath keeps most of its touches. At Christmas the hole is a chimney and Santa comes down it. Lengths are in dp unless a name says otherwise.
 */
@SuppressLint("ViewConstructor")
final class Hanger extends View implements SensorEventListener {
    private static final float SIZE = .84f, FEET = 106, HALF = 108, MOST = .62f, SWAP = .13f, EDGE = 8, BESIDE = 40, TAIL = 9;

    private final WindowManager wm;
    private final SensorManager sensors;
    private final WindowManager.LayoutParams window, speech;
    private final FrameLayout bubble;
    private final Theme t;
    private final boolean santa, puppet;
    private final float rope;
    private final RectF hole = new RectF();
    private final int screenWidth;
    private final float density;
    private final Balloon balloon = new Balloon();

    /** Angle and speed of the rope, and of the legs that follow it; positive is to the right on the screen. */
    private float angle = -.5f, spin = 1.6f, legs, legSpin, lean, length = -FEET * SIZE, pay;
    private float ax, ay = 9.8f, age, grabbed;
    private boolean leaving, held, left = true, shown;
    private long last;
    private final int links = App.get.store.linksTotalToday();

    /** Only where the hole is in the middle and things are allowed to move. */
    static boolean suits(Context c) {
        return Island.suits(c) && ValueAnimator.areAnimatorsEnabled() && !c.getSystemService(PowerManager.class).isPowerSaveMode();
    }

    Hanger(Context c, Theme t) {
        super(c);
        this.t = t;
        santa = t.style.equals(Theme.CHRISTMAS);
        puppet = t.style.equals(Theme.CHARACTER);
        if (puppet) Puppet.pack(c);
        rope = santa ? 56 : 34; // the chimney hides the first part
        density = c.getResources().getDisplayMetrics().density;
        wm = c.getSystemService(WindowManager.class);
        sensors = c.getSystemService(SensorManager.class);
        screenWidth = wm.getMaximumWindowMetrics().getBounds().width();
        Island.findHole(c, screenWidth, hole);
        window = Island.overlay();
        window.width = px(2 * HALF);
        window.height = px(rope + FEET * SIZE + 12);
        window.x = Math.round(hole.centerX() - window.width / 2f);
        window.y = Math.round(hole.bottom);
        speech = Island.overlay();
        speech.y = window.y + px(rope - 14);
        bubble = new FrameLayout(c);
        bubble.setBackground(balloon);
    }

    private int px(float dp) { return Math.round(dp * density); }

    /** The most a bubble may take up, so that it fits beside the figure on either side. */
    int room() { return Math.round(Math.min(hole.centerX(), screenWidth - hole.centerX())) - px(BESIDE + EDGE + TAIL); }

    /** Puts new words in the bubble; the first ones also bring the figure in. */
    void say(View words) {
        bubble.removeAllViews();
        bubble.addView(words);
        fit();
        if (isAttachedToWindow() || shown) return;
        shown = true;
        wm.addView(this, window);
        bubble.setVisibility(INVISIBLE);
        wm.addView(bubble, speech);
        Sensor s = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s != null) sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME);
        postDelayed(this::pop, santa ? 1050 : 380);
        postInvalidateOnAnimation();
    }

    /** Places the bubble on its side of the figure, with the tail towards the head. */
    private void fit() {
        int tail = px(TAIL);
        bubble.setPadding(left ? 0 : tail, 0, left ? tail : 0, 0);
        int any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        bubble.measure(any, any);
        int gap = px(BESIDE);
        speech.width = bubble.getMeasuredWidth();
        speech.height = bubble.getMeasuredHeight();
        speech.x = left ? Math.max(px(EDGE), Math.round(hole.centerX()) - gap - bubble.getMeasuredWidth()) : Math.min(screenWidth - px(EDGE) - bubble.getMeasuredWidth(), Math.round(hole.centerX()) + gap);
        balloon.invalidateSelf();
        if (bubble.isAttachedToWindow()) wm.updateViewLayout(bubble, speech);
    }

    private void pop() {
        if (leaving || !bubble.isAttachedToWindow()) return;
        bubble.setVisibility(VISIBLE);
        bubble.setPivotX(left ? bubble.getMeasuredWidth() : 0);
        bubble.setPivotY(px(24));
        bubble.setScaleX(.3f);
        bubble.setScaleY(.3f);
        bubble.setAlpha(0);
        bubble.animate().scaleX(1).scaleY(1).alpha(1).setDuration(240).setInterpolator(new DecelerateInterpolator(2)).withEndAction(null).start();
    }

    /** The figure has come too close, so the bubble closes and opens again on the other side. */
    private void swap() {
        left = !left;
        if (bubble.getVisibility() != VISIBLE) { fit(); return; }
        bubble.animate().scaleX(.3f).scaleY(.3f).alpha(0).setDuration(110).setInterpolator(null).withEndAction(() -> {
            bubble.setVisibility(INVISIBLE);
            fit();
            post(this::pop);
        }).start();
    }

    /** Climbs back up through the hole. */
    void leave() {
        if (leaving) return;
        leaving = true;
        bubble.animate().scaleX(.3f).scaleY(.3f).alpha(0).setDuration(130).setInterpolator(null).withEndAction(null).start();
        postInvalidateOnAnimation();
        postDelayed(this::remove, 900); // even if no frame is drawn any more
    }

    void remove() {
        leaving = true;
        sensors.unregisterListener(this);
        bubble.animate().cancel();
        if (bubble.isAttachedToWindow()) wm.removeViewImmediate(bubble);
        if (isAttachedToWindow()) wm.removeViewImmediate(this);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        ax += (-e.values[0] - ax) * .3f; // portrait only; what is felt is the push, the pull is the other way
        ay += (e.values[1] - ay) * .3f;
    }

    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }

    /** He can be pushed and pulled a little. */
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        float now = (float) Math.atan2(e.getX() - getWidth() / 2f, Math.max(e.getY(), px(20)));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> { held = true; grabbed = now - angle; Haptics.tick(); }
            case MotionEvent.ACTION_MOVE -> {
                float to = Math.max(-MOST, Math.min(MOST, now - grabbed));
                spin = Math.max(-5, Math.min(5, spin * .6f + (to - angle) * 60 * .4f));
                angle = to;
            }
            default -> {
                held = false;
                if (e.getEventTime() - e.getDownTime() < 200) spin += now > angle ? -2.6f : 2.6f;
            }
        }
        return true;
    }

    private boolean stuck() { return santa && !leaving && age < .75f; }

    private void step(float dt) {
        age += dt;
        float pull = (float) Math.hypot(ax, ay);
        // Lying flat there is no down on the screen, so he hangs straight
        float rest = pull < 2.5f ? 0 : Math.max(-MOST, Math.min(MOST, (float) Math.atan2(ax, Math.max(ay, 1))));
        lean += (rest - lean) * Math.min(1, dt * 5);
        int parts = 4;
        float q = dt / parts, was = spin;
        for (int i = 0; i < parts; i++) {
            if (!held) {
                spin += (-34 * (float) Math.sin(angle - rest) - 1.5f * spin) * q;
                angle += spin * q;
                if (Math.abs(angle) > MOST + .12f) { angle = Math.signum(angle) * (MOST + .12f); spin *= -.3f; }
            }
            legSpin += (-60 * legs - 3.2f * legSpin) * q;
            legs += legSpin * q;
        }
        legSpin -= (spin - was) * .55f;
        legs = Math.max(-.6f, Math.min(.6f, legs));
        float to = leaving ? -FEET * SIZE - 6 : rope;
        if (stuck()) { // only the boots fit through at first
            to = -64 * SIZE;
            legs = .34f * (float) Math.sin(age * 24);
            legSpin = 0;
            angle = .05f * (float) Math.sin(age * 24);
            spin = 1.9f;
        }
        pay += ((to - length) * (leaving ? 90 : 120) - pay * (leaving ? 19 : 15)) * dt;
        length += pay * dt;
        // More room on the side he leans away from
        if (!leaving && age > .5f && (left ? lean < -SWAP : lean > SWAP)) swap();
    }

    @Override protected void onDraw(Canvas c) {
        long time = getDrawingTime();
        step(last == 0 ? .008f : Math.max(.001f, Math.min(.034f, (time - last) / 1000f)));
        last = time;
        if (leaving && length <= -FEET * SIZE) { post(this::remove); return; }
        float in = Math.max(0, Math.min(1, (length + FEET * SIZE) / (rope + FEET * SIZE))), k = santa ? SIZE : SIZE * (.35f + .65f * Math.min(1, in * 1.25f));
        c.save();
        c.scale(density, density);
        c.translate(HALF, 0);
        c.save();
        c.rotate((float) -Math.toDegrees(angle));
        if (length > 0) { if (santa) Santa.lights(c, length + 2, age); else Sweeper.rope(c, length + 4); }
        c.translate(0, length);
        c.scale(k, k);
        // Waves when he arrives, then lets the arm hang
        float bye = santa ? 3 : 2.2f, wave = Math.min(1, Math.max(0, (bye - age) * 3));
        if (santa) Santa.hanging(c, legs, wave, age, links); else if (puppet) Puppet.dangling(c, legs, age, FEET); else Sweeper.hanging(c, legs, wave, age, links);
        c.restore();
        if (santa) Santa.chimney(c, leaving ? Math.min(1, in * 3) : Math.min(1, age * 6));
        c.restore();
        postInvalidateOnAnimation();
    }

    /** A speech bubble with its tail on the side of the figure. */
    private final class Balloon extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path(), tail = new Path();

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), d = TAIL * density, half = density / 2, y = 24 * density, r = 17 * density;
            path.reset();
            path.addRoundRect((left ? 0 : d) + half, half, w - (left ? d : 0) - half, h - half, r, r, Path.Direction.CW);
            float base = left ? w - d - density : d + density, tip = left ? w - half : half;
            tail.reset();
            tail.moveTo(base, y - 8 * density);
            tail.quadTo(base, y, tip, y + 2 * density);
            tail.quadTo(base, y + 5 * density, base, y + 9 * density);
            tail.close();
            path.op(tail, Path.Op.UNION);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(t.card);
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(density);
            paint.setColor(t.dark ? 0x40FFFFFF : 0x26000000);
            c.drawPath(path, paint);
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
