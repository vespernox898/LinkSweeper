package app.linksweeper;

/** Slow balls that bounce off the walls and each other. Plain arithmetic on a few floats, no Android classes. */
final class Drift {
    /** Radius of each ball as a share of the shorter side. */
    static final float[] SIZE = {.46f, .38f, .33f, .28f, .23f};
    /** The rim fades out, so balls touch a little inside their drawn radius. */
    private static final float TOUCH = .7f, SPEED = .05f;
    private static final float[] START = {.2f, .12f, .85f, .33f, .22f, .62f, .8f, .72f, .45f, .92f};
    private static final double[] HEADING = {.6, 2.5, -.9, 3.9, 1.7};

    final int count = SIZE.length;
    final float[] x = new float[count], y = new float[count], r = new float[count];
    private final float[] vx = new float[count], vy = new float[count], cruise = new float[count];
    private float width, height;

    void size(float w, float h) {
        if (w <= 0 || h <= 0 || w == width && h == height) return;
        boolean first = width == 0;
        float sx = first ? w : w / width, sy = first ? h : h / height, unit = Math.min(w, h);
        for (int i = 0; i < count; i++) {
            x[i] = (first ? START[2 * i] : x[i]) * sx;
            y[i] = (first ? START[2 * i + 1] : y[i]) * sy;
            r[i] = SIZE[i] * unit;
            float speed = cruise[i] = SPEED * unit * (1.35f - SIZE[i]);
            double a = first ? HEADING[i] : Math.atan2(vy[i], vx[i]);
            vx[i] = (float) Math.cos(a) * speed;
            vy[i] = (float) Math.sin(a) * speed;
        }
        width = w;
        height = h;
    }

    void step(float seconds) {
        for (int i = 0; i < count; i++) {
            // a hit changes the pace for a moment, then the ball eases back to its own calm speed
            float now = Math.max(speed(i), cruise[i] * .1f), ease = 1 + (cruise[i] / now - 1) * Math.min(1, seconds * .6f);
            vx[i] *= ease;
            vy[i] *= ease;
            x[i] += vx[i] * seconds;
            y[i] += vy[i] * seconds;
            // centres stay on the screen; the glow may reach past the edge
            if (x[i] < 0) { x[i] = 0; vx[i] = Math.abs(vx[i]); } else if (x[i] > width) { x[i] = width; vx[i] = -Math.abs(vx[i]); }
            if (y[i] < 0) { y[i] = 0; vy[i] = Math.abs(vy[i]); } else if (y[i] > height) { y[i] = height; vy[i] = -Math.abs(vy[i]); }
        }
        for (int i = 0; i < count; i++) for (int k = i + 1; k < count; k++) bounce(i, k);
    }

    /** Elastic hit; bigger balls are heavier. Overlap is eased out so nothing jumps. */
    private void bounce(int i, int k) {
        float dx = x[k] - x[i], dy = y[k] - y[i], d = (float) Math.hypot(dx, dy), reach = (r[i] + r[k]) * TOUCH;
        if (d >= reach || d == 0) return;
        float nx = dx / d, ny = dy / d, mi = r[i] * r[i], mk = r[k] * r[k], push = (reach - d) * .04f;
        x[i] -= nx * push * mk / (mi + mk);
        y[i] -= ny * push * mk / (mi + mk);
        x[k] += nx * push * mi / (mi + mk);
        y[k] += ny * push * mi / (mi + mk);
        float closing = (vx[i] - vx[k]) * nx + (vy[i] - vy[k]) * ny;
        if (closing <= 0) return;
        float hit = 2 * closing / (mi + mk);
        vx[i] -= hit * mk * nx;
        vy[i] -= hit * mk * ny;
        vx[k] += hit * mi * nx;
        vy[k] += hit * mi * ny;
    }

    float speed(int i) { return (float) Math.hypot(vx[i], vy[i]); }
}
