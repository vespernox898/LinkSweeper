package app.linksweeper.core;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.BeforeClass;
import org.junit.Test;

public class ScrubberTest {
    static Rules rules;
    static Scrubber s;

    @BeforeClass public static void load() throws Exception { rules = Rules.load(null, List.of(), null); s = new Scrubber(rules); }

    private static void cleaned(String in, String out) {
        ScanResult r = s.scan(in);
        assertEquals(in, 1, r.links().size());
        assertEquals(LinkResult.Status.CLEANED, r.links().get(0).status());
        assertEquals(out, r.links().get(0).cleaned());
        assertFalse("second pass must find nothing: " + out, s.scan(out).isInteresting());
    }

    private static void untouched(String text) {
        ScanResult r = s.scan(text);
        assertFalse(text, r.isInteresting());
        assertEquals(text, r.rewrittenText());
    }

    @Test public void allClearUrlsPatternsCompile() { assertEquals(0, rules.skippedPatterns); assertTrue(rules.providerCount() > 150); }

    @Test public void plainTextIsNeverTouched() {
        for (String t : new String[]{"", " ", "hello", "\u665A\u4E0A\u516D\u70B9\u5403\u996D\uFF1F", "a@x.com/abc", "price \uFFE5199\uFFE5 or $20$",
                "version 1.2.3/4 and file.com.txt", "http://", "https:// nothing", "line1\n\n  line2\t", "pay \u00A512345678\u00A5 today",
                "node.js/react vs vue", "C:\\a\\b https", "\uD83D\uDE00\uD83D\uDE00"}) untouched(t);
    }

    @Test public void harmlessLinksStaySilent() {
        for (String t : new String[]{"https://example.com/", "https://example.com/a?id=5&page=2#top", "https://www.youtube.com/watch?v=abc&t=30",
                "https://github.com/a/b?ref=main", "https://www.google.com/search?q=cats", "https://x.com/search?q=cats",
                "https://s.taobao.com/search?q=cup", "https://search.bilibili.com/all?keyword=cat", "https://m.weibo.cn/status/123"}) untouched(t);
    }

    @Test public void languageInThePath() {
        cleaned("https://www.bilibili.com/zh-Hant/video/BV1Ab4y1C7xx?from_spmid=a&from=b&mid=1&p=2&vd_source=abc", "https://www.bilibili.com/zh-Hant/video/BV1Ab4y1C7xx?p=2");
        cleaned("https://www.douyin.com/zh/video/7412345?from=x&foo=1", "https://www.douyin.com/zh/video/7412345");
        cleaned("https://www.netflix.com/us-en/title/80100172?s=a&trkid=1&vlang=en", "https://www.netflix.com/us-en/title/80100172");
        untouched("https://www.bilibili.com/zh-Hant/video/BV1Ab4y1C7xx?p=2");
        untouched("https://search.bilibili.com/zh-Hant/all?keyword=cat&page=2");
    }

    @Test public void platforms() {
        cleaned("https://www.iesdouyin.com/share/video/6918273131559881997/?region=US&mid=1&u_code=a&did=b&iid=c&with_sec_did=1",
                "https://www.douyin.com/video/6918273131559881997");
        cleaned("https://www.douyin.com/user/self?modal_id=7412345&from=x", "https://www.douyin.com/video/7412345");
        cleaned("https://www.bilibili.com/video/BV1Ab4y1C7xx/?p=2&share_source=copy_web&vd_source=abc", "https://www.bilibili.com/video/BV1Ab4y1C7xx/?p=2");
        cleaned("https://www.xiaohongshu.com/explore/66ab?xsec_token=T&xsec_source=pc&author_share=1", "https://www.xiaohongshu.com/explore/66ab?xsec_token=T");
        cleaned("https://x.com/a/status/19?s=46&t=abc", "https://x.com/a/status/19");
        cleaned("https://www.tiktok.com/@a/video/7?_t=1&_r=1", "https://www.tiktok.com/@a/video/7");
        cleaned("https://www.instagram.com/reel/C1/?igsh=abc", "https://www.instagram.com/reel/C1/");
        cleaned("https://www.threads.com/@a/post/1?xmt=abc", "https://www.threads.com/@a/post/1");
        cleaned("https://youtu.be/abc?si=xyz&t=9", "https://youtu.be/abc?t=9");
        cleaned("https://www.reddit.com/r/a/comments/1/b/?utm_source=share&context=3", "https://www.reddit.com/r/a/comments/1/b/?context=3");
        cleaned("https://item.taobao.com/item.htm?spm=a.b&id=68&ut_sk=1", "https://item.taobao.com/item.htm?id=68");
        cleaned("https://item.jd.com/100.html?utm_source=a&cu=true", "https://item.jd.com/100.html");
        cleaned("https://mobile.yangkeduo.com/goods.html?goods_id=5&refer_share_uin=a", "https://mobile.yangkeduo.com/goods.html?goods_id=5");
        cleaned("https://weibo.com/1/Abc?from=page&wm=3&wvr=6&mod=weibotime", "https://weibo.com/1/Abc");
        cleaned("https://www.zhihu.com/question/1?utm_psn=1&share_code=2", "https://www.zhihu.com/question/1");
        cleaned("https://www.facebook.com/reel/12?mibextid=a", "https://www.facebook.com/reel/12");
        cleaned("https://music.163.com/#/song?id=1&userid=2", "https://music.163.com/#/song?id=1");
        cleaned("https://example.com/?a=%20b&utm_source=x&c=1", "https://example.com/?a=%20b&c=1");
    }

