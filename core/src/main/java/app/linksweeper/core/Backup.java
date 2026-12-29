package app.linksweeper.core;

import java.net.URI;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The backup file: plain JSON with the user's settings, rules and counts. A file may come from anywhere, so every value
 * is checked before any of it is used, and one bad value refuses the whole file. Consent, permissions and the network
 * log are never part of it.
 */
public final class Backup {
    public static final int MAX_SIZE = 8_000_000;
    private static final String FORMAT = "linksweeper-backup";
    private static final int VERSION = 1, MOST = 1_000_000_000;
    private static final Pattern PACKAGE = Pattern.compile("[A-Za-z0-9_.]{1,255}"), HOST = Pattern.compile("[^\\s/\\\\@?#]{1,253}"), DATE = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})?");

    /** Values are String, Integer, Boolean or a set of strings, ready for the preferences; history is null if left out. */
    public record Data(long time, Map<String, Object> values, String history) {
        public int size(String key) {
            Object o = values.get(key);
            if (o instanceof Set<?> s) return s.size();
            try { return o == null ? 0 : new JSONArray((String) o).length(); } catch (JSONException e) { return 0; }
        }
    }

    public static final class Unusable extends Exception {
        /** Made by a later version of the app, as opposed to damaged or something else entirely. */
        public final boolean newer;
        Unusable(boolean newer, String why) { super(why); this.newer = newer; }
    }

    private interface Check { Object read(Object raw) throws Exception; }

    private static final Map<String, Check> KEYS = new LinkedHashMap<>();
    static {
        KEYS.put("style", oneOf("glass|native|minimal|xiaomi|oneui|fluent|code|gravity|sweeper|christmas|character"));
        KEYS.put("night", oneOf("system|light|dark"));
        KEYS.put("place", oneOf("|island|top|bottom"));
        KEYS.put("auto", oneOf("off|day|week|month"));
        for (String k : new String[] {"vivid", "history", "stats", "keepText", "autoNotify", "iconsWithRules", "local"}) KEYS.put(k, raw -> (Boolean) raw);
        KEYS.put("glow", number(2));
        KEYS.put("chart", number(2));
        KEYS.put("share", number(1));
        KEYS.put("haptics", number(3));
        KEYS.put("clearAfter", number(60));
        KEYS.put("days", number(3650));
        KEYS.put("autoMinute", number(1439));
        KEYS.put("custom", text(Pattern.compile("(?s).{0,200000}")));
        KEYS.put("shared", raw -> RuleShare.store(RuleShare.load(((JSONArray) raw).toString())));
        KEYS.put("excluded", names(PACKAGE));
        KEYS.put("trusted", names(HOST));
        KEYS.put("automatic", names(Pattern.compile("[^\\p{Cntrl}]{1,253}")));
        KEYS.put("sources", Backup::sources);
        // Counts
        for (String k : new String[] {"total", "links", "today", "g0", "g1", "g2", "g3"}) KEYS.put(k, number(MOST));
        KEYS.put("day", text(DATE));
        KEYS.put("links_day", text(DATE));
        KEYS.put("platforms", raw -> counts(raw).toString());
        KEYS.put("links_today", raw -> counts(raw).toString());
        KEYS.put("colours", raw -> counts(raw).toString());
        KEYS.put("days_by_platform", raw -> days(raw, false));
        KEYS.put("links_by_day", raw -> days(raw, false));
        KEYS.put("days_by_group", raw -> days(raw, true));
        KEYS.put("hours", raw -> numbers(raw, 24).toString());
    }
    /** Kept as JSON text in the preferences, but written into the file as what they are. */
    private static final Set<String> NESTED = Set.of("sources", "shared", "platforms", "links_today", "colours", "days_by_platform", "links_by_day", "days_by_group", "hours");

    private Backup() { }

    /** Everything a backup covers; a key that is missing from a file goes back to its default. */
    public static Set<String> keys() { return KEYS.keySet(); }

    /** @param history the stored history as JSON text, or null to leave it out */
    public static String write(Map<String, ?> stored, String history, long now) {
        try {
            JSONObject settings = new JSONObject();
            for (String k : KEYS.keySet()) {
                Object v = stored.get(k);
                if (v == null) continue;
                if (NESTED.contains(k)) v = parse((String) v);
                settings.put(k, v instanceof Collection<?> c ? new JSONArray(new java.util.TreeSet<>(c)) : v);
            }
            JSONObject o = new JSONObject().put("format", FORMAT).put("version", VERSION).put("time", now).put("settings", settings);
            if (history != null) o.put("history", new JSONArray(history));
            return o.toString(1);
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    private static Object parse(String json) throws JSONException { return json.startsWith("[") ? new JSONArray(json) : new JSONObject(json); }

    public static Data read(String text) throws Unusable {
        try {
            if (text.length() > MAX_SIZE) throw new Unusable(false, "too large");
            JSONObject o = new JSONObject(text);
            if (!FORMAT.equals(o.optString("format"))) throw new Unusable(false, "not a backup");
            if (o.getInt("version") > VERSION) throw new Unusable(true, "version " + o.getInt("version"));
            JSONObject settings = o.getJSONObject("settings");
            Map<String, Object> values = new LinkedHashMap<>();
            for (Map.Entry<String, Check> k : KEYS.entrySet()) if (settings.has(k.getKey())) values.put(k.getKey(), k.getValue().read(settings.get(k.getKey())));
            return new Data(o.getLong("time"), values, o.has("history") ? history(o.getJSONArray("history")) : null);
        } catch (Unusable e) {
            throw e;
        } catch (Exception | StackOverflowError e) { // wrong types, missing parts, or not JSON at all
            throw new Unusable(false, String.valueOf(e.getMessage()));
        }
    }

    private static String history(JSONArray a) throws Exception {
        JSONArray out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String url = string(o.get("u"), 100_000);
            if (!url.startsWith("https://") && !url.startsWith("http://")) throw new JSONException("history " + i);
            out.put(new JSONObject().put("t", o.getLong("t")).put("u", url).put("h", string(o.get("h"), 300)).put("p", string(o.get("p"), 300))
                    .put("n", whole(o.get("n"), MOST)).put("k", o.optBoolean("k")).put("r", string(o.opt("r") == null ? "" : o.get("r"), 5000)));
        }
        return out.toString();
    }

    private static Object sources(Object raw) throws Exception {
        JSONArray a = (JSONArray) raw, out = new JSONArray();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String url = string(o.get("url"), 2000);
            if (!url.startsWith("https://") || new URI(url).getHost() == null || !seen.add(url)) throw new JSONException("source " + i);
            out.put(new JSONObject().put("url", url).put("on", o.getBoolean("on")).put("t", o.getLong("t")).put("n", whole(o.get("n"), MOST)));
        }
        return out.toString();
    }

    private static JSONObject counts(Object raw) throws JSONException {
        JSONObject o = (JSONObject) raw, out = new JSONObject();
        for (Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); out.put(string(k, 300), whole(o.get(k), MOST)); }
        return out;
    }

    private static JSONArray numbers(Object raw, int most) throws JSONException {
        JSONArray a = (JSONArray) raw, out = new JSONArray();
        if (a.length() > most) throw new JSONException("too long");
        for (int i = 0; i < a.length(); i++) out.put(whole(a.get(i), MOST));
        return out;
    }

    private static String days(Object raw, boolean groups) throws JSONException {
        JSONObject o = (JSONObject) raw, out = new JSONObject();
        for (Iterator<String> it = o.keys(); it.hasNext(); ) {
            String k = it.next();
            if (k.isEmpty() || !DATE.matcher(k).matches()) throw new JSONException("date");
            out.put(k, groups ? numbers(o.get(k), 8) : counts(o.get(k)));
        }
        return out.toString();
    }

    private static int whole(Object raw, int most) throws JSONException {
        if (!(raw instanceof Integer n) || n < 0 || n > most) throw new JSONException("number");
        return n;
    }

    private static String string(Object raw, int most) throws JSONException {
        if (!(raw instanceof String s) || s.length() > most) throw new JSONException("text");
        return s;
    }

    private static Check number(int most) { return raw -> whole(raw, most); }

    private static Check oneOf(String choices) {
        Set<String> all = Set.of(choices.split("\\|", -1));
        return raw -> { if (!(raw instanceof String) || !all.contains(raw)) throw new JSONException("choice"); return raw; };
    }

    private static Check text(Pattern form) {
        return raw -> { if (!(raw instanceof String s) || !form.matcher(s).matches()) throw new JSONException("text"); return raw; };
    }

    private static Check names(Pattern form) {
        return raw -> {
            JSONArray a = (JSONArray) raw;
            Set<String> out = new HashSet<>();
            for (int i = 0; i < a.length(); i++) {
                if (!(a.get(i) instanceof String s) || !form.matcher(s).matches()) throw new JSONException("name");
                out.add((String) a.get(i));
            }
            return out;
        };
    }
}
