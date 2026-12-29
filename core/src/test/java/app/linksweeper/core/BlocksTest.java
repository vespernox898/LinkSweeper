package app.linksweeper.core;

import static org.junit.Assert.*;

import java.util.Random;
import org.junit.Test;

public class BlocksTest {
    private static final float SIZE = 46, W = 393, H = 760;

    private static Blocks box(int n) {
        Blocks b = new Blocks(SIZE);
        b.size(W, H);
        Random r = new Random(7);
        for (int i = 0; i < n; i++) b.drop("a", r.nextFloat(), r.nextFloat() * 6);
        return b;
    }

    /** Seconds until everything rests. */
    private static float run(Blocks b, float ax, float ay, float most) {
        float t = 0;
        while (t < most && !b.asleep()) { b.step(1 / 60f, ax, ay); t += 1 / 60f; }
        return t;
    }

    private static void sound(Blocks b) {
        for (Blocks.Block p : b.all) {
            assertTrue(p.x + " " + p.y, p.x > SIZE / 2 - 3 && p.x < W - SIZE / 2 + 3 && p.y > SIZE / 2 - 3 && p.y < H - SIZE / 2 + 3);
            for (Blocks.Block q : b.all) if (p != q) assertTrue("overlap " + Math.hypot(p.x - q.x, p.y - q.y), Math.hypot(p.x - q.x, p.y - q.y) > SIZE - 3);
        }
    }

    @Test public void pilesUpAndRests() {
        for (int n : new int[]{1, 3, 10, 30}) {
            Blocks b = box(n);
            float t = run(b, 0, 9.8f, 20);
            System.out.println(n + " blocks rest after " + t + " s");
            assertTrue(n + " blocks never rest", b.asleep());
            sound(b);
        }
    }

    @Test public void restsFlatOnTheFloor() {
        Blocks b = box(1);
        run(b, 0, 9.8f, 20);
        assertEquals(H - SIZE / 2, b.all.get(0).y, 1.5f);
        double quarter = b.all.get(0).angle / (Math.PI / 2);
        assertEquals(Math.round(quarter), quarter, .03);
    }

    @Test public void followsThePhone() {
        Blocks b = box(12);
        run(b, 0, 9.8f, 20);
        for (float[] g : new float[][]{{-9.8f, 0}, {9.8f, 0}, {0, -9.8f}, {6, 7}}) {
            b.wake();
            run(b, g[0], g[1], 20);
            assertTrue("never rests", b.asleep());
            sound(b);
            float x = 0, y = 0;
            for (Blocks.Block p : b.all) { x += p.x / 12; y += p.y / 12; }
            if (g[1] == 0) assertTrue(g[0] < 0 ? x < W / 3 : x > W * 2 / 3);
            if (g[1] < 0) assertTrue(y < H / 3);
        }
    }

    @Test public void stopsOnATable() {
        Blocks b = box(5);
        run(b, 0, 9.8f, .9f);
        run(b, .1f, .1f, 10);
        assertTrue(b.asleep());
    }

    @Test public void newFloorCarriesThePile() {
        Blocks b = box(4);
        run(b, 0, 9.8f, 20);
        b.size(W, H - 60);
        for (Blocks.Block p : b.all) assertTrue(p.y < H - 60);
        run(b, 0, 9.8f, 5);
        assertTrue(b.asleep());
    }

    @Test public void hopsWhenKnocked() {
        Blocks b = new Blocks(SIZE);
        b.size(W, H);
        b.drop("near", .3f, 0);
        run(b, 0, 9.8f, 20);
        b.drop("far", .95f, 0);
        run(b, 0, 9.8f, 20);
        Blocks.Block near = b.all.get(0), far = b.all.get(1);
        float from = near.y, still = far.y, top = from;
        b.knock(near.x + 5);
        for (int i = 0; i < 60; i++) { b.step(1 / 60f, 0, 9.8f); top = Math.min(top, near.y); assertEquals(still, far.y, 1); }
        System.out.println("hop of " + (from - top) + " dp");
        assertTrue(from - top > 25 && from - top < 90);
        run(b, 0, 9.8f, 20);
        assertTrue(b.asleep());
        sound(b);
    }

    @Test public void canBeSuckedUp() {
        Blocks b = box(20);
        run(b, 0, 9.8f, 20);
        int got = 0;
        for (int i = 0; i < 3000 && !b.all.isEmpty(); i++) {
            float x = Math.abs(i * 2f % (2 * W) - W); // there and back along the floor
            got += b.pull(x, H - 8, 96, 38).size();
            b.step(1 / 60f, 0, 9.8f);
        }
        assertEquals(20, got);
        assertTrue(b.asleep());
    }

    @Test public void survivesShaking() {
        Blocks b = box(30);
        Random r = new Random(3);
        for (int i = 0; i < 600; i++) { b.wake(); b.step(1 / 60f, r.nextFloat() * 50 - 25, r.nextFloat() * 50 - 25); }
        b.wake();
        run(b, 0, 9.8f, 20);
        assertTrue(b.asleep());
        sound(b);
    }
}
