package app.linksweeper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.Binarizer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Reads QR codes on the device. */
final class Qr {
    private static final int LARGEST = 2048;
    private static final Map<DecodeHintType, ?> HARD = Map.of(DecodeHintType.TRY_HARDER, true, DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));

    private Qr() { }

    static String read(LuminanceSource s, boolean hard) {
        String text = read(new HybridBinarizer(s), hard);
        if (text == null && hard) text = read(new GlobalHistogramBinarizer(s), true);
        return text == null && hard ? read(new HybridBinarizer(s.invert()), true) : text;
    }

    private static String read(Binarizer b, boolean hard) {
        try { return new QRCodeReader().decode(new BinaryBitmap(b), hard ? HARD : null).getText(); }
        catch (ReaderException | RuntimeException e) { return null; }
    }

    /** Null when the picture holds no readable code. Large pictures are scaled down while they are decoded. */
    static String read(Context c, Uri picture) throws IOException {
        Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(), picture), (d, info, src) -> {
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w = info.getSize().getWidth(), h = info.getSize().getHeight(), most = Math.max(w, h);
            if (most > LARGEST) d.setTargetSize(Math.max(1, (int) ((long) w * LARGEST / most)), Math.max(1, (int) ((long) h * LARGEST / most)));
        });
        for (int i = 0; i < 3; i++) { // a code that fills the picture is often easier to read when smaller
            int w = b.getWidth(), h = b.getHeight();
            int[] pixels = new int[w * h];
            b.getPixels(pixels, 0, w, 0, 0, w, h);
            for (int k = 0; k < pixels.length; k++) if (pixels[k] >>> 24 < 128) pixels[k] = -1; // see-through counts as white
            String text = read(new RGBLuminanceSource(w, h, pixels), true);
            if (text != null || Math.max(w, h) < 400) return text;
            b = Bitmap.createScaledBitmap(b, w / 2, h / 2, true);
        }
        return null;
    }
}
