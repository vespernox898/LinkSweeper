package app.linksweeper;

import android.content.Context;
import android.content.SharedPreferences;
import app.linksweeper.core.RuleShare;
import app.linksweeper.core.Backup;
import app.linksweeper.core.Kind;
import app.linksweeper.core.LinkResult;
import app.linksweeper.core.Removed;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Everything the app remembers. All of it stays in private app storage, and backup is off. */
final class Store {
    static final String OFFICIAL_URL = "https://rules2.clearurls.xyz/data.minify.json";
    static final String OFFICIAL_HASH = "https://rules2.clearurls.xyz/rules.minify.hash";
    private static final int MAX_HISTORY = 500;
    /** Password managers are left alone from the start. */
    private static final Set<String> DEFAULT_EXCLUDED = Set.of("com.x8bit.bitwarden", "com.artemchep.keyguard", "com.onepassword.android",
            "com.agilebits.onepassword", "com.lastpass.lpandroid", "com.dashlane", "org.keepassxc", "keepass2android.keepass2android",
            "com.kunzisoft.keepass.libre", "com.kunzisoft.keepass.free", "proton.android.pass", "com.google.android.apps.authenticator2",
            "com.beemdevelopment.aegis", "com.azure.authenticator");

    record Entry(long time, String url, String host, String platform, int count, boolean partial, String removed) { }
    record Source(String url, boolean enabled, long updated, int sites) { }

    /** What this app last put on the clipboard, so it does not react to itself. Memory only. */
    private volatile String lastWritten;
    private volatile long writtenAt;

    void wrote(String text) { writtenAt = android.os.SystemClock.elapsedRealtime(); lastWritten = text; }

    /** Only for a moment: the same text copied later on is a copy like any other. */
    boolean justWrote(String text) { return text.equals(lastWritten) && android.os.SystemClock.elapsedRealtime() - writtenAt < 3000; }

    private final SharedPreferences p;
    private final File dir;

    Store(Context c) {
        p = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
        dir = c.getFilesDir();
    }

