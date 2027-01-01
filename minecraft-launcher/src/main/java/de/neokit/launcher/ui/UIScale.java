package de.neokit.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

public final class UIScale {

    private static final double DESIGN_WIDTH = 1200.0;
    private static final double MIN_SCALE = 0.72;
    private static final double MAX_SCALE = 1.6;

    private static final String KEY_SIZE = "neokit.baseFontSize";
    private static final String KEY_STYLE = "neokit.baseFontStyle";
    private static final String KEY_FAMILY = "neokit.baseFontFamily";
    private static final String KEY_MAX_H = "neokit.baseMaxHeight";
    private static final String KEY_ICON = "neokit.icon";
    private static final String KEY_ICON_SIZE = "neokit.iconSize";
    private static final String KEY_ICON_COLOR = "neokit.iconColor";

    private static double dpiScale = 1.0;
    private static double windowScale = 1.0;
    private static double lastRescaleScale = 1.0;
    private static final List<Runnable> LISTENERS = new ArrayList<>();

    private UIScale() {}

    static {
        recomputeDpiScale();
        lastRescaleScale = getScaleFactor();
    }

    private static void recomputeDpiScale() {
        try {
            String prop = System.getProperty("sun.java2d.uiScale");
            if (prop != null) {
                try {
                    double v = Double.parseDouble(prop);
                    if (v > 0.5 && v < 4.0) {
                        dpiScale = v;
                        return;
                    }
                } catch (NumberFormatException ignored) {}
            }
            if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("linux")) {
                double transformScale = GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDefaultConfiguration().getDefaultTransform().getScaleX();
                if (transformScale > 0.5 && transformScale < 4.0) {
                    dpiScale = transformScale;
                    return;
                }
            }
            int res = Toolkit.getDefaultToolkit().getScreenResolution();
            dpiScale = Math.max(1.0, res / 96.0);
        } catch (Exception e) {
            dpiScale = 1.0;
        }
    }

    public static double getScaleFactor() {
        return dpiScale * windowScale;
    }

    public static double getWindowScale() {
        return windowScale;
    }

    public static double getDpiScale() {
        return dpiScale;
    }

    public static void updateScale(int windowWidth) {
        double designPx = DESIGN_WIDTH * dpiScale;
        double raw = windowWidth > 0 ? windowWidth / designPx : 1.0;
        raw = Math.clamp(raw, MIN_SCALE, MAX_SCALE);
        if (Math.abs(raw - windowScale) < 0.001) return;
        windowScale = raw;
        for (Runnable r : LISTENERS) {
            try { r.run(); } catch (Exception ignored) {}
        }
    }

    public static void addListener(Runnable r) {
        if (r != null) LISTENERS.add(r);
    }

    public static int px(int base) {
        return Math.max(1, (int) Math.round(base * getScaleFactor()));
    }

    public static int px(double base) {
        return Math.max(1, (int) Math.round(base * getScaleFactor()));
    }

    public static float fpx(int base) {
        return (float) (base * getScaleFactor());
    }

    public static Dimension dim(int w, int h) {
        return new Dimension(px(w), px(h));
    }

    public static Dimension dimMax(int h) {
        return new Dimension(Integer.MAX_VALUE, px(h));
    }

    public static Insets insets(int t, int r, int b, int l) {
        return new Insets(px(t), px(r), px(b), px(l));
    }

    public static EmptyBorder border(int t, int r, int b, int l) {
        return new ScaledBorder(t, r, b, l);
    }

    public static class ScaledBorder extends EmptyBorder {
        private final int bt, br, bb, bl;

        public ScaledBorder(int t, int r, int b, int l) {
            super(px(t), px(r), px(b), px(l));
            this.bt = t;
            this.br = r;
            this.bb = b;
            this.bl = l;
        }

        void rescale() {
            top = px(bt);
            right = px(br);
            bottom = px(bb);
            left = px(bl);
        }
    }

    private static void rescaleBorder(javax.swing.border.Border border) {
        if (border instanceof ScaledBorder sb) {
            sb.rescale();
        } else if (border instanceof javax.swing.border.CompoundBorder cb) {
            rescaleBorder(cb.getInsideBorder());
            rescaleBorder(cb.getOutsideBorder());
        } else if (border instanceof javax.swing.border.TitledBorder tb && tb.getBorder() != null) {
            rescaleBorder(tb.getBorder());
        }
    }

    public static Font font(String family, int style, int baseSize) {
        String fam = family != null && !family.isEmpty() ? family : DesignSystem.getSystemFontName();
        return new Font(fam, style, px(baseSize));
    }

    public static Font monoFont(int style, int baseSize) {
        return new Font("Consolas", style, px(baseSize));
    }

    public static void style(JComponent c, String family, int style, int baseSize) {
        if (c == null) return;
        c.putClientProperty(KEY_SIZE, baseSize);
        c.putClientProperty(KEY_STYLE, style);
        c.putClientProperty(KEY_FAMILY, family);
        c.setFont(font(family, style, baseSize));
    }

    public static void setScaledMaxHeight(JComponent c, int baseHeight) {
        if (c == null) return;
        c.putClientProperty(KEY_MAX_H, baseHeight);
        c.setMaximumSize(dimMax(baseHeight));
    }

    public static void setScaledIcon(JLabel label, IconGenerator.Icon icon, int baseSize, Color color) {
        if (label == null || icon == null) return;
        label.putClientProperty(KEY_ICON, icon);
        label.putClientProperty(KEY_ICON_SIZE, baseSize);
        label.putClientProperty(KEY_ICON_COLOR, color);
        label.setIcon(IconGenerator.getIcon(icon, px(baseSize), color));
    }

    public static void rescaleTree(Component root) {
        rescaleTree(root, false);
    }

    public static void rescaleTree(Component root, @SuppressWarnings("unused") boolean includeLayout) {
        // includeLayout is kept for API compatibility; layout is handled by callers after rescaling.
        double previousScale = lastRescaleScale > 0 ? lastRescaleScale : getScaleFactor();
        rescaleTreeImpl(root, previousScale);
        lastRescaleScale = getScaleFactor();
    }

    private static void rescaleTreeImpl(Component root, double previousScale) {
        if (root instanceof JComponent jc) {
            Object sizeProp = jc.getClientProperty(KEY_SIZE);
            if (sizeProp instanceof Integer baseSize) {
                int style = jc.getClientProperty(KEY_STYLE) instanceof Integer s ? s : Font.PLAIN;
                String fam = jc.getClientProperty(KEY_FAMILY) instanceof String f ? f : null;
                jc.setFont(font(fam, style, baseSize));
            } else if (jc.getFont() != null && previousScale > 0) {
                Font f = jc.getFont();
                int baseSize = Math.max(1, (int) Math.round(f.getSize2D() / previousScale));
                style(jc, f.getFamily(), f.getStyle(), baseSize);
            }
            rescaleBorder(jc.getBorder());
            Object maxH = jc.getClientProperty(KEY_MAX_H);
            if (maxH instanceof Integer mi) {
                jc.setMaximumSize(dimMax(mi));
            }
            Object icon = jc.getClientProperty(KEY_ICON);
            if (icon instanceof IconGenerator.Icon ico) {
                int iconSize = jc.getClientProperty(KEY_ICON_SIZE) instanceof Integer is ? is : 14;
                Color iconColor = jc.getClientProperty(KEY_ICON_COLOR) instanceof Color c ? c : Color.WHITE;
                if (jc instanceof JLabel lbl) {
                    lbl.setIcon(IconGenerator.getIcon(ico, px(iconSize), iconColor));
                }
            }
        }
        if (root instanceof Container c) {
            for (Component child : c.getComponents()) {
                rescaleTreeImpl(child, previousScale);
            }
        }
    }

    public static void attachResizeListener(Component root) {
        javax.swing.Timer timer = new javax.swing.Timer(200, null);
        timer.setRepeats(false);
        timer.addActionListener(e -> {
            updateScale(root.getWidth());
            rescaleTree(root);
            if (root instanceof JComponent jc) {
                jc.revalidate();
                jc.repaint();
            } else {
                root.validate();
                root.repaint();
            }
        });
        root.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (e.getComponent().getWidth() <= 0) return;
                timer.restart();
            }
        });
    }
}
