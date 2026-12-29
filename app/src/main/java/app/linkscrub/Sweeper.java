package app.linkscrub;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import app.linkscrub.core.Blocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** The cleaner: walks in with a vacuum on the back, sucks up the blocks one by one, then stands aside. Lengths in dp. */
final class Sweeper {
    static final float TALL = 116;
    private static final float REACH = 60, NECK = 8, SPEED = 125;
    private static final int AWAY = 0, WORK = 1, LEAVE = 2, REST = 3;

    /** A block on its way into the pipe. */
    static final class Gulp {
        final String key;
        final float x, y, angle;
        float at;
        Gulp(Blocks.Block b) { key = b.key; x = b.x; y = b.y; angle = b.angle; }
    }

    final Map<String, Integer> eaten = new HashMap<>();
    final List<Gulp> gulps = new ArrayList<>();
    float x = -80, floor;
    private int way = 1, mode = AWAY;
    private float walked, busy, wait, puff, clock;

    void reset() { eaten.clear(); gulps.clear(); x = -80; way = 1; mode = AWAY; walked = busy = wait = puff = 0; }

    boolean resting() { return mode == REST && gulps.isEmpty() && puff < .02f; }
    boolean done() { return mode == REST; }
    int count() { int n = 0; for (int v : eaten.values()) n += v; return n; }
    float mouthX() { return x + way * REACH; }
    float mouthY() { return floor - NECK; }

    /** Nothing moves: already standing at the side. */
    void stand(float width) { x = width * .74f; way = -1; mode = REST; puff = 0; }

    void step(float seconds, Blocks blocks, float width, float floor) {
        this.floor = floor;
        clock += seconds;
        for (Iterator<Gulp> it = gulps.iterator(); it.hasNext(); ) { Gulp g = it.next(); if ((g.at += seconds / .24f) >= 1) it.remove(); }
        boolean pulling = false;
        if (blocks.all.isEmpty()) {
            if (mode == AWAY || mode == WORK && gulps.isEmpty()) mode = LEAVE;
            if (mode == LEAVE) {
                float to = width * .74f;
                if (Math.abs(to - x) < 2) { mode = REST; way = -1; } else { way = to > x ? 1 : -1; go(to, seconds); }
            }
            wait = 0;
        } else if (mode != WORK) {
            if ((wait += seconds) > 1.1f) { mode = WORK; busy = 0; }
        } else {
            busy += seconds;
            Blocks.Block next = null;
            for (Blocks.Block b : blocks.all) if (next == null || Math.abs(b.x - mouthX()) < Math.abs(next.x - mouthX())) next = b;
            float to = next.x - way * (REACH + 14);
            if (x > 10 && x < width - 10 && (to < 10 || to > width - 10)) { way = -way; to = next.x - way * (REACH + 14); }
            if (Math.abs(to - x) > 6) go(to, seconds);
            // One that cannot be reached is taken anyway after a while, so the work always ends
            for (Blocks.Block b : blocks.pull(mouthX(), mouthY(), 96, busy > 40 ? 2000 : 38)) { gulps.add(new Gulp(b)); eaten.merge(b.key, 1, Integer::sum); }
            pulling = true;
        }
        puff += ((pulling || !gulps.isEmpty() ? 1 : 0) - puff) * Math.min(1, seconds * 8);
    }

    private void go(float to, float seconds) {
        float d = Math.max(-SPEED * seconds, Math.min(SPEED * seconds, to - x));
        x += d;
        walked += d * way;
    }

