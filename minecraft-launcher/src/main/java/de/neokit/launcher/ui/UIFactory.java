package de.neokit.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Modern UI Factory for OneClient-style components
 * All components follow the DesignSystem specifications
 */
public class UIFactory {

    // Default card radius
    public static final int CARD_RADIUS = DesignSystem.Radii.CARD_RADIUS;
    public static final int PANEL_PADDING = DesignSystem.Spacing.PANEL_PADDING;
    private static final int FADE_DURATION = DesignSystem.Animations.FADE_IN;

    // ========================================================================
    // SCALE HELPERS
    // ========================================================================

    public static int px(int base) {
        return DesignSystem.px(base);
    }

    public static Dimension dim(int w, int h) {
        return new Dimension(px(w), px(h));
    }

    public static Font font(String family, int style, int baseSize) {
        return DesignSystem.Typography.font(family, style, baseSize);
    }

    public static EmptyBorder border(int t, int r, int b, int l) {
        return DesignSystem.border(t, r, b, l);
    }

    public static Insets insets(int t, int r, int b, int l) {
        return DesignSystem.insets(t, r, b, l);
    }

    // ========================================================================
    // STYLE HELPERS
    // ========================================================================

    public static void style(JComponent c, String family, int style, int baseSize) {
        UIScale.style(c, family, style, baseSize);
    }

    public static void style(JComponent c, int baseSize) {
        style(c, null, Font.PLAIN, baseSize);
    }

    public static JLabel label(String text, String family, int style, int baseSize) {
        JLabel lbl = new JLabel(text);
        style(lbl, family, style, baseSize);
        return lbl;
    }

    public static JLabel label(String text, String family, int baseSize) {
        return label(text, family, Font.PLAIN, baseSize);
    }

    public static JLabel label(String text, int baseSize) {
        return label(text, DesignSystem.getSystemFontName(), Font.PLAIN, baseSize);
    }

    // ========================================================================
    // ANIMATION HELPERS
    // ========================================================================

    public static void fadeBackground(JComponent comp, Color from, Color to) {
        fadeComponentColor(comp, from, to, (c, color) -> c.setBackground(color));
    }

    public static void fadeForeground(JComponent comp, Color from, Color to) {
        fadeComponentColor(comp, from, to, (c, color) -> c.setForeground(color));
    }

    public static void fadeBorderColor(JComponent comp, Color from, Color to) {
        // For components with RoundedBorder
        fadeComponentColor(comp, from, to, (c, color) -> {
            if (c.getBorder() instanceof RoundedBorder) {
                RoundedBorder border = (RoundedBorder) c.getBorder();
                c.setBorder(new RoundedBorder(color, border.getThickness(), border.getRadius()));
            }
        });
    }

    @FunctionalInterface
    private interface ColorSetter {
        void set(JComponent comp, Color color);
    }

    private static void fadeComponentColor(JComponent comp, Color from, Color to, ColorSetter setter) {
        UIAnimator.fadeColor(comp, from, to, FADE_DURATION,
                (c, color) -> setter.set(c, color));
    }

    // ========================================================================
    // BUTTON FACTORY METHODS
    // ========================================================================

    /**
     * Creates a primary accent button with gradient background
     */
    public static JButton createPrimaryButton(String text, ThemeManager.Theme theme, String fontName) {
        NeoKitButton btn = new NeoKitButton(text, true,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.accentColor, theme.accentColor,
                Color.WHITE, ThemeManager.lighten(theme.accentGradientEnd, 0.25f));
        btn.setCornerRadius(DesignSystem.Radii.BUTTON_RADIUS);
        btn.setBorder(UIFactory.border(0, 0, 0, 0));
        btn.setFont(DesignSystem.Typography.fontBold(DesignSystem.Typography.SIZE_MD));
        return btn;
    }

