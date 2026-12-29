package app.linksweeper.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Built-in site rules, the ClearURLs database and the user's own rules, compiled once. */
public final class Rules {
    /** Date of the ClearURLs copy that ships with the app. */
    public static final String BUNDLED_DATE = "2026-12-21";

    record HostPath(Pattern host, Pattern path) { }
    record Redirect(Pattern host, Pattern path, String[] params) { }
    record Provider(String name, boolean official, Pattern url, List<Pattern> params, List<Pattern> raw, List<Pattern> exceptions, List<Pattern> redirects) { }

    final List<HostPath> shortLinks = new ArrayList<>();
    final List<Redirect> redirects = new ArrayList<>();
    final List<SiteRule> sites = new ArrayList<>();
    final List<Provider> providers = new ArrayList<>();
    final List<SiteRule> custom = new ArrayList<>();
    /** Taken over from other people, see {@link RuleShare}. */
    final List<SiteRule> shared = new ArrayList<>();
    int skippedPatterns;

    /** Loads the bundled rules. Pass null to use the bundled ClearURLs copy. */
    public static Rules load(String clearUrlsJson, List<String> extraSources, String customRules) throws JSONException, IOException { return load(clearUrlsJson, extraSources, customRules, List.of()); }

    public static Rules load(String clearUrlsJson, List<String> extraSources, String customRules, List<String> sharedRules) throws JSONException, IOException {
        Rules r = new Rules();
        r.loadSites(new JSONObject(resource("/site-rules.json")));
        r.loadClearUrls(new JSONObject(clearUrlsJson == null ? resource("/clearurls.json") : clearUrlsJson), true);
        for (String extra : extraSources) {
            try { r.loadClearUrls(new JSONObject(extra), false); } catch (JSONException ignored) { /* skip a broken source */ }
        }
        loadCustom(customRules == null ? "" : customRules, r.custom);
        for (String s : sharedRules) loadCustom(s, r.shared);
        return r;
    }

    /** Throws when the text is not a usable ClearURLs-format rule set; returns the number of sites in it. */
    public static int validate(String json) throws JSONException {
        Rules r = new Rules();
        r.loadClearUrls(new JSONObject(json), false);
        return r.providers.size();
    }

    public static String bundledClearUrls() throws IOException { return resource("/clearurls.json"); }
    public static String bundledSites() throws IOException { return resource("/site-rules.json"); }

    /** Platform a rule-set entry belongs to; null for rules that apply to every site; otherwise the entry's own name. */
    public String platformOf(String provider) {
        if (provider.equals("globalRules")) return null;
        for (SiteRule r : sites) {
            if (r.host().matcher(provider).matches() || r.host().matcher(provider + ".com").matches()) return r.platform();
        }
        return provider;
    }

    public int providerCount() { return providers.size(); }

    private void loadSites(JSONObject o) throws JSONException {
        JSONArray a = o.getJSONArray("short");
        for (int i = 0; i < a.length(); i++) {
            String[] hp = a.getString(i).split(" ");
            shortLinks.add(new HostPath(ci(hp[0]), ci(hp[1])));
        }
        a = o.getJSONArray("redirect");
        for (int i = 0; i < a.length(); i++) {
            JSONArray e = a.getJSONArray(i);
            redirects.add(new Redirect(ci(e.getString(0)), ci(e.getString(1)), e.getString(2).split("\\|")));
        }
        a = o.getJSONArray("sites");
        for (int i = 0; i < a.length(); i++) {
            JSONArray e = a.getJSONArray(i);
            sites.add(SiteRule.of(e.getString(0), e.getString(1), str(e, 2), str(e, 3), str(e, 4)));
        }
    }

