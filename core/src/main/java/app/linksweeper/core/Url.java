package app.linksweeper.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Splits a URL without re-encoding or reordering anything that is kept. */
final class Url {
    String origin, host, path, query, fragment;

    /** Anything else, such as a backslash, is read differently by browsers and could pass one site off as another. */
    private static final Pattern HOST = Pattern.compile("[\\p{L}\\p{M}\\p{N}._-]{1,253}|\\[[0-9a-f:.]{2,45}]");

    /** Null when this is not an address with a plain host name. */
    static Url parse(String s) {
        int scheme = s.indexOf("://");
        if (scheme < 0) return null;
        Url u = new Url();
        int hash = s.indexOf('#');
        String rest = hash < 0 ? s : s.substring(0, hash);
        u.fragment = hash < 0 ? null : s.substring(hash + 1);
        int q = rest.indexOf('?');
        u.query = q < 0 ? null : rest.substring(q + 1);
        if (q >= 0) rest = rest.substring(0, q);
        int slash = rest.indexOf('/', scheme + 3);
        u.origin = slash < 0 ? rest : rest.substring(0, slash);
        u.path = slash < 0 ? "" : rest.substring(slash);
        String h = u.origin.substring(scheme + 3);
        h = h.substring(h.lastIndexOf('@') + 1);
        int port = h.indexOf(':', h.startsWith("[") ? h.indexOf(']') + 1 : 0);
        u.host = (port < 0 ? h : h.substring(0, port)).toLowerCase(Locale.ROOT);
        return u.origin.indexOf('\\') < 0 && HOST.matcher(u.host).matches() ? u : null;
    }

    void removeQuery(Predicate<String> test, List<Removed> out) { query = filter(query, test, out); }

    /** Fragments may hold parameters: "#a=1&b=2" or "#/song?id=1&userid=2". */
    void removeFragment(Predicate<String> test, List<Removed> out) {
        if (fragment == null || !fragment.contains("=") || fragment.startsWith(":~:")) return;
        int q = fragment.indexOf('?');
        if (q >= 0) {
            String kept = filter(fragment.substring(q + 1), test, out);
            fragment = fragment.substring(0, q) + (kept == null ? "" : "?" + kept);
        } else fragment = filter(fragment, test, out);
    }

    String param(String name) {
        if (query != null) for (String p : query.split("&")) {
            int eq = p.indexOf('=');
            if (eq > 0 && p.substring(0, eq).equals(name)) return p.substring(eq + 1);
        }
        return null;
    }

    private static String filter(String params, Predicate<String> test, List<Removed> out) {
        if (params == null) return null;
        List<String> kept = new ArrayList<>();
        boolean changed = false;
        for (String part : params.split("&", -1)) {
            int eq = part.indexOf('=');
            String name = decode(eq < 0 ? part : part.substring(0, eq));
            if (name.startsWith("amp;")) name = name.substring(4); // copied out of a page's source
            if (!name.isEmpty() && test.test(name)) {
                out.add(new Removed(name, eq < 0 ? "" : part.substring(eq + 1), Kind.of(name)));
                changed = true;
            } else kept.add(part);
        }
        if (!changed) return params;
        return kept.isEmpty() ? null : String.join("&", kept);
    }

    static String decode(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    @Override public String toString() {
        return origin + path + (query == null ? "" : "?" + query) + (fragment == null ? "" : "#" + fragment);
    }
}
