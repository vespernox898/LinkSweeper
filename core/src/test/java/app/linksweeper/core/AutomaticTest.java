package app.linksweeper.core;

import static org.junit.Assert.*;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class AutomaticTest {
    private static ScanResult scan(String s) throws Exception { return new Scrubber(Rules.load(null, List.of(), null)).scan(s); }

    @Test public void onlyChosenPlatforms() throws Exception {
        ScanResult r = scan("look https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=abc nice");
        assertFalse(r.mayClean(Set.of()));
        assertFalse(r.mayClean(Set.of("Bilibili")));
        assertTrue(r.mayClean(Set.of("YouTube")));
        assertEquals("look https://www.youtube.com/watch?v=dQw4w9WgXcQ nice", r.rewrittenText());
    }

    @Test public void asksWhenAnythingIsLeftToDecide() throws Exception {
        Set<String> all = Set.of("YouTube", "Bilibili");
        assertFalse(scan("plain text").mayClean(all));
        assertFalse(scan("https://b23.tv/abc123").mayClean(all));
        assertFalse(scan("https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=abc https://b23.tv/abc123").mayClean(all));
        assertFalse(scan("https://www.youtube.com/watch?v=dQw4w9WgXcQ").mayClean(all));
    }
}
