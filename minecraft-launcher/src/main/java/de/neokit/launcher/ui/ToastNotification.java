package de.neokit.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;

public class ToastNotification {

    public enum Type {
        SUCCESS, ERROR, WARNING, INFO
    }

    private static final int TOAST_WIDTH = 320;
    private static final int TOAST_HEIGHT = 52;
    private static final int FADE_DURATION = 150;
    private static final int DISPLAY_DURATION = 3000;
    private static final int MARGIN = 16;

    private final JDialog toast;
    private final Timer fadeTimer;
    private final Timer slideTimer;
    private float opacity = 1f;
    private int slideOffset;
    private final int targetX;
    private final int targetY;

    public ToastNotification(JFrame parent, String message, Type type) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        toast = new JDialog(parent);
        toast.setUndecorated(true);
        toast.setAlwaysOnTop(true);
        toast.setFocusableWindowState(false);
        toast.setBackground(new Color(0, 0, 0, 0));

        Color bgColor = switch (type) {
            case SUCCESS -> new Color(0x1B, 0x3A, 0x2B);
            case ERROR -> new Color(0x3A, 0x1B, 0x1B);
            case WARNING -> new Color(0x3A, 0x35, 0x1B);
            case INFO -> new Color(0x1B, 0x2A, 0x3A);
        };
        Color accentColor = switch (type) {
            case SUCCESS -> theme.successColor;
            case ERROR -> theme.errorColor;
            case WARNING -> theme.warningColor;
            case INFO -> theme.accentColor;
        };

        JPanel panel = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                g2.setColor(accentColor);
                g2.fill(new RoundRectangle2D.Double(0, 0, 4, getHeight(), 2, 2));
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(UIScale.border(14, 16, 14, 16));

        JLabel iconLabel = new JLabel();
        iconLabel.setIcon(switch (type) {
            case SUCCESS -> IconGenerator.getIcon(IconGenerator.Icon.CHECK, UIScale.px(18), theme.successColor);
            case ERROR -> IconGenerator.getIcon(IconGenerator.Icon.X, UIScale.px(18), theme.errorColor);
            case WARNING -> IconGenerator.getIcon(IconGenerator.Icon.WARNING, UIScale.px(18), theme.warningColor);
            case INFO -> IconGenerator.getIcon(IconGenerator.Icon.INFO, UIScale.px(18), theme.accentColor);
        });
        iconLabel.setVerticalAlignment(SwingConstants.TOP);
        panel.add(iconLabel, BorderLayout.WEST);

        JLabel msgLabel = new JLabel(message);
        UIFactory.style(msgLabel, ThemeManager.getSystemFontName(), Font.PLAIN, 12);
        msgLabel.setForeground(Color.WHITE);
        panel.add(msgLabel, BorderLayout.CENTER);

        JButton closeBtn = new JButton("\u2715");
        UIFactory.style(closeBtn, ThemeManager.getSystemFontName(), Font.PLAIN, 11);
        closeBtn.setForeground(new Color(180, 180, 180));
        closeBtn.setBackground(new Color(0, 0, 0, 0));
        closeBtn.setBorder(UIScale.border(0, 4, 0, 4));
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dismiss());
        panel.add(closeBtn, BorderLayout.EAST);

        toast.setContentPane(panel);

        Point parentLoc = parent.getLocationOnScreen();
        targetX = parentLoc.x + parent.getWidth() - UIScale.px(TOAST_WIDTH) - UIScale.px(MARGIN);
        targetY = parentLoc.y + UIScale.px(MARGIN);
        slideOffset = -UIScale.px(TOAST_HEIGHT) - UIScale.px(MARGIN);

        toast.setSize(UIScale.dim(TOAST_WIDTH, TOAST_HEIGHT));
        toast.setLocation(targetX, targetY + slideOffset);

        parent.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                Point newLoc = parent.getLocationOnScreen();
                toast.setLocation(newLoc.x + parent.getWidth() - UIScale.px(TOAST_WIDTH) - UIScale.px(MARGIN), toast.getY());
            }
            @Override
            public void componentResized(ComponentEvent e) {
                Point newLoc = parent.getLocationOnScreen();
                toast.setLocation(newLoc.x + parent.getWidth() - UIScale.px(TOAST_WIDTH) - UIScale.px(MARGIN), toast.getY());
            }
        });

        slideTimer = new Timer(10, null);
        fadeTimer = new Timer(20, null);
    }

    public void show() {
        toast.setVisible(true);
        slideTimer.addActionListener(e -> {
            slideOffset += 8;
            if (slideOffset >= 0) {
                slideOffset = 0;
                slideTimer.stop();
                startDismissTimer();
            }
            toast.setLocation(targetX, targetY + slideOffset);
        });
        slideTimer.start();
    }

    private void startDismissTimer() {
        Timer dismissTimer = new Timer(DISPLAY_DURATION, e -> fadeOut());
        dismissTimer.setRepeats(false);
        dismissTimer.start();
    }

    private void fadeOut() {
        fadeTimer.addActionListener(e -> {
            opacity -= 0.08f;
            if (opacity <= 0f) {
                opacity = 0f;
                fadeTimer.stop();
                toast.dispose();
                return;
            }
            toast.setOpacity(Math.max(0.01f, opacity));
        });
        fadeTimer.start();
    }

    public void dismiss() {
        if (slideTimer.isRunning()) slideTimer.stop();
        if (fadeTimer.isRunning()) fadeTimer.stop();
        toast.dispose();
    }

    public static void show(JFrame parent, String message, Type type) {
        ToastNotification toast = new ToastNotification(parent, message, type);
        toast.show();
    }
}
