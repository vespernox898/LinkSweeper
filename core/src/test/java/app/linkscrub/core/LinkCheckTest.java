package app.linkscrub.core;

import static org.junit.Assert.*;

import app.linkscrub.core.LinkCheck.Hint;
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
}
