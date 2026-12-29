package app.linksweeper;

import static app.linksweeper.Sweeper.fill;
import static app.linksweeper.Sweeper.limb;
import static app.linksweeper.Sweeper.line;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import app.linksweeper.core.Blocks;

/** Christmas look: a sleigh flies in over the pile, the blocks float up into the sack, and it lands at the side. */
final class Santa extends Crew {
    private static final int AWAY = 0, WORK = 1, LAND = 2, REST = 3;
    private static final float SPEED = 165, SACK = 20, SACK_TOP = 66;
    private static final int RED = 0xFFD7323A, DARK = 0xFFA81F2A, FUR = 0xFFFFFDF8, SKIN = 0xFFF6C9A8, GOLD = 0xFFF2BC4B, BOOT = 0xFF50495A, MITT = 0xFF2F9E62, CLOTH = 0xFF9A6A3C, FOLD = 0xFF7A4F28, DEER = 0xFFA9713F, DEER_DARK = 0xFF7D4F28, HORN = 0xFF6B4423;
    private static final int[] LIGHTS = {0xFFFF5A5F, 0xFFFFD166, 0xFF4CD680, 0xFF5AB1FF};
    private static final Path path = new Path();

    private int way = 1, mode = AWAY;
    private float turn = 1, height = 150, rise, wait, busy, pause, snow, clock;

    Santa() { reset(); }

    @Override void reset() { super.reset(); x = -130; way = 1; turn = 1; mode = AWAY; height = 150; rise = wait = busy = pause = snow = 0; }
    @Override boolean resting() { return mode == REST && gulps.isEmpty() && snow < .02f && Math.abs(turn - way) < .02f; }
    @Override boolean done() { return mode == REST; }
    @Override float mouthX() { return x - turn * SACK; }
    @Override float mouthY() { return floor - height - SACK_TOP; }
    @Override float tall() { return 88; }
    @Override void stand(float width) { x = width - 132; way = 1; turn = 1; height = 0; rise = 0; snow = 0; mode = REST; }

    @Override void step(float s, Blocks blocks, float width, float floor) {
        this.floor = floor;
        clock += s;
        swallow(s / .5f);
        float to = x, up = height;
        if (blocks.all.isEmpty()) {
            if (mode == AWAY || mode == WORK && gulps.isEmpty()) mode = LAND;
            if (mode == LAND) {
                to = width - 132;
                up = Math.min(120, Math.abs(to - x) * .7f);
                if (Math.abs(to - x) < 1.5f && height < 1) { stand(width); snow = 1; }
            }
            wait = 0;
        } else if (mode != WORK) {
            if ((wait += s) > 1.1f) { mode = WORK; busy = 0; }
        } else {
            busy += s;
            Blocks.Block next = null;
            float top = floor;
            for (Blocks.Block b : blocks.all) {
                if (b.y > 0) top = Math.min(top, b.y);
                if (next == null || Math.abs(b.x - mouthX()) < Math.abs(next.x - mouthX())) next = b;
            }
            to = next.x + way * SACK;
            up = Math.min(floor - 130, floor - top + 40);
            // One that cannot be reached is taken anyway after a while, so the work always ends
            if (busy > 40) take(blocks.pull(next.x, next.y, 0, 5000));
            else if ((pause -= s) <= 0 && Math.abs(next.x - mouthX()) < 30 && next.y < floor && height > 30) { take(blocks.pull(next.x, next.y, 0, 1)); pause = .15f; }
        }
        float d = to - x;
        if (Math.abs(d) > 34) way = d > 0 ? 1 : -1;
        x += Math.max(-SPEED * s, Math.min(SPEED * s, d * Math.min(1, s * 5)));
        float was = height;
        height = Math.max(0, height + Math.max(-110 * s, Math.min(110 * s, (up - height) * Math.min(1, s * 4))));
        if (up < 1 && height < 1) height = 0;
        rise += ((s > 0 ? (height - was) / s : 0) - rise) * Math.min(1, s * 6);
        turn += Math.max(-7 * s, Math.min(7 * s, way - turn));
        snow += ((mode == REST ? 0 : 1) - snow) * Math.min(1, s * 1.6f);
    }

