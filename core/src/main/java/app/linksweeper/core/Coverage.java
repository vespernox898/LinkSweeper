package app.linksweeper.core;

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

    /** Where a parameter's rule comes from. */
    public enum Origin { APP, CLEARURLS, ADDED, MINE }
    /** content: only for links to a post, video or product. allowed: what stays; everything else goes. */
    public record Keep(boolean content, List<String> allowed, Origin origin) { }
    public record Param(String name, Origin origin) { }
    public record Detail(List<Keep> keeps, List<Param> params, List<String> shortLinks, boolean unwraps, boolean cutsPath) { }

    /** Everything the loaded rules do for one site from {@link #of}. */
    public static Detail detail(Rules rules, String site) {
        List<Keep> keeps = new ArrayList<>();
        Map<String, Param> params = new LinkedHashMap<>();
        List<SiteRule> mine = new ArrayList<>(rules.custom);
        mine.addAll(rules.shared);
        for (SiteRule r : rules.sites) if (r.platform().equals(site)) add(r, Origin.APP, keeps, params);
        for (SiteRule r : mine) if (site.equals(name(rules, r.platform()))) add(r, Origin.MINE, keeps, params);
        boolean unwraps = false, cuts = false;
        for (Rules.Provider p : rules.providers) {
            if (leftover(p.name()) || !site.equals(name(rules, p.name()))) continue;
            for (java.util.regex.Pattern x : p.params()) put(params, x.pattern(), p.official() ? Origin.CLEARURLS : Origin.ADDED);
            unwraps |= !p.redirects().isEmpty();
            cuts |= !p.raw().isEmpty();
        }
        for (SiteRule r : rules.sites) if (r.platform().equals(site) && r.path() == null && r.keep() != null) params.keySet().removeIf(n -> r.keep().matcher(n).matches());
        for (Rules.Redirect r : rules.redirects) unwraps |= r.host().matcher(java.util.Objects.requireNonNullElse(domain(site), "")).matches();
        List<String> links = new ArrayList<>();
        for (String[] s : Scrubber.SHORT_NAMES) if (s[1].equals(site)) links.add(s[0]);
        for (String h : SHORT_SUBDOMAINS) if (site.equals(rules.platformOf(h))) links.add(h);
        return new Detail(keeps, new ArrayList<>(params.values()), links, unwraps, cuts);
    }

    /** How many parameters are removed on every site. */
    public static int general(Rules rules) {
        int n = 0;
        for (Rules.Provider p : rules.providers) if (p.name().equalsIgnoreCase("globalRules")) n += p.params().size();
        return n;
    }

    private static void add(SiteRule r, Origin from, List<Keep> keeps, Map<String, Param> params) {
        if (r.keep() != null) keeps.add(new Keep(r.path() != null, split(r.keep().pattern()), from));
        else for (String s : split(r.remove().pattern())) put(params, s, from);
    }

    private static void put(Map<String, Param> to, String pattern, Origin from) {
        String n = new RuleDiff.Line("rules", pattern.replace("\\Q", "").replace("\\E", "")).readable().replace(".*", "*");
        to.putIfAbsent(n.toLowerCase(Locale.ROOT), new Param(n, from));
    }

    /** Splits "a|b(c|d)" at the bars outside brackets. */
    private static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        int depth = 0, from = 0;
        for (int i = 0; i <= s.length(); i++) {
            char c = i == s.length() ? '|' : s.charAt(i);
            if (c == '(') depth++; else if (c == ')') depth--;
            else if (c == '|' && (depth == 0 || i == s.length())) { if (i > from) out.add(s.substring(from, i)); from = i + 1; }
        }
        return out;
    }

    /** Short links that live under the platform's own domain. */
    private static final List<String> SHORT_SUBDOMAINS = List.of("v.douyin.com", "v.kuaishou.com", "vm.tiktok.com", "vt.tiktok.com", "p.pinduoduo.com");

    private static final Map<String, String> DOMAINS = Map.ofEntries(Map.entry("Douyin", "www.douyin.com"), Map.entry("Pornhub", "www.pornhub.com"), Map.entry("Amap", "www.amap.com"),
            Map.entry("VK", "vk.com"), Map.entry("Ozon", "www.ozon.ru"), Map.entry("Dzen", "dzen.ru"), Map.entry("Yandex", "ya.ru"),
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
