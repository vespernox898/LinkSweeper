package app.linkscrub.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Which sites the loaded rules know, read from the rules themselves, so it is right after every update. */
public final class Coverage {
    /** ownRule: has a rule written for this app. The numbers count the patterns from each origin. */
    public record Site(String name, boolean ownRule, int official, int added, boolean custom, boolean onlyRedirects) { }

    private static final class Sum { boolean own, custom, redirects; int official, added; }

    private Coverage() { }

    /** Sites with their own rules first, in the order they are written; the rest by name. */
    public static List<Site> of(Rules rules) {
        Map<String, Sum> own = new LinkedHashMap<>(), other = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (SiteRule s : rules.sites) own.computeIfAbsent(s.platform(), k -> new Sum()).own = true;
        for (Rules.Provider p : rules.providers) {
            int n = p.params().size() + p.raw().size();
            if (n == 0 && p.redirects().isEmpty() || leftover(p.name())) continue;
            String name = name(rules, p.name());
            if (name == null) continue; // for all sites
            Sum s = own.containsKey(name) ? own.get(name) : other.computeIfAbsent(name, k -> new Sum());
            if (p.official()) s.official += n; else s.added += n;
            s.redirects |= !p.redirects().isEmpty();
        }
        List<SiteRule> mine = new ArrayList<>(rules.custom);
        mine.addAll(rules.shared);
        for (SiteRule c : mine) {
            String name = name(rules, c.platform());
            if (name != null) (own.containsKey(name) ? own.get(name) : other.computeIfAbsent(name, k -> new Sum())).custom = true;
        }
        List<Site> out = new ArrayList<>();
        for (Map<String, Sum> m : List.of(own, other)) m.forEach((k, s) -> out.add(new Site(k, s.own, s.official, s.added, s.custom, !s.own && !s.custom && s.official + s.added == 0)));
        return Collections.unmodifiableList(out);
    }

    /** The platform an entry belongs to; "amazon search" and the like count as the site itself. Null: rules for every site. */
    public static String name(Rules rules, String entry) {
        if (entry.equalsIgnoreCase("globalRules")) return null;
        String site = entry.replaceFirst("(?i) (search|learning)$", "").toLowerCase(Locale.ROOT).replaceFirst("^(?:www|m|space|live)\\.(?=.+\\..+)", "");
        if (site.equals("tb.cn")) return "Taobao"; // its short links
        String bare = site.replaceFirst("\\.com$", "");
        for (SiteRule r : rules.sites) if (r.platform().equalsIgnoreCase(bare)) return r.platform();
        return rules.platformOf(site);
    }

    private static final Map<String, String> DOMAINS = Map.ofEntries(Map.entry("Douyin", "www.douyin.com"), Map.entry("Pornhub", "www.pornhub.com"),
            Map.entry("Kuaishou", "www.kuaishou.com"),
            Map.entry("Bilibili", "www.bilibili.com"), Map.entry("Xiaohongshu", "www.xiaohongshu.com"), Map.entry("Zhihu", "www.zhihu.com"),
            Map.entry("JD", "www.jd.com"), Map.entry("NetEase Music", "music.163.com"), Map.entry("Douban", "www.douban.com"),
            Map.entry("SMZDM", "www.smzdm.com"), Map.entry("Instagram", "www.instagram.com"), Map.entry("Threads", "www.threads.com"),
            Map.entry("TikTok", "www.tiktok.com"), Map.entry("hhdotru", "hh.ru"), Map.entry("tweakers", "tweakers.net"),
            Map.entry("spiegel online", "www.spiegel.de"), Map.entry("twitch", "www.twitch.tv"), Map.entry("googleadservices", "ads.google.com"));

    /** The site to ask for an icon, or null if the name does not say. */
    public static String domain(String name) {
        String known = DOMAINS.get(name);
        if (known != null) return known;
        String host = name.toLowerCase(Locale.ROOT);
        if (!host.contains(".")) host += ".com";
        return host.matches("[a-z0-9-]+(\\.[a-z0-9-]+)+") ? host : null;
    }

    /** Entries that ClearURLs keeps for its own tests. */
    private static boolean leftover(String name) { return name.startsWith("ClearURLsTest") || name.matches("site\\d*\\.com"); }
}
