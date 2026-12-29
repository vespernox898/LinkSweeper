package app.linksweeper.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Square blocks in a box: they fall, turn, bump and pile up. A small rigid body solver with sequential impulses
 * and warm starting; lengths are in dp, y points down. Contacts are pooled, so moving costs no memory.
 */
public final class Blocks {
    /** dp per second squared for one m/s²; a phone screen is a small box, so real scale would look like slow motion. */
    public static final float SCALE = 150;
    private static final int ROUNDS = 10;
    private static final float FRICTION = .45f, SLOP = .4f, BOUNCE = .22f, STEP = 1 / 120f;

    public static final class Block {
        public final String key;
        public float x, y, angle;
        float vx, vy, spin, restX, restY, restAngle;
        /** Has come in through the open top; from then on the top is closed for it. */
        boolean inside;
        Block(String key) { this.key = key; }
    }

    private static final class Contact {
        Block a, b; // a is null for the walls
        int id;
        float x, y, nx, ny, gap, push, slide, bounce;
        float massN, massT;
    }

    public final List<Block> all = new ArrayList<>();
    private final float half, mass = 1, inertia;
    private float width, floor, left, still;
    private List<Contact> now = new ArrayList<>(), before = new ArrayList<>();
    private final List<Contact> pool = new ArrayList<>();
    private boolean asleep;

    public Blocks(float size) { half = size / 2; inertia = size * size / 6; }

    public boolean asleep() { return asleep || all.isEmpty(); }
    public void wake() { asleep = false; still = 0; }

    /** A new floor carries the pile with it, so nothing is squeezed. */
    public void size(float width, float floor) {
        if (width == this.width && floor == this.floor) return;
        for (Block b : all) { b.y += floor - this.floor; b.x = Math.max(half, Math.min(width - half, b.x)); }
        this.width = width;
        this.floor = floor;
        wake();
    }

    /** Lets a block fall in from above, after those still waiting there. */
    public void drop(String key, float place, float angle) {
        Block b = new Block(key);
        float reach = half * 1.42f, y = -reach;
        for (Block o : all) if (!o.inside) y = Math.min(y, o.y - 2 * reach - 6);
        b.x = reach + place * Math.max(0, width - 2 * reach);
        b.y = y;
        b.angle = angle;
        b.spin = (place - .5f) * 5;
        all.add(b);
        wake();
    }

    /** Draws the two nearest blocks within reach towards a point; those close enough are taken out and returned. */
    public List<Block> pull(float x, float y, float reach, float near) {
        List<Block> got = new ArrayList<>();
        Block first = null, second = null;
        for (Block b : all) {
            if (!b.inside) continue;
            float d = away(b, x, y);
            if (d < near) got.add(b);
            else if (d < reach) { if (first == null || d < away(first, x, y)) { second = first; first = b; } else if (second == null || d < away(second, x, y)) second = b; }
        }
        for (Block b : new Block[]{first, second}) if (b != null) {
            float d = away(b, x, y);
            b.vx += ((x - b.x) / d * 520 - b.vx) * .3f;
            b.vy += ((y - b.y) / d * 520 - b.vy) * .3f;
            wake();
        }
        if (!got.isEmpty()) { all.removeAll(got); pool.addAll(now); now.clear(); wake(); } // positions in the list changed, and contacts are kept by them
        return got;
    }

    /** A knock on the floor from below: blocks above it hop, less the further away they are. */
    public void knock(float x) {
        boolean any = false;
        for (Block b : all) {
            float side = b.x - x, d = (float) Math.hypot(side, (floor - half - b.y) * .5f), k = 1 - d / 85;
            if (k <= 0 || !b.inside) continue;
            b.vy -= 440 * (float) Math.sqrt(k);
            b.vx += side * 2.4f;
            b.spin += Math.max(-1, Math.min(1, side / half)) * 3 + (side < 0 ? -.8f : .8f);
            any = true;
        }
        if (any) wake();
    }

    private static float away(Block b, float x, float y) { return (float) Math.hypot(b.x - x, b.y - y); }

    public void clear() { all.clear(); now.clear(); before.clear(); wake(); }

    /** Moves everything on; ax and ay are the pull in m/s² along the screen. */
    public void step(float seconds, float ax, float ay) {
        left = Math.min(left + seconds, .05f);
        while (left >= STEP) { left -= STEP; if (!asleep()) once(ax * SCALE, ay * SCALE); }
    }

