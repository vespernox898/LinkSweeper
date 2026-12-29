package app.linkscrub;

import app.linkscrub.core.Hash;
import app.linkscrub.core.RuleDiff;
import app.linkscrub.core.Rules;
import app.linkscrub.core.Scrubber;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The only class that uses the network. It runs after a tap, or on the update schedule the user
 * switched on, and always refuses to run in local mode. */
final class Net {
    private static final Pattern IN_PAGE = Pattern.compile("(?:var url = '|URL=\"?)(https?://[^'\"<>\\s]+)", Pattern.CASE_INSENSITIVE);
    private static final int MAX_RULES = 5_000_000, MAX_PAGE = 300_000;

    /** The same reduced text every Chrome on Android sends; some sites refuse anything shorter. */
    private static final String BROWSER = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36";

    private Net() { }

    /** Follows a short link until it leaves the known short-link hosts. No cookies, no other text is sent. */
    static String expand(String link, Scrubber s, Store store) throws IOException {
        String at = https(link);
        for (int i = 0; i < 6 && s.isShort(at); i++) {
            HttpURLConnection c = answer(at, store);
            try {
                int code = c.getResponseCode();
                String next = code >= 300 && code < 400 ? c.getHeaderField("Location") : null;
                if (next == null && code == 200) {
                    Matcher m = IN_PAGE.matcher(body(c, MAX_PAGE, true));
                    if (m.find()) next = m.group(1).replace("&amp;", "&");
                }
                if (next == null) throw new IOException("HTTP " + code);
                at = https(new URL(new URL(at), next).toString());
            } finally { c.disconnect(); }
        }
        if (s.isShort(at)) throw new IOException("too many redirects");
        // A dead short link usually leads to the bare home page, which is not what was shared.
        URL end = new URL(at);
        if (end.getPath().length() < 2 && end.getRef() == null) throw new IOException("dead link");
        return at;
    }

    /** Some short-link servers stall now and then, so a silent one is asked again after a few seconds. */
    private static HttpURLConnection answer(String url, Store store) throws IOException {
        for (int left = 3; ; left--) {
            HttpURLConnection c = open(url, store);
            c.setConnectTimeout(4_000);
            c.setReadTimeout(4_000);
            c.setRequestProperty("User-Agent", BROWSER);
            try {
                c.getResponseCode();
                return c;
            } catch (SocketTimeoutException e) {
                c.disconnect();
                if (left == 1) throw e;
            }
        }
    }

    /** Updates the ClearURLs rules and every enabled extra source, and logs what changed. */
    static UpdateLog.Run updateRules(Store store, boolean auto) {
        List<UpdateLog.Result> results = new ArrayList<>();
        try {
            String json = get(Store.OFFICIAL_URL, store), published = get(Store.OFFICIAL_HASH, store).trim();
            String sha = Hash.sha256(json);
            // The publisher provides a SHA-256; a file that does not match it is refused and the old rules stay.
            if (!sha.equalsIgnoreCase(published)) throw new IOException(App.get.getString(R.string.err_hash));
            Rules.validate(json);
            String old = store.officialRules();
            if (old == null) old = Rules.bundledClearUrls();
            List<RuleDiff.Change> changes = RuleDiff.compare(old, json);
            store.officialRules(json);
            results.add(new UpdateLog.Result("ClearURLs", Store.OFFICIAL_URL, null, sha, true, changes));
        } catch (Exception e) { results.add(UpdateLog.failed("ClearURLs", Store.OFFICIAL_URL, e)); }
        List<Store.Source> out = new ArrayList<>();
        for (Store.Source s : store.sources()) {
            if (s.enabled()) try {
                String json = get(s.url(), store);
                int sites = Rules.validate(json);
                List<RuleDiff.Change> changes = RuleDiff.compare(store.sourceRules(s.url()), json);
                store.sourceRules(s.url(), json);
                results.add(new UpdateLog.Result(host(s.url()), s.url(), null, Hash.sha256(json), false, changes));
                s = new Store.Source(s.url(), true, System.currentTimeMillis(), sites);
            } catch (Exception e) { results.add(UpdateLog.failed(host(s.url()), s.url(), e)); }
            out.add(s);
        }
        // The list may have been edited while downloading: keep the user's edits, update only the details.
        List<Store.Source> now = store.sources();
        now.replaceAll(n -> {
            for (Store.Source s : out) if (s.url().equals(n.url())) return new Store.Source(n.url(), n.enabled(), s.updated(), s.sites());
            return n;
        });
        store.sources(now);
        UpdateLog.Run run = new UpdateLog.Run(System.currentTimeMillis(), auto, results);
        UpdateLog.add(store, run);
        return run;
    }

