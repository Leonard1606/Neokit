package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.ThemeManager;
import de.neokit.launcher.ui.UIScale;

import java.awt.*;

public class TileTheme {

    public final ThemeManager.Theme theme;
    public final String fontName;
    public final Color cardBg;
    public final Color altBg;
    public final Color border;
    public final Color text;
    public final Color subtle;
    public final Color accent;
    public final Color title;

    public TileTheme(ThemeManager.Theme theme, String fontName) {
        this.theme = theme;
        this.fontName = fontName;
        this.cardBg = theme.cardBackground;
        this.altBg = theme.panelBackgroundAlt;
        this.border = theme.cardBorder;
        this.text = theme.foreground;
        this.subtle = theme.subtleText;
        this.accent = theme.accentColor;
        this.title = theme.titleColor;
    }

    public int px(int base) {
        return UIScale.px(base);
    }
}
