package app.linksweeper.core;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes a text apart so single words can be picked. On Android the system's own dictionary splits Chinese and Japanese. */
public final class Words {
    /** One piece at [start, end) of the text; {@code newLine} when a line break stands before it. */
    public record Piece(int start, int end, boolean newLine) { }

    private static final Pattern LINK = Pattern.compile("https?://[!-~]+", Pattern.CASE_INSENSITIVE);

    private Words() { }

    /** @param single one piece per Chinese, Japanese or Korean character; words with letters stay whole */
    public static List<Piece> split(String text, boolean single, int most) {
        List<Piece> out = new ArrayList<>();
        BreakIterator words = BreakIterator.getWordInstance(Locale.ROOT);
        words.setText(text);
        Matcher link = LINK.matcher(text);
        int at = 0, end;
        boolean more = link.find(), newLine = false;
        while (at < text.length() && out.size() < most) {
            if (more && link.start() < at) { more = link.find(at); continue; }
            if (more && link.start() == at) end = link.end();
            else {
                end = words.following(at);
                if (end == BreakIterator.DONE) end = text.length();
                if (more && end > link.start()) end = link.start();
                int c = text.codePointAt(at);
                if (single && alone(c)) end = at + Character.charCount(c);
            }
            if (text.substring(at, end).isBlank()) newLine |= text.substring(at, end).indexOf('\n') >= 0;
            else { out.add(new Piece(at, end, newLine && !out.isEmpty())); newLine = false; }
            at = end;
        }
        return out;
    }

    /** The picked pieces as text. Neighbours keep what stood between them; others get a space where words need one. */
    public static String join(String text, List<Piece> pieces, BitSet picked) {
        StringBuilder b = new StringBuilder();
        int last = -1;
        for (int i = picked.nextSetBit(0); i >= 0 && i < pieces.size(); i = picked.nextSetBit(i + 1)) {
            Piece p = pieces.get(i);
            if (last >= 0) {
                if (last == i - 1) b.append(text, pieces.get(last).end(), p.start());
                else if (spaced(b.codePointBefore(b.length())) && spaced(text.codePointAt(p.start()))) b.append(' ');
            }
            b.append(text, p.start(), p.end());
            last = i;
        }
        return b.toString();
    }

    private static boolean alone(int c) {
        Character.UnicodeScript s = Character.UnicodeScript.of(c);
        return s == Character.UnicodeScript.HAN || s == Character.UnicodeScript.HIRAGANA || s == Character.UnicodeScript.KATAKANA || s == Character.UnicodeScript.HANGUL;
    }

    private static boolean spaced(int c) { return Character.isLetterOrDigit(c) && (!alone(c) || Character.UnicodeScript.of(c) == Character.UnicodeScript.HANGUL); }
}
