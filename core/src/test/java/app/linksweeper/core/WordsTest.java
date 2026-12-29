package app.linksweeper.core;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import org.junit.Test;

public class WordsTest {
    private static List<String> split(String s, boolean single) {
        List<String> out = new ArrayList<>();
        for (Words.Piece p : Words.split(s, single, 100)) out.add(s.substring(p.start(), p.end()));
        return out;
    }

    private static String pick(String s, boolean single, int... at) {
        BitSet b = new BitSet();
        for (int i : at) b.set(i);
        return Words.join(s, Words.split(s, single, 100), b);
    }

    @Test public void splitsWordsAndKeepsLinksWhole() {
        assertEquals(List.of("Meet", "me", ",", "7", "pm"), split("Meet me, 7 pm", false));
        assertEquals(List.of("see", "https://a.example/b?c=d-e", "now"), split("see https://a.example/b?c=d-e now", false));
        assertEquals(List.of(), split(" \n ", false));
    }

    @Test public void singleCharactersOnlyForEastAsianText() {
        assertEquals(List.of("\u660E", "\u5929", "meet", "\u5427", "\uD842\uDFB7"), split("\u660E\u5929meet\u5427\uD842\uDFB7", true));
    }

    @Test public void joinsWithoutChangingNeighbours() {
        assertEquals("Meet me, 7", pick("Meet me, 7 pm", false, 0, 1, 2, 3));
        assertEquals("Meet 7", pick("Meet me, 7 pm", false, 0, 3));
        assertEquals("\u660E\u5427", pick("\u660E\u5929\u89C1\u5427", true, 0, 3));
        assertEquals("a\nb", pick("a\nb", false, 0, 1));
        assertEquals("", pick("a b", false));
    }

    @Test public void marksNewLinesAndStopsAtTheLimit() {
        List<Words.Piece> p = Words.split("a\nb c", false, 2);
        assertEquals(2, p.size());
        assertFalse(p.get(0).newLine());
        assertTrue(p.get(1).newLine());
    }
}