    @Override void draw(Canvas c, int[] dust, float width) {
        if (snow > .02f) for (int i = 0; i < 34; i++) {
            float r = 1 + i % 4 * .55f, fx = (i * 97.3f + 9 * (float) Math.sin(clock * .8f + i)) % width, fy = (i * 61.7f + clock * (22 + i % 5 * 7)) % floor;
            fill.setColor(Theme.faded(0xFFFFFFFF, snow * (.35f + i % 3 * .2f)));
            c.drawCircle(fx, fy, r, fill);
        }
        // Snow on the ground
        path.rewind();
        path.moveTo(0, floor + 4);
        path.lineTo(0, floor - 5);
        for (float a = 0; a < width; a += width / 4) path.quadTo(a + width / 8, floor - (a % 200 < 100 ? 13 : 9), a + width / 4, floor - 5);
        path.lineTo(width, floor + 4);
        path.close();
        fill.setColor(0xFFF1F6FA);
        c.drawPath(path, fill);
        if (mode == AWAY) return;
        float sway = Math.min(1, height / 30);
        c.save();
        c.translate(x, floor - 3 - height + 2.5f * sway * (float) Math.sin(clock * 3));
        c.scale(Math.abs(turn) < .08f ? .08f : turn, 1);
        c.rotate(-Math.max(-14, Math.min(14, rise * .13f)));
        for (int i = 0; i < 9 && sway > .1f; i++) { // stardust behind the runners
            float k = (clock * 1.1f + i / 9f) % 1;
            fill.setColor(Theme.faded(i % 2 == 0 ? GOLD : 0xFFFFFFFF, sway * (1 - k)));
            c.drawCircle(-42 - 62 * k, -8 + 10 * (float) Math.sin(i * 2.1f + clock * 2) * k, 2.2f * (1 - .5f * k), fill);
        }
        figure(c, sway, Math.min(1, count() / 12f), clock);
        c.restore();
    }

    private static void oval(Canvas c, int color, float l, float t, float r, float b) { fill.setColor(color); c.drawOval(l, t, r, b, fill); }
    private static void dot(Canvas c, int color, float x, float y, float r) { fill.setColor(color); c.drawCircle(x, y, r, fill); }

    /** Sleigh and reindeer facing right, runners at 0. fly: 0 standing, 1 galloping through the air. */
    private static void figure(Canvas c, float fly, float full, float clock) {
        reindeer(c, fly, clock);
        // Sack, fuller with every block
        float r = 15 + 8 * full;
        oval(c, CLOTH, -20 - r, -37 - r * 1.15f, -20 + r, -30 + r * .5f);
        limb(c, CLOTH, 11, -20, -38 - r, -20, -46 - r);
        limb(c, GOLD, 3, -26, -40 - r, -14, -40 - r);
        limb(c, FOLD, 1.8f, -26, -34 - r * .5f, -29, -28);
        // Santa
        oval(c, RED, -5, -62, 27, -24);
        limb(c, BOOT, 4.5f, -4, -37, 26, -37);
        limb(c, GOLD, 5, 13, -37, 15, -37);
        limb(c, FUR, 3.5f, 14, -58, 15, -42);
        head(c, 13, -69, 1, -.25f + .12f * (float) Math.sin(clock * 4) * fly);
        // Sleigh
        for (int x : new int[] {-24, 16}) limb(c, GOLD, 3, x, -14, x - 2, -3);
        path.rewind();
        path.moveTo(-42, -2); path.lineTo(32, -2); path.cubicTo(46, -2, 50, -16, 40, -19);
        line.setColor(GOLD);
        line.setStrokeWidth(3.6f);
        c.drawPath(path, line);
        path.rewind();
        path.moveTo(-44, -44); path.cubicTo(-46, -24, -40, -12, -26, -12); path.lineTo(18, -12); path.cubicTo(34, -12, 40, -22, 42, -36);
        path.cubicTo(32, -26, 26, -28, 14, -28); path.lineTo(-22, -28); path.cubicTo(-34, -28, -36, -36, -44, -44); path.close();
        fill.setColor(DARK);
        c.drawPath(path, fill);
        path.rewind();
        path.moveTo(-44, -44); path.cubicTo(-36, -36, -34, -28, -22, -28); path.lineTo(14, -28); path.cubicTo(26, -28, 32, -26, 42, -36);
        line.setColor(GOLD);
        line.setStrokeWidth(3);
        c.drawPath(path, line);
        for (int i = 0; i < 4; i++) dot(c, GOLD, -20 + i * 11, -20, 1.8f);
        // Reins and the arm that holds them
        path.rewind();
        path.moveTo(33, -46); path.quadTo(66, -34, 100, -50);
        line.setColor(HORN);
        line.setStrokeWidth(1.6f);
        c.drawPath(path, line);
        limb(c, RED, 9, 16, -54, 24, -46, 31, -46);
        limb(c, FUR, 3.4f, 29, -50, 29, -42);
        dot(c, MITT, 34, -46, 4.8f);
    }