    /** First download of a source the user just typed in. */
    static Store.Source fetchSource(String url, Store store) throws Exception {
        String json = get(url, store);
        int sites = Rules.validate(json);
        store.sourceRules(url, json);
        return new Store.Source(url, true, System.currentTimeMillis(), sites);
    }

    /** One open wish: an issue in the public repository. */
    record Wish(int number, String title, int votes) { }

    /** The open wishes with the most thumbs up. Sends nothing but the question itself, and no account. */
    static java.util.List<Wish> wishes(Store store) throws Exception {
        org.json.JSONArray a = new org.json.JSONObject(get("https://api.github.com/search/issues?q=repo:" + BuildConfig.REPO
                + "+is:issue+is:open+label:wish&sort=reactions-%2B1&order=desc&per_page=30", store)).getJSONArray("items");
        java.util.List<Wish> out = new java.util.ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.getJSONObject(i);
            out.add(new Wish(o.getInt("number"), o.getString("title"), o.getJSONObject("reactions").getInt("+1")));
        }
        return out;
    }

    /** The newest published version of this app, such as "0.2.0". */
    static String latest(Store store) throws Exception {
        String tag = new org.json.JSONObject(get("https://api.github.com/repos/" + BuildConfig.REPO + "/releases/latest", store)).getString("tag_name");
        return tag.startsWith("v") ? tag.substring(1) : tag;
    }

    /** One small picture for {@link Icons}. */
    static byte[] icon(String url, Store store) throws IOException { return bytes(url, store, 300_000); }

    private static String get(String url, Store store) throws IOException { return new String(bytes(url, store, MAX_RULES), StandardCharsets.UTF_8); }

    private static byte[] bytes(String url, Store store, int max) throws IOException {
        for (int i = 0; i < 4; i++) {
            HttpURLConnection c = open(url, store);
            try {
                int code = c.getResponseCode();
                if (code == 200) return bytes(c, max, false);
                String next = code >= 300 && code < 400 ? c.getHeaderField("Location") : null;
                if (next == null) throw new IOException("HTTP " + code);
                url = new URL(new URL(url), next).toString();
            } finally { c.disconnect(); }
        }
        throw new IOException("too many redirects");
    }

    private static HttpURLConnection open(String url, Store store) throws IOException {
        if (store.localMode()) throw new IOException("local mode");
        URL u = new URL(url);
        if (!u.getProtocol().equals("https")) throw new IOException("https only");
        store.networkUsed(u.getHost());
        HttpURLConnection c = (HttpURLConnection) u.openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(8_000);
        c.setReadTimeout(8_000);
        c.setUseCaches(false);
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        return c;
    }

    private static String body(HttpURLConnection c, int max, boolean truncate) throws IOException { return new String(bytes(c, max, truncate), StandardCharsets.UTF_8); }

    private static byte[] bytes(HttpURLConnection c, int max, boolean truncate) throws IOException {
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16_384];
            for (int n; (n = in.read(buf)) > 0; ) {
                out.write(buf, 0, n);
                if (out.size() > max) { if (truncate) break; throw new IOException("too large"); }
            }
            return out.toByteArray();
        }
    }

    private static String https(String u) { return u.regionMatches(true, 0, "http://", 0, 7) ? "https://" + u.substring(7) : u; }

    static String host(String url) {
        String h = android.net.Uri.parse(url).getHost();
        return h == null ? url : h;
    }
}
