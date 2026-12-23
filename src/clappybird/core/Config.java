package clappybird.core;

/**
 * Global tuning constants. The game renders to a fixed virtual canvas
 * (WIDTH x HEIGHT) which is scaled and letterboxed to fit the real screen.
 */
public final class Config {
    private Config() {}

    public static final String TITLE = "Clappy Bird";

    // Virtual canvas
    public static final int WIDTH = 1280;
    public static final int HEIGHT = 720;
    public static final int GROUND_HEIGHT = 90;
    public static final int GROUND_Y = HEIGHT - GROUND_HEIGHT;

    // Loop
    public static final double STEP = 1.0 / 120.0; // fixed physics step (seconds)
    public static final int FRAME_DELAY_MS = 8;      // swing timer delay

    // Bird physics
    public static final double BIRD_X = 340;
    public static final double GRAVITY = 1900;
    public static final double FLAP_VELOCITY = -600;
    public static final double MAX_FALL_SPEED = 900;
    public static final double BIRD_RADIUS = 21;

    // Pillars
    public static final double PILLAR_WIDTH = 104;
    public static final double PILLAR_SPACING = 340;
    public static final double GAP_START = 205;
    public static final double GAP_MIN = 155;
    public static final double SPEED_START = 270;
    public static final double SPEED_MAX = 420;

    // Coins
    public static final double COIN_RADIUS = 15;
    public static final double COIN_IN_GAP_CHANCE = 0.65;
    public static final double COIN_BETWEEN_CHANCE = 0.35;

    // Shop prices
    public static final int SHIELD_PRICE = 40;
    public static final int[] MAGNET_PRICES = {100, 250, 500};
    public static final double[] MAGNET_RADIUS = {0, 110, 170, 240};
}
