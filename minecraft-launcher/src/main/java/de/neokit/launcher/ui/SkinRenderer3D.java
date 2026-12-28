package de.neokit.launcher.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SkinRenderer3D {

    private static final double COS30 = Math.cos(Math.toRadians(30));
    private static final double SIN30 = 0.5;
    private static final double OVERLAY_EX = 0.5;
    private static final double OVERLAY_EY = 0.25;

    private record Face3D(double[][] corners, int u, int v, int w, int h, double shade, boolean overlay) {}

    private record Part(double minX, double minY, double minZ,
                        double maxX, double maxY, double maxZ,
                        int baseU, int baseV,
                        int overlayU, int overlayV) {
        int w() { return (int)(maxX - minX); }
        int h() { return (int)(maxY - minY); }
        int d() { return (int)(maxZ - minZ); }
    }

    private static final Part HEAD = new Part(-4, 24, -4, 4, 32, 4, 0, 8, 32, 8);
    private static final Part BODY = new Part(-4, 12, -2, 4, 24, 2, 16, 20, 16, 36);
    private static final Part RIGHT_ARM = new Part(4, 12, -2, 8, 24, 2, 40, 20, 40, 36);
    private static final Part RIGHT_ARM_SLIM = new Part(4, 12, -2, 7, 24, 2, 40, 20, 40, 36);
    private static final Part LEFT_ARM = new Part(-8, 12, -2, -4, 24, 2, 32, 52, 48, 52);
    private static final Part LEFT_ARM_SLIM = new Part(-7, 12, -2, -4, 24, 2, 32, 52, 48, 52);
    private static final Part RIGHT_LEG = new Part(0, 0, -2, 4, 12, 2, 0, 20, 0, 36);
    private static final Part LEFT_LEG = new Part(-4, 0, -2, 0, 12, 2, 16, 52, 0, 52);

    private static final double[] FACE_SHADES = {0.85, 0.6, 0.75, 0.55, 1.0, 0.45};

    private static Point2D.Double project(double x, double y, double z, double headYaw, double bodyYaw) {
        double cx = x;
        double cy = y;
        double cz = z;

        if (headYaw != 0) {
            double hSin = Math.sin(headYaw);
            double hCos = Math.cos(headYaw);
            double hx = cx * hCos + cz * hSin;
            double hz = -cx * hSin + cz * hCos;
            cx = hx;
            cz = hz;
        }

        return new Point2D.Double(
                (cx - cz) * COS30,
                -cy + (cx + cz) * SIN30
        );
    }

    private static List<Face3D> generateFaces(Part part, boolean overlay) {
        List<Face3D> faces = new ArrayList<>();
        double minX = part.minX(), minY = part.minY(), minZ = part.minZ();
        double maxX = part.maxX(), maxY = part.maxY(), maxZ = part.maxZ();
        int u = overlay ? part.overlayU : part.baseU;
        int v = overlay ? part.overlayV : part.baseV;
        int w = part.w();
        int h = part.h();
        int d = part.d();

        double ex = overlay ? OVERLAY_EX : 0;
        double ey = overlay ? OVERLAY_EY : 0;
        minX -= ex; maxX += ex;
        minY -= ey; maxY += ey;
        minZ -= ex; maxZ += ex;

        double[][] faceCorners = {
            {minX, maxY, maxZ}, {maxX, maxY, maxZ}, {maxX, minY, maxZ}, {minX, minY, maxZ},
            {maxX, maxY, minZ}, {minX, maxY, minZ}, {minX, minY, minZ}, {maxX, minY, minZ},
            {maxX, maxY, maxZ}, {maxX, maxY, minZ}, {maxX, minY, minZ}, {maxX, minY, maxZ},
            {minX, maxY, minZ}, {minX, maxY, maxZ}, {minX, minY, maxZ}, {minX, minY, minZ},
            {minX, maxY, minZ}, {maxX, maxY, minZ}, {maxX, maxY, maxZ}, {minX, maxY, maxZ},
            {minX, minY, maxZ}, {maxX, minY, maxZ}, {maxX, minY, minZ}, {minX, minY, minZ}
        };

        int[] uOffsets = {u + d, u + 2 * d + w, u, u + d + w, u + d, u + d + w};
        int[] vOffsets = {v, v, v, v, v - d, v - d};
        int[] faceW = {w, w, d, d, w, w};
        int[] faceH = {h, h, h, h, d, d};

        for (int i = 0; i < 6; i++) {
            double[][] corners = new double[4][3];
            for (int j = 0; j < 4; j++) {
                corners[j][0] = faceCorners[i * 4 + j][0];
                corners[j][1] = faceCorners[i * 4 + j][1];
                corners[j][2] = faceCorners[i * 4 + j][2];
            }
            double shade = overlay ? 1.0 : FACE_SHADES[i];
            faces.add(new Face3D(corners, uOffsets[i], vOffsets[i], faceW[i], faceH[i], shade, overlay));
        }

        return faces;
    }

    private static List<Part> getParts(boolean slim) {
        List<Part> parts = new ArrayList<>();
        parts.add(RIGHT_LEG);
        parts.add(LEFT_LEG);
        parts.add(BODY);
        parts.add(slim ? RIGHT_ARM_SLIM : RIGHT_ARM);
        parts.add(slim ? LEFT_ARM_SLIM : LEFT_ARM);
        parts.add(HEAD);
        return parts;
    }

    private static final java.util.Map<BufferedImage, Boolean> overlayCache = new java.util.WeakHashMap<>();

    private static boolean hasOverlayData(BufferedImage skin) {
        if (skin.getWidth() < 64 || skin.getHeight() < 64) return false;
        Boolean cached = overlayCache.get(skin);
        if (cached != null) return cached;
        boolean found = false;
        for (int y = 0; y < 64 && !found; y++) {
            for (int x = 0; x < 64 && !found; x++) {
                int argb = skin.getRGB(x, y);
                if ((argb >> 24) != 0) found = true;
            }
        }
        overlayCache.put(skin, found);
        return found;
    }

    public static void render(Graphics2D g2, BufferedImage skin, int centerX, int centerY, int size) {
        render(g2, skin, centerX, centerY, size, false, 0);
    }

    public static void render(Graphics2D g2, BufferedImage skin, int centerX, int centerY, int size, boolean slim) {
        render(g2, skin, centerX, centerY, size, slim, 0);
    }

    public static void render(Graphics2D g2, BufferedImage skin, int centerX, int centerY, int size, boolean slim, double headYaw) {
        double scale = size / 36.0;
        double offsetY = centerY + 16.0 * scale;

        List<Face3D> allFaces = new ArrayList<>();
        boolean hasOverlay = skin.getWidth() >= 64 && skin.getHeight() >= 64 && hasOverlayData(skin);

        for (Part part : getParts(slim)) {
            allFaces.addAll(generateFaces(part, false));
        }
        if (hasOverlay) {
            for (Part part : getParts(slim)) {
                allFaces.addAll(generateFaces(part, true));
            }
        }

        allFaces.sort(Comparator.comparingDouble(f -> {
            double cx = 0, cy = 0, cz = 0;
            for (double[] c : f.corners()) {
                cx += c[0];
                cy += c[1];
                cz += c[2];
            }
            cx /= 4.0; cy /= 4.0; cz /= 4.0;
            if (headYaw != 0) {
                double hSin = Math.sin(headYaw);
                double hCos = Math.cos(headYaw);
                double rx = cx * hCos + cz * hSin;
                double rz = -cx * hSin + cz * hCos;
                cx = rx; cz = rz;
            }
            return cx + cz + cy;
        }));

        for (Face3D face : allFaces) {
            renderFace(g2, skin, face, scale, centerX, offsetY, headYaw);
        }
    }

    public static BufferedImage renderToImage(BufferedImage skin, int size, boolean slim, double headYaw) {
        int renderSize = Math.max(size, 200);
        BufferedImage img = new BufferedImage(renderSize, renderSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(28, 28, 28));
        g2.fillRect(0, 0, renderSize, renderSize);
        render(g2, skin, renderSize / 2, renderSize / 2, renderSize, slim, headYaw);
        g2.dispose();
        return img;
    }

    public static BufferedImage renderToImage(BufferedImage skin, int size) {
        return renderToImage(skin, size, false, 0);
    }

    private static void renderFace(Graphics2D g2, BufferedImage skin, Face3D face,
                                    double scale, double ox, double oy, double headYaw) {
        int skinW = skin.getWidth();
        int skinH = skin.getHeight();

        int fu = Math.max(0, Math.min(face.u(), skinW - 1));
        int fv = Math.max(0, Math.min(face.v(), skinH - 1));
        int fw = Math.min(face.w(), skinW - fu);
        int fh = Math.min(face.h(), skinH - fv);
        if (fw <= 0 || fh <= 0) return;

        Point2D.Double[] pts = new Point2D.Double[4];
        for (int i = 0; i < 4; i++) {
            Point2D.Double p = project(face.corners()[i][0], face.corners()[i][1], face.corners()[i][2], headYaw, 0);
            pts[i] = new Point2D.Double(p.x * scale + ox, p.y * scale + oy);
        }

        Polygon clip = new Polygon();
        for (Point2D.Double p : pts) {
            clip.addPoint((int) Math.round(p.x), (int) Math.round(p.y));
        }

        BufferedImage faceTex = skin.getSubimage(fu, fv, fw, fh);

        double m00 = (pts[1].x - pts[0].x) / fw;
        double m10 = (pts[1].y - pts[0].y) / fw;
        double m01 = (pts[3].x - pts[0].x) / fh;
        double m11 = (pts[3].y - pts[0].y) / fh;

        AffineTransform transform = new AffineTransform(m00, m10, m01, m11, pts[0].x, pts[0].y);

        Shape oldClip = g2.getClip();
        g2.setClip(clip);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        if (!face.overlay()) {
            g2.setColor(new Color(28, 28, 28));
            g2.fill(clip);
        }
        g2.drawImage(faceTex, transform, null);

        if (face.shade() < 1.0) {
            int alpha = (int) ((1.0 - face.shade()) * 255);
            alpha = Math.max(0, Math.min(255, alpha));
            g2.setColor(new Color(0, 0, 0, alpha));
            g2.fill(clip);
        }

        g2.setClip(oldClip);
    }
}
