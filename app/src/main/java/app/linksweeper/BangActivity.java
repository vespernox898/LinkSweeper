package app.linksweeper;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import app.linksweeper.core.Words;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** Takes a text apart into words to pick from. It only sees text the user sends here, and nothing leaves the phone. */
public final class BangActivity extends Activity {
    private static final int LONGEST = 20_000, MOST = 600;

    private final BitSet chosen = new BitSet(); // by character, so the choice survives a change between words and characters
    private String text = "";
    private boolean single;
    private List<Words.Piece> pieces = new ArrayList<>();
    private Theme t;
    private Ui ui;
    private Flow flow;
    private TextView preview, copy, all;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        CharSequence s = i.getCharSequenceExtra(Intent.ACTION_PROCESS_TEXT.equals(i.getAction()) ? Intent.EXTRA_PROCESS_TEXT : Intent.EXTRA_TEXT);
        if (s != null) text = s.length() > LONGEST ? s.subSequence(0, LONGEST).toString() : s.toString();
        if (text.isBlank()) {
            Toast.makeText(this, R.string.bang_empty, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (b != null) {
            single = b.getBoolean("single");
            chosen.or(BitSet.valueOf(b.getByteArray("chosen")));
        }
        t = Theme.of(this, App.get.store);
        ui = new Ui(this, t);
        build();
        fill(b == null);
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putBoolean("single", single);
        b.putByteArray("chosen", chosen.toByteArray());
    }

    private void build() {
        LinearLayout sheet = ui.column();
        sheet.setBackground(t.popup(false));
        sheet.setClickable(true);
        sheet.setPadding(t.dp(18), t.dp(16), t.dp(18), t.dp(16));
        LinearLayout head = ui.line();
        head.addView(ui.bold(getString(R.string.bang), 19), Ui.weight(1));
        head.addView(ui.segments(getResources().getStringArray(R.array.bang_modes), single ? 1 : 0, i -> { single = i == 1; build(); fill(false); }), ui.margins(150, -2, 0, 0, 0, 0));
        sheet.addView(head, ui.margins(-1, -2, 0, 0, 0, 12));
        flow = new Flow(this, t.dp(7));
        Ui.CappedScroll scroll = new Ui.CappedScroll(this, Math.round(getResources().getDisplayMetrics().heightPixels * .5f));
        scroll.addView(flow);
        sheet.addView(scroll);
        preview = ui.text("", 14, t.muted);
        preview.setMinLines(2);
        preview.setMaxLines(2);
        preview.setEllipsize(android.text.TextUtils.TruncateAt.START);
        sheet.addView(preview, ui.margins(-1, -2, 3, 12, 3, 12));
        LinearLayout buttons = ui.line();
        all = ui.button("", false, () -> { boolean any = !chosen.isEmpty(); chosen.clear(); if (!any) chosen.set(0, text.length()); mark(); });
        copy = ui.button(getString(R.string.copy), true, this::copy);
        buttons.addView(all, Ui.weight(1));
        LinearLayout.LayoutParams p = Ui.weight(1.6f);
        p.setMarginStart(t.dp(10));
        buttons.addView(copy, p);
        sheet.addView(buttons);

        FrameLayout root = new FrameLayout(this);
        root.setOnClickListener(v -> finish());
        int wide = Math.min(getResources().getDisplayMetrics().widthPixels - t.dp(20), t.dp(560));
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(wide, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        root.addView(sheet, at);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets bars = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            root.setPadding(bars.left, bars.top, bars.right, bars.bottom + t.dp(10));
            return in;
        });
        setContentView(root);
        int light = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(0, light); // the dimmed app behind is dark enough
    }

