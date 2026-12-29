package app.linksweeper;

import android.graphics.Canvas;
import app.linksweeper.core.Blocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Whoever comes to collect the blocks of the day. Lengths in dp. */
abstract class Crew {
    /** A block on its way into the pipe or the sack. */
    static final class Gulp {
        final String key;
        final float x, y, angle;
        float at;
        Gulp(Blocks.Block b) { key = b.key; x = b.x; y = b.y; angle = b.angle; }
    }

    final Map<String, Integer> eaten = new HashMap<>();
    final List<Gulp> gulps = new ArrayList<>();
    float x, floor;

    void reset() { eaten.clear(); gulps.clear(); }
    final int count() { int n = 0; for (int v : eaten.values()) n += v; return n; }
    final void take(List<Blocks.Block> got) { for (Blocks.Block b : got) { gulps.add(new Gulp(b)); eaten.merge(b.key, 1, Integer::sum); } }
    final void swallow(float share) { for (Iterator<Gulp> it = gulps.iterator(); it.hasNext(); ) if ((it.next().at += share) >= 1) it.remove(); }

    /** Nothing on screen moves any more. */
    abstract boolean resting();
    /** All work is done, so there is something to say. */
    abstract boolean done();
    /** Where the blocks disappear. */
    abstract float mouthX();
    abstract float mouthY();
    /** Nothing moves: already standing at the side. */
    abstract void stand(float width);
    abstract void step(float seconds, Blocks blocks, float width, float floor);
    abstract void draw(Canvas c, int[] dust, float width);
    /** Height of the speaker's head above the floor. */
    abstract float tall();
}
