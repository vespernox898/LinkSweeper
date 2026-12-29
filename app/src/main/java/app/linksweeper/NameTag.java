package app.linksweeper;

import android.animation.ValueAnimator;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.PowerManager;
import android.view.View;
import android.widget.TextView;
import java.util.Random;

/** The maker's name: it appears once letter by letter, then a slow band of colour moves through it. */
final class NameTag implements View.OnAttachStateChangeListener {
    private static final int BLOCKS = 0, TYPED = 1, GOTHIC = 2, LOOKS = 3;
    private static final String NOISE = "\u2588\u2593\u2592\u2591#%&$@*+=?";
    private static final long PER_LETTER = 110, BAND = 6000, FRAME = 40;

    private final TextView view;
    private final String name;
    private final int[] colours;
    private final Matrix move = new Matrix();
    private final Random random = new Random();
    private final Runnable tick = this::tick;
    private LinearGradient band;
    private float width;
    private int look = BLOCKS;
    private long from;

    NameTag(TextView view, String name, Theme t) {
        this.view = view;
        this.name = name;
        colours = t.dark ? new int[]{0xFF7DB4FF, 0xFFC4A1FF, 0xFFFF9EC7, 0xFFFFD08A, 0xFF7DE3D0, 0xFF7DB4FF} : new int[]{0xFF1F5FD0, 0xFF7A3FD6, 0xFFC02A78, 0xFFA85A00, 0xFF00796B, 0xFF1F5FD0};
        view.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        view.setMaxLines(1);
        view.setContentDescription(name);
        view.addOnAttachStateChangeListener(this);
        settle();
    }

    /** Plays the next of the three looks. */
    void next() {
        look = (look + 1) % LOOKS;
        if (look == GOTHIC && !view.getPaint().hasGlyph(gothic("v"))) look = BLOCKS;
        settle();
        play();
    }

    private String shown() { return look == GOTHIC ? gothic(name) : name; }

    private void settle() {
        view.setTextSize(look == GOTHIC ? 18 : 14); // blackletter is drawn small
        view.setText(shown());
        width = Math.max(1, view.getPaint().measureText(name) * 1.6f);
        band = new LinearGradient(0, 0, width, 0, colours, null, Shader.TileMode.REPEAT);
        view.getPaint().setShader(band);
        view.invalidate();
    }

    private void play() {
        view.removeCallbacks(tick);
        if (!view.isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled() || view.getContext().getSystemService(PowerManager.class).isPowerSaveMode()) return;
        from = System.nanoTime() / 1_000_000;
        tick();
    }

    private void tick() {
        long at = System.nanoTime() / 1_000_000 - from;
        int done = (int) (at / PER_LETTER), n = name.length();
        if (view.isShown()) {
            if (done <= n + 1) view.setText(done > n ? shown() : part(done, at));
            move.setTranslate(width * (at % BAND) / BAND, 0);
            band.setLocalMatrix(move);
            view.getPaint().setShader(band);
            view.invalidate();
        }
        view.postDelayed(tick, FRAME);
    }

    private String part(int done, long at) {
        StringBuilder b = new StringBuilder(look == GOTHIC ? gothic(name.substring(0, done)) : name.substring(0, done));
        if (look == TYPED) return b.append(at / 300 % 2 == 0 ? '_' : ' ').toString();
        for (int i = done; i < name.length(); i++) b.append(NOISE.charAt(i > done + 3 ? random.nextInt(4) : random.nextInt(NOISE.length())));
        return b.toString();
    }

    /** Blackletter from the mathematical alphabet, so no font has to be shipped. */
    private static String gothic(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) b.appendCodePoint(c >= 'a' && c <= 'z' ? 0x1D51E + c - 'a' : c >= '0' && c <= '9' ? 0x1D7CE + c - '0' : c);
        return b.toString();
    }

    @Override public void onViewAttachedToWindow(View v) { play(); }
    @Override public void onViewDetachedFromWindow(View v) { view.removeCallbacks(tick); }
}