    /** Sources that are not trusted may only remove parameters: no redirects and no rewriting of the address itself. */
    private void loadClearUrls(JSONObject o, boolean trusted) throws JSONException {
        int before = providers.size();
        JSONObject all = o.getJSONObject("providers");
        for (java.util.Iterator<String> it = all.keys(); it.hasNext(); ) {
            String name = it.next();
            JSONObject p = all.getJSONObject(name);
            if (p.optBoolean("completeProvider")) continue; // blocks whole sites; not a link cleaner's job
            Pattern url = compile(p.getString("urlPattern"), trusted);
            if (url == null) continue;
            List<Pattern> params = list(p, "rules", trusted);
            params.addAll(list(p, "referralMarketing", trusted));
            providers.add(new Provider(name, trusted, url, params, trusted ? list(p, "rawRules", true) : List.of(),
                    list(p, "exceptions", trusted), trusted ? list(p, "redirections", true) : List.of()));
        }
        if (providers.size() == before) throw new JSONException("no providers");
    }

    /** One rule per line: "example.com: a, b*" removes; "example.com: keep id" keeps only those. */
    private static void loadCustom(String text, List<SiteRule> into) {
        for (String line : text.split("\\R")) {
            int colon = line.indexOf(':');
            if (line.startsWith("#") || colon <= 0) continue;
            String host = line.substring(0, colon).trim(), spec = line.substring(colon + 1).trim();
            boolean keep = spec.startsWith("keep ");
            if (keep) spec = spec.substring(5);
            List<String> names = new ArrayList<>();
            for (String n : spec.split("[,\\s]+")) if (!n.isEmpty()) names.add(Pattern.quote(n).replace("*", "\\E.*\\Q"));
            if (host.isEmpty() || names.isEmpty()) continue;
            String joined = String.join("|", names);
            into.add(SiteRule.of(host, "(.+\\.)?" + Pattern.quote(host), null, keep ? joined : null, keep ? null : joined));
        }
    }

    private List<Pattern> list(JSONObject p, String key, boolean trusted) throws JSONException {
        List<Pattern> out = new ArrayList<>();
        JSONArray a = p.optJSONArray(key);
        if (a != null) for (int i = 0; i < a.length(); i++) {
            Pattern c = compile(a.getString(i), trusted);
            if (c != null) out.add(c);
        }
        return out;
    }

    private Pattern compile(String s, boolean trusted) {
        if (!trusted && (s.length() > 2000 || repeatsARepeat(s))) { skippedPatterns++; return null; }
        try { return ci(s); } catch (PatternSyntaxException e) { skippedPatterns++; return null; }
    }

    /** The usual way to write "any subdomain" or "any ending". The dot between the parts keeps it fast. */
    private static final Pattern DOTTED = Pattern.compile("\\((?:\\?:)?(?:\\\\\\.\\[[^\\].]+\\][+*]|\\\\\\.\\[[^\\].]+\\]\\{\\d+,\\d*\\}|\\[[^\\].]+\\][+*]\\\\\\.|_\\[[^\\]._]+\\][+*])\\)(?:[+*]|\\{\\d+,\\d*\\})\\??");

    /** True for patterns such as "(a+)+", which can keep the matcher busy for years on a short text. */
    static boolean repeatsARepeat(String s) {
        s = DOTTED.matcher(s).replaceAll("x*");
        java.util.ArrayDeque<Boolean> outer = new java.util.ArrayDeque<>();
        boolean repeat = false, set = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') i++;
            else if (set) set = c != ']';
            else if (c == '[') set = true;
            else if (c == '(') { outer.push(repeat); repeat = false; }
            else if (c == ')' && !outer.isEmpty()) {
                if (repeat && unbounded(s, i + 1)) return true;
                repeat |= outer.pop();
            } else if (unbounded(s, i)) repeat = true;
        }
        return false;
    }

    private static boolean unbounded(String s, int i) {
        if (i >= s.length()) return false;
        char c = s.charAt(i);
        return c == '*' || c == '+' || c == '{' && s.indexOf('}', i) > 0 && !s.substring(i, s.indexOf('}', i)).matches("\\{\\d+(,\\d+)?");
    }

    private static Pattern ci(String s) { return Pattern.compile(s, Pattern.CASE_INSENSITIVE); }

    private static String str(JSONArray a, int i) throws JSONException { return a.isNull(i) ? null : a.getString(i); }

    private static String resource(String name) throws IOException {
        try (InputStream in = Rules.class.getResourceAsStream(name)) {
            if (in == null) throw new IOException("missing " + name);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
