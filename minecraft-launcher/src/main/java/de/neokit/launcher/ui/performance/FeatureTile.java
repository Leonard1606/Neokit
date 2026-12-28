package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;

public class FeatureTile extends PerfTile {

    private final ToggleSwitch toggle;
    private final WrapText description;

    public FeatureTile(TileTheme tt, String title, String desc, boolean selected) {
        super(tt, tt.cardBg, 8);
        setBorder(UIScale.border(12, 14, 12, 14));

        JPanel headRow = new JPanel(new BorderLayout(8, 0));
        headRow.setOpaque(false);
        headRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        headRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        WrapText titleText = new WrapText(title);
        UIFactory.style(titleText, tt.fontName, Font.BOLD, 12);
        titleText.setForeground(tt.text);
        titleText.setMaxLines(1);
        titleText.setToolTipText(title);
        headRow.add(titleText, BorderLayout.CENTER);

        toggle = new ToggleSwitch(tt);
        toggle.setSelected(selected);
        headRow.add(toggle, BorderLayout.EAST);

        addContent(headRow);
        addStrut(6);

        description = new WrapText(desc);
        UIFactory.style(description, tt.fontName, Font.PLAIN, 10);
        description.setForeground(tt.subtle);
        addContent(description);
    }

    public boolean isSelected() {
        return toggle.isSelected();
    }

    public void setOnChange(Runnable onChange) {
        toggle.setOnChange(onChange);
    }

    public void setToggleSelected(boolean selected) {
        toggle.setSelected(selected);
    }
}