    private static final int SUIT = 0xFFF2762E, SHADE = 0xFFC85A1C, STRIPE = 0xFFE9F7C0, BOOT = 0xFF3A4352, GLOVE = 0xFF4A5568, PIPE = 0xFF8D99AB, HELMET = 0xFFF4F6F8, VISOR = 0xFF17303A, GLINT = 0xFF4FE3EA, TANK = 0xFF5B6879, WINDOW = 0xFF1C2732;
    private static final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    static {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    void draw(Canvas c, int[] dust) {
        if (mode == AWAY) return;
        c.save();
        c.translate(x, floor);
        c.scale(way, 1);
        figure(c, walked / 15, puff, Math.min(1, count() / 12f), clock, dust);
        c.restore();
    }

    private static void limb(Canvas c, int color, float width, float... p) {
        path.rewind();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        line.setColor(color);
        line.setStrokeWidth(width);
        c.drawPath(path, line);
    }

    private static void leg(Canvas c, float step, int color) {
        float foot = 15 * (float) Math.sin(step), lift = 7 * Math.max(0, (float) Math.cos(step)), y = -5 - lift;
        limb(c, color, 13, 0, -48, foot * .5f + 4, -27 - lift * .4f, foot, y - 5);
        limb(c, STRIPE, 3, foot - 5.5f, y - 11, foot + 6, y - 11);
        fill.setColor(BOOT);
        c.drawRoundRect(foot - 7, y - 6, foot + 12, y + 5, 5, 5, fill);
    }

    /** Faces right, standing at 0,0. */
    private static void figure(Canvas c, float step, float puff, float full, float clock, int[] dust) {
        fill.setColor(0x33000000);
        c.drawOval(-24, -4, 30, 4, fill);
        float bob = 1.6f * Math.abs((float) Math.cos(step)), shake = puff * .7f * (float) Math.sin(clock * 55);
        leg(c, step + (float) Math.PI, SHADE);
        c.save();
        c.translate(0, -bob);
        // Tank with a window that fills up
        limb(c, SHADE, 9, 5, -79, 16, -64, 33, -52);
        fill.setColor(TANK);
        c.drawRoundRect(-30 + shake, -92, -6 + shake, -46, 9, 9, fill);
        fill.setColor(WINDOW);
        c.drawRoundRect(-26 + shake, -85, -12 + shake, -54, 5, 5, fill);
        for (int i = 0; i < Math.round(full * 12); i++) {
            fill.setColor(dust[i % dust.length]);
            c.drawCircle(-22.6f + i % 3 * 3.6f + shake, -57.5f - i / 3 * 6.5f - i % 2, 2.7f, fill);
        }
        fill.setColor(puff > .3f ? 0xFFB6F04A : 0xFF7D8A9C);
        c.drawCircle(-10 + shake, -89 + 3, 1.8f, fill);
        // Hose from the tank to the pipe
        path.rewind();
        path.moveTo(-18, -47);
        path.cubicTo(-16, -22, 10, -30, 17, -58);
        line.setColor(0xFF2B3340);
        line.setStrokeWidth(6);
        c.drawPath(path, line);
        c.restore();
        leg(c, step, SUIT);
        c.save();
        c.translate(0, -bob);
        limb(c, SUIT, 23, 0, -52, 3, -76);
        limb(c, STRIPE, 3.4f, -11, -59, 13, -61);
        limb(c, 0xFF2B3340, 4, -7, -84, 8, -72); // strap
        // Helmet with a dark visor
        fill.setColor(HELMET);
        c.drawCircle(6, -101, 14.5f, fill);
        fill.setColor(VISOR);
        c.drawRoundRect(4, -109, 22, -94, 7, 7, fill);
        line.setStrokeWidth(2);
        line.setColor(GLINT);
        c.drawLine(9, -105, 16, -105.5f, line);
        line.setColor(SUIT);
        line.setStrokeWidth(3);
        c.drawArc(-7, -114, 19, -88, 200, 80, false, line);
        c.restore();
        // Pipe, nozzle and the front arm
        limb(c, PIPE, 4.6f, 15, -60 - bob, 50, -9);
        path.rewind();
        path.moveTo(46, -12); path.lineTo(54, -13); path.lineTo(64, -1); path.lineTo(43, -1); path.close();
        fill.setColor(0xFF2B3340);
        c.drawPath(path, fill);
        limb(c, 0xFFB6F04A, 2, 45, -1.5f, 63, -1.5f);
        limb(c, SUIT, 10, 5, -80 - bob, 6, -62 - bob, 19, -57 - bob);
        fill.setColor(GLOVE);
        c.drawCircle(20, -55 - bob, 5.6f, fill);
        c.drawCircle(33, -36, 5.2f, fill);
        if (puff > .1f) for (int i = 0; i < 4; i++) { // air rushing in
            float k = (clock * 2.6f + i * .25f) % 1, a = -.95f + i * .42f, r1 = 40 - 28 * k, r2 = r1 + 9;
            line.setStrokeWidth(1.8f);
            line.setColor(Theme.faded(0xFF9FB4C8, puff * k * .9f));
            c.drawLine(62 + r1 * (float) Math.cos(a), -7 + r1 * (float) Math.sin(a), 62 + r2 * (float) Math.cos(a), -7 + r2 * (float) Math.sin(a), line);
        }
    }

    /** A twisted rope straight down from 0,0, readable on light and dark. */
    static void rope(Canvas c, float length) {
        limb(c, 0xFF6B4A1E, 4, 0, -6, 0, length);
        limb(c, 0xFFE3B261, 2.4f, 0, -6, 0, length);
        line.setColor(0xFF9A6E30);
        line.setStrokeWidth(1);
        for (float y = 0; y < length - 2; y += 5) c.drawLine(-1.4f, y + 2.4f, 1.4f, y, line);
    }

    /** Seen from the front, hanging by the left hand, which is at 0,0. The legs swing on their own. */
    static void hanging(Canvas c, float legs, float wave, float clock, int links) {
        // Tank behind the back, its hose loose at the side
        fill.setColor(TANK);
        c.drawRoundRect(-31, 42, 11, 76, 9, 9, fill);
        c.save();
        c.rotate((float) -Math.toDegrees(legs * 1.3f), 8, 70);
        path.rewind();
        path.moveTo(8, 66);
        path.cubicTo(20, 72, 17, 82, 16, 92);
        line.setColor(0xFF2B3340);
        line.setStrokeWidth(5);
        c.drawPath(path, line);
        limb(c, PIPE, 4.4f, 16, 90, 16, 97);
        limb(c, 0xFFB6F04A, 2, 11.5f, 99, 20.5f, 99);
        c.restore();
        c.save();
        c.rotate((float) -Math.toDegrees(legs), -10, 72);
        // One leg hangs, the other is crossed over it
        limb(c, SHADE, 12, -5, 72, -3, 84, -6, 95);
        fill.setColor(BOOT);
        c.drawRoundRect(-13, 95, 1, 105, 5, 5, fill);
        limb(c, SUIT, 12, -15, 72, -17, 86, -10, 97);
        limb(c, STRIPE, 3, -17.5f, 91, -8, 89);
        c.drawRoundRect(-18, 97, -3, 107, 5, 5, fill);
        c.restore();
        limb(c, SUIT, 25, -10, 52, -10, 66);
        limb(c, STRIPE, 3.4f, -22, 63, 2, 63);
        limb(c, 0xFF2B3340, 3.4f, -18, 42, -18, 60);
        limb(c, 0xFF2B3340, 3.4f, -2, 42, -2, 60);
        fill.setColor(WINDOW);
        c.drawRoundRect(-15, 48, -5, 58, 2.5f, 2.5f, fill);
        float full = Math.min(1, links / 12f) * 8;
        fill.setColor(0xFFB6F04A);
        c.drawRect(-14, 57 - full, -6, 57, fill);
        // The free arm: up to greet, otherwise on the hip
        float up = .5f + .5f * (float) Math.sin(clock * 13), ex = mix(-35, -37, wave), ey = mix(60, 47, wave), hx = mix(-23, -41 + 9 * up, wave), hy = mix(70, 29 - 2 * up, wave);
        limb(c, SUIT, 9.5f, -21, 48, ex, ey, hx, hy);
        fill.setColor(GLOVE);
        c.drawCircle(hx, hy, 5.4f, fill);
        fill.setColor(HELMET);
        c.drawCircle(-10, 27, 15, fill);
        fill.setColor(VISOR);
        c.drawRoundRect(-20.5f, 20, .5f, 34, 7, 7, fill);
        line.setStrokeWidth(2);
        line.setColor(GLINT);
        c.drawLine(-16, 24.5f, -9, 24, line);
        line.setColor(SUIT);
        line.setStrokeWidth(3);
        c.drawArc(-23, 14, 3, 40, 235, 70, false, line);
        // The arm that holds the rope
        limb(c, SUIT, 9.5f, 1, 48, 10, 27, 1, 5);
        limb(c, STRIPE, 3, 1.5f, 13, 8.5f, 10);
        fill.setColor(GLOVE);
        c.drawCircle(0, 0, 5.8f, fill);
    }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    /** The figure alone, small, for the style page. */
    static final class Portrait extends Drawable {
        private final float density;
        Portrait(float density) { this.density = density; }
        @Override public void draw(Canvas c) {
            c.save();
            c.translate(getBounds().right - 46 * density, getBounds().bottom - 6 * density);
            c.scale(.62f * density, .62f * density);
            figure(c, .7f, 0, .5f, 0, new int[]{0xFFE76624, 0xFF338CED, 0xFF00A888});
            c.restore();
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
