package clappybird.launcher;

import clappybird.audio.MusicSynth;
import clappybird.data.SaveData;
import clappybird.data.Skin;
import clappybird.world.Bird;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.swing.JButton;
import javax.swing.JFrame;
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
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.net.URL;

/**
 * The start menu window: "Game Menu", with Start Game, Shop, Casino and Quit.
 * Optional assets {@code bg.gif}, {@code bird2.gif} and {@code retro.wav} are used when
 * present; otherwise the bird is drawn procedurally and the music is synthesized.
 */
public final class CB_StartMenu {
    private CB_StartMenu() {}

    private static final int BUTTON_W = 150;
    private static final int BUTTON_H = 50;
    private static final int BUTTON_SPACING = 70;
    private static final int BUTTONS_TOP = 200;
    private static final int TITLE_Y = 150;

    /** Background music, shared across menu instances so the shop can keep it playing. */
    private static Clip music;

    /** Set by {@code --windowed}: start game windows in a window instead of full screen. */
    private static boolean windowed;

    public static void main(String[] args) {
        for (String a : args) {
            if (a.equalsIgnoreCase("--windowed") || a.equalsIgnoreCase("-w")) windowed = true;
        }
        initializeStartMenu();
    }

    static boolean startFullScreen() {
        return !windowed;
    }

    public static void initializeStartMenu() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(CB_StartMenu::initializeStartMenu);
            return;
        }
        JFrame frame = new JFrame("Game Menu");
        frame.setSize(1000, 640);
        frame.setResizable(true);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        MenuPanel panel = new MenuPanel();
        panel.setLayout(null); // buttons are positioned by hand, see layoutButtons

        JButton[] buttons = {
                new RoundedButton("Start Game", new Color(34, 139, 34)),
                new RoundedButton("Shop", new Color(255, 165, 0)),
                new RoundedButton("Casino", new Color(148, 0, 211)),
                new RoundedButton("Quit", Color.RED),
        };
        buttons[0].addActionListener(e -> {
            stopMusic();
            frame.dispose();
            new FlappyBird();
        });
        buttons[1].addActionListener(e -> {
            frame.setVisible(false);
            new CB_Shop(frame);
        });
        buttons[2].addActionListener(e -> {
            stopMusic();
            frame.dispose();
            new casino();
        });
        buttons[3].addActionListener(e -> {
            stopMusic();
            System.exit(0);
        });
        for (JButton b : buttons) panel.add(b);

        panel.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { layoutButtons(panel, buttons); }
        });
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { panel.stopAnimation(); }
            @Override public void windowActivated(WindowEvent e) { panel.refreshSkin(); } // e.g. back from the shop
        });

        frame.setContentPane(panel);
        frame.setVisible(true);
        layoutButtons(panel, buttons);
        playMusic();
    }

    /** Stacks the buttons vertically, centred horizontally, starting at y = 200. */
    private static void layoutButtons(JPanel panel, JButton[] buttons) {
        int x = (panel.getWidth() - BUTTON_W) / 2;
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setBounds(x, BUTTONS_TOP + i * BUTTON_SPACING, BUTTON_W, BUTTON_H);
        }
        panel.repaint();
    }

    // ------------------------------------------------------------------ music

    /** Starts looping the menu music (no-op if already playing or sound is muted in settings). */
    static void playMusic() {
        if (music != null && music.isRunning()) return;
        if (!new SaveData().isSoundOn()) return;
        try {
            if (music == null) music = loadMusic();
            music.setFramePosition(0);
            music.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            System.err.println("[Clappy Bird] Menu music unavailable: " + e.getMessage());
            music = null;
        }
    }

    public static void stopMusic() {
        if (music != null) {
            music.stop();
            music.close();
            music = null;
        }
    }

    private static Clip loadMusic() throws Exception {
        Clip clip = AudioSystem.getClip();
        URL url = Assets.find("retro.wav");
        if (url != null) {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(url.openStream()))) {
                clip.open(in);
            }
        } else {
            byte[] pcm = MusicSynth.retroLoop();
            clip.open(MusicSynth.FORMAT, pcm, 0, pcm.length);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                ((FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN)).setValue(-6f);
            }
        }
        return clip;
    }

    // ------------------------------------------------------------------ background panel

    /** Gradient sky, optional bg.gif, the title and the bird beside it. */
    private static final class MenuPanel extends JPanel {
        private final Image background = Assets.image("bg.gif");
        private final Image birdImage = Assets.image("bird2.gif");
        private final Font titleFont = new Font("Comic Sans MS", Font.BOLD, 48);
        private final long start = System.nanoTime();
        private final Timer animation;
        private Skin skin = new SaveData().getSelectedSkin();

        MenuPanel() {
            // only needed to animate the drawn fallback bird; GIFs animate on their own
            animation = new Timer(33, e -> repaint());
            if (birdImage == null) animation.start();
        }

        void refreshSkin() {
            skin = new SaveData().getSelectedSkin();
            repaint();
        }

        void stopAnimation() {
            animation.stop();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            g.setPaint(new GradientPaint(0, 0, new Color(135, 206, 235), 0, h, new Color(70, 130, 180)));
            g.fillRect(0, 0, w, h);
            if (background != null) g.drawImage(background, 0, 0, w, h, this);

            String title = "Clappy Bird";
            g.setFont(titleFont);
            FontMetrics fm = g.getFontMetrics();
            int titleX = (w - fm.stringWidth(title)) / 2;
            g.setColor(new Color(0, 0, 0, 90));
            g.drawString(title, titleX + 3, TITLE_Y + 3);
            g.setColor(Color.YELLOW);
            g.drawString(title, titleX, TITLE_Y);

            // bird to the left of the title, vertically centred on the text
            int textMid = TITLE_Y - (fm.getAscent() - fm.getDescent()) / 2;
            if (birdImage != null) {
                int bh = 64;
                int bw = Math.max(1, birdImage.getWidth(this) * bh / Math.max(1, birdImage.getHeight(this)));
                g.drawImage(birdImage, titleX - bw - 16, textMid - bh / 2, bw, bh, this);
            } else {
                double t = (System.nanoTime() - start) / 1e9;
                double clap = Math.max(0, 1 - (t % 0.6) / 0.6 * 2.2);
                Bird.draw(g, skin, titleX - 52, textMid + Math.sin(t * 3) * 4,
                        0, clap, t, 1.15, 1f);
            }
            g.dispose();
        }
    }
}
