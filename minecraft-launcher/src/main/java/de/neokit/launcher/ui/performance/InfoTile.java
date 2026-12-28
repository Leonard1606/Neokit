package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import java.awt.*;

public class InfoTile extends PerfTile {

    public InfoTile(TileTheme tt, String title, String description, Color accent) {
        super(tt, tt.cardBg, 8);
        setBorder(UIScale.border(12, 14, 12, 14));

        WrapText titleText = new WrapText(title);
        UIFactory.style(titleText, tt.fontName, Font.BOLD, 12);
        titleText.setForeground(accent);
        addContent(titleText);
        addStrut(6);

        WrapText descriptionText = new WrapText(description);
        UIFactory.style(descriptionText, tt.fontName, Font.PLAIN, 10);
        descriptionText.setForeground(tt.subtle);
        addContent(descriptionText);
    }
}
