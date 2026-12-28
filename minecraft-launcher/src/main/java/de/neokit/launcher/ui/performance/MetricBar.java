package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIScale;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class MetricBar extends JComponent {

    private final TileTheme tt;
    private int value;
    private Color fillColor;

    public MetricBar(TileTheme tt, Color fillColor) {
        this.tt = tt;
        this.fillColor = fillColor;
        setOpaque(false);
        setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    public void setValue(int value) {
        int v = Math.max(0, Math.min(100, value));
        if (v != this.value) {
            this.value = v;
            repaint();
        }
    }

    public int getValue() {
        return value;
    }

    public void setFillColor(Color c) {
        this.fillColor = c;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return UIScale.dim(0, 10);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(1, 1);
    }

    @Override
    public Dimension getMaximumSize() {
        return UIScale.dimMax(10);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int radius = h / 2;
        g2.setColor(tt.altBg);
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));
        if (value > 0) {
            int fillW = Math.max(h, (int) ((double) value / 100 * w));
            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, fillW, h, radius, radius));
        }
        g2.dispose();
    }
}
