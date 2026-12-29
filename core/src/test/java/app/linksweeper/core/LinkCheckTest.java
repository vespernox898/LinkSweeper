package app.linksweeper.core;

import static org.junit.Assert.*;

import app.linksweeper.core.LinkCheck.Hint;
import java.util.Set;
import org.junit.Test;

public class LinkCheckTest {
    private static void is(String link, Hint... hints) { assertEquals(link, Set.of(hints), LinkCheck.check(link).keySet()); }

    @Test public void ordinaryLinksGiveNoHints() {
        for (String s : new String[]{"https://www.google.com/search?q=a", "https://www.google.com.hk/", "https://www.amazon.co.uk/dp/B0", "https://www.youtube-nocookie.com/embed/a", "https://example.com/a.html",
                "https://news.example.co.jp/", "https://m.weibo.cn/status/1", "https://www.xiaohongshu.com/explore/1", "https://\u4F8B\u5B50.com/", "https://b\u00FCcher.example/", "https://pineapple.com/", "https://googleblog.com/", "not a link"}) is(s);
    }

    @Test public void warnsAboutKnownLoggers() { is("https://grabify.link/ABC", Hint.LOGGER); is("https://www.iplogger.org/x", Hint.LOGGER); }

    @Test public void warnsAboutImitations() {
        for (String s : new String[]{"https://paypa1.com/", "https://g00gle.com/", "https://rnicrosoft.com/", "https://paypal-login.com/", "https://www.paypal.com.example.xyz/", "https://disc\u00F6rd.com/", "https://xn--discrd-zxa.com/"}) is(s, Hint.LOOKALIKE);
        is("https://p\u0430ypal.com/", Hint.LOOKALIKE, Hint.MIXED);
        assertEquals("paypal", LinkCheck.check("https://paypa1.com/").get(Hint.LOOKALIKE));
    }

    @Test public void warnsAboutTheRest() {
        is("https://www.apple.com@example.xyz/", Hint.LOGIN);
        is("http://example.com/", Hint.PLAIN);
        is("http://192.168.1.1/x", Hint.PLAIN, Hint.NUMBER);
        is("https://3232235777/", Hint.NUMBER);
        is("https://bit.ly/abc", Hint.SHORT);
        is("https://example.com/files/App.APK?x=1", Hint.FILE);
    }

    @Test public void onlyDeceptionRaisesAnAlarm() {
        for (String s : new String[]{"https://github.com/a/b/releases/download/v1/app.apk", "http://192.168.1.1/", "https://bit.ly/abc", "http://example.com/", "https://appie.nl/", "https://p16-sign.tiktokcdn-us.com/a",
                "https://someone.github.io/", "https://apple-dns.net/", "https://cdn.discordapp.com/a", "https://www.paypalobjects.com/a", "https://steamcommunity.com/id/a", "https://store.steampowered.com/app/1",
                "https://music.apple.com/us/a", "https://t.me/a", "https://www-paypal-com.translate.goog/", "https://web.archive.org/web/2020/https://www.google.com/", "https://item.taobao.com/item.htm?id=1",
                "https://detail.tmall.com/a", "https://mp.weixin.qq.com/s/a", "https://docs.google.com/a", "https://www.amazon.co.jp/dp/B0", "https://google.github.io/a", "https://learn.microsoft.com/zh-cn/"})
            assertTrue(s, LinkCheck.alarms(s).isEmpty());
        for (String s : new String[]{"https://grabify.link/A", "https://paypa1.com/", "https://p\u0430ypal.com/", "https://www.apple.com@example.xyz/", "https://apple-dns.xyz/"}) assertFalse(s, LinkCheck.alarms(s).isEmpty());
    }

    @Test public void namesTheRegisteredSite() {
        assertEquals("example.xyz", LinkCheck.site("https://www.paypal.com.example.xyz/a"));
        assertEquals("example.xyz", LinkCheck.site("https://www.apple.com@example.xyz/"));
        assertEquals("amazon.co.uk", LinkCheck.site("https://www.amazon.co.uk/a"));
        assertEquals("192.168.1.1", LinkCheck.site("http://192.168.1.1/a"));
    }

    @Test public void theScannerFindsDeceptiveLinksInText() {
        Scrubber s = new Scrubber(new Rules());
        for (String l : new String[]{"https://grabify.link/ABC", "https://www.apple.com@example.xyz/a", "https://p\u0430ypal.com/login", "https://xn--pypal-4ve.com/a"}) {
            ScanResult r = s.scan("look " + l + " now");
            assertEquals(l, 1, r.links().size());
            assertFalse(l, LinkCheck.alarms(r.links().get(0).cleaned()).isEmpty());
        }
    }
}
