package app.linksweeper.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds links in text and removes tracking from them. Pure computation: no network, no storage. */
public final class Scrubber {
    private static final int MAX_TEXT = 100_000;
    private static final String STOP = "\\s<>\"'\\u2018-\\u201F\\u200B\\u2060\\uFEFF\\u3000-\\u30FF\\u3400-\\u9FFF\\uAC00-\\uD7AF\\uFF00-\\uFFEF";
    /** With a scheme, or a well-known host written without one. */
    private static final Pattern LINK = Pattern.compile(
            "https?://[^" + STOP + "]+|(?<![\\w.@/:%-])(?:v\\.douyin\\.com|(?:www\\.|m\\.)?(?:douyin|iesdouyin|bilibili|xiaohongshu|weibo|zhihu"
                    + "|tiktok|instagram|threads|facebook|youtube|reddit|twitter|x)\\.com|b23\\.tv|xhslink\\.com|v\\.kuaishou\\.com|[a-z]\\.tb\\.cn"
                    + "|youtu\\.be|t\\.co|t\\.cn|v[mt]\\.tiktok\\.com)/[^" + STOP + "]+", Pattern.CASE_INSENSITIVE);

    private static final Pattern DOUYIN = Pattern.compile("(?:.+\\.)?(?:ies)?douyin\\.com");

    private final Rules rules;

    public Scrubber(Rules rules) { this.rules = rules; }

    public ScanResult scan(String text) {
        List<LinkResult> links = new ArrayList<>();
        if (text.length() > MAX_TEXT) return new ScanResult(text, links, Passphrase.NONE);
        Matcher m = LINK.matcher(text);
        while (m.find()) {
            String raw = trimTail(m.group());
            boolean bare = !raw.regionMatches(true, 0, "http", 0, 4) || !raw.contains("://");
            LinkResult r = clean(bare ? "https://" + raw : raw, m.start(), m.start() + raw.length());
            if (r != null) links.add(r);
        }
        return new ScanResult(text, links, links.isEmpty() ? Passphrase.find(text) : Passphrase.NONE);
    }

    public LinkResult clean(String link, int start, int end) {
        Url u = Url.parse(link);
        if (u == null) return null;
        List<Removed> removed = new ArrayList<>();
        boolean unwrapped = false;
        for (int i = 0; i < 4; i++) {
            String target = unwrap(u);
            Url next = target == null ? null : Url.parse(target);
            if (next == null) break;
            u = next;
            unwrapped = true;
        }
        String platform = platform(u);
        if (isShort(u)) {
            return new LinkResult(start, end, link, u.toString(), u.host, platform, LinkResult.Status.SHORT_LINK, removed, List.of());
        }
        if (unwrapped) removed.add(new Removed("redirect", "", Kind.SOURCE));
        normalise(u, removed);
        Pattern keep = applySites(u, removed);
        String result = applyClearUrls(u, keep, removed);
        // Only a real removal counts; never report a link as cleaned for cosmetic changes.
        LinkResult.Status status = removed.isEmpty() ? LinkResult.Status.UNCHANGED : LinkResult.Status.CLEANED;
        List<String> ids = u.param("xsec_token") != null ? List.of("xsec_token") : List.of();
        return new LinkResult(start, end, link, removed.isEmpty() ? link : result, u.host, platform, status, removed, ids);
    }

    /** Cheap test used before anything leaves the clipboard listener: ordinary text stops here. */
    public static boolean mayMatter(CharSequence text) {
        return text.length() <= MAX_TEXT && (LINK.matcher(text).find() || Passphrase.find(text.toString()) != Passphrase.NONE);
    }

    /** Result for a short link once the platform has said where it leads. */
    public LinkResult expanded(LinkResult shortLink, String target) {
        LinkResult r = clean(target, shortLink.start(), shortLink.end());
        if (r == null || r.status() == LinkResult.Status.SHORT_LINK) return null;
        List<Removed> removed = new ArrayList<>(r.removed());
        // The short code is itself created per share, so dropping it counts when nothing else was attached.
        if (removed.isEmpty()) removed.add(new Removed("short link", "", Kind.SHARE_SESSION));
        return new LinkResult(r.start(), r.end(), shortLink.original(), r.cleaned(), r.host(),
                r.platform() == null ? shortLink.platform() : r.platform(), LinkResult.Status.CLEANED, removed, r.keptIds());
    }

    /** True for hosts whose links must be expanded by the platform's own server. */
    public boolean isShort(String link) {
        Url u = Url.parse(link);
        return u != null && isShort(u);
    }

    /** True for the bare front page of the platform that made the short link: where dead short links end up. */
    public boolean isDeadEnd(String shortLink, String target) {
        Url from = Url.parse(shortLink), to = Url.parse(target);
        if (from == null || to == null || to.path.length() > 1 || to.fragment != null) return false;
        String platform = platform(from);
        return platform == null || platform.equals(platform(to));
    }

    private boolean isShort(Url u) {
        for (Rules.HostPath s : rules.shortLinks) {
            if (s.host().matcher(u.host).matches() && s.path().matcher(u.path).matches()) return true;
        }
        return false;
    }

    private String unwrap(Url u) {
        for (Rules.Redirect r : rules.redirects) {
            if (!r.host().matcher(u.host).matches() || !r.path().matcher(u.path).lookingAt()) continue;
            for (String p : r.params()) {
                String t = httpOrNull(u.param(p));
                if (t != null) return t;
            }
        }
        String s = u.toString();
        for (Rules.Provider p : rules.providers) {
            if (p.redirects().isEmpty() || !p.url().matcher(s).find() || excepted(p, s)) continue;
            for (Pattern r : p.redirects()) {
                Matcher m = r.matcher(s);
                if (m.find() && m.groupCount() > 0) {
                    String t = httpOrNull(m.group(1));
                    if (t != null) return t;
                }
            }
        }
        return null;
    }

