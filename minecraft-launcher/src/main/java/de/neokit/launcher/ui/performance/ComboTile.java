package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;

public class ComboTile extends PerfTile {

    private final JComboBox<String> combo;

    public ComboTile(TileTheme tt, String label, String[] options) {
        super(tt, tt.cardBg, 8);
        setBorder(UIScale.border(12, 14, 12, 14));

        WrapText titleText = new WrapText(label);
        UIFactory.style(titleText, tt.fontName, Font.BOLD, 12);
        titleText.setForeground(tt.text);
        titleText.setMaxLines(1);
        titleText.setToolTipText(label);
        titleText.setAlignmentX(Component.LEFT_ALIGNMENT);
        addContent(titleText);
        addStrut(8);

        combo = new JComboBox<>(options);
        UIFactory.style(combo, tt.fontName, Font.PLAIN, 12);
        combo.setBackground(tt.theme.comboBoxBackground);
        combo.setForeground(tt.theme.comboBoxForeground);
        combo.setFocusable(true);
        UIScale.setScaledMaxHeight(combo, 30);
        addContent(combo);
    }

    public JComboBox<String> getCombo() {
        return combo;
    }
}
