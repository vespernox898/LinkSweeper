package app.linksweeper;

import android.animation.ValueAnimator;
import android.widget.TextView;
import java.util.Random;

/** Lets a heading settle out of noise, once each time another screen opens. */
final class Decode {
    private static final String NOISE = "\u2588\u2593\u2592\u2591#%&01<>/=";
    private static final int FRAME = 35, STEPS = 14;
    private static String last;

    private Decode() { }

    static void play(TextView v, String text) {
        boolean seen = text.equals(last);
        last = text;
        if (seen || !ValueAnimator.areAnimatorsEnabled()) return;
        v.setContentDescription(text);
        step(v, text, 0, new Random());
    }

    private static void step(TextView v, String text, int at, Random r) {
        int done = text.length() * at / STEPS;
        StringBuilder b = new StringBuilder(text.substring(0, done));
        for (int i = done; i < text.length(); i++) b.append(NOISE.charAt(r.nextInt(NOISE.length())));
        v.setText(b);
        if (done < text.length()) v.postDelayed(() -> step(v, text, at + 1, r), FRAME);
    }
}
