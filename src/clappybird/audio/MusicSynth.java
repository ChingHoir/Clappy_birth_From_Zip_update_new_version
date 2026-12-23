package clappybird.audio;

import javax.sound.sampled.AudioFormat;
import java.util.Random;

/**
 * Generates a short, seamlessly looping chiptune (square-wave lead, triangle
 * bass, noise hi-hats). Used as menu music when no {@code retro.wav} is supplied.
 */
public final class MusicSynth {
    private MusicSynth() {}

    public static final float RATE = 22050f;
    public static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);

    private static final double BPM = 132;
    private static final double EIGHTH = 60.0 / BPM / 2;

    // C - Am - F - G, one bar each (MIDI note numbers)
    private static final int[][] CHORDS = {{60, 64, 67}, {57, 60, 64}, {53, 57, 60}, {55, 59, 62}};
    // lead melody, 8 eighths per bar, 8 bars; 0 = rest
    private static final int[] MELODY = {
            72, 0, 76, 79, 76, 0, 74, 72,
            69, 0, 72, 76, 74, 72, 69, 0,
            65, 69, 72, 0, 77, 76, 74, 72,
            71, 0, 74, 0, 79, 77, 76, 74,
            72, 76, 79, 84, 79, 76, 72, 76,
            69, 72, 76, 81, 79, 76, 72, 69,
            65, 0, 69, 72, 77, 0, 76, 74,
            74, 72, 71, 74, 79, 0, 0, 0,
    };

    /** @return the loop as 16-bit little-endian mono PCM in {@link #FORMAT}. */
    public static byte[] retroLoop() {
        int bars = MELODY.length / 8;
        int stepLen = (int) (EIGHTH * RATE);
        int total = stepLen * 8 * bars;
        float[] mix = new float[total];
        Random noise = new Random(42);

        for (int step = 0; step < bars * 8; step++) {
            int bar = step / 8;
            int[] chord = CHORDS[bar % CHORDS.length];
            int start = step * stepLen;

            // bass: root, octave up on off-beats
            int bassNote = chord[0] - 24 + (step % 2 == 1 ? 12 : 0);
            addNote(mix, start, stepLen, bassNote, 0.30, Wave.TRIANGLE);

            // arpeggio: fast chord tones, quiet
            for (int k = 0; k < 2; k++) {
                int note = chord[(step * 2 + k) % 3] + 12;
                addNote(mix, start + k * stepLen / 2, stepLen / 2, note, 0.05, Wave.SQUARE);
            }

            // lead
            int m = MELODY[step];
            if (m > 0) addNote(mix, start, (int) (stepLen * 0.9), m, 0.11, Wave.PULSE);

            // hi-hat on every off-beat, kick-ish thump on beats 1 and 3
            if (step % 2 == 1) addNoise(mix, start, (int) (RATE * 0.03), 0.08, noise);
            if (step % 4 == 0) addKick(mix, start);
        }

        byte[] out = new byte[total * 2];
        for (int i = 0; i < total; i++) {
            double x = mix[i];
            double y = x / (1 + Math.abs(x) * 0.5);
            int s = (int) (Math.max(-1, Math.min(1, y)) * 30000);
            out[i * 2] = (byte) s;
            out[i * 2 + 1] = (byte) (s >> 8);
        }
        return out;
    }

    private enum Wave { SQUARE, PULSE, TRIANGLE }

    private static double freq(int midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    private static void addNote(float[] mix, int start, int len, int midi, double vol, Wave w) {
        double f = freq(midi);
        for (int i = 0; i < len && start + i < mix.length; i++) {
            double t = i / RATE;
            double p = (t * f) % 1.0;
            double v;
            switch (w) {
                case SQUARE: v = p < 0.5 ? 1 : -1; break;
                case PULSE: v = p < 0.25 ? 1 : -1; break;
                default: v = 1 - 4 * Math.abs(p - 0.5); break;
            }
            double attack = Math.min(1, i / (RATE * 0.004));
            double release = Math.min(1, (len - i) / (RATE * 0.01));
            double decay = 0.6 + 0.4 * (1 - i / (double) len);
            mix[start + i] += (float) (v * vol * attack * release * decay);
        }
    }

    private static void addNoise(float[] mix, int start, int len, double vol, Random rng) {
        for (int i = 0; i < len && start + i < mix.length; i++) {
            double env = 1 - i / (double) len;
            mix[start + i] += (float) ((rng.nextDouble() * 2 - 1) * vol * env * env);
        }
    }

    private static void addKick(float[] mix, int start) {
        int len = (int) (RATE * 0.12);
        double phase = 0;
        for (int i = 0; i < len && start + i < mix.length; i++) {
            double t = i / (double) len;
            phase += (120 - 80 * t) / RATE;
            mix[start + i] += (float) (Math.sin(phase * Math.PI * 2) * 0.35 * (1 - t));
        }
    }
}
