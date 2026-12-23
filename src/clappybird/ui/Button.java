package clappybird.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** A rounded, animated UI button in virtual coordinates. */
public class Button {
    private double x, y, w, h;
    private String label;
    private Color color;
    private Runnable action;
    private Runnable disabledAction;
    private boolean enabled = true;
    private boolean visible = true;
    private boolean hover;
    private double hoverT;   // 0..1 smoothed hover amount
    private double pressT;   // click bounce
    private int fontSize;

    public Button(double x, double y, double w, double h, String label, Color color, Runnable action) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.label = label;
        this.color = color;
        this.action = action;
        this.fontSize = (int) Math.max(16, Math.min(34, h * 0.45));
    }

    /** Convenience: button centered horizontally on cx. */
    public static Button centered(double cx, double y, double w, double h, String label, Color c, Runnable a) {
        return new Button(cx - w / 2, y, w, h, label, c, a);
    }

    public void update(double dt) {
        double target = (hover && enabled && visible) ? 1 : 0;
        hoverT += (target - hoverT) * Math.min(1, dt * 14);
        pressT = Math.max(0, pressT - dt * 5);
    }

    public void render(Graphics2D g) {
        if (!visible) return;
        double grow = hoverT * 4 - Math.sin(pressT * Math.PI) * 4;
        double bx = x - grow, by = y - grow - hoverT * 2, bw = w + grow * 2, bh = h + grow * 2;
        float arc = (float) Math.min(28, bh * 0.6);

        // shadow
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new RoundRectangle2D.Double(bx + 3, by + 6, bw, bh, arc, arc));

        Color base = enabled ? color : new Color(120, 120, 128);
        Color top = Draw.lighten(base, 0.25 + 0.15 * hoverT);
        Color bottom = Draw.darken(base, 0.15);
        RoundRectangle2D shape = new RoundRectangle2D.Double(bx, by, bw, bh, arc, arc);
        g.setPaint(new GradientPaint((float) bx, (float) by, top, (float) bx, (float) (by + bh), bottom));
        g.fill(shape);

        // glossy highlight
        g.setColor(new Color(255, 255, 255, 50 + (int) (40 * hoverT)));
        g.fill(new RoundRectangle2D.Double(bx + 4, by + 3, bw - 8, bh * 0.42, arc * 0.8, arc * 0.8));

        g.setStroke(new BasicStroke(3f));
        g.setColor(Draw.darken(base, 0.45));
        g.draw(shape);

        g.setFont(Draw.font(fontSize));
        Draw.textCentered(g, label, bx + bw / 2, by + bh / 2, enabled ? Color.WHITE : new Color(220, 220, 220));
    }

    public boolean contains(int px, int py) {
        return visible && px >= x && px <= x + w && py >= y && py <= y + h;
    }

    public void click() {
        pressT = 1;
        if (action != null) action.run();
    }

    /** Called instead of the action when a disabled button is clicked (e.g. to explain why). */
    public void clickDisabled() {
        if (disabledAction != null) disabledAction.run();
    }

    public void setDisabledAction(Runnable r) { this.disabledAction = r; }
    public void setHover(boolean hover) { this.hover = hover; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }
    public void setLabel(String label) { this.label = label; }
    public String getLabel() { return label; }
    public void setColor(Color color) { this.color = color; }
    public void setFontSize(int fontSize) { this.fontSize = fontSize; }
    public void setAction(Runnable action) { this.action = action; }
    public void setPosition(double x, double y) { this.x = x; this.y = y; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getW() { return w; }
    public double getH() { return h; }
}
