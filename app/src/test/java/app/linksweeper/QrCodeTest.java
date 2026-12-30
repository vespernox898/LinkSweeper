package app.linksweeper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.Test;

public class QrCodeTest {
    private static String readBack(String link) throws Exception {
        BitMatrix m = QrCode.of(link);
        assertNotNull(m);
        int side = m.getWidth() * QrCode.scale(m);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(side, side, QrCode.pixels(m))))).getText();
    }

    @Test public void theCodeHoldsExactlyTheLink() throws Exception {
        for (String s : new String[]{
                "https://www.youtube.com/watch?v=aaaaaaaaaaa",
                "https://www.xiaohongshu.com/explore/000000000000000000000000?xsec_token=AB%3D%3D",
                "https://example.com/?a=1&b=2#part",
                "https://example.com/\u4F60\u597D?q=\u00E9\u0436",
                "https://example.com/" + "a".repeat(1200)}) assertEquals(s, readBack(s));
    }

    @Test public void veryLongLinksUseTheLighterLevelAndThenGiveUp() throws Exception {
        String fits = "https://example.com/" + "a".repeat(2700);
        assertEquals(fits, readBack(fits));
        assertNull(QrCode.of("https://example.com/" + "a".repeat(3000)));
    }

    @Test public void theCodeKeepsItsWhiteEdge() {
        BitMatrix m = QrCode.of("https://example.com/");
        for (int i = 0; i < m.getWidth(); i++) for (int k = 0; k < QrCode.QUIET; k++) {
            assertFalse(m.get(i, k));
            assertFalse(m.get(k, i));
        }
    }
}
