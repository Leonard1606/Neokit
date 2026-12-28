package de.neokit.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

public class UIFactory {

    public static final int CARD_RADIUS = 8;
    public static final int PANEL_PADDING = 32;
    private static final int FADE_DURATION = 150;

    public static int px(int base) {
        return UIScale.px(base);
    }

    public static Dimension dim(int w, int h) {
        return UIScale.dim(w, h);
    }

    public static Font font(String family, int style, int baseSize) {
        return UIScale.font(family, style, baseSize);
    }

    public static EmptyBorder border(int t, int r, int b, int l) {
        return UIScale.border(t, r, b, l);
    }

    public static Insets insets(int t, int r, int b, int l) {
        return UIScale.insets(t, r, b, l);
    }

    public static void style(JComponent c, String family, int style, int baseSize) {
        UIScale.style(c, family, style, baseSize);
    }

    public static void style(JComponent c, int baseSize) {
        UIScale.style(c, null, Font.PLAIN, baseSize);
    }

    public static JLabel label(String text, String family, int style, int baseSize) {
        JLabel lbl = new JLabel(text);
        style(lbl, family, style, baseSize);
        return lbl;
    }

    public static JLabel label(String text, String family, int baseSize) {
        return label(text, family, Font.PLAIN, baseSize);
    }

    public static void fadeBackground(JComponent comp, Color from, Color to) {
        fadeComponentColor(comp, from, to, (c, color) -> c.setBackground(color));
    }

    public static void fadeForeground(JComponent comp, Color from, Color to) {
        fadeComponentColor(comp, from, to, (c, color) -> c.setForeground(color));
    }

    @FunctionalInterface
    private interface ColorSetter {
        void set(JComponent comp, Color color);
    }

    private static void fadeComponentColor(JComponent comp, Color from, Color to, ColorSetter setter) {
        UIAnimator.fadeColor(comp, from, to, FADE_DURATION,
                (c, color) -> setter.set(c, color));
    }