    private void once(float ax, float ay) {
        boolean flat = ax * ax + ay * ay < 1.2f * SCALE * 1.2f * SCALE; // lying on a table: blocks slide to a halt where they are
        float drag = 1 - (flat ? 5 : .25f) * STEP, turn = 1 - (flat ? 6 : .9f) * STEP;
        for (Block b : all) {
            if (!b.inside) b.vy += 9.8f * SCALE * STEP;
            else if (!flat) { b.vx += ax * STEP; b.vy += ay * STEP; }
            b.vx *= drag; b.vy *= drag; b.spin *= turn;
        }
        List<Contact> t = before; before = now; now = t;
        pool.addAll(now);
        now.clear();
        for (int i = 0; i < all.size(); i++) {
            walls(all.get(i), i);
            for (int k = i + 1; k < all.size(); k++) pair(all.get(i), all.get(k), (i * 512 + k + 1) * 32);
        }
        for (Contact c : now) prepare(c);
        for (int r = 0; r < ROUNDS; r++) for (Contact c : now) solve(c);
        boolean moved = false;
        for (Block b : all) {
            b.x += b.vx * STEP; b.y += b.vy * STEP; b.angle += b.spin * STEP;
            if (!b.inside && b.y > half * 1.42f) b.inside = true;
            moved |= !b.inside || Math.abs(b.x - b.restX) + Math.abs(b.y - b.restY) + Math.abs(b.angle - b.restAngle) * half > 1.5f;
        }
        // At rest when nothing has left its place for a while; a tall pile may tremble a little without going anywhere
        still += STEP;
        if (moved) { still = 0; for (Block b : all) { b.restX = b.x; b.restY = b.y; b.restAngle = b.angle; } }
        if (still > .6f) { asleep = true; for (Block b : all) b.vx = b.vy = b.spin = 0; }
    }

    private Contact add(Block a, Block b, int id, float x, float y, float nx, float ny, float gap) {
        Contact c = pool.isEmpty() ? new Contact() : pool.remove(pool.size() - 1);
        c.a = a; c.b = b; c.id = id; c.x = x; c.y = y; c.nx = nx; c.ny = ny; c.gap = gap; c.push = c.slide = 0;
        now.add(c);
        return c;
    }

    private void walls(Block b, int i) {
        float c = (float) Math.cos(b.angle) * half, s = (float) Math.sin(b.angle) * half;
        for (int k = 0; k < 4; k++) {
            float u = k == 0 || k == 3 ? 1 : -1, v = k < 2 ? 1 : -1, x = b.x + u * c - v * s, y = b.y + u * s + v * c;
            int id = (i * 512) * 32 + k * 4;
            if (y > floor) add(null, b, id, x, y, 0, -1, floor - y);
            if (y < 0 && b.inside) add(null, b, id + 1, x, y, 0, 1, y);
            if (x < 0) add(null, b, id + 2, x, y, 1, 0, x);
            if (x > width) add(null, b, id + 3, x, y, -1, 0, width - x);
        }
    }

