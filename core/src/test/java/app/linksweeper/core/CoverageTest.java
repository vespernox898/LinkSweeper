package app.linksweeper.core;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

public class CoverageTest {
    private static Coverage.Site find(List<Coverage.Site> l, String name) { return l.stream().filter(s -> s.name().equals(name)).findFirst().orElse(null); }

    @Test public void bundledRules() throws Exception {
        List<Coverage.Site> l = Coverage.of(Rules.load(null, List.of(), null));
        assertEquals("Douyin", l.get(0).name());
        assertTrue(l.get(0).ownRule());
        assertTrue("both origins count", find(l, "YouTube").official() > 0 && find(l, "YouTube").ownRule());
        assertNotNull(find(l, "twitch"));
        Set<String> names = new HashSet<>();
        for (Coverage.Site s : l) {
            assertTrue("twice: " + s.name(), names.add(s.name().toLowerCase()));
            assertFalse(s.name(), s.name().toLowerCase().contains("test") && s.name().startsWith("clearurls"));
        }
        for (String gone : new String[] {"globalRules", "globalrules", "site.com", "amazon", "amazon search", "bilibili.com", "youtube", "linkedin learning", "google", "netflix", "spotify.com", "tb.cn"}) assertNull(gone, find(l, gone));
    }

    @Test public void detail() throws Exception {
        Rules r = Rules.load(null, List.of(), "douyin.com: foo, bar*");
        Coverage.Detail d = Coverage.detail(r, "Douyin");
        assertTrue(d.keeps().get(0).content() && d.keeps().get(0).allowed().isEmpty());
        assertEquals(List.of(new Coverage.Param("foo", Coverage.Origin.MINE), new Coverage.Param("bar*", Coverage.Origin.MINE)), d.params());
        assertEquals(List.of("v.douyin.com"), d.shortLinks());
        d = Coverage.detail(r, "Bilibili");
        assertEquals(List.of("b23.tv", "bili2233.cn"), d.shortLinks());
        assertTrue(d.params().contains(new Coverage.Param("vd_source", Coverage.Origin.CLEARURLS)));
        assertTrue(Coverage.detail(r, "Threads").params().contains(new Coverage.Param("igsh(id)?", Coverage.Origin.APP)));
        assertTrue(Coverage.detail(r, "Amazon").cutsPath());
        assertTrue(Coverage.detail(r, "YouTube").params().stream().noneMatch(p -> p.name().equals("list")));
        for (Coverage.Site s : Coverage.of(r)) { // every row can be opened and says something
            Coverage.Detail x = Coverage.detail(r, s.name());
            assertTrue(s.name(), !x.keeps().isEmpty() || !x.params().isEmpty() || x.unwraps() || x.cutsPath());
        }
    }

    @Test public void domains() {
        assertEquals("www.douyin.com", Coverage.domain("Douyin"));
        assertEquals("ebay.com", Coverage.domain("ebay"));
        assertEquals("yle.fi", Coverage.domain("yle.fi"));
        assertNull(Coverage.domain("alibaba cloud arms"));
        assertNull(Coverage.domain("a/../b.com"));
    }

    @Test public void followsAnUpdateAndOwnRules() throws Exception {
        String update = "{\"providers\":{\"new-site.example\":{\"urlPattern\":\"new-site\",\"rules\":[\"a\",\"b\"]},\"globalRules\":{\"urlPattern\":\".*\",\"rules\":[\"utm\"]},\"hop.example\":{\"urlPattern\":\"hop\",\"redirections\":[\"x=(.*)\"]}}}";
        String extra = "{\"providers\":{\"added.example\":{\"urlPattern\":\"added\",\"rules\":[\"z\"]}}}";
        List<Coverage.Site> l = Coverage.of(Rules.load(update, List.of(extra), "mine.example: ref\nyoutube.com: si"));
        assertEquals(new Coverage.Site("new-site.example", false, 2, 0, false, false), find(l, "new-site.example"));
        assertEquals(new Coverage.Site("added.example", false, 0, 1, false, false), find(l, "added.example"));
        assertEquals(new Coverage.Site("mine.example", false, 0, 0, true, false), find(l, "mine.example"));
        assertTrue(find(l, "hop.example").onlyRedirects());
        assertTrue(find(l, "YouTube").custom());
        assertNull(find(l, "twitch"));
    }

    /** docs/PLATFORMS.md is written from the rules. Run with -PwriteDocs after changing them. */
    @Test public void documentIsUpToDate() throws Exception {
        File doc = new File("../docs/PLATFORMS.md");
        String want = document();
        if (Boolean.getBoolean("writeDocs")) Files.write(doc.toPath(), want.getBytes(StandardCharsets.UTF_8));
        assertEquals("run gradle :core:test -PwriteDocs", want, new String(Files.readAllBytes(doc.toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n"));
    }

    private static String document() throws Exception {
        Map<String, String> chinese = new HashMap<>();
        List<String> keys = items("values", "platform_keys"), names = items("values-zh", "platform_names");
        for (int i = 0; i < keys.size(); i++) chinese.put(keys.get(i), names.get(i));
        StringBuilder own = new StringBuilder(), other = new StringBuilder(), hops = new StringBuilder();
        int a = 0, b = 0, c = 0;
        for (Coverage.Site s : Coverage.of(Rules.load(null, List.of(), null))) {
            String zh = chinese.get(s.name());
            if (s.ownRule()) { a++; own.append("| ").append(s.name()).append(zh == null ? "" : " (" + zh + ")").append(" | ✓ | ").append(s.official() == 0 ? "" : s.official()).append(" |\n"); }
            else if (s.onlyRedirects()) { c++; hops.append(c == 1 ? "" : ", ").append(s.name()); }
            else { b++; other.append("| ").append(s.name()).append(" | ").append(s.official()).append(" |\n"); }
        }
        return "# Supported platforms / 支持的平台\n\nThis page is generated from the rules that ship with the app (ClearURLs copy of " + Rules.BUNDLED_DATE + "). The app has the same list with icons, and there it follows every rule update. Sites that are missing here still lose common parameters such as `utm_source`.\n\n"
                + "本页根据 App 自带的规则自动生成（ClearURLs 规则日期：" + Rules.BUNDLED_DATE + "）。App 内也有这份列表，带有图标，并随规则更新而变化。不在列表中的网站，同样会去除 `utm_source` 等通用追踪参数。\n\n"
                + "## Own rules / 专用规则 (" + a + ")\n\n| Platform / 平台 | Own rule / 专用规则 | ClearURLs |\n| --- | --- | --- |\n" + own
                + "\n## Other sites / 其他网站 (" + b + ")\n\n| Site / 网站 | ClearURLs |\n| --- | --- |\n" + other
                + "\n## Redirects unwrapped / 可提取真实网址的跳转链接 (" + c + ")\n\n" + hops + "\n";
    }

    private static List<String> items(String folder, String array) throws Exception {
        String xml = new String(Files.readAllBytes(new File("../app/src/main/res/" + folder + "/strings.xml").toPath()), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("(?s)<string-array name=\"" + array + "\".*?</string-array>").matcher(xml);
        assertTrue(m.find());
        Matcher i = Pattern.compile("<item>(.*?)</item>").matcher(m.group());
        List<String> out = new java.util.ArrayList<>();
        while (i.find()) out.add(i.group(1));
        return out;
    }
}
