package app.linkscrub;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Small view factory shared by the app screens and the popup. */
final class Ui {
    final Context c;
    final Theme t;

    Ui(Context c, Theme t) { this.c = c; this.t = t; }

    LinearLayout column() { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    LinearLayout line() { LinearLayout l = new LinearLayout(c); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    TextView text(CharSequence s, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setLineSpacing(0, 1.12f);
        return v;
    }

    TextView bold(CharSequence s, float sp) {
        TextView v = text(s, sp, t.fg);
        v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return v;
    }

    TextView mono(CharSequence s, float sp) {
        TextView v = text(s, sp, t.fg);
        v.setTypeface(Typeface.MONOSPACE);
        return v;
    }

    LinearLayout card() {
        LinearLayout l = column();
        l.setBackground(t.shape(t.card, t.cardLine, t.radius));
        l.setPadding(t.dp(18), t.dp(16), t.dp(18), t.dp(16));
        l.setLayoutParams(margins(-1, -2, 0, 0, 0, 12));
        return l;
    }

    LinearLayout listCard() {
        LinearLayout l = card();
        l.setPadding(t.dp(18), t.dp(5), t.dp(18), t.dp(5));
        return l;
    }

    LinearLayout inset() {
        LinearLayout l = column();
        l.setBackground(t.shape(t.inset, t.insetLine, t.radiusInset));
        return l;
    }

    LinearLayout.LayoutParams margins(int w, int h, int l, int top, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w < 0 ? w : t.dp(w), h < 0 ? h : t.dp(h));
        p.setMargins(t.dp(l), t.dp(top), t.dp(r), t.dp(b));
        return p;
    }

    static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, -2, w); }

    ImageView icon(int res, int color, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(color));
        v.setLayoutParams(new LinearLayout.LayoutParams(t.dp(sizeDp), t.dp(sizeDp)));
        return v;
    }

    FrameLayout badge(int res) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(t.shape(t.badge, 0, t.radiusBadge));
        f.addView(icon(res, t.onBadge, 22), new FrameLayout.LayoutParams(t.dp(22), t.dp(22), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(t.dp(42), t.dp(42)));
        return f;
    }

    TextView chip(CharSequence s) {
        TextView v = text(s, 12.5f, t.onChip);
        v.setBackground(t.shape(t.chip, 0, 99));
        v.setPadding(t.dp(11), t.dp(5), t.dp(11), t.dp(5));
        v.setSingleLine();
        return v;
    }

    Drawable press(Drawable d) { return new RippleDrawable(ColorStateList.valueOf(Theme.faded(t.fg, .14f)), d, d == null ? t.shape(0xFFFFFFFF, 0, 12) : null); }

    TextView button(CharSequence s, boolean primary, Runnable click) {
        TextView v = bold(s, 15);
        v.setGravity(Gravity.CENTER);
        v.setMaxLines(2);
        v.setTextColor(primary ? t.onAccent : t.fg);
        v.setBackground(press(t.shape(primary ? t.accent : t.button2, primary ? 0 : t.insetLine, t.radiusButton)));
        v.setMinHeight(t.dp(48));
        v.setPadding(t.dp(14), t.dp(6), t.dp(14), t.dp(6));
        v.setOnClickListener(x -> click.run());
        return v;
    }

    TextView smallButton(CharSequence s, Runnable click) {
        TextView v = button(s, true, click);
        v.setTextSize(13);
        v.setMinHeight(t.dp(38));
        return v;
    }

    void divider(LinearLayout into) {
        if (into.getChildCount() == 0) return;
        View v = new View(c);
        v.setBackgroundColor(t.line);
        into.addView(v, new LinearLayout.LayoutParams(-1, Math.max(1, t.dp(.7f))));
    }

    /** A row that can be tapped ends in an arrow; one that only shows a value does not. */
    TextView row(LinearLayout into, CharSequence label, CharSequence value, Runnable click) {
        return row(into, label, value, click, R.drawable.ic_back, 180);
    }

    TextView row(LinearLayout into, CharSequence label, CharSequence value, Runnable click, int mark, float turn) {
        divider(into);
        LinearLayout l = line();
        l.setMinimumHeight(t.dp(50));
        TextView name = text(label, 15, t.fg);
        TextView val = text(value, 14, t.muted);
        val.setGravity(Gravity.END);
        val.setMaxLines(2);
        val.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(name, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams p = weight(1);
        p.setMarginStart(t.dp(16));
        l.addView(val, p);
        if (click != null) {
            View end = icon(mark, t.muted, 16);
            end.setRotation(turn);
            l.addView(end);
            ((LinearLayout.LayoutParams) end.getLayoutParams()).setMarginStart(t.dp(6));
            l.setBackground(press(null));
            l.setOnClickListener(x -> click.run());
        }
        into.addView(l);
        return val;
    }

    Switch toggle(LinearLayout into, CharSequence label, boolean on, Consumer<Boolean> change) {
        divider(into);
        Switch s = new Switch(c);
        s.setText(label);
        s.setTextSize(15);
        s.setTextColor(t.fg);
        s.setMinHeight(t.dp(50));
        s.setChecked(on);
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(st, new int[]{t.accent, t.dark ? 0xFFB5BAC2 : 0xFFFFFFFF}));
        s.setTrackTintList(new ColorStateList(st, new int[]{Theme.faded(t.accent, .5f), Theme.faded(t.fg, .28f)}));
        s.setOnCheckedChangeListener((b, v) -> change.accept(v));
        into.addView(s, new LinearLayout.LayoutParams(-1, -2));
        return s;
    }

    LinearLayout segments(String[] names, int selected, IntConsumer pick) {
        LinearLayout l = line();
        l.setBackground(t.shape(t.inset, t.insetLine, t.radiusButton));
        l.setPadding(t.dp(3), t.dp(3), t.dp(3), t.dp(3));
        for (int i = 0; i < names.length; i++) {
            boolean on = i == selected;
            int index = i;
            TextView v = on ? bold(names[i], 13.5f) : text(names[i], 13.5f, t.muted);
            if (on) { v.setTextColor(t.onSelected); v.setBackground(t.shape(t.selected, 0, t.radiusButton - 3)); }
            v.setGravity(Gravity.CENTER);
            v.setPadding(t.dp(4), t.dp(9), t.dp(4), t.dp(9));
            v.setSelected(on);
            v.setOnClickListener(x -> { if (!on) pick.accept(index); });
            l.addView(v, weight(1));
        }
        return l;
    }

    // Platforms

    private static final Map<String, String[]> PACKAGES = Map.ofEntries(
            Map.entry("Douyin", new String[]{"com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite", "com.ss.android.ugc.aweme.mobile"}),
            Map.entry("Kuaishou", new String[]{"com.smile.gifmaker", "com.kuaishou.nebula"}),
            Map.entry("Bilibili", new String[]{"tv.danmaku.bili", "com.bilibili.app.in"}),
            Map.entry("Xiaohongshu", new String[]{"com.xingin.xhs"}), Map.entry("Weibo", new String[]{"com.sina.weibo"}),
            Map.entry("Zhihu", new String[]{"com.zhihu.android"}), Map.entry("Taobao", new String[]{"com.taobao.taobao", "com.tmall.wireless"}),
            Map.entry("JD", new String[]{"com.jingdong.app.mall"}), Map.entry("Pinduoduo", new String[]{"com.xunmeng.pinduoduo"}),
            Map.entry("NetEase Music", new String[]{"com.netease.cloudmusic"}), Map.entry("X", new String[]{"com.twitter.android"}),
            Map.entry("TikTok", new String[]{"com.zhiliaoapp.musically", "com.ss.android.ugc.trill"}),
            Map.entry("Instagram", new String[]{"com.instagram.android"}), Map.entry("Threads", new String[]{"com.instagram.barcelona"}),
            Map.entry("Facebook", new String[]{"com.facebook.katana"}), Map.entry("YouTube", new String[]{"com.google.android.youtube"}),
            Map.entry("Reddit", new String[]{"com.reddit.frontpage"}), Map.entry("Pinterest", new String[]{"com.pinterest"}),
            Map.entry("LinkedIn", new String[]{"com.linkedin.android"}), Map.entry("Spotify", new String[]{"com.spotify.music"}),
            Map.entry("Netflix", new String[]{"com.netflix.mediaclient"}), Map.entry("Amazon", new String[]{"com.amazon.mShop.android.shopping"}),
            Map.entry("AliExpress", new String[]{"com.alibaba.aliexpresshd"}), Map.entry("Douban", new String[]{"com.douban.frodo"}),
            Map.entry("SMZDM", new String[]{"com.smzdm.client.android"}));

    String platformName(String key) {
        String[] keys = c.getResources().getStringArray(R.array.platform_keys), names = c.getResources().getStringArray(R.array.platform_names);
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(key)) return names[i];
        return key;
    }

    /** The installed app's own icon, or a plain letter tile; no brand artwork ships with this app. */
    View platformIcon(String key, int sizeDp) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(t.dp(sizeDp), t.dp(sizeDp));
        for (String pkg : PACKAGES.getOrDefault(key, new String[0])) {
            try {
                ImageView v = new ImageView(c);
                v.setImageDrawable(c.getPackageManager().getApplicationIcon(pkg));
                v.setLayoutParams(size);
                return v;
            } catch (PackageManager.NameNotFoundException ignored) { /* not installed */ }
        }
        TextView v = bold(platformName(key).substring(0, 1).toUpperCase(java.util.Locale.ROOT), 16);
        v.setGravity(Gravity.CENTER);
        v.setBackground(t.shape(t.inset, t.line, 11));
        v.setLayoutParams(size);
        return v;
    }

    static final class CappedScroll extends ScrollView {
        private final int max;
        CappedScroll(Context c, int max) { super(c); this.max = max; }
        @Override protected void onMeasure(int w, int h) { super.onMeasure(w, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST)); }
    }

    /** Stacked bar of the four tracking groups. */
    static final class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] values, colors;
        private final float gap, radius;
        Bar(Context c, int[] values, int[] colors, float gap, float radius) { super(c); this.values = values; this.colors = colors; this.gap = gap; this.radius = radius; }
        @Override protected void onDraw(Canvas canvas) {
            int sum = 0, n = 0;
            for (int v : values) { sum += v; if (v > 0) n++; }
            if (sum == 0) return;
            float room = getWidth() - gap * (n - 1), x = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] == 0) continue;
                float w = room * values[i] / sum;
                paint.setColor(colors[i]);
                canvas.drawRoundRect(x, 0, x + w, getHeight(), radius, radius, paint);
                x += w + gap;
            }
        }
    }

    /** One bar per day with its number above and the weekday below. */
    View week(int[] values) {
        LinearLayout l = line();
        l.setGravity(Gravity.BOTTOM);
        int max = 1;
        for (int v : values) max = Math.max(max, v);
        for (int i = 0; i < values.length; i++) {
            LinearLayout day = column();
            day.setGravity(Gravity.CENTER_HORIZONTAL);
            day.addView(text(values[i] == 0 ? "" : String.valueOf(values[i]), 11.5f, t.muted));
            View bar = new View(c);
            bar.setBackground(t.shape(values[i] == 0 ? t.line : i == values.length - 1 ? t.accent : Theme.faded(t.accent, .55f), 0, 7));
            day.addView(bar, margins(26, Math.max(4, Math.round(92f * values[i] / max)), 0, 3, 0, 6));
            java.time.LocalDate d = java.time.LocalDate.now().minusDays(values.length - 1 - i);
            TextView name = text(d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.NARROW, c.getResources().getConfiguration().getLocales().get(0)), 12, i == values.length - 1 ? t.fg : t.muted);
            day.addView(name);
            l.addView(day, weight(1));
        }
        return l;
    }

    static void add(ViewGroup g, View... views) { for (View v : views) g.addView(v); }

    static Intent launch(Context c) { return new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); }
}
