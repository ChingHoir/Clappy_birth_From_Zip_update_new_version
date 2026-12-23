package clappybird.audio;

/** Every sound effect in the game. All are synthesized at startup by {@link SoundSynth}. */
public enum Sfx {
    FLAP,          // the bird's wing-clap
    SCORE,         // passed a pillar
    COIN,          // picked up a coin
    HIT,           // crashed
    FALL,          // falling after a crash
    SHIELD_BREAK,  // shield absorbed a hit
    CLICK,         // UI click
    DENY,          // not allowed / not enough coins
    PURCHASE,      // bought something in the shop
    SWOOSH,        // screen transition
    REEL_TICK,     // slot reel symbol passing the payline
    REEL_STOP,     // a reel locking in place
    WIN_SMALL,
    WIN_BIG,
    LOSE,
    NEW_BEST
}
