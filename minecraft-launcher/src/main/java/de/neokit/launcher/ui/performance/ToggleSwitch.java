package de.neokit.launcher.ui.performance;

import de.neokit.launcher.ui.UIScale;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class ToggleSwitch extends JComponent {

    private boolean selected;
    private Runnable onChange;
    private final TileTheme tt;

    public ToggleSwitch(TileTheme tt) {
        this.tt = tt;
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                toggle();
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    toggle();
                }
            }
        });
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    private void toggle() {
        selected = !selected;
        repaint();
        if (onChange != null) onChange.run();
    }

    @Override
    public Dimension getPreferredSize() {
        return UIScale.dim(40, 20);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int trackH = Math.max(6, h / 2);
        int trackY = (h - trackH) / 2;
        int trackX = trackH / 2;
        int trackW = w - trackH;
        int radius = trackH / 2;

        g2.setColor(selected ? tt.accent : tt.altBg);
        g2.fill(new RoundRectangle2D.Double(trackX, trackY, trackW, trackH, radius, radius));
        g2.setColor(tt.border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(trackX + 0.5, trackY + 0.5, trackW - 1, trackH - 1, radius, radius));

        int knob = Math.max(4, h - 6);
        int pad = Math.max(1, (h - knob) / 2);
        int x = selected ? w - knob - pad : pad;
        g2.setColor(selected ? Color.WHITE : tt.theme.buttonHover);
        g2.fillOval(x, pad, knob, knob);

        if (isFocusOwner()) {
            g2.setColor(tt.accent);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(1, 1, w - 3, h - 3, radius, radius));
        }
        g2.dispose();
    }
}
