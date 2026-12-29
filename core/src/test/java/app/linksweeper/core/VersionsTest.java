package app.linksweeper.core;

import static org.junit.Assert.*;
import org.junit.Test;

public class VersionsTest {
    @Test public void comparesNumbersNotText() {
        assertTrue(Versions.newer("0.10.0", "0.9.1"));
        assertTrue(Versions.newer("1.0", "0.9.9"));
        assertFalse(Versions.newer("0.9.1", "0.10.0"));
        assertFalse(Versions.newer("1.0.0", "1.0"));
    }

    @Test public void oddTagsAnnounceNothing() {
        assertFalse(Versions.newer("nightly", "0.1.0"));
        assertFalse(Versions.newer("9.0-beta", "0.1.0"));
        assertFalse(Versions.newer("", "0.1.0"));
    }
}
