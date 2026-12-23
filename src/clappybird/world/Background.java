package clappybird.world;

import clappybird.core.Config;
import clappybird.ui.Draw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Parallax scenery: a sunset sky, drifting clouds, two tiling mountain/hill
 * layers and a scrolling meadow ground. Layers are pre-rendered once into
 * images so each frame is just a few blits.
 */
public class Background {
    private static final int W = Config.WIDTH;
    private static final int H = Config.HEIGHT;
    private static final int GROUND_TILE = 96;

    private final BufferedImage sky;
    private final BufferedImage mountains;
    private final BufferedImage hills;
    private final BufferedImage ground;
    private final BufferedImage[] cloudImages = new BufferedImage[3];
    private final double[][] clouds; // x, y, scale, speed, imageIndex

    private double scroll;   // world distance scrolled (pixels at ground speed)
    private double time;

    public Background() {
        sky = makeSky();
        mountains = makeRidge(new Color(150, 120, 190), new Color(120, 96, 168), 300, 110, 3, 7, 11L);
        hills = makeRidge(new Color(96, 170, 120), new Color(70, 140, 100), 470, 60, 2, 5, 29L);
        ground = makeGroundTile();
        Random r = new Random(7);
        for (int i = 0; i < cloudImages.length; i++) cloudImages[i] = makeCloud(r);
        clouds = new double[7][];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = new double[]{r.nextDouble() * W, 40 + r.nextDouble() * 260,
                    0.6 + r.nextDouble() * 0.7, 0.05 + r.nextDouble() * 0.08, r.nextInt(cloudImages.length)};
        }
    }

    /** @param speed ground speed in px/s (use a slow value on menus for gentle drift). */
    public void update(double dt, double speed) {
        time += dt;
        scroll += speed * dt;
        for (double[] c : clouds) {
            c[0] -= (speed * c[3] + 8 * c[2]) * dt;
            double cw = cloudImages[(int) c[4]].getWidth() * c[2];
            if (c[0] < -cw) {
                c[0] = W + Math.random() * 200;
                c[1] = 40 + Math.random() * 260;
            }
        }
    }

    public void renderSky(Graphics2D g) {
        g.drawImage(sky, 0, 0, null);

        // sun with soft glow
        double sx = W * 0.74, sy = 210 + Math.sin(time * 0.3) * 4;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(sx, sy), 190,
                new float[]{0f, 0.35f, 1f},
                new Color[]{new Color(255, 246, 200, 230), new Color(255, 200, 120, 90), new Color(255, 180, 120, 0)}));
        g.fill(new Ellipse2D.Double(sx - 190, sy - 190, 380, 380));
        g.setColor(new Color(255, 236, 170));
        g.fill(new Ellipse2D.Double(sx - 62, sy - 62, 124, 124));

        for (double[] c : clouds) {
            BufferedImage img = cloudImages[(int) c[4]];
            int cw = (int) (img.getWidth() * c[2]), ch = (int) (img.getHeight() * c[2]);
            g.drawImage(img, (int) c[0], (int) c[1], cw, ch, null);
        }

        tile(g, mountains, scroll * 0.12, 0);
        tile(g, hills, scroll * 0.3, 0);
    }

    public void renderGround(Graphics2D g) {
        int off = (int) (scroll % GROUND_TILE);
        for (int x = -off; x < W; x += GROUND_TILE) {
            g.drawImage(ground, x, Config.GROUND_Y, null);
        }
        g.setColor(new Color(60, 110, 50));
        g.fillRect(0, Config.GROUND_Y, W, 3);
    }

    private static void tile(Graphics2D g, BufferedImage img, double offset, int y) {
        int w = img.getWidth();
        int off = (int) (offset % w);
        g.drawImage(img, -off, y, null);
        g.drawImage(img, -off + w, y, null);
    }

    public double getScroll() { return scroll; }

    // ------------------------------------------------------------------ generators

    private static Graphics2D smooth(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }

    private static BufferedImage makeSky() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(img);
        g.setPaint(new GradientPaint(0, 0, new Color(64, 92, 170), 0, H * 0.45f, new Color(146, 140, 214)));
        g.fillRect(0, 0, W, (int) (H * 0.45));
        g.setPaint(new GradientPaint(0, H * 0.45f, new Color(146, 140, 214), 0, H, new Color(255, 182, 150)));
        g.fillRect(0, (int) (H * 0.45), W, H);
        // faint stars at the top
        Random r = new Random(3);
        for (int i = 0; i < 60; i++) {
            int a = 40 + r.nextInt(120);
            g.setColor(new Color(255, 255, 255, a));
            double x = r.nextDouble() * W, y = r.nextDouble() * H * 0.3, s = 1 + r.nextDouble() * 2;
            g.fill(new Ellipse2D.Double(x, y, s, s));
        }
        g.dispose();
        return img;
    }

    /** A tileable ridge silhouette made of sine waves with whole-number periods across W. */
    private static BufferedImage makeRidge(Color top, Color bottom, int baseY, int amp, int f1, int f2, long seed) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(img);
        Random r = new Random(seed);
        double p1 = r.nextDouble() * Math.PI * 2, p2 = r.nextDouble() * Math.PI * 2;
        Path2D path = new Path2D.Double();
        Path2D ridgeLine = new Path2D.Double();
        path.moveTo(0, H);
        for (int x = 0; x <= W; x += 4) {
            double t = x / (double) W * Math.PI * 2;
            double y = baseY - amp * (0.6 * Math.sin(t * f1 + p1) + 0.4 * Math.sin(t * f2 + p2));
            path.lineTo(x, y);
            if (x == 0) ridgeLine.moveTo(x, y); else ridgeLine.lineTo(x, y);
        }
        path.lineTo(W, H);
        path.closePath();
        g.setPaint(new GradientPaint(0, baseY - amp, top, 0, Config.GROUND_Y, bottom));
        g.fill(path);
        g.setStroke(new BasicStroke(3f));
        g.setColor(Draw.lighten(top, 0.2));
        g.draw(ridgeLine); // outline only the crest, so tiles join without seams
        g.dispose();
        return img;
    }

    private static BufferedImage makeGroundTile() {
        int gh = Config.GROUND_HEIGHT;
        BufferedImage img = new BufferedImage(GROUND_TILE, gh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(img);
        // soil
        g.setPaint(new GradientPaint(0, 0, new Color(214, 170, 110), 0, gh, new Color(170, 120, 70)));
        g.fillRect(0, 0, GROUND_TILE, gh);
        // diagonal soil bands (tile-seamless: period divides tile width)
        g.setColor(new Color(190, 140, 86));
        for (int i = -2; i < 4; i++) {
            Path2D band = new Path2D.Double();
            double x0 = i * 48;
            band.moveTo(x0, 26);
            band.lineTo(x0 + 24, 26);
            band.lineTo(x0 + 24 + 40, gh);
            band.lineTo(x0 + 40, gh);
            band.closePath();
            g.fill(band);
        }
        // grass strip
        g.setPaint(new GradientPaint(0, 0, new Color(140, 214, 90), 0, 22, new Color(88, 170, 64)));
        g.fillRect(0, 0, GROUND_TILE, 22);
        g.setColor(new Color(70, 140, 50));
        g.fillRect(0, 20, GROUND_TILE, 4);
        // grass tufts
        g.setColor(new Color(170, 232, 110));
        for (int x = 6; x < GROUND_TILE; x += 16) {
            Path2D tuft = new Path2D.Double();
            tuft.moveTo(x, 10);
            tuft.lineTo(x + 4, 2);
            tuft.lineTo(x + 8, 10);
            tuft.closePath();
            g.fill(tuft);
        }
        // pebbles
        g.setColor(new Color(150, 108, 66));
        g.fill(new Ellipse2D.Double(20, 52, 10, 6));
        g.fill(new Ellipse2D.Double(66, 70, 8, 5));
        g.dispose();
        return img;
    }

    private static BufferedImage makeCloud(Random r) {
        int w = 260, h = 110;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(img);
        int puffs = 5 + r.nextInt(3);
        long seed = r.nextLong();
        for (int pass = 0; pass < 2; pass++) {
            g.setColor(pass == 0 ? new Color(220, 200, 230, 200) : new Color(255, 250, 252, 235));
            Random rr = new Random(seed); // same shape both passes: shadow then highlight
            for (int i = 0; i < puffs; i++) {
                double pw = 60 + rr.nextDouble() * 50;
                double px = 10 + i * (w - 130) / (double) (puffs - 1);
                double py = 20 + rr.nextDouble() * 30;
                double dy = pass == 0 ? 8 : 0;
                g.fill(new Ellipse2D.Double(px, py + dy, pw, Math.min(h - py - dy - 4, pw * 0.8)));
            }
        }
        g.dispose();
        return img;
    }
}
