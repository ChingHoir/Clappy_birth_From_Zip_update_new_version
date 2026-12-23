package clappybird.core;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;

/**
 * Swing surface for the game. Runs a fixed-timestep loop on the Event
 * Dispatch Thread (so game state is never touched by two threads), scales
 * the virtual canvas to the panel size with letterboxing and translates
 * mouse coordinates back into virtual space.
 */
public class GamePanel extends JPanel {
    private final Game game;
    private Timer timer;
    private long lastTime;
    private double accumulator;

    private double scale = 1;
    private double offsetX = 0;
    private double offsetY = 0;

    public GamePanel(Game game) {
        this.game = game;
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                game.mousePressed(toVirtualX(e.getX()), toVirtualY(e.getY()), e.getButton());
            }
            @Override public void mouseReleased(MouseEvent e) {
                game.mouseReleased(toVirtualX(e.getX()), toVirtualY(e.getY()), e.getButton());
            }
            @Override public void mouseMoved(MouseEvent e) {
                game.mouseMoved(toVirtualX(e.getX()), toVirtualY(e.getY()));
            }
            @Override public void mouseDragged(MouseEvent e) {
                game.mouseMoved(toVirtualX(e.getX()), toVirtualY(e.getY()));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { game.keyPressed(e.getKeyCode()); }
        });
    }

    public void startLoop() {
        if (timer != null) return;
        lastTime = System.nanoTime();
        timer = new Timer(Config.FRAME_DELAY_MS, e -> tick());
        timer.setCoalesce(true);
        timer.start();
    }

    public void stopLoop() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void tick() {
        long now = System.nanoTime();
        double frame = (now - lastTime) / 1_000_000_000.0;
        lastTime = now;
        if (frame > 0.25) frame = 0.25; // avoid spiral of death after a stall
        accumulator += frame;
        while (accumulator >= Config.STEP) {
            game.update(Config.STEP);
            accumulator -= Config.STEP;
        }
        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    private void computeTransform() {
        double sx = getWidth() / (double) Config.WIDTH;
        double sy = getHeight() / (double) Config.HEIGHT;
        scale = Math.min(sx, sy);
        if (scale <= 0) scale = 1;
        offsetX = (getWidth() - Config.WIDTH * scale) / 2.0;
        offsetY = (getHeight() - Config.HEIGHT * scale) / 2.0;
    }

    private int toVirtualX(int x) { return (int) Math.round((x - offsetX) / scale); }
    private int toVirtualY(int y) { return (int) Math.round((y - offsetY) / scale); }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        computeTransform();
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        AffineTransform base = g.getTransform();
        g.translate(offsetX, offsetY);
        g.scale(scale, scale);
        g.clipRect(0, 0, Config.WIDTH, Config.HEIGHT);
        game.render(g);
        g.setTransform(base);
        g.dispose();
    }
}
