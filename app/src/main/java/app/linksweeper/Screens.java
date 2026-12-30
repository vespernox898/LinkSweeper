package app.linksweeper;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import app.linksweeper.core.Backup;
import app.linksweeper.core.LinkResult;
import app.linksweeper.core.LinkCheck;
import app.linksweeper.core.Coverage;
import app.linksweeper.core.Hash;
import app.linksweeper.core.Kind;
import app.linksweeper.core.RuleDiff;
import app.linksweeper.core.RuleShare;
import app.linksweeper.core.Rules;
import app.linksweeper.core.ScanResult;
import app.linksweeper.core.CharacterPack;
import app.linksweeper.core.Versions;
import app.linksweeper.core.Supporter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import rikka.shizuku.Shizuku;

/** All screens. Each one is a method that fills a column; navigation is a stack of those methods. */
public final class Screens extends Activity {
    private static final String[] STYLES = {Theme.GLASS, Theme.NATIVE, Theme.MINIMAL, Theme.XIAOMI, Theme.ONEUI, Theme.FLUENT, Theme.CODE, Theme.GRAVITY, Theme.SWEEPER, Theme.CHRISTMAS}, NIGHTS = {"system", "light", "dark"}, RANGES = {"1", "7", "30", "0"}, PLACES = {Popup.ISLAND, Popup.TOP, Popup.BOTTOM}, FREQS = {"off", "day", "week", "month"};

