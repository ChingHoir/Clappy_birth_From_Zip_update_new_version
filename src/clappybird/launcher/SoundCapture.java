package clappybird.launcher;

import clappybird.audio.ClapDetector;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

/**
 * Listens to the microphone and calls {@link FlappyBird#onScreamDetected()} when the player
 * claps, so a hand clap flaps the bird. Voices, screams, music and other noise are ignored
 * (see {@link ClapDetector}).
 *
 * <p>Start it with {@link #start()} (or run it on a thread of your own) and end it with
 * {@link #stop()}; it can be started again after stopping.</p>
 */
public class SoundCapture implements Runnable {
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 8, 1, true, true);
    /** One detector frame (16 ms) per read, so a clap is noticed quickly. */
    private static final int BUFFER_SIZE = ClapDetector.FRAME;

    private final FlappyBird game;
    private final ClapDetector detector = new ClapDetector();
    private volatile boolean running;
    private volatile TargetDataLine microphone;
    private Thread worker;

    public SoundCapture(FlappyBird game) {
        this.game = game;
    }

    /** Starts listening on a background (daemon) thread. Does nothing if already listening. */
    public void start() {
        Thread previous;
        synchronized (this) {
            if (running) return;
            previous = worker;
        }
        if (previous != null) { // let a previous run release the microphone first
            try {
                previous.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (this) {
            if (running) return;
            running = true;
            worker = new Thread(this, "Clap detector");
            worker.setDaemon(true); // never keeps the app alive on its own
            worker.start();
        }
    }

    /** Stops listening and releases the microphone. Safe to call more than once. */
    public synchronized void stop() {
        running = false;
        closeMicrophone();
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public void run() {
        synchronized (this) {
            if (worker != Thread.currentThread()) running = true; // run directly on a caller's thread
        }
        TargetDataLine line = null;
        try {
            line = AudioSystem.getTargetDataLine(FORMAT);
            line.open(FORMAT);
            microphone = line;
            if (!running) return; // stop() was called while the line was opening
            line.start();

            byte[] buffer = new byte[BUFFER_SIZE];
            while (running && line.isOpen()) {
                int count = line.read(buffer, 0, buffer.length);
                if (count > 0) process(buffer, count);
            }
        } catch (LineUnavailableException e) {
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            // no capture device supports this format, e.g. no microphone plugged in
            e.printStackTrace();
        } finally {
            if (line != null) {
                line.stop();
                line.close();
            }
            synchronized (this) {
                // a newer start() may already own the flag; only clear it for this run
                if (worker == null || worker == Thread.currentThread()) running = false;
            }
        }
    }

    /** Feeds captured samples to the detector and reports each clap to the game. */
    void process(byte[] samples, int count) {
        for (int claps = detector.feed(samples, 0, count); claps > 0; claps--) {
            game.onScreamDetected();
        }
    }

    private void closeMicrophone() {
        TargetDataLine line = microphone;
        if (line != null) {
            line.stop();
            line.close();
        }
    }
}
