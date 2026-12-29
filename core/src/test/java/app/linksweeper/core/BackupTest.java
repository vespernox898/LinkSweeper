package app.linksweeper.core;

import static org.junit.Assert.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class BackupTest {
    private static final String HISTORY = "[{\"t\":5,\"u\":\"https://example.com/a\",\"h\":\"example.com\",\"p\":\"Example\",\"n\":2,\"k\":true,\"r\":\"si, utm_source\"}]";

    private static Map<String, Object> full() {
        Map<String, Object> m = new HashMap<>();
        m.put("style", "code"); m.put("night", "dark"); m.put("place", "island"); m.put("auto", "week"); m.put("autoMinute", 485);
        m.put("vivid", true); m.put("history", false); m.put("stats", true); m.put("keepText", false); m.put("autoNotify", false); m.put("iconsWithRules", false); m.put("local", true);
        m.put("glow", 2); m.put("chart", 1); m.put("share", 1); m.put("haptics", 0); m.put("clearAfter", 5); m.put("days", 30);
        m.put("custom", "example.com: ref, share_*\n# 中文 \"quoted\"");
        m.put("shared", "[{\"by\":\"Ann\",\"on\":true,\"t\":1700000000000,\"rules\":\"example.net: a\"}]");
        m.put("excluded", Set.of("com.example.one", "com.example.two")); m.put("trusted", Set.of("example.org")); m.put("automatic", Set.of("NetEase Music", "example.org"));
        m.put("sources", "[{\"url\":\"https://example.com/rules.json\",\"on\":true,\"t\":1700000000000,\"n\":12}]");
        m.put("total", 40); m.put("links", 9); m.put("today", 3); m.put("g0", 10); m.put("g1", 20); m.put("g2", 5); m.put("g3", 5);
        m.put("day", "2026-01-02"); m.put("links_day", "2026-01-02");
        m.put("platforms", "{\"YouTube\":40}"); m.put("links_today", "{\"YouTube\":1}"); m.put("colours", "{\"YouTube\":1}");
        m.put("days_by_platform", "{\"2026-01-02\":{\"YouTube\":3}}"); m.put("links_by_day", "{\"2026-01-02\":{\"YouTube\":1}}"); m.put("days_by_group", "{\"2026-01-02\":[1,2,0,0,1]}"); m.put("hours", "[0,3]");
        return m;
    }

    private static void same(Map<String, Object> want, Map<String, Object> got) {
        assertEquals(want.keySet(), got.keySet());
        for (String k : want.keySet()) {
            String w = String.valueOf(want.get(k)), g = String.valueOf(got.get(k));
            if (w.startsWith("{")) assertTrue(k, new JSONObject(w).similar(new JSONObject(g)));
            else if (want.get(k) instanceof String && w.startsWith("[")) assertTrue(k, new JSONArray(w).similar(new JSONArray(g)));
            else assertEquals(k, want.get(k), got.get(k));
        }
    }

    @Test public void everythingComesBack() throws Exception {
        assertEquals("the sample covers every key", Backup.keys(), full().keySet());
        Backup.Data d = Backup.read(Backup.write(full(), HISTORY, 77));
        same(full(), d.values());
        assertEquals(77, d.time());
        assertTrue(new JSONArray(HISTORY).similar(new JSONArray(d.history())));
        assertEquals(2, d.size("excluded"));
        assertEquals(1, d.size("sources"));
        assertEquals(0, new Backup.Data(0, Map.of(), null).size("sources"));
    }

    @Test public void consentAndNetworkLogStayOut() {
        Map<String, Object> m = full();
        m.put("consent", 1); m.put("asked", 1); m.put("consentTime", 5L); m.put("netHost", "secret.example"); m.put("paused", true);
        JSONObject o = new JSONObject(Backup.write(m, null, 1));
        assertEquals(Backup.keys(), o.getJSONObject("settings").keySet());
        assertFalse(o.has("history"));
        assertFalse(o.toString().contains("secret.example"));
    }

    @Test public void consentInAFileIsIgnored() throws Exception {
        JSONObject o = new JSONObject(Backup.write(full(), null, 1));
        o.getJSONObject("settings").put("consent", 1).put("somethingNew", "x");
        same(full(), Backup.read(o.toString()).values());
        assertNull(Backup.read(o.toString()).history());
    }

    @Test public void oneBadValueRefusesTheFile() {
        bad("style", "neon"); bad("style", 3); bad("local", "yes"); bad("autoMinute", 1440); bad("days", -1); bad("total", 1.5); bad("total", 9999999999L);
        bad("custom", new JSONObject()); bad("excluded", new JSONArray().put("a b")); bad("trusted", new JSONArray().put("a/b")); bad("trusted", "example.org");
        bad("sources", source("http://example.com/r.json")); bad("sources", source("file:///data/x")); bad("sources", source("https://")); bad("sources", new JSONArray().put(3));
        bad("sources", source("https://example.com/r.json").put(source("https://example.com/r.json").get(0)));
        bad("hours", new JSONArray(new int[25])); bad("days_by_group", new JSONObject().put("yesterday", new JSONArray())); bad("platforms", new JSONObject().put("a", "b"));
        bad("day", JSONObject.NULL);
    }

    private static JSONArray source(String url) { return new JSONArray().put(new JSONObject().put("url", url).put("on", true).put("t", 0).put("n", 0)); }

    private static void bad(String key, Object value) {
        JSONObject o = new JSONObject(Backup.write(full(), null, 1));
        o.getJSONObject("settings").put(key, value);
        refused(o.toString(), false);
    }

    @Test public void otherFilesAreRefused() {
        String good = Backup.write(full(), HISTORY, 1);
        for (String s : new String[] {"", "[]", "{}", "hello", "\0\1", good.substring(0, good.length() / 2), good.replace("linksweeper-backup", "other"),
                good.replace("https://example.com/a", "javascript:alert(1)"), "[".repeat(100_000), " ".repeat(Backup.MAX_SIZE + 1)}) refused(s, false);
        refused(good.replace("\"version\": 1", "\"version\": 2"), true);
    }

    private static void refused(String text, boolean newer) {
        try { Backup.read(text); } catch (Backup.Unusable e) { assertEquals(newer, e.newer); return; }
        fail("accepted: " + text.substring(0, Math.min(200, text.length())));
    }
}
