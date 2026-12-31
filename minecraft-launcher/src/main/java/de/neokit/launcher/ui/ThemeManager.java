package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;

import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Theme Manager for OneClient-style dark theme
 * All colors are based on DesignSystem tokens
 */
public class ThemeManager {
    private static final Map<String, Theme> THEMES = new HashMap<>();

    static {
        // OneClient Dark Theme - Primary theme
        Theme oneClientDark = createOneClientDarkTheme();
        THEMES.put("oneclient-dark", oneClientDark);
        
        // NeoKit Dark Theme - Legacy compatibility
        Theme neokitDark = createNeoKitDarkTheme();
        THEMES.put("norisk-dark", neokitDark);
        
        // NeoKit Light Theme - Legacy compatibility
        Theme neokitLight = createNeoKitLightTheme();
        THEMES.put("norisk-light", neokitLight);
    }

    private static Theme createOneClientDarkTheme() {
        Theme theme = new Theme();
        theme.name = "OneClient Dark";
        
        // Background colors
        theme.background = DesignSystem.Colors.BG_PRIMARY;
        theme.panelBackground = DesignSystem.Colors.BG_SECONDARY;
        theme.panelBackgroundAlt = DesignSystem.Colors.BG_TERTIARY;
        theme.cardBackground = DesignSystem.Colors.BG_SECONDARY;
        theme.sidebarBackground = DesignSystem.Colors.BG_SIDEBAR;
        theme.toolbarBackground = DesignSystem.Colors.BG_SIDEBAR;
        
        // Foreground/text colors
        theme.foreground = DesignSystem.Colors.TEXT_PRIMARY;
        theme.textPrimary = DesignSystem.Colors.TEXT_PRIMARY;
        theme.textSecondary = DesignSystem.Colors.TEXT_SECONDARY;
        theme.textHover = DesignSystem.Colors.TEXT_PRIMARY;
        theme.textSelected = DesignSystem.Colors.TEXT_PRIMARY;
        theme.textDisabled = DesignSystem.Colors.TEXT_DISABLED;
        theme.titleColor = DesignSystem.Colors.TEXT_PRIMARY;
        theme.subtleText = DesignSystem.Colors.TEXT_TERTIARY;
        
        // Accent colors
        theme.accentColor = DesignSystem.Colors.ACCENT_PRIMARY;
        theme.accentColorHover = DesignSystem.Colors.ACCENT_SECONDARY;
        theme.accentGradientStart = DesignSystem.Colors.ACCENT_GRADIENT_START;
        theme.accentGradientEnd = DesignSystem.Colors.ACCENT_GRADIENT_END;
        theme.glowColor = DesignSystem.Colors.ACCENT_PRIMARY;
        
        // Semantic colors
        theme.errorColor = DesignSystem.Colors.ERROR;
        theme.warningColor = DesignSystem.Colors.WARNING;
        theme.successColor = DesignSystem.Colors.SUCCESS;
        
        // Border colors
        theme.borderColor = DesignSystem.Colors.BORDER_PRIMARY;
        theme.cardBorder = DesignSystem.Colors.BORDER_PRIMARY;
        
        // Button colors
        theme.buttonBackground = DesignSystem.Colors.BTN_SECONDARY_BG;
        theme.buttonForeground = DesignSystem.Colors.TEXT_PRIMARY;
        theme.buttonHover = DesignSystem.Colors.BTN_SECONDARY_HOVER;
        theme.buttonPressed = DesignSystem.Colors.ACCENT_PRIMARY;
        theme.buttonFocus = DesignSystem.Colors.ACCENT_PRIMARY;
        
        // ComboBox colors
        theme.comboBoxBackground = DesignSystem.Colors.INPUT_BG;
        theme.comboBoxForeground = DesignSystem.Colors.INPUT_TEXT;
        
        // Scrollbar colors
        theme.scrollBarTrack = DesignSystem.Colors.SCROLLBAR_TRACK;
        theme.scrollBarThumb = DesignSystem.Colors.SCROLLBAR_THUMB;
        theme.scrollBarThumbHover = DesignSystem.Colors.SCROLLBAR_THUMB_HOVER;
        
        // Selection colors (high contrast)
        theme.selectionBackground = DesignSystem.Colors.ACCENT_PRIMARY;
        theme.selectionForeground = DesignSystem.Colors.TEXT_PRIMARY;
        theme.listHoverBackground = DesignSystem.Colors.BG_TERTIARY;
        theme.listSelectedBackground = DesignSystem.Colors.ACCENT_PRIMARY;
        
        // Sidebar colors
        theme.sidebarHover = DesignSystem.Colors.BG_TERTIARY;
        theme.sidebarActive = DesignSystem.Colors.BG_ELEVATED;
        
        // Progress colors
        theme.progressForeground = DesignSystem.Colors.ACCENT_PRIMARY;
        theme.progressBackground = DesignSystem.Colors.BG_ELEVATED;
        
        // Slider colors
        theme.sliderTrack = DesignSystem.Colors.BORDER_PRIMARY;
        theme.sliderThumb = DesignSystem.Colors.ACCENT_PRIMARY;
        
        // Tooltip colors
        theme.tooltipBackground = DesignSystem.Colors.BG_ELEVATED;
        theme.tooltipForeground = DesignSystem.Colors.TEXT_PRIMARY;
        
        // Tab colors
        theme.tabBackground = DesignSystem.Colors.BG_SIDEBAR;
        theme.tabHover = DesignSystem.Colors.BG_TERTIARY;
        theme.tabSelected = DesignSystem.Colors.BG_ELEVATED;
        theme.tabForeground = DesignSystem.Colors.TEXT_PRIMARY;
        
        return theme;
    }