    private App app;
    private Store store;
    private Theme t;
    private Ui ui;
    private LinearLayout page;
    private final Deque<Runnable> stack = new ArrayDeque<>();
    private final Runnable[] tabs = {this::home, this::statsScreen, this::historyScreen, this::settings};
    private FrameLayout root;
    private Dock dock;
    private String dockLook;
    private int tab;
    private String range = "7";
    private boolean updating, advanced;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = App.get;
        store = app.store;
        tab = b == null ? 0 : b.getInt("tab");
        if (b == null) Pile.restart();
        stack.push(store.asked() ? tabs[tab] : this::welcome);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("tab", tab); }

    @Override protected void onResume() {
        super.onResume();
        app.onStatus = this::render;
        app.connect();
        render();
    }

    @Override protected void onPause() { super.onPause(); app.onStatus = () -> { }; }

    @Override public void onBackPressed() {
        if (stack.size() > 1) { stack.pop(); render(); }
        else if (tab != 0 && stack.peek() == tabs[tab]) show(0);
        else super.onBackPressed();
    }

    /** Switches to one of the four main screens. */
    private void show(int i) {
        tab = i;
        stack.clear();
        places.clear();
        go(tabs[i]);
    }

    /** How far each page below the current one was scrolled, so going back leads to the same place. */
    private final Map<Runnable, Integer> places = new java.util.IdentityHashMap<>();

    private void go(Runnable screen) {
        if (!stack.isEmpty() && page != null && page.getParent() instanceof ScrollView s) places.put(stack.peek(), s.getScrollY());
        stack.push(screen);
        render();
    }

    private void render() {
        if (isDestroyed()) return;
        int y = page != null && page.getParent() instanceof ScrollView old && old.getTag() == stack.peek() ? old.getScrollY() : places.getOrDefault(stack.peek(), 0);
        t = Theme.of(this, store);
        ui = new Ui(this, t);
        page = ui.column();
        boolean box = t.blocky() && stack.peek() == tabs[0]; // leaves the pile some room of its own
        page.setPadding(t.dp(16), t.dp(12), t.dp(16), t.dp(box ? 210 : 24));
        ScrollView scroll = new Scroll(this);
        scroll.setTag(stack.peek());
        scroll.setBackground(t.screen(this));
        scroll.setClipToPadding(false);
        scroll.addView(page);
        stack.peek().run();
        if (scroll.getBackground() instanceof Pile pile) {
            LinearLayout cards = page;
            Runnable end = () -> pile.cards(cards.getBottom() - cards.getPaddingBottom() - scroll.getScrollY());
            cards.addOnLayoutChangeListener((v, l, top, r, b, ol, ot, or, ob) -> end.run());
            scroll.setOnScrollChangeListener((v, x, top, ox, oy) -> end.run());
        }
        if (root == null) {
            root = new FrameLayout(this);
            setContentView(root);
        } else root.removeViewAt(0);
        root.addView(scroll, 0, new FrameLayout.LayoutParams(-1, -1));
        boolean main = stack.peek() == tabs[tab];
        String look = t.style + t.dark + t.vivid;
        if (!main || !look.equals(dockLook)) { root.removeView(dock); dock = null; }
        if (main && dock == null) {
            dock = Dock.of(this, t, tab, scroll, this::show);
            dockLook = look;
            root.addView(dock, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        }
        if (dock != null) { dock.select(tab); dock.behind(scroll); }
        root.setOnApplyWindowInsetsListener((v, in) -> { insets(scroll, in); return in; });
        if (root.getRootWindowInsets() != null) insets(scroll, root.getRootWindowInsets());
        int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(t.dark ? 0 : light, light);
        if (y > 0) scroll.post(() -> scroll.scrollTo(0, y));
    }

    /**
     * The page runs on behind the bars, and the system counts that part as visible: a page only a little too long would
     * then not move under the finger, with its end stuck behind the bar.
     */
    private static final class Scroll extends ScrollView {
        Scroll(android.content.Context c) { super(c); }
        @Override protected int computeVerticalScrollExtent() { return getHeight() - getPaddingTop() - getPaddingBottom(); }
        @Override protected int computeVerticalScrollRange() { return getChildCount() == 0 ? 0 : getChildAt(0).getHeight(); }
    }

    private void insets(ScrollView scroll, WindowInsets in) {
        android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
        scroll.setPadding(i.left, i.top, i.right, i.bottom + (dock == null ? 0 : dock.room()));
        if (dock != null) dock.bottomInset(i.bottom);
        if (scroll.getBackground() instanceof Pile pile) pile.floor(in.getInsets(WindowInsets.Type.systemBars()).bottom + (dock == null ? 0 : dock.room()));
    }

    // Building blocks

    private void prompt() { if (t.style.equals(Theme.CODE)) page.addView(Terminal.prompt(ui, t, this, tab, stack.size() == 1)); }

    private void title(String s) {
        prompt();
        LinearLayout l = ui.line();
        l.setMinimumHeight(t.dp(52));
        if (stack.size() > 1) l.addView(iconButton(R.drawable.ic_back, getString(R.string.back), this::onBackPressed));
        boolean tall = t.style.equals(Theme.ONEUI) && stack.size() == 1; // pages of the bar start lower, with a large title
        TextView v = ui.bold(s, tall ? 34 : 25);
        v.setPadding(t.dp(6), t.dp(tall ? 44 : 0), 0, t.dp(tall ? 12 : 0));
        l.addView(v, Ui.weight(1));
        if (t.style.equals(Theme.CODE)) Decode.play(v, s);
        page.addView(l, ui.margins(-1, -2, 0, 0, 0, 10));
    }

    private View iconButton(int res, String label, Runnable click) {
        FrameLayout f = new FrameLayout(this);
        f.addView(ui.icon(res, t.fg, 22), new FrameLayout.LayoutParams(t.dp(22), t.dp(22), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(t.dp(44), t.dp(44)));
        f.setContentDescription(label);
        f.setBackground(ui.press(null));
        f.setOnClickListener(v -> { Haptics.press(); click.run(); });
        return f;
    }

    private void para(LinearLayout into, String s, int color) {
        TextView v = ui.text(s, 14, color);
        v.setPadding(0, t.dp(3), 0, t.dp(5));
        into.addView(v);
    }

    private LinearLayout addCard(boolean list) { LinearLayout l = list ? ui.listCard() : ui.card(); page.addView(l); return l; }

    private String when(long time) {
        if (time == 0) return getString(R.string.never);
        long age = System.currentTimeMillis() - time;
        if (age >= 0 && age < 60_000) return getString(R.string.just_now);
        return DateUtils.formatDateTime(this, time, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_ALL);
    }

    private String onOff(boolean v) { return getString(v ? R.string.on : R.string.off); }

    private void toast(int res) { Toast.makeText(this, res, Toast.LENGTH_SHORT).show(); }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, t.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
    }

    private void choose(int title, String[] names, int now, IntConsumer pick) {
        dialog().setTitle(title).setSingleChoiceItems(names, now, (d, i) -> { d.dismiss(); pick.accept(i); render(); }).show();
    }

    private void confirm(int message, int yes, Runnable action) {
        dialog().setMessage(message).setNegativeButton(R.string.cancel, null).setPositiveButton(yes, (d, i) -> { action.run(); render(); }).show();
    }

    private static int index(String[] a, String v) { for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i; return 0; }

    // Screens

    /** Android keeps the choice, so the same setting also appears in the system's app info. Needs Android 13. */
    private void languageRow() {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        android.app.LocaleManager lm = getSystemService(android.app.LocaleManager.class);
        String[] tags = getResources().getStringArray(R.array.language_tags), names = getResources().getStringArray(R.array.language_names);
        names[0] = getString(R.string.follow_system);
        int now = index(tags, lm.getApplicationLocales().toLanguageTags());
        LinearLayout l = addCard(true);
        ui.row(l, getString(R.string.language), names[now], () -> choose(R.string.language, names, now,
                i -> lm.setApplicationLocales(android.os.LocaleList.forLanguageTags(tags[i]))));
    }

    /** Asked before any permission. Declining still opens the app, with the listener and scheduled updates off. */
    private void welcome() {
        title(getString(R.string.consent_title));
        languageRow();
        LinearLayout c = addCard(false);
        for (String s : getResources().getStringArray(R.array.consent_points)) para(c, s, t.fg);
        LinearLayout more = addCard(true);
        ui.row(more, getString(R.string.disclaimer), "", () -> go(this::disclaimer));
        ui.row(more, getString(R.string.privacy), "", () -> go(this::privacy));
        LinearLayout u = addCard(false);
        u.addView(ui.bold(getString(R.string.welcome_update), 16));
        para(u, getString(R.string.welcome_update_text), t.muted);
        String[] names = {getString(R.string.manual), getString(R.string.auto_daily)};
        u.addView(ui.segments(names, store.autoUpdate().equals("off") ? 0 : 1, i -> {
            if ((i == 0) != store.autoUpdate().equals("off")) store.autoUpdate(i == 0 ? "off" : "day");
            AutoUpdate.reschedule(this, store);
            render();
        }), ui.margins(-1, -2, 0, 8, 0, 0));
        page.addView(ui.button(getString(R.string.agree), true, () -> decide(true)), ui.margins(-1, -2, 0, 4, 0, 10));
        page.addView(ui.button(getString(R.string.not_now), false, () -> decide(false)), ui.margins(-1, -2, 0, 0, 0, 0));
    }

    private void decide(boolean yes) {
        store.consent(yes);
        AutoUpdate.arm(this, store);
        if (yes) {
            if (!store.autoUpdate().equals("off")) askNotify();
            app.connect();
        } else app.stopListening();
        store.paused(false);
        show(0);
    }

    private void disclaimer() {
        title(getString(R.string.disclaimer));
        LinearLayout c = addCard(false);
        for (String s : getResources().getStringArray(R.array.disclaimer_points)) para(c, s, t.fg);
    }

    /** Rules this old are worth a hint; nothing is looked up to find out. */
    private static final long RULES_OLD = 14 * 86_400_000L;
    private boolean nudged, greeted;

    private boolean rulesDue() {
        if (store.localMode() || updating) return false;
        List<UpdateLog.Run> runs = UpdateLog.load(store);
        for (Store.Source s : store.sources()) if (s.enabled() && s.updated() == 0) return true; // restored, not loaded yet
        return System.currentTimeMillis() - store.officialTime() > RULES_OLD || !runs.isEmpty() && !runs.get(0).failed().isEmpty();
    }

    /** The way to the update center: quiet as a rule, in full colour when the rules are old or there is news to read. */
    private View updatePill() {
        boolean due = rulesDue(), news = !store.updateSeen(), loud = due || news;
        int ink = loud ? t.onAccent : t.onChip;
        LinearLayout l = ui.line();
        l.setGravity(Gravity.CENTER);
        l.setPadding(t.dp(11), 0, t.dp(13), 0);
        l.setBackground(ui.press(t.shape(loud ? t.accent : t.chip, 0, 99)));
        ImageView icon = ui.icon(R.drawable.ic_update, ink, 16);
        l.addView(icon);
        TextView v = ui.bold(getString(updating ? R.string.up_running : news ? R.string.up_news : due ? R.string.up_due : R.string.up_plain), 13);
        v.setTextColor(ink);
        v.setSingleLine();
        v.setPadding(t.dp(6), 0, 0, 0);
        l.addView(v);
        l.setContentDescription(getString(R.string.update_center) + ", " + v.getText());
        l.setOnClickListener(x -> { Haptics.press(); go(this::updates); });
        l.setLayoutParams(ui.margins(-2, 34, 6, 0, 0, 0));
        if (updating) icon.animate().rotationBy(3600).setDuration(12_000).setInterpolator(null).start();
        if (loud && !nudged) { // three soft beats when the app is opened, then it keeps still
            nudged = true;
            android.animation.ObjectAnimator beat = android.animation.ObjectAnimator.ofPropertyValuesHolder(l,
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1, 1.09f, 1), android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1, 1.09f, 1));
            beat.setDuration(1000);
            beat.setRepeatCount(2);
            beat.setStartDelay(900);
            beat.start();
        }
        return l;
    }

    private void home() {
        prompt();
        LinearLayout head = ui.line();
        head.setMinimumHeight(t.dp(52));
        TitleTail name = new TitleTail(this, t);
        ui.titled(name, getString(R.string.app_name), 25);
        name.setPadding(t.dp(6), t.dp(6), t.dp(10), t.dp(8));
        head.setClipChildren(false);
        TextView chip = ui.chip(getString(updating ? R.string.net_updating : store.localMode() ? R.string.mode_offline : R.string.mode_local));
        android.graphics.drawable.Drawable next = getDrawable(R.drawable.ic_next).mutate();
        next.setTint(chip.getCurrentTextColor());
        next.setBounds(0, 0, t.dp(12), t.dp(12));
        chip.setCompoundDrawablesRelative(null, null, next, null);
        chip.setCompoundDrawablePadding(t.dp(3));
        chip.setOnClickListener(v -> { Haptics.press(); go(this::privacy); });
        head.addView(name);
        head.addView(chip);
        head.addView(new View(this), Ui.weight(1));
        View up = updatePill();
        head.addView(up);
        name.aside(chip, up);
        if (!greeted) name.greet(() -> greeted = true); // the page may be drawn again while it plays
        page.addView(head, ui.margins(-1, -2, 0, 0, 0, 10));

        if (store.consented()) {
            LinearLayout m = addCard(true);
            ui.toggle(m, getString(R.string.master), store.active(), v -> {
                store.paused(!v);
                if (v) app.connect(); else app.stopListening();
                render();
            }).setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
            boolean on = store.active(), live = on && app.listening;
            LinearLayout l = ui.line();
            l.setPadding(0, 0, 0, t.dp(12));
            l.addView(new Ui.Light(this, live ? t.live : on ? 0xFFD9912B : t.muted, live), ui.margins(18, 18, 0, 0, 7, 0));
            String s = getString(ui.say(!on ? R.string.master_off : live ? R.string.master_on : R.string.master_wait));
            if (live && store.checkedAt() > 0) s += getString(R.string.list_sep) + getString(R.string.last_check, when(store.checkedAt()));
            l.addView(ui.text(s, 14, live ? t.live : t.muted), Ui.weight(1));
            m.addView(l);
            if (store.showStats()) ui.row(m, getString(ui.say(R.string.stats_today)), String.format(Locale.getDefault(), "%,d", store.today()), () -> show(1));
        }
        setup();
        if (store.consented() && store.news()) {
            LinearLayout n = addCard(false);
            LinearLayout l = ui.line();
            l.addView(ui.bold(getString(R.string.news_title, BuildConfig.VERSION_NAME), 16), Ui.weight(1));
            l.addView(iconButton(R.drawable.ic_close, getString(R.string.dismiss), () -> { store.newsSeen(); render(); }));
            n.addView(l);
            n.addView(ui.smallButton(getString(R.string.news_open), () -> { store.newsSeen(); go(this::changelog); }), ui.margins(-1, -2, 0, 4, 0, 0));
        }

        List<Store.Entry> history = store.history();
        if (!history.isEmpty()) {
            LinearLayout h = addCard(true);
            for (Store.Entry e : history.subList(0, Math.min(5, history.size()))) entry(h, e, null);
            ui.row(h, getString(ui.say(R.string.history)), getString(R.string.see_all), () -> show(2));
        } else if (store.active() && store.keepHistory()) {
            LinearLayout h = addCard(true);
            LinearLayout words = ui.column();
            words.setPadding(0, t.dp(16), 0, t.dp(4));
            words.addView(ui.bold(getString(R.string.recent), 16));
            h.addView(words);
            para(h, getString(ui.say(R.string.recent_empty)), t.muted);
            ui.row(h, getString(R.string.place_try), "", app.popup::demo);
        }

        LinearLayout l = addCard(true);
        ui.toggle(l, getString(R.string.local_mode), store.localMode(), v -> {
            store.localMode(v);
            AutoUpdate.arm(this, store);
            render();
        });
        para(l, getString(store.localMode() ? R.string.local_on_text : R.string.local_off_text), store.localMode() ? t.danger : t.muted);
        ui.row(l, getString(R.string.try_link), "", () -> go(this::tryLink));
        ui.row(l, getString(R.string.bang), "", this::bang);
    }

    /** Reads the clipboard once, because the user tapped. */
    private void bang() {
        android.content.ClipData c = getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
        CharSequence s = c == null || c.getItemCount() == 0 ? null : c.getItemAt(0).getText();
        if (s == null || s.toString().isBlank()) { Toast.makeText(this, R.string.bang_empty, Toast.LENGTH_LONG).show(); return; }
        startActivity(new Intent(this, BangActivity.class).putExtra(Intent.EXTRA_TEXT, s.length() > 20_000 ? s.subSequence(0, 20_000).toString() : s.toString()));
    }

    /** Shown only while something is missing. */
    private void setup() {
        if (!store.consented()) {
            LinearLayout off = addCard(false);
            off.addView(ui.bold(getString(R.string.consent_off), 17));
            para(off, getString(R.string.consent_off_text), t.muted);
            off.addView(ui.smallButton(getString(R.string.consent_review), () -> go(this::welcome)), ui.margins(-1, -2, 0, 4, 0, 0));
            return;
        }
        if (store.paused()) return;
        boolean overlay = Settings.canDrawOverlays(this), root = store.root(), running = root || App.shizukuRunning(), granted = root ? app.rootState != 2 : App.shizukuGranted();
        if (overlay && granted && app.listening) return;
        LinearLayout c = addCard(false);
        c.addView(ui.bold(getString(R.string.setup_title), 17));
        if (!running) {
            para(c, getString(R.string.setup_no_shizuku), t.muted);
        } else if (!granted && root) {
            para(c, getString(R.string.root_refused), t.muted);
            c.addView(ui.smallButton(getString(R.string.root_again), () -> app.connectRoot(true)), ui.margins(-1, -2, 0, 4, 0, 6));
        } else if (!granted) {
            para(c, getString(R.string.setup_shizuku), t.muted);
            c.addView(ui.smallButton(getString(R.string.allow_shizuku), () -> Shizuku.requestPermission(1)), ui.margins(-1, -2, 0, 4, 0, 6));
        } else if (!app.listening) para(c, getString(app.rootState == 1 ? R.string.root_waiting : R.string.setup_connecting), t.muted);
        if (!overlay) {
            para(c, getString(R.string.setup_overlay), t.muted);
            c.addView(ui.smallButton(getString(R.string.allow_overlay), () ->
                    settingsPage(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))), ui.margins(-1, -2, 0, 4, 0, 0));
        }
    }

    private void statsScreen() {
        title(getString(R.string.tab_stats));
        page.addView(ui.segments(getResources().getStringArray(R.array.ranges), index(RANGES, range), i -> { range = RANGES[i]; render(); }), ui.margins(-1, -2, 0, 0, 0, 12));
        Store.Period p = store.period(Integer.parseInt(range));
        LinearLayout c = addCard(false);
        c.addView(ui.text(getString(R.string.stats_removed), 13, t.muted));
        TextView big = ui.bold(String.format(Locale.getDefault(), "%,d", p.items()), 46);
        big.setIncludeFontPadding(false);
        big.setTextColor(t.strong);
        c.addView(big);
        c.addView(ui.text(p.items() == 0 ? getString(store.total() == 0 ? R.string.stats_empty : R.string.stats_none) : getString(R.string.stats_links, p.links()), 13.5f, t.muted));
        c.addView(new Ui.Columns(this, t, p.bars(), labels(p.bars().length), store.chart()), ui.margins(-1, p.items() == 0 ? 56 : 162, 0, 14, 0, 0));
        groups(addCard(false), p.groups());
        if (!p.platforms().isEmpty()) {
            platforms(p.platforms());
            ranking(store.ranking(Integer.parseInt(range)));
        }
        if (store.total() == 0) return;
        LinearLayout look = addCard(false);
        look.addView(ui.bold(getString(R.string.chart_look), 15));
        look.addView(ui.text(getString(R.string.chart_time), 13, t.muted), ui.margins(-1, -2, 0, 10, 0, 6));
        look.addView(ui.segments(getResources().getStringArray(R.array.chart_times), store.chart(), i -> { store.chart(i); render(); }));
        look.addView(ui.text(getString(R.string.chart_share), 13, t.muted), ui.margins(-1, -2, 0, 12, 0, 6));
        look.addView(ui.segments(getResources().getStringArray(R.array.chart_shares), store.share(), i -> { store.share(i); render(); }));
    }

    /** Which platform hides the most in each link, as opposed to which one is copied from the most. */
    private void ranking(List<Store.Rank> all) {
        if (all.isEmpty()) return;
        LinearLayout c = addCard(false);
        c.addView(ui.text(getString(R.string.rank_title), 13, t.muted), ui.margins(-1, -2, 0, 0, 0, 6));
        for (int i = 0; i < Math.min(5, all.size()); i++) {
            Store.Rank r = all.get(i);
            LinearLayout l = ui.line();
            l.setPadding(0, t.dp(6), 0, t.dp(6));
            l.addView(ui.platformIcon(r.platform(), 34));
            LinearLayout mid = ui.column();
            Ui.add(mid, ui.bold(ui.platformName(r.platform()), 15), ui.text(getResources().getQuantityString(R.plurals.rank_from, r.links(), r.links()), 12, t.muted));
            LinearLayout.LayoutParams p = Ui.weight(1);
            p.setMargins(t.dp(12), 0, t.dp(6), 0);
            l.addView(mid, p);
            l.addView(ui.bold(getString(R.string.rank_value, ShareCard.number(r.average())), 15));
            c.addView(l);
        }
        String span = range;
        c.addView(ui.button(getString(R.string.card_make), true, () -> { hidden.clear(); go(() -> card(span)); }), ui.margins(-1, -2, 0, 10, 0, 0));
    }

    /** Platforms the user took off the picture. */
    private final Set<String> hidden = new HashSet<>();

    /** Preview of the picture; nothing leaves the app until one of the buttons is tapped. */
    private void card(String span) {
        title(getString(R.string.card_make));
        int days = Integer.parseInt(span);
        Store.Period p = store.period(days);
        List<Store.Rank> all = store.ranking(days), shown = new ArrayList<>(all);
        shown.removeIf(r -> hidden.contains(r.platform()));
        android.graphics.Bitmap b = ShareCard.draw(this, t, store, p.items(), p.links(), getResources().getStringArray(R.array.card_spans)[index(RANGES, span)], shown);
        ImageView v = new ImageView(this);
        v.setImageBitmap(b);
        v.setAdjustViewBounds(true);
        v.setContentDescription(getString(R.string.card_title));
        v.setBackground(t.shape(0xFF06070F, 0, 22));
        v.setClipToOutline(true);
        page.addView(v, ui.margins(-1, -2, 28, 0, 28, 12));
        Uri[] kept = {null};
        LinearLayout two = ui.line();
        two.addView(ui.button(getString(R.string.card_save), false, () -> { if (keep(b, kept)) toast(R.string.card_saved); }), Ui.weight(1));
        LinearLayout.LayoutParams right = Ui.weight(1);
        right.setMargins(t.dp(10), 0, 0, 0);
        two.addView(ui.button(getString(R.string.card_share), true, () -> {
            if (!keep(b, kept)) return;
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, kept[0]).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(android.content.ClipData.newRawUri("", kept[0]));
            startActivity(Intent.createChooser(i, getString(R.string.card_share)));
        }), right);
        page.addView(two, ui.margins(-1, -2, 0, 0, 0, 10));
        para(page, getString(R.string.card_text), t.muted);
        LinearLayout c = addCard(true);
        for (Store.Rank r : all) ui.toggle(c, ui.platformName(r.platform()), !hidden.contains(r.platform()), on -> { if (on) hidden.remove(r.platform()); else hidden.add(r.platform()); render(); });
    }

    private boolean keep(android.graphics.Bitmap b, Uri[] kept) {
        try {
            if (kept[0] == null) kept[0] = ShareCard.save(this, b);
            return true;
        } catch (Exception e) { toast(R.string.card_failed); return false; }
    }

    /** Ring and list: the five largest, and the rest together in grey. */
    private void platforms(List<Map.Entry<String, Integer>> all) {
        int most = all.size() == 6 ? 6 : Math.min(5, all.size()), n = all.size() > most ? most + 1 : most, sum = 0;
        int[] values = new int[n], colors = new int[n];
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Map.Entry<String, Integer> e = all.get(i);
            sum += e.getValue();
            values[Math.min(i, n - 1)] += e.getValue();
            if (i < most) { colors[i] = t.platformColors()[store.colour(e.getKey())]; shown.add(e.getKey()); }
        }
        if (n > most) colors[most] = 0xFF8B8F98;
        LinearLayout c = addCard(false);
        c.addView(ui.text(getString(R.string.by_platform), 13, t.muted));
        LinearLayout h = ui.line();
        boolean ring = store.share() == 0;
        if (ring) h.addView(new Ui.Ring(this, t, values, colors, percent(values[0], sum), ui.platformName(shown.get(0))), ui.margins(124, 124, 0, 0, 16, 0));
        LinearLayout list = ui.column();
        for (int i = 0; i < n; i++) {
            LinearLayout l = ui.line();
            l.setMinimumHeight(t.dp(42));
            View dot = new View(this);
            dot.setBackground(t.shape(colors[i], 0, 6));
            l.addView(dot, ui.margins(12, 12, 0, 0, 9, 0));
            TextView name = ui.text(i < most ? ui.platformName(shown.get(i)) : getString(R.string.group_other), 14, t.fg);
            name.setSingleLine();
            name.setEllipsize(TextUtils.TruncateAt.END);
            l.addView(name, Ui.weight(1));
            l.addView(ui.text(values[i] + " \u00B7 " + percent(values[i], sum), 13, t.muted));
            if (i < most) {
                String key = shown.get(i);
                l.setBackground(ui.press(null));
                l.setOnClickListener(v -> { Haptics.press(); pickColour(key, shown); });
            }
            list.addView(l);
            if (!ring) list.addView(new Ui.Share(this, colors[i], t.line, values[i] / (float) sum), ui.margins(-1, 8, 0, 0, 0, 8));
        }
        h.addView(list, Ui.weight(1));
        c.addView(h, ui.margins(-1, -2, 0, 10, 0, 0));
        para(c, getString(R.string.colour_hint), t.muted);
    }

    private static String percent(int part, int all) { return part * 100 < all ? "<1%" : Math.round(part * 100f / all) + "%"; }

    private void pickColour(String platform, List<String> shown) {
        LinearLayout grid = ui.column();
        grid.setPadding(t.dp(20), t.dp(12), t.dp(20), 0);
        AlertDialog d = dialog().setTitle(ui.platformName(platform)).setView(grid).setNegativeButton(R.string.cancel, null).create();
        String[] names = getResources().getStringArray(R.array.colour_names);
        int now = store.colour(platform);
        LinearLayout line = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 4 == 0) grid.addView(line = ui.line());
            int slot = i;
            View swatch = new View(this);
            swatch.setBackground(new android.graphics.drawable.InsetDrawable(t.shape(t.platformColors()[i], i == now ? t.fg : 0, 24), t.dp(6)));
            swatch.setContentDescription(names[i]);
            swatch.setSelected(i == now);
            swatch.setOnClickListener(v -> { Haptics.tick(); store.colour(platform, slot, shown); d.dismiss(); render(); });
            LinearLayout cell = ui.line();
            cell.setGravity(Gravity.CENTER);
            cell.addView(swatch, new LinearLayout.LayoutParams(t.dp(56), t.dp(56)));
            line.addView(cell, Ui.weight(1));
        }
        d.show();
    }

    /** Hours for 24 bars, weekdays for 7, dates for 30, months for 12. */
    private String[] labels(int n) {
        String[] out = new String[n];
        java.time.LocalDate now = java.time.LocalDate.now();
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        for (int i = 0; i < n; i++) {
            java.time.LocalDate d = now.minusDays(n - 1 - i);
            if (n == 24) out[i] = i % 6 == 0 ? i + ":00" : null;
            else if (n == 7) out[i] = d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.NARROW, locale);
            else if (n == 12) out[i] = String.valueOf(now.minusMonths(n - 1 - i).getMonthValue());
            else out[i] = (n - 1 - i) % 7 == 0 ? d.getMonthValue() + "/" + d.getDayOfMonth() : null;
        }
        return out;
    }

    private void groups(LinearLayout c, int[] values) {
        int[] names = {R.string.group_identity, R.string.group_source, R.string.group_affiliate, R.string.group_other}, colors = t.groupColors();
        c.addView(new Ui.Bar(this, values, colors, t.line, t.dp(3), t.dp(4)), ui.margins(-1, 12, 0, 2, 0, 8));
        for (int k = 0; k < 4; k++) {
            LinearLayout l = ui.line();
            View dot = new View(this);
            dot.setBackground(t.shape(colors[k], 0, 3));
            l.addView(dot, ui.margins(9, 9, 0, 0, 9, 0));
            l.addView(ui.text(getString(names[k]), 14, t.fg), Ui.weight(1));
            l.addView(ui.text(String.valueOf(values[k]), 14, t.muted));
            c.addView(l, ui.margins(-1, -2, 0, 6, 0, 0));
        }
    }

    private void entry(LinearLayout into, Store.Entry e, Runnable delete) {
        ui.divider(into);
        LinearLayout l = ui.line();
        l.setPadding(0, t.dp(9), 0, t.dp(9));
        boolean log = t.style.equals(Theme.CODE);
        if (!log) l.addView(ui.platformIcon(e.platform(), 38));
        LinearLayout mid = ui.column();
        TextView url = ui.mono(e.url().replaceFirst("^https?://(www\\.)?", ""), 13);
        url.setSingleLine();
        url.setEllipsize(TextUtils.TruncateAt.END);
        String about = getString(e.partial() ? R.string.entry_partial : R.string.entry, ui.platformName(e.platform()), e.count(), when(e.time()));
        if (log) {
            boolean today = android.text.format.DateUtils.isToday(e.time());
            TextView v = ui.mono("", 13);
            v.setText(Terminal.log(t, new java.text.SimpleDateFormat(today ? "HH:mm" : "MM-dd HH:mm", Locale.ROOT).format(e.time()), ui.platformName(e.platform()), e));
            v.setContentDescription(about);
            url.setTextSize(12);
            url.setTextColor(t.muted);
            Ui.add(mid, v, url);
        } else Ui.add(mid, url, ui.text(about, 12, t.muted));
        LinearLayout.LayoutParams p = Ui.weight(1);
        p.setMargins(log ? 0 : t.dp(12), 0, t.dp(6), 0);
        l.addView(mid, p);
        l.addView(iconButton(R.drawable.ic_qr, getString(R.string.qr_make), () -> QrActivity.open(this, List.of(e.url()))));
        l.addView(delete == null ? ui.icon(R.drawable.ic_copy, t.muted, 19) : iconButton(R.drawable.ic_close, getString(R.string.delete), delete));
        l.setBackground(ui.press(null));
        l.setOnClickListener(v -> { Haptics.press(); Popup.write(app, e.url()); toast(ui.say(R.string.copied)); });
        into.addView(l);
    }

    private void historyScreen() {
        title(getString(R.string.history));
        List<Store.Entry> all = store.history();
        para(page, getString(all.isEmpty() ? R.string.history_empty : R.string.history_text), t.muted);
        if (!all.isEmpty()) {
            java.util.TreeSet<String> names = new java.util.TreeSet<>();
            for (Store.Entry e : all) names.add(e.platform());
            if (onlyPlatform != null && !names.contains(onlyPlatform)) onlyPlatform = null;
            LinearLayout h = ui.listCard();
            if (all.size() > 5) {
                LinearLayout f = addCard(false);
                EditText in = field(f, getString(R.string.find_link), find, 1);
                in.addTextChangedListener(new android.text.TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                    @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                    @Override public void afterTextChanged(android.text.Editable e) { find = e.toString(); matching(h, all); }
                });
                List<String> keys = new ArrayList<>(names);
                String[] shown = new String[keys.size() + 1];
                shown[0] = getString(R.string.filter_all);
                for (int i = 0; i < keys.size(); i++) shown[i + 1] = ui.platformName(keys.get(i));
                int at = onlyPlatform == null ? 0 : keys.indexOf(onlyPlatform) + 1;
                if (keys.size() > 1) ui.row(f, getString(R.string.filter_platform), shown[at], () -> choose(R.string.filter_platform, shown, at, i -> onlyPlatform = i == 0 ? null : keys.get(i - 1)));
            } else find = "";
            page.addView(h);
            matching(h, all);
            page.addView(ui.button(getString(R.string.delete_all), false, () -> confirm(R.string.delete_all_ask, R.string.delete_all, store::clearHistory)), ui.margins(-1, -2, 0, 0, 0, 12));
        }
        LinearLayout c = addCard(true);
        historyOptions(c);
    }

    private String find = "", onlyPlatform;

    /** Looks in the link and in the names of what was removed. */
    private void matching(LinearLayout h, List<Store.Entry> all) {
        h.removeAllViews();
        String s = find.trim().toLowerCase(Locale.ROOT);
        for (Store.Entry e : all) {
            if (onlyPlatform != null && !e.platform().equals(onlyPlatform)) continue;
            if (!s.isEmpty() && !(e.url() + " " + e.removed() + " " + ui.platformName(e.platform())).toLowerCase(Locale.ROOT).contains(s)) continue;
            entry(h, e, () -> { List<Store.Entry> now = store.history(); now.remove(e); store.saveHistory(now); render(); });
        }
        if (h.getChildCount() == 0) para(h, getString(R.string.filter_none), t.muted);
    }

    private void historyOptions(LinearLayout c) {
        ui.toggle(c, getString(R.string.keep_history), store.keepHistory(), store::keepHistory);
        autoDelete(c);
    }

    private void autoDelete(LinearLayout c) {
        int[] days = {1, 7, 30, 0};
        String[] names = getResources().getStringArray(R.array.history_days);
        int now = 1;
        for (int i = 0; i < days.length; i++) if (days[i] == store.historyDays()) now = i;
        int at = now;
        ui.row(c, getString(R.string.auto_delete), names[at], () -> choose(R.string.auto_delete, names, at, i -> { store.historyDays(days[i]); store.pruneHistory(); }));
    }

    private void tryLink() {
        title(getString(R.string.try_link));
        LinearLayout q = addCard(true);
        if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) ui.row(q, getString(R.string.scan_camera), "", () -> startActivityForResult(new Intent(this, ScanActivity.class), SCAN));
        ui.row(q, getString(R.string.scan_album), "", this::album);
        para(q, getString(R.string.scan_text), t.muted);
        LinearLayout c = addCard(false);
        para(c, getString(R.string.try_text), t.muted);
        EditText in = field(c, "https://", "", 3);
        c.addView(ui.button(getString(R.string.check), true, () -> {
            String text = in.getText().toString().trim();
            if (!text.isEmpty()) checked(text);
        }), ui.margins(-1, -2, 0, 10, 0, 0));
    }

    private static final int SCAN = 1, ALBUM = 2, SAVE = 3, OPEN = 4, RULES_SAVE = 5, RULES_OPEN = 6, CHARACTER = 7;
    private String outgoing = "", signature = "";

    /** The system picker hands over one picture, so no storage permission is needed. */
    private void album() {
        Intent pick = android.os.Build.VERSION.SDK_INT >= 33 ? new Intent(android.provider.MediaStore.ACTION_PICK_IMAGES) : new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(pick.setType("image/*"), ALBUM); } catch (android.content.ActivityNotFoundException e) { toast(R.string.scan_none); }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code == SCAN) {
            if (result == ScanActivity.NO_PERMISSION) dialog().setMessage(R.string.scan_denied).setNegativeButton(R.string.got_it, null)
                    .setPositiveButton(R.string.scan_album, (d, i) -> album()).show();
            else if (result == ScanActivity.NO_CAMERA) toast(R.string.scan_failed);
            else if (result == RESULT_OK && data != null) checked(data.getStringExtra(ScanActivity.TEXT));
        } else if (code == SAVE && result == RESULT_OK && data != null && data.getData() != null) {
            writeBackup(data.getData());
        } else if (code == OPEN && result == RESULT_OK && data != null && data.getData() != null) {
            readBackup(data.getData());
        } else if (code == RULES_SAVE && result == RESULT_OK && data != null && data.getData() != null) {
            Uri to = data.getData();
            String text = outgoing;
            app.work.execute(() -> {
                boolean ok = false;
                try {
                    try (java.io.OutputStream out = getContentResolver().openOutputStream(to, "wt")) { out.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
                    ok = text.equals(readAll(to));
                } catch (Exception ignored) { /* reported below */ }
                boolean done = ok;
                app.main.post(() -> toast(done ? R.string.share_saved : R.string.backup_failed));
            });
        } else if (code == RULES_OPEN && result == RESULT_OK && data != null && data.getData() != null) {
            Uri from = data.getData();
            app.work.execute(() -> {
                String text = "";
                try { text = readAll(from); } catch (Exception | OutOfMemoryError ignored) { /* no rules found */ }
                String found = text;
                app.main.post(() -> { if (!isDestroyed()) incoming(found); });
            });
        } else if (code == CHARACTER && result == RESULT_OK && data != null && data.getData() != null) {
            readCharacter(data.getData());
        } else if (code == ALBUM && result == RESULT_OK && data != null && data.getData() != null) {
            Uri picture = data.getData();
            app.work.execute(() -> {
                String found = null;
                try { found = Qr.read(app, picture); } catch (Exception | OutOfMemoryError ignored) { /* reported as nothing found */ }
                String text = found;
                app.main.post(() -> { if (isDestroyed()) return; if (text == null || text.isEmpty()) toast(R.string.scan_none); else checked(text); });
            });
        }
    }

    /** Text from a code or the input field. It is only shown; nothing opens by itself. */
    private void checked(String text) {
        app.scan(text, r -> { if (!isDestroyed()) go(() -> result(text, r)); });
    }

    private void result(String text, ScanResult r) {
        title(getString(R.string.result));
        List<LinkResult> links = r == null ? List.of() : r.links();
        LinearLayout c = addCard(false);
        TextView shown = ui.mono(text, 13);
        shown.setMaxLines(8);
        shown.setEllipsize(TextUtils.TruncateAt.END);
        shown.setTextIsSelectable(true);
        c.addView(shown);
        if (links.isEmpty()) para(c, getString(R.string.result_text), t.muted);
        c.addView(ui.smallButton(getString(R.string.copy_text), () -> { Popup.write(app, text); toast(R.string.copied); }), ui.margins(-2, -2, 0, 8, 0, 0));
        if (r != null && r.isInteresting()) {
            int n = 0;
            for (LinkResult l : links) n += l.removed().size();
            LinearLayout k = addCard(false);
            k.addView(ui.bold(n > 0 ? getResources().getQuantityString(R.plurals.pop_found, n, n) : getString(links.isEmpty() ? R.string.result_code : R.string.hint_short_title), 16));
            k.addView(ui.button(getString(R.string.result_open_card), true, () -> app.popup.show(r)), ui.margins(-1, -2, 0, 10, 0, 0));
        } else if (!links.isEmpty()) para(addCard(false), getString(R.string.try_nothing), t.muted);
        for (LinkResult l : links.subList(0, Math.min(3, links.size()))) safety(l, links.size() > 1);
        if (!links.isEmpty()) para(page, getString(R.string.safe_note), t.muted);
    }

    private void safety(LinkResult l, boolean several) {
        Map<LinkCheck.Hint, String> hints = new java.util.EnumMap<>(LinkCheck.check(l.original()));
        hints.putAll(LinkCheck.check(l.cleaned()));
        boolean serious = false;
        for (LinkCheck.Hint h : hints.keySet()) serious |= h.serious;
        LinearLayout c = addCard(false);
        if (several) c.addView(ui.text(l.host(), 13, t.muted));
        c.addView(ui.text(hints.isEmpty() ? getString(R.string.safe_none) : getResources().getQuantityString(R.plurals.safe_some, hints.size(), hints.size()), 16, serious ? t.danger : t.fg));
        String[] words = getResources().getStringArray(R.array.hints);
        for (Map.Entry<LinkCheck.Hint, String> h : hints.entrySet()) para(c, String.format(words[h.getKey().ordinal()], h.getValue()), h.getKey().serious ? t.danger : t.muted);
        String link = l.cleaned(), code = Uri.encode(link);
        LinearLayout d = addCard(true);
        boolean risky = serious;
        ui.row(d, getString(R.string.open_browser), "", () -> { if (risky) confirm(R.string.open_ask, R.string.open_anyway, () -> open(link)); else open(link); });
        if (store.localMode()) return; // these send the link to other companies
        deep(d, "VirusTotal", "https://www.virustotal.com/gui/search/" + Uri.encode(code));
        deep(d, "Google Safe Browsing", "https://transparencyreport.google.com/safe-browsing/search?url=" + code);
        deep(d, "Kaspersky OpenTIP", "https://opentip.kaspersky.com/" + Uri.encode(l.host()) + "/");
    }

    /** Opens another company's checker in the browser, after saying that it will see the link. */
    private void deep(LinearLayout into, String name, String url) {
        ui.row(into, getString(R.string.deep, name), "", () -> dialog().setMessage(getString(R.string.deep_ask, name)).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.deep_yes, (d, i) -> open(url)).show());
    }

    private EditText field(LinearLayout into, String hint, String value, int lines) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(t.fg);
        e.setHintTextColor(Theme.faded(t.muted, .7f));
        e.setTextSize(14);
        e.setTypeface(android.graphics.Typeface.MONOSPACE);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setMinLines(lines);
        e.setGravity(Gravity.TOP);
        e.setPadding(t.dp(13), t.dp(11), t.dp(13), t.dp(11));
        if (t.style.equals(Theme.CODE)) { // a prompt in front of the first line
            LinearLayout l = ui.line();
            l.setGravity(Gravity.TOP);
            l.setBackground(t.shape(t.inset, t.insetLine, t.radiusInset));
            TextView p = ui.mono("$", 14);
            p.setTextColor(t.accent);
            p.setLineSpacing(0, 1);
            p.setPadding(t.dp(13), t.dp(11), 0, 0);
            p.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            l.addView(p);
            e.setBackground(null);
            e.setPadding(t.dp(9), t.dp(11), t.dp(13), t.dp(11));
            l.addView(e, Ui.weight(1));
            into.addView(l, ui.margins(-1, -2, 0, 6, 0, 0));
            return e;
        }
        e.setBackground(t.shape(t.inset, t.insetLine, t.radiusInset));
        into.addView(e, ui.margins(-1, -2, 0, 6, 0, 0));
        return e;
    }

    private void settings() {
        title(getString(R.string.settings));
        languageRow();
        LinearLayout c = addCard(false);
        ui.row(c, getString(R.string.style), getResources().getStringArray(R.array.styles)[index(STYLES, store.style())], () -> go(this::styleScreen));
        c.addView(new View(this), new LinearLayout.LayoutParams(1, t.dp(6)));
        if (t.style.equals(Theme.GLASS)) {
            c.addView(ui.text(getString(R.string.backdrop), 13, t.muted));
            c.addView(ui.segments(getResources().getStringArray(R.array.backdrops), store.vivid() ? 1 : 0, i -> { store.vivid(i == 1); render(); }), ui.margins(-1, -2, 0, 6, 0, 14));
        }
        if (t.style.equals(Theme.CODE)) {
            c.addView(ui.text(getString(R.string.glow), 13, t.muted));
            c.addView(ui.segments(getResources().getStringArray(R.array.glows), store.glow(), i -> { store.glow(i); dockLook = null; render(); }), ui.margins(-1, -2, 0, 6, 0, 0));
        } else {
            c.addView(ui.text(getString(R.string.night), 13, t.muted));
            c.addView(ui.segments(getResources().getStringArray(R.array.nights), index(NIGHTS, store.night()), i -> { store.night(NIGHTS[i]); render(); }), ui.margins(-1, -2, 0, 6, 0, 0));
        }

        LinearLayout touch = addCard(false);
        touch.addView(ui.text(getString(R.string.haptics), 13, t.muted));
        touch.addView(ui.segments(getResources().getStringArray(R.array.haptic_levels), store.haptics(), i -> { store.haptics(i); Haptics.press(); render(); }), ui.margins(-1, -2, 0, 6, 0, 8));
        para(touch, getString(R.string.haptics_text), t.muted);

        LinearLayout look = addCard(true);
        ui.row(look, getString(R.string.app_icon), iconNames()[currentIcon()], () -> go(this::iconScreen));
        ui.row(look, getString(R.string.supporter), "", () -> go(this::supporterScreen));

        LinearLayout w = addCard(false);
        w.addView(ui.text(getString(R.string.place), 13, t.muted));
        w.addView(ui.segments(getResources().getStringArray(R.array.places), index(PLACES, Popup.place(app)), i -> { store.place(PLACES[i]); render(); app.popup.demo(); }), ui.margins(-1, -2, 0, 6, 0, 8));
        ui.row(w, getString(R.string.place_try), "", app.popup::demo);
        if (Popup.place(app).equals(Popup.ISLAND) && Island.suits(this)) ui.row(w, getString(R.string.wrap), onOff(OverStatusBar.running != null), () -> go(this::wrap));

        LinearLayout q = addCard(true);
        int chosen = store.automatic().size();
        ui.row(q, getString(R.string.auto_title), chosen == 0 ? getString(R.string.auto_off) : String.valueOf(chosen), () -> go(this::automatic));
        ui.row(q, getString(R.string.recent_title), "", () -> go(this::recentLinks));

        LinearLayout b = addCard(false);
        b.addView(ui.text(getString(R.string.clip_after), 13, t.muted));
        int[] minutes = {0, 1, 5};
        int at = store.clearAfter() == 0 ? 0 : store.clearAfter() == 1 ? 1 : 2;
        b.addView(ui.segments(getResources().getStringArray(R.array.clip_times), at, i -> { store.clearAfter(minutes[i]); render(); }), ui.margins(-1, -2, 0, 6, 0, 8));
        para(b, getString(R.string.clip_text), t.muted);
        ui.row(b, getString(R.string.clip_now), "", () -> { ClipClear.now(app); toast(R.string.clip_done); });

        LinearLayout r = addCard(true);
        if (store.active()) {
            Background now = new Background(this);
            ui.row(r, getString(R.string.back_title), now.missing() > 0 ? getString(R.string.back_missing, now.missing()) : now.doubtful() > 0 ? getString(R.string.back_doubtful, now.doubtful()) : getString(R.string.back_good), () -> go(this::background));
        }
        ui.row(r, getString(R.string.update_center), autoSummary(), () -> go(this::updates));
        ui.row(r, getString(R.string.cover), "", () -> go(this::coverage));
        ui.toggle(r, getString(R.string.keep_history), store.keepHistory(), store::keepHistory);
        ui.toggle(r, getString(R.string.show_stats), store.showStats(), store::showStats);
        ui.row(r, getString(R.string.backup), "", () -> go(this::backup));

        LinearLayout a = addCard(true);
        ui.row(a, getString(R.string.advanced), getString(advanced ? R.string.collapse : R.string.expand), () -> { advanced = !advanced; render(); }, R.drawable.ic_back, advanced ? 90 : 270);
        if (advanced) {
            para(a, getString(R.string.advanced_note), t.muted);
            ui.row(a, getString(R.string.custom), String.valueOf(App.lines(store.customRules()).size() + store.shared().stream().filter(RuleShare.Group::on).mapToInt(g -> g.rules().size()).sum()), () -> go(this::custom));
            ui.row(a, getString(R.string.sources), String.valueOf(store.sources().size()), () -> go(this::sources));
            ui.row(a, getString(R.string.excluded), String.valueOf(installedExcluded()), () -> go(this::excluded));
            if (!store.trusted().isEmpty()) ui.row(a, getString(R.string.trusted), String.valueOf(store.trusted().size()), () -> confirm(R.string.trusted_ask, R.string.trusted_reset, () -> store.trusted(Set.of())));
            autoDelete(a);
            ui.row(a, getString(R.string.reset_stats), "", () -> confirm(R.string.reset_stats_ask, R.string.reset_stats, store::clearStats));
        }

        LinearLayout p = addCard(true);
        ui.row(p, getString(R.string.consent), store.consented() ? when(store.consentTime()) : getString(R.string.off), () -> {
            if (store.consented()) confirm(R.string.withdraw_ask, R.string.withdraw, () -> { store.consent(false); app.stopListening(); AutoUpdate.arm(this, store); });
            else go(this::welcome);
        });
        ui.row(p, getString(R.string.privacy), "", () -> go(this::privacy));
        ui.row(p, getString(R.string.disclaimer), "", () -> go(this::disclaimer));
        ui.row(p, getString(R.string.about), BuildConfig.VERSION_NAME, () -> go(this::about));
    }

    /** Platforms seen so far come first, then the rest of the well-known ones. */
    private void automatic() {
        title(getString(R.string.auto_title));
        para(addCard(false), getString(R.string.auto_text), t.muted);
        Set<String> all = new java.util.LinkedHashSet<>();
        for (Map.Entry<String, Integer> e : store.topPlatforms()) all.add(e.getKey());
        all.addAll(store.automatic());
        all.addAll(List.of("Douyin", "Bilibili", "Xiaohongshu", "Weibo", "Zhihu", "Taobao", "X", "YouTube", "Instagram", "TikTok", "Reddit", "Facebook", "Spotify"));
        LinearLayout c = addCard(true);
        for (String k : all) ui.toggle(c, ui.platformName(k), store.automatic().contains(k), on -> {
            Set<String> now = new HashSet<>(store.automatic());
            if (on) now.add(k); else now.remove(k);
            store.automatic(now);
        });
    }

    private void recentLinks() {
        title(getString(R.string.recent_title));
        LinearLayout c = addCard(false);
        para(c, getString(R.string.recent_text), t.muted);
        c.addView(ui.button(getString(R.string.recent_add), true, () -> {
            if (android.os.Build.VERSION.SDK_INT < 33) { Toast.makeText(this, R.string.recent_how, Toast.LENGTH_LONG).show(); return; }
            getSystemService(android.app.StatusBarManager.class).requestAddTileService(new android.content.ComponentName(this, RecentTile.class),
                    getString(R.string.recent_title), android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_link), getMainExecutor(), code -> { });
        }), ui.margins(-1, -2, 0, 8, 0, 10));
        c.addView(ui.button(getString(R.string.place_try), false, app.popup::recent));
    }

    /** What the accessibility service gives, what it may cost, and only then the way to turn it on. */
    private void background() {
        title(getString(R.string.back_title));
        Background b = new Background(this);
        para(page, getString(R.string.back_text), t.muted);

        LinearLayout need = addCard(false);
        need.addView(ui.bold(getString(R.string.back_need), 16));
        if (b.root) check(need, R.string.root_title, b.granted, true, getString(b.granted ? app.rootState == 1 ? R.string.root_waiting : R.string.root_ok : R.string.root_refused), R.string.root_again, () -> app.connectRoot(true));
        else check(need, R.string.back_service, b.service, true, getString(b.service ? R.string.back_service_ok : R.string.setup_no_shizuku), 0, null);
        if (b.service && !b.root) check(need, R.string.back_grant, b.granted, true, getString(b.granted ? R.string.back_grant_ok : R.string.setup_shizuku), R.string.allow_shizuku, () -> Shizuku.requestPermission(1));
        if (b.granted) check(need, R.string.back_listen, b.listening, true, getString(b.listening ? R.string.back_listen_ok : R.string.setup_connecting), 0, null);
        check(need, R.string.back_overlay, b.overlay, true, getString(b.overlay ? R.string.back_overlay_ok : R.string.setup_overlay), R.string.allow_overlay, () -> system(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));

        LinearLayout more = addCard(false);
        more.addView(ui.bold(getString(R.string.back_more), 16));
        check(more, R.string.back_limit, !b.restricted && !b.rare, false, getString(b.restricted || b.rare ? R.string.back_limit_on : R.string.back_limit_ok), R.string.back_open, () -> system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS));
        check(more, R.string.back_battery, b.batteryFree, false, getString(b.batteryFree ? R.string.back_battery_ok : R.string.back_battery_on), R.string.back_open, () -> system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS));
        String stopped = b.stops == 0 ? getString(R.string.back_stops_ok) : getString(R.string.back_stops_on, b.stops, when(b.lastStop)) + (b.brevent ? "\n" + getString(R.string.back_brevent) : "");
        check(more, R.string.back_stops, b.stops == 0, false, stopped, 0, null);

        LinearLayout way = addCard(false);
        ui.toggle(way, getString(R.string.root_use), b.root, v -> {
            if (!v) { app.useRoot(false); render(); return; }
            render(); // stays off until the question has been answered
            confirm(R.string.root_ask, R.string.root_use, () -> { app.useRoot(true); render(); });
        });
        para(way, getString(R.string.root_text), t.muted);

        LinearLayout notice = addCard(false);
        notice.addView(ui.bold(getString(R.string.shell_title), 16));
        para(notice, getString(R.string.shell_text), t.muted);
        notice.addView(ui.smallButton(getString(R.string.shell_open), () -> settingsPage(new Intent(Settings.ACTION_PRIVACY_SETTINGS))), ui.margins(-1, -2, 0, 4, 0, 6));

        LinearLayout know = addCard(false);
        know.addView(ui.bold(getString(R.string.back_know), 16));
        for (String s : getResources().getStringArray(R.array.back_notes)) para(know, s, t.fg);
    }

    /** One line of the background check: a mark, what was looked at, what it means, and a button if something can be done. */
    private void check(LinearLayout into, int name, boolean ok, boolean needed, String text, int button, Runnable action) {
        LinearLayout l = ui.line();
        int color = ok ? t.live : needed ? t.danger : t.muted;
        l.addView(ui.icon(ok ? R.drawable.ic_check : R.drawable.ic_warn, color, 18));
        LinearLayout.LayoutParams p = Ui.weight(1);
        p.setMargins(t.dp(10), 0, 0, 0);
        l.addView(ui.text(getString(name), 15, t.fg), p);
        l.addView(ui.text(getString(ok ? R.string.back_good : needed ? R.string.back_bad : R.string.back_look), 13, color));
        into.addView(l, ui.margins(-1, -2, 0, 14, 0, 2));
        para(into, text, t.muted);
        if (!ok && button != 0) into.addView(ui.smallButton(getString(button), action), ui.margins(-1, -2, 0, 4, 0, 6));
    }

    /** Not every phone has every page; the main settings are always there. */
    private void settingsPage(Intent i) {
        try { startActivity(i); } catch (android.content.ActivityNotFoundException | SecurityException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    private void system(String page) { settingsPage(new Intent(page, Uri.parse("package:" + getPackageName()))); }

    private void wrap() {
        title(getString(R.string.wrap));
        LinearLayout c = addCard(false);
        c.addView(ui.bold(getString(R.string.wrap_gain_title), 16));
        for (String s : getResources().getStringArray(R.array.wrap_gain)) para(c, s, t.fg);
        LinearLayout r = addCard(false);
        r.addView(ui.bold(getString(R.string.wrap_cost_title), 16));
        for (String s : getResources().getStringArray(R.array.wrap_cost)) para(r, s, t.fg);
        boolean on = OverStatusBar.running != null;
        if (on) page.addView(ui.button(getString(R.string.wrap_off), false, () -> { OverStatusBar.running.disableSelf(); render(); }), ui.margins(-1, -2, 0, 4, 0, 0));
        else page.addView(ui.button(getString(R.string.wrap_on), true, () -> settingsPage(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))), ui.margins(-1, -2, 0, 4, 0, 0));
    }

    private static final String[] ALIASES = {".MainActivity", ".Icon2", ".Icon3", ".Icon4", ".Icon5", ".Icon6",
            ".Icon7", ".Icon8", ".Icon9", ".Icon10", ".Icon11", ".Icon12", ".Icon13", ".Icon14", ".Icon15"};
    /** The first ones are open to everyone, then three for each supporter tier. */
    private static final int OPEN_ICONS = 6;
    private static final int[] ICONS = {R.mipmap.ic_launcher, R.mipmap.ic_launcher_2, R.mipmap.ic_launcher_3, R.mipmap.ic_launcher_4, R.mipmap.ic_launcher_5, R.mipmap.ic_launcher_6,
            R.mipmap.ic_launcher_7, R.mipmap.ic_launcher_8, R.mipmap.ic_launcher_9, R.mipmap.ic_launcher_10, R.mipmap.ic_launcher_11, R.mipmap.ic_launcher_12, R.mipmap.ic_launcher_13, R.mipmap.ic_launcher_14, R.mipmap.ic_launcher_15};

    private android.content.ComponentName alias(int i) { return new android.content.ComponentName(getPackageName(), "app.linksweeper" + ALIASES[i]); }

    private int currentIcon() {
        for (int i = 1; i < ALIASES.length; i++)
            if (getPackageManager().getComponentEnabledSetting(alias(i)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return i;
        return 0;
    }

    /** Turns the new launcher entry on before the old one goes off, so the app never disappears. */
    private void useIcon(int icon) {
        PackageManager pm = getPackageManager();
        pm.setComponentEnabledSetting(alias(icon), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (int i = 0; i < ALIASES.length; i++)
            if (i != icon) pm.setComponentEnabledSetting(alias(i), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    /** One tile per style, drawn in that style's own colours. */
    private void styleScreen() {
        title(getString(R.string.style));
        String[] names = getResources().getStringArray(R.array.styles), styles = STYLES;
        CharacterPack mine = Puppet.pack(this);
        if (mine != null) {
            names = Arrays.copyOf(names, STYLES.length + 1);
            styles = Arrays.copyOf(STYLES, names.length);
            names[STYLES.length] = mine.name();
            styles[STYLES.length] = Theme.CHARACTER;
        }
        for (int i = 0; i < styles.length; i += 2) {
            LinearLayout l = ui.line();
            for (int k = i; k < i + 2; k++) {
                LinearLayout.LayoutParams p = Ui.weight(1);
                p.setMargins(k > i ? t.dp(10) : 0, 0, 0, 0);
                if (k == styles.length) { l.addView(new View(this), p); break; }
                String style = styles[k];
                boolean now = style.equals(t.style);
                Theme s = Theme.sample(this, style, t.dark);
                Ui look = new Ui(this, s);
                LinearLayout c = ui.column();
                c.setPadding(t.dp(8), t.dp(8), t.dp(8), t.dp(11));
                c.setBackground(ui.press(t.shape(t.card, now ? t.accent : t.cardLine, t.radiusInset + 4)));
                LinearLayout screen = ui.column(), card = ui.column();
                screen.setBackground(s.shape(s.bg, t.line, t.radiusInset));
                screen.setPadding(t.dp(11), t.dp(11), t.dp(11), t.dp(11));
                card.setBackground(s.shape(s.card, s.cardLine, s.radius * .55f));
                card.setPadding(t.dp(11), t.dp(8), t.dp(11), t.dp(10));
                card.addView(look.text("utm_source", 11, s.muted));
                TextView big = look.bold("15", 22);
                big.setTextColor(s.strong);
                card.addView(big);
                View pill = new View(this);
                pill.setBackground(s.shape(s.accent, 0, s.radiusButton * .5f));
                card.addView(pill, ui.margins(-1, 18, 0, 8, 0, 0));
                if (style.equals(Theme.GRAVITY)) card.setRotation(-5);
                if (style.equals(Theme.SWEEPER)) screen.setForeground(new Sweeper.Portrait(t.density));
                if (style.equals(Theme.CHRISTMAS)) screen.setForeground(new Santa.Portrait(t.density));
                if (style.equals(Theme.CHARACTER)) screen.setForeground(new Puppet.Portrait(t.density));
                screen.addView(card);
                c.addView(screen);
                TextView name = ui.text(names[k], 14, now ? t.accent : t.fg);
                name.setGravity(Gravity.CENTER);
                c.addView(name, ui.margins(-1, -2, 0, 9, 0, 0));
                c.setSelected(now);
                c.setContentDescription(names[k]);
                c.setOnClickListener(v -> { Haptics.tick(); if (style.equals(Theme.CODE)) Rain.restart(); if (s.blocky()) Pile.restart(); store.style(style); render(); });
                l.addView(c, p);
            }
            page.addView(l, ui.margins(-1, -2, 0, 0, 0, 10));
        }
        if (t.style.equals(Theme.CODE)) para(page, getString(R.string.code_text), t.muted);
        if (t.style.equals(Theme.GRAVITY)) para(addCard(false), getString(R.string.gravity_text), t.muted);
        if (t.style.equals(Theme.SWEEPER)) para(addCard(false), getString(R.string.sweeper_text), t.muted);
        if (t.style.equals(Theme.CHRISTMAS)) para(addCard(false), getString(R.string.xmas_text), t.muted);

        LinearLayout pack = addCard(false);
        pack.addView(ui.bold(getString(R.string.pack_title), 16));
        if (mine != null) para(pack, mine.by().isEmpty() ? mine.name() : getString(R.string.pack_by, mine.name(), mine.by()), t.fg);
        para(pack, getString(R.string.pack_text), t.muted);
        pack.addView(ui.button(getString(mine == null ? R.string.pack_import : R.string.pack_replace), false, () -> {
            try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), CHARACTER); }
            catch (android.content.ActivityNotFoundException e) { toast(R.string.backup_unreadable); }
        }), ui.margins(-1, -2, 0, 10, 0, 0));
        if (mine != null) pack.addView(ui.button(getString(R.string.pack_remove), false, () -> confirm(R.string.pack_remove_ask, R.string.pack_remove, () -> {
            if (t.style.equals(Theme.CHARACTER)) store.style(Theme.SWEEPER);
            Puppet.remove(this);
            Pile.restart();
            render();
        })), ui.margins(-1, -2, 0, 8, 0, 0));
    }

    /** Takes a pack over once every part of it has been checked, and shows it at once. */
    private void readCharacter(Uri from) {
        app.work.execute(() -> {
            String why = null;
            try (java.io.InputStream in = getContentResolver().openInputStream(from)) {
                if (in == null) throw new java.io.IOException("no stream");
                byte[] all = in.readNBytes(CharacterPack.MOST_BYTES + 1);
                if (all.length > CharacterPack.MOST_BYTES) throw new CharacterPack.Unusable("larger than 6 MB");
                Puppet.install(this, all);
            } catch (CharacterPack.Unusable e) { why = e.getMessage(); }
            catch (Exception | OutOfMemoryError e) { why = getString(R.string.pack_unreadable); }
            String problem = why;
            app.main.post(() -> {
                if (isDestroyed()) return;
                if (problem != null) { dialog().setTitle(R.string.pack_bad).setMessage(problem).setPositiveButton(R.string.got_it, null).show(); return; }
                store.style(Theme.CHARACTER);
                Pile.restart();
                toast(R.string.pack_done);
                render();
            });
        });
    }

    private void iconScreen() {
        title(getString(R.string.app_icon));
        para(page, getString(R.string.app_icon_text), t.muted);
        page.addView(new View(this), new LinearLayout.LayoutParams(1, t.dp(10)));
        iconTiles(0, OPEN_ICONS, false);
        page.addView(ui.button(getString(R.string.supporter), false, () -> go(this::supporterScreen)), ui.margins(-1, -2, 0, 4, 0, 0));
    }

    private String[] iconNames() {
        List<String> all = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.icon_names)));
        all.addAll(Arrays.asList(getResources().getStringArray(R.array.supporter_names)));
        return all.toArray(new String[0]);
    }

    /** Three to a row. Locked ones can be looked at, but not chosen. */
    private void iconTiles(int from, int to, boolean locked) {
        String[] names = iconNames();
        int now = currentIcon();
        for (int i = from; i < to; i += 3) {
            LinearLayout l = ui.line();
            for (int k = i; k < i + 3; k++) {
                int icon = k;
                LinearLayout c = ui.column();
                c.setGravity(Gravity.CENTER_HORIZONTAL);
                c.setPadding(t.dp(4), t.dp(14), t.dp(4), t.dp(12));
                c.setBackground(ui.press(t.shape(t.card, k == now ? t.accent : t.cardLine, t.radiusInset)));
                ImageView v = new ImageView(this);
                v.setImageResource(ICONS[k]);
                if (locked) v.setAlpha(.55f);
                c.addView(v, ui.margins(68, 68, 0, 0, 0, 8));
                TextView name = ui.text(names[k], 13, k == now ? t.accent : locked ? t.muted : t.fg);
                name.setGravity(Gravity.CENTER);
                c.addView(name);
                c.setSelected(k == now);
                c.setContentDescription(locked ? names[k] + ", " + getString(R.string.supporter_locked) : names[k]);
                c.setOnClickListener(x -> {
                    Haptics.tick();
                    if (locked) toast(R.string.supporter_locked);
                    else if (icon != currentIcon()) confirm(R.string.app_icon_ask, R.string.app_icon_use, () -> useIcon(icon));
                });
                LinearLayout.LayoutParams p = Ui.weight(1);
                p.setMargins(k > i ? t.dp(10) : 0, 0, 0, 0);
                l.addView(c, p);
            }
            page.addView(l, ui.margins(-1, -2, 0, 0, 0, 10));
        }
    }

    /** The code is checked here on the phone; see Supporter. */
    private void supporterScreen() {
        title(getString(R.string.supporter));
        para(page, getString(R.string.supporter_text), t.muted);
        int tier = store.supporter();
        if (tier < Supporter.TIERS) {
            LinearLayout c = addCard(false);
            EditText in = field(c, getString(R.string.supporter_code), "", 1);
            in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); // plain letters, also from a Pinyin keyboard
            c.addView(ui.button(getString(R.string.supporter_unlock), true, () -> {
                int got = Supporter.tier(in.getText().toString());
                if (got == 0) { toast(R.string.supporter_wrong); return; }
                store.supporter(Math.max(got, store.supporter()));
                toast(R.string.supporter_done);
                render();
            }), ui.margins(-1, -2, 0, 10, 0, 0));
            para(c, getString(R.string.supporter_soon), t.muted);
        }
        for (int i = 1; i <= Supporter.TIERS; i++) {
            page.addView(ui.text(getString(R.string.supporter_tier, i), 13, t.muted), ui.margins(-1, -2, 4, 14, 0, 8));
            iconTiles(OPEN_ICONS + (i - 1) * 3, OPEN_ICONS + i * 3, i > tier);
        }
    }

    private void about() {
        title(getString(R.string.about));
        LinearLayout c = addCard(false);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(ICONS[currentIcon()]);
        c.addView(icon, ui.margins(76, 76, 0, 8, 0, 10));
        c.addView(ui.bold(getString(R.string.app_name), 21));
        c.addView(ui.text(BuildConfig.VERSION_NAME, 14, t.muted));
        LinearLayout l = addCard(true);
        ui.row(l, getString(R.string.changelog), "", () -> go(this::changelog));
        if (BuildConfig.REPO.isEmpty()) soon(l, R.string.app_check);
        else ui.row(l, getString(R.string.app_check), appState, this::checkApp);
        TextView maker = ui.row(l, getString(R.string.developer), "vespernox898", () -> open("https://github.com/vespernox898"));
        NameTag tag = new NameTag(maker, "vespernox898", t);
        ((View) maker.getParent()).setOnLongClickListener(v -> { tag.next(); return true; });
        ui.row(l, getString(R.string.license), "GPL-3.0", () -> open("https://www.gnu.org/licenses/gpl-3.0.html"));
        LinearLayout o = addCard(true);
        ui.row(o, "ClearURLs Rules", "LGPL-3.0", () -> open("https://github.com/ClearURLs/Rules"));
        ui.row(o, "Untracker", getString(R.string.adapted, "Apache-2.0"), () -> open("https://github.com/zhanghai/Untracker"));
        ui.row(o, "ZXing", "Apache-2.0", () -> open("https://github.com/zxing/zxing"));
        ui.row(o, "Shizuku API", "MIT", () -> open("https://github.com/RikkaApps/Shizuku-API"));
        LinearLayout tip = addCard(true);
        if (BuildConfig.REPO.isEmpty()) soon(tip, R.string.wishes); else ui.row(tip, getString(R.string.wishes), "", () -> go(this::wishes));
        soon(tip, R.string.coffee);
        para(page, getString(R.string.about_links), t.muted);
    }

    /** Ships with the app, so it also works offline. Newest version first; keep in step with CHANGELOG.md. */
    /** No address yet, so the row is only a grey placeholder. */
    private void soon(LinearLayout into, int name) {
        View row = (View) ui.row(into, getString(name), getString(R.string.coffee_soon), null).getParent();
        row.setEnabled(false);
        row.setAlpha(.45f);
    }

    private String appState = "";

    /** Asks GitHub for the newest version, only after a tap. Downloading stays with the browser. */
    private void checkApp() {
        if (store.localMode()) { toast(R.string.app_offline); return; }
        if (appState.equals(getString(R.string.app_checking))) return;
        appState = getString(R.string.app_checking);
        render();
        app.net.execute(() -> {
            String got = null;
            try { got = Net.latest(store); } catch (Exception e) { android.util.Log.w("LinkSweeper", "version: " + e.getClass().getSimpleName()); }
            String v = got;
            app.main.post(() -> {
                boolean newer = v != null && Versions.newer(v, BuildConfig.VERSION_NAME);
                appState = v == null ? "" : newer ? getString(R.string.app_newer, v) : getString(R.string.app_latest);
                if (v == null) toast(R.string.app_failed);
                if (isDestroyed()) return;
                render();
                if (newer) open("https://github.com/" + BuildConfig.REPO + "/releases/latest");
            });
        });
    }

    private List<Net.Wish> wishes;
    private boolean wishing;

    private void wishes() {
        title(getString(R.string.wishes));
        para(page, getString(R.string.wishes_text), t.muted);
        String repo = "https://github.com/" + BuildConfig.REPO + "/issues/";
        if (wishes != null) {
            LinearLayout c = addCard(true);
            if (wishes.isEmpty()) ui.row(c, getString(R.string.wishes_none), "", null);
            for (Net.Wish w : wishes) {
                ui.divider(c);
                LinearLayout l = ui.line();
                l.setMinimumHeight(t.dp(52));
                l.setPadding(0, t.dp(9), 0, t.dp(9));
                TextView votes = ui.bold("+" + w.votes(), 15), name = ui.text(w.title(), 15, t.fg);
                votes.setTextColor(t.accent);
                votes.setMinWidth(t.dp(52));
                name.setMaxLines(2);
                name.setEllipsize(TextUtils.TruncateAt.END);
                l.addView(votes);
                l.addView(name, Ui.weight(1));
                l.addView(ui.icon(R.drawable.ic_next, t.muted, 16));
                l.setBackground(ui.press(null));
                l.setOnClickListener(v -> { Haptics.press(); open(repo + w.number()); });
                c.addView(l);
            }
        }
        if (store.localMode()) para(page, getString(R.string.wishes_local), t.danger);
        else page.addView(ui.button(getString(wishing ? R.string.wishes_loading : wishes == null ? R.string.wishes_load : R.string.wishes_again), wishes == null, this::loadWishes), ui.margins(-1, -2, 0, 0, 0, 10));
        page.addView(ui.button(getString(R.string.wishes_new), false, () -> open(repo + "new?template=wish.yml")), ui.margins(-1, -2, 0, 0, 0, 12));
    }

    private void loadWishes() {
        if (wishing) return;
        wishing = true;
        render();
        app.net.execute(() -> {
            List<Net.Wish> got = null;
            try { got = Net.wishes(store); } catch (Exception e) { android.util.Log.w("LinkSweeper", "wishes: " + e.getClass().getSimpleName()); }
            List<Net.Wish> list = got;
            app.main.post(() -> {
                wishing = false;
                if (list == null) toast(R.string.wishes_failed); else wishes = list;
                if (!isDestroyed()) render();
            });
        });
    }

    private void changelog() {
        title(getString(R.string.changelog));
        LinearLayout c = addCard(false);
        c.addView(ui.bold("0.2.0", 17));
        for (String s : getResources().getStringArray(R.array.changes_0_2_0)) para(c, s, t.fg);
        c = addCard(false);
        c.addView(ui.bold("0.1.0", 17));
        c.addView(ui.text(getString(R.string.first_version), 13, t.muted));
        for (String s : getResources().getStringArray(R.array.changes_0_1_0)) para(c, s, t.fg);
    }

    /** Opens the browser; the app itself does not connect. */
    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (android.content.ActivityNotFoundException e) { toast(R.string.no_browser); }
    }

    private void privacy() {
        title(getString(R.string.privacy));
        LinearLayout c = addCard(false);
        for (String s : getResources().getStringArray(R.array.privacy_points)) para(c, s, t.fg);
        LinearLayout n = addCard(true);
        ui.row(n, getString(R.string.last_network), store.netTime() == 0 ? getString(R.string.never) : when(store.netTime()) + "\n" + store.netHost(), null);
    }

    // Updates

    private String autoSummary() {
        if (store.localMode()) return getString(R.string.paused_local);
        if (!store.consented() && !store.autoUpdate().equals("off")) return getString(R.string.paused_consent);
        String f = getResources().getStringArray(R.array.freqs)[index(FREQS, store.autoUpdate())];
        return store.autoUpdate().equals("off") ? f : f + " " + clock(store.autoMinute());
    }

    private static String clock(int m) { return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60); }

    private void updates() {
        store.updateSeen(true);
        title(getString(R.string.update_center));
        List<UpdateLog.Run> runs = UpdateLog.load(store);
        LinearLayout c = addCard(true);
        ui.row(c, getString(R.string.app_version), BuildConfig.VERSION_NAME, null);
        ui.row(c, getString(R.string.builtin_rules), getString(R.string.with_app), () -> go(() -> source(getString(R.string.builtin_rules), null, 0)));
        ui.row(c, "ClearURLs", status(runs, Store.OFFICIAL_URL, store.officialTime()), () -> go(() -> source("ClearURLs", Store.OFFICIAL_URL, store.officialTime())));
        for (Store.Source s : store.sources()) {
            ui.row(c, Net.host(s.url()), s.enabled() ? status(runs, s.url(), s.updated()) : getString(R.string.off), () -> go(() -> source(Net.host(s.url()), s.url(), s.updated())));
        }
        ui.row(c, getString(R.string.cover), "", () -> go(this::coverage));
        TextView b = ui.button(getString(updating ? R.string.net_updating : R.string.update_now), true, this::updateNow);
        boolean can = !updating && !store.localMode();
        b.setEnabled(can);
        if (!can) b.setAlpha(.5f);
        page.addView(b, ui.margins(-1, -2, 0, 0, 0, 12));
        if (store.localMode()) para(page, getString(R.string.local_on_text), t.danger);

        LinearLayout a = addCard(true);
        String[] freqs = getResources().getStringArray(R.array.freqs);
        int now = index(FREQS, store.autoUpdate());
        ui.row(a, getString(R.string.auto_update), freqs[now], () -> choose(R.string.auto_update, freqs, now, i -> {
            store.autoUpdate(FREQS[i]);
            AutoUpdate.reschedule(this, store);
            if (i > 0) askNotify();
        }));
        if (now > 0) {
            ui.row(a, getString(R.string.auto_time), clock(store.autoMinute()), this::pickTime);
            ui.toggle(a, getString(R.string.auto_notify), store.autoNotify(), v -> { store.autoNotify(v); if (v) askNotify(); });
            para(a, store.localMode() ? getString(R.string.paused_local) : !store.consented() ? getString(R.string.paused_consent) : getString(R.string.auto_next, when(store.autoNext())), t.muted);
        }

        for (UpdateLog.Run run : runs) {
            LinearLayout l = addCard(true);
            ui.row(l, when(run.time()), getString(run.auto() ? R.string.run_auto : R.string.run_manual), null);
            for (UpdateLog.Result r : run.results()) if (r.error() != null) {
                ui.divider(l);
                para(l, getString(R.string.run_failed, r.name(), r.error()), t.danger);
            }
            Map<String, List<Object[]>> byPlatform = byPlatform(run);
            for (Map.Entry<String, List<Object[]>> e : byPlatform.entrySet()) {
                int add = 0, del = 0;
                for (Object[] o : e.getValue()) { add += ((RuleDiff.Change) o[1]).added().size(); del += ((RuleDiff.Change) o[1]).removed().size(); }
                ui.row(l, e.getKey(), counts(add, del), () -> go(() -> change(e.getKey(), e.getValue(), run.time())));
            }
            if (byPlatform.isEmpty() && run.failed().size() < run.results().size()) { ui.divider(l); para(l, getString(R.string.run_same), t.muted); }
        }
    }

    private String counts(int add, int del) {
        List<String> p = new ArrayList<>();
        if (add > 0) p.add(getString(R.string.added_n, add));
        if (del > 0) p.add(getString(R.string.removed_n, del));
        return String.join(getString(R.string.list_sep), p);
    }

    private Map<String, List<Object[]>> byPlatform(UpdateLog.Run run) {
        Map<String, List<Object[]>> m = new TreeMap<>();
        Rules names;
        try { names = Rules.load("{\"providers\":{\"a\":{\"urlPattern\":\"a\"}}}", List.of(), null); } catch (Exception e) { return m; }
        for (UpdateLog.Result r : run.results()) for (RuleDiff.Change c : r.changes()) {
            String p = names.platformOf(c.site());
            m.computeIfAbsent(p == null ? getString(R.string.general) : ui.platformName(p), k -> new ArrayList<>()).add(new Object[]{r, c});
        }
        return m;
    }

    private String status(List<UpdateLog.Run> runs, String url, long updated) {
        for (UpdateLog.Run run : runs) for (UpdateLog.Result r : run.results()) {
            if (r.url().equals(url)) return r.error() == null ? getString(R.string.updated_at, when(run.time())) : getString(R.string.failed_at, when(run.time()));
        }
        return updated == 0 ? getString(R.string.bundled, Rules.BUNDLED_DATE) : when(updated);
    }

    /** Every rule that changed for one platform, and where it came from. */
    private void change(String platform, List<Object[]> items, long time) {
        title(platform);
        for (Object[] o : items) {
            UpdateLog.Result r = (UpdateLog.Result) o[0];
            RuleDiff.Change c = (RuleDiff.Change) o[1];
            LinearLayout l = addCard(false);
            for (RuleDiff.Line x : c.added()) rule(l, x, true);
            for (RuleDiff.Line x : c.removed()) rule(l, x, false);
            LinearLayout s = addCard(true);
            ui.row(s, getString(R.string.from_source), r.name(), null);
            ui.row(s, getString(R.string.entry_name), c.site(), null);
            ui.row(s, getString(R.string.time), when(time), null);
            hash(s, r.url(), r.sha(), r.verified());
        }
    }

    private void rule(LinearLayout l, RuleDiff.Line x, boolean added) {
        ui.divider(l);
        TextView name = ui.mono((added ? "+ " : "- ") + (x.type().equals("rules") || x.type().equals("referralMarketing") ? x.readable() : x.pattern()), 13.5f);
        name.setTextColor(added ? t.fg : t.danger);
        name.setTextIsSelectable(true);
        name.setPadding(0, t.dp(8), 0, 0);
        l.addView(name);
        String what = switch (x.type()) {
            case "rules", "referralMarketing" -> getString(R.string.rule_param, getString(Popup.meaning(Kind.of(x.readable()))));
            case "exceptions" -> getString(R.string.rule_exception);
            case "redirections" -> getString(R.string.rule_redirect);
            case "rawRules" -> getString(R.string.rule_raw);
            default -> getString(R.string.rule_site);
        };
        TextView v = ui.text(what, 12.5f, t.muted);
        v.setPadding(0, 0, 0, t.dp(8));
        l.addView(v);
    }

    private void hash(LinearLayout into, String url, String sha, boolean verified) {
        if (url != null) ui.row(into, getString(R.string.address), url, () -> { Popup.write(app, url); toast(R.string.copied); }, R.drawable.ic_copy, 0);
        ui.row(into, "SHA-256", getString(verified ? R.string.hash_verified : R.string.hash_local), () -> { Popup.write(app, sha); toast(R.string.copied); }, R.drawable.ic_copy, 0);
        TextView v = ui.mono(sha, 12);
        v.setTextIsSelectable(true);
        v.setPadding(0, 0, 0, t.dp(12));
        into.addView(v);
    }

    /** One rule file as it is on the device right now. */
    private void source(String name, String url, long updated) {
        title(name);
        String json = null;
        boolean official = Store.OFFICIAL_URL.equals(url);
        try {
            json = url == null ? Rules.bundledSites() : official ? store.officialRules() : store.sourceRules(url);
            if (json == null && official) json = Rules.bundledClearUrls();
        } catch (Exception ignored) { /* shown as missing */ }
        LinearLayout c = addCard(true);
        ui.row(c, getString(R.string.updated), url == null ? getString(R.string.with_app) : updated == 0 ? getString(R.string.bundled, Rules.BUNDLED_DATE) : when(updated), null);
        if (json == null) { ui.row(c, getString(R.string.no_file), "", null); return; }
        String sha = Hash.sha256(json);
        boolean verified = false;
        if (official && updated > 0) for (UpdateLog.Run run : UpdateLog.load(store)) for (UpdateLog.Result r : run.results()) verified |= r.verified() && r.sha().equals(sha);
        hash(c, url, sha, verified);
        para(page, getString(verified ? R.string.hash_verified_text : R.string.hash_local_text), t.muted);
    }

    private void updateNow() {
        updating = true;
        render();
        app.net.execute(() -> {
            UpdateLog.Run run = Net.updateRules(store, false);
            app.rulesChanged();
            app.main.post(() -> {
                updating = false;
                toast(run.failed().isEmpty() ? R.string.update_ok : R.string.update_failed);
                if (!isDestroyed()) render();
            });
            if (run.failed().isEmpty()) Icons.refresh(app, store);
        });
    }

    private void askNotify() {
        if (store.autoNotify() && android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        }
    }

    /** Two wheels, like an alarm clock. */
    private void pickTime() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER);
        NumberPicker h = wheel(23, store.autoMinute() / 60), m = wheel(59, store.autoMinute() % 60);
        TextView colon = ui.bold(":", 22);
        colon.setPadding(t.dp(12), 0, t.dp(12), 0);
        Ui.add(l, h, colon, m);
        dialog().setTitle(R.string.auto_time).setView(l).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, (d, i) -> {
            h.clearFocus();
            m.clearFocus();
            store.autoMinute(h.getValue() * 60 + m.getValue());
            AutoUpdate.reschedule(this, store);
            render();
        }).show();
    }

    private NumberPicker wheel(int max, int value) {
        NumberPicker n = new NumberPicker(this);
        n.setMinValue(0);
        n.setMaxValue(max);
        n.setFormatter(v -> String.format(Locale.ROOT, "%02d", v));
        n.setValue(value);
        n.setTextColor(t.fg);
        n.setTextSize(t.dp(22));
        n.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS); // wheel only, so no keyboard covers the buttons
        return n;
    }

    // Rules the user controls

    /** Kept while the system's file picker is in front. */
    private static boolean withHistory;

    private void backup() {
        title(getString(R.string.backup));
        LinearLayout c = addCard(false);
        c.addView(ui.bold(getString(R.string.backup_save), 16));
        para(c, getString(R.string.backup_save_text), t.muted);
        ui.toggle(c, getString(R.string.backup_history), withHistory, v -> withHistory = v);
        para(c, getString(R.string.backup_history_text), t.muted);
        c.addView(ui.button(getString(R.string.backup_save), true, () -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, "linksweeper-backup-" + java.time.LocalDate.now() + ".json");
            try { startActivityForResult(i, SAVE); } catch (android.content.ActivityNotFoundException e) { toast(R.string.backup_failed); }
        }), ui.margins(-1, -2, 0, 10, 0, 0));

        LinearLayout r = addCard(false);
        r.addView(ui.bold(getString(R.string.backup_restore), 16));
        para(r, getString(R.string.backup_restore_text), t.muted);
        r.addView(ui.button(getString(R.string.backup_pick), false, () -> {
            // Many file managers do not know .json, so any file can be picked; the content decides
            try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), OPEN); }
            catch (android.content.ActivityNotFoundException e) { toast(R.string.backup_unreadable); }
        }), ui.margins(-1, -2, 0, 10, 0, 0));

        if (store.undoTime() > 0) {
            LinearLayout u = addCard(true);
            ui.row(u, getString(R.string.backup_undo), when(store.undoTime()), () -> confirm(R.string.backup_undo_ask, R.string.backup_undo, () -> {
                try { store.undoRestore(); restored(); toast(R.string.backup_undone); } catch (Exception e) { toast(R.string.backup_unreadable); }
            }));
        }
        LinearLayout n = addCard(false);
        para(n, getString(R.string.backup_not), t.muted);
    }

    /** Everything that keeps a copy of a setting has to look again. */
    private void restored() {
        app.rulesChanged();
        app.pushExclusions();
        AutoUpdate.reschedule(this, store);
        dockLook = null;
    }

    private void writeBackup(Uri to) {
        app.work.execute(() -> {
            boolean ok = false;
            try {
                String text = store.backup(withHistory);
                try (java.io.OutputStream out = getContentResolver().openOutputStream(to, "wt")) { out.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
                ok = text.equals(readAll(to)); // read back, because a backup that cannot be read is worse than none
                Backup.read(text);
            } catch (Exception e) { ok = false; }
            boolean done = ok;
            app.main.post(() -> toast(done ? R.string.backup_saved : R.string.backup_failed));
        });
    }

    private String readAll(Uri from) throws java.io.IOException {
        try (java.io.InputStream in = getContentResolver().openInputStream(from)) {
            if (in == null) throw new java.io.IOException("no stream");
            java.io.ByteArrayOutputStream all = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) {
                all.write(b, 0, n);
                if (all.size() > 3 * Backup.MAX_SIZE) throw new java.io.IOException("too large");
            }
            return new String(all.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    /** Shows what is in the file first; nothing changes until the user agrees. */
    private void readBackup(Uri from) {
        app.work.execute(() -> {
            Backup.Data d = null;
            int problem = R.string.backup_unreadable;
            try { d = Backup.read(readAll(from)); }
            catch (Backup.Unusable e) { if (e.newer) problem = R.string.backup_newer; }
            catch (Exception | OutOfMemoryError ignored) { /* the same message */ }
            Backup.Data found = d;
            int why = problem;
            app.main.post(() -> {
                if (isDestroyed()) return;
                if (found == null) dialog().setMessage(why).setPositiveButton(R.string.got_it, null).show();
                else dialog().setTitle(R.string.backup_restore_ask).setMessage(contents(found)).setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.backup_restore, (x, i) -> {
                            try { store.restore(found); restored(); toast(R.string.backup_restored); } catch (Exception e) { toast(R.string.backup_unreadable); }
                            render();
                        }).show();
            });
        });
    }

    private String contents(Backup.Data d) {
        Map<String, Object> v = d.values();
        StringBuilder s = new StringBuilder(getString(R.string.backup_from, when(d.time()))).append("\n");
        String gap = getString(R.string.colon);
        s.append("\n").append(getString(R.string.custom)).append(gap).append(App.lines((String) v.getOrDefault("custom", "")).size());
        try {
            for (RuleShare.Group g : RuleShare.load((String) v.getOrDefault("shared", "[]"))) s.append("\n    ").append(getString(R.string.share_from, by(g.by()))).append(gap).append(g.rules().size());
        } catch (org.json.JSONException ignored) { /* checked when it was read */ }
        s.append("\n").append(getString(R.string.sources)).append(gap).append(d.size("sources"));
        try {
            org.json.JSONArray a = new org.json.JSONArray((String) v.getOrDefault("sources", "[]"));
            for (int i = 0; i < a.length(); i++) s.append("\n    ").append(a.getJSONObject(i).getString("url"));
        } catch (org.json.JSONException ignored) { /* checked when it was read */ }
        if (v.containsKey("excluded")) s.append("\n").append(getString(R.string.excluded)).append(gap).append(d.size("excluded"));
        s.append("\n").append(getString(R.string.trusted)).append(gap).append(d.size("trusted"));
        for (Object site : (Set<?>) v.getOrDefault("trusted", Set.of())) s.append("\n    ").append(site);
        s.append("\n").append(getString(R.string.auto_update)).append(gap).append(getResources().getStringArray(R.array.freqs)[index(FREQS, (String) v.getOrDefault("auto", "off"))]);
        s.append("\n").append(getString(R.string.stats_total)).append(gap).append(v.getOrDefault("total", 0));
        int links = 0;
        if (d.history() != null) try { links = new org.json.JSONArray(d.history()).length(); } catch (org.json.JSONException ignored) { /* checked */ }
        s.append("\n").append(getString(R.string.history)).append(gap).append(d.history() == null ? getString(R.string.backup_none) : String.valueOf(links));
        return s.append("\n\n").append(getString(R.string.backup_replace)).toString();
    }

    /** What the rules in use cover, built from the rules themselves. */
    private void coverage() {
        title(getString(R.string.cover));
        LinearLayout top = addCard(false);
        TextView count = ui.bold(getString(R.string.loading), 16);
        top.addView(count);
        para(top, getString(R.string.cover_text), t.muted);
        EditText find = field(top, getString(R.string.cover_find), "", 1);
        find.setSingleLine();
        LinearLayout pics = addCard(false);
        para(pics, getString(store.localMode() ? R.string.icons_local : R.string.icons_text), t.muted);
        TextView load = ui.button(getString(R.string.icons_load), false, null);
        load.setEnabled(false);
        load.setAlpha(.5f);
        pics.addView(load, ui.margins(-1, -2, 0, 8, 0, 0));
        ui.toggle(pics, getString(R.string.icons_auto), store.iconsWithRules(), store::iconsWithRules);
        LinearLayout lists = ui.column();
        page.addView(lists);
        Runnable screen = stack.peek();
        app.work.execute(() -> {
            List<Coverage.Site> all;
            Set<String> fresh = new HashSet<>();
            try {
                Rules rules = Rules.load(store.officialRules(), store.extraRules(), store.customRules(), store.sharedRules());
                all = Coverage.of(rules);
                for (UpdateLog.Run run : UpdateLog.load(store)) {
                    for (UpdateLog.Result r : run.results()) for (RuleDiff.Change c : r.changes()) { String n = Coverage.name(rules, c.site()); if (n != null) fresh.add(n); }
                    if (!fresh.isEmpty()) break; // only the newest update that changed something
                }
            } catch (Exception e) { all = List.of(); }
            List<Coverage.Site> sites = all;
            int have = 0;
            for (Coverage.Site s : sites) if (Icons.get(this, s.name()) != null) have++; // read here, off the main thread
            boolean loaded = have > sites.size() / 2;
            app.main.post(() -> {
                if (isDestroyed() || stack.peek() != screen) return;
                count.setText(getString(R.string.cover_count, sites.size(), store.officialTime() == 0 ? getString(R.string.bundled, Rules.BUNDLED_DATE) : when(store.officialTime())));
                if (loaded) { ((LinearLayout) pics.getParent()).removeView(pics); ((LinearLayout) lists.getParent()).addView(pics); }
                if (!store.localMode() && !iconsLoading) {
                    load.setEnabled(true);
                    load.setAlpha(1);
                    load.setOnClickListener(v -> { Haptics.press(); icons(load, Icons.wanted(sites), screen); });
                }
                int[] heads = {R.string.cover_own, R.string.cover_other, R.string.cover_hops};
                List<View[]> rows = new ArrayList<>();
                for (int k = 0; k < 3; k++) {
                    LinearLayout c = null;
                    for (Coverage.Site s : sites) if ((s.ownRule() ? 0 : s.onlyRedirects() ? 2 : 1) == k) {
                        if (c == null) { page = lists; c = addCard(false); page = (LinearLayout) lists.getParent(); c.addView(ui.text(getString(heads[k]), 13, t.muted), ui.margins(-1, -2, 0, 0, 0, 4)); }
                        View row = covered(s, fresh.contains(s.name()));
                        row.setOnClickListener(v -> {
                            Haptics.press();
                            listAt = ((ScrollView) lists.getParent().getParent()).getScrollY();
                            listFind = find.getText().toString();
                            go(() -> site(s));
                        });
                        row.setTag((s.name() + " " + ui.platformName(s.name())).toLowerCase(Locale.ROOT));
                        c.addView(row);
                        rows.add(new View[]{row, c});
                    }
                }
                find.addTextChangedListener(new android.text.TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                    @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                    @Override public void afterTextChanged(android.text.Editable e) {
                        String want = e.toString().trim().toLowerCase(Locale.ROOT);
                        Set<View> used = new HashSet<>();
                        for (View[] r : rows) {
                            boolean yes = ((String) r[0].getTag()).contains(want);
                            r[0].setVisibility(yes ? View.VISIBLE : View.GONE);
                            if (yes) used.add(r[1]);
                        }
                        for (View[] r : rows) r[1].setVisibility(used.contains(r[1]) ? View.VISIBLE : View.GONE);
                    }
                });
                if (!listFind.isEmpty()) find.setText(listFind);
                int at = listAt;
                if (at > 0) lists.post(() -> { if (lists.getParent() != null && lists.getParent().getParent() instanceof ScrollView v) v.scrollTo(0, at); });
                listFind = "";
                listAt = 0;
            });
        });
    }

    private boolean iconsLoading;
    /** Where the platform list was when a site was opened from it. */
    private int listAt;
    private String listFind = "";

    /** Everything the rules in use do for one site. Read from the rules each time, so an update shows up by itself. */
    private void site(Coverage.Site s) {
        String name = ui.platformName(s.name()), sep = getString(R.string.list_dot);
        title(name);
        LinearLayout body = ui.column();
        page.addView(body);
        Runnable screen = stack.peek();
        app.work.execute(() -> {
            Coverage.Detail d;
            int general;
            List<Object[]> changes = new ArrayList<>();
            Map<String, Integer> seen = new java.util.LinkedHashMap<>();
            try {
                Rules rules = Rules.load(store.officialRules(), store.extraRules(), store.customRules(), store.sharedRules());
                d = Coverage.detail(rules, s.name());
                general = Coverage.general(rules);
                for (UpdateLog.Run run : UpdateLog.load(store)) {
                    List<Object[]> items = new ArrayList<>();
                    for (UpdateLog.Result r : run.results()) for (RuleDiff.Change c : r.changes()) if (s.name().equals(Coverage.name(rules, c.site()))) items.add(new Object[]{r, c});
                    if (!items.isEmpty()) changes.add(new Object[]{run.time(), items});
                }
            } catch (Exception e) { return; }
            for (Store.Entry e : store.history()) if (s.name().equals(e.platform())) for (String n : e.removed().split(", ")) if (!n.isEmpty()) seen.merge(ui.itemName(n), 1, Integer::sum);
            Coverage.Detail detail = d;
            int all = general;
            app.main.post(() -> {
                if (isDestroyed() || stack.peek() != screen) return;
                LinearLayout whole = page;
                page = body;
                LinearLayout top = addCard(false);
                LinearLayout head = ui.line();
                head.addView(ui.platformIcon(s.name(), 44));
                LinearLayout.LayoutParams beside = Ui.weight(1);
                beside.setMargins(t.dp(14), 0, 0, 0);
                head.addView(ui.bold(getString(R.string.site_does), 16), beside);
                top.addView(head, ui.margins(-1, -2, 0, 4, 0, 6));
                for (Coverage.Keep k : detail.keeps()) {
                    String what = k.allowed().isEmpty() ? getString(R.string.site_all) : getString(R.string.site_keep, String.join(sep, k.allowed()));
                    para(top, getString(k.content() ? R.string.site_content : R.string.site_any, what) + (k.origin() == Coverage.Origin.MINE ? getString(R.string.site_mine) : ""), t.fg);
                }
                if (!detail.params().isEmpty()) para(top, getString(R.string.site_listed, detail.params().size()), t.fg);
                if (!detail.shortLinks().isEmpty()) para(top, getString(R.string.site_short, String.join(sep, detail.shortLinks())), t.fg);
                if (detail.unwraps()) para(top, getString(R.string.site_unwraps), t.fg);
                if (detail.cutsPath()) para(top, getString(R.string.site_path), t.fg);
                para(top, getString(R.string.site_general, all), t.muted);

                if (!detail.params().isEmpty()) {
                    LinearLayout c = addCard(false);
                    c.addView(ui.bold(getString(R.string.site_params), 16));
                    para(c, getString(R.string.site_params_text), t.muted);
                    Map<Kind, List<String>> by = new java.util.EnumMap<>(Kind.class);
                    for (Coverage.Param p : detail.params()) by.computeIfAbsent(Kind.of(p.name().replaceAll("[?*()]", "")), k -> new ArrayList<>()).add(p.name());
                    by.forEach((k, names) -> names(c, getString(Popup.meaning(k)) + " · " + names.size(), names));
                }
                if (!seen.isEmpty()) {
                    LinearLayout c = addCard(false);
                    c.addView(ui.bold(getString(R.string.site_seen), 16));
                    para(c, getString(R.string.site_seen_text), t.muted);
                    Map<Kind, List<String>> by = new java.util.EnumMap<>(Kind.class);
                    seen.forEach((n, times) -> by.computeIfAbsent(Kind.of(n), k -> new ArrayList<>()).add(times > 1 ? n + " ×" + times : n));
                    by.forEach((k, names) -> names(c, getString(Popup.meaning(k)), names));
                }
                LinearLayout u = addCard(false);
                u.addView(ui.bold(getString(R.string.site_changes), 16));
                if (changes.isEmpty()) para(u, getString(R.string.site_no_changes), t.muted);
                for (Object[] o : changes) {
                    @SuppressWarnings("unchecked") List<Object[]> items = (List<Object[]>) o[1];
                    int add = 0, del = 0;
                    for (Object[] i : items) { add += ((RuleDiff.Change) i[1]).added().size(); del += ((RuleDiff.Change) i[1]).removed().size(); }
                    ui.row(u, when((long) o[0]), "+" + add + "  −" + del, () -> go(() -> change(name, items, (long) o[0])));
                }
                if (s.ownRule()) para(u, getString(R.string.site_own_updates), t.muted);
                page = whole;
            });
        });
    }

    private void names(LinearLayout into, String head, List<String> names) {
        ui.divider(into);
        TextView h = ui.text(head, 13, t.muted);
        h.setPadding(0, t.dp(8), 0, t.dp(2));
        into.addView(h);
        TextView v = ui.mono(String.join("   ", names), 13.5f);
        v.setTextIsSelectable(true);
        v.setPadding(0, 0, 0, t.dp(8));
        into.addView(v);
    }

    private void icons(TextView button, List<Coverage.Site> wanted, Runnable screen) {
        iconsLoading = true;
        button.setEnabled(false);
        button.setText(getString(R.string.icons_loading, 0, wanted.size()));
        new Thread(() -> {
            int got = 0;
            try { got = Icons.load(app, store, wanted, n -> app.main.post(() -> button.setText(getString(R.string.icons_loading, n, wanted.size())))); }
            catch (InterruptedException ignored) { /* what arrived stays */ }
            int arrived = got;
            app.main.post(() -> {
                iconsLoading = false;
                if (isDestroyed()) return;
                Toast.makeText(this, arrived == 0 ? getString(R.string.icons_failed) : getString(R.string.icons_done, arrived), Toast.LENGTH_SHORT).show();
                if (stack.peek() == screen) render();
            });
        }, "icons").start();
    }

    private View covered(Coverage.Site s, boolean fresh) {
        LinearLayout l = ui.line();
        l.setPadding(0, t.dp(6), 0, t.dp(6));
        l.addView(ui.platformIcon(s.name(), 34));
        LinearLayout mid = ui.column();
        List<String> from = new ArrayList<>();
        if (s.ownRule()) from.add(getString(R.string.cover_from_own));
        if (s.official() > 0) from.add(getString(R.string.cover_from_n, "ClearURLs", s.official()));
        if (s.added() > 0) from.add(getString(R.string.cover_from_n, getString(R.string.sources), s.added()));
        if (s.custom()) from.add(getString(R.string.custom));
        if (s.onlyRedirects()) from.add(getString(R.string.cover_from_hop));
        Ui.add(mid, ui.bold(ui.platformName(s.name()), 15), ui.text(String.join(" · ", from), 12, t.muted));
        LinearLayout.LayoutParams p = Ui.weight(1);
        p.setMargins(t.dp(12), 0, t.dp(6), 0);
        l.addView(mid, p);
        if (fresh) l.addView(ui.chip(getString(R.string.cover_fresh)));
        ImageView more = ui.icon(R.drawable.ic_next, t.muted, 16);
        l.addView(more, ui.margins(-2, -2, 8, 0, 0, 0));
        l.setBackground(ui.press(null));
        return l;
    }

    private void sources() {
        title(getString(R.string.sources));
        para(page, getString(R.string.sources_text), t.muted);
        for (Store.Source s : store.sources()) {
            LinearLayout c = addCard(true);
            ui.toggle(c, Net.host(s.url()), s.enabled(), v -> { editSource(s.url(), v); app.rulesChanged(); });
            ui.row(c, getString(R.string.updated), when(s.updated()) + getString(R.string.list_sep) + getString(R.string.sites_n, s.sites()), () -> go(() -> source(Net.host(s.url()), s.url(), s.updated())));
            ui.row(c, getString(R.string.delete), "", () -> confirm(R.string.source_delete_ask, R.string.delete, () -> { editSource(s.url(), null); store.deleteSourceRules(s.url()); app.rulesChanged(); }));
        }
        LinearLayout c = addCard(false);
        c.addView(ui.bold(getString(R.string.source_add), 16));
        para(c, getString(R.string.source_warn), t.muted);
        EditText in = field(c, "https://example.com/rules.json", "", 1);
        TextView b = ui.button(getString(R.string.source_add), true, () -> addSource(in.getText().toString().trim()));
        if (store.localMode()) { b.setEnabled(false); b.setAlpha(.5f); }
        c.addView(b, ui.margins(-1, -2, 0, 10, 0, 0));
        if (store.localMode()) para(c, getString(R.string.source_offline), t.danger);
    }

    /** enabled = null removes the source. */
    private void editSource(String url, Boolean enabled) {
        List<Store.Source> l = store.sources();
        if (enabled == null) l.removeIf(s -> s.url().equals(url));
        else l.replaceAll(s -> s.url().equals(url) ? new Store.Source(url, enabled, s.updated(), s.sites()) : s);
        store.sources(l);
    }

    private void addSource(String url) {
        if (!url.startsWith("https://")) { toast(R.string.source_https); return; }
        for (Store.Source s : store.sources()) if (s.url().equals(url)) { toast(R.string.source_exists); return; }
        toast(R.string.net_updating);
        app.net.execute(() -> {
            try {
                Store.Source s = Net.fetchSource(url, store);
                List<Store.Source> l = store.sources();
                l.add(s);
                store.sources(l);
                app.rulesChanged();
                app.main.post(this::render);
            } catch (Exception e) { app.main.post(() -> toast(R.string.source_bad)); }
        });
    }

    private void custom() {
        title(getString(R.string.custom));
        LinearLayout c = addCard(false);
        para(c, getString(R.string.custom_text), t.muted);
        EditText in = field(c, "example.com: ref, share_*\nexample.org: keep id", store.customRules(), 8);
        c.addView(ui.button(getString(R.string.save), true, () -> { store.customRules(in.getText().toString()); app.rulesChanged(); toast(R.string.saved); }), ui.margins(-1, -2, 0, 10, 0, 0));
        LinearLayout s = addCard(true);
        ui.row(s, getString(R.string.share_out), "", () -> { store.customRules(in.getText().toString()); app.rulesChanged(); go(sharing()); });
        ui.row(s, getString(R.string.share_in), "", () -> { store.customRules(in.getText().toString()); app.rulesChanged(); go(this::taking); });
        for (RuleShare.Group g : store.shared()) {
            LinearLayout o = addCard(true);
            ui.toggle(o, getString(R.string.share_from, by(g.by())), g.on(), v -> { store.shared(g.by(), v, g.rules()); app.rulesChanged(); });
            ui.row(o, getString(R.string.share_n, g.rules().size()), when(g.time()), () -> go(() -> {
                title(getString(R.string.share_from, by(g.by())));
                para(page, getString(R.string.share_unchecked), t.muted);
                LinearLayout all = addCard(false);
                for (RuleShare.Rule r : g.rules()) Ui.add(all, ui.bold(r.host(), 15), ui.text(meaning(r), 13, t.muted));
            }));
            ui.row(o, getString(R.string.delete), "", () -> confirm(R.string.share_delete, R.string.delete, () -> { store.shared(g.by(), false, null); app.rulesChanged(); }));
        }
    }

    private String by(String name) { return name.isEmpty() ? getString(R.string.share_nobody) : name; }

    /** The rule in words, so that nobody has to know the notation to judge it. */
    private String meaning(RuleShare.Rule r) {
        String names = String.join(", ", r.names());
        return r.all() ? getString(R.string.share_all) : getString(r.keep() ? R.string.share_keep : R.string.share_remove, names);
    }

    private void pick(LinearLayout into, List<RuleShare.Rule> rules, Set<RuleShare.Rule> chosen) {
        for (RuleShare.Rule r : rules) {
            android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder(r.host()).append("\n").append(meaning(r));
            s.setSpan(new android.text.style.RelativeSizeSpan(.85f), r.host().length(), s.length(), 0);
            s.setSpan(new android.text.style.ForegroundColorSpan(r.all() ? t.danger : t.muted), r.host().length(), s.length(), 0);
            View v = ui.toggle(into, s, chosen.contains(r), on -> { if (on) chosen.add(r); else chosen.remove(r); });
            v.setPadding(0, t.dp(6), 0, t.dp(6));
        }
    }

    private Runnable sharing() {
        RuleShare.File mine = RuleShare.parse(store.customRules());
        Set<RuleShare.Rule> chosen = new java.util.LinkedHashSet<>(mine.rules());
        return () -> {
            title(getString(R.string.share_out));
            LinearLayout c = addCard(false);
            if (mine.rules().isEmpty()) { para(c, getString(R.string.share_empty), t.muted); return; }
            para(c, getString(R.string.share_out_text), t.muted);
            EditText name = field(c, getString(R.string.share_name), signature, 1);
            name.setSingleLine();
            LinearLayout l = addCard(true);
            pick(l, mine.rules(), chosen);
            if (mine.skipped() > 0) para(page, getString(R.string.share_left, mine.skipped()), t.muted);
            LinearLayout b = addCard(false);
            java.util.function.Consumer<Runnable> ready = then -> {
                if (chosen.isEmpty()) { toast(R.string.share_none); return; }
                signature = RuleShare.name(name.getText().toString());
                outgoing = RuleShare.write(signature, mine.rules().stream().filter(chosen::contains).toList());
                then.run();
            };
            b.addView(ui.button(getString(R.string.share_file), true, () -> ready.accept(() -> {
                try { startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE, "linksweeper-rules.txt"), RULES_SAVE); }
                catch (android.content.ActivityNotFoundException e) { toast(R.string.backup_failed); }
            })), ui.margins(-1, -2, 0, 0, 0, 0));
            b.addView(ui.button(getString(R.string.share_send), false, () -> ready.accept(() ->
                    startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, outgoing), null)))), ui.margins(-1, -2, 0, 10, 0, 0));
        };
    }

    private void taking() {
        title(getString(R.string.share_in));
        LinearLayout c = addCard(false);
        para(c, getString(R.string.share_in_text), t.muted);
        c.addView(ui.button(getString(R.string.backup_pick), true, () -> {
            try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), RULES_OPEN); }
            catch (android.content.ActivityNotFoundException e) { toast(R.string.backup_unreadable); }
        }), ui.margins(-1, -2, 0, 10, 0, 0));
        LinearLayout p = addCard(false);
        p.addView(ui.bold(getString(R.string.share_paste), 16));
        EditText in = field(p, "# by: Ann\nexample.com: ref, share_*", "", 5);
        p.addView(ui.button(getString(R.string.share_look), false, () -> incoming(in.getText().toString())), ui.margins(-1, -2, 0, 10, 0, 0));
        para(page, getString(R.string.share_unchecked), t.muted);
    }

    /** Shows every rule before any of them counts. */
    private void incoming(String text) {
        RuleShare.File f = RuleShare.parse(text);
        if (f.rules().isEmpty()) { dialog().setMessage(R.string.share_nothing).setPositiveButton(R.string.got_it, null).show(); return; }
        Set<RuleShare.Rule> chosen = new java.util.LinkedHashSet<>();
        for (RuleShare.Rule r : f.rules()) if (!r.all()) chosen.add(r);
        go(() -> {
            title(getString(R.string.share_from, by(f.by())));
            LinearLayout w = addCard(false);
            w.addView(ui.bold(getString(R.string.share_found, f.rules().size()), 16));
            para(w, getString(R.string.share_unchecked), t.muted);
            if (f.skipped() > 0) para(w, getString(R.string.share_left, f.skipped()), t.danger);
            boolean again = store.shared().stream().anyMatch(g -> g.by().equals(f.by()));
            if (again) para(w, getString(R.string.share_again, by(f.by())), t.danger);
            pick(addCard(true), f.rules(), chosen);
            LinearLayout b = addCard(false);
            b.addView(ui.button(getString(R.string.share_take), true, () -> {
                if (chosen.isEmpty()) { toast(R.string.share_none); return; }
                if (!again && store.shared().size() >= RuleShare.MOST_GROUPS) { toast(R.string.share_full); return; }
                store.shared(f.by(), true, f.rules().stream().filter(chosen::contains).toList());
                app.rulesChanged();
                toast(R.string.share_taken);
                stack.pop(); // this page
                if (stack.size() > 2) stack.pop(); // the page before, so that the new rules are in view
                render();
            }), ui.margins(-1, -2, 0, 0, 0, 0));
        });
    }

    private List<ResolveInfo> launchers() {
        return getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    }

    private int installedExcluded() {
        Set<String> found = new HashSet<>(), ex = store.excluded();
        for (ResolveInfo r : launchers()) if (ex.contains(r.activityInfo.packageName)) found.add(r.activityInfo.packageName);
        return found.size();
    }

    private void excluded() {
        title(getString(R.string.excluded));
        para(page, getString(R.string.excluded_text), t.muted);
        LinearLayout c = addCard(true);
        c.addView(ui.text(getString(R.string.loading), 14, t.muted));
        Runnable screen = stack.peek();
        app.work.execute(() -> {
            PackageManager pm = getPackageManager();
            Map<String, String> apps = new TreeMap<>(java.text.Collator.getInstance());
            Set<String> ex = store.excluded();
            for (ResolveInfo r : launchers()) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(getPackageName())) apps.put((ex.contains(pkg) ? "\u0000" : "") + r.activityInfo.applicationInfo.loadLabel(pm) + "\n" + pkg, pkg);
            }
            app.main.post(() -> {
                if (stack.peek() != screen) return;
                c.removeAllViews();
                List<Map.Entry<String, String>> sorted = new ArrayList<>(apps.entrySet());
                sorted.sort((a, b) -> Boolean.compare(ex.contains(b.getValue()), ex.contains(a.getValue())));
                for (Map.Entry<String, String> e : sorted) {
                    String label = e.getKey().replace("\u0000", "");
                    ui.toggle(c, label.substring(0, label.lastIndexOf('\n')), ex.contains(e.getValue()), v -> {
                        Set<String> now = new HashSet<>(store.excluded());
                        if (v) now.add(e.getValue()); else now.remove(e.getValue());
                        store.excluded(now);
                        app.pushExclusions();
                    });
                }
            });
        });
    }
}
