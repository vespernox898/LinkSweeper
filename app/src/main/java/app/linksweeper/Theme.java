package app.linksweeper;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.WindowManager;

/** Colours and shapes for one style in light or dark. Style and light/dark are independent settings. */
final class Theme {
    static final String GLASS = "glass", NATIVE = "native", MINIMAL = "minimal", XIAOMI = "xiaomi", ONEUI = "oneui", FLUENT = "fluent", CODE = "code", GRAVITY = "gravity", SWEEPER = "sweeper", CHRISTMAS = "christmas", CHARACTER = "character";

    final String style;
    final boolean dark, vivid;
    final int bg, fg, muted, card, cardLine, inset, insetLine, line, accent, onAccent, button2, selected, onSelected, badge, onBadge, chip, onChip, danger, live, strong;
    /** Screen colour of the code storm: 0 green, 1 amber, 2 cool white. */
    final int glow;
    final float radius, radiusInset, radiusButton, radiusBadge;
    final float density;

    static Theme of(Context c, Store s) {
        boolean dark = switch (s.night()) {
            case "light" -> false;
            case "dark" -> true;
            default -> (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        };
        return new Theme(c, s.style(), dark, s.vivid());
    }

    /** The island is black like the camera hole it grows from, whatever the light/dark setting says. */
    static Theme island(Context c, Store s) { return new Theme(c, s.style(), true, false); }

    /** Colours of another style, for the preview tiles. */
    static Theme sample(Context c, String style, boolean dark) { return new Theme(c, style, dark, false); }

    private Theme(Context c, String style, boolean dark, boolean vivid) {
        this.style = style;
        dark |= style.equals(CODE); // bright on black only
        glow = style.equals(CODE) ? App.get.store.glow() : 0;
        this.dark = dark;
        this.vivid = vivid && style.equals(GLASS);
        density = c.getResources().getDisplayMetrics().density;
        danger = dark ? 0xFFFF8A80 : 0xFFB3261E;
        live = glow > 0 ? tint(0xFF35F07A) : dark ? 0xFF4CD680 : 0xFF0B7A3E;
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
            case XIAOMI -> {
                bg = dark ? 0xFF000000 : 0xFFF7F7F7;
                fg = dark ? 0xFFF2F2F2 : 0xFF000000;
                muted = dark ? 0xFF9A9A9A : 0xFF666666;
                card = dark ? 0xFF242424 : 0xFFFFFFFF;
                cardLine = insetLine = 0;
                inset = dark ? 0xFF2F2F2F : 0xFFF3F3F3;
                line = dark ? 0xFF393939 : 0xFFE6E6E6;
                accent = dark ? 0xFF5C9DFF : 0xFF2B6FE0;
                onAccent = dark ? 0xFF04142B : 0xFFFFFFFF;
                button2 = dark ? 0xFF434343 : 0xFFF0F0F0;
                selected = dark ? 0xFF505050 : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF2B3B54 : 0xFFEAF2FF;
                onChip = dark ? 0xFF9CC2FF : 0xFF1F5FC8;
                radius = 18; radiusInset = 14; radiusButton = 16; radiusBadge = 14;
            }
            case ONEUI -> { // big round groups on a quiet page
                bg = dark ? 0xFF000000 : 0xFFF1F1F4;
                fg = dark ? 0xFFFAFAFA : 0xFF111113;
                muted = dark ? 0xFFA0A0A6 : 0xFF606067;
                card = dark ? 0xFF17171A : 0xFFFCFCFE;
                cardLine = insetLine = 0;
                inset = dark ? 0xFF242428 : 0xFFF1F1F4;
                line = dark ? 0xFF2E2E33 : 0xFFE3E3E8;
                accent = dark ? 0xFF4C9DFF : 0xFF0B66D6;
                onAccent = dark ? 0xFF00172F : 0xFFFFFFFF;
                button2 = dark ? 0xFF303036 : 0xFFE6E6EB;
                selected = dark ? 0xFF4A4A52 : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF1B3152 : 0xFFDDEBFF;
                onChip = dark ? 0xFFA6CEFF : 0xFF0A4FA6;
                radius = 28; radiusInset = 20; radiusButton = 26; radiusBadge = 21;
            }
            case FLUENT -> { // small corners and thin outlines
                bg = dark ? 0xFF202020 : 0xFFF3F3F3;
                fg = dark ? 0xFFFFFFFF : 0xFF1B1B1B;
                muted = dark ? 0xFFC5C5C5 : 0xFF5C5C5C;
                card = dark ? 0xFF2B2B2B : 0xFFFBFBFB;
                cardLine = dark ? 0xFF3A3A3A : 0xFFE1E1E1;
                inset = dark ? 0xFF343434 : 0xFFF3F3F3;
                insetLine = line = dark ? 0xFF3F3F3F : 0xFFE1E1E1;
                accent = dark ? 0xFF60CDFF : 0xFF005FB8;
                onAccent = dark ? 0xFF00202E : 0xFFFFFFFF;
                button2 = dark ? 0xFF3A3A3A : 0xFFEDEDED;
                selected = dark ? 0xFF505050 : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF17394A : 0xFFDCECF9;
                onChip = dark ? 0xFF9ADFFF : 0xFF004A8F;
                radius = 8; radiusInset = 5; radiusButton = 5; radiusBadge = 6;
            }
            case CODE -> {
                bg = tint(0xFF020604);
                fg = tint(0xFFC4F7D1);
                muted = tint(0xFF7CC492);
                card = tint(0xE806110A);
                cardLine = tint(0x5923D160);
                inset = tint(0xFF0B1D12);
                insetLine = tint(0x3323D160);
                line = tint(0x2E23D160);
                accent = tint(0xFF35F07A);
                onAccent = tint(0xFF00210B);
                button2 = tint(0xFF0E2617);
                selected = tint(0xFF17502C);
                onSelected = tint(0xFFE2FFEA);
                badge = accent;
                onBadge = onAccent;
                chip = tint(0xFF0E3A1D);
                onChip = tint(0xFF7DF5A5);
                radius = 6; radiusInset = 4; radiusButton = 4; radiusBadge = 4;
            }
            case GRAVITY, CHARACTER -> { // a paper-lined box; cards let the blocks behind them show through a little
                bg = dark ? 0xFF1A1C21 : 0xFFF0EADF;
                fg = dark ? 0xFFF3F1EC : 0xFF211C15;
                muted = dark ? 0xFFBBB8B0 : 0xFF5C5345;
                card = dark ? 0xD926292F : 0xDEFFFDF9;
                cardLine = dark ? 0x26FFFFFF : 0x2E6B5636;
                inset = dark ? 0x99383C45 : 0xB3F1EADD;
                insetLine = line = dark ? 0x1FFFFFFF : 0x24584629;
                accent = dark ? 0xFFFFB347 : 0xFF9A5200;
                onAccent = dark ? 0xFF2B1800 : 0xFFFFFFFF;
                button2 = dark ? 0xFF3A3E47 : 0xFFE9E0CF;
                selected = dark ? 0xFF555A66 : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF46371F : 0xFFF7E3C4;
                onChip = dark ? 0xFFFFD08A : 0xFF7A4100;
                radius = 22; radiusInset = 14; radiusButton = 16; radiusBadge = 13;
            }
            case SWEEPER -> { // night shift, with the green and orange of work clothes
                bg = dark ? 0xFF141B24 : 0xFFEAF0EE;
                fg = dark ? 0xFFF0F5F7 : 0xFF15201C;
                muted = dark ? 0xFFAFBDC9 : 0xFF4C5C55;
                card = dark ? 0xE01E2834 : 0xE0FFFFFF;
                cardLine = dark ? 0x24FFFFFF : 0x2430503F;
                inset = dark ? 0xA62D3A49 : 0xB3E3ECE8;
                insetLine = line = dark ? 0x1FFFFFFF : 0x2230503F;
                accent = dark ? 0xFFB6F04A : 0xFF3F6600;
                onAccent = dark ? 0xFF182400 : 0xFFFFFFFF;
                button2 = dark ? 0xFF313F4F : 0xFFD9E5E0;
                selected = dark ? 0xFF4A5B6E : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF2F4218 : 0xFFDDF0BD;
                onChip = dark ? 0xFFCDF77E : 0xFF2F4D00;
                radius = 20; radiusInset = 13; radiusButton = 14; radiusBadge = 13;
            }
            case CHRISTMAS -> { // pine and snow; gold at night, because red is for warnings
                bg = dark ? 0xFF0E1A17 : 0xFFDDE8EE;
                fg = dark ? 0xFFF5F3EA : 0xFF17231E;
                muted = dark ? 0xFFB4C3BA : 0xFF465950;
                card = dark ? 0xE0192A24 : 0xE6FFFFFF;
                cardLine = dark ? 0x2EF2D28A : 0x2430503F;
                inset = dark ? 0xA6263B33 : 0xB3E4EDE9;
                insetLine = line = dark ? 0x1FFFFFFF : 0x2230503F;
                accent = dark ? 0xFFFFD166 : 0xFF0B6238;
                onAccent = dark ? 0xFF2A1C00 : 0xFFFFFFFF;
                button2 = dark ? 0xFF2B4339 : 0xFFF2F6F8;
                selected = dark ? 0xFF42604F : 0xFFFFFFFF;
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = dark ? 0xFF1F4633 : 0xFFCBE8D6;
                onChip = dark ? 0xFFA9F0C8 : 0xFF0A4A2A;
                radius = 22; radiusInset = 14; radiusButton = 18; radiusBadge = 13;
            }
            default -> { // glass belongs to the bar and the drop; what they float over is plain, or colourful when chosen
                bg = pick(0xFF0B0F18, 0xFFEAF0F9, 0xFF000000, 0xFFF2F2F7);
                fg = pick(0xFFF4F7FC, 0xFF10151D, 0xFFFFFFFF, 0xFF000000);
                muted = pick(0xFFD3DCEA, 0xFF2B3646, 0xFFA1A1A8, 0xFF63636A);
                card = pick(0x80253046, 0xA6FFFFFF, 0xFF1C1C1E, 0xFFFFFFFF);
                cardLine = pick(0x38FFFFFF, 0xC9FFFFFF, 0, 0);
                inset = pick(0x14FFFFFF, 0x70FFFFFF, 0xFF2A2A2D, 0xFFF2F2F7);
                insetLine = pick(0x1FFFFFFF, 0x80FFFFFF, 0, 0);
                line = pick(0x1CFFFFFF, 0x202A3A55, 0x24FFFFFF, 0x1F3C3C43);
                accent = dark ? 0xFF4A9DFF : 0xFF0A6BE0;
                onAccent = dark ? 0xFF04142B : 0xFFFFFFFF;
                button2 = pick(0x1FFFFFFF, 0x8AFFFFFF, 0xFF2C2C2E, 0xFFE9E9EE);
                selected = pick(0x38FFFFFF, 0xF0FFFFFF, 0xFF5A5A5F, 0xFFFFFFFF);
                onSelected = fg;
                badge = accent;
                onBadge = onAccent;
                chip = pick(0x991D5A3A, 0xCCD5F5E2, 0xFF16301F, 0xFFDDF3E4);
                onChip = pick(0xFF93F0BB, 0xFF0B6B3A, 0xFF86DDA6, 0xFF0B6B3A);
                radius = 30; radiusInset = 18; radiusButton = 24; radiusBadge = 21;
            }
        }
        strong = style.equals(CODE) ? 0xFFFF6B66 : fg;
    }

