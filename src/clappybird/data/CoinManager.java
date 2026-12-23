package clappybird.data;

/**
 * Coin balance for the classic {@code FlappyBird} mode, backed by {@link SaveData}
 * so coins collected there can be spent in the shop and casino.
 *
 * <p>Only one game window is open at a time, but each one keeps its own copy of the
 * save. Call {@link #load()} when a session starts so this class never writes back a
 * stale balance (for example after coins were spent in the shop).</p>
 */
public final class CoinManager {
    private CoinManager() {}

    private static SaveData data;

    /** Re-reads the save file. */
    public static synchronized void load() {
        data = new SaveData();
    }

    public static synchronized int getCoins() {
        if (data == null) load();
        return data.getCoins();
    }

    /** Adds one coin and saves immediately, so quitting at any moment keeps it. */
    public static synchronized void increment() {
        if (data == null) load();
        data.addCoins(1);
        data.save();
    }

    /** The bird skin chosen in the shop (used when no bird image is supplied). */
    public static synchronized Skin selectedSkin() {
        if (data == null) load();
        return data.getSelectedSkin();
    }

    public static synchronized boolean isSoundOn() {
        if (data == null) load();
        return data.isSoundOn();
    }
}
