package clappybird.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.font.GlyphVector;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.Shape;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Drawing helpers: fonts, outlined text, panels, coin and magnet icons, colour maths. */
public final class Draw {
    private Draw() {}

    private static final String FAMILY = pickFamily();
    private static final Map<Integer, Font> FONTS = new HashMap<>();

    private static String pickFamily() {
        Set<String> names = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Arial Rounded MT Bold", "Segoe UI Black", "Verdana", "Arial"}) {
            if (names.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size) {
        return FONTS.computeIfAbsent(size, s -> new Font(FAMILY, Font.BOLD, s));
    }

    /** Draws text centered on (cx, cy) with a soft drop shadow. */
    public static void textCentered(Graphics2D g, String s, double cx, double cy, Color c) {
        FontMetrics fm = g.getFontMetrics();
        float tx = (float) (cx - fm.stringWidth(s) / 2.0);
        float ty = (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0);
        g.setColor(new Color(0, 0, 0, 90));
        g.drawString(s, tx + 2, ty + 3);
        g.setColor(c);
        g.drawString(s, tx, ty);
    }

    /** Draws text left-aligned at baseline (x, y) with shadow. */
    public static void text(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(new Color(0, 0, 0, 90));
        g.drawString(s, (float) x + 2, (float) y + 3);
        g.setColor(c);
        g.drawString(s, (float) x, (float) y);
    }

    /** Big outlined text, centered on cx with baseline-centre at cy. */
    public static void outlined(Graphics2D g, String s, double cx, double cy, Color fill, Color outline, float stroke) {
        FontMetrics fm = g.getFontMetrics();
        GlyphVector gv = g.getFont().createGlyphVector(g.getFontRenderContext(), s);
        float tx = (float) (cx - fm.stringWidth(s) / 2.0);
        float ty = (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0);
        Shape shape = gv.getOutline(tx, ty);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(0, stroke * 0.9);
        g2.setColor(new Color(0, 0, 0, 80));
        g2.setStroke(new BasicStroke(stroke * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shape);
        g2.dispose();
        g.setStroke(new BasicStroke(stroke * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(outline);
        g.draw(shape);
        g.setColor(fill);
        g.fill(shape);
    }

    public static int textWidth(Graphics2D g, String s) {
        return g.getFontMetrics().stringWidth(s);
    }

    /** Translucent rounded panel. */
    public static void panel(Graphics2D g, double x, double y, double w, double h, Color c) {
        RoundRectangle2D r = new RoundRectangle2D.Double(x, y, w, h, 30, 30);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new RoundRectangle2D.Double(x + 4, y + 7, w, h, 30, 30));
        g.setPaint(new GradientPaint((float) x, (float) y, lighten(c, 0.12), (float) x, (float) (y + h), c));
        g.fill(r);
        g.setStroke(new BasicStroke(4f));
        g.setColor(darken(c, 0.4));
        g.draw(r);
    }

    /** A gold coin. squash (0..1) narrows it horizontally for the spin effect. */
    public static void coin(Graphics2D g, double cx, double cy, double r, double squash) {
        double w = Math.max(0.12, Math.abs(squash)) * r;
        Ellipse2D outer = new Ellipse2D.Double(cx - w, cy - r, w * 2, r * 2);
        g.setColor(new Color(176, 112, 10));
        g.fill(new Ellipse2D.Double(cx - w + 1.5, cy - r + 2, w * 2, r * 2));
        g.setPaint(new GradientPaint((float) cx, (float) (cy - r), new Color(255, 236, 120),
                (float) cx, (float) (cy + r), new Color(232, 160, 20)));
        g.fill(outer);
        g.setStroke(new BasicStroke((float) Math.max(1.5, r * 0.12)));
        g.setColor(new Color(150, 92, 6));
        g.draw(outer);
        if (Math.abs(squash) > 0.35) {
            double iw = w * 0.62, ir = r * 0.62;
            g.setColor(new Color(255, 214, 70));
            g.fill(new Ellipse2D.Double(cx - iw, cy - ir, iw * 2, ir * 2));
            g.setColor(new Color(190, 120, 10));
            g.draw(new Ellipse2D.Double(cx - iw, cy - ir, iw * 2, ir * 2));
        }
        g.setColor(new Color(255, 255, 255, 160));
        g.fill(new Ellipse2D.Double(cx - w * 0.5, cy - r * 0.7, w * 0.45, r * 0.4));
    }

    /** Horseshoe magnet icon, centred on (cx, cy). */
    public static void magnet(Graphics2D g0, double cx, double cy, double scale) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(220, 50, 60));
        g.draw(new Arc2D.Double(-18, -20, 36, 36, 180, 180, Arc2D.OPEN));
        g.drawLine(-18, -2, -18, -16);
        g.drawLine(18, -2, 18, -16);
        g.setColor(new Color(220, 225, 235));
        g.drawLine(-18, -16, -18, -24);
        g.drawLine(18, -16, 18, -24);
        g.dispose();
    }

    /** Coin icon followed by an amount, left aligned at (x, centreY). */
    public static void coinCounter(Graphics2D g, double x, double cy, int amount, int size) {
        coin(g, x + size * 0.5, cy, size * 0.5, 1);
        g.setFont(font((int) (size * 0.9)));
        FontMetrics fm = g.getFontMetrics();
        text(g, String.valueOf(amount), x + size * 1.25, cy + (fm.getAscent() - fm.getDescent()) / 2.0,
                new Color(255, 240, 160));
    }

    public static Color lighten(Color c, double amt) {
        return new Color(
                clamp((int) (c.getRed() + (255 - c.getRed()) * amt)),
                clamp((int) (c.getGreen() + (255 - c.getGreen()) * amt)),
                clamp((int) (c.getBlue() + (255 - c.getBlue()) * amt)),
                c.getAlpha());
    }

    public static Color darken(Color c, double amt) {
        return new Color(
                clamp((int) (c.getRed() * (1 - amt))),
                clamp((int) (c.getGreen() * (1 - amt))),
                clamp((int) (c.getBlue() * (1 - amt))),
                c.getAlpha());
    }

    public static Color withAlpha(Color c, double alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), clamp((int) (alpha * 255)));
    }

    public static Color lerp(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                clamp((int) (a.getRed() + (b.getRed() - a.getRed()) * t)),
                clamp((int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t)),
                clamp((int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t)),
                clamp((int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t)));
    }

    public static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