    @Test public void disguisedHostsAreNotAccepted() {
        for (String t : new String[]{"https://evil.com\\.bilibili.com/video/?spm_id_from=1", "https://bilibili.com\\@evil.com/video/x?spm_id_from=1",
                "https://\u202Emoc.live/?utm_source=1", "https://" + "a.".repeat(10_000) + "/?utm_source=1"}) assertTrue(s.scan(t).links().isEmpty());
        assertNull(s.scan("https://bilibili.com@evil.com/video/x?spm_id_from=1").links().get(0).platform());
        cleaned("https://[2001:db8::1]:8443/a?utm_source=1", "https://[2001:db8::1]:8443/a");
    }

    @Test public void endlessPatternsAreRefused() {
        for (String p : new String[]{"(a+)+b", "((a*)b?)*", "(x{2,})+", "(?:[a-z]+)*$"}) assertTrue(p, Rules.repeatsARepeat(p));
        for (String p : new String[]{"utm_[a-z]*", "^https?:\\/\\/(?:[a-z0-9-]+\\.)*?example(?:\\.[a-z]{2,}){1,}", "(a|b)+", "[(+)]+", "(a\\+)+", "x{2}+"}) assertFalse(p, Rules.repeatsARepeat(p));
    }

    /** Sources written in the ClearURLs format must keep working when they are not the official one. */
    @Test public void ordinarySourcesLoseNothing() throws Exception {
        org.json.JSONObject all = new org.json.JSONObject(Rules.bundledClearUrls()).getJSONObject("providers");
        java.util.List<String> refused = new java.util.ArrayList<>();
        for (String name : all.keySet()) {
            org.json.JSONObject p = all.getJSONObject(name);
            if (Rules.repeatsARepeat(p.getString("urlPattern"))) refused.add(p.getString("urlPattern"));
            for (String key : new String[]{"rules", "referralMarketing", "exceptions"}) {
                org.json.JSONArray a = p.optJSONArray(key);
                if (a != null) for (int i = 0; i < a.length(); i++) if (Rules.repeatsARepeat(a.getString(i))) refused.add(a.getString(i));
            }
        }
        assertEquals(List.of(), refused);
    }

    @Test public void redirectsAreUnwrapped() {
        cleaned("https://link.zhihu.com/?target=https%3A//example.com/a%3Futm_source%3Dz", "https://example.com/a");
        cleaned("https://l.facebook.com/l.php?u=https%3A%2F%2Fexample.com%2Fa%3Ffbclid%3D1&h=2", "https://example.com/a");
        cleaned("https://www.youtube.com/redirect?event=v&q=https%3A%2F%2Fexample.com%2F", "https://example.com/");
    }

    @Test public void linkInsideShareTextIsFoundAndTheRestKept() {
        String head = "7.43 \u590D\u5236\u6253\u5F00\u6296\u97F3\uFF0C\u770B\u770B\u3010\u6807\u9898\u3011 ";
        ScanResult r = s.scan(head + "https://v.douyin.com/AbC123/ 09/12 a@b.cd");
        assertEquals("https://v.douyin.com/AbC123/", r.links().get(0).original());
        assertEquals(LinkResult.Status.SHORT_LINK, r.links().get(0).status());
        assertEquals("Douyin", r.links().get(0).platform());
        assertEquals(r.text(), r.rewrittenText());

        r = s.scan("\u770B\u8FD9\u4E2Ahttps://x.com/a/status/1?s=20\u3002\u5F88\u597D https://b23.tv/xx (https://youtu.be/a?si=1).");
        assertEquals("\u770B\u8FD9\u4E2Ahttps://x.com/a/status/1\u3002\u5F88\u597D https://b23.tv/xx (https://youtu.be/a).", r.rewrittenText());
    }

