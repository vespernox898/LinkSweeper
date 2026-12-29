package app.linksweeper.core;

import java.util.regex.Pattern;

/**
 * Rule for one site. Exactly one of keep / remove applies to query parameters;
 * keep = "" means every parameter is dropped.
 */
record SiteRule(String platform, Pattern host, Pattern path, Pattern keep, Pattern remove) {
    static SiteRule of(String platform, String host, String path, String keep, String remove) {
        return new SiteRule(platform, c(host), path == null ? null : c(path), keep == null ? null : c(keep), remove == null ? null : c(remove));
    }

    private static Pattern c(String s) { return Pattern.compile(s, Pattern.CASE_INSENSITIVE); }

    /** Many sites put the language first, as in /zh-Hant/video/ or /intl-ja/track/. */
    private static final Pattern LANGUAGE = Pattern.compile("^/(-/)?(intl-)?[a-z]{2}([-_][A-Za-z]{2,4})?(?=/)");

    boolean matches(Url u) {
        return host.matcher(u.host).matches() && (path == null || path.matcher(u.path).lookingAt() || path.matcher(LANGUAGE.matcher(u.path).replaceFirst("")).lookingAt());
    }
}
