package com.groov.player.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Draws the custom pastel GROOV logo for the application window and Windows .ico executable.
 */
public final class AppIcon {

    public static final Color PASTEL_MINT = new Color(110, 196, 184);
    public static final Color PASTEL_LAVENDER = new Color(167, 152, 232);
    public static final Color PASTEL_BLUSH = new Color(242, 178, 178);

    private AppIcon() {
    }

    public static List<Image> getWindowIcons() {
        return List.of(renderLogo(16), renderLogo(32), renderLogo(48), renderLogo(128));
    }

    public static Icon createLogoIcon(int size) {
        return new ImageIcon(renderLogo(size));
    }

    public static BufferedImage renderLogo(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.06f;
        float box = size - pad * 2f;
        float arc = size * 0.24f;

        g.setPaint(new GradientPaint(0, 0, new Color(224, 219, 248), size, size, new Color(204, 239, 233)));
        g.fill(new RoundRectangle2D.Float(pad, pad, box, box, arc, arc));

        g.setStroke(new BasicStroke(Math.max(1f, size * 0.03f)));
        g.setPaint(new GradientPaint(0, 0, PASTEL_LAVENDER, size, size, PASTEL_MINT));
        g.draw(new RoundRectangle2D.Float(pad, pad, box, box, arc, arc));

        float cx = size / 2f;
        float cy = size / 2f;
        float r = size * 0.31f;
        g.setStroke(new BasicStroke(Math.max(1.4f, size * 0.055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new GradientPaint(cx - r, cy - r, new Color(126, 114, 198), cx + r, cy + r, new Color(76, 166, 156)));
        g.draw(new Arc2D.Float(cx - r, cy - r, r * 2f, r * 2f, 35, 290, Arc2D.OPEN));

        float barW = Math.max(1.5f, size * 0.075f);
        float gap = size * 0.055f;
        float[] heights = {0.20f, 0.34f, 0.24f};
        float startX = cx - (barW * 3 + gap * 2) / 2f;
        g.setColor(new Color(54, 50, 82));
        for (int i = 0; i < 3; i++) {
            float bh = size * heights[i];
            g.fill(new RoundRectangle2D.Float(startX + i * (barW + gap), cy - bh / 2f, barW, bh, barW, barW));
        }

        float dotR = Math.max(1.2f, size * 0.048f);
        double rad = Math.toRadians(12);
        g.setColor(PASTEL_BLUSH);
        g.fill(new Ellipse2D.Float(
                cx + (float) (Math.cos(rad) * r) - dotR,
                cy - (float) (Math.sin(rad) * r) - dotR,
                dotR * 2, dotR * 2
        ));

        g.dispose();
        return img;
    }

    public static void writeWindowsIco(File targetIco) throws IOException {
        int[] sizes = {16, 32, 48, 256};
        byte[][] entries = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(renderLogo(sizes[i]), "PNG", baos);
            entries[i] = baos.toByteArray();
        }
        if (targetIco.getParentFile() != null) {
            targetIco.getParentFile().mkdirs();
        }
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(targetIco))) {
            writeShortLE(out, 0);
            writeShortLE(out, 1);
            writeShortLE(out, sizes.length);
            int offset = 6 + 16 * sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                int s = sizes[i];
                out.writeByte(s >= 256 ? 0 : s);
                out.writeByte(s >= 256 ? 0 : s);
                out.writeByte(0);
                out.writeByte(0);
                writeShortLE(out, 1);
                writeShortLE(out, 32);
                writeIntLE(out, entries[i].length);
                writeIntLE(out, offset);
                offset += entries[i].length;
            }
            for (byte[] entry : entries) {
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

    public static void main(String[] args) throws IOException {
        File outDir = args.length > 0 ? new File(args[0]) : new File("packaging");
        outDir.mkdirs();
        writeWindowsIco(new File(outDir, "groov.ico"));
        ImageIO.write(renderLogo(256), "PNG", new File(outDir, "groov-logo.png"));
        ImageIO.write(renderLogo(64), "PNG", new File(outDir, "groov-64.png"));
    }
}
