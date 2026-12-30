package app.linksweeper;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentCallbacks;
import android.content.Context;
import android.content.res.Configuration;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import app.linksweeper.core.Kind;
import app.linksweeper.core.LinkCheck;
import app.linksweeper.core.LinkResult;
import app.linksweeper.core.Passphrase;
import app.linksweeper.core.Removed;
import app.linksweeper.core.ScanResult;
import app.linksweeper.core.Scrubber;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The card shown over other apps after a copy. The clipboard changes only when a copy button is tapped. */
final class Popup implements ComponentCallbacks {
    static final String ISLAND = "island", TOP = "top", BOTTOM = "bottom";
    private static final long TIMEOUT = 15_000, PILL_TIMEOUT = 7_000, DONE_TIMEOUT = 1_100;

    private final App app;
    private Dialog dialog;
    private Island island;
    private Hanger hanger;
    private ScanResult result;
    private String error;
    private boolean busy;
    private boolean connected;
    private boolean demo;
    /** The window lists earlier links instead of a copy. */
    private boolean recent;
    /** Only says what has been done; there is nothing left to choose. */
    private boolean done;
    private String source;
    private final Runnable close = this::dismiss;

    /** The user's choice, or what suits this phone. */
    static String place(App app) {
        String s = app.store.place();
        return !s.isEmpty() ? s : Island.suits(app) ? ISLAND : BOTTOM;
    }

    Popup(App app) { this.app = app; app.registerComponentCallbacks(this); }

    void show(ScanResult r) { show(r, null); }

    /** The source is the app that put the text on the clipboard, so a copy the user never made can be recognised. */
    void show(ScanResult r, String from) {
        if (!Settings.canDrawOverlays(app)) return;
        if (showing() && !done && !recent && result != null && result.text().equals(r.text())) { restartTimer(); return; }
        close(false);
        demo = recent = false;
        source = from;
        result = r;
        error = null;
        busy = false;
        connected = false;
        render();
    }

    /** Cleans at once, for platforms the user switched on. The capsule says so and can put the original back. */
    void clean(ScanResult r) {
        write(app, r.rewrittenText());
        app.store.record(r.links());
        if (!Settings.canDrawOverlays(app)) return;
        close(false);
        demo = recent = busy = false;
        source = error = null;
        result = r;
        int items = 0;
        for (LinkResult l : r.links()) items += l.removed().size();
        boolean hole = place(app).equals(ISLAND);
        Theme t = hole ? Theme.island(app, app.store) : Theme.of(app, app.store);
        Ui ui = new Ui(app, t);
        island = Island.create(app, t, hole);
        int gap = island.holeGap();
        LinearLayout l = pillLine(ui, t, R.drawable.ic_check, t.accent, app.getResources().getQuantityString(R.plurals.auto_done, items, items), gap > 0 ? 96 : 230);
        TextView b = small(ui, t, R.string.auto_undo, () -> { write(app, r.text()); finish(R.string.auto_undone); });
        if (gap > 0) l = aroundHole(ui, t, l, b, gap); else l.addView(b, ui.margins(-2, 32, 12, 0, 6, 0));
        l.setOnTouchListener(new Swipe(-1, () -> { }));
        island.show(l, null, false);
        done = true;
        app.main.postDelayed(close, PILL_TIMEOUT);
    }

    private TextView small(Ui ui, Theme t, int text, Runnable act) {
        TextView b = ui.button(app.getString(text), true, act);
        b.setTextSize(13);
        b.setMinHeight(0);
        b.setPadding(t.dp(15), 0, t.dp(15), 0);
        b.setBackground(ui.press(t.shape(t.accent, 0, 99)));
        return b;
    }

    /** The last cleaned links, asked for from the quick settings. */
    void recent() {
        if (!Settings.canDrawOverlays(app)) return;
        close(false);
        demo = busy = connected = false;
        source = error = null;
        result = new ScanResult("", List.of(), Passphrase.NONE);
        recent = true;
        render(true);
    }