    private static Theme createNeoKitDarkTheme() {
        Theme theme = new Theme();
        theme.name = "NeoKit Dark";
        
        theme.background = new Color(0x0B0E14);
        theme.accentGradientStart = new Color(0x7487FF);
        theme.accentGradientEnd = new Color(0x9B6DFF);
        theme.glowColor = new Color(0x7487FF);
        theme.foreground = new Color(0xE2E7F0);
        theme.textPrimary = new Color(0xE2E7F0);
        theme.textSecondary = new Color(0xA0A9B8);
        theme.textHover = new Color(0xF5F7FB);
        theme.textSelected = new Color(0xFFFFFF);
        theme.textDisabled = new Color(0x657083);
        theme.panelBackground = new Color(0x11151D);
        theme.panelBackgroundAlt = new Color(0x171D28);
        theme.buttonBackground = new Color(0x202735);
        theme.buttonForeground = new Color(0xE2E7F0);
        theme.buttonHover = new Color(0x2A3445);
        theme.buttonPressed = new Color(0x5368E8);
        theme.buttonFocus = new Color(0xA6B1FF);
        theme.comboBoxBackground = new Color(0x171D28);
        theme.comboBoxForeground = new Color(0xE2E7F0);
        theme.scrollBarTrack = new Color(0x11151D);
        theme.scrollBarThumb = new Color(0x303A4C);
        theme.scrollBarThumbHover = new Color(0x46536A);
        theme.selectionBackground = new Color(0x5368E8);
        theme.selectionForeground = new Color(0xFFFFFF);
        theme.accentColor = new Color(0x7487FF);
        theme.accentColorHover = new Color(0x8797FF);
        theme.borderColor = new Color(0x293140);
        theme.titleColor = new Color(0xF2F4F8);
        theme.subtleText = new Color(0x8993A3);
        theme.cardBackground = new Color(0x151A23);
        theme.cardBorder = new Color(0x293140);
        theme.sidebarBackground = new Color(0x11151D);
        theme.sidebarHover = new Color(0x1B2230);
        theme.sidebarActive = new Color(0x202939);
        theme.toolbarBackground = new Color(0x11151D);
        theme.listHoverBackground = new Color(0x202735);
        theme.listSelectedBackground = new Color(0x29344A);
        theme.errorColor = new Color(0xFF4444);
        theme.warningColor = new Color(0xFFAA00);
        theme.successColor = new Color(0x00C853);
        theme.progressForeground = new Color(0x7487FF);
        theme.progressBackground = new Color(0x202735);
        theme.sliderTrack = new Color(0x293140);
        theme.sliderThumb = new Color(0x7487FF);
        theme.tooltipBackground = new Color(0x202735);
        theme.tooltipForeground = new Color(0xE2E7F0);
        theme.tabBackground = new Color(0x11151D);
        theme.tabHover = new Color(0x1B2230);
        theme.tabSelected = new Color(0x202939);
        theme.tabForeground = new Color(0xE2E7F0);
        
        return theme;
    }

