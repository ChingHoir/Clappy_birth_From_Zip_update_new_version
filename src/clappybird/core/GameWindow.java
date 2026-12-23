package clappybird.core;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The top-level window. Uses exclusive full-screen mode when the graphics
 * device supports it, otherwise a borderless maximized window, and can
 * switch to a normal resizable window (F11 toggles).
 *
 * <p>When opened from the launcher ({@code clappybird.launcher.CB_StartMenu}) the window starts
 * on a given screen, and "back to menu" closes this window and runs a callback instead
 * of showing the built-in menu screen.</p>
 */
public class GameWindow {
    private final GraphicsDevice device;
    private final GamePanel panel;
    private final Game game;
    private JFrame frame;
    private final Runnable onReturnToMenu;
    private boolean fullScreen;
    private boolean closed;

    /** Standalone window with the built-in menu screen. */
    public GameWindow(boolean startFullScreen) {
        this(startFullScreen, GameState.MENU, null);
    }

    /**
     * @param initial        screen to open on
     * @param onReturnToMenu run (after this window closes) when the player asks for the menu;
     *                       null to use the built-in menu screen instead
     */
    public GameWindow(boolean startFullScreen, GameState initial, Runnable onReturnToMenu) {
        this.device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        this.onReturnToMenu = onReturnToMenu;
        this.game = new Game(this, initial);
        this.panel = new GamePanel(game);
        this.fullScreen = startFullScreen && game.save().isFullScreen();
    }

    public void start() {
        buildFrame();
        panel.startLoop();
    }

    public boolean isFullScreen() {
        return fullScreen;
    }

    public void toggleFullScreen() {
        fullScreen = !fullScreen;
        game.save().setFullScreen(fullScreen);
        game.save().save();
        buildFrame();
    }

    /** True when an external menu (the launcher) should handle "back to menu". */
    public boolean hasExternalMenu() {
        return onReturnToMenu != null;
    }

    /** Closes this window without exiting the JVM, then hands control back to the launcher. */
    public void returnToMenu() {
        if (closed) return;
        close();
        if (onReturnToMenu != null) onReturnToMenu.run();
    }

    private void close() {
        closed = true;
        panel.stopLoop();
        game.shutdown();
        if (device.getFullScreenWindow() == frame) device.setFullScreenWindow(null);
        if (frame != null) frame.dispose();
    }

    public void quit() {
        game.shutdown();
        if (device.getFullScreenWindow() != null) device.setFullScreenWindow(null);
        if (frame != null) frame.dispose();
        System.exit(0);
    }

    private void buildFrame() {
        if (frame != null) {
            if (device.getFullScreenWindow() == frame) device.setFullScreenWindow(null);
            frame.remove(panel);
            frame.dispose();
        }
        frame = new JFrame(Config.TITLE);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { quit(); }
        });
        frame.add(panel);

        if (fullScreen) {
            frame.setUndecorated(true);
            frame.setResizable(false);
            if (device.isFullScreenSupported()) {
                device.setFullScreenWindow(frame);
            } else {
                frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
                frame.setVisible(true);
            }
        } else {
            frame.setUndecorated(false);
            frame.setResizable(true);
            panel.setPreferredSize(new Dimension(Config.WIDTH, Config.HEIGHT));
            frame.pack();
            frame.setMinimumSize(new Dimension(640, 400));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        }
        panel.requestFocusInWindow();
    }
}