    // Settings
    String style() {
        String s = p.getString("style", "glass");
        return s.equals(Theme.CHARACTER) && Puppet.pack(App.get) == null ? "gravity" : s; // a backup may name a character that is not here
    }
    void style(String v) { put("style", v); }
    /** Where the popup appears: "island", "top" or "bottom"; empty until the user picks one. */
    int linksTotalToday() { int n = 0; for (int v : linksToday().values()) n += v; return n; }
    /** The unlocked supporter tier, 0 to 3. Only icons depend on it, and it is not part of a backup. */
    int supporter() { return p.getInt("supporter", 0); }
    void supporter(int v) { p.edit().putInt("supporter", v).apply(); }
    int glow() { return p.getInt("glow", 0); }
    void glow(int v) { p.edit().putInt("glow", v).apply(); }
    boolean vivid() { return p.getBoolean("vivid", false); }
    void vivid(boolean v) { p.edit().putBoolean("vivid", v).apply(); }
    /** Minutes until a link copied here is cleared from the clipboard; 0 leaves it. */
    int clearAfter() { return p.getInt("clearAfter", 0); }
    void clearAfter(int v) { p.edit().putInt("clearAfter", v).apply(); }
    /** Statistics over time: 0 bars, 1 line, 2 area. */
    int chart() { return p.getInt("chart", 0); }
    void chart(int v) { p.edit().putInt("chart", v).apply(); }
    /** Shares by platform: 0 ring, 1 bars. */
    int share() { return p.getInt("share", 0); }
    void share(int v) { p.edit().putInt("share", v).apply(); }
    /** The version whose news the user has seen; a new install starts with its own. */
    boolean news() {
        int seen = p.getInt("seenVersion", 0);
        if (seen == 0) newsSeen();
        return seen != 0 && seen < BuildConfig.VERSION_CODE;
    }
    void newsSeen() { p.edit().putInt("seenVersion", BuildConfig.VERSION_CODE).apply(); }
    String place() { return p.getString("place", ""); }
    void place(String v) { put("place", v); }
    String night() { return p.getString("night", "system"); }
    void night(String v) { put("night", v); }
    /** Raise when the disclosure changes in a way that matters, so users are asked again. */
    static final int CONSENT = 1;
    boolean asked() { return p.getInt("asked", 0) >= CONSENT; }
    boolean consented() { return p.getInt("consent", 0) >= CONSENT; }
    long consentTime() { return p.getLong("consentTime", 0); }
    void consent(boolean yes) {
        p.edit().putInt("asked", CONSENT).putInt("consent", yes ? CONSENT : 0).putLong("consentTime", yes ? System.currentTimeMillis() : 0).apply();
    }
    /** The main switch. Off ends the listener, so nothing reads the clipboard. */
    boolean paused() { return p.getBoolean("paused", false); }
    void paused(boolean v) { put("paused", v); }
    /** When copied text was last looked at; the text itself is not kept. */
    long checkedAt() { return p.getLong("checkedAt", 0); }
    void checkedNow() { p.edit().putLong("checkedAt", System.currentTimeMillis()).apply(); }
    /** The listener is started through su instead of Shizuku. */
    boolean root() { return p.getBoolean("root", false); }
    void root(boolean v) { put("root", v); }
    int rootPid() { return p.getInt("rootPid", 0); }
    /** Kept with the start of the phone and the version, because a process number means nothing after either changes. */
    void rootPid(int pid) { p.edit().putInt("rootPid", pid).putString("rootMark", mark()).apply(); }
    boolean rootListener() { return mark().equals(p.getString("rootMark", "")); }
    private static String mark() { return BuildConfig.VERSION_CODE + "/" + android.provider.Settings.Global.getInt(App.get.getContentResolver(), android.provider.Settings.Global.BOOT_COUNT, 0); }
    boolean active() { return consented() && !paused(); }
    boolean localMode() { return p.getBoolean("local", false); }
    void localMode(boolean v) { put("local", v); }
    boolean keepHistory() { return p.getBoolean("history", true); }
    void keepHistory(boolean v) { put("history", v); }
    boolean showStats() { return p.getBoolean("stats", true); }
    void showStats(boolean v) { put("stats", v); }
    boolean keepText() { return p.getBoolean("keepText", false); }
    void keepText(boolean v) { put("keepText", v); }
    int historyDays() { return p.getInt("days", 7); }
    void historyDays(int v) { p.edit().putInt("days", v).apply(); }
    Set<String> excluded() { return p.getStringSet("excluded", DEFAULT_EXCLUDED); }
    void excluded(Set<String> v) { p.edit().putStringSet("excluded", v).apply(); }
    int haptics() { return p.getInt("haptics", Haptics.LIGHT); }
    void haptics(int v) { p.edit().putInt("haptics", v).apply(); }
    /** Sites the user no longer wants to be warned about. */
    Set<String> trusted() { return p.getStringSet("trusted", Set.of()); }
    void trusted(Set<String> v) { p.edit().putStringSet("trusted", v).apply(); }
    /** Platforms whose links are cleaned without a tap. Empty unless the user adds some. */
    Set<String> automatic() { return p.getStringSet("automatic", Set.of()); }
    void automatic(Set<String> v) { p.edit().putStringSet("automatic", v).apply(); }
    String customRules() { return p.getString("custom", ""); }
    void customRules(String v) { put("custom", v); }

    /** Rules taken over from other people, one group for each of them. */
    List<RuleShare.Group> shared() {
        try { return new ArrayList<>(RuleShare.load(p.getString("shared", "[]"))); } catch (JSONException e) { return new ArrayList<>(); }
    }
    void shared(List<RuleShare.Group> v) { put("shared", RuleShare.store(v)); }
    /** Replaces what this person shared before; null rules remove the group. */
    void shared(String by, boolean on, List<RuleShare.Rule> rules) {
        List<RuleShare.Group> l = shared();
        long time = System.currentTimeMillis();
        for (RuleShare.Group g : l) if (g.by().equals(by) && g.rules().equals(rules)) time = g.time();
        l.removeIf(g -> g.by().equals(by));
        if (rules != null) l.add(0, new RuleShare.Group(by, on, time, rules));
        shared(l);
    }
    List<String> sharedRules() {
        List<String> out = new ArrayList<>();
        for (RuleShare.Group g : shared()) if (g.on()) out.add(g.text());
        return out;
    }

