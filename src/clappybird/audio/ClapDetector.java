package clappybird.audio;

/**
 * Finds hand claps in a stream of 8-bit signed mono samples and ignores other sounds.
 *
 * <p>A clap is told apart from voices, screams, whistles, music and steady noise by its shape:</p>
 * <ul>
 *   <li><b>sudden:</b> it jumps well above both the background level and the previous frame;</li>
 *   <li><b>short:</b> it peaks at once and dies away within about 100 ms (speech and screams
 *       stay loud much longer);</li>
 *   <li><b>loud:</b> it reaches a minimum peak, so quiet taps and room noise don't count;</li>
 *   <li><b>noisy, not tonal:</b> its samples cross zero often (unlike a voice or a thump on the
 *       desk) and never repeat like a musical note does (unlike beeps, chimes and the game's own
 *       coin sound coming out of the speakers).</li>
 * </ul>
 *
 * <p>Samples are analysed in 16 ms frames (256 samples at 16 kHz). A clap is reported once its
 * sound has died away, so detection lags the clap by roughly 30-100 ms.</p>
 */
public final class ClapDetector {
    /** Samples per analysis frame: 16 ms at 16 kHz. */
    public static final int FRAME = 256;

    private static final double MIN_RMS = 8;           // ignore anything quieter than this (of 128)
    private static final int MIN_PEAK = 40;            // the clap must reach this sample value
    private static final double OVER_BACKGROUND = 4;   // onset: this many times the background level
    private static final double OVER_PREVIOUS = 2.5;   // onset: this many times the previous frame
    private static final int MAX_FRAMES = 6;           // must die away within ~96 ms
    private static final double DECAYED = 0.25;        // "died away" = below 25% of its loudest frame
    private static final double MIN_ZERO_CROSSINGS = 0.10; // per sample, in the loudest frame
    private static final double MAX_TONALITY = 0.6;    // self-similarity of a note; noise stays far below
    private static final int MIN_LAG = 2, MAX_LAG = 100; // periods checked: 8 kHz down to 160 Hz
    private static final int COOLDOWN_FRAMES = 5;      // ~80 ms so one clap's echo isn't a second clap

    private enum State { LISTENING, IN_SOUND, SUSTAINED }

    private final short[] frame = new short[FRAME];
    private final double[] centered = new double[FRAME];
    private final double[] loudest = new double[FRAME];
    private int filled;

    private State state = State.LISTENING;
    private double background = -1;  // slow average of the frame level while nothing is happening
    private double previousRms;
    private int cooldown;

    // the sound being measured
    private int frames;
    private double loudestRms;
    private int loudestFrame;
    private int peakSample;
    private double zeroCrossings;

    /** Feeds raw samples; returns how many claps were completed within them. */
    public int feed(byte[] samples, int offset, int length) {
        int claps = 0;
        for (int i = offset; i < offset + length; i++) {
            frame[filled++] = samples[i];
            if (filled == FRAME) {
                filled = 0;
                if (analyseFrame()) claps++;
            }
        }
        return claps;
    }

    /** Processes one full frame; returns true when it completes a clap. */
    private boolean analyseFrame() {
        double mean = 0;
        for (short s : frame) mean += s;
        mean /= FRAME;

        double energy = 0;
        int peak = 0;
        int crossings = 0;
        double last = frame[0] - mean;
        for (int i = 0; i < FRAME; i++) {
            double v = frame[i] - mean; // removes any DC offset from the microphone
            centered[i] = v;
            energy += v * v;
            peak = Math.max(peak, (int) Math.abs(Math.round(v)));
            if ((v >= 0) != (last >= 0)) crossings++;
            last = v;
        }
        double rms = Math.sqrt(energy / FRAME);
        double zcr = crossings / (double) FRAME;
        if (background < 0) background = Math.max(1, rms);

        boolean clap = false;
        switch (state) {
            case LISTENING:
                if (cooldown > 0) {
                    cooldown--;
                } else if (rms >= MIN_RMS && rms >= OVER_BACKGROUND * background
                        && rms >= OVER_PREVIOUS * Math.max(previousRms, 1)) {
                    state = State.IN_SOUND;
                    frames = 0;
                    loudestRms = 0;
                    peakSample = 0;
                    measure(rms, peak, zcr);
                    break;
                }
                background = Math.max(1, background * 0.95 + rms * 0.05);
                break;

            case IN_SOUND:
                if (rms <= loudestRms * DECAYED) {
                    clap = loudestFrame <= 1 && peakSample >= MIN_PEAK && zeroCrossings >= MIN_ZERO_CROSSINGS
                            && tonality(loudest) < MAX_TONALITY;
                    state = State.LISTENING;
                    cooldown = COOLDOWN_FRAMES;
                } else if (frames >= MAX_FRAMES) {
                    state = State.SUSTAINED; // too long for a clap: voice, music, a scream...
                } else {
                    measure(rms, peak, zcr);
                }
                break;

            case SUSTAINED:
                // wait for it to end; adapt slowly in case it is a new steady background noise
                background = Math.max(1, background * 0.99 + rms * 0.01);
                if (rms < Math.max(MIN_RMS, 2 * background)) {
                    state = State.LISTENING;
                    cooldown = COOLDOWN_FRAMES;
                }
                break;
        }
        previousRms = rms;
        return clap;
    }

    private void measure(double rms, int peak, double zcr) {
        if (rms > loudestRms) {
            loudestRms = rms;
            loudestFrame = frames;
            zeroCrossings = zcr;
            System.arraycopy(centered, 0, loudest, 0, FRAME);
        }
        peakSample = Math.max(peakSample, peak);
        frames++;
    }

    /**
     * How strongly the frame repeats itself at some period (normalized autocorrelation, best
     * lag): near 1 for a note or beep, low for the random noise of a clap.
     */
    static double tonality(double[] x) {
        double best = 0;
        for (int lag = MIN_LAG; lag <= MAX_LAG; lag++) {
            double xy = 0, xx = 0, yy = 0;
            for (int i = 0; i + lag < x.length; i++) {
                xy += x[i] * x[i + lag];
                xx += x[i] * x[i];
                yy += x[i + lag] * x[i + lag];
            }
            if (xx > 0 && yy > 0) best = Math.max(best, xy / Math.sqrt(xx * yy));
        }
        return best;
    }
}
