package de.neokit.launcher.ui;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.UIManager;

public class IconGenerator {

    public enum Icon {
        HOME, VERSIONS, PERFORMANCE, SKINS, SETTINGS, MODS,
        USER, LOGO,
        VERSION_RELEASE, VERSION_SNAPSHOT, VERSION_BETA, VERSION_ALPHA, VERSION_UNKNOWN, VERSION_PLAY,
        PLAY,
        SETTINGS_GENERAL, SETTINGS_AUTH, SETTINGS_INFO,
        BADGE_DOT, CHECK, X, WARNING, INFO,
        MINIMIZE, MAXIMIZE, CLOSE, RESTORE,
        SYSTEM_INFO, NEWS
    }

    public static ImageIcon generate(Icon icon, int size, Color color) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(color);

        double s = size;
        double pad = s * 0.16;
        double sw = Math.max(1.5, Math.min(2.0, s * 0.085));

        switch (icon) {
            case HOME -> drawHome(g, s, pad, sw);
            case VERSIONS -> drawVersions(g, s, pad, sw);
            case PERFORMANCE -> drawPerformance(g, s, pad, sw);
            case SKINS -> drawSkins(g, s, pad, sw);
            case SETTINGS -> drawGear(g, s, pad, sw);
            case MODS -> drawMods(g, s, pad, sw);
            case USER -> drawUser(g, s, pad, sw);
            case LOGO -> drawLogo(g, s, pad, sw);
            case VERSION_RELEASE -> drawDiamond(g, s, pad, true);
            case VERSION_SNAPSHOT -> drawDiamond(g, s, pad, false);
            case VERSION_BETA -> drawPolygon(g, s, pad, 6, true);
            case VERSION_ALPHA -> drawPolygon(g, s, pad, 3, true);
            case VERSION_UNKNOWN -> drawSquare(g, s, pad, true);
            case VERSION_PLAY -> drawPlay(g, s, pad, sw);
            case PLAY -> drawPlayGlyph(g, s);
            case SETTINGS_GENERAL -> drawGear(g, s, pad, sw);
            case SETTINGS_AUTH -> drawAuth(g, s, pad, sw);
            case SETTINGS_INFO -> drawInfo(g, s, pad, sw);
            case BADGE_DOT -> drawDot(g, s);
            case CHECK -> drawCheck(g, s, sw);
            case X -> drawX(g, s, sw);
            case WARNING -> drawWarning(g, s, pad, sw);
            case INFO -> drawInfo(g, s, pad, sw);
            case MINIMIZE -> drawMinimize(g, s, pad, sw);
            case MAXIMIZE -> drawMaximize(g, s, pad, sw);
            case RESTORE -> drawRestore(g, s, pad, sw);
            case CLOSE -> drawClose(g, s, pad, sw);
            case SYSTEM_INFO -> drawSystemInfo(g, s, pad, sw);
            case NEWS -> drawNews(g, s, pad, sw);
        }

        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon generate(Icon icon, int size) {
        return generate(icon, size, UIManager.getColor("Label.foreground") != null
                ? UIManager.getColor("Label.foreground") : Color.WHITE);
    }

    private static void drawHome(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double mid = s / 2;
        Path2D roof = new Path2D.Double();
        roof.moveTo(mid, pad);
        roof.lineTo(s - pad, mid - s * 0.02);
        roof.lineTo(pad, mid - s * 0.02);
        roof.closePath();
        g.draw(roof);
        double x = pad + s * 0.12;
        double y = mid - s * 0.02;
        double w = s - x * 2;
        double h = s - pad - y;
        g.draw(new RoundRectangle2D.Double(x, y, w, h, s * 0.06, s * 0.06));
        double doorW = s * 0.18;
        double doorH = s * 0.24;
        g.draw(new RoundRectangle2D.Double(mid - doorW / 2, s - pad - doorH, doorW, doorH, s * 0.04, s * 0.04));
    }

