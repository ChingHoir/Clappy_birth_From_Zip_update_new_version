package clappybird.casino;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;

/**
 * Slot machine symbols with their reel weights and payouts.
 * Payouts are multipliers of the bet: three on the payline pay {@link #triple},
 * exactly two matching anywhere pay {@link #pair}. Expected return ~93%.
 */
public enum SlotSymbol {
    CHERRY("Cherry", 30, 1, 3),
    LEMON("Lemon", 25, 1, 5),
    BELL("Bell", 18, 2, 10),
    STAR("Star", 12, 2, 15),
    GEM("Gem", 9, 3, 25),
    GOLDEN_EGG("Golden Egg", 6, 3, 50);

    public final String displayName;
    public final int weight;
    public final int pair;
    public final int triple;

    SlotSymbol(String displayName, int weight, int pair, int triple) {
        this.displayName = displayName;
        this.weight = weight;
        this.pair = pair;
        this.triple = triple;
    }

    private static final int TOTAL_WEIGHT;
    static {
        int t = 0;
        for (SlotSymbol s : values()) t += s.weight;
        TOTAL_WEIGHT = t;
    }

    public static SlotSymbol random(java.util.Random rng) {
        int r = rng.nextInt(TOTAL_WEIGHT);
        for (SlotSymbol s : values()) {
            r -= s.weight;
            if (r < 0) return s;
        }
        return CHERRY;
    }

    /** Draws the symbol centred at (cx, cy); s is roughly the symbol's height. */
    public void draw(Graphics2D g0, double cx, double cy, double s) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        double k = s / 80.0;
        g.scale(k, k);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (this) {
            case CHERRY: drawCherry(g); break;
            case LEMON: drawLemon(g); break;
            case BELL: drawBell(g); break;
            case STAR: drawStar(g); break;
            case GEM: drawGem(g); break;
            case GOLDEN_EGG: drawEgg(g); break;
            default: break;
        }
        g.dispose();
    }

    private static void drawCherry(Graphics2D g) {
        g.setColor(new Color(60, 140, 50));
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(-16, 14, -10, -14, 6, -30));
        g.draw(new QuadCurve2D.Double(16, 18, 14, -8, 6, -30));
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(6, -30);
        leaf.quadTo(22, -40, 32, -28);
        leaf.quadTo(18, -22, 6, -30);
        g.setColor(new Color(90, 190, 70));
        g.fill(leaf);
        for (double[] c : new double[][]{{-18, 20}, {16, 24}}) {
            Ellipse2D e = new Ellipse2D.Double(c[0] - 17, c[1] - 17, 34, 34);
            g.setPaint(new GradientPaint((float) c[0], (float) (c[1] - 17), new Color(255, 90, 90),
                    (float) c[0], (float) (c[1] + 17), new Color(170, 10, 30)));
            g.fill(e);
            g.setColor(new Color(110, 0, 20));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(e);
            g.setColor(new Color(255, 255, 255, 170));
            g.fill(new Ellipse2D.Double(c[0] - 9, c[1] - 11, 8, 6));
        }
    }

    private static void drawLemon(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(-36, 0);
        p.curveTo(-30, -30, 30, -30, 36, 0);
        p.curveTo(30, 30, -30, 30, -36, 0);
        p.closePath();
        g.setPaint(new GradientPaint(0, -28, new Color(255, 245, 120), 0, 28, new Color(230, 190, 20)));
        g.fill(p);
        g.setColor(new Color(160, 120, 0));
        g.draw(p);
        g.setColor(new Color(255, 255, 255, 150));
        g.fill(new Ellipse2D.Double(-18, -16, 18, 8));
    }

    private static void drawBell(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(-6, -32);
        p.curveTo(-26, -30, -24, 6, -34, 20);
        p.lineTo(34, 20);
        p.curveTo(24, 6, 26, -30, 6, -32);
        p.closePath();
        g.setColor(new Color(180, 110, 10));
        g.fill(new Ellipse2D.Double(-8, 16, 16, 16));
        g.setPaint(new GradientPaint(-30, 0, new Color(255, 230, 110), 30, 0, new Color(214, 140, 10)));
        g.fill(p);
        g.setColor(new Color(140, 84, 0));
        g.draw(p);
        g.fill(new Ellipse2D.Double(-6, -40, 12, 10));
        g.setColor(new Color(255, 255, 255, 140));
        g.fill(new Ellipse2D.Double(-16, -18, 8, 26));
    }

    private static void drawStar(Graphics2D g) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? 38 : 16;
            double a = -Math.PI / 2 + i * Math.PI / 5;
            if (i == 0) p.moveTo(Math.cos(a) * r, Math.sin(a) * r);
            else p.lineTo(Math.cos(a) * r, Math.sin(a) * r);
        }
        p.closePath();
        g.setPaint(new GradientPaint(0, -38, new Color(255, 250, 150), 0, 34, new Color(255, 150, 20)));
        g.fill(p);
        g.setColor(new Color(170, 90, 0));
        g.draw(p);
    }

    private static void drawGem(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(-34, -10);
        p.lineTo(-18, -30);
        p.lineTo(18, -30);
        p.lineTo(34, -10);
        p.lineTo(0, 34);
        p.closePath();
        g.setPaint(new GradientPaint(0, -30, new Color(170, 250, 255), 0, 34, new Color(20, 140, 220)));
        g.fill(p);
        g.setColor(new Color(255, 255, 255, 140));
        Path2D facet = new Path2D.Double();
        facet.moveTo(-18, -30);
        facet.lineTo(-8, -10);
        facet.lineTo(8, -10);
        facet.lineTo(18, -30);
        facet.closePath();
        g.fill(facet);
        g.setColor(new Color(10, 80, 150));
        g.draw(p);
        g.drawLine(-34, -10, 34, -10);
        g.drawLine(-8, -10, 0, 34);
        g.drawLine(8, -10, 0, 34);
    }

    private static void drawEgg(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(0, -38);
        p.curveTo(26, -38, 32, 6, 28, 18);
        p.curveTo(22, 38, -22, 38, -28, 18);
        p.curveTo(-32, 6, -26, -38, 0, -38);
        p.closePath();
        g.setPaint(new GradientPaint(-20, -30, new Color(255, 248, 180), 24, 30, new Color(220, 150, 10)));
        g.fill(p);
        g.setColor(new Color(150, 90, 0));
        g.draw(p);
        g.setColor(new Color(255, 255, 255, 190));
        g.fill(new Ellipse2D.Double(-16, -26, 10, 18));
        // little speckles
        g.setColor(new Color(200, 130, 20, 160));
        g.fill(new Ellipse2D.Double(8, 4, 6, 5));
        g.fill(new Ellipse2D.Double(-6, 16, 5, 4));
        g.fill(new Ellipse2D.Double(14, -14, 4, 4));
    }
}
