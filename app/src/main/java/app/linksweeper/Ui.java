package app.linksweeper;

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

    /** Livelier wording in the sweeper look. Warnings, consent and privacy texts always stay as they are. */
    int say(int res) {
        boolean santa = t.style.equals(Theme.CHRISTMAS);
        if (!t.crewed() || t.style.equals(Theme.CHARACTER)) return res;
        if (res == R.string.master_on) return santa ? R.string.xmas_master_on : R.string.fun_master_on;
        if (res == R.string.master_off) return santa ? R.string.xmas_master_off : R.string.fun_master_off;
        if (res == R.string.stats_today) return santa ? R.string.xmas_stats_today : R.string.fun_stats_today;
        if (res == R.string.history) return santa ? R.string.xmas_history : R.string.fun_history;
        if (res == R.string.recent_empty) return santa ? R.string.xmas_recent_empty : R.string.fun_recent_empty;
        if (res == R.string.copied) return santa ? R.string.xmas_copied : R.string.fun_copied;
        if (res == R.string.copy_clean) return santa ? R.string.xmas_copy_clean : R.string.fun_copy_clean;
        if (res == R.string.leave) return santa ? R.string.xmas_leave : R.string.fun_leave;
        if (res == R.string.pop_after) return santa ? R.string.xmas_pop_after : R.string.fun_pop_after;
        if (res == R.plurals.pop_found) return santa ? R.plurals.xmas_pop_found : R.plurals.fun_pop_found;
        if (santa && res == R.string.sweep_none) return R.string.xmas_none;
        if (santa && res == R.plurals.sweep_done) return R.plurals.xmas_done;
        return res;
    }

    LinearLayout column() { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    LinearLayout line() { LinearLayout l = new LinearLayout(c); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    TextView text(CharSequence s, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setLineSpacing(0, 1.12f);
        if (t.style.equals(Theme.CODE)) v.setTypeface(Typeface.MONOSPACE);
        return v;
    }

    TextView bold(CharSequence s, float sp) { return titled(new TextView(c), s, sp); }

    TextView titled(TextView v, CharSequence s, float sp) {
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(t.fg);
        v.setLineSpacing(0, 1.12f);
        v.setTypeface(Typeface.create(t.style.equals(Theme.CODE) ? "monospace" : "sans-serif-medium", Typeface.BOLD));
        return v;
    }

    TextView mono(CharSequence s, float sp) {
        TextView v = text(s, sp, t.fg);
        v.setTypeface(Typeface.MONOSPACE);
        return v;
    }

    LinearLayout card() {
        LinearLayout l = column();
        l.setBackground(t.cardShape());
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

    FrameLayout badge(int res) { return badge(res, t.badge, t.onBadge); }

    FrameLayout badge(int res, int fill, int ink) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(t.shape(fill, 0, t.radiusBadge));
        f.addView(icon(res, ink, 22), new FrameLayout.LayoutParams(t.dp(22), t.dp(22), Gravity.CENTER));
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
        v.setOnClickListener(x -> { Haptics.press(); click.run(); });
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
            l.setOnClickListener(x -> { Haptics.press(); click.run(); });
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
        s.setOnCheckedChangeListener((b, v) -> { Haptics.press(); change.accept(v); });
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
            v.setOnClickListener(x -> { if (!on) { Haptics.tick(); pick.accept(index); } });
            l.addView(v, weight(1));
        }
        return l;
    }

    // Platforms

    private static final Map<String, String[]> PACKAGES = Map.ofEntries(
            Map.entry("Douyin", new String[]{"com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite", "com.ss.android.ugc.aweme.mobile"}),
            Map.entry("Amap", new String[]{"com.autonavi.minimap"}), Map.entry("VK", new String[]{"com.vkontakte.android"}),
            Map.entry("Ozon", new String[]{"ru.ozon.app.android"}), Map.entry("Dzen", new String[]{"ru.zen.android"}), Map.entry("Yandex", new String[]{"com.yandex.searchapp", "ru.yandex.searchplugin"}),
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

    /** What a cleaned link lost besides parameters has no name of its own. */
    String itemName(String n) {
        return switch (n) {
            case "short link" -> c.getString(R.string.item_short);
            case "redirect" -> c.getString(R.string.item_redirect);
            case "path" -> c.getString(R.string.item_path);
            default -> n;
        };
    }

    String platformName(String key) {
        String[] keys = c.getResources().getStringArray(R.array.platform_keys), names = c.getResources().getStringArray(R.array.platform_names);
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(key)) return names[i];
        return key;
    }

    String letter(String key) { return platformName(key).substring(0, 1).toUpperCase(java.util.Locale.ROOT); }

    /** The installed app's own icon, or null. */
    android.graphics.drawable.Drawable appIcon(String key) {
        for (String pkg : PACKAGES.getOrDefault(key, new String[0])) {
            try { return c.getPackageManager().getApplicationIcon(pkg); } catch (PackageManager.NameNotFoundException ignored) { /* not installed */ }
        }
        return null;
    }

    /** The installed app's own icon, a downloaded one, or a plain letter tile; no brand artwork ships with this app. */
    View platformIcon(String key, int sizeDp) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(t.dp(sizeDp), t.dp(sizeDp));
        android.graphics.drawable.Drawable d = appIcon(key);
        if (d != null) {
            ImageView v = new ImageView(c);
            v.setImageDrawable(d);
            v.setLayoutParams(size);
            return v;
        }
        android.graphics.Bitmap site = Icons.get(c, key);
        if (site != null) { // small and often see-through, so it sits on a white tile without being blown up
            ImageView v = new ImageView(c);
            v.setImageBitmap(site);
            int edge = t.dp(sizeDp) / 5;
            v.setPadding(edge, edge, edge, edge);
            v.setBackground(t.shape(0xFFFFFFFF, t.line, 11));
            v.setLayoutParams(size);
            return v;
        }
        TextView v = bold(letter(key), 16);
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
        private final int empty;
        private final float gap, radius;
        Bar(Context c, int[] values, int[] colors, int empty, float gap, float radius) { super(c); this.empty = empty; this.values = values; this.colors = colors; this.gap = gap; this.radius = radius; }
        @Override protected void onDraw(Canvas canvas) {
            int sum = 0, n = 0;
            for (int v : values) { sum += v; if (v > 0) n++; }
            if (sum == 0) {
                paint.setColor(empty);
                canvas.drawRoundRect(0, 0, getWidth(), getHeight(), radius, radius, paint);
                return;
            }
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

    /** Column chart: one bar per value, a label under some of them, the number above the tallest. */
    static final class Columns extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Theme t;
        private final int[] values;
        private final String[] labels;
        private final int look;
        /** @param look 0 bars, 1 line, 2 line with the area below it filled */
        Columns(Context c, Theme t, int[] values, String[] labels, int look) {
            super(c);
            this.t = t;
            this.values = values;
            this.labels = labels;
            this.look = look;
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(11 * c.getResources().getDisplayMetrics().scaledDensity);
        }
        /** A line that comes down to a point, or leaves it upwards, would cross the number above it. */
        private float aside(int i, boolean line) {
            boolean before = i > 0 && values[i - 1] > values[i], after = i < values.length - 1 && values[i + 1] > values[i];
            return !line || before == after ? 0 : (before ? 1 : -1) * (paint.measureText(String.valueOf(values[i])) / 2 + t.dp(5));
        }

        @Override protected void onDraw(Canvas canvas) {
            int n = values.length, top = 0;
            for (int i = 0; i < n; i++) if (values[i] > values[top]) top = i;
            float slot = getWidth() / (float) n, w = Math.min(slot * .62f, t.dp(26)), head = t.dp(18), foot = t.dp(20), room = getHeight() - head - foot, r = Math.min(w / 2, t.dp(6));
            if (look > 0) line(canvas, slot, head, room, Math.max(1, values[top]));
            for (int i = 0; i < n; i++) {
                float x = slot * (i + .5f), h = values[i] == 0 ? t.dp(3) : Math.max(t.dp(6), room * values[i] / values[top]), y = head + room;
                paint.setColor(values[i] == 0 ? t.line : t.accent);
                if (look > 0) {
                    h = room * values[i] / Math.max(1, values[top]);
                    paint.setColor(t.accent);
                    if (n <= 7 || i == top && values[i] > 0) canvas.drawCircle(x, y - h, t.dp(4), paint);
                } else canvas.drawRoundRect(x - w / 2, y - h, x + w / 2, y, Math.min(r, h / 2), Math.min(r, h / 2), paint);
                paint.setColor(t.muted);
                if (values[i] > 0 && (n <= 7 || i == top)) canvas.drawText(String.valueOf(values[i]), x + aside(i, look > 0), y - h - t.dp(5), paint);
                if (labels[i] != null) canvas.drawText(labels[i], Math.max(paint.measureText(labels[i]) / 2, Math.min(getWidth() - paint.measureText(labels[i]) / 2, x)), getHeight() - t.dp(4), paint);
            }
        }
        private void line(Canvas canvas, float slot, float head, float room, int most) {
            android.graphics.Path p = new android.graphics.Path();
            for (int i = 0; i < values.length; i++) {
                float x = slot * (i + .5f), y = head + room - room * values[i] / most;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            paint.setColor(t.line);
            canvas.drawRect(0, head + room, getWidth(), head + room + Math.max(1, t.dp(1)), paint);
            if (look == 2) {
                android.graphics.Path area = new android.graphics.Path(p);
                area.lineTo(slot * (values.length - .5f), head + room);
                area.lineTo(slot * .5f, head + room);
                area.close();
                paint.setColor(Theme.faded(t.accent, .22f));
                canvas.drawPath(area, paint);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(t.dp(2.5f));
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(t.accent);
            canvas.drawPath(p, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    /** Shares of a whole as bars from one common start, which compare more exactly than a ring. */
    static final class Share extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color, rest;
        private final float part;
        Share(Context c, int color, int rest, float part) { super(c); this.color = color; this.rest = rest; this.part = part; }
        @Override protected void onDraw(Canvas canvas) {
            float h = getHeight(), r = h / 2;
            paint.setColor(rest);
            canvas.drawRoundRect(0, 0, getWidth(), h, r, r, paint);
            paint.setColor(color);
            canvas.drawRoundRect(0, 0, Math.max(h, getWidth() * part), h, r, r, paint);
        }
    }

    /** Status light. It pulses only while something is really running, and stays still when animations are off. */
    static final class Light extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        private final boolean live;
        private static final int FRAME = 33;
        private final Runnable tick = this::tick;
        private boolean beating;
        private float at;
        Light(Context c, int color, boolean live) { super(c); this.color = color; this.live = live; }
        /** 60 beats a minute read from the clock, drawn 30 times a second in step with the moving backgrounds. */
        private void tick() {
            long now = android.os.SystemClock.uptimeMillis();
            at = now % 1000 / 1000f;
            invalidate();
            postDelayed(tick, FRAME - now % FRAME);
        }
        @Override public void onVisibilityAggregated(boolean visible) {
            super.onVisibilityAggregated(visible);
            removeCallbacks(tick);
            beating = visible && live && android.animation.ValueAnimator.areAnimatorsEnabled();
            if (beating) tick();
        }
        @Override protected void onDetachedFromWindow() { removeCallbacks(tick); beating = false; super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = getWidth() * .2f;
            if (beating) {
                paint.setColor(Theme.faded(color, .4f * (1 - at)));
                canvas.drawCircle(cx, cy, r + (getWidth() / 2f - r) * at, paint);
                float beat = Math.min(1, bump(.12f, .07f) + .55f * bump(.36f, .08f)); // two sounds, then a rest
                r *= 1 + .3f * beat;
                paint.setColor(Theme.faded(color, .7f + .3f * beat));
            } else paint.setColor(color);
            canvas.drawCircle(cx, cy, r, paint);
        }
        private float bump(float when, float width) { float d = (at - when) / width; return (float) Math.exp(-d * d); }
    }

    /** Shares of a whole. The names and numbers stand beside it, so colour is never the only clue. */
    static final class Ring extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Theme t;
        private final int[] values, colors;
        private final String big, small;
        Ring(Context c, Theme t, int[] values, int[] colors, String big, String small) {
            super(c);
            this.t = t; this.values = values; this.colors = colors; this.big = big; this.small = small;
            paint.setTextAlign(Paint.Align.CENTER);
            setContentDescription(small + " " + big);
        }
        @Override protected void onDraw(Canvas canvas) {
            float thick = t.dp(17), cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - thick / 2, from = -90;
            int sum = 0, n = 0;
            for (int v : values) { sum += v; if (v > 0) n++; }
            if (sum == 0) return;
            float gap = n < 2 ? 0 : (float) Math.toDegrees(t.dp(2) / r), least = n < 2 ? 0 : gap + 3, extra = 0, large = 0;
            for (int v : values) { float a = 360f * v / sum; if (v > 0 && a < least) extra += least - a; else large += a; }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(thick);
            for (int i = 0; i < values.length; i++) {
                if (values[i] == 0) continue;
                float a = 360f * values[i] / sum;
                a = a < least ? least : a - extra * a / large; // a sliver stays visible
                paint.setColor(colors[i]);
                canvas.drawArc(cx - r, cy - r, cx + r, cy + r, from + gap / 2, a - gap, false, paint);
                from += a;
            }
            paint.setStyle(Paint.Style.FILL);
            float sp = getResources().getDisplayMetrics().scaledDensity, room = 2 * r - thick - t.dp(12);
            paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            paint.setTextSize(24 * sp);
            paint.setColor(t.fg);
            canvas.drawText(big, cx, cy + 4 * sp, paint);
            paint.setTypeface(android.graphics.Typeface.DEFAULT);
            paint.setTextSize(12 * sp);
            paint.setColor(t.muted);
            canvas.drawText(TextUtils.ellipsize(small, new android.text.TextPaint(paint), room, TextUtils.TruncateAt.END).toString(), cx, cy + 21 * sp, paint);
        }
    }

    static void add(ViewGroup g, View... views) { for (View v : views) g.addView(v); }

    static Intent launch(Context c) { return new Intent(c, Screens.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); }
}
