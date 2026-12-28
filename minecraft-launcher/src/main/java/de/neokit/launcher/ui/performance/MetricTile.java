package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;

public class MetricTile extends PerfTile {

    private final JLabel percentLabel;
    private final JLabel detailLabel;
    private final MetricBar bar;

    public MetricTile(TileTheme tt, String title) {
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

        percentLabel = UIFactory.label("0%", tt.fontName, Font.BOLD, 12);
        percentLabel.setForeground(tt.theme.successColor);
        headRow.add(percentLabel, BorderLayout.EAST);
        addContent(headRow);
        addStrut(8);

        bar = new MetricBar(tt, tt.theme.successColor);
        addContent(bar);
        addStrut(6);

        detailLabel = UIFactory.label("0 MB / 0 MB", tt.fontName, Font.PLAIN, 11);
        detailLabel.setForeground(tt.subtle);
        detailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        addContent(detailLabel);
    }

    public MetricBar getBar() {
        return bar;
    }

    public void setPercent(int percent) {
        percentLabel.setText(percent + "%");
        bar.setValue(percent);
    }

    public void setPercentColor(Color c) {
        percentLabel.setForeground(c);
        bar.setFillColor(c);
    }

    public void setDetail(String detail) {
        detailLabel.setText(detail);
    }
}