    public static JButton createAccentButton(String text, ThemeManager.Theme theme, String fontName) {
        JButton btn = new JButton(text);
        style(btn, fontName, Font.BOLD, 12);
        btn.setForeground(Color.WHITE);
        btn.setBackground(theme.accentColor);
        btn.setFocusPainted(true);
        btn.setFocusable(true);
        btn.setBorder(border(8, 18, 8, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, theme.accentColor, theme.accentColorHover);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, theme.accentColorHover, theme.accentColor);
            }
        });
        return btn;
    }

    public static JButton createSecondaryButton(String text, ThemeManager.Theme theme, String fontName) {
        JButton btn = new JButton(text);
        style(btn, fontName, Font.PLAIN, 12);
        btn.setForeground(theme.foreground);
        btn.setBackground(theme.buttonBackground);
        btn.setFocusPainted(true);
        btn.setFocusable(true);
        btn.setBorder(border(8, 18, 8, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, theme.buttonBackground, theme.buttonHover);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, theme.buttonHover, theme.buttonBackground);
            }
        });
        return btn;
    }

    public static JButton createGradientButton(String text, ThemeManager.Theme theme, String fontName) {
        return createGradientButton(text, theme, fontName, Font.BOLD, 12);
    }

    public static JButton createGradientButton(String text, ThemeManager.Theme theme, String fontName,
                                               int style, int baseSize) {
        NeoKitButton btn = new NeoKitButton(text, true,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.buttonBackground, theme.accentColor,
                Color.WHITE, ThemeManager.lighten(theme.accentGradientEnd, 0.25f));
        UIFactory.style(btn, fontName, style, baseSize);
        btn.setBorder(border(8, 22, 8, 22));
        return btn;
    }

    public static JButton createGhostButton(String text, ThemeManager.Theme theme, String fontName) {
        NeoKitButton btn = new NeoKitButton(text, false,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.buttonBackground, theme.borderColor,
                theme.foreground, theme.accentColor);
        UIFactory.style(btn, fontName, Font.PLAIN, 12);
        btn.setBorder(border(8, 18, 8, 18));
        return btn;
    }

    public static JButton createSmallButton(String text, ThemeManager.Theme theme, String fontName, ActionListener listener) {
        JButton btn = new JButton(text);
        style(btn, fontName, Font.PLAIN, 11);
        btn.setForeground(theme.buttonForeground);
        btn.setBackground(theme.buttonBackground);
        btn.setFocusPainted(true);
        btn.setFocusable(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.borderColor),
                border(5, 12, 5, 12)
        ));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (listener != null) btn.addActionListener(listener);
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, theme.buttonBackground, theme.buttonHover);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, theme.buttonHover, theme.buttonBackground);
            }
        });
        return btn;
    }

    public static void addButtonFade(JButton btn, Color normalColor, Color hoverColor) {
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, normalColor, hoverColor);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, hoverColor, normalColor);
            }
        });
    }

    public static JPanel createCard(int radius) {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
                g2.dispose();
            }
            @Override
            protected void paintBorder(Graphics g) {}
        };
    }

    public static JPanel createCardWithBorder(ThemeManager.Theme theme, boolean selected) {
        JPanel card = createCard(CARD_RADIUS);
        card.setBackground(selected ? theme.panelBackgroundAlt : theme.cardBackground);
        card.setBorder(selected
                ? BorderFactory.createCompoundBorder(
                    new GlowRoundedBorder(theme.accentColor, 2, CARD_RADIUS, 70),
                    border(12, 14, 12, 14))
                : BorderFactory.createCompoundBorder(
                    new RoundedBorder(theme.cardBorder, 1, CARD_RADIUS),
                    border(12, 14, 12, 14)));
        return card;
    }

    public static void addCardHover(JPanel card, ThemeManager.Theme theme,
                                     Color normalBg, Color hoverBg,
                                     Color normalBorder, Color hoverBorder, int radius) {
        java.util.List<JLabel> labels = new java.util.ArrayList<>();
        findLabels(card, labels);
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                fadeBackground(card, normalBg, hoverBg);
                card.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedBorder(hoverBorder, 1, radius),
                        cardBorderPadding(card)));
                for (JLabel lbl : labels) {
                    Object hint = lbl.getClientProperty("hoverFg");
                    if (hint instanceof Color) {
                        fadeForeground(lbl, lbl.getForeground(), (Color) hint);
                    }
                }
            }
            @Override
            public void mouseExited(MouseEvent e) {
                fadeBackground(card, hoverBg, normalBg);
                card.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedBorder(normalBorder, 1, radius),
                        cardBorderPadding(card)));
                for (JLabel lbl : labels) {
                    Object hint = lbl.getClientProperty("normalFg");
                    if (hint instanceof Color) {
                        fadeForeground(lbl, lbl.getForeground(), (Color) hint);
                    }
                }
            }
        });
    }

    private static void findLabels(Container container, java.util.List<JLabel> result) {
        for (Component c : container.getComponents()) {
            if (c instanceof JLabel) result.add((JLabel) c);
            if (c instanceof Container) findLabels((Container) c, result);
        }
    }

    public static void addCardFade(JPanel card, Color normalBg, Color hoverBg) {
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(card, normalBg, hoverBg);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(card, hoverBg, normalBg);
            }
        });
    }

    public static void slideTransition(JLayeredPane layeredPane, JPanel cardContainer, CardLayout layout,
                                        String nextCard, int direction) {
        int w = layeredPane.getWidth();
        int h = layeredPane.getHeight();
        if (w <= 0 || h <= 0) {
            layout.show(cardContainer, nextCard);
            return;
        }

        BufferedImage snapshot = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = snapshot.createGraphics();
        layeredPane.paint(sg);
        sg.dispose();

        JPanel overlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.drawImage(snapshot, 0, 0, null);
            }
        };
        overlay.setBounds(0, 0, w, h);
        overlay.setOpaque(false);

        layeredPane.add(overlay, JLayeredPane.PALETTE_LAYER);
        layeredPane.repaint();

        layout.show(cardContainer, nextCard);

        int dir = direction < 0 ? -1 : 1;
        int targetX = dir * w;
        int frames = 24;
        int stepMs = 280 / frames;

        javax.swing.Timer timer = new javax.swing.Timer(stepMs, null);
        timer.setCoalesce(false);
        int[] step = {0};

        timer.addActionListener(e -> {
            step[0]++;
            float t = (float) step[0] / frames;
            t = t * t * (3 - 2 * t);
            overlay.setLocation((int) (targetX * t), 0);
            if (step[0] >= frames) {
                timer.stop();
                layeredPane.remove(overlay);
                layeredPane.repaint();
            }
        });
        timer.start();
    }

    private static EmptyBorder cardBorderPadding(JPanel card) {
        if (card.getBorder() instanceof javax.swing.border.CompoundBorder cb && cb.getInsideBorder() instanceof EmptyBorder eb) {
            return eb;
        }
        return UIScale.border(12, 14, 12, 14);
    }

    public static JFileChooser createThemedFileChooser(ThemeManager.Theme theme) {
        JFileChooser fc = new JFileChooser();
        fc.setBackground(theme.panelBackground);
        fc.setForeground(theme.foreground);
        return fc;
    }

    public static class GradientBar extends JPanel {
        private final Color start;
        private final Color end;
        private final boolean vertical;

        public GradientBar(Color start, Color end, boolean vertical) {
            this.start = start;
            this.end = end;
            this.vertical = vertical;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (vertical) {
                g2.setPaint(new GradientPaint(0, 0, start, 0, getHeight(), end));
            } else {
                g2.setPaint(new GradientPaint(0, 0, start, getWidth(), 0, end));
            }
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }

        @Override
        public boolean isOpaque() { return false; }
    }

    public static class GlowRoundedBorder extends javax.swing.border.AbstractBorder {
        private final Color color;
        private final int thickness;
        private final int radius;
        private final int glowStrength;

        public GlowRoundedBorder(Color color, int thickness, int radius) {
            this(color, thickness, radius, 60);
        }

        public GlowRoundedBorder(Color color, int thickness, int radius, int glowStrength) {
            this.color = color;
            this.thickness = thickness;
            this.radius = radius;
            this.glowStrength = Math.max(0, Math.min(255, glowStrength));
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int i = 8; i >= 1; i--) {
                g2.setColor(ThemeManager.withAlpha(color, Math.round(glowStrength * (9 - i) / 8f)));
                g2.setStroke(new BasicStroke(i));
                float off = i / 2f;
                g2.draw(new RoundRectangle2D.Double(x + off, y + off,
                        width - i, height - i, radius + i, radius + i));
            }
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            int offset = thickness / 2;
            g2.draw(new RoundRectangle2D.Double(
                    x + offset, y + offset,
                    width - thickness, height - thickness,
                    radius, radius));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            int pad = thickness + 4;
            return new Insets(pad, pad, pad, pad);
        }

        @Override
        public boolean isBorderOpaque() { return false; }
    }

    public static class RoundedBorder extends javax.swing.border.AbstractBorder {
        private final Color color;
        private final int thickness;
        private final int radius;

        public RoundedBorder(Color color, int thickness, int radius) {
            this.color = color;
            this.thickness = thickness;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            int offset = thickness / 2;
            g2.draw(new RoundRectangle2D.Double(
                    x + offset, y + offset,
                    width - thickness, height - thickness,
                    radius, radius));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            int pad = thickness + 2;
            return new Insets(pad, pad, pad, pad);
        }

        @Override
        public boolean isBorderOpaque() { return false; }
    }
}
