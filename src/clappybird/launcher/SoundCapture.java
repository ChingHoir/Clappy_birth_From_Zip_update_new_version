package clappybird.launcher;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Listens to the microphone and tells the game when the player screams, so a loud
 * enough sound flaps the bird. Run it on its own thread and call {@link #stop()} when
 * the game closes.
 */
public class SoundCapture implements Runnable {
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 8, 1, true, true);
    private static final int BUFFER_SIZE = 1024;
    private static final int THRESHOLD = 75;

    private final FlappyBird game;
    private volatile boolean running = true;
    private volatile TargetDataLine microphone;

    public SoundCapture(FlappyBird game) {
        this.game = game;
    }

    @Override
    public void run() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            TargetDataLine line = AudioSystem.getTargetDataLine(FORMAT);
            line.open(FORMAT);
            microphone = line;
            if (!running) { // stop() was called while the line was opening
                line.close();
                return;
            }
            line.start();

            byte[] buffer = new byte[BUFFER_SIZE];
            while (running) {
                int count = line.read(buffer, 0, buffer.length);
                if (count <= 0) continue;
                out.reset(); // only the latest buffer is kept, so memory stays flat
                out.write(buffer, 0, count);
                if (isScream(out.toByteArray())) game.onScreamDetected();
            }
        } catch (LineUnavailableException | IOException e) {
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            // no capture device supports this format, e.g. no microphone plugged in
            e.printStackTrace();
        } finally {
            closeMicrophone();
        }
    }

    /** True if any sample is louder than the threshold (8-bit signed, so -128..127). */
    boolean isScream(byte[] buffer) {
        for (byte b : buffer) {
            if (Math.abs(b) > THRESHOLD) return true;
        }
        return false;
    }

    /** Stops listening and releases the microphone. Safe to call more than once. */
    public void stop() {
        running = false;
        closeMicrophone();
    }

    private void closeMicrophone() {
        TargetDataLine line = microphone;
        if (line != null) {
            line.stop();
            line.close();
        }
    }
}
