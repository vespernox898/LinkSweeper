package app.linksweeper;

import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** Small taps felt under the finger, as strong as the user likes. The system's own touch vibration switch still wins. */
final class Haptics {
    static final int OFF = 0, LIGHT = 1, MEDIUM = 2, STRONG = 3;
    private static final int TICK = VibrationEffect.Composition.PRIMITIVE_TICK, CLICK = VibrationEffect.Composition.PRIMITIVE_CLICK;
    private static final float[] SCALE = {0, .35f, .65f, 1};
    private static Vibrator vibrator;
    private static boolean fine;

    private Haptics() { }

    /** Something slid past, such as a tab or a word. */
    static void tick() { play(TICK, new int[]{VibrationEffect.EFFECT_TICK, VibrationEffect.EFFECT_TICK, VibrationEffect.EFFECT_CLICK}); }

    /** A button, a switch, or a drop that settles. */
    static void press() { play(CLICK, new int[]{VibrationEffect.EFFECT_TICK, VibrationEffect.EFFECT_CLICK, VibrationEffect.EFFECT_HEAVY_CLICK}); }

    private static void play(int primitive, int[] simple) {
        int level = App.get.store.haptics();
        if (level == OFF) return;
        if (vibrator == null) {
            vibrator = App.get.getSystemService(VibratorManager.class).getDefaultVibrator();
            fine = vibrator.areAllPrimitivesSupported(TICK, CLICK);
        }
        if (!vibrator.hasVibrator()) return;
        // Motors without scalable taps get three ready-made ones of different strength
        VibrationEffect e = fine ? VibrationEffect.startComposition().addPrimitive(primitive, SCALE[level]).compose() : VibrationEffect.createPredefined(simple[level - 1]);
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(e, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH));
        else vibrator.vibrate(e, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
    }
}
