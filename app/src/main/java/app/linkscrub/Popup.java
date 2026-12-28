package app.linkscrub;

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
import app.linkscrub.core.Kind;
import app.linkscrub.core.LinkResult;
import app.linkscrub.core.Passphrase;
import app.linkscrub.core.Removed;
import app.linkscrub.core.ScanResult;
import app.linkscrub.core.Scrubber;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The card shown over other apps after a copy. The clipboard changes only when a copy button is tapped. */
final class Popup implements ComponentCallbacks {
    private static final long TIMEOUT = 15_000;

    private final App app;
    private Dialog dialog;
    private ScanResult result;
    private String error;
    private boolean busy;
    private boolean connected;
    private final Runnable close = this::dismiss;

    Popup(App app) { this.app = app; app.registerComponentCallbacks(this); }

    void show(ScanResult r) {
        if (!Settings.canDrawOverlays(app)) return;
        if (dialog != null && result != null && result.text().equals(r.text())) { restartTimer(); return; }
        dismiss();
        result = r;
        error = null;
        busy = false;
        connected = false;
        render();
    }

    void dismiss() {
        app.main.removeCallbacks(close);
        if (dialog != null) { dialog.dismiss(); dialog = null; }
    }

    private void restartTimer() {
        app.main.removeCallbacks(close);
        if (!busy) app.main.postDelayed(close, TIMEOUT);
    }

    @Override public void onConfigurationChanged(Configuration c) { if (dialog != null) render(); }
    @Override public void onLowMemory() { }

    private void render() {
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
        LinearLayout box = ui.column();
        box.setPadding(t.dp(18), t.dp(18), t.dp(18), t.dp(13));
        box.setOnTouchListener(new SwipeDown());

        List<LinkResult> cleaned = new ArrayList<>(), shorts = new ArrayList<>();
        int items = 0;
        for (LinkResult l : result.links()) {
            if (l.status() == LinkResult.Status.CLEANED) { cleaned.add(l); items += l.removed().size(); }
            if (l.status() == LinkResult.Status.SHORT_LINK) shorts.add(l);
        }
        boolean code = result.links().isEmpty();
        LinkResult first = code ? null : cleaned.isEmpty() ? shorts.get(0) : cleaned.get(0);
        String platform = code ? "" : first.platform() == null ? first.host() : ui.platformName(first.platform());

        String title, sub;
        if (code) {
            title = app.getString(result.passphrase() == Passphrase.TAOBAO ? R.string.pop_code_taobao : R.string.pop_code_douyin);
            sub = app.getString(R.string.pop_code_sub);
        } else if (!cleaned.isEmpty()) {
            title = app.getResources().getQuantityString(R.plurals.pop_found, items, items);
            sub = app.getString(R.string.pop_link_of, platform);
        } else {
            title = app.getString(R.string.pop_short, platform);
            sub = app.getString(R.string.pop_short_sub);
        }
        LinearLayout head = ui.line();
        LinearLayout names = ui.column();
        Ui.add(names, ui.bold(title, 17), ui.text(sub, 13, t.muted));
        head.addView(ui.badge(cleaned.isEmpty() ? R.drawable.ic_link : R.drawable.ic_shield));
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
            box.addView(linkBox(ui, t, app.getString(R.string.pop_after), cleaned, true));
            if (partial) box.addView(note(ui, t, app.getString(R.string.pop_partial)));
            if (!linkOnly().equals(result.rewrittenText())) {
                box.addView(ui.segments(new String[]{app.getString(R.string.only_link), app.getString(R.string.whole_text)},
                        app.store.keepText() ? 1 : 0, i -> { app.store.keepText(i == 1); render(); }), ui.margins(-1, -2, 0, 0, 0, 11));
            }
        }
        if (!shorts.isEmpty()) {
            if (cleaned.isEmpty()) box.addView(linkBox(ui, t, app.getString(R.string.pop_seen), shorts, false), ui.margins(-1, -2, 0, 14, 0, 11));
            boolean off = app.store.localMode();
            box.addView(note(ui, t, error != null ? error : app.getString(off ? R.string.pop_short_offline : R.string.pop_short_text, platformOf(ui, shorts))));
        }

        LinearLayout buttons = ui.line();
        buttons.addView(ui.button(app.getString(R.string.leave), false, this::dismiss), ui.margins(100, -2, 0, 0, 10, 0));
        if (!shorts.isEmpty() && !app.store.localMode()) {
            TextView b = ui.button(app.getString(busy ? R.string.expanding : R.string.expand_once), cleaned.isEmpty(), () -> expand(shorts));
            b.setEnabled(!busy);
            if (busy) b.setAlpha(.6f);
            buttons.addView(b, Ui.weight(1));
            if (!cleaned.isEmpty()) ((LinearLayout.LayoutParams) b.getLayoutParams()).setMarginEnd(t.dp(10));
        }
        if (!cleaned.isEmpty()) {
            buttons.addView(ui.button(app.getString(cleaned.size() > 1 ? R.string.copy_clean_many : R.string.copy_clean), true, this::copy), Ui.weight(1.3f));
        }
        box.addView(buttons);
        box.addView(foot(ui, t, shorts.isEmpty() || app.store.localMode() ? R.string.pop_foot : R.string.pop_foot_net));
        return box;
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
        TextView name = ui.mono(r.name(), 12.5f);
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

    private View linkBox(Ui ui, Theme t, String label, List<LinkResult> links, boolean clean) {
        LinearLayout l = ui.inset();
        l.setPadding(t.dp(13), t.dp(9), t.dp(13), t.dp(9));
        l.addView(ui.text(label, 12, t.muted));
        for (LinkResult r : links) {
            TextView v = ui.mono((clean ? r.cleaned() : r.original()).replaceFirst("^https?://(www\\.)?", ""), 12.5f);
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
        String text = app.store.keepText() ? result.rewrittenText() : linkOnly();
        write(app, text);
        app.store.record(result.links());
        dismiss();
        Toast.makeText(app, R.string.copied, Toast.LENGTH_SHORT).show();
        app.onStatus.run();
    }

    static void write(App app, String text) {
        app.store.lastWritten = text;
        app.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("link", text));
    }

    /** One tap, one lookup per short link in this text. */
    private void expand(List<LinkResult> shorts) {
        busy = true;
        connected = true;
        error = null;
        render();
        ScanResult from = result;
        app.work.execute(() -> {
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
                if (dialog == null || result != from) return;
                busy = false;
                error = message;
                result = new ScanResult(from.text(), out, from.passphrase());
                render();
            });
        });
    }

    private final class SwipeDown implements View.OnTouchListener {
        private float y;
        @Override public boolean onTouch(View v, MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { y = e.getRawY(); restartTimer(); }
            else if (e.getAction() == MotionEvent.ACTION_UP && e.getRawY() - y > v.getHeight() / 5f) dismiss();
            return true;
        }
    }
}
