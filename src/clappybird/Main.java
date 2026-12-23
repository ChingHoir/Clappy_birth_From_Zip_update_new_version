package clappybird;

import clappybird.core.GameWindow;

import javax.swing.SwingUtilities;

/** Entry point. Starts the game on the Swing event thread. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        // Smoother Java2D on Windows; harmless elsewhere.
        System.setProperty("sun.java2d.d3d", "true");
        System.setProperty("sun.java2d.opengl", "false");
        boolean windowed = false;
        for (String a : args) {
            if (a.equalsIgnoreCase("--windowed") || a.equalsIgnoreCase("-w")) windowed = true;
        }
        final boolean startWindowed = windowed;
        SwingUtilities.invokeLater(() -> new GameWindow(!startWindowed).start());
    }
}