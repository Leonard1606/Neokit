package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.HfwLayout;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public abstract class PerfTile extends JPanel implements HfwLayout {

    protected final TileTheme tt;
    protected final JPanel content;
    private final Color fill;
    private final int radius;

    protected PerfTile(TileTheme tt, Color fill, int radius) {
        this.tt = tt;
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setBorder(UIScale.border(12, 14, 12, 14));
        content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        add(content);
    }

    protected void setContentLayout(LayoutManager lm) {
        content.setLayout(lm);
    }

    protected void addContent(Component c) {
        content.add(c);
        if (c instanceof WrapText wt) {
            wt.setWrapToParentWidth(true);
        }
    }

    protected void addStrut(int basePx) {
        content.add(Box.createVerticalStrut(UIScale.px(basePx)));
    }

    protected int heightOf(Component c, int width) {
        if (c instanceof HfwLayout hfw) {
            return Math.max(1, hfw.getPreferredHeight(width));
        }
        if (c instanceof Container container && container.getLayout() instanceof BorderLayout bl) {
            Insets in = container.getInsets();
            int inner = Math.max(1, width - in.left - in.right);
            int side = 0;
            for (Component child : container.getComponents()) {
                Object constraint = bl.getConstraints(child);
                if (BorderLayout.WEST.equals(constraint) || BorderLayout.EAST.equals(constraint)) {
                    side += child.getPreferredSize().width + bl.getHgap();
                }
            }
            int maxH = 0;
            for (Component child : container.getComponents()) {
                Object constraint = bl.getConstraints(child);
                int childWidth = BorderLayout.CENTER.equals(constraint)
                        ? Math.max(1, inner - side)
                        : inner;
                maxH = Math.max(maxH, heightOf(child, childWidth));
            }
            return Math.max(1, in.top + in.bottom + maxH + bl.getVgap() * 2);
        }
        return Math.max(1, c.getPreferredSize().height);
    }

    protected int contentHeight(int width) {
        int h = 0;
        for (Component c : content.getComponents()) {
            h += heightOf(c, width);
        }
        return h;
    }

    @Override
    public int getPreferredHeight(int width) {
        int inner = Math.max(1, width - getInsets().left - getInsets().right);
        return getInsets().top + contentHeight(inner) + getInsets().bottom;
    }

    @Override
    public Dimension getPreferredSize() {
        int fallback = UIScale.px(220);
        return new Dimension(fallback, getPreferredHeight(fallback));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(1, 1);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));
        g2.setColor(tt.border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, radius, radius));
        g2.dispose();
    }

    @Override
    protected void paintBorder(Graphics g) {}
}