    @Test public void russianSites() {
        cleaned("https://vk.com/club1?ref=group_menu&ref_source=ad&trackcode=abc&w=wall-1_2", "https://vk.com/club1?w=wall-1_2");
        cleaned("https://m.vk.ru/away.php?to=https%3A%2F%2Fexample.com%2Fa&post=1", "https://example.com/a");
        cleaned("https://vkvideo.ru/video-1_2?ref_source=x&list=abc", "https://vkvideo.ru/video-1_2?list=abc");
        for (String t : new String[]{"https://vk.com/write-1?ref=start", "https://vk.me/bot?ref=start", "https://vk.com/app123?ref=a"}) untouched(t); // bots and mini apps read it
        cleaned("https://www.ozon.ru/product/cup-1/?asb=a&avtc=1&from_sku=2&at=x", "https://www.ozon.ru/product/cup-1/?at=x");
        cleaned("https://dzen.ru/a/Zabc?from=site&clid=1", "https://dzen.ru/a/Zabc");
        cleaned("https://yandex.ru/search/?text=cat&search_source=a&suggest_reqid=1", "https://yandex.ru/search/?text=cat");
        untouched("https://yandex.ru/maps/?ll=37.6,55.7&z=12");
        for (String t : new String[]{"https://vk.cc/abc12", "https://clck.ru/abc12", "https://ozon.ru/t/abc12"})
            assertEquals(t, LinkResult.Status.SHORT_LINK, s.scan(t).links().get(0).status());
    }

    @Test public void amap() {
        cleaned("https://uri.amap.com/marker?position=116.4,39.9&name=park&src=mypage&callnative=0", "https://uri.amap.com/marker?position=116.4,39.9&name=park&callnative=0");
        assertEquals(LinkResult.Status.SHORT_LINK, s.scan("https://surl.amap.com/abcd1234").links().get(0).status());
    }

    @Test public void adultSitesAreCleanedLikeAnyOther() {
        cleaned("https://www.pornhub.com/view_video.php?viewkey=abc123&t=30&utm_source=x&ref=y", "https://www.pornhub.com/view_video.php?viewkey=abc123&t=30");
        assertEquals("Pornhub", s.scan("https://cn.pornhub.com/view_video.php?viewkey=abc123").links().get(0).platform());
    }

    @Test public void linksWithoutScheme() {
        ScanResult r = s.scan("see v.douyin.com/AbC/ now");
        assertEquals(LinkResult.Status.SHORT_LINK, r.links().get(0).status());
        assertEquals("https://x.com/a/status/1", s.scan("x.com/a/status/1?s=20").links().get(0).cleaned());
    }

    @Test public void passphrases() {
        assertEquals(Passphrase.TAOBAO, s.scan("\uFFE5aB3dE5fG7hJ\uFFE5").passphrase());
        assertEquals(Passphrase.TAOBAO, s.scan("\u6253\u5F00\u6DD8\u5B9D (aB3dE5fG7hJ)").passphrase());
        assertEquals(Passphrase.DOUYIN, s.scan("\u590D\u5236\u6B64\u6761\u6D88\u606F\uFF0C\u6253\u5F00\u6296\u97F3\u641C\u7D22").passphrase());
        assertEquals(Passphrase.NONE, s.scan("(aB3dE5fG7hJ)").passphrase());
        String t = "\uFFE5aB3dE5fG7hJ\uFFE5 text";
        assertEquals(t, s.scan(t).rewrittenText());
    }

    @Test public void customRulesWin() throws Exception {
        Scrubber c = new Scrubber(Rules.load(null, List.of(), "example.com: foo, bar*\nyoutu.be: keep si\n# note"));
        assertEquals("https://a.example.com/?x=1", c.scan("https://a.example.com/?foo=1&x=1&bar_z=2").links().get(0).cleaned());
        assertFalse(c.scan("https://youtu.be/a?si=1").isInteresting());
    }

    @Test(timeout = 3000) public void longTextIsFast() {
        String t = "\u4F60\u597D world ".repeat(9000);
        untouched(t);
        untouched("https://example.com/" + "a/".repeat(4000));
    }

