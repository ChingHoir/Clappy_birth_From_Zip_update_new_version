package clappybird.world;

import clappybird.core.Config;
import clappybird.ui.Draw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** A spinning collectible coin. Pulled toward the bird when the magnet upgrade is owned. */
public class Coin {
    private double x;
    private double y;
    private final double baseY;
    private double spin;
    private boolean collected;
    private boolean magnetized;

    public Coin(double x, double y) {
        this.x = x;
        this.y = y;
        this.baseY = y;
        this.spin = Math.random() * Math.PI * 2;
    }

    public void update(double dt, double speed, Bird bird, double magnetRadius) {
        spin += dt * 5;
        double dx = bird.getX() - x, dy = bird.getY() - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (bird.isAlive() && (magnetized || (magnetRadius > 0 && dist < magnetRadius))) {
            magnetized = true;
            double pull = 900 * dt;
            if (dist > 1) {
                x += dx / dist * Math.min(dist, pull);
                y += dy / dist * Math.min(dist, pull);
            }
            x -= speed * dt * 0.3;
        } else {
            x -= speed * dt;
            y = baseY + Math.sin(spin * 0.5) * 5;
        }
    }

    public boolean touches(Bird bird) {
        double dx = bird.getX() - x, dy = bird.getY() - y;
        double r = bird.getRadius() + Config.COIN_RADIUS + 4;
        return dx * dx + dy * dy < r * r;
    }

    public void render(Graphics2D g) {
        if (magnetized) {
            g.setColor(new Color(255, 240, 120, 70));
            double r = Config.COIN_RADIUS + 8;
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }
        Draw.coin(g, x, y, Config.COIN_RADIUS, Math.cos(spin));
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isCollected() { return collected; }
    public void collect() { collected = true; }
    public boolean isOffScreen() { return x < -40; }
}
