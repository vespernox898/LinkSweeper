package app.linksweeper;

import android.Manifest;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.zxing.PlanarYUVLuminanceSource;
import java.nio.ByteBuffer;
import java.util.List;

/** Camera view that reads one QR code and returns its text. Pictures stay in memory and are never saved or sent. */
public final class ScanActivity extends Activity implements TextureView.SurfaceTextureListener {
    static final String TEXT = "text";
    static final int NO_PERMISSION = RESULT_FIRST_USER, NO_CAMERA = RESULT_FIRST_USER + 1;

    private TextureView preview;
    private TextView torch;
    private Theme t;
    private Ui ui;
    private HandlerThread thread;
    private Handler handler;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private CaptureRequest.Builder request;
    private ImageReader reader;
    private Size size;
    private boolean asked, resumed, light, done;
    private int frame;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        asked = b != null;
        t = Theme.island(this, App.get.store);
        ui = new Ui(this, t);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        preview = new TextureView(this);
        preview.setSurfaceTextureListener(this);
        root.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        root.addView(new Finder(this, t), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout foot = ui.column();
        foot.setPadding(t.dp(20), 0, t.dp(20), t.dp(20));
        TextView hint = ui.text(getString(R.string.scan_hint), 15, 0xFFFFFFFF);
        hint.setGravity(Gravity.CENTER);
        foot.addView(hint, ui.margins(-1, -2, 0, 0, 0, 16));
        LinearLayout buttons = ui.line();
        buttons.addView(ui.button(getString(R.string.cancel), false, this::finish), Ui.weight(1));
        torch = ui.button(getString(R.string.scan_torch), false, this::toggleTorch);
        torch.setVisibility(View.GONE);
        LinearLayout.LayoutParams p = Ui.weight(1);
        p.setMarginStart(t.dp(10));
        buttons.addView(torch, p);
        foot.addView(buttons);
        root.addView(foot, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.setOnApplyWindowInsetsListener((v, in) -> {
            foot.setPadding(t.dp(20), 0, t.dp(20), t.dp(20) + in.getInsets(WindowInsets.Type.systemBars()).bottom);
            return in;
        });
        setContentView(root);
        getWindow().getInsetsController().setSystemBarsAppearance(0, android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
    }

    private boolean allowed() { return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED; }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (allowed()) { if (preview.isAvailable()) open(); }
        else if (!asked) { asked = true; requestPermissions(new String[]{Manifest.permission.CAMERA}, 1); }
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (!allowed()) end(NO_PERMISSION, null);
    }

    @Override protected void onPause() { resumed = false; close(); super.onPause(); }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { if (resumed && allowed()) open(); }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { fit(); }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }

