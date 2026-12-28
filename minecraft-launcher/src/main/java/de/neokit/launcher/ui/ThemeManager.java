package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;

import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

public class ThemeManager {
    private static final Map<String, Theme> THEMES = new HashMap<>();

    static {
        Theme neokitDark = new Theme();
        neokitDark.name = "NeoKit Dark";
        neokitDark.background = new Color(0x0A0E14);
        neokitDark.accentGradientStart = new Color(0x00E5FF);
        neokitDark.accentGradientEnd = new Color(0x8B5CF6);
        neokitDark.glowColor = new Color(0x00E5FF);
        neokitDark.foreground = new Color(0xB0B0B0);
        neokitDark.textPrimary = new Color(0xB0B0B0);
        neokitDark.textSecondary = new Color(0x7A7A7A);
        neokitDark.textHover = new Color(0xD0D0D0);
        neokitDark.textSelected = new Color(0xFFFFFF);
        neokitDark.textDisabled = new Color(0x4A4A4A);
        neokitDark.panelBackground = new Color(0x121212);
        neokitDark.panelBackgroundAlt = new Color(0x1A1A1A);
        neokitDark.buttonBackground = new Color(0x2A2A2A);
        neokitDark.buttonForeground = new Color(0xB0B0B0);
        neokitDark.buttonHover = new Color(0x383838);
        neokitDark.buttonPressed = new Color(0x0088EE);
        neokitDark.buttonFocus = new Color(0x0099FF);
        neokitDark.comboBoxBackground = new Color(0x1A1A1A);
        neokitDark.comboBoxForeground = new Color(0xB0B0B0);
        neokitDark.scrollBarTrack = new Color(0x0D0D0D);
        neokitDark.scrollBarThumb = new Color(0x383838);
        neokitDark.scrollBarThumbHover = new Color(0x4A4A4A);
        neokitDark.selectionBackground = new Color(0x0099FF);
        neokitDark.selectionForeground = new Color(0xFFFFFF);
        neokitDark.accentColor = new Color(0x0099FF);
        neokitDark.accentColorHover = new Color(0x33ADFF);
        neokitDark.borderColor = new Color(0x2A2A2A);
        neokitDark.titleColor = new Color(0xCCCCCC);
        neokitDark.subtleText = new Color(0x666666);
        neokitDark.cardBackground = new Color(0x1A1A1A);
        neokitDark.cardBorder = new Color(0x2A2A2A);
        neokitDark.sidebarBackground = new Color(0x121212);
        neokitDark.sidebarHover = new Color(0x1A1A1A);
        neokitDark.sidebarActive = new Color(0x1A1A1A);
        neokitDark.toolbarBackground = new Color(0x121212);
        neokitDark.listHoverBackground = new Color(0x252525);
        neokitDark.listSelectedBackground = new Color(0x2D2D2D);
        neokitDark.errorColor = new Color(0xFF4444);
        neokitDark.warningColor = new Color(0xFFAA00);
        neokitDark.successColor = new Color(0x00C853);
        neokitDark.progressForeground = new Color(0x0099FF);
        neokitDark.progressBackground = new Color(0x1A1A1A);
        neokitDark.sliderTrack = new Color(0x2A2A2A);
        neokitDark.sliderThumb = new Color(0x0099FF);
        neokitDark.tooltipBackground = new Color(0x2A2A2A);
        neokitDark.tooltipForeground = new Color(0xB0B0B0);
        neokitDark.tabBackground = new Color(0x121212);
        neokitDark.tabHover = new Color(0x1A1A1A);
        neokitDark.tabSelected = new Color(0x1A1A1A);
        neokitDark.tabForeground = new Color(0xB0B0B0);

        Theme neokitLight = new Theme();
        neokitLight.name = "NeoKit Light";
        neokitLight.background = new Color(0xF0F0F0);
        neokitLight.accentGradientStart = new Color(0x0099FF);
        neokitLight.accentGradientEnd = new Color(0x7C4DFF);
        neokitLight.glowColor = new Color(0x0099FF);
        neokitLight.foreground = new Color(0x222222);
        neokitLight.textPrimary = new Color(0x222222);
        neokitLight.textSecondary = new Color(0x555555);
        neokitLight.textHover = new Color(0x111111);
        neokitLight.textSelected = new Color(0xFFFFFF);
        neokitLight.textDisabled = new Color(0xAAAAAA);
        neokitLight.panelBackground = new Color(0xFFFFFF);
        neokitLight.panelBackgroundAlt = new Color(0xE8E8E8);
        neokitLight.buttonBackground = new Color(0xE0E0E0);
        neokitLight.buttonForeground = new Color(0x222222);
        neokitLight.buttonHover = new Color(0xD0D0D0);
        neokitLight.buttonPressed = new Color(0x0088EE);
        neokitLight.buttonFocus = new Color(0x0099FF);
        neokitLight.comboBoxBackground = new Color(0xFFFFFF);
        neokitLight.comboBoxForeground = new Color(0x222222);
        neokitLight.scrollBarTrack = new Color(0xF0F0F0);
        neokitLight.scrollBarThumb = new Color(0xC0C0C0);
        neokitLight.scrollBarThumbHover = new Color(0xA0A0A0);
        neokitLight.selectionBackground = new Color(0x0099FF);
        neokitLight.selectionForeground = new Color(0xFFFFFF);
        neokitLight.accentColor = new Color(0x0099FF);
        neokitLight.accentColorHover = new Color(0x33ADFF);
        neokitLight.borderColor = new Color(0xD0D0D0);
        neokitLight.titleColor = new Color(0x111111);
        neokitLight.subtleText = new Color(0x888888);
        neokitLight.cardBackground = new Color(0xFFFFFF);
        neokitLight.cardBorder = new Color(0xD0D0D0);
        neokitLight.sidebarBackground = new Color(0xFFFFFF);
        neokitLight.sidebarHover = new Color(0xF0F0F0);
        neokitLight.sidebarActive = new Color(0xE8E8E8);
        neokitLight.toolbarBackground = new Color(0xF0F0F0);
        neokitLight.listHoverBackground = new Color(0xE0E0E0);
        neokitLight.listSelectedBackground = new Color(0xD0D0D0);
        neokitLight.errorColor = new Color(0xDC2626);
        neokitLight.warningColor = new Color(0xD97706);
        neokitLight.successColor = new Color(0x16A34A);

        THEMES.put("norisk-dark", neokitDark);
        THEMES.put("norisk-light", neokitLight);
    }

