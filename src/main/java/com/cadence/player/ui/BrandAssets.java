package com.cadence.player.ui;

import com.cadence.player.model.RepeatMode;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Generates Cadence's custom vector logo, multi-resolution window icons,
 * crisp Swing vector control icons, and Windows {@code .ico} packaging icon.
 */
public final class BrandAssets {

    public static final Color ACCENT_PRIMARY = new Color(110, 196, 184);    // Soft Pastel Mint
    public static final Color ACCENT_SECONDARY = new Color(167, 152, 232);  // Soft Pastel Lavender
    public static final Color ACCENT_PEACH = new Color(242, 178, 178);      // Soft Pastel Blush
    public static final Color ACCENT_GLOW = new Color(158, 224, 214);       // Pale Seafoam

    private BrandAssets() {
    }

    public static List<Image> getWindowIcons() {
        return List.of(
                renderLogoImage(16),
                renderLogoImage(32),
                renderLogoImage(48),
                renderLogoImage(128),
                renderLogoImage(256)
        );
    }

    /**
     * Renders the Cadence emblem: rounded dark-indigo squircle with a teal-to-indigo vinyl ring and acoustic wave bars.
     */
    public static BufferedImage renderLogoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        float pad = size * 0.06f;
        float box = size - pad * 2f;
        float arc = size * 0.24f;

        // Background gradient squircle (soft pastel periwinkle-to-mint)
        GradientPaint bgGrad = new GradientPaint(0, 0, new Color(224, 219, 248), size, size, new Color(204, 239, 233));
        g.setPaint(bgGrad);
        g.fill(new RoundRectangle2D.Float(pad, pad, box, box, arc, arc));

        // Subtle pastel border
        g.setStroke(new BasicStroke(Math.max(1f, size * 0.03f)));
        g.setPaint(new GradientPaint(0, 0, ACCENT_SECONDARY, size, size, ACCENT_PRIMARY));
        g.draw(new RoundRectangle2D.Float(pad, pad, box, box, arc, arc));

