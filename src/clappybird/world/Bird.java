package clappybird.world;

import clappybird.core.Config;
import clappybird.data.Skin;
import clappybird.ui.Draw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * The player: a round little bird that claps its wings together over its
 * head to fly. Holds the physics state and knows how to draw any skin.
 */
public class Bird {
    private static final Map<Skin, Image> SKIN_IMAGES = new EnumMap<>(Skin.class);
    private static final Map<Skin, Boolean> MISSING_IMAGES = new EnumMap<>(Skin.class);
    private double x;
    private double y;
    private double vy;
    private double angle;       // radians, + = nose down
    private double clapT;       // 1 right after a flap, decays to 0
    private double time;
    private double hoverTimer;
    private double invulnerable;
    private boolean shield;
    private boolean alive = true;

    public Bird(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void reset(double x, double y) {
        this.x = x;
        this.y = y;
        vy = 0;
        angle = 0;
        clapT = 0;
        invulnerable = 0;
        shield = false;
        alive = true;
    }

    public void flap() {
        if (!alive) return;
        vy = Config.FLAP_VELOCITY;
        clapT = 1;
    }

    /** Full physics step. */
    public void update(double dt) {
        time += dt;
        vy = Math.min(Config.MAX_FALL_SPEED, vy + Config.GRAVITY * dt);
        y += vy * dt;
        double target = vy < 0 ? Math.toRadians(-24) : Math.toRadians(Math.min(85, -24 + vy * 0.16));
        double rate = vy < 0 ? 18 : 5;
        angle += (target - angle) * Math.min(1, dt * rate);
        clapT = Math.max(0, clapT - dt * 4.2);
        invulnerable = Math.max(0, invulnerable - dt);
    }

    /** Gentle bobbing used on the "get ready" screen and menus. */
    public void hover(double dt, double baseY) {
        time += dt;
        y = baseY + Math.sin(time * 3.2) * 10;
        angle = Math.sin(time * 3.2 + 1) * 0.08;
        hoverTimer -= dt;
        if (hoverTimer <= 0) {
            clapT = 1;
            hoverTimer = 0.5;
        }
        clapT = Math.max(0, clapT - dt * 4.2);
    }

    public void render(Graphics2D g, Skin skin) {
        float alpha = 1f;
        if (invulnerable > 0 && ((int) (invulnerable * 14)) % 2 == 0) alpha = 0.35f;
        draw(g, skin, x, y, angle, clapT, time, 1.0, alpha);
        if (shield) drawShield(g, x, y, time);
    }

    // ------------------------------------------------------------------ drawing

    public static void drawShield(Graphics2D g, double x, double y, double t) {
        double r = 36 + Math.sin(t * 6) * 2;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r,
                new float[]{0.6f, 0.92f, 1f},
                new Color[]{new Color(120, 220, 255, 0), new Color(120, 220, 255, 90), new Color(220, 250, 255, 200)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setColor(new Color(255, 255, 255, 160));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Arc2D.Double(x - r + 6, y - r + 6, r * 2 - 12, r * 2 - 12, 100, 60, java.awt.geom.Arc2D.OPEN));
    }

    /**
     * Draws a bird of the given skin.
     * @param clap 0..1 clap animation (1 = just flapped)
     */
    public static void draw(Graphics2D g0, Skin skin, double cx, double cy, double angle,
                            double clap, double time, double scale, float alpha) {
        draw(g0, skin, cx, cy, angle, clap, time, scale, alpha, true);
    }

    /** As above; showBurst=false hides the little impact lines drawn when the wings meet. */
    public static void draw(Graphics2D g0, Skin skin, double cx, double cy, double angle,
                            double clap, double time, double scale, float alpha, boolean showBurst) {
        Graphics2D g = (Graphics2D) g0.create();
        Composite oldComp = g.getComposite();
        float a = alpha;
        if (a < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

        g.translate(cx, cy);
        g.rotate(angle);
        g.scale(scale, scale);
        final double R = 24;

        Image skinImage = imageFor(skin);
        if (skinImage != null) {
            double flutter = 0.28 + 0.16 * Math.sin(time * 11.0);
            double wingLift = Math.max(clapCurve(clap), flutter);
            drawSpriteWing(g, skin, wingLift, false);
            drawScarfTail(g, skin, time, wingLift);
            double width = R * 4.6;
            double height = width * skinImage.getHeight(null) / skinImage.getWidth(null);
            g.drawImage(skinImage, (int) Math.round(-width / 2), (int) Math.round(-height / 2),
                    (int) Math.round(width), (int) Math.round(height), null);
            drawSpriteWing(g, skin, wingLift, true);
            drawBlink(g, skin, time);
            drawScarfKnot(g, skin, time);
            g.setComposite(oldComp);
            g.dispose();
            return;
        }

        Color body = skin.body, wing = skin.wing;

        // wing pose: rest = drooping back, clap = both wings raised and meeting overhead
        double flutter = Math.sin(time * 9) * 0.08;
        double raise = clapCurve(clap);
        double backAngle = Math.toRadians(-20) + raise * Math.toRadians(135) + flutter;
        double frontAngle = Math.toRadians(-32) + raise * Math.toRadians(147) + flutter;

        // tail feathers
        g.setColor(Draw.darken(wing, 0.1));
        Path2D tail = new Path2D.Double();
        tail.moveTo(-R * 0.8, -R * 0.1);
        tail.lineTo(-R * 1.55, -R * 0.55);
        tail.lineTo(-R * 1.35, -R * 0.05);
        tail.lineTo(-R * 1.6, R * 0.35);
        tail.lineTo(-R * 0.8, R * 0.25);
        tail.closePath();
        g.fill(tail);

        // back wing (behind body)
        drawWing(g, Draw.darken(wing, 0.25), -R * 0.05, -R * 0.15, backAngle, R);

        // body
        Ellipse2D bodyShape = new Ellipse2D.Double(-R, -R, R * 2, R * 2);
        g.setPaint(new GradientPaint(0, (float) -R, Draw.lighten(body, 0.25), 0, (float) R, Draw.darken(body, 0.18)));
        g.fill(bodyShape);
        g.setColor(skin.belly);
        g.fill(new Ellipse2D.Double(-R * 0.35, R * 0.0, R * 1.2, R * 0.9));

        // crest
        g.setColor(Draw.darken(body, 0.2));
        Path2D crest = new Path2D.Double();
        crest.moveTo(-R * 0.2, -R * 0.9);
        crest.quadTo(-R * 0.1, -R * 1.55, R * 0.25, -R * 1.45);
        crest.quadTo(R * 0.05, -R * 1.2, R * 0.2, -R * 0.92);
        crest.closePath();
        g.fill(crest);

        g.setStroke(new BasicStroke(2.5f));
        g.setColor(Draw.darken(body, 0.45));
        g.draw(bodyShape);

        // eye
        double ex = R * 0.38, ey = -R * 0.32;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(ex - R * 0.36, ey - R * 0.38, R * 0.72, R * 0.76));
        g.setColor(new Color(30, 30, 40));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Ellipse2D.Double(ex - R * 0.36, ey - R * 0.38, R * 0.72, R * 0.76));
        double blink = (time % 3.7) < 0.12 ? 0.15 : 1.0;
        g.fill(new Ellipse2D.Double(ex - R * 0.03, ey - R * 0.2 * blink, R * 0.3, R * 0.4 * blink));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(ex + R * 0.1, ey - R * 0.16, R * 0.1, R * 0.1));