    /**
     * Creates a secondary button with dark background
     */
    public static JButton createSecondaryButton(String text, ThemeManager.Theme theme, String fontName) {
        NeoKitButton btn = new NeoKitButton(text, false,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.buttonBackground, theme.borderColor,
                theme.buttonForeground, theme.accentColor);
        btn.setCornerRadius(DesignSystem.Radii.BUTTON_RADIUS);
        btn.setBorder(new RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.BUTTON_RADIUS));
        btn.setFont(DesignSystem.Typography.font(DesignSystem.getSystemFontName(), Font.PLAIN, DesignSystem.Typography.SIZE_MD));
        btn.setBackground(theme.buttonBackground);
        btn.setFocusPainted(false);
        return btn;
    }

    /**
     * Creates a ghost button (transparent with border)
     */
    public static JButton createGhostButton(String text, ThemeManager.Theme theme, String fontName) {
        NeoKitButton btn = new NeoKitButton(text, false,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.panelBackground, theme.borderColor,
                theme.foreground, theme.accentColor);
        btn.setCornerRadius(DesignSystem.Radii.BUTTON_RADIUS);
        btn.setBorder(new RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.BUTTON_RADIUS));
        btn.setBackground(theme.panelBackground);
        btn.setFont(DesignSystem.Typography.font(DesignSystem.getSystemFontName(), Font.PLAIN, DesignSystem.Typography.SIZE_MD));
        return btn;
    }

    /**
     * Creates a danger button (red)
     */
    public static JButton createDangerButton(String text, ThemeManager.Theme theme, String fontName) {
        NeoKitButton btn = new NeoKitButton(text, true,
                theme.errorColor, theme.errorColor.darker(),
                theme.errorColor, theme.errorColor,
                Color.WHITE, ThemeManager.lighten(theme.errorColor, 0.2f));
        btn.setCornerRadius(DesignSystem.Radii.BUTTON_RADIUS);
        btn.setBorder(new RoundedBorder(theme.errorColor, 0, DesignSystem.Radii.BUTTON_RADIUS));
        btn.setFont(DesignSystem.Typography.fontBold(DesignSystem.Typography.SIZE_MD));
        return btn;
    }

    /**
     * Creates a small icon button
     */
    public static JButton createIconButton(Icon icon, ThemeManager.Theme theme, String fontName, int size) {
        JButton btn = new JButton();
        btn.setIcon(icon);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, theme.panelBackground, theme.buttonHover);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, theme.buttonHover, theme.panelBackground);
            }
        });
        
        return btn;
    }

    // ========================================================================
    // LEGACY BUTTON METHODS (for backward compatibility)
    // ========================================================================

    public static JButton createAccentButton(String text, ThemeManager.Theme theme, String fontName) {
        return createPrimaryButton(text, theme, fontName);
    }

    public static JButton createGradientButton(String text, ThemeManager.Theme theme, String fontName) {
        return createPrimaryButton(text, theme, fontName);
    }

    public static JButton createGradientButton(String text, ThemeManager.Theme theme, String fontName,
                                               int style, int baseSize) {
        NeoKitButton btn = new NeoKitButton(text, true,
                theme.accentGradientStart, theme.accentGradientEnd,
                theme.buttonBackground, theme.accentColor,
                Color.WHITE, ThemeManager.lighten(theme.accentGradientEnd, 0.25f));
        btn.setCornerRadius(DesignSystem.Radii.BUTTON_RADIUS);
        btn.setBorder(UIFactory.border(8, 22, 8, 22));
        btn.setFont(DesignSystem.Typography.font(fontName, style, baseSize));
        return btn;
    }

    public static JButton createSmallButton(String text, ThemeManager.Theme theme, String fontName, java.awt.event.ActionListener listener) {
        JButton btn = new JButton(text);
        style(btn, fontName, Font.PLAIN, DesignSystem.Typography.SIZE_SM);
        btn.setForeground(theme.buttonForeground);
        btn.setBackground(theme.buttonBackground);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setFocusPainted(false);
        btn.setFocusable(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.BUTTON_RADIUS - 2),
                UIScale.border(6, 12, 6, 12)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(0, 0, 0, 0));
        if (listener != null) btn.addActionListener(listener);
        
        Color normal = theme.buttonBackground;
        Color hover = theme.buttonHover;
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                fadeBackground(btn, btn.getBackground(), hover);
            }
            @Override public void mouseExited(MouseEvent e) {
                fadeBackground(btn, btn.getBackground(), normal);
            }
        });
        return btn;
    }

    // ========================================================================
    // INPUT FIELD FACTORY
    // ========================================================================

    public static JTextField createTextField(ThemeManager.Theme theme, String fontName, int size) {
        JTextField field = new JTextField();
        style(field, fontName, Font.PLAIN, size);
        field.setBackground(DesignSystem.Colors.INPUT_BG);
        field.setForeground(DesignSystem.Colors.INPUT_TEXT);
        field.setCaretColor(DesignSystem.Colors.INPUT_TEXT);
        field.setBorder(new RoundedBorder(DesignSystem.Colors.BORDER_PRIMARY, 1, DesignSystem.Radii.INPUT_RADIUS));
        field.setSelectionColor(theme.selectionBackground);
        field.setSelectedTextColor(theme.selectionForeground);
        return field;
    }

    public static JTextField createSearchField(ThemeManager.Theme theme, String fontName, String placeholder) {
        JTextField field = createTextField(theme, fontName, DesignSystem.Typography.SIZE_MD);
        field.putClientProperty("JTextField.placeholderText", placeholder);
        return field;
    }

    // ========================================================================
    // COMBOBOX/DROPDOWN FACTORY
    // ========================================================================

    /**
     * Style an existing JComboBox with modern dark theme
     */
    public static void styleComboBox(JComboBox<?> combo, ThemeManager.Theme theme, String fontName) {
        style(combo, fontName, Font.PLAIN, DesignSystem.Typography.SIZE_MD);
        combo.setBackground(DesignSystem.Colors.INPUT_BG);
        combo.setForeground(DesignSystem.Colors.INPUT_TEXT);
        combo.setBorder(new RoundedBorder(DesignSystem.Colors.BORDER_PRIMARY, 1, DesignSystem.Radii.INPUT_RADIUS));
        combo.setFocusable(false);
        
        // Set modern UI
        combo.setUI(new ModernComboBoxUI(theme));
        
        // Custom renderer for modern look
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? theme.selectionBackground : DesignSystem.Colors.INPUT_BG);
                setForeground(isSelected ? theme.selectionForeground : DesignSystem.Colors.INPUT_TEXT);
                setBorder(null);
                return this;
            }
        });
    }

    public static JComboBox<String> createComboBox(ThemeManager.Theme theme, String fontName, String[] items) {
        JComboBox<String> combo = new JComboBox<>(items);
        styleComboBox(combo, theme, fontName);
        return combo;
    }
    
    /**
     * Modern ComboBox UI that styles the dropdown popup
     */
    public static class ModernComboBoxUI extends BasicComboBoxUI {
        private final ThemeManager.Theme theme;
        
        public ModernComboBoxUI(ThemeManager.Theme theme) {
            this.theme = theme;
        }
        
        @Override
        protected javax.swing.plaf.basic.ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override
                protected void configurePopup() {
                    super.configurePopup();
                    setOpaque(true);
                    setBackground(DesignSystem.Colors.INPUT_BG);
                    setBorder(new RoundedBorder(DesignSystem.Colors.BORDER_PRIMARY, 1, DesignSystem.Radii.INPUT_RADIUS));
                }
            };
            popup.setOpaque(true);
            popup.setBackground(DesignSystem.Colors.INPUT_BG);
            popup.getList().setBackground(DesignSystem.Colors.INPUT_BG);
            popup.getList().setForeground(DesignSystem.Colors.INPUT_TEXT);
            popup.getList().setSelectionBackground(theme.selectionBackground);
            popup.getList().setSelectionForeground(theme.selectionForeground);
            popup.getList().setFixedCellHeight(UIScale.px(28));
            for (Component c : popup.getComponents()) {
                if (c instanceof JScrollPane sp) {
                    sp.setOpaque(true);
                    sp.getViewport().setOpaque(true);
                    sp.setBackground(DesignSystem.Colors.INPUT_BG);
                    sp.getViewport().setBackground(DesignSystem.Colors.INPUT_BG);
                    sp.setBorder(BorderFactory.createEmptyBorder());
                }
            }
            return popup;
        }
        
        @Override
        protected JButton createArrowButton() {
            JButton button = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    int size = Math.max(4, Math.min(w, h) / 5);
                    int cx = w / 2;
                    int cy = h / 2;
                    g2.setColor(DesignSystem.Colors.TEXT_SECONDARY);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - size, cy - (size / 2), cx, cy + (size / 2));
                    g2.drawLine(cx, cy + (size / 2), cx + size, cy - (size / 2));
                    g2.dispose();
                }
            };
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorder(BorderFactory.createEmptyBorder());
            button.setFocusPainted(false);
            button.setFocusable(false);
            return button;
        }
        
        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            comboBox.setBackground(DesignSystem.Colors.INPUT_BG);
            comboBox.setForeground(DesignSystem.Colors.INPUT_TEXT);
            comboBox.setOpaque(true);
        }
    }

    // ========================================================================
    // TOGGLE SWITCH FACTORY
    // ========================================================================

    public static JToggleButton createToggleSwitch(ThemeManager.Theme theme, String fontName, boolean initialValue) {
        return new ModernToggleSwitch(theme, fontName, initialValue);
    }

    /**
     * Modern toggle switch component with animation
     */
    public static class ModernToggleSwitch extends JToggleButton {
        private final ThemeManager.Theme theme;
        private final String fontName;
        private float thumbPosition;
        private float targetPosition;
        private javax.swing.Timer animTimer;

        public ModernToggleSwitch(ThemeManager.Theme theme, String fontName, boolean initialValue) {
            super("", initialValue);
            this.theme = theme;
            this.fontName = fontName;
            this.thumbPosition = initialValue ? 1f : 0f;
            this.targetPosition = initialValue ? 1f : 0f;
            
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(UIFactory.dim(48, 24));
            setMinimumSize(UIFactory.dim(40, 20));
            
            addActionListener(e -> {
                targetPosition = isSelected() ? 1f : 0f;
                startAnimation();
            });
        }

        private void startAnimation() {
            if (animTimer != null && animTimer.isRunning()) return;
            animTimer = new javax.swing.Timer(16, e -> {
                float diff = targetPosition - thumbPosition;
                thumbPosition += diff * 0.3f;
                if (Math.abs(diff) < 0.01f) {
                    thumbPosition = targetPosition;
                    animTimer.stop();
                }
                repaint();
            });
            animTimer.setCoalesce(false);
            animTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int w = getWidth();
            int h = getHeight();
            int trackHeight = DesignSystem.px(14);
            int trackY = (h - trackHeight) / 2;
            int trackWidth = w - DesignSystem.px(4);
            int trackX = DesignSystem.px(2);
            
            // Track
            g2.setColor(isEnabled() ? 
                (isSelected() ? theme.accentColor : DesignSystem.Colors.BORDER_PRIMARY) : 
                DesignSystem.Colors.BORDER_PRIMARY.darker());
            g2.fillRoundRect(trackX, trackY, trackWidth, trackHeight, trackHeight, trackHeight);
            
            // Thumb
            int thumbSize = trackHeight - DesignSystem.px(2);
            int thumbX = trackX + (int) ((trackWidth - thumbSize) * thumbPosition);
            int thumbY = trackY + DesignSystem.px(1);
            
            g2.setColor(isEnabled() ? Color.WHITE : DesignSystem.Colors.TEXT_DISABLED);
            g2.fillOval(thumbX, thumbY, thumbSize, thumbSize);
            
            g2.dispose();
        }
    }

    // ========================================================================
    // SLIDER FACTORY
    // ========================================================================

    public static JSlider createModernSlider(ThemeManager.Theme theme, int min, int max, int value) {
        JSlider slider = new JSlider(JSlider.HORIZONTAL, min, max, value);
        slider.setOpaque(false);
        
        // Custom UI
        slider.setUI(new ModernSliderUI(slider, theme));
        
        return slider;
    }

    /**
     * Modern slider UI with accent track
     */
    private static class ModernSliderUI extends javax.swing.plaf.basic.BasicSliderUI {
        private final ThemeManager.Theme theme;
        
        public ModernSliderUI(JSlider slider, ThemeManager.Theme theme) {
            super(slider);
            this.theme = theme;
        }
        
        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int trackLeft = trackRect.x;
            int trackRight = trackRect.x + trackRect.width;
            int trackTop = trackRect.y + trackRect.height / 2 - DesignSystem.px(2);
            int trackHeight = DesignSystem.px(4);
            
            // Background track
            g2.setColor(theme.sliderTrack);
            g2.fillRoundRect(trackLeft, trackTop, trackRect.width, trackHeight, trackHeight, trackHeight);
            
            // Filled track (from start to thumb)
            int fillRight = thumbRect.x + thumbRect.width / 2;
            g2.setColor(theme.accentColor);
            g2.fillRoundRect(trackLeft, trackTop, fillRight - trackLeft, trackHeight, trackHeight, trackHeight);
            
            g2.dispose();
        }
        
        @Override
        public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int size = DesignSystem.px(16);
            int x = thumbRect.x - (size - thumbRect.width) / 2;
            int y = thumbRect.y - (size - thumbRect.height) / 2;
            
            // Thumb circle
            g2.setColor(Color.WHITE);
            g2.fillOval(x, y, size, size);
            
            // Border
            g2.setColor(theme.accentColor);
            g2.setStroke(new BasicStroke(2));
            g2.drawOval(x, y, size, size);
            
            g2.dispose();
        }
        
        @Override
        protected Dimension getThumbSize() {
            return new Dimension(DesignSystem.px(16), DesignSystem.px(16));
        }
        
        @Override
        protected Color getFocusColor() {
            return theme.accentColor;
        }
    }

    // ========================================================================
    // CARD COMPONENTS
    // ========================================================================

    public static JPanel createCard(ThemeManager.Theme theme, boolean selected) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 
                    DesignSystem.Radii.CARD_RADIUS, DesignSystem.Radii.CARD_RADIUS));
                g2.dispose();
            }
            
            @Override
            protected void paintBorder(Graphics g) {}
        };
        
        if (selected) {
            card.setBackground(ThemeManager.lighten(theme.cardBackground, 0.08f));
            card.setBorder(BorderFactory.createCompoundBorder(
                    new GlowRoundedBorder(theme.accentColor, 2, CARD_RADIUS, 80),
                    border(DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING, 
                          DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING)));
        } else {
            card.setBackground(theme.cardBackground);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(theme.cardBorder, 1, CARD_RADIUS),
                    border(DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING, 
                          DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING)));
        }
        
        return card;
    }

    public static JPanel createCardWithBorder(ThemeManager.Theme theme, boolean selected) {
        return createCard(theme, selected);
    }

    // ========================================================================
    // BORDER CLASSES
    // ========================================================================

    /**
     * Rounded border with custom color and radius
     */
    public static class RoundedBorder extends javax.swing.border.AbstractBorder {
        private final Color color;
        private final int thickness;
        private final int radius;

        public RoundedBorder(Color color, int thickness, int radius) {
            this.color = color;
            this.thickness = thickness;
            this.radius = radius;
        }

        public int getThickness() { return thickness; }
        public int getRadius() { return radius; }
        public Color getColor() { return color; }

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

    /**
     * Glow effect border for selected/active states
     */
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
            
            // Glow effect
            for (int i = 8; i >= 1; i--) {
                g2.setColor(ThemeManager.withAlpha(color, Math.round(glowStrength * (9 - i) / 8f)));
                g2.setStroke(new BasicStroke(i));
                float off = i / 2f;
                g2.draw(new RoundRectangle2D.Double(x + off, y + off,
                        width - i, height - i, radius + i, radius + i));
            }
            
            // Main border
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

    /**
     * Gradient bar for accent elements
     */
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

    // ========================================================================
    // HOVER & ANIMATION HELPERS
    // ========================================================================

    /**
     * Add button fade effect (legacy compatibility)
     */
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

    public static void addCardHover(JPanel card, ThemeManager.Theme theme,
                                     Color normalBg, Color hoverBg,
                                     Color normalBorder, Color hoverBorder, int radius) {
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                fadeBackground(card, normalBg, hoverBg);
                card.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedBorder(hoverBorder, 1, radius),
                        border(DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING, 
                              DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING)));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                fadeBackground(card, hoverBg, normalBg);
                card.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedBorder(normalBorder, 1, radius),
                        border(DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING, 
                              DesignSystem.Spacing.CARD_PADDING, DesignSystem.Spacing.CARD_PADDING)));
            }
        });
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

    // ========================================================================
    // TRANSITION HELPERS
    // ========================================================================

    /**
     * Slide transition between cards with animation
     */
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
            t = t * t * (3 - 2 * t);  // Smooth step easing
            overlay.setLocation((int) (targetX * t), 0);
            if (step[0] >= frames) {
                timer.stop();
                layeredPane.remove(overlay);
                layeredPane.repaint();
            }
        });
        timer.start();
    }

    // ========================================================================
    // FILE CHOOSER
    // ========================================================================

    public static JFileChooser createThemedFileChooser(ThemeManager.Theme theme) {
        JFileChooser fc = new JFileChooser();
        fc.setBackground(theme.panelBackground);
        fc.setForeground(theme.foreground);
        return fc;
    }

    // ========================================================================
    // GLASS PANEL
    // ========================================================================

    /**
     * Creates a glassmorphism panel with semi-transparent background
     */
    public static JPanel createGlassPanel(ThemeManager.Theme theme, Color baseColor) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setBackground(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 220));
        return panel;
    }

    // ========================================================================
    // SCROLLBAR STYLING
    // ========================================================================

    /**
     * Style a JScrollPane with modern dark scrollbar
     */
    public static void styleScrollPane(JScrollPane scrollPane, ThemeManager.Theme theme) {
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(theme.background);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        JScrollBar vScrollBar = scrollPane.getVerticalScrollBar();
        styleScrollBar(vScrollBar, theme);
        vScrollBar.setUnitIncrement(16);
    }
    
    /**
     * Style a JScrollBar with modern dark theme
     */
    public static void styleScrollBar(JScrollBar scrollBar, ThemeManager.Theme theme) {
        scrollBar.setUI(new ModernScrollBarUI(theme));
        scrollBar.setBackground(theme.background);
        scrollBar.setUnitIncrement(16);
    }
    
    /**
     * Modern scrollbar UI for dark theme
     */
    public static class ModernScrollBarUI extends BasicScrollBarUI {
        private final ThemeManager.Theme theme;
        private final Color trackColor = DesignSystem.Colors.BG_TERTIARY;
        private final Color thumbColor = DesignSystem.Colors.BORDER_PRIMARY;
        private final Color thumbRolloverColor = DesignSystem.Colors.ACCENT_PRIMARY;
        
        public ModernScrollBarUI(ThemeManager.Theme theme) {
            this.theme = theme;
        }
        
        @Override
        protected void configureScrollBarColors() {
            // Use local paint colors
        }
        
        @Override
        public Dimension getPreferredSize(JComponent c) {
            int thickness = UIScale.px(8);
            if (scrollbar != null && scrollbar.getOrientation() == Adjustable.HORIZONTAL) {
                return new Dimension(super.getPreferredSize(c).width, thickness);
            }
            return new Dimension(thickness, super.getPreferredSize(c).height);
        }
        
        @Override
        protected Dimension getMinimumThumbSize() {
            int size = UIScale.px(24);
            if (scrollbar != null && scrollbar.getOrientation() == Adjustable.HORIZONTAL) {
                return new Dimension(size, UIScale.px(6));
            }
            return new Dimension(UIScale.px(6), size);
        }
        
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createZeroButton();
        }
        
        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createZeroButton();
        }
        
        private JButton createZeroButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            button.setVisible(false);
            return button;
        }
        
        @Override
        public void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int inset = UIScale.px(2);
            int arc = UIScale.px(6);
            g2.setColor(trackColor);
            g2.fillRoundRect(trackBounds.x + inset, trackBounds.y + inset,
                    Math.max(0, trackBounds.width - inset * 2),
                    Math.max(0, trackBounds.height - inset * 2), arc, arc);
            g2.dispose();
        }
        
        @Override
        public void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int inset = UIScale.px(2);
            int arc = UIScale.px(6);
            Color thumbPaintColor = isThumbRollover() ? thumbRolloverColor : thumbColor;
            g2.setColor(thumbPaintColor);
            g2.fillRoundRect(thumbBounds.x + inset, thumbBounds.y + inset,
                    Math.max(0, thumbBounds.width - inset * 2),
                    Math.max(0, thumbBounds.height - inset * 2), arc, arc);
            g2.dispose();
        }
    }
}
