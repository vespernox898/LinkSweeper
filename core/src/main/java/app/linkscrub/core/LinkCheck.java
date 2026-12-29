package app.linkscrub.core;

import java.net.IDN;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Judges a link by its address alone. It connects to nothing, so finding nothing does not prove a link is safe. */
public final class LinkCheck {
    public enum Hint {
        /** Known service that records who opens the link. */
        LOGGER(true),
        /** Imitates a well-known name. */
        LOOKALIKE(true),
        /** Letters of different scripts in one name. */
        MIXED(true),
        /** Text before an @ that can be mistaken for the site. */
        LOGIN(true),
        /** Ends in a program or profile that would be installed. */
        FILE(true),
        NUMBER(false), SHORT(false), PLAIN(false);

        public final boolean serious;
        Hint(boolean serious) { this.serious = serious; }
    }

    private static final Set<String> LOGGERS = Set.of("grabify.link", "grabify.world", "iplogger.org", "iplogger.com", "iplogger.ru", "iplogger.co", "iplogger.info",
            "2no.co", "yip.su", "iplis.ru", "iplo.ru", "ezstat.ru", "02ip.ru", "ip-tracker.org", "blasze.com", "blasze.tk", "whatstheirip.com", "ps3cfw.com", "ipgrabber.ru", "ipgraber.ru");
    private static final Set<String> SHORT = Set.of("bit.ly", "tinyurl.com", "t.co", "is.gd", "v.gd", "goo.gl", "ow.ly", "cutt.ly", "rb.gy", "t.ly", "s.id", "shorturl.at", "tiny.cc",
            "buff.ly", "rebrand.ly", "dwz.cn", "suo.im", "t.cn", "url.cn", "reurl.cc", "lihi.cc", "pse.is");
    private static final List<String> NAMES = List.of("google", "youtube", "facebook", "instagram", "whatsapp", "telegram", "twitter", "discord", "tiktok", "reddit", "paypal", "amazon",
            "apple", "icloud", "microsoft", "netflix", "steamcommunity", "steampowered", "roblox", "binance", "coinbase", "github", "linkedin", "taobao", "tmall", "alipay", "weixin",
            "wechat", "douyin", "xiaohongshu", "bilibili", "pinduoduo", "zhihu", "weibo");
    /** Real sites of these companies that carry the name plus a word. */
    private static final Set<String> GENUINE = Set.of("google-analytics", "youtube-nocookie", "amazon-adsystem", "apple-cloudkit", "facebook-hardware");
    private static final Set<String> SECOND_LEVEL = Set.of("com", "co", "net", "org", "gov", "edu", "ac", "ne", "or", "go");
    private static final String FROM = "\u0430\u0435\u043E\u0440\u0441\u0443\u0445\u0456\u0458\u0455\u0501\u051B\u03BF\u03B1\u03BD\u03B9\u03C1\u04CF\u0131", TO = "aeopcyxijsdqoavipli";

    private LinkCheck() { }

    /** Every hint with the name it is about, or an empty text. */
    public static Map<Hint, String> check(String link) {
        Map<Hint, String> out = new EnumMap<>(Hint.class);
        Url u = Url.parse(link.trim());
        if (u == null) return out;
        String host = u.host.endsWith(".") ? u.host.substring(0, u.host.length() - 1) : u.host;
        try { host = IDN.toUnicode(host).toLowerCase(Locale.ROOT); } catch (RuntimeException ignored) { /* judged as written */ }
        if (u.origin.indexOf('@') >= 0) out.put(Hint.LOGIN, host);
        if (u.origin.regionMatches(true, 0, "http://", 0, 7)) out.put(Hint.PLAIN, "");
        String path = Url.decode(u.path).toLowerCase(Locale.ROOT);
        if (path.matches(".*\\.(apk|apks|xapk|exe|msi|scr|bat|cmd|jar|dmg|pkg|mobileconfig|ipa)")) out.put(Hint.FILE, path.substring(path.lastIndexOf('/') + 1));
        if (host.startsWith("[") || host.matches("[0-9.]+|0x[0-9a-f]+")) { out.put(Hint.NUMBER, host); return out; }

        String[] labels = host.split("\\.");
        int n = labels.length;
        if (n < 2) return out;
        int at = n >= 3 && labels[n - 1].length() == 2 && SECOND_LEVEL.contains(labels[n - 2]) ? n - 3 : n - 2;
        String site = String.join(".", List.of(labels).subList(at, n)), name = labels[at];
        if (LOGGERS.contains(site)) out.put(Hint.LOGGER, site);
        if (SHORT.contains(site)) out.put(Hint.SHORT, site);
        String like = imitated(labels, at, name);
        if (like != null) out.put(Hint.LOOKALIKE, like);
        for (String l : labels) if (mixed(l)) out.put(Hint.MIXED, host);
        return out;
    }

    private static String imitated(String[] labels, int at, String name) {
        if (NAMES.contains(name) || GENUINE.contains(name)) return null;
        String plain = skeleton(name);
        List<String> parts = new ArrayList<>(List.of(name.split("-")));
        for (String known : NAMES) {
            if (plain.equals(skeleton(known)) || parts.size() > 1 && parts.contains(known)) return known;
            for (int i = 0; i + 1 < at; i++) if (labels[i].equals(known) && SECOND_LEVEL.contains(labels[i + 1])) return known; // paypal.com.example.xyz
        }
        return null;
    }

    /** What a name looks like at a glance: accents, foreign twins and digits become the letters they resemble. */
    private static String skeleton(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : Normalizer.normalize(s, Normalizer.Form.NFD).toCharArray()) {
            if (Character.getType(c) == Character.NON_SPACING_MARK) continue;
            int i = FROM.indexOf(c);
            if (i >= 0) c = TO.charAt(i);
            b.append(switch (c) { case '0' -> 'o'; case '1', 'i' -> 'l'; case '3' -> 'e'; case '4' -> 'a'; case '5' -> 's'; default -> c; });
        }
        return b.toString().replace("rn", "m").replace("vv", "w");
    }

    private static boolean mixed(String label) {
        boolean latin = false, twin = false;
        for (int i = 0; i < label.length(); i++) {
            Character.UnicodeScript s = Character.UnicodeScript.of(label.charAt(i));
            latin |= s == Character.UnicodeScript.LATIN;
            twin |= s == Character.UnicodeScript.CYRILLIC || s == Character.UnicodeScript.GREEK;
        }
        return latin && twin;
    }
}