    private View links(Ui ui, Theme t) {
        LinearLayout box = ui.column();
        box.setPadding(t.dp(18), t.dp(16) + (island == null ? 0 : island.cardInset()), t.dp(18), t.dp(10));
        box.setOnTouchListener(new Swipe(island == null ? 1 : -1, null));
        box.addView(ui.bold(app.getString(R.string.recent_title), 17), ui.margins(-1, -2, 0, 0, 0, 6));
        List<Store.Entry> all = app.store.history();
        if (all.isEmpty()) box.addView(ui.text(app.getString(R.string.recent_none), 14, t.muted), ui.margins(-1, -2, 0, 4, 0, 12));
        for (Store.Entry e : all.subList(0, Math.min(5, all.size()))) {
            ui.divider(box);
            LinearLayout l = ui.line();
            l.setMinimumHeight(t.dp(52));
            l.addView(ui.platformIcon(e.platform(), 32));
            TextView v = ui.mono(e.url().replaceFirst("^https?://(www\\.)?", ""), 13);
            v.setSingleLine();
            v.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams p = Ui.weight(1);
            p.setMargins(t.dp(12), 0, t.dp(8), 0);
            l.addView(v, p);
            l.addView(ui.icon(R.drawable.ic_copy, t.muted, 18));
            l.setBackground(ui.press(null));
            l.setOnClickListener(x -> { Haptics.press(); write(app, e.url()); finish(R.string.copied); });
            box.addView(l);
        }
        return box;
    }

    /** Shows a made-up link so the user can see the chosen place. Its button changes nothing. */
    void demo() {
        app.scan("https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared", r -> {
            if (r == null || !r.isInteresting()) return;
            close(false);
            source = null;
            show(r);
            demo = true;
        });
    }

    /** Links that deceive or spy, by address, each with its reasons; sites the user trusts are left out. */
    static Map<LinkResult, Map<LinkCheck.Hint, String>> alarms(App app, ScanResult r) {
        Map<LinkResult, Map<LinkCheck.Hint, String>> out = new java.util.LinkedHashMap<>();
        Set<String> trusted = app.store.trusted();
        for (LinkResult l : r.links()) {
            Map<LinkCheck.Hint, String> hints = new EnumMap<>(LinkCheck.Hint.class);
            // A redirect link is judged by both ends
            for (String s : List.of(l.original(), l.cleaned())) if (!trusted.contains(LinkCheck.site(s))) hints.putAll(LinkCheck.alarms(s));
            if (!hints.isEmpty()) out.put(l, hints);
        }
        return out;
    }

    private static boolean spies(Map<LinkResult, Map<LinkCheck.Hint, String>> risks) {
        for (Map<LinkCheck.Hint, String> h : risks.values()) if (!h.containsKey(LinkCheck.Hint.LOGGER)) return false;
        return true;
    }

    private boolean showing() { return dialog != null || island != null || hanger != null; }

    void dismiss() { close(true); }

    private void close(boolean animate) {
        app.main.removeCallbacks(close);
        done = false;
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (island != null) {
            if (animate) island.leave(null); else island.remove();
            island = null;
        }
        if (hanger != null) {
            if (animate) hanger.leave(); else hanger.remove();
            hanger = null;
        }
    }

    private void restartTimer() {
        app.main.removeCallbacks(close);
        if (done) { app.main.postDelayed(close, PILL_TIMEOUT); return; }
        if (!busy) app.main.postDelayed(close, (hanger != null || island != null && !island.isOpen()) && alarms(app, result).isEmpty() ? PILL_TIMEOUT : TIMEOUT);
    }

    @Override public void onConfigurationChanged(Configuration c) { if (done) { close(false); return; } if (showing()) { if (island != null) { island.remove(); island = null; } if (hanger != null) { hanger.remove(); hanger = null; } render(); } }
    @Override public void onLowMemory() { }

    private void render() { render(recent || error != null || island != null && island.isOpen()); }