    private static Theme createNeoKitLightTheme() {
        Theme theme = new Theme();
        theme.name = "NeoKit Light";
        
        theme.background = new Color(0xF0F0F0);
        theme.accentGradientStart = new Color(0x0099FF);
        theme.accentGradientEnd = new Color(0x7C4DFF);
        theme.glowColor = new Color(0x0099FF);
        theme.foreground = new Color(0x222222);
        theme.textPrimary = new Color(0x222222);
        theme.textSecondary = new Color(0x555555);
        theme.textHover = new Color(0x111111);
        theme.textSelected = new Color(0xFFFFFF);
        theme.textDisabled = new Color(0xAAAAAA);
        theme.panelBackground = new Color(0xFFFFFF);
        theme.panelBackgroundAlt = new Color(0xE8E8E8);
        theme.buttonBackground = new Color(0xE0E0E0);
        theme.buttonForeground = new Color(0x222222);
        theme.buttonHover = new Color(0xD0D0D0);
        theme.buttonPressed = new Color(0x0088EE);
        theme.buttonFocus = new Color(0x0099FF);
        theme.comboBoxBackground = new Color(0xFFFFFF);
        theme.comboBoxForeground = new Color(0x222222);
        theme.scrollBarTrack = new Color(0xF0F0F0);
        theme.scrollBarThumb = new Color(0xC0C0C0);
        theme.scrollBarThumbHover = new Color(0xA0A0A0);
        theme.selectionBackground = new Color(0x0099FF);
        theme.selectionForeground = new Color(0xFFFFFF);
        theme.accentColor = new Color(0x0099FF);
        theme.accentColorHover = new Color(0x33ADFF);
        theme.borderColor = new Color(0xD0D0D0);
        theme.titleColor = new Color(0x111111);
        theme.subtleText = new Color(0x888888);
        theme.cardBackground = new Color(0xFFFFFF);
        theme.cardBorder = new Color(0xD0D0D0);
        theme.sidebarBackground = new Color(0xFFFFFF);
        theme.sidebarHover = new Color(0xF0F0F0);
        theme.sidebarActive = new Color(0xE8E8E8);
        theme.toolbarBackground = new Color(0xF0F0F0);
        theme.listHoverBackground = new Color(0xE0E0E0);
        theme.listSelectedBackground = new Color(0xD0D0D0);
        theme.errorColor = new Color(0xDC2626);
        theme.warningColor = new Color(0xD97706);
        theme.successColor = new Color(0x16A34A);
        theme.progressForeground = new Color(0x0099FF);
        theme.progressBackground = new Color(0xE0E0E0);
        theme.sliderTrack = new Color(0xD0D0D0);
        theme.sliderThumb = new Color(0x0099FF);
        theme.tooltipBackground = new Color(0xE8E8E8);
        theme.tooltipForeground = new Color(0x222222);
        theme.tabBackground = new Color(0xFFFFFF);
        theme.tabHover = new Color(0xF0F0F0);
        theme.tabSelected = new Color(0xE8E8E8);
        theme.tabForeground = new Color(0x222222);
        
        return theme;
    }

    public static Theme getCurrentTheme() {
        String theme = ConfigManager.getTheme();
        return THEMES.getOrDefault(theme, THEMES.get("oneclient-dark"));
    }

    public static String getSystemFontName() {
        return DesignSystem.getSystemFontName();
    }

    public static Font getUIFont(int style, int size) {
        return new Font(getSystemFontName(), style, size);
    }