        // cheek
        g.setColor(new Color(255, 120, 140, 110));
        g.fill(new Ellipse2D.Double(R * 0.2, R * 0.08, R * 0.38, R * 0.24));

        // beak (two-part, opens a little during the clap)
        double open = raise * R * 0.12;
        g.setColor(skin.beak);
        Path2D upper = new Path2D.Double();
        upper.moveTo(R * 0.72, -R * 0.12);
        upper.lineTo(R * 1.42, R * 0.04 - open * 0.3);
        upper.lineTo(R * 0.76, R * 0.16);
        upper.closePath();
        g.fill(upper);
        g.setColor(Draw.darken(skin.beak, 0.2));
        Path2D lower = new Path2D.Double();
        lower.moveTo(R * 0.76, R * 0.16);
        lower.lineTo(R * 1.25, R * 0.18 + open);
        lower.lineTo(R * 0.7, R * 0.36);
        lower.closePath();
        g.fill(lower);

        // front wing
        drawWing(g, wing, -R * 0.2, R * 0.05, frontAngle, R);

        // clap burst: little impact lines where the wingtips meet
        if (showBurst && clap > 0.45 && clap < 0.95) {
            double k = (0.95 - clap) / 0.5;
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, (int) (230 * (1 - k))));
            double bx = R * 0.55, by = -R * 1.6;
            for (int i = -2; i <= 2; i++) {
                double ang = -Math.PI / 2 + i * 0.45;
                double r0 = R * (0.3 + k * 0.3), r1 = R * (0.6 + k * 0.5);
                g.draw(new Line2D.Double(bx + Math.cos(ang) * r0, by + Math.sin(ang) * r0,
                        bx + Math.cos(ang) * r1, by + Math.sin(ang) * r1));
            }
        }

        g.setComposite(oldComp);
        g.dispose();
    }

    /** Adds a moving feather wing in front of and behind illustrated skin sprites. */
    private static void drawSpriteWing(Graphics2D g0, Skin skin, double lift, boolean front) {
        Graphics2D g = (Graphics2D) g0.create();
        double pivotX = front ? -3 : -9;
        double pivotY = front ? 2 : -1;
        g.translate(pivotX, pivotY);
        double sweep = front ? -0.15 - lift * 0.95 : 0.22 - lift * 1.12;
        g.rotate(sweep);

        Color feather = front ? skin.wing : Draw.darken(skin.wing, 0.22);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, front ? 0.92f : 0.78f));
        Path2D wing = new Path2D.Double();
        wing.moveTo(-3, -5);
        wing.curveTo(-20, -28, -43, -26, -48, -7);
        wing.curveTo(-51, 6, -37, 16, -20, 13);
        wing.curveTo(-12, 11, -5, 7, -1, 3);
        wing.closePath();
        g.setPaint(new GradientPaint(-24, -22, Draw.lighten(feather, 0.2), -24, 15, Draw.darken(feather, 0.16)));
        g.fill(wing);
        g.setColor(Draw.darken(feather, 0.45));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(wing);

        // Three simple feather lines make the motion legible even at game scale.
        g.setColor(Draw.withAlpha(Color.WHITE, 0.24));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double y = -9 + i * 8;
            g.draw(new Line2D.Double(-10, y, -37 + i * 3, y - 5));
        }
        g.dispose();
    }

    /** A small cloth scarf that moves independently from the body while the bird flies. */
    private static void drawScarfTail(Graphics2D g, Skin skin, double time, double lift) {
        double wave = Math.sin(time * 9.0) * 5 + lift * 8;
        Color cloth = scarfColor(skin);
        Path2D tail = new Path2D.Double();
        tail.moveTo(8, 10);
        tail.curveTo(-8, 8, -20, 12 + wave, -38, 8 + wave * 0.55);
        tail.lineTo(-29, 18 + wave * 0.65);
        tail.curveTo(-14, 16, -4, 18, 10, 16);
        tail.closePath();
        g.setColor(Draw.darken(cloth, 0.16));
        g.fill(tail);
        g.setColor(Draw.darken(cloth, 0.5));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(tail);
    }

    private static void drawScarfKnot(Graphics2D g, Skin skin, double time) {
        Color cloth = scarfColor(skin);
        g.setColor(cloth);
        g.fill(new java.awt.geom.RoundRectangle2D.Double(-5, 7, 29, 8, 5, 5));
        g.setColor(Draw.darken(cloth, 0.45));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new java.awt.geom.RoundRectangle2D.Double(-5, 7, 29, 8, 5, 5));
        g.setColor(Draw.lighten(cloth, 0.35));
        g.fill(new Ellipse2D.Double(1, 8, 7, 7));
        double knotBob = Math.sin(time * 8.0) * 1.5;
        g.setColor(cloth);
        g.fill(new Ellipse2D.Double(-8, 10 + knotBob, 10, 9));
    }

    /** A brief eyelid line; the illustrated sprite already contains its own eye. */
    private static void drawBlink(Graphics2D g, Skin skin, double time) {
        double phase = time % 3.4;
        if (phase >= 0.11) return;
        double ex = 18, ey = -9;
        g.setColor(Draw.darken(skin.body, 0.5));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(ex - 6, ey, ex + 6, ey));
    }

    private static Color scarfColor(Skin skin) {
        float hue = (skin.ordinal() * 0.13f + 0.03f) % 1f;
        return Color.getHSBColor(hue, 0.76f, 1f);
    }

    /** Loads a skin from either a local assets folder or the packaged JAR. */
    private static Image imageFor(Skin skin) {
        if (SKIN_IMAGES.containsKey(skin)) return SKIN_IMAGES.get(skin);
        if (MISSING_IMAGES.containsKey(skin)) return null;
        try {
            File file = new File("assets", skin.assetFile);
            Image image;
            if (file.isFile()) {
                image = ImageIO.read(file);
            } else {
                URL url = Bird.class.getResource("/assets/" + skin.assetFile);
                image = url == null ? null : ImageIO.read(url);
            }
            if (image != null) {
                SKIN_IMAGES.put(skin, image);
                return image;
            }
        } catch (IOException ignored) {
            // The procedural fallback below keeps the game playable without assets.
        }
        MISSING_IMAGES.put(skin, true);
        return null;
    }

    /** Maps the decaying clap timer to a raise amount: quick swing up, slower settle. */
    private static double clapCurve(double clap) {
        if (clap <= 0) return 0;
        double t = 1 - clap; // 0 at the flap
        if (t < 0.3) return Math.sin(t / 0.3 * Math.PI / 2);
        return Math.max(0, 1 - (t - 0.3) / 0.7);
    }

    private static void drawWing(Graphics2D g0, Color c, double px, double py, double ang, double R) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(px, py);
        g.rotate(ang + Math.PI); // wing extends backwards from the pivot
        Path2D w = new Path2D.Double();
        w.moveTo(0, -R * 0.28);
        w.curveTo(R * 0.6, -R * 0.45, R * 1.3, -R * 0.2, R * 1.35, R * 0.05);
        w.curveTo(R * 1.0, R * 0.12, R * 1.1, R * 0.3, R * 0.75, R * 0.3);
        w.curveTo(R * 0.6, R * 0.45, R * 0.2, R * 0.35, 0, R * 0.25);
        w.closePath();
        g.setPaint(new GradientPaint(0, (float) (-R * 0.3), Draw.lighten(c, 0.2), 0, (float) (R * 0.3), Draw.darken(c, 0.15)));
        g.fill(w);
        g.setStroke(new BasicStroke(2f));
        g.setColor(Draw.darken(c, 0.4));
        g.draw(w);
        g.dispose();
    }

    // ------------------------------------------------------------------ accessors

    public double getX() { return x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
    public double getVy() { return vy; }
    public void setVy(double vy) { this.vy = vy; }
    public double getRadius() { return Config.BIRD_RADIUS; }
    public boolean isAlive() { return alive; }
    public void kill() { alive = false; clapT = 0; }
    public boolean hasShield() { return shield; }
    public void setShield(boolean s) { shield = s; }
    public boolean isInvulnerable() { return invulnerable > 0; }
    public void setInvulnerable(double seconds) { invulnerable = seconds; }
}
