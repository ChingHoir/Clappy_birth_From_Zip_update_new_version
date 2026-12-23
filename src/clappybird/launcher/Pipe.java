package clappybird.launcher;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;

/**
 * One pipe in the classic mode: a top pipe hangs from the ceiling ({@code y == 0}), a bottom
 * pipe stands on the floor. It scrolls left by {@link #SPEED} pixels per {@link #move()}.
 * Without a skin image it is drawn as a sandstone column with a cap facing the gap.
 */
public class Pipe {
    /** Pixels moved per game tick. */
    public static final int SPEED = 5;

    private int x;
    private final int y;
    private final int width;
    private final int height;
    private final Image skin;

    /** @param skin the pipe image, or null to draw a column instead */
    public Pipe(int x, int y, int width, int height, Image skin) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = Math.max(0, height);
        this.skin = skin;
    }

    public void move() {
        x -= SPEED;
    }

    public void draw(Graphics g) {
        if (height == 0) return;
        if (skin != null) {
            g.drawImage(skin, x, y, width, height, null);
        } else {
            drawColumn((Graphics2D) g);
        }
    }

    public boolean isOffScreen() {
        return x + width < 0;
    }

    public boolean collidesWith(Rectangle r) {
        return getBounds().intersects(r);
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }

    private void drawColumn(Graphics2D g) {
        g.setPaint(new GradientPaint(x, 0, new Color(240, 204, 150), x + width, 0, new Color(160, 112, 66)));
        g.fillRect(x, y, width, height);
        g.setColor(new Color(120, 80, 44));
        g.drawRect(x, y, width, height);

        int capH = 30;
        int capY = y == 0 ? y + height - capH : y; // the cap faces the gap
        g.setPaint(new GradientPaint(x, 0, new Color(250, 220, 170), x + width, 0, new Color(176, 124, 74)));
        g.fillRoundRect(x - 6, capY, width + 12, capH, 10, 10);
        g.setColor(new Color(120, 80, 44));
        g.drawRoundRect(x - 6, capY, width + 12, capH, 10, 10);
    }
}