    private static void drawVersions(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double barH = s * 0.12;
        double gap = s * 0.14;
        double w = s - pad * 2;
        double x = pad;
        double y0 = pad + s * 0.1;
        g.fill(new Rectangle2D.Double(x, y0, w * 0.95, barH));
        g.fill(new Rectangle2D.Double(x, y0 + barH + gap, w * 0.75, barH));
        g.fill(new Rectangle2D.Double(x, y0 + (barH + gap) * 2, w * 0.85, barH));
        double dotSize = barH * 0.7;
        double dotX = x + w * 0.95 + s * 0.04;
        g.fill(new Ellipse2D.Double(dotX, y0 + (barH - dotSize) / 2, dotSize, dotSize));
        g.fill(new Ellipse2D.Double(dotX, y0 + barH + gap + (barH - dotSize) / 2, dotSize, dotSize));
        g.fill(new Ellipse2D.Double(dotX, y0 + (barH + gap) * 2 + (barH - dotSize) / 2, dotSize, dotSize));
    }

    private static void drawPerformance(Graphics2D g, double s, double pad, double sw) {
        double w = s - pad * 2;
        double h = s - pad * 2;
        double x0 = pad + w * 0.35;
        double y0 = pad;
        Path2D bolt = new Path2D.Double();
        bolt.moveTo(x0, y0);
        bolt.lineTo(x0 + w * 0.1, y0 + h * 0.38);
        bolt.lineTo(x0 + w * 0.38, y0 + h * 0.35);
        bolt.lineTo(x0 + w * 0.18, y0 + h);
        bolt.lineTo(x0 + w * 0.28, y0 + h * 0.55);
        bolt.lineTo(x0 - w * 0.02, y0 + h * 0.6);
        bolt.closePath();
        g.fill(bolt);
    }

    private static void drawSkins(Graphics2D g, double s, double pad, double sw) {
        double headR = s * 0.17;
        double cx = s / 2;
        double headY = pad + headR + s * 0.04;
        g.fill(new Ellipse2D.Double(cx - headR, headY - headR, headR * 2, headR * 2));
        double bodyW = s * 0.46;
        double bodyH = s * 0.28;
        double bodyX = cx - bodyW / 2;
        double bodyY = headY + headR + s * 0.06;
        double r = bodyH * 0.35;
        RoundRectangle2D body = new RoundRectangle2D.Double(bodyX, bodyY, bodyW, bodyH, r, r);
        g.fill(body);
    }

    private static void drawMods(Graphics2D g, double s, double pad, double sw) {
        double cx = s / 2;
        double cy = s / 2;
        double r = (s - pad * 2) / 2;
        int teeth = 6;
        double toothAngle = Math.PI * 2 / teeth;
        double innerR = r * 0.55;
        double toothH = r * 0.28;
        double toothW = r * 0.22;

        Path2D gear = new Path2D.Double();
        for (int i = 0; i < teeth; i++) {
            double a = i * toothAngle - Math.PI / 2;
            double a1 = a - toothW / r;
            double a2 = a + toothW / r;
            double a3 = a + toothAngle / 2 - toothW / r * 0.5;
            double a4 = a + toothAngle / 2 + toothW / r * 0.5;
            double or = r;
            if (i == 0) gear.moveTo(cx + or * Math.cos(a1), cy + or * Math.sin(a1));
            else gear.lineTo(cx + or * Math.cos(a1), cy + or * Math.sin(a1));
            gear.lineTo(cx + or * Math.cos(a2), cy + or * Math.sin(a2));
            gear.lineTo(cx + innerR * Math.cos(a3), cy + innerR * Math.sin(a3));
            gear.lineTo(cx + innerR * Math.cos(a4), cy + innerR * Math.sin(a4));
        }
        gear.closePath();
        g.fill(gear);

        g.setColor(new Color(0, 0, 0, 0));
        Composite orig = g.getComposite();
        g.setComposite(AlphaComposite.Clear);
        double holeR = r * 0.25;
        g.fill(new Ellipse2D.Double(cx - holeR, cy - holeR, holeR * 2, holeR * 2));
        g.setComposite(orig);
    }

