package clappybird.core;

import javax.swing.JFrame;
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
 *
 * <p>Switching between full screen and a window disposes and re-shows this same frame, because
 * a frame's decorations can only change while it is not displayable.</p>
 */
public class GameWindow extends JFrame {
    private final GraphicsDevice device;
    private final GamePanel panel;
    private final Game game;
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
        super(Config.TITLE);
        this.device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        this.onReturnToMenu = onReturnToMenu;
        this.game = new Game(this, initial);
        this.panel = new GamePanel(game);
        this.fullScreen = startFullScreen && game.save().isFullScreen();

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { quit(); }
        });
        add(panel);
    }

    /** Shows the window and starts the game loop. */
    public void start() {
        showInMode();
        panel.startLoop();
    }

    public boolean isFullScreen() {
        return fullScreen;
    }

    public void toggleFullScreen() {
        fullScreen = !fullScreen;
        game.save().setFullScreen(fullScreen);
        game.save().save();
        showInMode();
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
        if (device.getFullScreenWindow() == this) device.setFullScreenWindow(null);
        dispose();
    }

    public void quit() {
        game.shutdown();
        if (device.getFullScreenWindow() != null) device.setFullScreenWindow(null);
        dispose();
        System.exit(0);
    }

    /** (Re)shows this frame full screen or as a normal window, per {@link #fullScreen}. */
    private void showInMode() {
        if (isDisplayable()) {
            if (device.getFullScreenWindow() == this) device.setFullScreenWindow(null);
            dispose(); // required before setUndecorated can change
        }
        if (fullScreen) {
            setUndecorated(true);
            setResizable(false);
            if (device.isFullScreenSupported()) {
                device.setFullScreenWindow(this);
            } else {
                setExtendedState(JFrame.MAXIMIZED_BOTH);
                setVisible(true);
            }
        } else {
            setUndecorated(false);
            setResizable(true);
            setExtendedState(JFrame.NORMAL);
            panel.setPreferredSize(new Dimension(Config.WIDTH, Config.HEIGHT));
            pack();
            setMinimumSize(new Dimension(640, 400));
            setLocationRelativeTo(null);
            setVisible(true);
        }
        panel.requestFocusInWindow();
    }
}
