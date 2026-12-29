package app.linksweeper.core;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Codes that unlock the commemorative icons. Checked on the device: the app knows only the SHA-256 of each code. It is a
 * thank-you and not a lock, so anyone may build a copy without it. Nothing but icons depends on it.
 */
public final class Supporter {
    public static final int TIERS = 3;

    /** One list per tier, lowest first. To replace a code, add the new one, so that older ones keep working. */
    private static final List<List<String>> CODES = List.of(
            List.of("471a49b767640f85c4940df5924d15ddef03ed3d65b5643ba320817b6283da6f"),
            List.of("ce96f4a66790963949358b61ecd322fbbd076d064b8e6ff23da96a6632b45919"),
            List.of("d7359144b6cb37b22bec0506ea2961a5d495cb5413213971a372b8c7bd3293db"));

    private Supporter() { }

    /** The tier a code belongs to, or 0. A higher tier includes the lower ones. */
    public static int tier(String code) { return tier(code, CODES); }

    static int tier(String code, List<List<String>> codes) {
        String hash = hash(code);
        for (int i = codes.size(); i > 0; i--) if (codes.get(i - 1).contains(hash)) return i;
        return 0;
    }

    /** Spaces, dashes, small letters and the wide letters of Asian keyboards make no difference. */
    static String hash(String code) {
        return Hash.sha256("linksweeper-supporter:" + Normalizer.normalize(code, Normalizer.Form.NFKC).toUpperCase(Locale.ROOT).replaceAll("[^0-9A-Z]", ""));
    }
}
