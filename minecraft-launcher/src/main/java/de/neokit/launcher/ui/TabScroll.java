package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Scroll container for tab content that always tracks the viewport width and
 * reports an exact layout height (heightForWidth) when using a FlowGridLayout.
 * Use as the direct view of a JScrollPane with a horizontal scrollbar policy of NEVER.
 */
public class TabScroll extends JPanel implements Scrollable {

    private static final int FALLBACK_WIDTH = 1100;

    private FlowGridLayout flowLayout;
    private final int fallbackWidth;

    public TabScroll() {
        this(FALLBACK_WIDTH);
    }

    public TabScroll(int fallbackWidth) {
        super();
        this.fallbackWidth = Math.max(1, fallbackWidth);
    }

    @Override
    public void setLayout(LayoutManager mgr) {
        super.setLayout(mgr);
        if (mgr instanceof FlowGridLayout f) {
            flowLayout = f;
        }
    }

    @Override
    public Dimension getPreferredSize() {
        int w = viewportWidth();
        int h = flowLayout != null
                ? flowLayout.heightForWidth(this, w)
                : super.getPreferredSize().height;
        return new Dimension(w, h);
    }

    private int viewportWidth() {
        if (getParent() instanceof JViewport vp) {
            int w = vp.getWidth();
            if (w > 0) return w;
        }
        if (getWidth() > 0) return getWidth();
        return UIScale.px(fallbackWidth);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(UIScale.px(620), UIScale.px(500));
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return UIScale.px(16);
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(UIScale.px(40), (visibleRect.height * 3) / 4);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
