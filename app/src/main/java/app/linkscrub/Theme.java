package app.linkscrub;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.WindowManager;

/** Colours and shapes for one style in light or dark. Style and light/dark are independent settings. */
final class Theme {
    static final String GLASS = "glass", NATIVE = "native", MINIMAL = "minimal";

    final String style;
    final boolean dark;
    final int bg, fg, muted, card, cardLine, inset, insetLine, line, accent, onAccent, button2, selected, onSelected, badge, onBadge, chip, onChip, danger, live;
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

    /** The island is black like the camera hole it grows from, whatever the light/dark setting says. */
    static Theme island(Context c, Store s) { return new Theme(c, s.style(), true); }

    private Theme(Context c, String style, boolean dark) {
        this.style = style;
        this.dark = dark;
        density = c.getResources().getDisplayMetrics().density;
        danger = dark ? 0xFFFF8A80 : 0xFFB3261E;
        live = dark ? 0xFF4CD680 : 0xFF0B7A3E;
        switch (style) {
            case NATIVE -> {
                bg = sys(c, dark ? android.R.color.system_neutral1_1000 : android.R.color.system_neutral1_10);
                fg = sys(c, dark ? android.R.color.system_neutral1_100 : android.R.color.system_neutral1_900);
                muted = sys(c, dark ? android.R.color.system_neutral2_200 : android.R.color.system_neutral2_700);
                card = sys(c, dark ? android.R.color.system_neutral1_900 : android.R.color.system_neutral1_100);
                inset = sys(c, dark ? android.R.color.system_neutral1_800 : android.R.color.system_neutral1_10);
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
            default -> { // glass belongs to the bar and the drop; what they float over stays plain
                bg = dark ? 0xFF000000 : 0xFFF2F2F7;
                fg = dark ? 0xFFFFFFFF : 0xFF000000;
                muted = dark ? 0xFFA1A1A8 : 0xFF63636A;
                card = dark ? 0xFF1C1C1E : 0xFFFFFFFF;
                cardLine = insetLine = 0;
                inset = dark ? 0xFF2A2A2D : 0xFFF2F2F7;
                line = dark ? 0x24FFFFFF : 0x1F3C3C43;
                accent = dark ? 0xFF4A9DFF : 0xFF0A6BE0;
                onAccent = dark ? 0xFF04142B : 0xFFFFFFFF;
                button2 = dark ? 0xFF2C2C2E : 0xFFE9E9EE;
                selected = dark ? 0xFF5A5A5F : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF16301F : 0xFFDDF3E4;
                onChip = dark ? 0xFF86DDA6 : 0xFF0B6B3A;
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

    /** Screen background: one plain colour in every style. */
    Drawable screen() { return shape(bg, 0, 0); }

    /** Popup background: see-through only where the system can blur what is behind it. */
    Drawable popup(boolean blur) {
        int fill = !style.equals(GLASS) ? card : blur ? (dark ? 0xB0202022 : 0xB8FFFFFF) : (dark ? 0xF51C1C1E : 0xF7FFFFFF);
        return shape(fill, cardLine, radius);
    }

    static boolean canBlur(Context c) { return c.getSystemService(WindowManager.class).isCrossWindowBlurEnabled(); }

    static int faded(int color, float a) { return Color.argb(Math.round(Color.alpha(color) * a), Color.red(color), Color.green(color), Color.blue(color)); }
}
