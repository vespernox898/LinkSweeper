package app.linksweeper;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.zxing.common.BitMatrix;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/** Shows a clean link as a QR code to scan, save or share. The code is made on the device. */
public final class QrActivity extends Activity {
    private static final String LINKS = "links";
    private static final int MOST = 5;

    private String[] links;
    private int at;
    private Bitmap picture;
    private boolean saved;
    private Theme t;
    private Ui ui;

    static void open(Context c, List<String> links) {
        Intent i = new Intent(c, QrActivity.class).putExtra(LINKS, links.stream().limit(MOST).toArray(String[]::new));
        if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        c.startActivity(i);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        links = getIntent().getStringArrayExtra(LINKS);
        if (links == null || links.length == 0) { finish(); return; }
        if (b != null) { at = Math.min(b.getInt("at"), links.length - 1); saved = b.getBoolean("saved"); }
        t = Theme.of(this, App.get.store);
        ui = new Ui(this, t);
        build();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("at", at);
        b.putBoolean("saved", saved);
    }

    private void build() {
        LinearLayout sheet = ui.column();
        sheet.setBackground(t.popup(false));
        sheet.setClickable(true);
        sheet.setPadding(t.dp(18), t.dp(16), t.dp(18), t.dp(16));
        sheet.addView(ui.bold(getString(R.string.qr_title), 19), ui.margins(-1, -2, 0, 0, 0, 12));
        if (links.length > 1) {
            String[] names = new String[links.length];
            for (int i = 0; i < names.length; i++) names[i] = String.valueOf(i + 1);
            sheet.addView(ui.segments(names, at, i -> { at = i; saved = false; build(); }), ui.margins(-1, -2, 0, 0, 0, 12));
        }
        BitMatrix m = QrCode.of(links[at]);
        picture = null;
        if (m == null) sheet.addView(ui.text(getString(R.string.qr_long), 14, t.muted), ui.margins(-1, -2, 0, 0, 0, 12));
        else {
            int side = m.getWidth() * QrCode.scale(m);
            picture = Bitmap.createBitmap(QrCode.pixels(m), side, side, Bitmap.Config.ARGB_8888);
            ImageView v = new ImageView(this);
            v.setImageBitmap(picture);
            v.setContentDescription(getString(R.string.qr_title));
            v.setBackground(t.shape(0xFFFFFFFF, 0, 18));
            v.setClipToOutline(true);
            android.util.DisplayMetrics d = getResources().getDisplayMetrics();
            int size = Math.min(t.dp(280), Math.min(Math.round(d.heightPixels * .45f), d.widthPixels - t.dp(80)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(size, size);
            p.gravity = Gravity.CENTER_HORIZONTAL;
            p.bottomMargin = t.dp(12);
            sheet.addView(v, p);
        }
        TextView link = ui.mono(links[at], 13);
        link.setGravity(Gravity.CENTER);
        link.setMaxLines(3);
        link.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        sheet.addView(link, ui.margins(-1, -2, 0, 0, 0, 8));
        TextView note = ui.text(getString(R.string.qr_text), 12.5f, t.muted);
        note.setGravity(Gravity.CENTER);
        sheet.addView(note, ui.margins(-1, -2, 0, 0, 0, 12));

        LinearLayout buttons = ui.line();
        buttons.addView(ui.button(getString(R.string.copy), false, () -> { Popup.write(App.get, links[at]); toast(R.string.copied); }), Ui.weight(1));
        if (picture != null) {
            add(buttons, ui.button(getString(R.string.save), false, this::save));
            add(buttons, ui.button(getString(R.string.card_share), true, this::share));
        }
        sheet.addView(buttons);

        FrameLayout root = new FrameLayout(this);
        root.setOnClickListener(v -> finish());
        int wide = Math.min(getResources().getDisplayMetrics().widthPixels - t.dp(20), t.dp(460));
        Ui.CappedScroll scroll = new Ui.CappedScroll(this, Math.round(getResources().getDisplayMetrics().heightPixels * .9f));
        scroll.addView(sheet);
        root.addView(scroll, new FrameLayout.LayoutParams(wide, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        root.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets bars = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            root.setPadding(bars.left, bars.top, bars.right, bars.bottom + t.dp(10));
            return in;
        });
        setContentView(root);
        getWindow().getInsetsController().setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
    }

    private void add(LinearLayout buttons, TextView b) {
        LinearLayout.LayoutParams p = Ui.weight(1);
        p.setMarginStart(t.dp(8));
        buttons.addView(b, p);
    }

    private void toast(int s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private void save() {
        try {
            if (!saved) ShareCard.save(this, picture);
            saved = true;
            toast(R.string.card_saved);
        } catch (IOException | RuntimeException e) { toast(R.string.card_failed); }
    }

    /** Shares a copy from the cache, so nothing is added to the gallery. */
    private void share() {
        try {
            Uri u = Pictures.keep(this, picture);
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(ClipData.newRawUri("", u));
            startActivity(Intent.createChooser(i, getString(R.string.card_share)));
        } catch (IOException | RuntimeException e) { toast(R.string.card_failed); }
    }

    /** Lets the app chosen in the share sheet read the pictures in one cache folder, and nothing else. */
    public static final class Pictures extends ContentProvider {
        private static final long KEEP = 24 * 60 * 60_000L;

        private static File folder(Context c) { return new File(c.getCacheDir(), "qr"); }

        static Uri keep(Context c, Bitmap b) throws IOException {
            File dir = folder(c);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no folder");
            File[] old = dir.listFiles();
            // An app may still be sending the last one
            if (old != null) for (File f : old) if (System.currentTimeMillis() - f.lastModified() > KEEP) f.delete();
            File f = new File(dir, "LinkSweeper-" + System.currentTimeMillis() + ".png");
            try (OutputStream out = new FileOutputStream(f)) { if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("not written"); }
            return new Uri.Builder().scheme("content").authority(c.getPackageName() + ".qr").appendPath(f.getName()).build();
        }

        private File file(Uri u) throws FileNotFoundException {
            String name = u.getLastPathSegment();
            if (name == null || !name.matches("LinkSweeper-\\d+\\.png")) throw new FileNotFoundException();
            File f = new File(folder(getContext()), name);
            if (!f.isFile()) throw new FileNotFoundException();
            return f;
        }

        @Override public boolean onCreate() { return true; }
        @Override public String getType(Uri u) { return "image/png"; }

        @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
            if (!"r".equals(mode)) throw new FileNotFoundException("read only");
            return ParcelFileDescriptor.open(file(u), ParcelFileDescriptor.MODE_READ_ONLY);
        }

        @Override public Cursor query(Uri u, String[] columns, String where, String[] values, String order) {
            String[] names = columns == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : columns;
            MatrixCursor out = new MatrixCursor(names, 1);
            try {
                File f = file(u);
                Object[] row = new Object[names.length];
                for (int i = 0; i < names.length; i++) row[i] = OpenableColumns.DISPLAY_NAME.equals(names[i]) ? f.getName() : OpenableColumns.SIZE.equals(names[i]) ? f.length() : null;
                out.addRow(row);
            } catch (FileNotFoundException ignored) { /* no row */ }
            return out;
        }

        @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
        @Override public int delete(Uri u, String where, String[] values) { throw new UnsupportedOperationException(); }
        @Override public int update(Uri u, ContentValues v, String where, String[] values) { throw new UnsupportedOperationException(); }
    }
}