    private void render(boolean open) {
        String place = place(app);
        if (place.equals(BOTTOM)) { renderCard(); return; }
        // The Sweeper or Santa says it himself, unless there is a warning to give
        if (!open && island == null && place.equals(ISLAND) && Theme.of(app, app.store).crewed() && Hanger.suits(app) && alarms(app, result).isEmpty()) {
            Theme own = Theme.of(app, app.store);
            if (hanger == null) hanger = new Hanger(app, own);
            hanger.say(bubble(new Ui(app, own), own));
            restartTimer();
            return;
        }
        if (hanger != null) { hanger.leave(); hanger = null; }
        Theme t = place.equals(ISLAND) ? Theme.island(app, app.store) : Theme.of(app, app.store);
        Ui ui = new Ui(app, t);
        if (island == null) island = Island.create(app, t, place.equals(ISLAND));
        island.show(pill(ui, t), content(ui, t), open);
        restartTimer();
    }

    /** What the Sweeper says: the same words as the capsule, one above the other. */
    private View bubble(Ui ui, Theme t) {
        List<LinkResult> shorts = new ArrayList<>();
        int items = 0;
        for (LinkResult l : result.links()) {
            items += l.removed().size();
            if (l.status() == LinkResult.Status.SHORT_LINK) shorts.add(l);
        }
        boolean code = result.links().isEmpty();
        String text = code ? app.getString(result.passphrase() == Passphrase.TAOBAO ? R.string.pop_code_taobao : R.string.pop_code_douyin)
                : items > 0 ? app.getResources().getQuantityString(ui.say(R.plurals.pop_found), items, items)
                : app.getString(busy ? R.string.expanding : R.string.pop_short, platformOf(ui, shorts));
        Runnable act = items > 0 ? this::copy : code || busy || app.store.localMode() ? null : () -> expand(shorts);
        LinearLayout l = words(ui, t, text);
        if (act != null) {
            TextView b = ui.button(app.getString(items > 0 ? R.string.copy : R.string.expand_short), true, act);
            b.setTextSize(13);
            b.setMinHeight(0);
            b.setPadding(t.dp(18), 0, t.dp(18), 0);
            b.setBackground(ui.press(t.shape(t.accent, 0, 99)));
            l.addView(b, ui.margins(-2, 32, 0, 8, 0, 0));
        }
        l.setOnTouchListener(new Swipe(-1, () -> { render(true); }));
        return l;
    }

    private LinearLayout words(Ui ui, Theme t, String text) {
        LinearLayout l = ui.column();
        l.setPadding(t.dp(14), t.dp(11), t.dp(14), t.dp(11));
        TextView v = ui.bold(text, 14);
        v.setMaxWidth(hanger.room() - t.dp(28));
        v.setMaxLines(3);
        v.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(v, new LinearLayout.LayoutParams(-2, -2));
        return l;
    }

    /** One line: what was found and the one thing to do about it. A tap anywhere else opens the full card. */
    private View pill(Ui ui, Theme t) {
        if (recent) return pillLine(ui, t, R.drawable.ic_copy, t.accent, app.getString(R.string.recent_title), island.holeGap() > 0 ? 96 : 230);
        Map<LinkResult, Map<LinkCheck.Hint, String>> risks = alarms(app, result);
        boolean risk = !risks.isEmpty();
        List<LinkResult> shorts = new ArrayList<>();
        int items = 0;
        for (LinkResult l : result.links()) {
            items += l.removed().size();
            if (l.status() == LinkResult.Status.SHORT_LINK) shorts.add(l);
        }
        boolean code = result.links().isEmpty();
        String text = code ? app.getString(result.passphrase() == Passphrase.TAOBAO ? R.string.pop_code_taobao : R.string.pop_code_douyin)
                : items > 0 ? app.getResources().getQuantityString(ui.say(R.plurals.pop_found), items, items)
                : app.getString(busy ? R.string.expanding : R.string.pop_short, platformOf(ui, shorts));
        int gap = island.holeGap();
        if (risk) text = app.getString(gap > 0 ? R.string.risk_short : spies(risks) ? R.string.risk_logger : R.string.risk_fake);
        else if (gap > 0 && items > 0) text = app.getResources().getQuantityString(R.plurals.pop_found_short, items, items);
        LinearLayout l = pillLine(ui, t, risk ? R.drawable.ic_warn : items > 0 ? R.drawable.ic_shield : R.drawable.ic_link, risk ? t.danger : t.accent, text, gap > 0 ? 96 : 230);
        TextView b = null;
        Runnable act = risk ? () -> { island.open(); restartTimer(); } : items > 0 ? this::copy : code || busy || app.store.localMode() ? null : () -> expand(shorts);
        if (act != null) {
            b = ui.button(app.getString(risk ? R.string.risk_look : items > 0 ? R.string.copy : R.string.expand_short), true, act);
            b.setTextSize(13);
            b.setMinHeight(0);
            b.setPadding(t.dp(15), 0, t.dp(15), 0);
            b.setBackground(ui.press(t.shape(risk ? t.danger : t.accent, 0, 99)));
            if (risk) b.setTextColor(onDanger(t));
            if (gap == 0) l.addView(b, ui.margins(-2, 32, 12, 0, 6, 0));
        }
        if (gap > 0) l = aroundHole(ui, t, l, b, gap);
        l.setOnTouchListener(new Swipe(-1, () -> { island.open(); restartTimer(); }));
        return l;
    }