    /** A green of the code storm in the chosen screen colour, as bright as before. */
    int tint(int green) {
        if (glow == 0) return green;
        float[] hsv = new float[3];
        Color.colorToHSV(green, hsv);
        hsv[0] = glow == 1 ? 38 : 208;
        hsv[1] *= glow == 1 ? 1 : .16f;
        return Color.HSVToColor(Color.alpha(green), hsv);
    }

    private int pick(int vividDark, int vividLight, int plainDark, int plainLight) { return vivid ? (dark ? vividDark : vividLight) : dark ? plainDark : plainLight; }

    private static int sys(Context c, int id) { return c.getColor(id); }

    int dp(float v) { return Math.round(v * density); }

    /** Eight hues told apart by most colour-blind readers as neighbours; order matters, see Store.colour. */
    int[] platformColors() {
        return dark ? new int[]{0xFF338CED, 0xFFE76624, 0xFF00A888, 0xFFD28E05, 0xFFE24D8B, 0xFF0AAC23, 0xFF9887EF, 0xFFEB6263}
                : new int[]{0xFF257DE0, 0xFFF47230, 0xFF00B894, 0xFFF2A600, 0xFFEE7FAC, 0xFF008A17, 0xFF6A4CE2, 0xFFEC4647};
    }

    int[] groupColors() { return style.equals(CODE) ? new int[]{0xFFFF6B66, accent, glow == 1 ? 0xFF6FB7E8 : 0xFFE3C341, tint(0xFF6F8F79)} : new int[]{style.equals(MINIMAL) && !dark ? 0xFF131415 : accent, 0xFF2F9E8F, 0xFFD9912B, 0xFF8B8F98}; }

