package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;

public class StatTile extends PerfTile {

    private final WrapText valueText;

    public StatTile(TileTheme tt, String label, Color valueColor) {
        super(tt, tt.altBg, 8);
        setBorder(UIScale.border(10, 12, 10, 12));

        JLabel labelComp = UIFactory.label(label, tt.fontName, Font.PLAIN, 10);
        labelComp.setForeground(tt.subtle);
        addContent(labelComp);
        addStrut(4);

        valueText = new WrapText("\u2014");
        UIFactory.style(valueText, tt.fontName, Font.BOLD, 15);
        valueText.setForeground(valueColor);
        addContent(valueText);
    }

    public void setValue(String v) {
        valueText.setText(v == null || v.isEmpty() ? "\u2014" : v);
    }

    public void setValueColor(Color c) {
        valueText.setForeground(c);
    }
}
