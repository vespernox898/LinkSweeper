package app.linksweeper;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextPaint;
import android.text.TextUtils;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;

/** A picture of the user's own numbers to post elsewhere. It shows counts only, never a link. */
final class ShareCard {
    static final int W = 1080, H = 1440;

    private ShareCard() { }

    static Bitmap draw(Context x, Theme t, Store store, int items, int links, String span, List<Store.Rank> ranks) {
        Ui ui = new Ui(x, t);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new LinearGradient(0, 0, W * .4f, H, 0xFF0C1130, 0xFF06070F, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        glow(c, p, 960, 60, 720, 0x9A5B7CFF);
        glow(c, p, 1060, 520, 560, 0x7AB45CFF);
        glow(c, p, 40, 1420, 640, 0x5AF27FD8);
        p.setShader(null);

        text(c, p, x.getString(R.string.card_title), 72, 142, 42, 0xE6FFFFFF, true, W - 144);
        String big = String.format(Locale.getDefault(), "%,d", items);
        p.setShader(new LinearGradient(72, 180, 700, 420, new int[]{0xFFFFFFFF, 0xFFA9C4FF, 0xFFF0B6FF}, null, Shader.TileMode.CLAMP));
        text(c, p, big, 64, 388, 250, Color.WHITE, true, W - 128);
        p.setShader(null);
        text(c, p, x.getString(R.string.card_sum, links), 72, 470, 40, 0xCCFFFFFF, false, W - 144);
        text(c, p, span, 72, 526, 30, 0x99FFFFFF, false, W - 144);

        int rows = Math.min(5, ranks.size());
        if (rows > 0) {
            float top = 580, bottom = top + 104 + rows * 98;
            p.setColor(0x1FFFFFFF);
            c.drawRoundRect(48, top, W - 48, bottom, 52, 52, p);
            text(c, p, x.getString(R.string.rank_title), 88, top + 66, 34, 0xCCFFFFFF, false, W - 176);
            float most = 0;
            for (int i = 0; i < rows; i++) most = Math.max(most, ranks.get(i).average());
            for (int i = 0; i < rows; i++) {
                Store.Rank r = ranks.get(i);
                float y = top + 96 + i * 98;
                c.drawBitmap(Pile.block(x, t, r.platform(), 68), 88, y + 4, p);
                String value = x.getString(R.string.rank_value, number(r.average()));
                p.setTextSize(34);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                float wide = p.measureText(value);
                text(c, p, value, W - 88 - wide, y + 38, 34, Color.WHITE, true, 400);
                text(c, p, ui.platformName(r.platform()), 184, y + 38, 36, Color.WHITE, true, W - 88 - wide - 24 - 184);
                p.setColor(0x26FFFFFF);
                c.drawRoundRect(184, y + 56, W - 88, y + 68, 6, 6, p);
                p.setColor(t.platformColors()[store.colour(r.platform())]);
                c.drawRoundRect(184, y + 56, 184 + Math.max(12, (W - 88 - 184) * r.average() / most), y + 68, 6, 6, p);
            }
        }

        Drawable icon = x.getApplicationInfo().loadIcon(x.getPackageManager());
        c.save();
        Path cut = new Path();
        cut.addRoundRect(72, 1254, 184, 1366, 28, 28, Path.Direction.CW);
        c.clipPath(cut);
        icon.setBounds(72, 1254, 184, 1366);
        icon.draw(c);
        c.restore();
        boolean online = !BuildConfig.REPO.isEmpty();
        float room = W - 212 - (online ? 260 : 72);
        text(c, p, x.getString(R.string.app_name), 212, 1304, 44, Color.WHITE, true, room);
        text(c, p, online ? "github.com/" + BuildConfig.REPO : x.getString(R.string.card_line), 212, 1354, 30, 0xB3FFFFFF, false, room);
        if (online) code(c, p, "https://github.com/" + BuildConfig.REPO, W - 72 - 152, 1234, 152);
        return b;
    }

    static String number(float v) { return v >= 10 || v == Math.round(v) ? String.valueOf(Math.round(v)) : String.format(Locale.getDefault(), "%.1f", v); }

    private static void glow(Canvas c, Paint p, float x, float y, float r, int color) {
        p.setShader(new RadialGradient(x, y, r, color, color & 0xFFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
    }

    /** One line; made smaller, then cut, if it does not fit. */
    private static void text(Canvas c, TextPaint p, String s, float x, float y, float size, int color, boolean bold, float room) {
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setColor(color);
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > room) p.setTextSize(Math.max(size * .7f, size * room / w));
        c.drawText(TextUtils.ellipsize(s, p, room, TextUtils.TruncateAt.END).toString(), x, y, p);
    }

    private static void code(Canvas c, Paint p, String link, float x, float y, float size) {
        try {
            BitMatrix m = new QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, java.util.Map.of(com.google.zxing.EncodeHintType.MARGIN, 0));
            p.setColor(Color.WHITE);
            c.drawRoundRect(x - 14, y - 14, x + size + 14, y + size + 14, 18, 18, p);
            p.setColor(0xFF06070F);
            float cell = size / m.getWidth();
            for (int i = 0; i < m.getWidth(); i++) for (int k = 0; k < m.getHeight(); k++) if (m.get(i, k)) c.drawRect(x + i * cell, y + k * cell, x + (i + 1) * cell + .4f, y + (k + 1) * cell + .4f, p);
        } catch (com.google.zxing.WriterException ignored) { /* the address is printed as well */ }
    }

    /** Puts the picture into the gallery. An app needs no permission for its own pictures. */
    static Uri save(Context x, Bitmap b) throws IOException {
        ContentResolver r = x.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, "LinkSweeper-" + System.currentTimeMillis() + ".png");
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LinkSweeper");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (u == null) throw new IOException("no gallery");
        try (OutputStream out = r.openOutputStream(u)) {
            if (out == null || !b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("not written");
        } catch (IOException | RuntimeException e) { r.delete(u, null, null); throw e; }
        v.clear();
        v.put(MediaStore.Images.Media.IS_PENDING, 0);
        r.update(u, v, null, null);
        return u;
    }
}