    /** Text left of the hole, button right of it, both sides equally wide so the hole stays in the middle. */
    private LinearLayout aroundHole(Ui ui, Theme t, View left, View right, int gap) {
        LinearLayout end = ui.line(), all = ui.line();
        end.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        if (right != null) end.addView(right, ui.margins(-2, 30, 4, 0, 7, 0));
        int any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        left.measure(any, any);
        end.measure(any, any);
        int side = Math.max(left.getMeasuredWidth(), end.getMeasuredWidth());
        all.addView(left, new LinearLayout.LayoutParams(side, -1));
        all.addView(new View(app), new LinearLayout.LayoutParams(gap, 1));
        all.addView(end, new LinearLayout.LayoutParams(side, -1));
        return all;
    }

    private LinearLayout pillLine(Ui ui, Theme t, int icon, int color, String text, int maxWidth) {
        LinearLayout l = ui.line();
        l.setPadding(t.dp(14), 0, 0, 0);
        l.addView(ui.icon(icon, color, 19));
        TextView v = ui.bold(text, 14);
        v.setSingleLine();
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setMaxWidth(t.dp(maxWidth));
        v.setPadding(t.dp(9), 0, t.dp(6), 0);
        l.addView(v);
        return l;
    }

    private static int onDanger(Theme t) { return t.dark ? 0xFF3A0B07 : 0xFFFFFFFF; }

    private void renderCard() {
        Theme t = Theme.of(app, app.store);
        Ui ui = new Ui(app, t);
        Dialog old = dialog;
        Dialog d = new Dialog(app, R.style.PopupTheme);
        Window w = d.getWindow();
        w.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        boolean blur = t.style.equals(Theme.GLASS) && Theme.canBlur(app);
        w.setBackgroundDrawable(t.popup(blur));
        w.setGravity(Gravity.BOTTOM);
        if (old != null) w.setWindowAnimations(0);
        d.setContentView(content(ui, t));
        if (blur) w.setBackgroundBlurRadius(t.dp(24)); // needs the decor view that setContentView creates
        int screen = app.getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds().width();
        WindowManager.LayoutParams p = w.getAttributes();
        p.width = Math.min(screen - t.dp(24), t.dp(460));
        p.y = t.dp(114); // stay above the clipboard preview Android shows in the bottom corner
        w.setAttributes(p);
        d.show();
        dialog = d;
        if (old != null) old.dismiss();
        restartTimer();
    }