    @Test public void extraSourcesCannotSendLinksElsewhere() throws Exception {
        String evil = "{'providers':{'e':{'urlPattern':'.*','rules':['zz'],'rawRules':['good'],'redirections':['to=([^&]*)']}}}".replace('\'', '"');
        assertEquals(1, Rules.validate(evil));
        Scrubber c = new Scrubber(Rules.load(null, List.of(evil, "not json"), null));
        assertEquals("https://good.example.com/?to=https%3A%2F%2Fevil.test", c.scan("https://good.example.com/?zz=1&to=https%3A%2F%2Fevil.test").links().get(0).cleaned());
    }

    @Test public void expandedShortLinks() {
        LinkResult l = s.scan("https://v.douyin.com/AbC/").links().get(0);
        LinkResult r = s.expanded(l, "https://www.iesdouyin.com/share/video/69/?did=1&u_code=2");
        assertEquals("https://www.douyin.com/video/69", r.cleaned());
        assertEquals(2, r.removed().size());
        assertEquals(1, s.expanded(l, "https://www.iesdouyin.com/share/video/69/").removed().size());
        assertNull(s.expanded(l, "https://v.douyin.com/other/"));
    }

    @Test public void cheapFilter() {
        assertFalse(Scrubber.mayMatter("my password is hunter2"));
        assertFalse(Scrubber.mayMatter("847291"));
        assertTrue(Scrubber.mayMatter("see https://a.example/"));
    }

    @Test public void ruleDiff() throws Exception {
        String a = "{'providers':{'tiktok.com':{'urlPattern':'t','rules':['a','b']},'same':{'urlPattern':'s'}}}".replace('\'', '"');
        String b = "{'providers':{'tiktok.com':{'urlPattern':'t','rules':['b','(?:%3F)?c']},'same':{'urlPattern':'s'}}}".replace('\'', '"');
        List<RuleDiff.Change> d = RuleDiff.compare(a, b);
        assertEquals(1, d.size());
        assertEquals("c", d.get(0).added().get(0).readable());
        assertEquals("a", d.get(0).removed().get(0).pattern());
        assertTrue(RuleDiff.compare(b, b).isEmpty());
        assertEquals("TikTok", rules.platformOf("tiktok.com"));
        assertEquals("Weibo", rules.platformOf("weibo"));
        assertNull(rules.platformOf("globalRules"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Hash.sha256("abc"));
    }

    @Test public void onlyRealDouyinIsRewritten() throws Exception {
        Scrubber s = new Scrubber(Rules.load(null, java.util.List.of(), null));
        assertEquals("https://notdouyin.com/share/video/123", s.clean("https://notdouyin.com/share/video/123", 0, 0).cleaned());
        assertEquals("https://www.douyin.com/video/123", s.clean("https://www.iesdouyin.com/share/video/123/?share_sign=a", 0, 0).cleaned());
    }

    @Test public void textRightAfterALink() throws Exception {
        Scrubber s = new Scrubber(Rules.load(null, java.util.List.of(), null));
        for (String tail : new String[]{"\u3092\u898B\u3066", "\uB97C \uBCF4\uC138\uC694", "\u200B ok", ")"})
            assertEquals("https://youtu.be/aaaaaaaaaaa" + tail, s.scan("https://youtu.be/aaaaaaaaaaa?si=abc" + tail).rewrittenText());
        assertEquals("(https://en.wikipedia.org/wiki/A_(b))", s.scan("(https://en.wikipedia.org/wiki/A_(b)?utm_source=x)").rewrittenText());
    }

    @Test public void manyBracketsAreQuick() throws Exception {
        Scrubber s = new Scrubber(Rules.load(null, java.util.List.of(), null));
        long start = System.nanoTime();
        s.scan("https://example.com/" + ")".repeat(90_000));
        assertTrue(System.nanoTime() - start < 2_000_000_000L);
    }

    @Test public void escapedAmpersands() throws Exception {
        Scrubber s = new Scrubber(Rules.load(null, java.util.List.of(), null));
        assertEquals("https://example.com/?a=1", s.clean("https://example.com/?a=1&amp;utm_source=x", 0, 0).cleaned());
    }

    @Test public void deadShortLinks() throws Exception {
        Scrubber s = new Scrubber(Rules.load(null, java.util.List.of(), null));
        assertTrue(s.isDeadEnd("https://b23.tv/abc", "https://www.bilibili.com/?share=1"));
        assertFalse(s.isDeadEnd("https://t.co/abc", "https://example.com/"));
        assertFalse(s.isDeadEnd("https://b23.tv/abc", "https://www.bilibili.com/video/BV1"));
    }
}