    private static String httpOrNull(String encoded) {
        if (encoded == null) return null;
        String t = Url.decode(encoded);
        return t.regionMatches(true, 0, "http://", 0, 7) || t.regionMatches(true, 0, "https://", 0, 8) ? t : null;
    }

    /** Some Douyin links carry the content ID in the query; move it to the canonical path before cleaning. */
    private static void normalise(Url u, List<Removed> removed) {
        if (!DOUYIN.matcher(u.host).matches()) return; // the whole name: anyone can register one that only ends the same
        String modal = u.param("modal_id");
        if (modal != null && modal.matches("\\d+")) {
            u.path = "/video/" + modal;
            u.removeQuery(n -> true, removed);
            removed.removeIf(r -> r.name().equals("modal_id"));
        }
        Matcher m = Pattern.compile("/share/(video|note|slides|user)/([^/]+)/?").matcher(u.path);
        if (m.matches()) {
            u.path = "/" + (m.group(1).equals("slides") ? "note" : m.group(1)) + "/" + m.group(2);
            u.host = "www.douyin.com";
            u.origin = "https://www.douyin.com";
        }
    }

    /** Returns the pattern of parameters that must survive the generic rules, or null. */
    private Pattern applySites(Url u, List<Removed> removed) {
        SiteRule custom = first(rules.custom, u), site = first(rules.sites, u);
        if (custom != null && custom.keep() != null) site = custom;
        else if (custom != null) apply(u, custom, removed);
        if (site != null) apply(u, site, removed);
        if (custom == null) for (SiteRule s : rules.shared) if (s.matches(u)) {
            Pattern needed = site == null ? null : site.keep();
            if (s.keep() == null) u.removeQuery(n -> s.remove().matcher(n).matches() && (needed == null || !needed.matcher(n).matches()), removed);
            else if (site == null) apply(u, s, removed);
        }
        return site == null ? null : site.keep();
    }

    private static void apply(Url u, SiteRule r, List<Removed> removed) {
        if (r.keep() != null) u.removeQuery(n -> !r.keep().matcher(n).matches(), removed);
        else {
            u.removeQuery(n -> r.remove().matcher(n).matches(), removed);
            u.removeFragment(n -> r.remove().matcher(n).matches(), removed);
        }
    }

    private String applyClearUrls(Url u, Pattern keep, List<Removed> removed) {
        String s = u.toString();
        for (Rules.Provider p : rules.providers) {
            if (!p.url().matcher(s).find() || excepted(p, s)) continue;
            java.util.function.Predicate<String> test = n -> {
                if (keep != null && keep.matcher(n).matches()) return false;
                for (Pattern r : p.params()) if (r.matcher(n).matches()) return true;
                return false;
            };
            u.removeQuery(test, removed);
            u.removeFragment(test, removed);
            for (Pattern raw : p.raw()) {
                String after = raw.matcher(u.toString()).replaceAll("");
                Url next = after.equals(u.toString()) ? null : Url.parse(after);
                if (next == null || !next.origin.equals(u.origin)) continue; // a rule may never change the site
                removed.add(new Removed("path", "", Kind.SOURCE));
                u.origin = next.origin; u.host = next.host; u.path = next.path; u.query = next.query; u.fragment = next.fragment;
            }
        }
        return u.toString();
    }

    private static boolean excepted(Rules.Provider p, String s) {
        for (Pattern e : p.exceptions()) if (e.matcher(s).find()) return true;
        return false;
    }

    private static SiteRule first(List<SiteRule> list, Url u) {
        for (SiteRule r : list) if (r.matches(u)) return r;
        return null;
    }

    private String platform(Url u) {
        String h = u.host;
        for (String[] s : SHORT_NAMES) if (h.equals(s[0]) || h.endsWith("." + s[0])) return s[1];
        for (SiteRule r : rules.sites) if (r.host().matcher(h).matches()) return r.platform();
        return null;
    }

    static final String[][] SHORT_NAMES = {
            {"b23.tv", "Bilibili"}, {"bili2233.cn", "Bilibili"}, {"xhslink.com", "Xiaohongshu"}, {"xhslink.cn", "Xiaohongshu"},
            {"tb.cn", "Taobao"}, {"t.cn", "Weibo"}, {"t.co", "X"}, {"u.jd.com", "JD"}, {"3.cn", "JD"}, {"163cn.tv", "NetEase Music"},
            {"surl.amap.com", "Amap"}, {"vk.cc", "VK"}, {"clck.ru", "Yandex"}, {"redd.it", "Reddit"}, {"fb.watch", "Facebook"}, {"pin.it", "Pinterest"}, {"lnkd.in", "LinkedIn"}, {"spotify.link", "Spotify"},
            {"a.co", "Amazon"}, {"amzn.to", "Amazon"}, {"amzn.eu", "Amazon"}, {"amzn.asia", "Amazon"}, {"share.google", "Google"}};

    /** Drops sentence punctuation after a link, and a closing bracket that was never opened. */
    private static String trimTail(String s) {
        int end = s.length(), round = 0, square = 0; // closing brackets without an opening one
        for (int i = 0; i < end; i++) switch (s.charAt(i)) {
            case '(' -> round--;
            case ')' -> round++;
            case '[' -> square--;
            case ']' -> square++;
            default -> { }
        }
        while (end > 0) {
            char c = s.charAt(end - 1);
            if (".,;:!?*~".indexOf(c) >= 0) end--;
            else if (c == ')' && round > 0) { end--; round--; }
            else if (c == ']' && square > 0) { end--; square--; }
            else break;
        }
        return s.substring(0, end);
    }
}
