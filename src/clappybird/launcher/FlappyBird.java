package clappybird.launcher;

import clappybird.audio.Sfx;
import clappybird.audio.SoundSynth;
import clappybird.data.CoinManager;
import clappybird.ui.Draw;
import clappybird.world.Bird;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Classic full-screen gameplay, opened by "Start Game" in the start menu.
 *
 * <p>Images and sounds are optional ({@code bird2.png}, {@code pipe_top.png},
 * {@code pipe_bottom.png}, {@code coin.png}, {@code coin.wav}, the three backgrounds and
 * {@code Gameover.jpg}); anything missing is drawn or synthesized instead. See
 * {@link Assets} for where files are looked up.</p>
 *
 * <p>Controls: SPACE flaps (or restarts after a game over), Q returns to the start menu.
 * Clapping your hands near the microphone also flaps (see {@link SoundCapture}).
 * Each run waits for the first SPACE, so the bird cannot fall while the display is still
 * switching to full screen.</p>
 */
public class FlappyBird implements ActionListener, KeyListener {
    // bird
    private static final int BIRD_X = 150;
    private static final int BIRD_SIZE = 100;
    private static final int START_Y = 250;
    private static final int GRAVITY = 1;
    private static final int FLAP_VELOCITY = -10;
    private static final int TICK_MS = 20;

    // pipes
    private static final int PIPE_WIDTH = 100;
    private static final int GAP = 350;
    private static final int MIN_HEIGHT = 200;
    private static final int MAX_HEIGHT = 500;
    private static final int PIPE_PAIRS = 5;
    private static final int PIPE_SPACING = 400;
    private static final int FIRST_PIPE_X = 800;
    private static final int PIPE_SPEED = 5;   // px per tick (the spec leaves this open)

    // coins
    private static final int COIN_SIZE = 50;
    private static final double COIN_CHANCE = 0.5;

    /** One top pipe and one bottom pipe sharing a gap. */
    private static final class PipePair {
        int x;
        int topHeight;
        boolean passed;
        Rectangle coin; // null when there is none, or it was collected

        Rectangle top() {
            return new Rectangle(x, 0, PIPE_WIDTH, topHeight);
        }

        Rectangle bottom(int panelHeight) {
            int y = topHeight + GAP;
            return new Rectangle(x, y, PIPE_WIDTH, Math.max(0, panelHeight - y));
        }
    }

    private final GraphicsDevice device;
    private final JFrame frame;
    private final JPanel panel;
    private final JButton backButton;
    private final JMenuItem restartItem;
    private final JMenuItem exitItem;
    private final Timer timer;
    private final Random rng = new Random();

    private final Image birdImage = Assets.image("bird2.png");
    private final Image pipeTopImage = Assets.image("pipe_top.png");
    private final Image pipeBottomImage = Assets.image("pipe_bottom.png");
    private final Image coinImage = Assets.image("coin.png");
    private final Image[] backgrounds = {
            Assets.image("Background.png.jpg"),
            Assets.image("images.jpg"),
            Assets.image("startbackground.jpg"),
    };
    private final Image gameOverImage = Assets.image("Gameover.jpg");
    private Clip coinSound;

    private final List<PipePair> pipes = new ArrayList<>();
    private int birdY;
    private int velocity;
    private int pipesPassed;
    private boolean started;   // false until the first flap, so nobody loses while the screen switches modes
    private boolean gameOver;
    private boolean closed;
    private final SoundCapture soundCapture = new SoundCapture(this);
    private double time;   // seconds, for animations
    private double clap;   // wing-clap animation of the drawn bird, 1 -> 0

