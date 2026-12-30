package app.linksweeper;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.util.EnumMap;
import java.util.Map;

/** Turns a link into a QR code on the device. Uses nothing from Android, so it is tested without a phone. */
final class QrCode {
    /** Light modules around the code; scanners need them to find it. */
    static final int QUIET = 4;
    private static final int SIDE = 1024;

    private QrCode() { }

    /** Null when the text is too long for any code. */
    static BitMatrix of(String text) {
        for (ErrorCorrectionLevel level : new ErrorCorrectionLevel[]{ErrorCorrectionLevel.M, ErrorCorrectionLevel.L}) {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, QUIET);
            hints.put(EncodeHintType.ERROR_CORRECTION, level);
            // Named only when needed: some scanners stumble over the extra header
            if (!text.chars().allMatch(c -> c < 128)) hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            try { return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints); }
            catch (WriterException | IllegalArgumentException e) { /* too long at this level */ }
        }
        return null;
    }

    /** Whole pixels per module, so the edges stay sharp. */
    static int scale(BitMatrix m) { return Math.max(4, SIDE / m.getWidth()); }

    /** Black on white in every theme, row by row. */
    static int[] pixels(BitMatrix m) {
        int k = scale(m), side = m.getWidth() * k;
        int[] out = new int[side * side];
        for (int y = 0; y < side; y++) for (int x = 0; x < side; x++) out[y * side + x] = m.get(x / k, y / k) ? 0xFF000000 : 0xFFFFFFFF;
        return out;
    }
}
