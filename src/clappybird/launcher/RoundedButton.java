package clappybird.launcher;

import javax.swing.ButtonModel;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * A flat, rounded Swing button: no default border, white bold Arial text,
 * brighter fill on rollover and darker fill while pressed (armed).
 */
public class RoundedButton extends JButton {
    private static final int ARC = 30;
    private final Color base;

    public RoundedButton(String text, Color base) {
        super(text);
        this.base = base;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setForeground(Color.WHITE);
        setFont(new Font("Arial", Font.BOLD, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ButtonModel m = getModel();
        Color fill = m.isArmed() ? base.darker() : m.isRollover() ? brighter(base) : base;
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g.dispose();
        super.paintComponent(g0); // draws the label on top
    }

    /** Only the rounded shape reacts to the mouse, not the square corners. */
    @Override
    public boolean contains(int x, int y) {
        return new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC).contains(x, y);
    }

    /**
     * Blends toward white. {@link Color#brighter()} leaves fully saturated colours such as
     * pure red unchanged, so it would give no visible hover feedback on the Quit button.
     */
    private static Color brighter(Color c) {
        double k = 0.25;
        return new Color(
                (int) (c.getRed() + (255 - c.getRed()) * k),
                (int) (c.getGreen() + (255 - c.getGreen()) * k),
                (int) (c.getBlue() + (255 - c.getBlue()) * k));
    }
}
