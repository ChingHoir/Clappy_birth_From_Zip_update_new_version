package clappybird.casino;

import java.util.Random;

/** Three-reel slot machine logic, independent of the UI. */
public class SlotMachine {
    public static final int[] BETS = {1, 2, 5, 10, 25, 50, 100};
    private static final double[] DURATIONS = {1.0, 1.45, 1.9};

    /** Outcome of a finished spin. */
    public static final class Result {
        public final SlotSymbol[] symbols;
        public final int multiplier;
        public final int payout;
        public final boolean[] winning;  // which reels form the win
        public final String description;

        Result(SlotSymbol[] symbols, int multiplier, int payout, boolean[] winning, String description) {
            this.symbols = symbols;
            this.multiplier = multiplier;
            this.payout = payout;
            this.winning = winning;
            this.description = description;
        }
    }

    private final Random rng = new Random();
    private final Reel[] reels = new Reel[3];
    private int betIndex = 2;
    private int activeBet;
    private boolean spinning;

    public SlotMachine() {
        for (int i = 0; i < reels.length; i++) reels[i] = new Reel(rng);
    }

    public Reel[] reels() { return reels; }
    public int bet() { return BETS[betIndex]; }
    public boolean isSpinning() { return spinning; }

    public void changeBet(int delta) {
        betIndex = Math.max(0, Math.min(BETS.length - 1, betIndex + delta));
    }

    /** Picks the largest bet not above the given coin balance (at least the minimum). */
    public void clampBetTo(int coins) {
        while (betIndex > 0 && BETS[betIndex] > coins) betIndex--;
    }

    public void setMaxBet(int coins) {
        betIndex = 0;
        for (int i = 0; i < BETS.length; i++) if (BETS[i] <= coins) betIndex = i;
    }

    /** Starts a spin; the caller must already have taken the bet. */
    public void spin() {
        activeBet = bet();
        spinning = true;
        for (int i = 0; i < reels.length; i++) {
            reels[i].spin(SlotSymbol.random(rng), DURATIONS[i], 2 + i);
        }
    }

    /**
     * Advances the reels.
     * @return a bitmask: bit 0 set if any symbol ticked past, bits 1..3 set for reels that just stopped.
     */
    public int update(double dt) {
        int events = 0;
        for (int i = 0; i < reels.length; i++) {
            boolean was = reels[i].isSpinning();
            if (reels[i].update(dt) > 0) events |= 1;
            if (was && !reels[i].isSpinning()) events |= 1 << (i + 1);
        }
        return events;
    }

    /** @return the result once all reels have stopped after a spin, otherwise null. */
    public Result collectResult() {
        if (!spinning) return null;
        for (Reel r : reels) if (r.isSpinning()) return null;
        spinning = false;
        return evaluate(new SlotSymbol[]{reels[0].current(), reels[1].current(), reels[2].current()}, activeBet);
    }

    public static Result evaluate(SlotSymbol[] s, int bet) {
        boolean[] win = new boolean[3];
        if (s[0] == s[1] && s[1] == s[2]) {
            win[0] = win[1] = win[2] = true;
            int m = s[0].triple;
            String d = s[0] == SlotSymbol.GOLDEN_EGG ? "JACKPOT! Three Golden Eggs!" : "Three " + plural(s[0]) + "!";
            return new Result(s, m, m * bet, win, d);
        }
        for (int a = 0; a < 3; a++) {
            for (int b = a + 1; b < 3; b++) {
                if (s[a] == s[b]) {
                    win[a] = win[b] = true;
                    int m = s[a].pair;
                    return new Result(s, m, m * bet, win, "Pair of " + plural(s[a]));
                }
            }
        }
        return new Result(s, 0, 0, win, "No luck this time");
    }

    private static String plural(SlotSymbol s) {
        switch (s) {
            case CHERRY: return "Cherries";
            case GOLDEN_EGG: return "Golden Eggs";
            default: return s.displayName + "s";
        }
    }
}