    private static void reindeer(Canvas c, float fly, float clock) {
        float beat = clock * 10, hop = fly * 2 * (float) Math.sin(beat);
        c.save();
        c.translate(0, -hop);
        for (int i = 0; i < 4; i++) {
            boolean front = i % 2 == 1;
            float hip = front ? 91 : 68, swing = fly * ((front ? 11 : -11) + 8 * (float) Math.sin(beat + (front ? 0 : 2.4f) + i / 2 * .7f)), lift = fly * 6;
            int color = i < 2 ? DEER_DARK : DEER;
            float dx = i < 2 ? 4 : 0;
            limb(c, color, 5, hip + dx, -30, hip + dx + swing * .6f, -17, hip + dx + swing, -4 - lift);
            limb(c, BOOT, 5, hip + dx + swing, -4 - lift, hip + dx + swing + 1, -2.5f - lift);
        }
        dot(c, FUR, 58, -40, 4);
        fill.setColor(DEER);
        c.drawRoundRect(57, -46, 99, -26, 10, 10, fill);
        limb(c, RED, 4.5f, 77, -45, 77, -27);
        dot(c, GOLD, 77, -26, 3);
        limb(c, DEER, 11, 93, -38, 101, -54);
        limb(c, RED, 4, 92, -46, 102, -42);
        for (int side = 0; side < 2; side++) { // antlers
            float a = 98 + side * 5;
            limb(c, side == 0 ? DEER_DARK : HORN, 2.6f, a, -61, a - 4, -72, a - 1, -80);
            limb(c, side == 0 ? DEER_DARK : HORN, 2.6f, a - 4, -71, a - 10, -76);
            limb(c, side == 0 ? DEER_DARK : HORN, 2.2f, a - 3, -74, a + 4, -78);
        }
        limb(c, DEER_DARK, 4, 96, -60, 91, -63);
        limb(c, DEER, 12, 101, -57, 111, -53);
        dot(c, BOOT, 103, -59, 1.7f);
        dot(c, Theme.faded(0xFFFF4B4B, .3f), 117, -54, 7);
        dot(c, 0xFFFF4B4B, 117, -54, 3.8f);
        c.restore();
    }

    /** Hat, face and beard around a middle point. look: 1 to the right, 0 to the viewer. flop: swing of the hat's tip. */
    private static void head(Canvas c, float x, float y, float look, float flop) {
        c.save();
        c.translate(x, y);
        dot(c, SKIN, 0, 0, 11.5f);
        // Beard and moustache
        path.rewind();
        path.moveTo(-11.5f, -1); path.cubicTo(-13, 14, -6, 20, look * 2, 20); path.cubicTo(8, 20, 13, 13, 11.5f, -1);
        path.quadTo(6 + look * 3, 6, look * 4, 4); path.quadTo(-6, 6, -11.5f, -1); path.close();
        fill.setColor(FUR);
        c.drawPath(path, fill);
        limb(c, 0xFFE3E6EA, 1.2f, look * 4 - 5, 9, look * 4, 11, look * 4 + 5, 9);
        dot(c, 0xFFEFA58A, look * 5, 3, 2.7f);
        dot(c, BOOT, look * 4 - 4.2f, -2, 1.5f);
        dot(c, BOOT, look * 4 + 4.2f, -2, 1.5f);
        // Hat
        path.rewind();
        path.moveTo(-11, -6); path.cubicTo(-10, -20, -2, -24, 4, -21);
        c.save();
        path.lineTo(11, -6); path.close();
        fill.setColor(RED);
        c.drawPath(path, fill);
        c.rotate((float) Math.toDegrees(flop), 0, -19);
        limb(c, RED, 8, 0, -18, -10, -16, -16, -8);
        dot(c, FUR, -17, -5, 4.4f);
        c.restore();
        limb(c, FUR, 6, -10, -7, 10, -7);
        c.restore();
    }

