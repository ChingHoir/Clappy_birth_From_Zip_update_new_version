package clappybird.data;

/**
 * The player's coin balance, shared by every game mode: one instance, from
 * {@link #getInstance()}. Coins are kept in {@link SaveData}, so coins collected in
 * the classic mode can be spent in the shop and casino, and they survive restarts.
 *
 * <p>The shop and casino keep their own copy of the save, so every change here re-reads
 * the file first and saves straight away: a balance changed elsewhere is never
 * overwritten with a stale one. Call {@link #reload()} to refresh what
 * {@link #getCoins()} shows, for example when a new game session starts.</p>
 */
public final class CoinManager {
    private static final CoinManager INSTANCE = new CoinManager();

    private SaveData data = new SaveData();

    private CoinManager() {}

    public static CoinManager getInstance() {
        return INSTANCE;
    }

    /** Re-reads the save file. */
    public synchronized void reload() {
        data = new SaveData();
    }

    public synchronized int getCoins() {
        return data.getCoins();
    }

    /** Adds coins (a negative amount takes them away, never below zero) and saves. */
    public synchronized void addCoins(int amount) {
        reload();
        if (amount >= 0) data.addCoins(amount); // also counts towards lifetime coins
        else data.adjustCoins(amount);
        data.save();
    }

    /** Sets the balance back to zero and saves. Unlocked skins and upgrades are kept. */
    public synchronized void resetCoins() {
        reload();
        data.adjustCoins(-data.getCoins());
        data.save();
    }

    /** The bird skin chosen in the shop. */
    public synchronized Skin selectedSkin() {
        return data.getSelectedSkin();
    }

    public synchronized boolean isSoundOn() {
        return data.isSoundOn();
    }
}