    /** Overlap of two squares: the face with the least depth, then the other square's nearest edge cut to its width. */
    private void pair(Block a, Block b, int id) {
        float dx = b.x - a.x, dy = b.y - a.y;
        if (dx * dx + dy * dy > 8 * half * half) return;
        float turn = b.angle - a.angle, spread = half * (Math.abs((float) Math.cos(turn)) + Math.abs((float) Math.sin(turn)));
        float best = -Float.MAX_VALUE, nx = 0, ny = 0;
        int face = 0;
        for (int k = 0; k < 4; k++) {
            float angle = k < 2 ? a.angle : b.angle, c = (float) Math.cos(angle), s = (float) Math.sin(angle), ux = k % 2 == 0 ? c : -s, uy = k % 2 == 0 ? s : c;
            float along = dx * ux + dy * uy, gap = Math.abs(along) - half - spread;
            if (gap > 0) return;
            if (gap > best + (k == 2 ? .3f : .01f)) { best = gap; face = k; float g = along < 0 ? -1 : 1; nx = ux * g; ny = uy * g; }
        }
        Block r = face < 2 ? a : b, o = face < 2 ? b : a;
        float rx = face < 2 ? nx : -nx, ry = face < 2 ? ny : -ny; // from the reference square towards the other
        float c = (float) Math.cos(o.angle), s = (float) Math.sin(o.angle), p = c * rx + s * ry, q = -s * rx + c * ry, ex, ey;
        if (Math.abs(p) > Math.abs(q)) { float g = p > 0 ? -1 : 1; ex = c * g; ey = s * g; } else { float g = q > 0 ? -1 : 1; ex = -s * g; ey = c * g; }
        float mx = o.x + ex * half, my = o.y + ey * half, x1 = mx - ey * half, y1 = my + ex * half, x2 = mx + ey * half, y2 = my - ex * half;
        float tx = -ry, ty = rx, d1 = (x1 - r.x) * tx + (y1 - r.y) * ty, d2 = (x2 - r.x) * tx + (y2 - r.y) * ty;
        for (int k = 0; k < 2; k++) {
            float from = k == 0 ? d1 : d2, to = k == 0 ? d2 : d1, x = k == 0 ? x1 : x2, y = k == 0 ? y1 : y2, ox = k == 0 ? x2 : x1, oy = k == 0 ? y2 : y1;
            float cut = Math.max(-half, Math.min(half, from));
            if (cut != from) {
                if (Math.abs(to - from) < 1e-4f) continue;
                float f = (cut - from) / (to - from);
                if (f < 0 || f > 1) continue;
                x += (ox - x) * f; y += (oy - y) * f;
            }
            float gap = (x - r.x) * rx + (y - r.y) * ry - half;
            if (gap <= 0) add(a, b, id + face * 2 + k, x, y, nx, ny, gap);
        }
    }

    private void prepare(Contact c) {
        for (Contact o : before) if (o.id == c.id) { c.push = o.push; c.slide = o.slide; break; }
        float bx = c.x - c.b.x, by = c.y - c.b.y, ax = c.a == null ? 0 : c.x - c.a.x, ay = c.a == null ? 0 : c.y - c.a.y, inv = (c.a == null ? 1 : 2) / mass;
        float tx = -c.ny, ty = c.nx, n1 = cross(ax, ay, c.nx, c.ny), n2 = cross(bx, by, c.nx, c.ny), t1 = cross(ax, ay, tx, ty), t2 = cross(bx, by, tx, ty);
        c.massN = 1 / (inv + ((c.a == null ? 0 : n1 * n1) + n2 * n2) / inertia);
        c.massT = 1 / (inv + ((c.a == null ? 0 : t1 * t1) + t2 * t2) / inertia);
        float speed = speed(c, c.nx, c.ny);
        c.bounce = speed < -110 ? -BOUNCE * speed : 0;
        apply(c, c.push * c.nx + c.slide * tx, c.push * c.ny + c.slide * ty);
    }

    private void solve(Contact c) {
        float want = Math.max(c.bounce, .18f / STEP * Math.max(0, -c.gap - SLOP));
        float push = Math.max(0, c.push + c.massN * (Math.min(want, 400 + c.bounce) - speed(c, c.nx, c.ny))), d = push - c.push;
        c.push = push;
        apply(c, d * c.nx, d * c.ny);
        float tx = -c.ny, ty = c.nx, most = FRICTION * push, slide = Math.max(-most, Math.min(most, c.slide - c.massT * speed(c, tx, ty)));
        d = slide - c.slide;
        c.slide = slide;
        apply(c, d * tx, d * ty);
    }

    private static float cross(float ax, float ay, float bx, float by) { return ax * by - ay * bx; }

    /** Speed of b against a at the contact, along one direction. */
    private static float speed(Contact c, float dx, float dy) {
        Block a = c.a, b = c.b;
        float vx = b.vx - b.spin * (c.y - b.y), vy = b.vy + b.spin * (c.x - b.x);
        if (a != null) { vx -= a.vx - a.spin * (c.y - a.y); vy -= a.vy + a.spin * (c.x - a.x); }
        return vx * dx + vy * dy;
    }

    private void apply(Contact c, float px, float py) {
        Block a = c.a, b = c.b;
        b.vx += px / mass; b.vy += py / mass; b.spin += cross(c.x - b.x, c.y - b.y, px, py) / inertia;
        if (a != null) { a.vx -= px / mass; a.vy -= py / mass; a.spin -= cross(c.x - a.x, c.y - a.y, px, py) / inertia; }
    }
}
