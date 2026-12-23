package clappybird;

import clappybird.core.GameWindow;
import clappybird.launcher.CB_StartMenu;

import javax.swing.SwingUtilities;

/**
 * Entry point. Opens the start menu ("Game Menu" window) by default.
 *
 * <pre>
 *   --windowed     open game windows in a window instead of full screen
 *   --no-launcher  skip the start menu and open the all-in-one game window
 * </pre>
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        // Smoother Java2D on Windows; harmless elsewhere.
        System.setProperty("sun.java2d.d3d", "true");
        System.setProperty("sun.java2d.opengl", "false");
        boolean windowed = false;
        boolean noLauncher = false;
        for (String a : args) {
            if (a.equalsIgnoreCase("--windowed") || a.equalsIgnoreCase("-w")) windowed = true;
            if (a.equalsIgnoreCase("--no-launcher")) noLauncher = true;
        }
        if (noLauncher) {
            final boolean fullScreen = !windowed;
            SwingUtilities.invokeLater(() -> new GameWindow(fullScreen).start());
        } else {
            CB_StartMenu.main(args);
        }
    }
}
