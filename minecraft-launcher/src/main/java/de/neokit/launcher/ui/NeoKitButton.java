package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom-painted JButton with a rounded body, optional cyan-to-violet gradient
 * fill, animated hover glow and press feedback. All drawing is done in
 * {@link #paintComponent(Graphics)} so the standard Nimbus look is bypassed.
 */
public class NeoKitButton extends JButton {

    private final boolean primary;
    private final Color gradientStart;
    private final Color gradientEnd;
    private final Color base;
    private final Color border;
    private final Color textColor;
    private final Color hoverBorder;

    private int cornerRadius = 10;
    private float hoverT = 0f;
    private float pressT = 0f;
    private float hoverTarget = 0f;
    private float pressTarget = 0f;
    private javax.swing.Timer animTimer;

    public NeoKitButton(String text, boolean primary,
                        Color gradientStart, Color gradientEnd,
                        Color base, Color border, Color textColor, Color hoverBorder) {
        super(text);
        this.primary = primary;
        this.gradientStart = gradientStart;
        this.gradientEnd = gradientEnd;
        this.base = base;
        this.border = border;
        this.textColor = textColor;
        this.hoverBorder = hoverBorder;

        setContentAreaFilled(false);
        setOpaque(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(false);
        setForeground(textColor);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1f; startAnim(); }
            @Override public void mouseExited(MouseEvent e) { hoverTarget = 0f; startAnim(); }
            @Override public void mousePressed(MouseEvent e) { pressTarget = 1f; startAnim(); }
            @Override public void mouseReleased(MouseEvent e) { pressTarget = 0f; startAnim(); }
        });
    }

    public NeoKitButton setCornerRadius(int base) {
        this.cornerRadius = Math.max(2, base);
        repaint();
        return this;
    }

    private void startAnim() {
        if (animTimer != null && animTimer.isRunning()) return;
        animTimer = new javax.swing.Timer(UIAnimator.FRAME_MS, e -> {
            boolean done = true;
            float hd = hoverTarget - hoverT;
            hoverT += hd * 0.25f;
            if (Math.abs(hd) < 0.004f) hoverT = hoverTarget; else done = false;
            float pd = pressTarget - pressT;
            pressT += pd * 0.25f;
            if (Math.abs(pd) < 0.004f) pressT = pressTarget; else done = false;
            repaint();
            if (done) {
                animTimer.stop();
                animTimer = null;
            }
        });
        animTimer.setCoalesce(false);
        animTimer.start();
    }

    @Override
    public void setEnabled(boolean enabled) {
        boolean changed = enabled != isEnabled();
        super.setEnabled(enabled);
        if (changed) {
            setForeground(enabled ? textColor : ThemeManager.mix(textColor, base, 0.45f));
            setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth();
        int h = getHeight();
        int radius = UIScale.px(cornerRadius);
        boolean enabled = isEnabled();

        RoundRectangle2D.Double body = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, radius, radius);

        if (primary && enabled && hoverT > 0.01f) {
            int glow = Math.round(46 * hoverT);
            for (int i = 6; i >= 1; i--) {
                g2.setColor(ThemeManager.withAlpha(gradientStart, Math.max(0, Math.min(255, glow * (7 - i) / 6))));
                g2.setStroke(new BasicStroke(i));
                g2.draw(new RoundRectangle2D.Double(1f - i / 2f, 1f - i / 2f,
                        w - 2f + i, h - 2f + i, radius + i, radius + i));
            }
        }

        if (!enabled) {
            g2.setColor(ThemeManager.mix(base, Color.DARK_GRAY, 0.35f));
        } else if (primary) {
            g2.setPaint(new GradientPaint(0, 0,
                    ThemeManager.lighten(gradientStart, hoverT * 0.10f),
                    w, h,
                    ThemeManager.lighten(gradientEnd, hoverT * 0.10f)));
        } else {
            g2.setColor(ThemeManager.mix(base, ThemeManager.lighten(base, 0.18f), hoverT));
        }
        g2.fill(body);

        if (pressT > 0.01f && enabled) {
            g2.setColor(new Color(0, 0, 0, Math.round(55 * pressT)));
            g2.fill(body);
        }

        g2.setStroke(new BasicStroke(1f));
        if (primary) {
            g2.setColor(ThemeManager.withAlpha(Color.WHITE, enabled ? Math.round(80 + 70 * hoverT) : 40));
        } else {
            g2.setColor(ThemeManager.mix(border, hoverBorder, hoverT));
        }
        g2.draw(body);

        if (enabled && hasFocus()) {
            g2.setColor(hoverBorder);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10f, new float[]{3f, 3f}, 0f));
            g2.draw(new RoundRectangle2D.Double(3, 3, w - 6, h - 6, radius, radius));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
