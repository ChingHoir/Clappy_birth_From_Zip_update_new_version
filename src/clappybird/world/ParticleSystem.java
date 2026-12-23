package clappybird.world;

import clappybird.ui.Draw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Lightweight particles (sparks, feathers, confetti, coin showers) and floating text. */
public class ParticleSystem {
    public enum Kind { SPARK, FEATHER, CONFETTI, COIN }

    private static final class Particle {
        double x, y, vx, vy, life, maxLife, size, rot, vrot, gravity;
        Color color;
        Kind kind;
    }

    private static final class FloatText {
        double x, y, life, maxLife;
        String text;
        Color color;
        int size;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatText> texts = new ArrayList<>();
    private final Random rng = new Random();

    public void clear() {
        particles.clear();
        texts.clear();
    }

    public void emit(Kind kind, double x, double y, int count, Color color, double speed, double life, double size) {
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            double ang = rng.nextDouble() * Math.PI * 2;
            double sp = speed * (0.3 + rng.nextDouble() * 0.7);
            p.x = x;
            p.y = y;
            p.vx = Math.cos(ang) * sp;
            p.vy = Math.sin(ang) * sp - (kind == Kind.COIN || kind == Kind.CONFETTI ? speed * 0.6 : 0);
            p.maxLife = p.life = life * (0.6 + rng.nextDouble() * 0.6);
            p.size = size * (0.6 + rng.nextDouble() * 0.8);
            p.rot = rng.nextDouble() * Math.PI * 2;
            p.vrot = (rng.nextDouble() - 0.5) * 10;
            p.kind = kind;
            p.color = kind == Kind.CONFETTI ? Color.getHSBColor(rng.nextFloat(), 0.75f, 1f) : color;
            switch (kind) {
                case FEATHER: p.gravity = 120; break;
                case SPARK: p.gravity = 0; break;
                default: p.gravity = 900;
            }
            particles.add(p);
        }
    }

    public void text(String s, double x, double y, Color color, int size) {
        FloatText t = new FloatText();
        t.text = s;
        t.x = x;
        t.y = y;
        t.color = color;
        t.size = size;
        t.life = t.maxLife = 0.9;
        texts.add(t);
    }

    public void update(double dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life -= dt;
            if (p.life <= 0) { it.remove(); continue; }
            p.vy += p.gravity * dt;
            if (p.kind == Kind.FEATHER) {
                p.vx *= (1 - dt * 2);
                p.vy = Math.min(p.vy, 70);
                p.x += Math.sin(p.life * 6 + p.rot) * 40 * dt;
            } else if (p.kind == Kind.SPARK) {
                p.vx *= (1 - dt * 4);
                p.vy *= (1 - dt * 4);
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += p.vrot * dt;
        }
        Iterator<FloatText> ti = texts.iterator();
        while (ti.hasNext()) {
            FloatText t = ti.next();
            t.life -= dt;
            t.y -= 60 * dt;
            if (t.life <= 0) ti.remove();
        }
    }

    public void render(Graphics2D g) {
        AffineTransform saved = g.getTransform();
        for (Particle p : particles) {
            double a = Math.max(0, Math.min(1, p.life / p.maxLife * 1.5));
            switch (p.kind) {
                case SPARK:
                    g.setColor(Draw.withAlpha(p.color, a));
                    double s = p.size * (0.4 + 0.6 * a);
                    g.fill(new Ellipse2D.Double(p.x - s / 2, p.y - s / 2, s, s));
                    break;
                case COIN:
                    Draw.coin(g, p.x, p.y, p.size, Math.cos(p.rot));
                    break;
                case FEATHER:
                case CONFETTI:
                    g.translate(p.x, p.y);
                    g.rotate(p.rot);
                    g.setColor(Draw.withAlpha(p.color, a));
                    if (p.kind == Kind.FEATHER) {
                        Path2D f = new Path2D.Double();
                        f.moveTo(-p.size, 0);
                        f.quadTo(0, -p.size * 0.5, p.size, 0);
                        f.quadTo(0, p.size * 0.5, -p.size, 0);
                        g.fill(f);
                    } else {
                        g.fill(new java.awt.geom.Rectangle2D.Double(-p.size / 2, -p.size / 4, p.size, p.size / 2));
                    }
                    g.setTransform(saved);
                    break;
                default:
                    break;
            }
        }
        for (FloatText t : texts) {
            double a = Math.min(1, t.life / t.maxLife * 2);
            g.setFont(Draw.font(t.size));
            Draw.outlined(g, t.text, t.x, t.y, Draw.withAlpha(t.color, a), Draw.withAlpha(new Color(60, 30, 10), a), 3f);
        }
    }

    public boolean isEmpty() {
        return particles.isEmpty() && texts.isEmpty();
    }
}
