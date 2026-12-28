package app.linkscrub;

import app.linkscrub.core.Hash;
import app.linkscrub.core.RuleDiff;
import app.linkscrub.core.Rules;
import app.linkscrub.core.Scrubber;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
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

    private Net() { }

    /** Follows a short link until it leaves the known short-link hosts. No cookies, no other text is sent. */
    static String expand(String link, Scrubber s, Store store) throws IOException {
        String at = https(link);
        for (int i = 0; i < 6 && s.isShort(at); i++) {
            HttpURLConnection c = open(at, store);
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
        return at;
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

    private static String get(String url, Store store) throws IOException {
        for (int i = 0; i < 4; i++) {
            HttpURLConnection c = open(url, store);
            try {
                int code = c.getResponseCode();
                if (code == 200) return body(c, MAX_RULES, false);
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

    private static String body(HttpURLConnection c, int max, boolean truncate) throws IOException {
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16_384];
            for (int n; (n = in.read(buf)) > 0; ) {
                out.write(buf, 0, n);
                if (out.size() > max) { if (truncate) break; throw new IOException("too large"); }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String https(String u) { return u.regionMatches(true, 0, "http://", 0, 7) ? "https://" + u.substring(7) : u; }

    static String host(String url) {
        String h = android.net.Uri.parse(url).getHost();
        return h == null ? url : h;
    }
}
