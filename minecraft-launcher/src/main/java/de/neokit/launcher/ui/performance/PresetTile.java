package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class PresetTile extends PerfTile {

    public PresetTile(TileTheme tt, String title, String description, String[][] presets, Consumer<String[]> onApply) {
        super(tt, tt.cardBg, 8);
        setBorder(UIScale.border(12, 14, 12, 14));

        if (title != null) {
            WrapText titleText = new WrapText(title);
            UIFactory.style(titleText, tt.fontName, Font.BOLD, 12);
            titleText.setForeground(tt.text);
            titleText.setMaxLines(1);
            titleText.setToolTipText(title);
            titleText.setAlignmentX(Component.LEFT_ALIGNMENT);
            addContent(titleText);
            addStrut(4);
        }

        WrapText descText = new WrapText(description);
        UIFactory.style(descText, tt.fontName, Font.PLAIN, 10);
        descText.setForeground(tt.subtle);
        descText.setAlignmentX(Component.LEFT_ALIGNMENT);
        addContent(descText);
        addStrut(10);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        for (String[] preset : presets) {
            JButton btn = UIFactory.createSmallButton(preset[0], tt.theme, tt.fontName, e -> {
                if (onApply != null) onApply.accept(preset);
            });
            btnRow.add(btn);
        }
        addContent(btnRow);
    }
}
