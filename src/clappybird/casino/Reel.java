package clappybird.casino;

import java.awt.Graphics2D;
import java.util.Random;

/**
 * One slot reel. The outcome is chosen up front (weighted random); the reel
 * then eases from its current position to an integer position where the
 * outcome sits on the payline.
 */
public class Reel {
    private static final int STRIP = 24;

    private final SlotSymbol[] strip = new SlotSymbol[STRIP];
    private final Random rng;
    private double pos;          // symbol index at the payline (fractional while spinning)
    private double startPos;
    private double endPos;
    private double t;
    private double duration;
    private boolean spinning;

    public Reel(Random rng) {
        this.rng = rng;
        for (int i = 0; i < STRIP; i++) strip[i] = SlotSymbol.random(rng);
        pos = rng.nextInt(STRIP);
    }

    public void spin(SlotSymbol outcome, double duration, int extraTurns) {
        startPos = Math.floor(pos);
        pos = startPos;
        endPos = startPos + STRIP * extraTurns + 6 + rng.nextInt(STRIP - 12);
        int target = Math.floorMod((int) endPos, STRIP);
        strip[target] = outcome;
        // refresh the symbols that will be seen next to it so each spin looks different
        for (int k = 2; k <= 4; k++) strip[Math.floorMod(target + k, STRIP)] = SlotSymbol.random(rng);
        this.duration = duration;
        t = 0;
        spinning = true;
    }

    /** @return number of symbols that crossed the payline this step (for tick sounds). */
    public int update(double dt) {
        if (!spinning) return 0;
        double before = pos;
        t += dt;
        double u = Math.min(1, t / duration);
        // ease: slight wind-back, fast spin, smooth cubic stop
        double eased = 1 - Math.pow(1 - u, 3);
        double windBack = u < 0.12 ? -Math.sin(u / 0.12 * Math.PI) * 0.25 : 0;
        pos = startPos + (endPos - startPos) * eased + windBack;
        if (u >= 1) {
            pos = endPos;
            spinning = false;
        }
        return Math.max(0, (int) Math.floor(pos) - (int) Math.floor(before));
    }

    public boolean isSpinning() { return spinning; }

    public SlotSymbol current() {
        return strip[Math.floorMod((int) Math.round(pos), STRIP)];
    }

    /**
     * Draws the visible part of the reel. Symbols move downward as the reel spins;
     * the payline is at centerY.
     */
    public void render(Graphics2D g, double cx, double centerY, double symbolH) {
        int base = (int) Math.floor(pos);
        for (int j = base - 2; j <= base + 3; j++) {
            double y = centerY + (pos - j) * symbolH;
            if (y < centerY - symbolH * 2 || y > centerY + symbolH * 2) continue;
            SlotSymbol s = strip[Math.floorMod(j, STRIP)];
            s.draw(g, cx, y, symbolH * 0.78);
        }
    }
}
