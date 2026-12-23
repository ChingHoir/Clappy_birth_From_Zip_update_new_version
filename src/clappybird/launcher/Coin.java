package clappybird.launcher;

import clappybird.ui.Draw;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;

/**
 * A coin floating in a pipe gap in the classic mode. It scrolls with the pipes and is
 * {@link #SIZE} pixels across. Without an image it is drawn as a spinning gold coin.
 */
public class Coin {
    public static final int SIZE = 50;

    private int x;
    private final int y;
    private final Image image;

    /** @param image the coin image, or null to draw one instead */
    public Coin(int x, int y, Image image) {
        this.x = x;
        this.y = y;
        this.image = image;
    }

    public void move() {
        x -= Pipe.SPEED;
    }

    public void draw(Graphics g) {
        if (image != null) {
            g.drawImage(image, x, y, SIZE, SIZE, null);
        } else {
            double spin = Math.cos(System.nanoTime() / 1e9 * 5);
            Draw.coin((Graphics2D) g, x + SIZE / 2.0, y + SIZE / 2.0, SIZE / 2.0, spin);
        }
    }

    public boolean isOffScreen() {
        return x + SIZE < 0;
    }

    public boolean collidesWith(Rectangle r) {
        return getBounds().intersects(r);
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, SIZE, SIZE);
    }

    public int getX() { return x; }
    public int getY() { return y; }
}