    private View content(Ui ui, Theme t) {
        if (recent) return links(ui, t);
        LinearLayout box = ui.column();
        box.setPadding(t.dp(18), t.dp(18) + (island == null ? 0 : island.cardInset()), t.dp(18), t.dp(13));
        box.setOnTouchListener(new Swipe(island == null ? 1 : -1, null));

        List<LinkResult> cleaned = new ArrayList<>(), shorts = new ArrayList<>();
        int items = 0;
        for (LinkResult l : result.links()) {
            if (l.status() == LinkResult.Status.CLEANED) { cleaned.add(l); items += l.removed().size(); }
            if (l.status() == LinkResult.Status.SHORT_LINK) shorts.add(l);
        }
        boolean code = result.links().isEmpty();
        Map<LinkResult, Map<LinkCheck.Hint, String>> risks = alarms(app, result);
        boolean risk = !risks.isEmpty();
        LinkResult first = code ? null : !cleaned.isEmpty() ? cleaned.get(0) : !shorts.isEmpty() ? shorts.get(0) : result.links().get(0);
        String platform = code ? "" : first.platform() == null ? first.host() : ui.platformName(first.platform());

        String title, sub;
        if (code) {
            title = app.getString(result.passphrase() == Passphrase.TAOBAO ? R.string.pop_code_taobao : R.string.pop_code_douyin);
            sub = app.getString(R.string.pop_code_sub);
        } else if (risk) {
            title = app.getString(spies(risks) ? R.string.risk_logger : R.string.risk_fake);
            sub = cleaned.isEmpty() ? app.getString(R.string.risk_sub) : app.getResources().getQuantityString(R.plurals.pop_found, items, items);
        } else if (!cleaned.isEmpty()) {
            title = app.getResources().getQuantityString(ui.say(R.plurals.pop_found), items, items);
            sub = app.getString(R.string.pop_link_of, platform);
        } else {
            title = app.getString(R.string.pop_short, platform);
            sub = app.getString(R.string.pop_short_sub);
        }
        String from = sourceName();
        if (from != null) sub += " \u00B7 " + app.getString(R.string.pop_from, from);
        LinearLayout head = ui.line();
        LinearLayout names = ui.column();
        Ui.add(names, ui.bold(title, 17), ui.text(sub, 13, t.muted));
        head.addView(risk ? ui.badge(R.drawable.ic_warn, t.danger, onDanger(t)) : ui.badge(cleaned.isEmpty() ? R.drawable.ic_link : R.drawable.ic_shield));
        LinearLayout.LayoutParams np = Ui.weight(1);
        np.setMargins(t.dp(12), 0, t.dp(8), 0);
        head.addView(names, np);
        head.addView(ui.chip(app.getString(busy ? R.string.net_busy : connected ? R.string.net_done : app.store.localMode() ? R.string.mode_offline : R.string.net_idle)));
        box.addView(head);

        if (code) {
            box.addView(note(ui, t, app.getString(R.string.pop_code_text)));
            box.addView(ui.button(app.getString(R.string.got_it), true, this::dismiss), ui.margins(-1, -2, 0, 0, 0, 0));
            box.addView(foot(ui, t, R.string.pop_foot));
            return box;
        }

        if (risk) box.addView(warning(ui, t, risks), ui.margins(-1, -2, 0, 14, 0, cleaned.isEmpty() ? 11 : 0));

        if (!cleaned.isEmpty()) {
            LinearLayout list = ui.inset();
            boolean partial = false;
            for (LinkResult l : cleaned) {
                partial |= !l.keptIds().isEmpty();
                for (Removed r : l.removed()) list.addView(item(ui, t, list, r));
            }
            Ui.CappedScroll scroll = new Ui.CappedScroll(app, t.dp(190));
            scroll.addView(list);
            box.addView(scroll, ui.margins(-1, -2, 0, 14, 0, 11));
            box.addView(linkBox(ui, t, app.getString(ui.say(R.string.pop_after)), cleaned, true, !risk));
            if (partial) box.addView(note(ui, t, app.getString(R.string.pop_partial)));
            if (!linkOnly().equals(result.rewrittenText())) {
                box.addView(ui.segments(new String[]{app.getString(R.string.only_link), app.getString(R.string.whole_text)},
                        app.store.keepText() ? 1 : 0, i -> { app.store.keepText(i == 1); render(); }), ui.margins(-1, -2, 0, 0, 0, 11));
            }
        }
        if (!shorts.isEmpty()) {
            if (cleaned.isEmpty()) box.addView(linkBox(ui, t, app.getString(R.string.pop_seen), shorts, false, false), ui.margins(-1, -2, 0, 14, 0, 11));
            boolean off = app.store.localMode();
            box.addView(note(ui, t, error != null ? error : app.getString(off ? R.string.pop_short_offline : R.string.pop_short_text, platformOf(ui, shorts))));
        }

        if (!cleaned.isEmpty()) {
            LinearLayout clear = ui.inset();
            clear.setPadding(t.dp(13), 0, t.dp(9), 0);
            int after = Math.max(1, app.store.clearAfter());
            ui.toggle(clear, app.getResources().getQuantityString(R.plurals.pop_clear, after, after), app.store.clearAfter() > 0, on -> { app.store.clearAfter(on ? after : 0); restartTimer(); });
            box.addView(clear, ui.margins(-1, -2, 0, 0, 0, 11));
        }

        LinearLayout buttons = ui.line();
        boolean only = cleaned.isEmpty() && shorts.isEmpty(); // nothing to clean, only something to warn about
        buttons.addView(ui.button(app.getString(only ? R.string.got_it : risk ? R.string.leave : ui.say(R.string.leave)), false, this::dismiss), ui.margins(100, -2, 0, 0, 10, 0));
        if (only) buttons.addView(ui.button(app.getString(R.string.clip_now), true, () -> { ClipClear.now(app); finish(R.string.clip_done); }), Ui.weight(1));
        if (!shorts.isEmpty() && !app.store.localMode()) {
            TextView b = ui.button(app.getString(busy ? R.string.expanding : R.string.expand_once), cleaned.isEmpty(), () -> expand(shorts));
            b.setEnabled(!busy);
            if (busy) b.setAlpha(.6f);
            buttons.addView(b, Ui.weight(1));
            if (!cleaned.isEmpty()) ((LinearLayout.LayoutParams) b.getLayoutParams()).setMarginEnd(t.dp(10));
        }
        if (!cleaned.isEmpty()) {
            buttons.addView(ui.button(app.getString(cleaned.size() > 1 ? R.string.copy_clean_many : risk ? R.string.copy_clean : ui.say(R.string.copy_clean)), true, this::copy), Ui.weight(1.3f));
        }
        box.addView(buttons);
        if (risk) {
            TextView v = ui.text(app.getString(R.string.risk_trust), 13, t.muted);
            v.setGravity(Gravity.CENTER);
            v.setMinHeight(t.dp(44));
            v.setBackground(ui.press(null));
            v.setOnClickListener(x -> { Haptics.press(); trust(risks.keySet()); });
            box.addView(v);
            return box;
        }
        box.addView(foot(ui, t, shorts.isEmpty() || app.store.localMode() ? R.string.pop_foot : R.string.pop_foot_net));
        return box;
    }