    /** The bricks around the hole, so that it reads as a chimney. show: 0 to 1. */
    static void chimney(Canvas c, float show) {
        c.save();
        c.translate(0, -16 * (1 - show));
        for (int row = 0; row < 2; row++) for (int i = -2; i < 3; i++) {
            float l = Math.max(-23, i * 11 - (row == 0 ? 5.5f : 0)), r = Math.min(23, i * 11 + (row == 0 ? 5.5f : 11) - 1);
            fill.setColor(0xFF6E2A22);
            c.drawRect(-23, row * 6, 23, row * 6 + 6, fill);
            if (r > l) { fill.setColor((i + row) % 2 == 0 ? 0xFFB9503F : 0xFFA84335); c.drawRoundRect(l, row * 6 + .5f, r, row * 6 + 5.5f, 1, 1, fill); }
        }
        // Snow and a few icicles along the lower edge
        limb(c, FUR, 5, -23, 13, 23, 13);
        for (int i = 0; i < 6; i++) limb(c, FUR, 2.4f, -20 + i * 8, 14, -20 + i * 8, 16 + i % 3 * 2.2f);
        c.restore();
    }

    /** A string of lights straight down from 0,0. */
    static void lights(Canvas c, float length, float clock) {
        limb(c, 0xFF1D5B3A, 2.6f, 0, -6, 0, length);
        for (int i = 0; i * 8 < length - 4; i++) {
            float side = i % 2 == 0 ? 3.6f : -3.6f, y = length - 8 - i * 8, on = .5f + .5f * (float) Math.sin(clock * 5 + i * 1.7f);
            if (y < 0) break;
            dot(c, Theme.faded(LIGHTS[i % 4], .35f * on), side, y, 5.5f);
            dot(c, Theme.faded(LIGHTS[i % 4], .65f + .35f * on), side, y, 2.5f);
        }
    }

    /** Seen from the front, holding on with the left hand at 0,0. The legs, the sack and the hat's tip lag behind. */
    static void hanging(Canvas c, float legs, float wave, float clock, int links) {
        // The sack over the shoulder, fuller after a busy day
        float r = 12 + 6 * Math.min(1, links / 12f), swing = (float) -Math.toDegrees(legs);
        c.save();
        c.rotate(swing * .7f, -2, 46);
        oval(c, CLOTH, 13 - r, 56 - r * .8f, 13 + r, 62 + r);
        limb(c, CLOTH, 7, 2, 47, 9, 55 - r * .4f);
        limb(c, GOLD, 2.6f, 3, 52, 9, 47);
        c.restore();
        c.save();
        c.rotate(swing, -10, 74);
        for (int i = 0; i < 2; i++) {
            float a = i == 0 ? -17 : -4, foot = i == 0 ? -19 : -3;
            limb(c, i == 0 ? RED : DARK, 12.5f, a, 72, foot, 91);
            limb(c, FUR, 4.5f, foot - 5, 92, foot + 5, 92);
            fill.setColor(BOOT);
            c.drawRoundRect(foot - 7 - (i == 0 ? 2 : 0), 95, foot + 7 + (i == 0 ? 0 : 2), 105, 5, 5, fill);
        }
        c.restore();
        oval(c, RED, -31, 38, 11, 81);
        limb(c, FUR, 5, -10, 44, -10, 76);
        limb(c, BOOT, 5.5f, -29.5f, 63, 9.5f, 63);
        line.setColor(GOLD);
        line.setStrokeWidth(2.4f);
        c.drawRoundRect(-15, 59, -5, 67, 2, 2, line);
        // The free arm: up to greet, otherwise on the belly
        float up = .5f + .5f * (float) Math.sin(clock * 13), ex = mix(-36, -38, wave), ey = mix(60, 48, wave), hx = mix(-24, -42 + 9 * up, wave), hy = mix(69, 29 - 2 * up, wave);
        limb(c, RED, 10.5f, -22, 49, ex, ey, hx, hy);
        dot(c, FUR, mix(hx, ex, .22f), mix(hy, ey, .22f), 5.6f);
        dot(c, MITT, hx, hy, 5.4f);
        limb(c, RED, 10.5f, 2, 49, 11, 28, 1.5f, 7);
        limb(c, FUR, 4.4f, -2.5f, 11, 7, 8);
        head(c, -10, 28, 0, legs * 1.4f);
        dot(c, MITT, 0, 0, 5.8f);
    }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    /** Small, for the style page. */
    static final class Portrait extends Drawable {
        private final float density;
        Portrait(float density) { this.density = density; }
        @Override public void draw(Canvas c) {
            c.save();
            c.translate(getBounds().right - 60 * density, getBounds().bottom - 5 * density);
            c.scale(.46f * density, .46f * density);
            figure(c, 0, .6f, 0);
            c.restore();
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
