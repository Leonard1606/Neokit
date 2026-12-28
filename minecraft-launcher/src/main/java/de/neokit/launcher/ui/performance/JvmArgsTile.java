package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class JvmArgsTile extends PerfTile {

    private final JTextField argsField;
    private final JButton saveButton;

    public JvmArgsTile(TileTheme tt) {
        super(tt, tt.cardBg, 8);
        setBorder(UIScale.border(12, 14, 12, 14));

        WrapText titleText = new WrapText("Additional JVM Arguments");
        UIFactory.style(titleText, tt.fontName, Font.BOLD, 12);
        titleText.setForeground(tt.text);
        titleText.setMaxLines(1);
        addContent(titleText);
        addStrut(4);

        WrapText hint = new WrapText("Passed to Minecraft when the game launches.");
        UIFactory.style(hint, tt.fontName, Font.PLAIN, 10);
        hint.setForeground(tt.subtle);
        addContent(hint);
        addStrut(10);

        argsField = new JTextField();
        UIFactory.style(argsField, "Consolas", Font.PLAIN, 11);
        argsField.setBackground(tt.theme.panelBackgroundAlt);
        argsField.setForeground(tt.text);
        argsField.setCaretColor(tt.text);
        argsField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(tt.theme.borderColor, 1, 6),
                UIScale.border(8, 12, 8, 12)
        ));
        argsField.setAlignmentX(Component.LEFT_ALIGNMENT);
        UIScale.setScaledMaxHeight(argsField, 34);
        argsField.setToolTipText("Additional JVM arguments for Minecraft");
        addContent(argsField);
        addStrut(10);

        JPanel presetRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        presetRow.setOpaque(false);
        presetRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        presetRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        addPreset(presetRow, "Performance", "-XX:+UseG1GC -XX:MaxGCPauseMillis=50 -XX:+UnlockExperimentalVMOptions");
        addPreset(presetRow, "Low Latency", "-XX:+UseZGC -XX:+UnlockExperimentalVMOptions");
        addPreset(presetRow, "Compatibility", "-XX:+UseParallelGC");
        addContent(presetRow);
        addStrut(10);

        saveButton = UIFactory.createAccentButton("Save", tt.theme, tt.fontName);
        saveButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        addContent(saveButton);
    }

    private void addPreset(JPanel row, String name, String args) {
        JButton btn = UIFactory.createSmallButton(name, tt.theme, tt.fontName,
                e -> argsField.setText(args));
        row.add(btn);
    }

    public String getArgs() {
        return argsField.getText().trim();
    }

    public void setArgs(String args) {
        argsField.setText(args == null ? "" : args);
    }

    public void setOnSave(ActionListener listener) {
        if (listener != null) saveButton.addActionListener(listener);
    }

    @Override
    public Dimension getPreferredSize() {
        int w = getWidth() > 0 ? getWidth() : UIScale.px(900);
        return new Dimension(Math.max(1, super.getPreferredSize().width), getPreferredHeight(w));
    }
}