    public static void applyTheme(Window window) {
        Theme theme = getCurrentTheme();
        String fontName = getSystemFontName();
        FontUIResource baseFont = new FontUIResource(fontName, Font.PLAIN, 13);
        FontUIResource smallFont = new FontUIResource(fontName, Font.PLAIN, 12);
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        for (String key : new String[] {"Label.font", "Button.font", "TextField.font", "TextArea.font", "ComboBox.font",
                "List.font", "Table.font", "TabbedPane.font", "CheckBox.font", "RadioButton.font", "ToolTip.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "TitledBorder.font"}) {
            UIManager.put(key, baseFont);
        }
        UIManager.put("defaultFont", baseFont);
        UIManager.put("Component.smallFont", smallFont);

        // Set Nimbus theme properties
        UIManager.put("control", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBase", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBackground", new ColorUIResource(theme.panelBackground));
        UIManager.put("nimbusBorder", new ColorUIResource(theme.borderColor));
        UIManager.put("nimbusFocus", new ColorUIResource(theme.accentColor));
        UIManager.put("nimbusLightBlue", new ColorUIResource(theme.accentColor));
        UIManager.put("text", new ColorUIResource(theme.foreground));

        // Selection colors
        UIManager.put("nimbusSelectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("nimbusSelectionForeground", new ColorUIResource(theme.selectionForeground));
        
        // Menu colors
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

        // Button colors
        UIManager.put("Button.background", new ColorUIResource(theme.buttonBackground));
        UIManager.put("Button.foreground", new ColorUIResource(theme.buttonForeground));
        UIManager.put("Button.focus", new ColorUIResource(theme.buttonFocus));
        UIManager.put("Button.font", baseFont);
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.FALSE);

        // Toggle Button colors
        UIManager.put("ToggleButton.background", new ColorUIResource(theme.buttonBackground));
        UIManager.put("ToggleButton.foreground", new ColorUIResource(theme.buttonForeground));
        UIManager.put("ToggleButton.font", baseFont);
        UIManager.put("ToggleButton.select", new ColorUIResource(theme.accentColor));

        // ComboBox colors
        UIManager.put("ComboBox.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("ComboBox.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("ComboBox.font", baseFont);
        UIManager.put("ComboBox.buttonBackground", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("ComboBox.buttonShadow", new ColorUIResource(theme.panelBackground));
        UIManager.put("ComboBox.buttonDarkShadow", new ColorUIResource(theme.panelBackground));
        UIManager.put("ComboBox.buttonHighlight", new ColorUIResource(theme.panelBackground));

        // Label colors
        UIManager.put("Label.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("Label.font", baseFont);

        // Panel colors
        UIManager.put("Panel.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("Panel.foreground", new ColorUIResource(theme.foreground));

        // TextField colors
        UIManager.put("TextField.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("TextField.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("TextField.caretForeground", new ColorUIResource(theme.foreground));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("TextField.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("TextField.font", baseFont);
        UIManager.put("TextField.border", new ColorUIResource(theme.borderColor));
        UIManager.put("TextField.inactiveForeground", new ColorUIResource(theme.textDisabled));

        // PasswordField colors
        UIManager.put("PasswordField.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("PasswordField.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("PasswordField.caretForeground", new ColorUIResource(theme.foreground));
        UIManager.put("PasswordField.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("PasswordField.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("PasswordField.font", baseFont);

        // ScrollPane colors
        UIManager.put("ScrollPane.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("ScrollBar.track", new ColorUIResource(theme.scrollBarTrack));
        UIManager.put("ScrollBar.thumb", new ColorUIResource(theme.scrollBarThumb));
        UIManager.put("ScrollBar.thumbHighlight", new ColorUIResource(theme.scrollBarThumbHover));
        UIManager.put("ScrollBar.thumbShadow", new ColorUIResource(theme.scrollBarThumb));
        UIManager.put("ScrollBar.thumbDarkShadow", new ColorUIResource(theme.borderColor));
        UIManager.put("ScrollBar.width", 8);

        // ProgressBar colors
        UIManager.put("ProgressBar.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("ProgressBar.foreground", new ColorUIResource(theme.accentColor));
        UIManager.put("ProgressBar.selectionBackground", new ColorUIResource(theme.foreground));
        UIManager.put("ProgressBar.selectionForeground", new ColorUIResource(theme.foreground));

        // OptionPane colors
        UIManager.put("OptionPane.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(theme.foreground));
        UIManager.put("OptionPane.buttonFont", baseFont);

        // ToolTip colors
        UIManager.put("ToolTip.background", new ColorUIResource(theme.tooltipBackground));
        UIManager.put("ToolTip.foreground", new ColorUIResource(theme.tooltipForeground));
        UIManager.put("ToolTip.font", new FontUIResource(fontName, Font.PLAIN, 11));

        // List colors
        UIManager.put("List.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("List.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("List.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("List.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("List.font", baseFont);

        // Tree colors
        UIManager.put("Tree.background", new ColorUIResource(theme.comboBoxBackground));
        UIManager.put("Tree.foreground", new ColorUIResource(theme.comboBoxForeground));
        UIManager.put("Tree.selectionBackground", new ColorUIResource(theme.selectionBackground));
        UIManager.put("Tree.selectionForeground", new ColorUIResource(theme.selectionForeground));
        UIManager.put("Tree.font", baseFont);

        // Viewport colors
        UIManager.put("Viewport.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("Viewport.foreground", new ColorUIResource(theme.foreground));

        // Slider colors
        UIManager.put("Slider.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("Slider.foreground", new ColorUIResource(theme.accentColor));
        UIManager.put("Slider.track", new ColorUIResource(theme.sliderTrack));
        UIManager.put("Slider.thumb", new ColorUIResource(theme.sliderThumb));

        // CheckBox colors
        UIManager.put("CheckBox.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("CheckBox.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("CheckBox.select", new ColorUIResource(theme.accentColor));
        UIManager.put("CheckBox.font", baseFont);

        // RadioButton colors
        UIManager.put("RadioButton.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("RadioButton.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("RadioButton.select", new ColorUIResource(theme.accentColor));
        UIManager.put("RadioButton.font", baseFont);

        // FileChooser colors
        UIManager.put("FileChooser.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("FileChooser.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("FileChooser.listViewBackground", new ColorUIResource(theme.panelBackground));
        UIManager.put("FileChooser.listViewForeground", new ColorUIResource(theme.foreground));
        UIManager.put("FileChooser.detailsViewBackground", new ColorUIResource(theme.panelBackground));
        UIManager.put("FileChooser.detailsViewForeground", new ColorUIResource(theme.foreground));

        // TabbedPane colors
        UIManager.put("TabbedPane.background", new ColorUIResource(theme.panelBackground));
        UIManager.put("TabbedPane.foreground", new ColorUIResource(theme.foreground));
        UIManager.put("TabbedPane.selected", new ColorUIResource(theme.tabSelected));
        UIManager.put("TabbedPane.selectForeground", new ColorUIResource(theme.tabForeground));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(theme.panelBackground));
        UIManager.put("TabbedPane.borderHightlightColor", new ColorUIResource(theme.accentColor));
        UIManager.put("TabbedPane.darkShadow", new ColorUIResource(theme.borderColor));
        UIManager.put("TabbedPane.light", new ColorUIResource(theme.borderColor));
        UIManager.put("TabbedPane.highlight", new ColorUIResource(theme.borderColor));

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
        return new String[]{"oneclient-dark", "norisk-dark", "norisk-light"};
    }

    /**
     * Mix two colors with a factor
     */
    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /**
     * Lighten a color
     */
    public static Color lighten(Color c, float amount) {
        return mix(c, Color.WHITE, amount);
    }

    /**
     * Darken a color
     */
    public static Color darken(Color c, float amount) {
        return mix(c, Color.BLACK, amount);
    }

    /**
     * Add alpha to a color
     */
    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(),
                Math.max(0, Math.min(255, alpha)));
    }

    /**
     * Theme data class
     */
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
