package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.TreeMap;

public class FlowGridLayout implements LayoutManager {

    private final int minCellWidth;
    private final int hgap;
    private final int vgap;
    private final TreeMap<Integer, Integer> breakpoints = new TreeMap<>();

    public FlowGridLayout(int minCellWidth, int hgap, int vgap) {
        this.minCellWidth = minCellWidth;
        this.hgap = hgap;
        this.vgap = vgap;
    }

    public void setBreakpoint(int minWidth, int columns) {
        breakpoints.put(minWidth, Math.max(1, columns));
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {}

    @Override
    public void removeLayoutComponent(Component comp) {}

    private int usableWidth(Container parent) {
        Insets in = parent.getInsets();
        return Math.max(0, parent.getWidth() - in.left - in.right);
    }

    private int columns(int width) {
        double scale = UIScale.getScaleFactor();
        int base = scale > 0 ? (int) Math.round(width / scale) : width;
        if (!breakpoints.isEmpty()) {
            Map.Entry<Integer, Integer> entry = breakpoints.floorEntry(base);
            if (entry != null) return entry.getValue();
        }
        return fluidColumns(base);
    }

    private int fluidColumns(int width) {
        if (minCellWidth <= 0) return 1;
        return Math.max(1, (width + hgap) / (minCellWidth + hgap));
    }

    private int cellWidth(int usable, int cols) {
        if (cols <= 0) return usable;
        return Math.max(1, (usable - hgap * (cols - 1)) / cols);
    }

    private int cellHeight(Component c, int width) {
        if (c instanceof HfwLayout hfw) {
            return Math.max(1, hfw.getPreferredHeight(width));
        }
        return Math.max(1, c.getPreferredSize().height);
    }

    private int heightFor(Container parent, int usable) {
        int n = parent.getComponentCount();
        if (n == 0) return 0;
        int cols = columns(usable);
        int cw = cellWidth(usable, cols);
        int total = 0;
        for (int i = 0; i < n; i += cols) {
            int rowCount = Math.min(cols, n - i);
            int rowH = 0;
            for (int j = 0; j < rowCount; j++) {
                Component c = parent.getComponent(i + j);
                int w = cw;
                if (j == rowCount - 1 && n - i - rowCount == 0) {
                    w = usable - hgap * (rowCount - 1) - (rowCount - 1) * cw;
                }
                rowH = Math.max(rowH, cellHeight(c, Math.max(w, 1)));
            }
            total += rowH;
            if (i + rowCount < n) total += vgap;
        }
        return total;
    }

    public int heightForWidth(Container parent, int totalWidth) {
        synchronized (parent.getTreeLock()) {
            Insets in = parent.getInsets();
            int usable = Math.max(0, totalWidth - in.left - in.right);
            return in.top + heightFor(parent, usable) + in.bottom;
        }
    }

    @Override
    public void layoutContainer(Container parent) {
        synchronized (parent.getTreeLock()) {
            int n = parent.getComponentCount();
            if (n == 0) return;
            Insets in = parent.getInsets();
            int width = usableWidth(parent);
            int cols = columns(width);
            int cw = cellWidth(width, cols);
            int y = in.top;
            for (int i = 0; i < n; i += cols) {
                int rowCount = Math.min(cols, n - i);
                int rowH = 0;
                int x = in.left;
                for (int j = 0; j < rowCount; j++) {
                    Component c = parent.getComponent(i + j);
                    int w = cw;
                    if (j == rowCount - 1 && n - i - rowCount == 0) {
                        w = width - hgap * (rowCount - 1) - (rowCount - 1) * cw;
                    }
                    w = Math.max(w, 1);
                    int h = cellHeight(c, w);
                    c.setBounds(x, y, w, h);
                    rowH = Math.max(rowH, h);
                    x += w + hgap;
                }
                y += rowH + vgap;
            }
        }
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        synchronized (parent.getTreeLock()) {
            int n = parent.getComponentCount();
            if (n == 0) return new Dimension(0, 0);
            Insets in = parent.getInsets();
            int width = usableWidth(parent);
            if (width <= 0) width = Math.max(preferredWidth(parent) - in.left - in.right, minCellWidth);
            return new Dimension(width + in.left + in.right,
                    in.top + heightFor(parent, width) + in.bottom);
        }
    }

    private int preferredWidth(Container parent) {
        int w = 0;
        for (int i = 0; i < parent.getComponentCount(); i++) {
            w = Math.max(w, parent.getComponent(i).getPreferredSize().width);
        }
        return w + parent.getInsets().left + parent.getInsets().right;
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return preferredLayoutSize(parent);
    }
}
