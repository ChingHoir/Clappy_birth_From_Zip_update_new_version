package clappybird.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * A tiny software mixer on top of a single Java Sound {@link SourceDataLine}.
 * Any number of effects can overlap; each can be played with its own volume
 * and pitch. If no audio device is available, the game simply runs silently.
 */
public class SoundManager {
    private static final int MAX_VOICES = 24;
    private static final int CHUNK = 512; // frames mixed per write (~11.6 ms)

    private final Map<Sfx, float[]> samples = new EnumMap<>(Sfx.class);
    private final List<Voice> voices = new ArrayList<>();
    private final Object lock = new Object();

    private SourceDataLine line;
    private Thread mixerThread;
    private volatile boolean running;
    private volatile boolean muted;
    private volatile float masterVolume = 0.8f;

    private static final class Voice {
        final float[] data;
        final float volume;
        final double step;
        double pos;

        Voice(float[] data, float volume, double step) {
            this.data = data;
            this.volume = volume;
            this.step = step;
        }
    }

    public SoundManager() {
        for (Sfx s : Sfx.values()) samples.put(s, SoundSynth.create(s));
        try {
            AudioFormat fmt = new AudioFormat(SoundSynth.RATE, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(fmt, CHUNK * 2 * 6);
            line.start();
            running = true;
            mixerThread = new Thread(this::mixLoop, "clappy-audio");
            mixerThread.setDaemon(true);
            mixerThread.setPriority(Thread.MAX_PRIORITY);
            mixerThread.start();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            System.err.println("[Clappy Bird] Audio unavailable, running silently: " + e.getMessage());
            line = null;
        }
    }

    public void play(Sfx sfx) {
        play(sfx, 1f, 1f);
    }

    /** @param pitch 1 = normal, 2 = one octave up. */
    public void play(Sfx sfx, float volume, float pitch) {
        if (line == null || muted) return;
        float[] data = samples.get(sfx);
        synchronized (lock) {
            if (voices.size() >= MAX_VOICES) voices.remove(0);
            voices.add(new Voice(data, volume, pitch));
        }
    }

    public boolean isMuted() { return muted; }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) synchronized (lock) { voices.clear(); }
    }

    public void setMasterVolume(float v) { masterVolume = Math.max(0, Math.min(1, v)); }

    public boolean isAvailable() { return line != null; }

    private void mixLoop() {
        float[] mix = new float[CHUNK];
        byte[] out = new byte[CHUNK * 2];
        while (running) {
            java.util.Arrays.fill(mix, 0f);
            synchronized (lock) {
                Iterator<Voice> it = voices.iterator();
                while (it.hasNext()) {
                    Voice v = it.next();
                    float[] d = v.data;
                    for (int i = 0; i < CHUNK; i++) {
                        int idx = (int) v.pos;
                        if (idx >= d.length - 1) { v.pos = d.length; break; }
                        double frac = v.pos - idx;
                        mix[i] += (float) ((d[idx] * (1 - frac) + d[idx + 1] * frac) * v.volume);
                        v.pos += v.step;
                    }
                    if (v.pos >= d.length - 1) it.remove();
                }
            }
            float mv = masterVolume;
            for (int i = 0; i < CHUNK; i++) {
                // soft clip keeps overlapping sounds from distorting harshly
                double x = mix[i] * mv;
                double y = x / (1 + Math.abs(x) * 0.6);
                int s = (int) (Math.max(-1, Math.min(1, y)) * 32000);
                out[i * 2] = (byte) s;
                out[i * 2 + 1] = (byte) (s >> 8);
            }
            try {
                line.write(out, 0, out.length); // blocks, pacing the loop
            } catch (RuntimeException e) {
                break; // line closed during shutdown
            }
        }
    }

    public void shutdown() {
        running = false;
        if (line != null) {
            line.stop();
            line.flush();
            line.close();
        }
    }
}