    public static Theme getCurrentTheme() {
        String theme = ConfigManager.getTheme();
        return THEMES.getOrDefault(theme, THEMES.get("norisk-dark"));
    }

    public static String getSystemFontName() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("mac")) return "SF Pro Text";
        if (os.contains("linux")) return "Ubuntu";
        return "Segoe UI";
    }

    public static Font getUIFont(int style, int size) {
        return new Font(getSystemFontName(), style, size);
    }

    public static void applyTheme(Window window) {
        Theme theme = getCurrentTheme();
        String fontName = getSystemFontName();
        FontUIResource baseFont = new FontUIResource(fontName, Font.PLAIN, 12);

        UIManager.put("control", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBase", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBackground", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBorder", new ColorUIResource(theme.borderColor));
        UIManager.put("nimbusFocus", new ColorUIResource(theme.accentColor));
        UIManager.put("nimbusLightBlue", new ColorUIResource(theme.accentColor));
        UIManager.put("text", new ColorUIResource(theme.foreground));

        UIManager.put("nimbusSelectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("nimbusSelectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("Menu.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("MenuBar.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("MenuBar.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("MenuItem.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("MenuItem.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("MenuItem.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("MenuItem.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("PopupMenu.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("PopupMenu.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("PopupMenu.border", new ColorUIResource(theme.borderColor));
        UIManager.put("Separator.foreground", new ColorUIResource(theme.borderColor));

        UIManager.put("Button.background", new ColorUIResource(theme.buttonBackground));
        UIManager.put("Button.foreground", new ColorUIResource(theme.buttonForeground));
        UIManager.put("Button.focus", new ColorUIResource(theme.buttonFocus));
        UIManager.put("Button.font", baseFont);
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.FALSE);

        UIManager.put("ToggleButton.background", new ColorUIResource(theme.buttonBackground));
        UIManager.put("ToggleButton.foreground", new ColorUIResource(theme.buttonForeground));
        UIManager.put("ToggleButton.font", baseFont);

        UIManager.put("ComboBox.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("ComboBox.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("ComboBox.font", baseFont);

        UIManager.put("Label.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("Label.font", baseFont);

        UIManager.put("Panel.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("Panel.foreground", new ColorUIResource(theme.foreground));

        UIManager.put("TextField.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("TextField.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("TextField.caretForeground", new ColorUIResource(theme.foreground));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("TextField.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("TextField.font", baseFont);

        UIManager.put("ScrollPane.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("ScrollBar.track", new ColorUIResource(theme.scrollBarTrack));
        UIManager.put("ScrollBar.thumb", new ColorUIResource(theme.scrollBarThumb));
        UIManager.put("ScrollBar.thumbHighlight", new ColorUIResource(theme.scrollBarThumbHover));
        UIManager.put("ScrollBar.thumbShadow", new ColorUIResource(theme.scrollBarThumb));
        UIManager.put("ScrollBar.thumbDarkShadow", new ColorUIResource(theme.borderColor));
        UIManager.put("ScrollBar.width", 8);

        UIManager.put("ProgressBar.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("ProgressBar.foreground", new ColorUIResource(theme.accentColor));
        UIManager.put("ProgressBar.selectionBackground", new ColorUIResource(theme.foreground));
        UIManager.put("ProgressBar.selectionForeground", new ColorUIResource(theme.foreground));

        UIManager.put("OptionPane.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(theme.foreground));

        UIManager.put("ToolTip.background", new ColorUIResource(theme.panelBackgroundAlt));
        UIManager.put("ToolTip.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("ToolTip.font", new FontUIResource(fontName, Font.PLAIN, 11));

        UIManager.put("List.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("List.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("List.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("List.selectionForeground", new ColorUIResource(theme.selectionForeground));

        UIManager.put("Tree.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("Tree.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("Tree.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("Tree.selectionForeground", new ColorUIResource(theme.selectionForeground));

        UIManager.put("Viewport.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("Viewport.foreground", new ColorUIResource(theme.foreground));

        UIManager.put("FileChooser.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("FileChooser.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("FileChooser.listViewBackground", new ColorUIResource(theme.panelBackgroundAlt));
        UIManager.put("FileChooser.listViewForeground", new ColorUIResource(theme.foreground));
        UIManager.put("FileChooser.detailsViewBackground", new ColorUIResource(theme.panelBackgroundAlt));
        UIManager.put("FileChooser.detailsViewForeground", new ColorUIResource(theme.foreground));

        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            SwingUtilities.updateComponentTreeUI(window);
            if (window instanceof JFrame) {
                ((JFrame) window).getContentPane().revalidate();
                ((JFrame) window).getContentPane().repaint();
            } else if (window instanceof JDialog) {
                ((JDialog) window).getContentPane().revalidate();
                ((JDialog) window).getContentPane().repaint();
            }
        } catch (Exception e) {
            NeoKitLogger.error("Error applying theme", e);
        }
    }

    public static String[] getThemeNames() {
        return new String[]{"norisk-dark", "norisk-light"};
    }

    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Color lighten(Color c, float amount) {
        return mix(c, Color.WHITE, amount);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(),
                Math.max(0, Math.min(255, alpha)));
    }

    public static class Theme {
        public String name;
        public Color background;
        public Color foreground;
        public Color textPrimary;
        public Color textSecondary;
        public Color textHover;
        public Color textSelected;
        public Color textDisabled;
        public Color panelBackground;
        public Color panelBackgroundAlt;
        public Color buttonBackground;
        public Color buttonForeground;
        public Color buttonHover;
        public Color buttonPressed;
        public Color buttonFocus;
        public Color comboBoxBackground;
        public Color comboBoxForeground;
        public Color scrollBarTrack;
        public Color scrollBarThumb;
        public Color scrollBarThumbHover;
        public Color selectionBackground;
        public Color selectionForeground;
        public Color accentColor;
        public Color accentColorHover;
        public Color accentGradientStart;
        public Color accentGradientEnd;
        public Color glowColor;
        public Color borderColor;
        public Color titleColor;
        public Color subtleText;
        public Color cardBackground;
        public Color cardBorder;
        public Color sidebarBackground;
        public Color sidebarHover;
        public Color sidebarActive;
        public Color toolbarBackground;
        public Color listHoverBackground;
        public Color listSelectedBackground;
        public Color errorColor;
        public Color warningColor;
        public Color successColor;
        public Color progressForeground;
        public Color progressBackground;
        public Color sliderTrack;
        public Color sliderThumb;
        public Color tooltipBackground;
        public Color tooltipForeground;
        public Color tabBackground;
        public Color tabHover;
        public Color tabSelected;
        public Color tabForeground;
    }
}
