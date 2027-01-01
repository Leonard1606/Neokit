package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class TitleBar extends JPanel {
    private Point dragOffset;

    public TitleBar(JFrame frame, ThemeManager.Theme theme, String fontName) {
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(theme.toolbarBackground);
        setPreferredSize(UIScale.dim(0, DesignSystem.Sizes.TITLEBAR_HEIGHT));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.borderColor));

        JLabel title = new JLabel("NeoKit Launcher");
        title.setFont(DesignSystem.Typography.font(fontName, Font.BOLD, DesignSystem.Typography.SIZE_LG));
        title.setForeground(theme.textPrimary);
        title.setBorder(UIFactory.border(0, 16, 0, 0));
        add(title, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(createButton(frame, theme, IconGenerator.Icon.MINIMIZE, "Minimize",
                () -> frame.setState(Frame.ICONIFIED)));
        buttons.add(createButton(frame, theme,
                frame.getExtendedState() == Frame.MAXIMIZED_BOTH
                        ? IconGenerator.Icon.RESTORE : IconGenerator.Icon.MAXIMIZE,
                "Maximize",
                () -> {
                    if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                        frame.setExtendedState(Frame.NORMAL);
                    } else {
                        frame.setExtendedState(Frame.MAXIMIZED_BOTH);
                    }
                }));
        buttons.add(createButton(frame, theme, IconGenerator.Icon.CLOSE, "Close", () -> frame.dispose()));

        add(buttons, BorderLayout.EAST);

        MouseAdapter dragListener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1) {
                    dragOffset = event.getPoint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (dragOffset == null || event.getModifiersEx() == 0
                        || (event.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) == 0) {
                    return;
                }
                if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                    frame.setExtendedState(Frame.NORMAL);
                }
                Point screen = event.getLocationOnScreen();
                frame.setLocation(screen.x - dragOffset.x, screen.y - dragOffset.y);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                dragOffset = null;
            }
        };
        addMouseListener(dragListener);
        addMouseMotionListener(dragListener);
    }

    private JButton createButton(JFrame frame, ThemeManager.Theme theme, IconGenerator.Icon icon,
                                 String tooltip, Runnable action) {
        JButton button = new JButton();
        button.setPreferredSize(UIScale.dim(48, DesignSystem.Sizes.TITLEBAR_HEIGHT));
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText(tooltip);
        button.setBackground(theme.toolbarBackground);
        button.setIcon(IconGenerator.getIcon(icon, DesignSystem.Sizes.ICON_SIZE_SM, theme.textSecondary));

        button.addActionListener(_ -> action.run());
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                boolean close = tooltip.equals("Close");
                button.setBackground(close ? theme.errorColor : theme.sidebarHover);
                button.setIcon(IconGenerator.getIcon(icon, DesignSystem.Sizes.ICON_SIZE_SM,
                        close ? Color.WHITE : theme.textPrimary));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.setBackground(theme.toolbarBackground);
                button.setIcon(IconGenerator.getIcon(icon, DesignSystem.Sizes.ICON_SIZE_SM, theme.textSecondary));
            }
        });
        return button;
    }
}
