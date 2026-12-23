package clappybird.launcher;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.awt.MediaTracker;
import java.io.File;
import java.net.URL;

/**
 * Finds optional asset files. Each name is looked up, in order, in the working
 * directory, in an {@code assets/} folder, and on the classpath under {@code /assets/}.
 */
final class Assets {
    private Assets() {}

    /** @return a URL for the asset, or null if it is not present anywhere. */
    static URL find(String name) {
        try {
            File f = new File(name);
            if (f.isFile()) return f.toURI().toURL();
            f = new File("assets", name);
            if (f.isFile()) return f.toURI().toURL();
        } catch (java.net.MalformedURLException ignored) {
            // fall through to the classpath
        }
        return Assets.class.getResource("/assets/" + name);
    }

    /**
     * Loads an image (animated GIFs keep animating when drawn with the panel as observer).
     * @return the image, or null if missing or unreadable.
     */
    static Image image(String name) {
        URL url = find(name);
        if (url == null) return null;
        ImageIcon icon = new ImageIcon(url);
        return icon.getImageLoadStatus() == MediaTracker.COMPLETE ? icon.getImage() : null;
    }
}
