package clappybird.audio;

import java.util.Random;

/**
 * Procedurally generates every sound effect as mono float PCM in [-1, 1]
 * at {@link #RATE} Hz, so the game ships with no audio files at all.
 */
public final class SoundSynth {
    private SoundSynth() {}

    public static final float RATE = 44100f;
    private static final Random RNG = new Random(1234);

    public static float[] create(Sfx sfx) {
        switch (sfx) {
            case FLAP: return clap();
            case SCORE: return sweep(880, 1320, 0.09, Wave.SINE, 0.45);
            case COIN: return concat(tone(988, 0.06, Wave.SQUARE, 0.22), tone(1319, 0.22, Wave.SQUARE, 0.22));
            case HIT: return mix(thud(), noise(0.12, 0.5, 900));
            case FALL: return sweep(620, 140, 0.55, Wave.TRIANGLE, 0.4);
            case SHIELD_BREAK: return mix(noise(0.25, 0.35, 5000), mix(tone(1760, 0.3, Wave.SINE, 0.25), tone(2349, 0.3, Wave.SINE, 0.18)));
            case CLICK: return tone(1100, 0.03, Wave.SINE, 0.4);
            case DENY: return concat(tone(185, 0.07, Wave.SQUARE, 0.25), silence(0.03), tone(150, 0.11, Wave.SQUARE, 0.25));
            case PURCHASE: return arpeggio(new double[]{523, 659, 784, 1047}, 0.07, 0.3, Wave.TRIANGLE, 0.25);
            case SWOOSH: return swoosh();
            case REEL_TICK: return mix(tone(2200, 0.012, Wave.SINE, 0.25), noise(0.01, 0.15, 6000));
            case REEL_STOP: return mix(sweep(240, 90, 0.08, Wave.SINE, 0.6), noise(0.05, 0.3, 1200));
            case WIN_SMALL: return arpeggio(new double[]{659, 784, 988, 1319}, 0.08, 0.35, Wave.SQUARE, 0.16);
            case WIN_BIG: return winBig();
            case LOSE: return concat(sweep(392, 370, 0.22, Wave.TRIANGLE, 0.35), sweep(330, 262, 0.4, Wave.TRIANGLE, 0.35));
            case NEW_BEST: return arpeggio(new double[]{784, 988, 1175, 1568, 1175, 1568}, 0.07, 0.35, Wave.TRIANGLE, 0.3);
            default: return silence(0.01);
        }
    }

    enum Wave { SINE, SQUARE, TRIANGLE, SAW }

    private static double osc(Wave w, double phase) {
        double p = phase - Math.floor(phase);
        switch (w) {
            case SQUARE: return p < 0.5 ? 1 : -1;
            case TRIANGLE: return 1 - 4 * Math.abs(p - 0.5);
            case SAW: return 2 * p - 1;
            default: return Math.sin(p * Math.PI * 2);
        }
    }

    private static int len(double seconds) {
        return Math.max(1, (int) (seconds * RATE));
    }

    /** Short attack, exponential-ish decay envelope. */
    private static double env(int i, int n) {
        double t = i / (double) n;
        double attack = Math.min(1, i / (RATE * 0.004));
        return attack * Math.pow(1 - t, 1.6);
    }

    static float[] silence(double sec) {
        return new float[len(sec)];
    }

    static float[] tone(double freq, double sec, Wave w, double vol) {
        return sweep(freq, freq, sec, w, vol);
    }

    static float[] sweep(double f0, double f1, double sec, Wave w, double vol) {
        int n = len(sec);
        float[] out = new float[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double f = f0 + (f1 - f0) * t;
            phase += f / RATE;
            out[i] = (float) (osc(w, phase) * env(i, n) * vol);
        }
        return out;
    }

    /** Band-limited noise burst: high-passed then low-passed white noise. */
    static float[] noise(double sec, double vol, double cutoff) {
        int n = len(sec);
        float[] out = new float[n];
        double lp = 0, hpPrev = 0, hpOut = 0;
        double a = Math.exp(-2 * Math.PI * cutoff / RATE);
        for (int i = 0; i < n; i++) {
            double white = RNG.nextDouble() * 2 - 1;
            hpOut = 0.92 * (hpOut + white - hpPrev);
            hpPrev = white;
            lp = (1 - a) * hpOut + a * lp;
            out[i] = (float) (lp * env(i, n) * vol * 2.2);
        }
        return out;
    }

    /** A hand-clap: three rapid filtered noise bursts followed by a short tail. */
    static float[] clap() {
        int n = len(0.16);
        float[] out = new float[n];
        double[] starts = {0, 0.009, 0.018, 0.026};
        double lp = 0, lp2 = 0, hpPrev = 0, hpOut = 0;
        double a = Math.exp(-2 * Math.PI * 2600 / RATE);
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double e = 0;
            for (int k = 0; k < starts.length; k++) {
                double dt = t - starts[k];
                if (dt >= 0) {
                    double decay = (k == starts.length - 1) ? 0.045 : 0.0045;
                    e += Math.exp(-dt / decay) * (k == starts.length - 1 ? 0.8 : 1.0);
                }
            }
            double white = RNG.nextDouble() * 2 - 1;
            hpOut = 0.85 * (hpOut + white - hpPrev);
            hpPrev = white;
            lp = (1 - a) * hpOut + a * lp;
            lp2 = (1 - a) * lp + a * lp2;
            out[i] = (float) (lp2 * e * 1.6);
        }
        return normalize(out, 0.55);
    }

    static float[] thud() {
        return sweep(160, 45, 0.25, Wave.SINE, 0.9);
    }

    static float[] swoosh() {
        int n = len(0.28);
        float[] out = new float[n];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double cutoff = 400 + 3000 * Math.sin(t * Math.PI);
            double a = Math.exp(-2 * Math.PI * cutoff / RATE);
            double white = RNG.nextDouble() * 2 - 1;
            lp = (1 - a) * white + a * lp;
            out[i] = (float) (lp * Math.sin(t * Math.PI) * 0.7);
        }
        return out;
    }

    static float[] winBig() {
        float[] fanfare = arpeggio(new double[]{523, 659, 784, 1047, 784, 1047, 1319, 1568}, 0.09, 0.4, Wave.SQUARE, 0.15);
        float[] trill = new float[0];
        for (int i = 0; i < 6; i++) {
            trill = concat(trill, tone(i % 2 == 0 ? 2093 : 1760, 0.05, Wave.TRIANGLE, 0.25));
        }
        return concat(fanfare, trill, tone(2093, 0.5, Wave.TRIANGLE, 0.3));
    }

    /** Notes played in sequence; the last note rings for lastLen seconds. */
    static float[] arpeggio(double[] notes, double step, double lastLen, Wave w, double vol) {
        float[] out = new float[0];
        for (int i = 0; i < notes.length; i++) {
            double d = i == notes.length - 1 ? lastLen : step;
            out = concat(out, tone(notes[i], d, w, vol));
        }
        return out;
    }

    static float[] concat(float[]... parts) {
        int total = 0;
        for (float[] p : parts) total += p.length;
        float[] out = new float[total];
        int pos = 0;
        for (float[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    static float[] mix(float[] a, float[] b) {
        float[] out = new float[Math.max(a.length, b.length)];
        for (int i = 0; i < out.length; i++) {
            out[i] = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
        }
        return out;
    }

    static float[] normalize(float[] s, double peak) {
        float max = 1e-6f;
        for (float v : s) max = Math.max(max, Math.abs(v));
        float k = (float) (peak / max);
        for (int i = 0; i < s.length; i++) s[i] *= k;
        return s;
    }
}