    private void fill(boolean burst) {
        pieces = Words.split(text, single, MOST + 1);
        boolean cut = pieces.size() > MOST;
        if (cut) { pieces = pieces.subList(0, MOST); Toast.makeText(this, getString(R.string.bang_long, MOST), Toast.LENGTH_LONG).show(); }
        flow.removeAllViews();
        burst &= ValueAnimator.areAnimatorsEnabled() && pieces.size() <= 200;
        for (int i = 0; i < pieces.size(); i++) {
            Words.Piece p = pieces.get(i);
            TextView v = ui.text(text.substring(p.start(), p.end()), 16, t.fg);
            v.setGravity(Gravity.CENTER);
            v.setMinWidth(t.dp(38));
            v.setMinHeight(t.dp(40));
            v.setMaxLines(3);
            v.setPadding(t.dp(10), t.dp(6), t.dp(10), t.dp(6));
            v.setOnClickListener(x -> { Haptics.tick(); choose(p, !chosen.get(p.start())); mark(); });
            flow.addView(v);
            if (burst) {
                v.setScaleX(.3f);
                v.setScaleY(.3f);
                v.setAlpha(0);
                v.animate().scaleX(1).scaleY(1).alpha(1).setStartDelay(Math.min(i * 9L, 320)).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f));
            }
        }
        mark();
    }

    private void choose(Words.Piece p, boolean on) { chosen.set(p.start(), p.end(), on); }

    /** Shows what is chosen. */
    private void mark() {
        for (int i = 0; i < pieces.size(); i++) {
            TextView v = (TextView) flow.getChildAt(i);
            boolean on = chosen.get(pieces.get(i).start());
            if (v.getBackground() != null && v.isSelected() == on) continue;
            v.setSelected(on);
            v.setTextColor(on ? t.onAccent : t.fg);
            v.setBackground(t.shape(on ? t.accent : t.inset, on ? 0 : t.insetLine, Math.min(t.radiusInset, 12)));
        }
        String s = result();
        preview.setText(s.isEmpty() ? getString(R.string.bang_hint) : s);
        preview.setTextColor(s.isEmpty() ? t.muted : t.fg);
        copy.setEnabled(!s.isEmpty());
        copy.setAlpha(s.isEmpty() ? .45f : 1);
        all.setText(chosen.isEmpty() ? R.string.bang_all : R.string.bang_none);
    }

    private String result() {
        BitSet picked = new BitSet();
        for (int i = 0; i < pieces.size(); i++) if (chosen.get(pieces.get(i).start())) picked.set(i);
        return Words.join(text, pieces, picked);
    }

    private void copy() {
        Popup.write(App.get, result());
        Toast.makeText(this, R.string.bang_copied, Toast.LENGTH_SHORT).show();
        finish();
    }

    /** Lays the words out in rows. Dragging sideways chooses everything passed over; dragging up or down scrolls. */
    private final class Flow extends ViewGroup {
        private final int gap, slop;
        private float downX, downY;
        private int from = -1, passed = -1;
        private boolean on, dragging;
        private BitSet before;

        Flow(Context c, int gap) { super(c); this.gap = gap; slop = ViewConfiguration.get(c).getScaledTouchSlop(); }

        @Override protected void onMeasure(int w, int h) {
            int wide = MeasureSpec.getSize(w);
            for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(MeasureSpec.makeMeasureSpec(wide, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
            setMeasuredDimension(wide, rows(wide, false));
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) { rows(r - l, true); }

        private int rows(int wide, boolean place) {
            int x = 0, y = 0, high = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (x > 0 && (x + v.getMeasuredWidth() > wide || pieces.get(i).newLine())) { x = 0; y += high + gap; high = 0; }
                if (place) v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
                x += v.getMeasuredWidth() + gap;
                high = Math.max(high, v.getMeasuredHeight());
            }
            return y + high;
        }

        private int under(float x, float y) {
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (x >= v.getLeft() - gap / 2f && x < v.getRight() + gap / 2f && y >= v.getTop() - gap / 2f && y < v.getBottom() + gap / 2f) return i;
            }
            return -1;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) { return follow(e); }

        @SuppressLint("ClickableViewAccessibility") // a drag only repeats what single taps can do
        @Override public boolean onTouchEvent(MotionEvent e) { follow(e); return true; }

        private boolean follow(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> { downX = e.getX(); downY = e.getY(); from = under(downX, downY); dragging = false; }
                case MotionEvent.ACTION_MOVE -> {
                    float dx = Math.abs(e.getX() - downX);
                    if (!dragging && from >= 0 && dx > slop && dx > Math.abs(e.getY() - downY)) {
                        dragging = true;
                        passed = -1;
                        on = !chosen.get(pieces.get(from).start());
                        before = (BitSet) chosen.clone();
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    int to = dragging ? under(e.getX(), e.getY()) : -1;
                    if (to >= 0 && to != passed) {
                        Haptics.tick();
                        passed = to;
                        chosen.clear();
                        chosen.or(before);
                        for (int i = Math.min(from, to); i <= Math.max(from, to); i++) choose(pieces.get(i), on);
                        mark();
                    }
                }
                default -> { }
            }
            return dragging;
        }
    }
}
