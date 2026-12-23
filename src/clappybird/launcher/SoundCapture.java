package clappybird.launcher;

import clappybird.audio.ClapDetector;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

/**
 * Listens to the microphone and tells the game when the player claps, so a hand clap
 * flaps the bird. Voices, screams, music and other noise are ignored (see
 * {@link ClapDetector}). Run it on its own thread and call {@link #stop()} when the
 * game closes.
 */
public class SoundCapture implements Runnable {
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 8, 1, true, true);
    /** One detector frame (16 ms) per read, so a clap is noticed quickly. */
    private static final int BUFFER_SIZE = ClapDetector.FRAME;

    private final FlappyBird game;
    private final ClapDetector detector = new ClapDetector();
    private volatile boolean running = true;
    private volatile TargetDataLine microphone;

    public SoundCapture(FlappyBird game) {
        this.game = game;
    }

    @Override
    public void run() {
        try {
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
                for (int claps = detector.feed(buffer, 0, count); claps > 0; claps--) {
                    game.onClapDetected();
                }
            }
        } catch (LineUnavailableException e) {
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            // no capture device supports this format, e.g. no microphone plugged in
            e.printStackTrace();
        } finally {
            closeMicrophone();
        }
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