    private static void drawGear(Graphics2D g, double s, double pad, double sw) {
        double cx = s / 2;
        double cy = s / 2;
        double outerR = (s - pad * 2) / 2;
        double innerR = outerR * 0.62;
        double holeR = outerR * 0.32;
        int teeth = 8;
        double toothAngle = Math.PI * 2 / teeth;
        double halfTooth = toothAngle * 0.3;
        Path2D gear = new Path2D.Double();
        for (int i = 0; i < teeth; i++) {
            double a = i * toothAngle - Math.PI / 2;
            double a1 = a - halfTooth;
            double a2 = a + halfTooth;
            double a3 = a + toothAngle / 2 - halfTooth * 0.5;
            double a4 = a + toothAngle / 2 + halfTooth * 0.5;
            if (i == 0) gear.moveTo(cx + outerR * Math.cos(a1), cy + outerR * Math.sin(a1));
            else gear.lineTo(cx + outerR * Math.cos(a1), cy + outerR * Math.sin(a1));
            gear.lineTo(cx + outerR * Math.cos(a2), cy + outerR * Math.sin(a2));
            gear.lineTo(cx + innerR * Math.cos(a3), cy + innerR * Math.sin(a3));
            gear.lineTo(cx + innerR * Math.cos(a4), cy + innerR * Math.sin(a4));
        }
        gear.closePath();
        g.fill(gear);
        g.setColor(new Color(0, 0, 0, 0));
        Composite orig = g.getComposite();
        g.setComposite(AlphaComposite.Clear);
        g.fill(new Ellipse2D.Double(cx - holeR, cy - holeR, holeR * 2, holeR * 2));
        g.setComposite(orig);
    }

    private static void drawUser(Graphics2D g, double s, double pad, double sw) {
        double headR = s * 0.17;
        double cx = s / 2;
        double headY = pad + headR + s * 0.06;
        g.fill(new Ellipse2D.Double(cx - headR, headY - headR, headR * 2, headR * 2));
        double bodyW = s * 0.5;
        double bodyH = s * 0.26;
        double bodyX = cx - bodyW / 2;
        double bodyY = headY + headR + s * 0.07;
        double arcW = bodyW * 0.6;
        double arcH = bodyH * 0.8;
        g.fill(new RoundRectangle2D.Double(bodyX, bodyY, bodyW, bodyH, arcW, arcH));
    }