    /** The reasons, and the name of the real site in large letters: that is what an imitation hides. */
    private View warning(Ui ui, Theme t, Map<LinkResult, Map<LinkCheck.Hint, String>> risks) {
        String[] words = app.getResources().getStringArray(R.array.hints);
        LinearLayout l = ui.inset();
        l.setPadding(t.dp(13), t.dp(10), t.dp(13), t.dp(11));
        Set<String> sites = new LinkedHashSet<>(), reasons = new LinkedHashSet<>();
        risks.forEach((link, hints) -> {
            sites.add(LinkCheck.site(link.cleaned()));
            hints.forEach((h, about) -> reasons.add(String.format(words[h.ordinal()], about)));
        });
        l.addView(ui.text(app.getString(R.string.risk_site), 12, t.muted));
        TextView site = ui.mono(String.join("\n", sites), 17);
        site.setMaxLines(3);
        site.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(site);
        for (String s : reasons) l.addView(ui.text(s, 13.5f, t.danger), ui.margins(-1, -2, 0, 7, 0, 0));
        l.addView(ui.text(app.getString(R.string.risk_advice), 13, t.muted), ui.margins(-1, -2, 0, 7, 0, 0));
        return l;
    }

    private void trust(Set<LinkResult> links) {
        Set<String> now = new HashSet<>(app.store.trusted());
        for (LinkResult l : links) { now.add(LinkCheck.site(l.original())); now.add(LinkCheck.site(l.cleaned())); }
        app.store.trusted(now);
        if (result.isInteresting()) render(); else dismiss();
    }

