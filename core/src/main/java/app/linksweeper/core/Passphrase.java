package app.linksweeper.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** In-app share codes that carry no link. They can be recognised, not resolved, without the platform. */
public enum Passphrase {
    NONE, TAOBAO, DOUYIN;

    private static final String CUR = "[\uFFE5\u00A5\u20AC\u20A4\u20B3\u00A2\u20B4\u20B0$]";
    private static final Pattern CODE = Pattern.compile(CUR + "\\s?([A-Za-z0-9]{8,14})\\s?" + CUR);
    private static final Pattern PAREN_CODE = Pattern.compile("[(\uFF08/]([A-Za-z0-9]{11})[)\uFF09/]");
    private static final Pattern TAOBAO_HINT = Pattern.compile("\u6DD8\u5B9D|\u5929\u732B|\u6DD8\u53E3\u4EE4|\u6DD8\u5BF3");
    private static final Pattern DOUYIN_HINT = Pattern.compile("(\u6253\u5F00|\u590D\u5236).{0,12}\u6296\u97F3");

    static Passphrase find(String text) {
        Matcher m = CODE.matcher(text);
        while (m.find()) if (looksRandom(m.group(1))) return DOUYIN_HINT.matcher(text).find() ? DOUYIN : TAOBAO;
        if (TAOBAO_HINT.matcher(text).find()) {
            m = PAREN_CODE.matcher(text);
            while (m.find()) if (looksRandom(m.group(1))) return TAOBAO;
        }
        return DOUYIN_HINT.matcher(text).find() ? DOUYIN : NONE;
    }

    /** Mixed letters, or letters with digits: excludes prices and ordinary words. */
    private static boolean looksRandom(String s) {
        boolean lower = false, upper = false, digit = false;
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) digit = true;
            else if (Character.isUpperCase(c)) upper = true;
            else lower = true;
        }
        return (lower && upper) || (digit && (lower || upper));
    }
}
