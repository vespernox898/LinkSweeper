package app.linkscrub;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.WindowManager;

/** Colours and shapes for one style in light or dark. Style and light/dark are independent settings. */
final class Theme {
    static final String GLASS = "glass", NATIVE = "native", MINIMAL = "minimal";

    final String style;
    final boolean dark;
    final int bg, fg, muted, card, cardLine, inset, insetLine, line, accent, onAccent, button2, selected, onSelected, badge, onBadge, chip, onChip, danger;
    final float radius, radiusInset, radiusButton, radiusBadge;
    final float density;

    static Theme of(Context c, Store s) {
        boolean dark = switch (s.night()) {
            case "light" -> false;
            case "dark" -> true;
            default -> (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        };
        return new Theme(c, s.style(), dark);
    }

    private Theme(Context c, String style, boolean dark) {
        this.style = style;
        this.dark = dark;
        density = c.getResources().getDisplayMetrics().density;
        danger = dark ? 0xFFFF8A80 : 0xFFB3261E;
        switch (style) {
            case NATIVE -> {
                bg = sys(c, dark ? android.R.color.system_neutral1_900 : android.R.color.system_neutral1_10);
                fg = sys(c, dark ? android.R.color.system_neutral1_100 : android.R.color.system_neutral1_900);
                muted = sys(c, dark ? android.R.color.system_neutral2_200 : android.R.color.system_neutral2_700);
                card = sys(c, dark ? android.R.color.system_neutral1_800 : android.R.color.system_neutral1_100);
                inset = sys(c, dark ? android.R.color.system_neutral1_700 : android.R.color.system_neutral1_10);
                line = (fg & 0xFFFFFF) | 0x1F000000;
                cardLine = insetLine = 0;
                accent = sys(c, dark ? android.R.color.system_accent1_200 : android.R.color.system_accent1_600);
                onAccent = sys(c, dark ? android.R.color.system_accent1_800 : android.R.color.system_accent1_0);
                button2 = sys(c, dark ? android.R.color.system_accent2_700 : android.R.color.system_accent2_100);
                selected = badge = chip = sys(c, dark ? android.R.color.system_accent1_700 : android.R.color.system_accent1_100);
                onSelected = onBadge = onChip = sys(c, dark ? android.R.color.system_accent1_100 : android.R.color.system_accent1_900);
                radius = 28; radiusInset = 16; radiusButton = 24; radiusBadge = 14;
            }
            case MINIMAL -> {
                bg = dark ? 0xFF000000 : 0xFFF5F6F6;
                fg = dark ? 0xFFF2F3F3 : 0xFF131415;
                muted = dark ? 0xFF9CA1A6 : 0xFF5E6267;
                card = dark ? 0xFF121314 : 0xFFFFFFFF;
                cardLine = dark ? 0xFF2C2F31 : 0xFFD9DBDD;
                inset = dark ? 0xFF1A1C1D : 0xFFF5F6F6;
                insetLine = line = dark ? 0xFF2A2D2F : 0xFFE4E6E7;
                accent = dark ? 0xFFFF6A2B : 0xFF131415;
                onAccent = dark ? 0xFF180700 : 0xFFFFFFFF;
                button2 = card;
                selected = dark ? 0xFF303436 : 0xFFFFFFFF;
                onSelected = fg;
                badge = 0xFFFF6A2B;
                onBadge = dark ? 0xFF180700 : 0xFFFFFFFF;
                chip = dark ? 0xFF26292B : 0xFFE6E8E8;
                onChip = fg;
                radius = 18; radiusInset = 11; radiusButton = 12; radiusBadge = 11;
            }
            default -> {
                bg = dark ? 0xFF0B0F18 : 0xFFEAF0F9;
                fg = dark ? 0xFFF4F7FC : 0xFF10151D;
                muted = dark ? 0xFFD3DCEA : 0xFF2B3646;
                card = dark ? 0x80253046 : 0xA6FFFFFF;
                cardLine = dark ? 0x38FFFFFF : 0xC9FFFFFF;
                inset = dark ? 0x14FFFFFF : 0x70FFFFFF;
                insetLine = dark ? 0x1FFFFFFF : 0x80FFFFFF;
                line = dark ? 0x1CFFFFFF : 0x202A3A55;
                accent = dark ? 0xFF4A9DFF : 0xFF0A6BE0;
                onAccent = dark ? 0xFF04142B : 0xFFFFFFFF;
                button2 = dark ? 0x1FFFFFFF : 0x8AFFFFFF;
                selected = dark ? 0x38FFFFFF : 0xF0FFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0x991D5A3A : 0xCCD5F5E2;
                onChip = dark ? 0xFF93F0BB : 0xFF0B6B3A;
                radius = 30; radiusInset = 18; radiusButton = 24; radiusBadge = 21;
            }
        }
    }

    private static int sys(Context c, int id) { return c.getColor(id); }

    int dp(float v) { return Math.round(v * density); }

    int[] groupColors() { return new int[]{style.equals(MINIMAL) && !dark ? 0xFF131415 : accent, 0xFF2F9E8F, 0xFFD9912B, 0xFF8B8F98}; }

    GradientDrawable shape(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusDp * density);
        if (stroke != 0) d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    /** Screen background. The glass look is a fixed gradient: no live blur, so scrolling costs nothing extra. */
    Drawable screen() {
        if (!style.equals(GLASS)) return shape(bg, 0, 0);
        return new LayerDrawable(new Drawable[]{shape(bg, 0, 0),
                glow(dark ? 0xFF1C4480 : 0xFFA9D0FF, .1f, .1f), glow(dark ? 0xFF4B2C72 : 0xFFE3C4FF, .95f, .38f), glow(dark ? 0xFF12564E : 0xFFBFF0E4, .2f, .92f)});
    }

    private GradientDrawable glow(int color, float x, float y) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, color & 0xFFFFFF});
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientCenter(x, y);
        g.setGradientRadius(360 * density);
        return g;
    }

    /** Popup background: see-through only where the system can blur what is behind it. */
    Drawable popup(boolean blur) {
        int fill = !style.equals(GLASS) ? card : blur ? (dark ? 0xA61A2336 : 0xA6FFFFFF) : (dark ? 0xF51A2336 : 0xF7F3F7FD);
        return shape(fill, cardLine, radius);
    }

    static boolean canBlur(Context c) { return c.getSystemService(WindowManager.class).isCrossWindowBlurEnabled(); }

    static int faded(int color, float a) { return Color.argb(Math.round(Color.alpha(color) * a), Color.red(color), Color.green(color), Color.blue(color)); }
}
