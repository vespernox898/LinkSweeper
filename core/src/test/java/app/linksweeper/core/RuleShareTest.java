package app.linksweeper.core;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

public class RuleShareTest {
    private static String clean(String shared, String custom, String url) throws Exception {
        return new Scrubber(Rules.load(null, List.of(), custom, List.of(shared))).scan(url).rewrittenText();
    }

    @Test public void writesWhatItReads() {
        RuleShare.File f = RuleShare.parse("\uFEFF# LinkSweeper rules\r\n# by:  小明\u202E \r\n\r\nExample.com:ref,  share_*\r\nshop.example.org: keep id\nexample.com: ref, share_*\n");
        assertEquals("小明", f.by());
        assertEquals(2, f.rules().size());
        assertEquals(0, f.skipped());
        assertEquals("example.com: ref, share_*", f.rules().get(0).line());
        assertEquals(f, RuleShare.parse(RuleShare.write(f.by(), f.rules())));
        assertEquals("", RuleShare.parse(RuleShare.write("", f.rules())).by());
    }

    @Test public void refusesWhatIsNotARule() {
        for (String bad : new String[] {"com: a", "co.uk: a", "com.cn: a", "*: a", "*.example.com: a", "example.com:", "example.com: a*b*c*d", "example.com: keep *", "example.com: a|b", "example.com: (a+)+",
                "https://example.com: a", "example.com/x: a", "127.0.0.1: a", "hello", "exa mple.com: a", "example.com: \\Ea\\Q", "-a.com: x"})
            assertEquals(bad, 1, RuleShare.parse(bad).skipped());
        assertTrue(RuleShare.parse("example.com: *").rules().get(0).all());
        assertTrue(RuleShare.parse("x".repeat(RuleShare.MOST_TEXT + 1)).rules().isEmpty());
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < RuleShare.MOST_RULES + 7; i++) many.append("a").append(i).append(".example: x\n");
        assertEquals(RuleShare.MOST_RULES, RuleShare.parse(many.toString()).rules().size());
        assertEquals(7, RuleShare.parse(many.toString()).skipped());
        assertEquals(30, RuleShare.name("长".repeat(99)).length());
    }

    @Test public void sharedRulesOnlyRemoveMore() throws Exception {
        assertEquals("https://example.com/a?id=1", clean("example.com: ref", null, "https://example.com/a?id=1&ref=2"));
        assertEquals("https://example.com/a?id=1", clean("example.com: keep id", null, "https://example.com/a?id=1&x=2"));
        // cannot protect a tracker
        assertEquals("https://example.com/a", clean("example.com: keep utm_source", null, "https://example.com/a?utm_source=2"));
        assertFalse(clean("facebook.com: keep fbclid", null, "https://www.facebook.com/x?fbclid=1").contains("fbclid"));
        // cannot break a page whose needs are known
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", clean("youtube.com: *", null, "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=1"));
        // the user's own rule wins
        assertEquals("https://example.com/a?ref=2", clean("example.com: ref", "example.com: keep ref", "https://example.com/a?ref=2&b=3"));
    }

    @Test public void storage() throws Exception {
        List<RuleShare.Group> g = List.of(new RuleShare.Group("小明", true, 5, RuleShare.parse("example.com: a").rules()), new RuleShare.Group("", false, 6, RuleShare.parse("example.org: keep b").rules()));
        assertEquals(g, RuleShare.load(RuleShare.store(g)));
        for (String bad : new String[] {"{}", "[{}]", "[{\"by\":\"a\",\"on\":true,\"t\":1,\"rules\":\"com: x\"}]", "[{\"by\":\"a\\n\",\"on\":true,\"t\":1,\"rules\":\"a.com: x\"}]"})
            try { RuleShare.load(bad); fail(bad); } catch (org.json.JSONException expected) { /* good */ }
    }
}