    @SuppressLint("MissingPermission") // only reached after allowed()
    private void open() {
        if (thread != null) return;
        thread = new HandlerThread("scan");
        thread.start();
        handler = new Handler(thread.getLooper());
        CameraManager m = getSystemService(CameraManager.class);
        try {
            String id = null;
            for (String c : m.getCameraIdList()) {
                Integer facing = m.getCameraCharacteristics(c).get(CameraCharacteristics.LENS_FACING);
                if (id == null || facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) id = c;
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) break;
            }
            if (id == null) { end(NO_CAMERA, null); return; }
            CameraCharacteristics about = m.getCameraCharacteristics(id);
            size = pick(about.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP).getOutputSizes(ImageFormat.YUV_420_888));
            torch.setVisibility(Boolean.TRUE.equals(about.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)) ? View.VISIBLE : View.GONE);
            fit();
            reader = ImageReader.newInstance(size.getWidth(), size.getHeight(), ImageFormat.YUV_420_888, 2);
            reader.setOnImageAvailableListener(this::look, handler);
            m.openCamera(id, getMainExecutor(), new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice c) { if (!resumed || reader == null) { c.close(); return; } camera = c; start(); }
                @Override public void onDisconnected(CameraDevice c) { c.close(); }
                @Override public void onError(CameraDevice c, int error) { c.close(); end(NO_CAMERA, null); }
            });
        } catch (CameraAccessException | RuntimeException e) { end(NO_CAMERA, null); }
    }

    /** The size nearest to 1280x720: enough for a code, light on memory. */
    private static Size pick(Size[] all) {
        Size best = all[0];
        for (Size s : all) if (Math.abs((long) s.getWidth() * s.getHeight() - 921_600) < Math.abs((long) best.getWidth() * best.getHeight() - 921_600)) best = s;
        return best;
    }

    private void start() {
        try {
            SurfaceTexture texture = preview.getSurfaceTexture();
            if (texture == null) return;
            texture.setDefaultBufferSize(size.getWidth(), size.getHeight());
            Surface screen = new Surface(texture);
            request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(screen);
            request.addTarget(reader.getSurface());
            request.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            camera.createCaptureSession(new SessionConfiguration(SessionConfiguration.SESSION_REGULAR, List.of(new OutputConfiguration(screen), new OutputConfiguration(reader.getSurface())), getMainExecutor(), new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) { if (camera == null) return; session = s; repeat(); }
                @Override public void onConfigureFailed(CameraCaptureSession s) { end(NO_CAMERA, null); }
            }));
        } catch (CameraAccessException | RuntimeException e) { end(NO_CAMERA, null); }
    }

    private void repeat() {
        try {
            request.set(CaptureRequest.FLASH_MODE, light ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
            session.setRepeatingRequest(request.build(), null, null);
        } catch (CameraAccessException | RuntimeException e) { /* the camera was taken away; onDisconnected follows */ }
    }

    private void showTorch() {
        torch.setSelected(light);
        torch.setTextColor(light ? t.onAccent : t.fg);
        torch.setBackground(ui.press(t.shape(light ? t.accent : t.button2, 0, t.radiusButton)));
    }

    private void toggleTorch() { if (session == null) return; light = !light; showTorch(); repeat(); }

    /** Runs on the scan thread. Every other picture gets a slower, more thorough look. */
    private void look(ImageReader r) {
        try (Image i = r.acquireLatestImage()) {
            if (i == null || done) return;
            Image.Plane plane = i.getPlanes()[0];
            ByteBuffer from = plane.getBuffer();
            int w = i.getWidth(), h = i.getHeight(), row = plane.getRowStride();
            byte[] grey = new byte[w * h];
            for (int y = 0; y < h; y++) { from.position(y * row); from.get(grey, y * w, w); }
            int turn = ++frame % 4;
            String text;
            if (turn == 2) { // averaging four points removes the grain of a dim room
                byte[] half = halved(grey, w, h);
                text = Qr.read(new PlanarYUVLuminanceSource(half, w / 2, h / 2, 0, 0, w / 2, h / 2, false), true);
            } else text = Qr.read(new PlanarYUVLuminanceSource(grey, w, h, 0, 0, w, h, false), turn == 0);
            if (text != null && !text.isEmpty()) { done = true; runOnUiThread(() -> end(RESULT_OK, new Intent().putExtra(TEXT, text))); }
        } catch (RuntimeException ignored) { /* the reader closed under us */ }
    }

    static byte[] halved(byte[] grey, int w, int h) {
        int hw = w / 2, hh = h / 2;
        byte[] half = new byte[hw * hh];
        for (int y = 0; y < hh; y++) for (int x = 0; x < hw; x++) {
            int at = 2 * y * w + 2 * x;
            half[y * hw + x] = (byte) ((grey[at] & 255) + (grey[at + 1] & 255) + (grey[at + w] & 255) + (grey[at + w + 1] & 255) + 2 >> 2);
        }
        return half;
    }

    private void end(int result, Intent data) {
        if (isFinishing()) return;
        setResult(result, data);
        finish();
    }

    /** Some phones leave the light burning when the camera closes with it on, so it goes out first. */
    private void darken() {
        java.util.concurrent.CountDownLatch dark = new java.util.concurrent.CountDownLatch(1);
        try {
            request.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
            session.stopRepeating();
            session.capture(request.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest r, android.hardware.camera2.TotalCaptureResult result) { dark.countDown(); }
                @Override public void onCaptureFailed(CameraCaptureSession s, CaptureRequest r, android.hardware.camera2.CaptureFailure f) { dark.countDown(); }
            }, handler);
            dark.await(500, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (CameraAccessException | RuntimeException e) { /* the camera is gone already */ }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void close() {
        if (light && session != null) darken();
        if (session != null) { session.close(); session = null; }
        if (camera != null) { camera.close(); camera = null; }
        if (reader != null) { reader.close(); reader = null; }
        if (thread != null) { thread.quitSafely(); thread = null; }
        light = false;
        showTorch();
    }

    /** Fills the screen without stretching, in any rotation. */
    private void fit() {
        if (size == null || preview.getWidth() == 0) return;
        float w = preview.getWidth(), h = preview.getHeight();
        int turn = getDisplay().getRotation();
        boolean side = turn == Surface.ROTATION_90 || turn == Surface.ROTATION_270;
        float pw = side ? size.getWidth() : size.getHeight(), ph = side ? size.getHeight() : size.getWidth(), k = Math.max(w / pw, h / ph);
        Matrix m = new Matrix();
        if (side) {
            m.setRectToRect(new RectF(0, 0, w, h), new RectF((w - ph * k) / 2, (h - pw * k) / 2, (w + ph * k) / 2, (h + pw * k) / 2), Matrix.ScaleToFit.FILL);
            m.postRotate(90 * (turn - 2), w / 2, h / 2);
        } else {
            m.setScale(pw * k / w, ph * k / h, w / 2, h / 2);
            if (turn == Surface.ROTATION_180) m.postRotate(180, w / 2, h / 2);
        }
        preview.setTransform(m);
    }

    /** Darkens everything but a rounded square with marked corners and a slow line. */
    private static final class Finder extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path hole = new Path(), corners = new Path();
        private final RectF box = new RectF();
        private final Theme t;
        private final ValueAnimator sweep = ValueAnimator.ofFloat(0, 1);
        Finder(Context c, Theme t) {
            super(c);
            this.t = t;
            sweep.setDuration(2200);
            sweep.setRepeatCount(ValueAnimator.INFINITE);
            sweep.setRepeatMode(ValueAnimator.REVERSE);
            sweep.addUpdateListener(a -> invalidate());
        }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (ValueAnimator.areAnimatorsEnabled()) sweep.start(); }
        @Override protected void onDetachedFromWindow() { sweep.cancel(); super.onDetachedFromWindow(); }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            float s = Math.min(Math.min(w, h) * .68f, t.dp(320)), x = (w - s) / 2, y = (h - s) * .42f, r = t.dp(28), a = t.dp(30);
            box.set(x, y, x + s, y + s);
            hole.reset();
            hole.setFillType(Path.FillType.EVEN_ODD);
            hole.addRect(0, 0, w, h, Path.Direction.CW);
            hole.addRoundRect(box, r, r, Path.Direction.CW);
            corners.reset();
            for (int i = 0; i < 4; i++) {
                Path p = new Path();
                p.moveTo(x, y + r + a);
                p.lineTo(x, y + r);
                p.arcTo(x, y, x + 2 * r, y + 2 * r, 180, 90, false);
                p.lineTo(x + r + a, y);
                Matrix m = new Matrix();
                m.setRotate(90 * i, box.centerX(), box.centerY());
                corners.addPath(p, m);
            }
        }
        @Override protected void onDraw(Canvas c) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x99000000);
            c.drawPath(hole, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(t.dp(4));
            paint.setColor(t.accent);
            c.drawPath(corners, paint);
            if (!sweep.isRunning()) return;
            float y = box.top + t.dp(24) + (box.height() - t.dp(48)) * (float) sweep.getAnimatedValue();
            paint.setStrokeWidth(t.dp(2));
            paint.setColor(Theme.faded(t.accent, .7f));
            c.drawLine(box.left + t.dp(24), y, box.right - t.dp(24), y, paint);
        }
    }
}