    // Scheduled rule updates: "off", "day", "week" or "month", at a minute of the day
    String autoUpdate() { return p.getString("auto", "off"); }
    void autoUpdate(String v) { put("auto", v); }
    int autoMinute() { return p.getInt("autoMinute", 8 * 60); }
    void autoMinute(int v) { p.edit().putInt("autoMinute", v).apply(); }
    boolean iconsWithRules() { return p.getBoolean("iconsWithRules", true); }
    void iconsWithRules(boolean v) { put("iconsWithRules", v); }
    boolean autoNotify() { return p.getBoolean("autoNotify", true); }
    void autoNotify(boolean v) { put("autoNotify", v); }
    long autoNext() { return p.getLong("autoNext", 0); }
    void autoNext(long v) { p.edit().putLong("autoNext", v).apply(); }

    // Network log: the last time and the reason, so the claim on screen can be checked
    long netTime() { return p.getLong("netTime", 0); }
    String netHost() { return p.getString("netHost", ""); }
    void networkUsed(String host) { p.edit().putLong("netTime", System.currentTimeMillis()).putString("netHost", host).apply(); }

    // Rules
    String officialRules() { return read("official.json"); }
    /** Back to the copy that came with the app. */
    @android.annotation.SuppressLint("ApplySharedPref")
    void dropOfficialRules() { new File(dir, "official.json").delete(); p.edit().remove("officialTime").commit(); }
    long officialTime() { return p.getLong("officialTime", 0); }
    void officialRules(String json) throws Exception { write("official.json", json); p.edit().putLong("officialTime", System.currentTimeMillis()).apply(); }

