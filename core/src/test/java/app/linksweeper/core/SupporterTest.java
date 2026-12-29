package app.linksweeper.core;

import static org.junit.Assert.*;
import java.util.List;
import org.junit.Test;

public class SupporterTest {
    private static final List<List<String>> CODES = List.of(
            List.of(Supporter.hash("AAAA-1111")), List.of(Supporter.hash("BBBB-2222"), Supporter.hash("BBBB-3333")), List.of(Supporter.hash("CCCC-4444")));

    @Test public void findsTheTier() {
        assertEquals(1, Supporter.tier("AAAA-1111", CODES));
        assertEquals(2, Supporter.tier("BBBB-2222", CODES));
        assertEquals(2, Supporter.tier("BBBB-3333", CODES));
        assertEquals(3, Supporter.tier("CCCC-4444", CODES));
    }

    @Test public void forgivesHowItIsTyped() {
        assertEquals(1, Supporter.tier("  aaaa 1111\n", CODES));
        assertEquals(1, Supporter.tier("AAAA1111", CODES));
        assertEquals(1, Supporter.tier("\uFF21\uFF21AA\uFF0D1111", CODES)); // full-width
    }

    @Test public void refusesEverythingElse() {
        for (String s : new String[] {"", "-", "AAAA", "AAAA-1112", "AAAA-1111-BBBB-2222"}) {
            assertEquals(s, 0, Supporter.tier(s, CODES));
            assertEquals(s, 0, Supporter.tier(s));
        }
    }
}
