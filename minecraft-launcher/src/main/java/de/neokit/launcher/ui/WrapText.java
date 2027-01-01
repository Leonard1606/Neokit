package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class WrapText extends JComponent implements HfwLayout {

    private static final int DEFAULT_WIDTH = 260;

    private String text = "";
    private int lineSpacing = 2;
    private int maxLines = -1;
    @SuppressWarnings("unused") // Public API used by UI panels; reserved for future layout behavior.
    private boolean wrapToParentWidth;

    public WrapText(String text) {
        setOpaque(false);
        setText(text);
    }

    public String getText() {
        return text;
    }

    public void setText(String t) {
        String n = t == null ? "" : t;
        if (!n.equals(text)) {
            text = n;
            revalidate();
            repaint();
        }
    }

    public int getMaxLines() {
        return maxLines;
    }

    public void setMaxLines(int maxLines) {
        this.maxLines = maxLines;
        revalidate();
        repaint();
    }

    public void setLineSpacing(int basePx) {
        this.lineSpacing = Math.max(0, UIScale.px(basePx));
        revalidate();
        repaint();
    }

    public void setWrapToParentWidth(boolean wrapToParentWidth) {
        if (this.wrapToParentWidth != wrapToParentWidth) {
            this.wrapToParentWidth = wrapToParentWidth;
            revalidate();
            repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        int w = preferredWidth();
        return new Dimension(w, getPreferredHeight(w));
    }

    private int preferredWidth() {
        Container parent = getParent();
        if (parent == null || parent.getLayout() instanceof FlowLayout) {
            return UIScale.px(DEFAULT_WIDTH);
        }
        Insets in = parent.getInsets();
        int available = parent.getWidth() - in.left - in.right;
        if (available <= 0) return UIScale.px(DEFAULT_WIDTH);
        if (parent.getLayout() instanceof BorderLayout bl) {
            Object constraint = bl.getConstraints(this);
            if (BorderLayout.CENTER.equals(constraint)
                    || BorderLayout.NORTH.equals(constraint)
                    || BorderLayout.SOUTH.equals(constraint)) {
                int side = 0;
                for (Component sibling : parent.getComponents()) {
                    Object sibConstraint = bl.getConstraints(sibling);
                    if (BorderLayout.WEST.equals(sibConstraint) || BorderLayout.EAST.equals(sibConstraint)) {
                        side += sibling.getPreferredSize().width + bl.getHgap();
                    }
                }
                available -= side;
            }
        }
        return Math.max(1, available);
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
    public float getAlignmentX() {
        return LEFT_ALIGNMENT;
    }

    @Override
    public int getPreferredHeight(int width) {
        if (text.isEmpty()) return 0;
        FontMetrics fm = getFontMetrics(getFont());
        List<String> lines = wrap(text, Math.max(1, width), fm);
        if (maxLines > 0 && lines.size() > maxLines) {
            lines = lines.subList(0, maxLines);
        }
        if (lines.isEmpty()) return 0;
        int lh = fm.getHeight() + lineSpacing;
        return lines.size() * lh - lineSpacing;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (text.isEmpty()) {
            g2.dispose();
            return;
        }
        g2.setFont(getFont());
        g2.setColor(getForeground());
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrap(text, Math.max(1, getWidth()), fm);
        int lh = fm.getHeight() + lineSpacing;
        int y = fm.getAscent();
        if (maxLines > 0 && lines.size() > maxLines) {
            lines = new ArrayList<>(lines.subList(0, maxLines));
            int last = lines.size() - 1;
            lines.set(last, ellipsize(lines.get(last), Math.max(1, getWidth()), fm));
        }
        for (String line : lines) {
            g2.drawString(line, 0, y);
            y += lh;
        }
        g2.dispose();
    }

    private static List<String> wrap(String text, int maxWidth, FontMetrics fm) {
        List<String> result = new ArrayList<>();
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            String[] words = paragraph.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                if (word.isEmpty()) continue;
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (fm.stringWidth(candidate) <= maxWidth) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    if (!line.isEmpty()) {
                        result.add(line.toString());
                        line.setLength(0);
                    }
                    if (fm.stringWidth(word) > maxWidth) {
                        StringBuilder cur = new StringBuilder();
                        for (char ch : word.toCharArray()) {
                            String curStr = cur.toString();
                            if (fm.stringWidth(curStr + ch) > maxWidth && cur.length() > 0) {
                                result.add(curStr);
                                cur.setLength(0);
                                cur.append(ch);
                            } else {
                                cur.append(ch);
                            }
                        }
                        if (cur.length() > 0) line.append(cur);
                    } else {
                        line.append(word);
                    }
                }
            }
            if (!line.isEmpty()) result.add(line.toString());
        }
        return result;
    }

    private static String ellipsize(String line, int maxWidth, FontMetrics fm) {
        if (fm.stringWidth(line) <= maxWidth) return line;
        String suffix = "\u2026";
        String out = line;
        while (!out.isEmpty() && fm.stringWidth(out + suffix) > maxWidth) {
            out = out.substring(0, out.length() - 1);
        }
        return out + suffix;
    }
}
