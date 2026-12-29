package app.linksweeper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small command line touches of the code storm look. They decorate; no information exists only here. */
final class Terminal {
    /** What the four main screens would be called in a shell. */
    private static final String[] COMMANDS = {"sweep --watch", "sweep --stats", "sweep --log", "sweep --config"}, FOLDERS = {"", "/stats", "/log", "/config"};
    private static String last;

    private Terminal() { }

    /** A prompt with a blinking cursor. The command types itself when another screen opens. */
    static View prompt(Ui ui, Theme t, Context c, int tab, boolean main) {
        LinearLayout l = ui.line();
        l.setPadding(t.dp(6), t.dp(8), 0, 0);
        l.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        l.addView(ui.text("~" + (main ? "" : FOLDERS[tab]) + " $ ", 13, t.muted));
        TextView v = ui.text("", 13, t.accent);
        l.addView(v);
        l.addView(new Cursor(c, t.accent), ui.margins(8, 15, 1, 0, 0, 0));
        String s = main ? COMMANDS[tab] : "", key = tab + s;
        if (key.equals(last) || !ValueAnimator.areAnimatorsEnabled()) v.setText(s); else type(v, s, 1);
        last = key;
        return l;
    }

    private static void type(TextView v, String s, int n) {
        if (n > s.length()) return;
        v.setText(s.substring(0, n));
        v.postDelayed(() -> type(v, s, n + 1), 28);
    }

    /** Blinks twice in two seconds and costs two redraws for it. */
    private static final class Cursor extends View {
        private static final int HALF = 530;
        private final Paint paint = new Paint();
        private final Runnable tick = this::tick;
        private boolean blinks;
        Cursor(Context c, int color) { super(c); paint.setColor(color); }
        private void tick() { invalidate(); postDelayed(tick, HALF - SystemClock.uptimeMillis() % HALF); }
        @Override public void onVisibilityAggregated(boolean visible) {
            super.onVisibilityAggregated(visible);
            removeCallbacks(tick);
            blinks = visible && ValueAnimator.areAnimatorsEnabled();
            if (blinks) tick();
        }
        @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas canvas) { if (!blinks || SystemClock.uptimeMillis() / HALF % 2 == 0) canvas.drawRect(0, 0, getWidth(), getHeight(), paint); }
    }

    /** A thin box whose corners are drawn brighter, like a window in a terminal. */
    static final class Frame extends Drawable {
        private final Paint fill = new Paint(), line = new Paint(), corner = new Paint();
        private final float arm;
        Frame(Theme t, int color) {
            fill.setColor(color);
            line.setColor(t.cardLine);
            line.setStrokeWidth(Math.max(1, t.dp(1)));
            line.setStyle(Paint.Style.STROKE);
            corner.setColor(t.accent);
            corner.setStrokeWidth(Math.max(2, t.dp(1.6f)));
            arm = t.dp(11);
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float h = corner.getStrokeWidth() / 2, l = b.left + h, t = b.top + h, r = b.right - h, d = b.bottom - h;
            c.drawRect(b, fill);
            c.drawRect(l, t, r, d, line);
            for (int i = 0; i < 4; i++) {
                boolean right = i % 2 == 1, low = i > 1;
                float x = right ? r : l, y = low ? d : t;
                c.drawLine(x + (right ? h : -h), y, x + (right ? -arm : arm), y, corner);
                c.drawLine(x, y + (low ? h : -h), x, y + (low ? -arm : arm), corner);
            }
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** One cleaned link as a line of a log: time, platform, how many parts went and what they were called. */
    static CharSequence log(Theme t, String time, String platform, Store.Entry e) {
        android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder();
        piece(s, time + " ", t.muted);
        piece(s, platform + " ", t.accent);
        piece(s, "-" + e.count(), t.strong);
        if (!e.removed().isEmpty()) piece(s, " " + e.removed(), t.fg);
        if (e.partial()) piece(s, " (partial)", t.muted);
        return s;
    }

    private static void piece(android.text.SpannableStringBuilder s, String text, int color) { s.append(text, new android.text.style.ForegroundColorSpan(color), 0); }

    /** The four screens as the windows of a terminal multiplexer. */
    static void bar(Dock dock, Ui ui, Theme t) {
        Context c = dock.getContext();
        dock.setBackgroundColor(t.tint(0xFF07140B));
        LinearLayout l = ui.line();
        TextView name = ui.bold("[ls]", 13);
        name.setTextColor(t.onAccent);
        name.setBackgroundColor(t.accent);
        name.setGravity(Gravity.CENTER);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        l.addView(name, new LinearLayout.LayoutParams(t.dp(48), -1));
        for (int i = 0; i < Dock.NAMES.length; i++) {
            int index = i;
            boolean on = i == dock.tab;
            String s = c.getString(Dock.NAMES[i]);
            TextView v = on ? ui.bold(i + ":" + s + "*", 13) : ui.text(i + ":" + s, 13, t.muted);
            if (on) { v.setTextColor(t.accent); v.setBackgroundColor(t.selected & 0x80FFFFFF); }
            v.setGravity(Gravity.CENTER);
            v.setSingleLine();
            v.setSelected(on);
            v.setContentDescription(s);
            if (!on) v.setBackground(ui.press(null));
            v.setOnClickListener(x -> { if (index != dock.tab) { Haptics.tick(); dock.select(index); dock.pick.accept(index); } });
            l.addView(v, new LinearLayout.LayoutParams(0, -1, 1));
        }
        dock.addView(l, new Dock.LayoutParams(-1, dock.room()));
    }
}