        // Outer vinyl / resonance ring
        float cx = size / 2f;
        float cy = size / 2f;
        float rOuter = size * 0.31f;
        g.setStroke(new BasicStroke(Math.max(1.4f, size * 0.055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new GradientPaint(cx - rOuter, cy - rOuter, new Color(126, 114, 198), cx + rOuter, cy + rOuter, new Color(76, 166, 156)));
        g.draw(new Arc2D.Float(cx - rOuter, cy - rOuter, rOuter * 2f, rOuter * 2f, 35, 290, Arc2D.OPEN));

        // Three centered equalizer waveform bars
        float barW = Math.max(1.5f, size * 0.075f);
        float gap = size * 0.055f;
        float[] heights = {0.20f, 0.34f, 0.24f};
        float startX = cx - (barW * 3 + gap * 2) / 2f;
        g.setColor(new Color(54, 50, 82));
        for (int i = 0; i < 3; i++) {
            float bh = size * heights[i];
            float bx = startX + i * (barW + gap);
            float by = cy - bh / 2f;
            g.fill(new RoundRectangle2D.Float(bx, by, barW, bh, barW, barW));
        }

        // Small pastel blush dot at gap of arc
        float dotR = Math.max(1.2f, size * 0.048f);
        double rad = Math.toRadians(12);
        float dx = cx + (float) (Math.cos(rad) * rOuter) - dotR;
        float dy = cy - (float) (Math.sin(rad) * rOuter) - dotR;
        g.setColor(ACCENT_PEACH);
        g.fill(new Ellipse2D.Float(dx, dy, dotR * 2, dotR * 2));

        g.dispose();
        return img;
    }

    public static Icon createLogoIcon(int size) {
        return new ImageIcon(renderLogoImage(size));
    }

    public static Icon playIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            GeneralPath p = new GeneralPath();
            p.moveTo(s * 0.28, s * 0.18);
            p.lineTo(s * 0.80, s * 0.50);
            p.lineTo(s * 0.28, s * 0.82);
            p.closePath();
            g.fill(p);
        });
    }

    public static Icon pauseIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            float w = s * 0.20f;
            float h = s * 0.62f;
            float y = s * 0.19f;
            g.fill(new RoundRectangle2D.Float(s * 0.23f, y, w, h, w * 0.4f, w * 0.4f));
            g.fill(new RoundRectangle2D.Float(s * 0.57f, y, w, h, w * 0.4f, w * 0.4f));
        });
    }

    public static Icon stopIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            float box = s * 0.56f;
            float off = (s - box) / 2f;
            g.fill(new RoundRectangle2D.Float(off, off, box, box, s * 0.12f, s * 0.12f));
        });
    }

    public static Icon nextIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            GeneralPath p = new GeneralPath();
            p.moveTo(s * 0.20, s * 0.22);
            p.lineTo(s * 0.62, s * 0.50);
            p.lineTo(s * 0.20, s * 0.78);
            p.closePath();
            g.fill(p);
            g.fill(new RoundRectangle2D.Float(s * 0.68f, s * 0.22f, s * 0.13f, s * 0.56f, 3f, 3f));
        });
    }

    public static Icon previousIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            g.fill(new RoundRectangle2D.Float(s * 0.19f, s * 0.22f, s * 0.13f, s * 0.56f, 3f, 3f));
            GeneralPath p = new GeneralPath();
            p.moveTo(s * 0.80, s * 0.22);
            p.lineTo(s * 0.38, s * 0.50);
            p.lineTo(s * 0.80, s * 0.78);
            p.closePath();
            g.fill(p);
        });
    }

    public static Icon shuffleIcon(int size, Color color) {
        return new VectorIcon(size, color, (g, s) -> {
            g.setStroke(new BasicStroke(Math.max(1.5f, s * 0.10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            GeneralPath p1 = new GeneralPath();
            p1.moveTo(s * 0.16, s * 0.30);
            p1.lineTo(s * 0.36, s * 0.30);
            p1.lineTo(s * 0.62, s * 0.70);
            p1.lineTo(s * 0.82, s * 0.70);
            g.draw(p1);

            GeneralPath p2 = new GeneralPath();
            p2.moveTo(s * 0.16, s * 0.70);
            p2.lineTo(s * 0.36, s * 0.70);
            p2.lineTo(s * 0.62, s * 0.30);
            p2.lineTo(s * 0.82, s * 0.30);
            g.draw(p2);

            // Arrowheads
            drawArrowRight(g, s * 0.84f, s * 0.30f, s * 0.14f);
            drawArrowRight(g, s * 0.84f, s * 0.70f, s * 0.14f);
        });
    }

    public static Icon repeatIcon(int size, Color color, RepeatMode mode) {
        return new VectorIcon(size, color, (g, s) -> {
            g.setStroke(new BasicStroke(Math.max(1.5f, s * 0.10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new RoundRectangle2D.Float(s * 0.18f, s * 0.26f, s * 0.64f, s * 0.48f, s * 0.22f, s * 0.22f));
            drawArrowRight(g, s * 0.56f, s * 0.26f, s * 0.12f);
            if (mode == RepeatMode.REPEAT_ONE) {
                g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, s * 0.34f));
                g.drawString("1", s * 0.42f, s * 0.62f);
            }
        });
    }

    public static Icon volumeIcon(int size, Color color, boolean muted, int percent) {
        return new VectorIcon(size, color, (g, s) -> {
            GeneralPath speaker = new GeneralPath();
            speaker.moveTo(s * 0.15, s * 0.38);
            speaker.lineTo(s * 0.32, s * 0.38);
            speaker.lineTo(s * 0.52, s * 0.20);
            speaker.lineTo(s * 0.52, s * 0.80);
            speaker.lineTo(s * 0.32, s * 0.62);
            speaker.lineTo(s * 0.15, s * 0.62);
            speaker.closePath();
            g.fill(speaker);

            g.setStroke(new BasicStroke(Math.max(1.4f, s * 0.09f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (muted || percent == 0) {
                g.drawLine((int) (s * 0.65), (int) (s * 0.35), (int) (s * 0.86), (int) (s * 0.65));
                g.drawLine((int) (s * 0.86), (int) (s * 0.35), (int) (s * 0.65), (int) (s * 0.65));
            } else {
                g.draw(new Arc2D.Float(s * 0.50f, s * 0.32f, s * 0.22f, s * 0.36f, -55, 110, Arc2D.OPEN));
                if (percent > 50) {
                    g.draw(new Arc2D.Float(s * 0.54f, s * 0.20f, s * 0.32f, s * 0.60f, -55, 110, Arc2D.OPEN));
                }
            }
        });
    }

    private static void drawArrowRight(Graphics2D g, float tipX, float tipY, float r) {
        GeneralPath head = new GeneralPath();
        head.moveTo(tipX - r, tipY - r * 0.7f);
        head.lineTo(tipX, tipY);
        head.lineTo(tipX - r, tipY + r * 0.7f);
        g.draw(head);
    }

    /**
     * Writes a multi-resolution Windows {@code .ico} file containing 16, 32, 48, and 256 px PNG entries.
     */
    public static void writeWindowsIco(File targetIco) throws IOException {
        int[] sizes = {16, 32, 48, 256};
        byte[][] pngEntries = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(renderLogoImage(sizes[i]), "PNG", baos);
            pngEntries[i] = baos.toByteArray();
        }

        if (targetIco.getParentFile() != null) {
            targetIco.getParentFile().mkdirs();
        }

        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(targetIco))) {
            // ICONDIR header (little-endian)
            writeShortLE(out, 0);              // reserved
            writeShortLE(out, 1);              // type = 1 (ICO)
            writeShortLE(out, sizes.length);   // image count

            int offset = 6 + (16 * sizes.length);
            for (int i = 0; i < sizes.length; i++) {
                int s = sizes[i];
                out.writeByte(s >= 256 ? 0 : s); // width (0 means 256)
                out.writeByte(s >= 256 ? 0 : s); // height
                out.writeByte(0);                // color palette
                out.writeByte(0);                // reserved
                writeShortLE(out, 1);            // color planes
                writeShortLE(out, 32);           // bits per pixel
                writeIntLE(out, pngEntries[i].length);
                writeIntLE(out, offset);
                offset += pngEntries[i].length;
            }
            for (byte[] entry : pngEntries) {
                out.write(entry);
            }
        }
    }

    private static void writeShortLE(DataOutputStream out, int v) throws IOException {
        out.writeByte(v & 0xFF);
        out.writeByte((v >> 8) & 0xFF);
    }

    private static void writeIntLE(DataOutputStream out, int v) throws IOException {
        out.writeByte(v & 0xFF);
        out.writeByte((v >> 8) & 0xFF);
        out.writeByte((v >> 16) & 0xFF);
        out.writeByte((v >> 24) & 0xFF);
    }

    @FunctionalInterface
    private interface Painter {
        void paint(Graphics2D g, float size);
    }

    private static final class VectorIcon implements Icon {
        private final int size;
        private final Color color;
        private final Painter painter;

        private VectorIcon(int size, Color color, Painter painter) {
            this.size = size;
            this.color = color;
            this.painter = painter;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            painter.paint(g2, size);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    /**
     * Standalone entry point used at build time to export PNG and ICO brand assets for jpackage/installer.
     */
    public static void main(String[] args) throws IOException {
        File outDir = args.length > 0 ? new File(args[0]) : new File("packaging");
        outDir.mkdirs();
        writeWindowsIco(new File(outDir, "groov.ico"));
        ImageIO.write(renderLogoImage(256), "PNG", new File(outDir, "groov-logo.png"));
        ImageIO.write(renderLogoImage(64), "PNG", new File(outDir, "groov-64.png"));
    }
}
