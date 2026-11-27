package com.cadence.player.ui;

import com.cadence.player.model.PlaybackState;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;

/**
 * Custom-painted Now Playing panel featuring embedded album artwork (or an animated vinyl emblem)
 * paired with a live 16-band equalizer spectrum visualizer.
 */
public class VisualizerPanel extends JPanel {

    private final float[] bands = new float[16];
    private final Timer animationTimer;

    private BufferedImage albumArtImage;
    private PlaybackState playbackState = PlaybackState.STOPPED;
    private double vinylAngleRadians = 0.0;
    private boolean darkTheme = false;

    public VisualizerPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(260, 290));
        setMinimumSize(new Dimension(220, 240));

        animationTimer = new Timer(33, e -> {
            if (playbackState == PlaybackState.PLAYING) {
                vinylAngleRadians = (vinylAngleRadians + 0.035) % (Math.PI * 2.0);
                repaint();
            } else {
                boolean anyNonZero = false;
                for (int i = 0; i < bands.length; i++) {
                    if (bands[i] > 0.01f) {
                        bands[i] *= 0.80f;
                        anyNonZero = true;
                    } else {
                        bands[i] = 0f;
                    }
                }
                if (anyNonZero) {
                    repaint();
                }
            }
        });
        animationTimer.start();
    }

    public void setAlbumArt(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            this.albumArtImage = null;
        } else {
            try {
                this.albumArtImage = ImageIO.read(new ByteArrayInputStream(bytes));
            } catch (Exception e) {
                this.albumArtImage = null;
            }
        }
        repaint();
    }

    public void setPlaybackState(PlaybackState state) {
        this.playbackState = state != null ? state : PlaybackState.STOPPED;
        repaint();
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
        repaint();
    }

    public void updateSpectrum(float[] newBands) {
        if (newBands == null) {
            Arrays.fill(bands, 0f);
        } else {
            int len = Math.min(bands.length, newBands.length);
            for (int i = 0; i < len; i++) {
                bands[i] = Math.max(0f, Math.min(1f, newBands[i]));
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();
        int eqHeight = 64;
        int artSize = Math.min(w - 24, h - eqHeight - 28);
        artSize = Math.max(96, artSize);

        int artX = (w - artSize) / 2;
        int artY = 10;

        // Soft pastel card backdrop
        Color gradStart = darkTheme ? new Color(46, 42, 68) : new Color(236, 230, 250);
        Color gradEnd = darkTheme ? new Color(36, 52, 60) : new Color(216, 242, 237);
        g2.setPaint(new GradientPaint(artX, artY, gradStart, artX + artSize, artY + artSize, gradEnd));
        g2.fill(new RoundRectangle2D.Float(artX, artY, artSize, artSize, 22, 22));

        if (albumArtImage != null) {
            RoundRectangle2D clip = new RoundRectangle2D.Float(artX, artY, artSize, artSize, 22, 22);
            g2.setClip(clip);
            Image scaled = albumArtImage.getScaledInstance(artSize, artSize, Image.SCALE_SMOOTH);
            g2.drawImage(scaled, artX, artY, artSize, artSize, null);
            g2.setClip(null);
        } else {
            drawVinylDisc(g2, artX, artY, artSize);
        }

        // Subtle pastel frame border
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(darkTheme ? new Color(255, 255, 255, 40) : new Color(167, 152, 232, 95));
        g2.draw(new RoundRectangle2D.Float(artX, artY, artSize, artSize, 22, 22));

        // 16-band equalizer bars underneath
        int eqTop = artY + artSize + 14;
        int eqW = Math.min(w - 24, artSize + 16);
        int eqX = (w - eqW) / 2;
        int barCount = bands.length;
        float gap = 4f;
        float barW = (eqW - gap * (barCount - 1)) / barCount;

        for (int i = 0; i < barCount; i++) {
            float level = Math.max(0.08f, bands[i]);
            float barH = level * (eqHeight - 8);
            float bx = eqX + i * (barW + gap);
            float by = eqTop + (eqHeight - barH);

            float t = i / (float) (barCount - 1);
            Color barColor = t < 0.5f
                    ? interpolate(BrandAssets.ACCENT_PRIMARY, BrandAssets.ACCENT_SECONDARY, t * 2f)
                    : interpolate(BrandAssets.ACCENT_SECONDARY, BrandAssets.ACCENT_PEACH, (t - 0.5f) * 2f);
            g2.setColor(new Color(barColor.getRed(), barColor.getGreen(), barColor.getBlue(), darkTheme ? 48 : 65));
            g2.fill(new RoundRectangle2D.Float(bx, eqTop + 6, barW, eqHeight - 6, barW, barW));

            g2.setColor(barColor);
            g2.fill(new RoundRectangle2D.Float(bx, by, barW, barH, barW, barW));
        }

        g2.dispose();
    }

    private void drawVinylDisc(Graphics2D g2, int x, int y, int size) {
        double cx = x + size / 2.0;
        double cy = y + size / 2.0;
        double radius = size * 0.38;

        Graphics2D rot = (Graphics2D) g2.create();
        rot.rotate(vinylAngleRadians, cx, cy);

        // Outer disc (muted slate-lavender)
        Color discStart = darkTheme ? new Color(30, 29, 44) : new Color(56, 52, 78);
        Color discEnd = darkTheme ? new Color(54, 52, 76) : new Color(84, 78, 114);
        rot.setPaint(new GradientPaint(
                (float) (cx - radius), (float) (cy - radius), discStart,
                (float) (cx + radius), (float) (cy + radius), discEnd
        ));
        rot.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));

        // Grooves
        rot.setColor(new Color(255, 255, 255, 26));
        rot.setStroke(new BasicStroke(1.0f));
        for (double f : new double[]{0.86, 0.72, 0.58}) {
            double r = radius * f;
            rot.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }

        // Soft pastel sheen wedge so rotation is visible
        rot.setColor(new Color(158, 224, 214, 65));
        rot.fillArc((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2), 20, 35);
        rot.fillArc((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2), 200, 35);

        // Center pastel gradient label
        double labelR = radius * 0.36;
        rot.setPaint(new GradientPaint(
                (float) (cx - labelR), (float) (cy - labelR), BrandAssets.ACCENT_PEACH,
                (float) (cx + labelR), (float) (cy + labelR), BrandAssets.ACCENT_SECONDARY
        ));
        rot.fill(new Ellipse2D.Double(cx - labelR, cy - labelR, labelR * 2, labelR * 2));

        // Center spindle hole
        double holeR = radius * 0.08;
        rot.setColor(darkTheme ? new Color(28, 26, 40) : new Color(245, 240, 252));
        rot.fill(new Ellipse2D.Double(cx - holeR, cy - holeR, holeR * 2, holeR * 2));

        rot.dispose();
    }

    private static Color interpolate(Color c1, Color c2, float t) {
        int r = Math.round(c1.getRed() + (c2.getRed() - c1.getRed()) * t);
        int g = Math.round(c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t);
        int b = Math.round(c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t);
        return new Color(r, g, b);
    }
}
