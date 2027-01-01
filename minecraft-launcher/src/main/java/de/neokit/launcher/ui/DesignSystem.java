package de.neokit.launcher.ui;

import javax.swing.BorderFactory;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;

public final class DesignSystem {
    private DesignSystem() {}

    public static int px(int value) {
        return UIScale.px(value);
    }

    public static double px(double value) {
        return UIScale.px(value);
    }

    public static EmptyBorder border(int top, int right, int bottom, int left) {
        return UIScale.border(top, right, bottom, left);
    }

    public static Insets insets(int top, int right, int bottom, int left) {
        return UIScale.insets(top, right, bottom, left);
    }

    public static String getSystemFontName() {
        return "SansSerif";
    }

    public static final class Colors {
        private Colors() {}

        public static final Color BG_PRIMARY = new Color(0x111217);
        public static final Color BG_SECONDARY = new Color(0x171922);
        public static final Color BG_TERTIARY = new Color(0x20232E);
        public static final Color BG_ELEVATED = new Color(0x292D38);
        public static final Color BG_SIDEBAR = new Color(0x14161D);

        public static final Color TEXT_PRIMARY = new Color(0xF4F6FB);
        public static final Color TEXT_SECONDARY = new Color(0xB3BAC8);
        public static final Color TEXT_TERTIARY = new Color(0x81899A);
        public static final Color TEXT_DISABLED = new Color(0x626978);

        public static final Color ACCENT_PRIMARY = new Color(0x6C63FF);
        public static final Color ACCENT_SECONDARY = new Color(0x8580FF);
        public static final Color ACCENT_GRADIENT_START = new Color(0x7C72FF);
        public static final Color ACCENT_GRADIENT_END = new Color(0x5A50D6);

        public static final Color ERROR = new Color(0xE05A67);
        public static final Color WARNING = new Color(0xE0A64B);
        public static final Color SUCCESS = new Color(0x55B89A);

        public static final Color BORDER_PRIMARY = new Color(0x343844);
        public static final Color INPUT_BG = new Color(0x1D2029);
        public static final Color INPUT_TEXT = TEXT_PRIMARY;

        public static final Color BTN_SECONDARY_BG = new Color(0x252832);
        public static final Color BTN_SECONDARY_HOVER = new Color(0x30343F);

        public static final Color SCROLLBAR_TRACK = new Color(0x171922);
        public static final Color SCROLLBAR_THUMB = new Color(0x414654);
        public static final Color SCROLLBAR_THUMB_HOVER = new Color(0x555B69);
    }

    public static final class Radii {
        private Radii() {}
        public static final int WINDOW_RADIUS = 16;
        public static final int CARD_RADIUS = 12;
        public static final int BUTTON_RADIUS = 8;
        public static final int INPUT_RADIUS = 8;
    }

    public static final class Spacing {
        private Spacing() {}
        public static final int PANEL_PADDING = 16;
        public static final int CARD_PADDING = 12;
    }

    public static final class Sizes {
        private Sizes() {}
        public static final int TITLEBAR_HEIGHT = 40;
        public static final int ICON_SIZE_SM = 16;
    }

    public static final class Typography {
        private Typography() {}
        public static final int SIZE_SM = 12;
        public static final int SIZE_MD = 14;
        public static final int SIZE_LG = 16;

        public static Font font(String family, int style, int baseSize) {
            return UIScale.font(family, style, baseSize);
        }

        public static Font fontBold(int baseSize) {
            return UIScale.font(getSystemFontName(), Font.BOLD, baseSize);
        }
    }

    public static final class Animations {
        private Animations() {}
        public static final int FADE_IN = 120;
    }
}
