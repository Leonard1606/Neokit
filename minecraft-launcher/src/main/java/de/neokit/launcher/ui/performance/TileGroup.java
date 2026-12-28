package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.FlowGridLayout;
import de.neokit.launcher.ui.HfwLayout;
import de.neokit.launcher.ui.IconGenerator;
import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class TileGroup extends JPanel implements HfwLayout {

    private static final int HEADER_GAP = 12;
    private static final int FALLBACK_WIDTH = 1000;

    private final TileTheme tt;
    private final JPanel header;
    private final JPanel content;
    private final FlowGridLayout contentLayout;

    public TileGroup(TileTheme tt, IconGenerator.Icon icon, String title) {
        this(tt, icon, title, 220);
    }

    public TileGroup(TileTheme tt, IconGenerator.Icon icon, String title, int minCellWidth) {
        this.tt = tt;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(tt.border, 1, UIFactory.CARD_RADIUS),
                UIScale.border(16, 18, 16, 18)
        ));

        header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JLabel iconLabel = new JLabel();
        UIScale.setScaledIcon(iconLabel, icon, 14, tt.accent);
        titleRow.add(iconLabel);

        WrapText titleLabel = new WrapText(title);
        UIFactory.style(titleLabel, tt.fontName, Font.BOLD, 13);
        titleLabel.setForeground(tt.text);
        titleLabel.setMaxLines(1);
        titleLabel.setToolTipText(title);
        titleRow.add(titleLabel);

        header.add(titleRow, BorderLayout.WEST);
        add(header);
        add(Box.createVerticalStrut(UIScale.px(HEADER_GAP)));

        content = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                int w = getWidth() > 0 ? getWidth() : TileGroup.this.getWidth();
                if (w <= 0) w = UIScale.px(FALLBACK_WIDTH);
                if (content.getLayout() instanceof FlowGridLayout fg) {
                    return new Dimension(Math.max(1, super.getPreferredSize().width), fg.heightForWidth(this, w));
                }
                return new Dimension(Math.max(1, super.getPreferredSize().width), super.getPreferredSize().height);
            }
        };
        contentLayout = new FlowGridLayout(minCellWidth, 12, 12);
        content.setLayout(contentLayout);
        content.setOpaque(false);
        content.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        add(content);
    }

    public void setVerticalContent() {
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
    }

    public void setTrailing(Component c) {
        header.add(c, BorderLayout.EAST);
    }

    public void addTile(Component c) {
        content.add(c);
    }

    public void clearTiles() {
        content.removeAll();
        revalidate();
        repaint();
    }

    public FlowGridLayout getContentLayout() {
        return contentLayout;
    }

    @Override
    public int getPreferredHeight(int width) {
        int inner = Math.max(1, width - getInsets().left - getInsets().right);
        int headerH = header.getPreferredSize().height;
        int contentH = content.getLayout() instanceof FlowGridLayout fg
                ? fg.heightForWidth(content, inner)
                : content.getPreferredSize().height;
        return getInsets().top + headerH + UIScale.px(HEADER_GAP) + contentH + getInsets().bottom;
    }

    @Override
    public Dimension getPreferredSize() {
        int f = UIScale.px(FALLBACK_WIDTH);
        return new Dimension(f, getPreferredHeight(f));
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
        g2.setColor(tt.cardBg);
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, UIFactory.CARD_RADIUS, UIFactory.CARD_RADIUS));
        g2.setColor(tt.border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, UIFactory.CARD_RADIUS, UIFactory.CARD_RADIUS));
        g2.dispose();
    }

    @Override
    protected void paintBorder(Graphics g) {}
}