    private static void drawLogo(Graphics2D g, double s, double pad, double sw) {
        double cx = s / 2;
        double cy = s / 2;
        double r1 = (s - pad * 2) / 2;
        double r2 = r1 * 0.42;
        int points = 4;
        Path2D star = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double angle = i * Math.PI / points - Math.PI / 2;
            double r = (i % 2 == 0) ? r1 : r2;
            double x = cx + r * Math.cos(angle);
            double y = cy + r * Math.sin(angle);
            if (i == 0) star.moveTo(x, y);
            else star.lineTo(x, y);
        }
        star.closePath();
        g.fill(star);
        double dotR = r2 * 0.45;
        g.setColor(new Color(0, 0, 0, 0));
        Composite orig = g.getComposite();
        g.setComposite(AlphaComposite.Clear);
        g.fill(new Ellipse2D.Double(cx - dotR, cy - dotR, dotR * 2, dotR * 2));
        g.setComposite(orig);
    }

    private static void drawDiamond(Graphics2D g, double s, double pad, boolean filled) {
        double cx = s / 2;
        double cy = s / 2;
        double r = (s - pad * 2) / 2;
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - r);
        diamond.lineTo(cx + r * 0.7, cy);
        diamond.lineTo(cx, cy + r);
        diamond.lineTo(cx - r * 0.7, cy);
        diamond.closePath();
        if (filled) {
            g.fill(diamond);
        } else {
            g.setStroke(new BasicStroke(Math.max(2f, (float)(s * 0.08)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(diamond);
        }
    }

    private static void drawPolygon(Graphics2D g, double s, double pad, int sides, boolean filled) {
        double cx = s / 2;
        double cy = s / 2;
        double r = (s - pad * 2) / 2;
        Path2D poly = new Path2D.Double();
        for (int i = 0; i < sides; i++) {
            double angle = i * 2 * Math.PI / sides - Math.PI / 2;
            double x = cx + r * Math.cos(angle);
            double y = cy + r * Math.sin(angle);
            if (i == 0) poly.moveTo(x, y);
            else poly.lineTo(x, y);
        }
        poly.closePath();
        if (filled) {
            g.fill(poly);
        } else {
            g.setStroke(new BasicStroke(Math.max(2f, (float)(s * 0.08)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(poly);
        }
    }

    private static void drawSquare(Graphics2D g, double s, double pad, boolean filled) {
        double size = (s - pad * 2) * 0.72;
        double x = (s - size) / 2;
        double y = (s - size) / 2;
        if (filled) {
            g.fill(new Rectangle2D.Double(x, y, size, size));
        } else {
            g.setStroke(new BasicStroke(Math.max(2f, (float)(s * 0.08)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Rectangle2D.Double(x, y, size, size));
        }
    }

    private static void drawAuth(Graphics2D g, double s, double pad, double sw) {
        double headR = s * 0.14;
        double cx = s / 2;
        double headY = pad + headR + s * 0.1;
        g.fill(new Ellipse2D.Double(cx - headR, headY - headR, headR * 2, headR * 2));
        double bodyW = s * 0.4;
        double bodyH = s * 0.22;
        double bodyX = cx - bodyW / 2;
        double bodyY = headY + headR + s * 0.06;
        g.fill(new RoundRectangle2D.Double(bodyX, bodyY, bodyW, bodyH, bodyH * 0.6, bodyH * 0.6));
        double keyholeR = s * 0.04;
        double keyY = bodyY + bodyH + s * 0.08;
        g.fill(new Ellipse2D.Double(cx - keyholeR, keyY, keyholeR * 2, keyholeR * 2));
        double keyW = s * 0.04;
        double keyH = s * 0.08;
        g.fill(new Rectangle2D.Double(cx - keyW / 2, keyY + keyholeR * 2, keyW, keyH));
    }

    private static void drawInfo(Graphics2D g, double s, double pad, double sw) {
        double cx = s / 2;
        double cy = s / 2;
        double r = (s - pad * 2) / 2;
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.draw(new Line2D.Double(cx, cy - r * 0.05, cx, cy + r * 0.45));
        double dotR = Math.max(1.2, sw * 0.55);
        g.fill(new Ellipse2D.Double(cx - dotR, cy - r * 0.42 - dotR, dotR * 2, dotR * 2));
    }

    private static void drawSystemInfo(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double x = pad;
        double y = pad + s * 0.04;
        double w = s - pad * 2;
        double h = s * 0.52;
        double r = s * 0.1;
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r, r));
        double baseY = y + h;
        g.draw(new Line2D.Double(s * 0.38, baseY + s * 0.12, s * 0.62, baseY + s * 0.12));
        g.draw(new Line2D.Double(s * 0.5, baseY, s * 0.5, baseY + s * 0.12));
        g.draw(new Line2D.Double(x + w * 0.22, y + h * 0.68, x + w * 0.38, y + h * 0.42));
        g.draw(new Line2D.Double(x + w * 0.38, y + h * 0.42, x + w * 0.54, y + h * 0.58));
        g.draw(new Line2D.Double(x + w * 0.54, y + h * 0.58, x + w * 0.74, y + h * 0.3));
    }

    private static void drawNews(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double x = pad;
        double y = pad;
        double w = s - pad * 2;
        double h = s - pad * 2;
        double fold = w * 0.28;
        Path2D page = new Path2D.Double();
        page.moveTo(x, y);
        page.lineTo(x + w - fold, y);
        page.lineTo(x + w, y + fold);
        page.lineTo(x + w, y + h);
        page.lineTo(x, y + h);
        page.closePath();
        g.draw(page);
        Path2D corner = new Path2D.Double();
        corner.moveTo(x + w - fold, y);
        corner.lineTo(x + w - fold, y + fold);
        corner.lineTo(x + w, y + fold);
        g.draw(corner);
        double lx = x + w * 0.2;
        double rx = x + w * 0.62;
        g.draw(new Line2D.Double(lx, y + h * 0.48, rx, y + h * 0.48));
        g.draw(new Line2D.Double(lx, y + h * 0.64, x + w * 0.78, y + h * 0.64));
        g.draw(new Line2D.Double(lx, y + h * 0.8, x + w * 0.72, y + h * 0.8));
        double sx = x + w * 0.74;
        double sy = y + h * 0.28;
        double ss = s * 0.06;
        g.draw(new Line2D.Double(sx - ss, sy, sx + ss, sy));
        g.draw(new Line2D.Double(sx, sy - ss, sx, sy + ss));
    }

    private static void drawCheck(Graphics2D g, double s, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double x1 = s * 0.2, y1 = s * 0.55;
        double x2 = s * 0.42, y2 = s * 0.78;
        double x3 = s * 0.8, y3 = s * 0.22;
        Path2D path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        g.draw(path);
    }

    private static void drawX(Graphics2D g, double s, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double pad2 = s * 0.25;
        g.draw(new Line2D.Double(pad2, pad2, s - pad2, s - pad2));
        g.draw(new Line2D.Double(s - pad2, pad2, pad2, s - pad2));
    }

    private static void drawWarning(Graphics2D g, double s, double pad, double sw) {
        double cx = s / 2;
        double r = (s - pad * 2) / 2;
        Path2D triangle = new Path2D.Double();
        triangle.moveTo(cx, pad);
        triangle.lineTo(cx + r * 0.85, s - pad);
        triangle.lineTo(cx - r * 0.85, s - pad);
        triangle.closePath();
        g.fill(triangle);
        double dotR = r * 0.12;
        double dotY = s - pad - r * 0.45;
        g.setColor(new Color(0, 0, 0, 0));
        Composite orig = g.getComposite();
        g.setComposite(AlphaComposite.Clear);
        g.fill(new Ellipse2D.Double(cx - dotR, dotY - dotR, dotR * 2, dotR * 2));
        double exclaimW = r * 0.12;
        double exclaimH = r * 0.35;
        double exclaimX = cx - exclaimW / 2;
        double exclaimY = pad + r * 0.2;
        g.fill(new Rectangle2D.Double(exclaimX, exclaimY, exclaimW, exclaimH));
        g.setComposite(orig);
    }

    private static void drawPlay(Graphics2D g, double s, double pad, double sw) {
        double box = s - pad * 2;
        double x = (s - box) / 2;
        double y = (s - box) / 2;
        double r = box * 0.28;
        g.setStroke(new BasicStroke(Math.max(2f, (float) (s * 0.07)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Double(x, y, box, box, r, r));
        double cx = s / 2 + s * 0.05;
        double cy = s / 2;
        double pr = s * 0.16;
        Path2D triangle = new Path2D.Double();
        triangle.moveTo(cx - pr * 0.5, cy - pr);
        triangle.lineTo(cx + pr * 0.8, cy);
        triangle.lineTo(cx - pr * 0.5, cy + pr);
        triangle.closePath();
        g.fill(triangle);
    }

    private static void drawPlayGlyph(Graphics2D g, double s) {
        double cx = s / 2 + s * 0.05;
        double cy = s / 2;
        double pr = s * 0.32;
        Path2D triangle = new Path2D.Double();
        triangle.moveTo(cx - pr * 0.5, cy - pr);
        triangle.lineTo(cx + pr * 0.8, cy);
        triangle.lineTo(cx - pr * 0.5, cy + pr);
        triangle.closePath();
        g.fill(triangle);
    }

    private static void drawDot(Graphics2D g, double s) {
        double r = s / 2;
        g.fill(new Ellipse2D.Double(0, 0, r * 2, r * 2));
    }

    private static void drawMinimize(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double barW = s * 0.6;
        double barH = s * 0.12;
        double x = pad;
        double y = (s - barH) / 2;
        g.fill(new Rectangle2D.Double(x, y, barW, barH));
    }

    private static void drawMaximize(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double w = s - pad * 2;
        double h = s - pad * 2;
        g.fill(new Rectangle2D.Double(pad, pad, w, h));
    }

    private static void drawRestore(Graphics2D g, double s, double pad, double sw) {
        g.setStroke(new BasicStroke((float) sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Draw a square inside a square
        double outerSize = s - pad * 2;
        double innerSize = outerSize * 0.6;
        double outerX = pad;
        double outerY = pad;
        double innerX = pad + (outerSize - innerSize) / 2;
        double innerY = pad + (outerSize - innerSize) / 2;
        
        // Outer rectangle
        g.draw(new Rectangle2D.Double(outerX, outerY, outerSize, outerSize));
        // Inner rectangle
        g.fill(new Rectangle2D.Double(innerX, innerY, innerSize, innerSize));
    }

    private static void drawClose(Graphics2D g, double s, double pad, double sw) {
        drawX(g, s, sw);
    }

    public static List<java.awt.Image> getAppIcons() {
        Color accent = new Color(0x7C3AED);
        return List.of(
            generate(Icon.LOGO, 16, accent).getImage(),
            generate(Icon.LOGO, 32, accent).getImage(),
            generate(Icon.LOGO, 48, accent).getImage(),
            generate(Icon.LOGO, 64, accent).getImage(),
            generate(Icon.LOGO, 128, accent).getImage()
        );
    }

    private static final java.util.Map<String, ImageIcon> cache = new java.util.concurrent.ConcurrentHashMap<>();

    public static ImageIcon getIcon(Icon icon, int size, Color color) {
        String key = icon.name() + "_" + size + "_" + color.getRGB();
        return cache.computeIfAbsent(key, k -> generate(icon, size, color));
    }
}
