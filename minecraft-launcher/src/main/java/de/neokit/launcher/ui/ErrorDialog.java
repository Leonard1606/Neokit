package de.neokit.launcher.ui;

import de.neokit.launcher.utils.PlatformPaths;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;

public final class ErrorDialog {
    private ErrorDialog() {
    }

    public static void show(Component parent, String title, String message) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), title,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JTextArea details = new JTextArea(message);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setRows(8);
        details.setColumns(58);
        details.setBorder(new EmptyBorder(10, 10, 10, 10));
        details.setBackground(theme.panelBackgroundAlt);
        details.setForeground(theme.foreground);
        JScrollPane scroll = new JScrollPane(details);
        scroll.setBorder(BorderFactory.createLineBorder(theme.borderColor));

        JButton copyLogs = UIFactory.createSecondaryButton("Copy logs", theme, ThemeManager.getSystemFontName());
        copyLogs.addActionListener(event -> {
            try {
                String logs = Files.readString(PlatformPaths.getLauncherLogFile());
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                        new java.awt.datatransfer.StringSelection(logs), null);
                copyLogs.setText("Logs copied");
            } catch (IOException | HeadlessException e) {
                JOptionPane.showMessageDialog(dialog,
                        "Could not copy launcher logs: " + e.getMessage(),
                        "Copy Logs Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton close = UIFactory.createAccentButton("Close", theme, ThemeManager.getSystemFontName());
        close.addActionListener(event -> dialog.dispose());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(copyLogs);
        actions.add(close);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(theme.background);
        content.setBorder(new EmptyBorder(16, 16, 16, 16));
        content.add(scroll, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(560, 250));
        dialog.setLocationRelativeTo(parent);
        ThemeManager.applyTheme(dialog);
        dialog.setVisible(true);
    }
}