    GradientDrawable shape(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusDp * density);
        if (stroke != 0) d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    /** Screen background: one plain colour, or the moving one that belongs to the style. */
    Drawable screen(Context c) { return blocky() ? new Pile(c, this, App.get.store.linksToday()) : vivid ? new Orbs(c, bg, dark) : style.equals(CODE) ? new Rain(c, this) : shape(bg, 0, 0); }

    /** Has the pile of blocks at the bottom. */
    boolean blocky() { return style.equals(GRAVITY) || crewed(); }

    /** Has somebody who collects the blocks and who speaks in the popup. */
    boolean crewed() { return style.equals(SWEEPER) || style.equals(CHRISTMAS) || style.equals(CHARACTER); }

    Drawable cardShape() { return style.equals(CODE) ? new Terminal.Frame(this, card) : shape(card, cardLine, radius); }

    /** Popup background: see-through only where the system can blur what is behind it. */
    Drawable popup(boolean blur) {
        int fill = !style.equals(GLASS) ? card | 0xFF000000 : blur ? pick(0xA61A2336, 0xA6FFFFFF, 0xB0202022, 0xB8FFFFFF) : pick(0xF51A2336, 0xF7F3F7FD, 0xF51C1C1E, 0xF7FFFFFF);
        return style.equals(CODE) ? new Terminal.Frame(this, fill) : shape(fill, cardLine, radius);
    }

    static boolean canBlur(Context c) { return c.getSystemService(WindowManager.class).isCrossWindowBlurEnabled(); }

    static int faded(int color, float a) { return Color.argb(Math.round(Color.alpha(color) * a), Color.red(color), Color.green(color), Color.blue(color)); }
}