    public FlappyBird() {
        CoinManager.load();
        device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();

        frame = new JFrame("Clappy Bird");
        frame.setUndecorated(true);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { quitToMenu(); } // e.g. Alt+F4
        });

        panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                draw(g);
            }
        };
        panel.setLayout(null);
        panel.setFocusable(true);
        panel.addKeyListener(this);

        backButton = new JButton("Back to Menu");
        backButton.setBounds(700, 400, 150, 50);
        backButton.setFocusable(false); // keep SPACE going to the game, not the button
        backButton.setVisible(false);
        backButton.addActionListener(this);
        panel.add(backButton);

        JMenuBar menuBar = new JMenuBar();
        JMenu gameMenu = new JMenu("Game");
        restartItem = new JMenuItem("Restart");
        exitItem = new JMenuItem("Exit");
        restartItem.addActionListener(this);
        exitItem.addActionListener(this);
        gameMenu.add(restartItem);
        gameMenu.add(exitItem);
        menuBar.add(gameMenu);
        frame.setJMenuBar(menuBar);

        frame.setContentPane(panel);
        if (device.isFullScreenSupported()) {
            device.setFullScreenWindow(frame);
        } else {
            frame.setSize(Toolkit.getDefaultToolkit().getScreenSize());
            frame.setLocation(0, 0);
            frame.setVisible(true);
        }
        frame.validate();
        panel.requestFocusInWindow();

        coinSound = loadCoinSound();
        timer = new Timer(TICK_MS, this);
        resetGame();
        timer.start();

        Thread listener = new Thread(soundCapture, "Clap detector");
        listener.setDaemon(true); // never keeps the app alive on its own
        listener.start();
    }

    // ------------------------------------------------------------------ game state

    private void resetGame() {
        birdY = START_Y;
        velocity = 0;
        pipesPassed = 0;
        gameOver = false;
        started = false;
        clap = 0;
        pipes.clear();
        for (int i = 0; i < PIPE_PAIRS; i++) {
            PipePair p = new PipePair();
            placePipe(p, FIRST_PIPE_X + i * PIPE_SPACING);
            pipes.add(p);
        }
        backButton.setVisible(false);
        panel.requestFocusInWindow();
        panel.repaint();
    }

    /** Gives a pipe pair a new x, a random height and (half the time) a coin in its gap. */
    private void placePipe(PipePair p, int x) {
        // 200-500 as specified; on short screens the top is capped so the gap stays visible
        int maxHeight = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, panelHeight() - GAP - 50));
        p.x = x;
        p.topHeight = MIN_HEIGHT + rng.nextInt(maxHeight - MIN_HEIGHT + 1);
        p.passed = false;
        p.coin = rng.nextDouble() < COIN_CHANCE
                ? new Rectangle(x + (PIPE_WIDTH - COIN_SIZE) / 2, p.topHeight + (GAP - COIN_SIZE) / 2, COIN_SIZE, COIN_SIZE)
                : null;
    }

    private int panelHeight() {
        int h = panel.getHeight();
        return h > 0 ? h : Toolkit.getDefaultToolkit().getScreenSize().height;
    }

    private Rectangle birdBounds() {
        return new Rectangle(BIRD_X, birdY, BIRD_SIZE, BIRD_SIZE);
    }

    private void flap() {
        started = true;
        velocity = FLAP_VELOCITY;
        clap = 1;
    }

    private void tick() {
        time += TICK_MS / 1000.0;
        clap = Math.max(0, clap - 0.085);
        if (!started) {
            birdY = START_Y + (int) Math.round(Math.sin(time * 4) * 8); // hover until the first flap
            if (clap == 0 && (int) (time * 2) % 2 == 0) clap = 1;
        } else if (!gameOver) {
            update();
        }
        panel.repaint();
    }

    private void update() {
        birdY += velocity;
        velocity += GRAVITY;

        Rectangle bird = birdBounds();
        int h = panelHeight();
        int rightmost = Integer.MIN_VALUE;
        for (PipePair p : pipes) {
            p.x -= PIPE_SPEED;
            if (p.coin != null) p.coin.x -= PIPE_SPEED;
            rightmost = Math.max(rightmost, p.x);
        }
        for (PipePair p : pipes) {
            if (!p.passed && p.x + PIPE_WIDTH < BIRD_X) {
                p.passed = true;
                pipesPassed++;
            }
            if (p.coin != null && bird.intersects(p.coin)) {
                p.coin = null;
                CoinManager.increment();
                playCoinSound();
            }
            if (!p.passed && (bird.intersects(p.top()) || bird.intersects(p.bottom(h)))) {
                endGame();
                return;
            }
        }
        for (PipePair p : pipes) {
            if (p.x + PIPE_WIDTH < 0) {
                placePipe(p, rightmost + PIPE_SPACING);
                rightmost = p.x;
            }
        }
        if (birdY < 0 || birdY > h - BIRD_SIZE) endGame();
    }

    /**
     * Called by {@link SoundCapture} from its own thread when the microphone hears a
     * hand clap: flaps like SPACE. It never restarts after a game over, so clapping
     * just as the bird crashes can't skip the game-over screen.
     */
    public void onClapDetected() {
        SwingUtilities.invokeLater(() -> {
            if (!closed && !gameOver) flap();
        });
    }

    private void endGame() {
        gameOver = true;
        backButton.setVisible(true);
    }

    // ------------------------------------------------------------------ leaving

    private void quitToMenu() {
        close();
        CB_StartMenu.initializeStartMenu();
    }

    private void close() {
        if (closed) return;
        closed = true;
        timer.stop();
        soundCapture.stop();
        if (coinSound != null) coinSound.close();
        if (device.getFullScreenWindow() == frame) device.setFullScreenWindow(null);
        frame.dispose();
    }

    // ------------------------------------------------------------------ input

    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        if (src == timer) {
            tick();
        } else if (src == restartItem) {
            resetGame();
        } else if (src == exitItem) {
            close();
            System.exit(0);
        } else if (src == backButton) {
            quitToMenu();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            if (gameOver) resetGame();
            else flap();
        } else if (e.getKeyCode() == KeyEvent.VK_Q) {
            quitToMenu();
        }
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    // ------------------------------------------------------------------ sound

    /** Loads coin.wav, or synthesizes the game's coin chime if the file is missing. */
    private static Clip loadCoinSound() {
        try {
            Clip clip = AudioSystem.getClip();
            URL url = Assets.find("coin.wav");
            if (url != null) {
                try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(url.openStream()))) {
                    clip.open(in);
                }
            } else {
                float[] s = SoundSynth.create(Sfx.COIN);
                byte[] pcm = new byte[s.length * 2];
                for (int i = 0; i < s.length; i++) {
                    int v = (int) (Math.max(-1, Math.min(1, s[i])) * 32000);
                    pcm[i * 2] = (byte) v;
                    pcm[i * 2 + 1] = (byte) (v >> 8);
                }
                clip.open(new AudioFormat(SoundSynth.RATE, 16, 1, true, false), pcm, 0, pcm.length);
            }
            return clip;
        } catch (Exception e) {
            System.err.println("[Clappy Bird] Coin sound unavailable: " + e.getMessage());
            return null;
        }
    }

    /** Restarts the coin sound from the beginning, even if it is still playing. */
    private void playCoinSound() {
        if (coinSound == null || !CoinManager.isSoundOn()) return;
        coinSound.stop();
        coinSound.setFramePosition(0);
        coinSound.start();
    }

    // ------------------------------------------------------------------ drawing

    private void draw(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = panel.getWidth(), h = panel.getHeight();

        drawBackground(g, w, h);
        for (PipePair p : pipes) drawPipes(g, p, h);
        for (PipePair p : pipes) if (p.coin != null) drawCoin(g, p.coin);
        drawBird(g);

        g.setFont(new Font("Arial", Font.BOLD, 28));
        g.setColor(Color.BLACK);
        g.drawString("Coins: " + CoinManager.getCoins(), 20, 40);

        if (!started) {
            g.setFont(new Font("Arial", Font.BOLD, 36));
            centered(g, "Press SPACE or clap to start", w, h / 2, Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            centered(g, "SPACE = flap   |   Q = menu", w, h / 2 + 40, new Color(240, 240, 240));
        }
        if (gameOver) drawGameOver(g, w, h);
    }

    private void drawBackground(Graphics2D g, int w, int h) {
        int level = pipesPassed < 20 ? 0 : pipesPassed < 40 ? 1 : 2;
        Image img = backgrounds[level];
        if (img != null) {
            g.drawImage(img, 0, 0, w, h, panel);
            return;
        }
        Color[][] fallback = {
                {new Color(135, 206, 235), new Color(70, 130, 180)},   // day
                {new Color(255, 183, 130), new Color(160, 90, 150)},   // sunset
                {new Color(25, 25, 70), new Color(70, 40, 110)},       // night
        };
        g.setPaint(new GradientPaint(0, 0, fallback[level][0], 0, h, fallback[level][1]));
        g.fillRect(0, 0, w, h);
    }

    private void drawPipes(Graphics2D g, PipePair p, int h) {
        Rectangle top = p.top(), bottom = p.bottom(h);
        if (pipeTopImage != null) g.drawImage(pipeTopImage, top.x, top.y, top.width, top.height, panel);
        else drawColumn(g, top, false);
        if (pipeBottomImage != null) g.drawImage(pipeBottomImage, bottom.x, bottom.y, bottom.width, bottom.height, panel);
        else drawColumn(g, bottom, true);
    }

    /** Fallback pipe: a sandstone column with a cap on the edge facing the gap. */
    private static void drawColumn(Graphics2D g, Rectangle r, boolean capOnTop) {
        if (r.height <= 0) return;
        g.setPaint(new GradientPaint(r.x, 0, new Color(240, 204, 150), r.x + r.width, 0, new Color(160, 112, 66)));
        g.fill(r);
        g.setColor(new Color(120, 80, 44));
        g.drawRect(r.x, r.y, r.width, r.height);
        int capH = 30;
        int capY = capOnTop ? r.y : r.y + r.height - capH;
        g.setPaint(new GradientPaint(r.x, 0, new Color(250, 220, 170), r.x + r.width, 0, new Color(176, 124, 74)));
        g.fillRoundRect(r.x - 6, capY, r.width + 12, capH, 10, 10);
        g.setColor(new Color(120, 80, 44));
        g.drawRoundRect(r.x - 6, capY, r.width + 12, capH, 10, 10);
    }

    private void drawCoin(Graphics2D g, Rectangle c) {
        if (coinImage != null) {
            g.drawImage(coinImage, c.x, c.y, c.width, c.height, panel);
        } else {
            Draw.coin(g, c.getCenterX(), c.getCenterY(), c.width / 2.0, Math.cos(time * 5));
        }
    }

    private void drawBird(Graphics2D g) {
        if (birdImage != null) {
            g.drawImage(birdImage, BIRD_X, birdY, BIRD_SIZE, BIRD_SIZE, panel);
        } else {
            double angle = Math.max(-0.4, Math.min(1.2, velocity * 0.06));
            Bird.draw(g, CoinManager.selectedSkin(), BIRD_X + BIRD_SIZE / 2.0, birdY + BIRD_SIZE / 2.0,
                    angle, clap, time, 1.4, 1f);
        }
    }

    private void drawGameOver(Graphics2D g, int w, int h) {
        if (gameOverImage != null) {
            g.drawImage(gameOverImage, 0, 0, w, h, panel);
        } else {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, w, h);
        }
        // The button has fixed bounds (700, 400, 150, 50), so the text is placed around it:
        // title above, coin count and hint below, all centred horizontally.
        Rectangle b = backButton.getBounds();
        g.setFont(new Font("Arial", Font.BOLD, 72));
        centered(g, "Game Over!", w, b.y - 40, Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 32));
        centered(g, "Coins: " + CoinManager.getCoins(), w, b.y + b.height + 50, Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 20));
        centered(g, "SPACE to play again   |   Q for menu", w, b.y + b.height + 95, new Color(230, 230, 230));
    }

    private static void centered(Graphics2D g, String s, int w, int baselineY, Color c) {
        FontMetrics fm = g.getFontMetrics();
        int x = (w - fm.stringWidth(s)) / 2;
        g.setColor(new Color(0, 0, 0, 140));
        g.drawString(s, x + 3, baselineY + 3);
        g.setColor(c);
        g.drawString(s, x, baselineY);
    }
}
