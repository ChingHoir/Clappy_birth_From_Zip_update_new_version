package clappybird.world;

import clappybird.core.Config;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * A pair of carved sandstone columns with a gap between them. Later in a
 * run some pillars drift up and down. Textures are generated once and shared.
 */
public class Pillar {
    private static final int W = (int) Config.PILLAR_WIDTH;
    private static final int CAP_H = 34;
    private static final int CAP_OVERHANG = 12;
    private static final BufferedImage SHAFT = makeShaft();
    private static final BufferedImage CAP = makeCap();

    private double x;
    private final double baseGapY;
    private double gapY;
    private final double gap;
    private final double moveAmp;
    private final double moveSpeed;
    private double phase;
    private boolean scored;

    public Pillar(double x, double gapY, double gap, double moveAmp, double moveSpeed, double phase) {
        this.x = x;
        this.baseGapY = gapY;
        this.gapY = gapY;
        this.gap = gap;
        this.moveAmp = moveAmp;
        this.moveSpeed = moveSpeed;
        this.phase = phase;
    }

    public void update(double dt, double speed) {
        x -= speed * dt;
        if (moveAmp > 0) {
            phase += dt * moveSpeed;
            gapY = baseGapY + Math.sin(phase) * moveAmp;
        }
    }

    public double gapTop() { return gapY - gap / 2; }
    public double gapBottom() { return gapY + gap / 2; }

    public boolean collides(double cx, double cy, double r) {
        double top = gapTop(), bottom = gapBottom();
        // shafts
        if (circleRect(cx, cy, r, x, -200, W, top + 200)) return true;
        if (circleRect(cx, cy, r, x, bottom, W, Config.GROUND_Y - bottom)) return true;
        // overhanging caps
        if (circleRect(cx, cy, r, x - CAP_OVERHANG / 2.0, top - CAP_H, W + CAP_OVERHANG, CAP_H)) return true;
        return circleRect(cx, cy, r, x - CAP_OVERHANG / 2.0, bottom, W + CAP_OVERHANG, CAP_H);
    }

    private static boolean circleRect(double cx, double cy, double r, double rx, double ry, double rw, double rh) {
        double nx = Math.max(rx, Math.min(cx, rx + rw));
        double ny = Math.max(ry, Math.min(cy, ry + rh));
        double dx = cx - nx, dy = cy - ny;
        return dx * dx + dy * dy < r * r;
    }

    public void render(Graphics2D g) {
        int ix = (int) Math.round(x);
        int top = (int) Math.round(gapTop());
        int bottom = (int) Math.round(gapBottom());

        // top column: shaft hanging down to the cap
        int shaftH = top - CAP_H;
        if (shaftH > 0) g.drawImage(SHAFT, ix, 0, ix + W, shaftH, 0, SHAFT.getHeight() - shaftH, W, SHAFT.getHeight(), null);
        g.drawImage(CAP, ix - CAP_OVERHANG / 2, top - CAP_H, null);

        // bottom column
        g.drawImage(CAP, ix - CAP_OVERHANG / 2, bottom, null);
        int bh = Config.GROUND_Y - (bottom + CAP_H);
        if (bh > 0) g.drawImage(SHAFT, ix, bottom + CAP_H, ix + W, Config.GROUND_Y, 0, 0, W, bh, null);

        // drifting pillars glow faintly so the player can read them
        if (moveAmp > 0) {
            g.setColor(new Color(140, 230, 255, 70));
            g.setStroke(new BasicStroke(3f));
            g.drawRect(ix - CAP_OVERHANG / 2, top - CAP_H, W + CAP_OVERHANG, CAP_H);
            g.drawRect(ix - CAP_OVERHANG / 2, bottom, W + CAP_OVERHANG, CAP_H);
        }
    }

    public double getX() { return x; }
    public double getWidth() { return W; }
    public double getGapY() { return gapY; }
    public boolean isScored() { return scored; }
    public void setScored(boolean s) { scored = s; }
    public boolean isOffScreen() { return x + W + CAP_OVERHANG < 0; }

    // ------------------------------------------------------------------ textures

    private static BufferedImage makeShaft() {
        int h = Config.HEIGHT;
        BufferedImage img = new BufferedImage(W, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // rounded-column shading across the width
        Color light = new Color(240, 204, 150), mid = new Color(214, 166, 108), dark = new Color(160, 112, 66);
        g.setPaint(new GradientPaint(0, 0, mid, W * 0.35f, 0, light, false));
        g.fillRect(0, 0, (int) (W * 0.35), h);
        g.setPaint(new GradientPaint(W * 0.35f, 0, light, W, 0, dark, false));
        g.fillRect((int) (W * 0.35), 0, W - (int) (W * 0.35), h);
        // flutes
        for (int i = 1; i < 5; i++) {
            int fx = i * W / 5;
            g.setColor(new Color(130, 88, 50, 110));
            g.fillRect(fx - 2, 0, 3, h);
            g.setColor(new Color(255, 236, 200, 80));
            g.fillRect(fx + 1, 0, 2, h);
        }
        // stone block seams
        for (int y = 60; y < h; y += 90) {
            g.setColor(new Color(130, 88, 50, 120));
            g.fillRect(0, y, W, 3);
            g.setColor(new Color(255, 236, 200, 70));
            g.fillRect(0, y + 3, W, 2);
        }
        // a few moss patches
        g.setColor(new Color(110, 170, 80, 150));
        g.fill(new Ellipse2D.Double(8, 150, 26, 14));
        g.fill(new Ellipse2D.Double(60, 410, 30, 12));
        g.fill(new Ellipse2D.Double(30, 620, 22, 10));
        g.setColor(new Color(110, 74, 40));
        g.setStroke(new BasicStroke(3f));
        g.drawLine(1, 0, 1, h);
        g.drawLine(W - 2, 0, W - 2, h);
        g.dispose();
        return img;
    }

    private static BufferedImage makeCap() {
        int cw = W + CAP_OVERHANG;
        BufferedImage img = new BufferedImage(cw, CAP_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D r = new RoundRectangle2D.Double(1.5, 1.5, cw - 3, CAP_H - 3, 10, 10);
        g.setPaint(new GradientPaint(0, 0, new Color(250, 220, 170), cw, 0, new Color(176, 124, 74)));
        g.fill(r);
        g.setColor(new Color(255, 244, 214, 150));
        g.fillRect(6, 6, cw - 12, 4);
        g.setColor(new Color(130, 88, 50, 140));
        g.fillRect(6, CAP_H - 10, cw - 12, 3);
        // carved diamond ornament
        g.setColor(new Color(190, 60, 60));
        int mx = cw / 2, my = CAP_H / 2;
        g.fillPolygon(new int[]{mx - 9, mx, mx + 9, mx}, new int[]{my, my - 8, my, my + 8}, 4);
        g.setColor(new Color(120, 80, 44));
        g.setStroke(new BasicStroke(3f));
        g.draw(r);
        g.dispose();
        return img;
    }
}