    List<Source> sources() {
        List<Source> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString("sources", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Source(o.getString("url"), o.getBoolean("on"), o.getLong("t"), o.getInt("n")));
            }
        } catch (JSONException ignored) { /* treated as empty */ }
        return out;
    }

    void sources(List<Source> list) {
        JSONArray a = new JSONArray();
        try {
            for (Source s : list) a.put(new JSONObject().put("url", s.url).put("on", s.enabled).put("t", s.updated).put("n", s.sites));
        } catch (JSONException ignored) { return; }
        put("sources", a.toString());
    }

    /** Written at once, because the process ends right after. */
    @android.annotation.SuppressLint("ApplySharedPref")
    void disableSources() {
        List<Source> off = new ArrayList<>();
        for (Source s : sources()) off.add(new Source(s.url, false, s.updated, s.sites));
        sources(off);
        p.edit().commit();
    }

    void sourceRules(String url, String json) throws Exception { write(name(url), json); }
    String sourceRules(String url) { return read(name(url)); }
    String updateLog() { return read("updates.json"); }
    void updateLog(String json) throws Exception { write("updates.json", json); }
    boolean updateSeen() { return p.getBoolean("updateSeen", true); }
    void updateSeen(boolean v) { put("updateSeen", v); }
    void deleteSourceRules(String url) { new File(dir, name(url)).delete(); }

    List<String> extraRules() {
        List<String> out = new ArrayList<>();
        for (Source s : sources()) {
            String json = s.enabled ? read(name(s.url)) : null;
            if (json != null) out.add(json);
        }
        return out;
    }

    private static String name(String url) { return "source-" + Integer.toHexString(url.hashCode()) + ".json"; }

    // Statistics: counted only when the user takes a cleaned link
    void record(List<LinkResult> links) {
        SharedPreferences.Editor e = p.edit();
        int items = 0, cleaned = 0;
        int[] groups = new int[Kind.Group.values().length];
        Map<String, Integer> platforms = new LinkedHashMap<>();
        List<Entry> entries = new ArrayList<>();
        for (LinkResult l : links) {
            if (l.status() != LinkResult.Status.CLEANED) continue;
            cleaned++;
            items += l.removed().size();
            for (Removed r : l.removed()) groups[r.kind().group.ordinal()]++;
            String name = l.platform() == null ? l.host() : l.platform();
            platforms.merge(name, l.removed().size(), Integer::sum);
            entries.add(new Entry(System.currentTimeMillis(), l.cleaned(), l.host(), name, l.removed().size(), !l.keptIds().isEmpty(),
                    l.removed().stream().map(Removed::name).distinct().limit(12).collect(java.util.stream.Collectors.joining(", "))));
        }
        String today = LocalDate.now().toString();
        Map<String, Integer> count = linksToday();
        JSONObject perDay = linksByDay();
        for (Entry x : entries) count.merge(x.platform(), 1, Integer::sum);
        e.putString("links_day", today).putString("links_today", new JSONObject(count).toString());
        e.putInt("total", total() + items).putInt("links", links() + cleaned)
                .putInt("today", today() + items).putString("day", today);
        for (int i = 0; i < groups.length; i++) e.putInt("g" + i, group(i) + groups[i]);
        try {
            JSONObject o = new JSONObject(p.getString("platforms", "{}"));
            for (Map.Entry<String, Integer> m : platforms.entrySet()) o.put(m.getKey(), o.optInt(m.getKey()) + m.getValue());
            e.putString("platforms", o.toString());
            // Counts per day and platform, so charts can be added later. One year at most.
            JSONObject days = new JSONObject(p.getString("days_by_platform", "{}"));
            JSONObject day = days.optJSONObject(today);
            if (day == null) days.put(today, day = new JSONObject());
            for (Map.Entry<String, Integer> m : platforms.entrySet()) day.put(m.getKey(), day.optInt(m.getKey()) + m.getValue());
            String oldest = LocalDate.now().minusYears(1).toString();
            for (java.util.Iterator<String> it = days.keys(); it.hasNext(); ) if (it.next().compareTo(oldest) < 0) it.remove();
            e.putString("days_by_platform", days.toString());
            JSONObject mine = perDay.optJSONObject(today);
            if (mine == null) perDay.put(today, mine = new JSONObject());
            for (Entry x : entries) mine.put(x.platform(), mine.optInt(x.platform()) + 1);
            for (java.util.Iterator<String> it = perDay.keys(); it.hasNext(); ) if (it.next().compareTo(oldest) < 0) it.remove();
            e.putString("links_by_day", perDay.toString());
            // The same per day for the four groups, with the number of links last; and today's items per hour
            JSONObject kinds = new JSONObject(p.getString("days_by_group", "{}"));
            int[] sums = ints(kinds.optJSONArray(today), groups.length + 1);
            for (int i = 0; i < groups.length; i++) sums[i] += groups[i];
            sums[groups.length] += cleaned;
            kinds.put(today, new JSONArray(sums));
            for (java.util.Iterator<String> it = kinds.keys(); it.hasNext(); ) if (it.next().compareTo(oldest) < 0) it.remove();
            e.putString("days_by_group", kinds.toString());
            int[] hours = hours();
            hours[java.time.LocalTime.now().getHour()] += items;
            e.putString("hours", new JSONArray(hours).toString());
        } catch (JSONException ignored) { /* keep the other counters */ }
        e.apply();
        if (keepHistory()) {
            List<Entry> all = history();
            all.addAll(0, entries);
            saveHistory(all);
        }
    }

    /** How many links were cleaned today, per platform. */
    Map<String, Integer> linksToday() {
        Map<String, Integer> m = new LinkedHashMap<>();
        LocalDate now = LocalDate.now();
        if (now.toString().equals(p.getString("links_day", ""))) try {
            JSONObject o = new JSONObject(p.getString("links_today", "{}"));
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); m.put(k, o.optInt(k)); }
            return m;
        } catch (JSONException ignored) { /* counted from the history instead */ }
        for (Entry x : history()) if (java.time.Instant.ofEpochMilli(x.time()).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(now)) m.merge(x.platform(), 1, Integer::sum);
        return m;
    }

    /** Links per day and platform. Versions before this was counted left it to the history. */
    private JSONObject linksByDay() {
        String kept = p.getString("links_by_day", null);
        try {
            if (kept != null) return new JSONObject(kept);
            JSONObject o = new JSONObject();
            for (Entry x : history()) {
                String d = java.time.Instant.ofEpochMilli(x.time()).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
                JSONObject day = o.optJSONObject(d);
                if (day == null) o.put(d, day = new JSONObject());
                day.put(x.platform(), day.optInt(x.platform()) + 1);
            }
            return o;
        } catch (JSONException e) { return new JSONObject(); }
    }

    /** How much a platform hides in its links. */
    record Rank(String platform, int items, int links) { float average() { return items / (float) links; } }

    /** Platforms by the average number of items per link, most first. days as in {@link #period}. */
    List<Rank> ranking(int days) {
        Map<String, int[]> m = new LinkedHashMap<>();
        try {
            JSONObject items = new JSONObject(p.getString("days_by_platform", "{}")), links = linksByDay();
            LocalDate now = LocalDate.now();
            for (int back = 0; back < (days == 0 ? 366 : days); back++) {
                String d = now.minusDays(back).toString();
                JSONObject a = items.optJSONObject(d), b = links.optJSONObject(d);
                if (a == null || b == null) continue;
                for (java.util.Iterator<String> it = b.keys(); it.hasNext(); ) {
                    String k = it.next();
                    if (a.optInt(k) == 0 || b.optInt(k) <= 0) continue;
                    int[] sum = m.computeIfAbsent(k, x -> new int[2]);
                    sum[0] += a.optInt(k);
                    sum[1] += b.optInt(k);
                }
            }
        } catch (JSONException ignored) { /* shown as empty */ }
        List<Rank> out = new ArrayList<>();
        m.forEach((k, v) -> out.add(new Rank(k, v[0], v[1])));
        out.sort((a, b) -> Float.compare(b.average(), a.average()));
        return out;
    }

    int total() { return p.getInt("total", 0); }
    int links() { return p.getInt("links", 0); }
    int today() { return LocalDate.now().toString().equals(p.getString("day", "")) ? p.getInt("today", 0) : 0; }
    int group(int i) { return p.getInt("g" + i, 0); }

    List<Map.Entry<String, Integer>> topPlatforms() {
        Map<String, Integer> m = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(p.getString("platforms", "{}"));
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); m.put(k, o.getInt(k)); }
        } catch (JSONException ignored) { /* empty */ }
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        return l;
    }

    void clearStats() {
        SharedPreferences.Editor e = p.edit().putString("links_day", LocalDate.now().toString()).remove("links_today").remove("total").remove("links").remove("today").remove("day").remove("platforms").remove("days_by_platform").remove("days_by_group").putString("links_by_day", "{}").remove("hours");
        for (int i = 0; i < Kind.Group.values().length; i++) e.remove("g" + i);
        e.apply();
        dropUndo();
    }

    private static int[] ints(JSONArray a, int n) {
        int[] out = new int[n];
        for (int i = 0; a != null && i < n; i++) out[i] = a.optInt(i);
        return out;
    }

    /** Today's items for each hour. */
    int[] hours() {
        if (!LocalDate.now().toString().equals(p.getString("day", ""))) return new int[24];
        try { return ints(new JSONArray(p.getString("hours", "[]")), 24); } catch (JSONException e) { return new int[24]; }
    }

    /** Numbers for one period: per platform (largest first), per group, links, and bars for the chart. */
    record Period(int items, int links, int[] groups, List<Map.Entry<String, Integer>> platforms, int[] bars) { }

    /** days = 1, 7 or 30; 0 means everything since the app was installed, with one bar per month. */
    Period period(int days) {
        int n = Kind.Group.values().length;
        int[] groups = new int[n], bars = new int[days == 0 ? 12 : days];
        if (days == 0) for (int i = 0; i < n; i++) groups[i] = group(i);
        Map<String, Integer> platforms = new LinkedHashMap<>();
        int items = 0, links = 0;
        LocalDate now = LocalDate.now();
        try {
            JSONObject byPlatform = new JSONObject(p.getString("days_by_platform", "{}")), byGroup = new JSONObject(p.getString("days_by_group", "{}"));
            for (int back = 0; back < (days == 0 ? 366 : days); back++) {
                LocalDate d = now.minusDays(back);
                JSONObject day = byPlatform.optJSONObject(d.toString());
                if (day == null) continue;
                int sum = 0;
                for (java.util.Iterator<String> it = day.keys(); it.hasNext(); ) { String k = it.next(); sum += day.optInt(k); platforms.merge(k, day.optInt(k), Integer::sum); }
                items += sum;
                int slot = days > 0 ? days - 1 - back : 11 - (int) (java.time.temporal.ChronoUnit.MONTHS.between(d.withDayOfMonth(1), now.withDayOfMonth(1)));
                if (slot >= 0) bars[slot] += sum;
                if (days == 0) continue;
                int[] g = ints(byGroup.optJSONArray(d.toString()), n + 1);
                for (int i = 0; i < n; i++) groups[i] += g[i];
                links += g[n];
            }
        } catch (JSONException ignored) { /* shown as empty */ }
        if (days == 0) return new Period(total(), links(), groups, topPlatforms(), bars);
        List<Map.Entry<String, Integer>> l = new ArrayList<>(platforms.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        return new Period(items, links, groups, l, days == 1 ? hours() : bars);
    }

    /** Close to each platform's own colour where that keeps them apart: YouTube and Xiaohongshu are both red, so one is orange. */
    private static final Map<String, Integer> USUAL = Map.ofEntries(Map.entry("Zhihu", 0), Map.entry("YouTube", 1), Map.entry("Douyin", 2), Map.entry("TikTok", 2), Map.entry("Bilibili", 4),
            Map.entry("Xiaohongshu", 7), Map.entry("Weibo", 3), Map.entry("Taobao", 1), Map.entry("JD", 7), Map.entry("Douban", 5), Map.entry("Spotify", 5), Map.entry("Instagram", 6));
    private static final int COLOURS = 8;

    /** A platform keeps its colour in every period and after every restart, whatever its rank. */
    synchronized int colour(String platform) {
        try {
            JSONObject o = new JSONObject(p.getString("colours", "{}"));
            if (o.has(platform)) return Math.floorMod(o.getInt(platform), COLOURS);
            int[] used = new int[COLOURS];
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) used[Math.floorMod(o.optInt(it.next()), COLOURS)]++;
            int best = USUAL.getOrDefault(platform, 0);
            for (int i = 0; i < COLOURS; i++) if (used[i] < used[best]) best = i;
            p.edit().putString("colours", o.put(platform, best).toString()).apply();
            return best;
        } catch (JSONException e) { return USUAL.getOrDefault(platform, 0); }
    }

    /** Gives a platform a colour; whichever of the shown ones had it takes the old colour, so they stay different. */
    synchronized void colour(String platform, int slot, List<String> shown) {
        int old = colour(platform);
        try {
            JSONObject o = new JSONObject(p.getString("colours", "{}"));
            for (String s : shown) if (o.optInt(s, -1) == slot) o.put(s, old);
            p.edit().putString("colours", o.put(platform, slot).toString()).apply();
        } catch (JSONException ignored) { /* stays as it was */ }
    }

    // History: cleaned links only
    synchronized List<Entry> history() {
        List<Entry> out = new ArrayList<>();
        String json = read("history.json");
        if (json != null) try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Entry(o.getLong("t"), o.getString("u"), o.getString("h"), o.getString("p"), o.getInt("n"), o.optBoolean("k"), o.optString("r")));
            }
        } catch (JSONException ignored) { /* treated as empty */ }
        return out;
    }

    synchronized void saveHistory(List<Entry> list) {
        long oldest = historyDays() == 0 ? 0 : System.currentTimeMillis() - historyDays() * 86_400_000L;
        JSONArray a = new JSONArray();
        try {
            for (Entry e : list) if (e.time >= oldest && a.length() < MAX_HISTORY) {
                a.put(new JSONObject().put("t", e.time).put("u", e.url).put("h", e.host).put("p", e.platform).put("n", e.count).put("k", e.partial).put("r", e.removed));
            }
            if (a.length() == 0) new File(dir, "history.json").delete();
            else write("history.json", a.toString());
        } catch (Exception ignored) { /* nothing else depends on it */ }
    }

    void pruneHistory() { undoTime(); saveHistory(history()); }
    void clearHistory() { dropUndo(); saveHistory(Collections.emptyList()); }

    // Backup
    private static final String UNDO = "undo.json";
    private static final long UNDO_FOR = 86_400_000L;

    synchronized String backup(boolean withHistory) {
        String h = withHistory ? read("history.json") : null;
        return Backup.write(p.getAll(), withHistory && h == null ? "[]" : h, System.currentTimeMillis());
    }

    /** Replaces settings, rules and counts. What was there before is kept for a day, so it can be taken back. */
    synchronized void restore(Backup.Data d) throws Exception {
        write(UNDO, backup(true));
        apply(d, false);
    }

    synchronized void undoRestore() throws Exception {
        apply(Backup.read(read(UNDO)), true);
        dropUndo();
    }

    /** When the last restore happened, or 0 if it can no longer be taken back. */
    synchronized long undoTime() {
        File f = new File(dir, UNDO);
        if (!f.exists()) return 0;
        long age = System.currentTimeMillis() - f.lastModified();
        if (age >= 0 && age < UNDO_FOR) return f.lastModified();
        dropUndo();
        return 0;
    }

    /** Also removes rule files that no source in the list uses any more. */
    private synchronized void dropUndo() {
        if (!new File(dir, UNDO).delete()) return;
        Set<String> used = new java.util.HashSet<>();
        for (Source s : sources()) used.add(name(s.url));
        File[] all = dir.listFiles((d, n) -> n.startsWith("source-") && n.endsWith(".json") && !used.contains(n));
        if (all != null) for (File f : all) f.delete();
    }

    /** One commit, so it is either all there or not at all. */
    @android.annotation.SuppressLint("ApplySharedPref")
    private void apply(Backup.Data d, boolean exact) throws Exception {
        boolean local = localMode();
        Map<String, Source> known = new LinkedHashMap<>();
        for (Source s : sources()) known.put(s.url, s);
        SharedPreferences.Editor e = p.edit();
        for (String k : Backup.keys()) {
            Object v = d.values().get(k);
            if (v == null) e.remove(k);
            else if (v instanceof Boolean b) e.putBoolean(k, b);
            else if (v instanceof Integer i) e.putInt(k, i);
            else if (v instanceof String s) e.putString(k, s);
            else {
                Set<String> names = new java.util.HashSet<>();
                for (Object o : (Set<?>) v) names.add((String) o);
                e.putStringSet(k, names);
            }
        }
        // A file must not be able to let the app go online again
        if (local && !exact) e.putBoolean("local", true);
        if (!e.commit()) throw new java.io.IOException("commit");
        // Rules themselves are not in the file: a source without them waits for the next update
        List<Source> l = sources();
        l.replaceAll(s -> read(name(s.url)) == null ? new Source(s.url, s.enabled, 0, 0) : known.getOrDefault(s.url, s).updated() == s.updated ? s
                : new Source(s.url, s.enabled, known.getOrDefault(s.url, s).updated(), known.getOrDefault(s.url, s).sites()));
        sources(l);
        if (d.history() != null) { write("history.json", d.history()); saveHistory(history()); }
    }

    private void put(String k, String v) { p.edit().putString(k, v).apply(); }
    private void put(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }

    private String read(String name) {
        try { return new String(Files.readAllBytes(new File(dir, name).toPath()), StandardCharsets.UTF_8); } catch (Exception e) { return null; }
    }

    private void write(String name, String text) throws Exception {
        File tmp = new File(dir, name + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) { out.write(text.getBytes(StandardCharsets.UTF_8)); }
        if (!tmp.renameTo(new File(dir, name))) throw new java.io.IOException("rename");
    }
}