    private String sourceName() {
        if (source == null || demo) return null;
        try {
            android.content.pm.PackageManager pm = app.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(source, 0)).toString();
        } catch (android.content.pm.PackageManager.NameNotFoundException e) { return source; }
    }

    private static String platformOf(Ui ui, List<LinkResult> links) {
        Set<String> names = new LinkedHashSet<>();
        for (LinkResult l : links) names.add(l.platform() == null ? l.host() : ui.platformName(l.platform()));
        return String.join(", ", names);
    }

    private View item(Ui ui, Theme t, LinearLayout list, Removed r) {
        ui.divider(list);
        LinearLayout l = ui.line();
        l.setPadding(t.dp(13), t.dp(8), t.dp(13), t.dp(8));
        boolean diff = t.style.equals(Theme.CODE);
        TextView name = ui.mono((diff ? "- " : "") + ui.itemName(r.name()), 12.5f);
        if (diff) name.setTextColor(t.strong);
        name.setSingleLine();
        name.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(name, Ui.weight(1));
        l.addView(ui.text(app.getString(meaning(r.kind())), 13, t.muted));
        return l;
    }

    static int meaning(Kind k) {
        return switch (k) {
            case SHARER -> R.string.kind_sharer;
            case DEVICE -> R.string.kind_device;
            case SHARE_SESSION -> R.string.kind_session;
            case AD_CLICK -> R.string.kind_click;
            case SOURCE -> R.string.kind_source;
            case AFFILIATE -> R.string.kind_affiliate;
            case OTHER -> R.string.kind_other;
        };
    }

    private View linkBox(Ui ui, Theme t, String label, List<LinkResult> links, boolean clean, boolean code) {
        LinearLayout l = ui.inset();
        l.setPadding(t.dp(13), t.dp(9), t.dp(13), t.dp(9));
        if (code) {
            LinearLayout head = ui.line();
            head.addView(ui.text(label, 12, t.muted), Ui.weight(1));
            TextView b = ui.text(app.getString(R.string.qr_make), 12.5f, t.strong);
            android.graphics.drawable.Drawable icon = app.getDrawable(R.drawable.ic_qr).mutate();
            icon.setTint(t.strong);
            icon.setBounds(0, 0, t.dp(16), t.dp(16));
            b.setCompoundDrawablesRelative(icon, null, null, null);
            b.setCompoundDrawablePadding(t.dp(6));
            b.setGravity(Gravity.CENTER_VERTICAL);
            b.setMinHeight(t.dp(36));
            b.setPadding(t.dp(10), 0, t.dp(4), 0);
            b.setBackground(ui.press(null));
            b.setOnClickListener(x -> { Haptics.press(); qr(links); });
            head.addView(b);
            l.setPadding(t.dp(13), t.dp(2), t.dp(9), t.dp(9));
            l.addView(head);
        } else l.addView(ui.text(label, 12, t.muted));
        for (LinkResult r : links) {
            boolean diff = clean && t.style.equals(Theme.CODE);
            TextView v = ui.mono((diff ? "+ " : "") + (clean ? r.cleaned() : r.original()).replaceFirst("^https?://(www\\.)?", ""), 12.5f);
            if (diff) v.setTextColor(t.accent);
            v.setMaxLines(2);
            v.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            l.addView(v);
        }
        l.setLayoutParams(ui.margins(-1, -2, 0, 0, 0, 11));
        return l;
    }

    private TextView note(Ui ui, Theme t, String s) {
        TextView v = ui.text(s, 13.5f, error != null ? t.danger : t.muted);
        v.setLayoutParams(ui.margins(-1, -2, 3, 12, 3, 13));
        return v;
    }

    private TextView foot(Ui ui, Theme t, int res) {
        TextView v = ui.text(app.getString(res), 12, t.muted);
        v.setGravity(Gravity.CENTER);
        v.setLayoutParams(ui.margins(-1, -2, 0, 10, 0, 0));
        return v;
    }

    private String linkOnly() {
        StringBuilder b = new StringBuilder();
        for (LinkResult l : result.links()) if (l.status() == LinkResult.Status.CLEANED) b.append(b.length() == 0 ? "" : "\n").append(l.cleaned());
        return b.toString();
    }

    private void copy() {
        if (!demo) {
            write(app, app.store.keepText() ? result.rewrittenText() : linkOnly());
            app.store.record(result.links());
        }
        finish(new Ui(app, Theme.of(app, app.store)).say(R.string.copied));
    }

    /** The clipboard stays as it is. */
    private void qr(List<LinkResult> links) {
        List<String> clean = new ArrayList<>();
        for (LinkResult l : links) clean.add(l.cleaned());
        // Before the card goes: only its window lets the app open a screen from the background
        QrActivity.open(app, clean);
        if (!demo) { app.store.record(result.links()); app.onStatus.run(); }
        dismiss();
    }

    /** Says that it is done and closes by itself. */
    private void finish(int message) {
        done = true;
        if (hanger != null) {
            Theme t = Theme.of(app, app.store);
            hanger.say(words(new Ui(app, t), t, app.getString(message)));
            app.main.removeCallbacks(close);
            app.main.postDelayed(close, DONE_TIMEOUT);
        } else if (island != null) {
            Theme t = place(app).equals(ISLAND) ? Theme.island(app, app.store) : Theme.of(app, app.store);
            Ui ui = new Ui(app, t);
            int gap = island.holeGap();
            LinearLayout done = pillLine(ui, t, R.drawable.ic_check, t.accent, app.getString(message), gap > 0 ? 96 : 230);
            done.setPadding(t.dp(14), 0, gap > 0 ? 0 : t.dp(12), 0);
            if (gap > 0) done = aroundHole(ui, t, done, null, gap);
            island.show(done, null, false);
            app.main.removeCallbacks(close);
            app.main.postDelayed(close, DONE_TIMEOUT);
        } else {
            dismiss();
            Toast.makeText(app, message, Toast.LENGTH_SHORT).show();
        }
        app.onStatus.run();
    }

    static void write(App app, String text) {
        app.store.wrote(text);
        app.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("link", text));
        ClipClear.arm(app);
    }

    /** One tap, one lookup per short link in this text. */
    private void expand(List<LinkResult> shorts) {
        busy = true;
        connected = true;
        error = null;
        render();
        ScanResult from = result;
        app.net.execute(() -> {
            List<LinkResult> out = new ArrayList<>();
            String failed = null;
            for (LinkResult l : from.links()) {
                if (shorts.contains(l)) try {
                    Scrubber s = app.scrubber();
                    LinkResult r = s.expanded(l, Net.expand(l.cleaned(), s, app.store));
                    if (r == null) throw new java.io.IOException();
                    l = r;
                } catch (Exception e) { failed = app.getString(R.string.expand_failed); }
                out.add(l);
            }
            String message = failed;
            app.main.post(() -> {
                if (!showing() || done || result != from) return;
                busy = false;
                error = message;
                result = new ScanResult(from.text(), out, from.passphrase());
                render();
            });
        });
    }

    /** Swiping towards the edge the popup came from closes it: 1 is down, -1 is up. */
    private final class Swipe implements View.OnTouchListener {
        private final int way;
        private final Runnable tap;
        private float y;
        Swipe(int way, Runnable tap) { this.way = way; this.tap = tap; }
        @Override public boolean onTouch(View v, MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { y = e.getRawY(); restartTimer(); }
            else if (e.getAction() == MotionEvent.ACTION_UP) {
                float moved = (e.getRawY() - y) * way;
                if (moved > (tap == null ? v.getHeight() / 5f : v.getHeight() / 3f)) dismiss();
                else if (tap != null && Math.abs(moved) < v.getHeight() / 4f) tap.run();
            }
            return true;
        }
    }
}
