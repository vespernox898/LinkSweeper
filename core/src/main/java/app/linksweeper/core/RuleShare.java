package app.linksweeper.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Rules that people pass on to each other: a text file with one rule per line, readable without this app. Whatever a
 * file says, its rules can only remove more parameters. They never point a link elsewhere, never protect a tracker,
 * and never remove what a built-in rule knows a page needs.
 */
public final class RuleShare {
    public static final int MOST_RULES = 500, MOST_TEXT = 200_000, MOST_GROUPS = 50;
    private static final String HEAD = "# LinkSweeper rules", BY = "# by: ";
    private static final Pattern HOST = Pattern.compile("(?=.{4,253}$)[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?(?:\\.[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?)+");
    /** Endings under which anyone can have a site; a rule for one of them would hit thousands. */
    private static final Pattern ENDING = Pattern.compile("(?:co|com|net|org|gov|edu|ac|or|ne|go)\\.[a-z]{2}");
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_.$~%\\[\\]*-]{1,64}");

    public record Rule(String host, boolean keep, List<String> names) {
        public String line() { return host + ": " + (keep ? "keep " : "") + String.join(", ", names); }
        /** Removes every parameter there is, which often breaks a page. */
        public boolean all() { return !keep && names.stream().anyMatch(n -> n.matches("\\*+")); }
    }

    /** skipped counts the lines that are not usable rules. */
    public record File(String by, List<Rule> rules, int skipped) { }

    /** What the user took from one person. */
    public record Group(String by, boolean on, long time, List<Rule> rules) {
        public String text() { return lines(rules); }
    }

    private RuleShare() { }

    public static File parse(String text) {
        String by = "";
        int skipped = 0;
        Set<Rule> rules = new LinkedHashSet<>();
        if (text.length() > MOST_TEXT) return new File("", List.of(), text.split("\\R").length);
        for (String raw : text.split("\\R")) {
            String line = raw.replace("\uFEFF", "").trim();
            if (line.regionMatches(true, 0, BY, 0, BY.length())) { if (by.isEmpty()) by = name(line.substring(BY.length())); continue; }
            if (line.isEmpty() || line.startsWith("#")) continue;
            Rule r = rule(line);
            if (r == null || rules.size() >= MOST_RULES && !rules.contains(r)) skipped++; else rules.add(r);
        }
        return new File(by, List.copyOf(rules), skipped);
    }

    static Rule rule(String line) {
        int colon = line.indexOf(':');
        if (colon <= 0) return null;
        String host = line.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT), spec = line.substring(colon + 1).trim();
        if (!HOST.matcher(host).matches() || ENDING.matcher(host).matches() || host.matches("[\\d.]+")) return null;
        boolean keep = spec.startsWith("keep ");
        if (keep) spec = spec.substring(5);
        Set<String> names = new LinkedHashSet<>();
        for (String n : spec.split("[,\\s]+")) {
            if (n.isEmpty()) continue;
            // Every star makes the matcher try more ways, so there are few of them
            if (!NAME.matcher(n).matches() || n.chars().filter(c -> c == '*').count() > 2) return null;
            names.add(n);
        }
        if (names.isEmpty() || names.size() > 200 || keep && names.contains("*")) return null;
        return new Rule(host, keep, List.copyOf(names));
    }

    /** A name to show: one line, no invisible or direction-changing characters. */
    public static String name(String s) {
        String clean = s.replaceAll("[\\p{C}\\p{Z}\\s]+", " ").trim();
        return clean.codePointCount(0, clean.length()) <= 30 ? clean : clean.substring(0, clean.offsetByCodePoints(0, 30)).trim();
    }

    public static String write(String by, List<Rule> rules) {
        String who = name(by);
        return HEAD + "\n" + (who.isEmpty() ? "" : BY + who + "\n") + "\n" + lines(rules) + "\n";
    }

    private static String lines(List<Rule> rules) {
        List<String> out = new ArrayList<>();
        for (Rule r : rules) out.add(r.line());
        return String.join("\n", out);
    }

    // Storage

    public static String store(List<Group> groups) {
        JSONArray a = new JSONArray();
        try {
            for (Group g : groups) a.put(new JSONObject().put("by", g.by).put("on", g.on).put("t", g.time).put("rules", g.text()));
        } catch (JSONException e) { throw new IllegalStateException(e); }
        return a.toString();
    }

    /** Throws if anything in it is not what {@link #store} would have written. */
    public static List<Group> load(String json) throws JSONException {
        JSONArray a = new JSONArray(json);
        if (a.length() > MOST_GROUPS) throw new JSONException("too many");
        List<Group> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String by = o.getString("by");
            File f = parse(o.getString("rules"));
            if (!by.equals(name(by)) || !seen.add(by) || f.skipped > 0 || f.rules.isEmpty()) throw new JSONException("shared " + i);
            out.add(new Group(by, o.getBoolean("on"), o.getLong("t"), f.rules));
        }
        return out;
    }
}
