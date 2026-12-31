package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;

public class InfoRow extends PerfTile {

    private static final int KEY_GAP = 14;

    private final JLabel keyLabel;
    private final WrapText valueText;

    public InfoRow(TileTheme tt, String label, String value) {
        super(tt, tt.altBg, 8);
        setBorder(UIScale.border(9, 12, 9, 12));
        setContentLayout(new BorderLayout(UIScale.px(KEY_GAP), 0));

        keyLabel = UIFactory.label(label, tt.fontName, Font.BOLD, 12);
        keyLabel.setForeground(tt.subtle);
        content.add(keyLabel, BorderLayout.WEST);

        valueText = new WrapText(value == null ? "\u2014" : value);
        UIFactory.style(valueText, tt.fontName, Font.PLAIN, 12);
        valueText.setForeground(tt.text);
        valueText.setWrapToParentWidth(true);
        content.add(valueText, BorderLayout.CENTER);
    }

    public void setValue(String value) {
        valueText.setText(value == null || value.isEmpty() ? "\u2014" : value);
    }

    @Override
    public int getPreferredHeight(int width) {
        int inner = Math.max(1, width - getInsets().left - getInsets().right);
        int keyW = keyLabel.getPreferredSize().width;
        int valW = Math.max(1, inner - keyW - KEY_GAP);
        int valH = valueText.getPreferredHeight(valW);
        int keyH = keyLabel.getPreferredSize().height;
        return getInsets().top + Math.max(keyH, valH) + getInsets().bottom;
    }

    @Override
    public Dimension getPreferredSize() {
        int fallback = UIScale.px(600);
        return new Dimension(fallback, getPreferredHeight(fallback));
    }
}
