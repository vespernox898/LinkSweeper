package app.linksweeper;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;

/** Bottom bar with the four main screens. This one is the plain version; the glass style uses {@link GlassDock}. */
class Dock extends FrameLayout {
    static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_stats, R.drawable.ic_history, R.drawable.ic_settings};
    static final int[] NAMES = {R.string.tab_home, R.string.tab_stats, R.string.tab_history, R.string.settings};

    final Theme t;
    final IntConsumer pick;
    int tab;

    Dock(Context c, Theme t, int tab, IntConsumer pick) { super(c); this.t = t; this.tab = tab; this.pick = pick; }

    static Dock of(Context c, Theme t, int tab, View behind, IntConsumer pick) {
        if (t.style.equals(Theme.GLASS)) return new GlassDock(c, t, tab, pick);
        Dock d = new Dock(c, t, tab, pick);
        d.fill();
        return d;
    }

    /** Height covered at the bottom of the screen, without the system's own bar. */
    int room() { return t.dp(t.style.equals(Theme.CODE) ? 52 : 68); }

    /** The view that scrolls under the bar. */
    void behind(View v) { }

    /** Shows another tab without reporting it back. */
    void select(int i) { if (i != tab) { tab = i; fill(); } }

    /** Space taken by the system's gesture bar. */
    void bottomInset(int px) { setPadding(0, 0, 0, px); }

    private void fill() {
        removeAllViews();
        setClickable(true);
        if (t.style.equals(Theme.CODE)) { Terminal.bar(this, new Ui(getContext(), t), t); return; }
        boolean pills = t.style.equals(Theme.NATIVE);
        setBackgroundColor(pills ? t.card : t.bg);
        Ui ui = new Ui(getContext(), t);
        LinearLayout l = ui.line();
        for (int i = 0; i < ICONS.length; i++) {
            int index = i;
            boolean on = i == tab;
            LinearLayout item = ui.column();
            item.setGravity(Gravity.CENTER);
            FrameLayout mark = new FrameLayout(getContext());
            if (pills && on) mark.setBackground(t.shape(t.selected, 0, 16));
            mark.addView(ui.icon(ICONS[i], on ? pills ? t.onSelected : t.accent : t.muted, 23), new LayoutParams(t.dp(23), t.dp(23), Gravity.CENTER));
            if (on && t.style.equals(Theme.FLUENT)) { // a short line under the page that is open
                View under = new View(getContext());
                under.setBackground(t.shape(t.accent, 0, 1.5f));
                mark.addView(under, new LayoutParams(t.dp(18), t.dp(3), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM));
            }
            item.addView(mark, new LinearLayout.LayoutParams(t.dp(58), t.dp(32)));
            TextView name = on ? ui.bold(getContext().getString(NAMES[i]), 11.5f) : ui.text(getContext().getString(NAMES[i]), 11.5f, t.muted);
            name.setSingleLine();
            name.setGravity(Gravity.CENTER);
            item.addView(name);
            item.setSelected(on);
            item.setContentDescription(getContext().getString(NAMES[i]));
            item.setBackground(ui.press(null));
            item.setOnClickListener(v -> { if (t.blocky()) Pile.knock(v); if (index != tab) { Haptics.tick(); select(index); pick.accept(index); } });
            l.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
        addView(l, new LayoutParams(-1, room()));
        if (!pills) {
            View line = new View(getContext());
            line.setBackgroundColor(t.cardLine);
            addView(line, new LayoutParams(-1, Math.max(1, t.dp(.7f))));
        }
    }
}
