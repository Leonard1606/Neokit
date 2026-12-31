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
        String fontName = ThemeManager.getSystemFontName();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), title,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JTextArea details = new JTextArea(message);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setRows(8);
        details.setColumns(58);
        UIFactory.style(details, fontName, Font.PLAIN, 12);
        details.setBorder(UIScale.border(12, 14, 12, 14));
        details.setBackground(theme.cardBackground);
        details.setForeground(theme.foreground);
        JScrollPane scroll = new JScrollPane(details);
        UIFactory.styleScrollPane(scroll, theme);
        scroll.getViewport().setBackground(theme.cardBackground);

        JButton copyLogs = UIFactory.createSecondaryButton("Copy logs", theme, fontName);
        copyLogs.setBorder(UIScale.border(8, 16, 8, 16));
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

        JButton close = UIFactory.createAccentButton("Close", theme, fontName);
        close.setBorder(UIScale.border(10, 20, 10, 20));
        close.addActionListener(event -> dialog.dispose());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        actions.setBorder(UIScale.border(16, 0, 0, 0));
        actions.add(copyLogs);
        actions.add(close);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(theme.background);
        content.setBorder(UIScale.border(20, 20, 16, 20));
        content.add(scroll, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setMinimumSize(UIScale.dim(560, 260));
        dialog.setLocationRelativeTo(parent);
        ThemeManager.applyTheme(dialog);
        dialog.setVisible(true);
    }
}
