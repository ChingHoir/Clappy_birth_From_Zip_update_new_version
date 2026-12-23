package clappybird.data;

import clappybird.core.Config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;

/** Persistent player progress, stored as a properties file in the user's home folder. */
public class SaveData {
    private final Path file;

    private int coins = 25;
    private int highScore;
    private int gamesPlayed;
    private int lifetimeCoins;
    private int biggestWin;
    private int magnetLevel;
    private int shields;
    private boolean soundOn = true;
    private boolean fullScreen = true;
    private Skin selectedSkin = Skin.NEON_FALCON;
    private final Set<Skin> owned = EnumSet.of(Skin.NEON_FALCON);

    public SaveData() {
        file = Paths.get(System.getProperty("user.home"), ".clappybird", "save.properties");
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[Clappy Bird] Could not read save: " + e.getMessage());
            return;
        }
        coins = intOf(p, "coins", coins);
        highScore = intOf(p, "highScore", 0);
        gamesPlayed = intOf(p, "gamesPlayed", 0);
        lifetimeCoins = intOf(p, "lifetimeCoins", 0);
        biggestWin = intOf(p, "biggestWin", 0);
        magnetLevel = Math.max(0, Math.min(Config.MAGNET_PRICES.length, intOf(p, "magnetLevel", 0)));
        shields = Math.max(0, intOf(p, "shields", 0));
        soundOn = Boolean.parseBoolean(p.getProperty("soundOn", "true"));
        fullScreen = Boolean.parseBoolean(p.getProperty("fullScreen", "true"));
        owned.clear();
        owned.add(Skin.NEON_FALCON);
        for (String s : p.getProperty("ownedSkins", "NEON_FALCON").split(",")) {
            if (!s.isBlank()) owned.add(Skin.byName(s.trim()));
        }
        selectedSkin = Skin.byName(p.getProperty("selectedSkin", "NEON_FALCON"));
        if (!owned.contains(selectedSkin)) selectedSkin = Skin.NEON_FALCON;
    }

    private static int intOf(Properties p, String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("coins", String.valueOf(coins));
        p.setProperty("highScore", String.valueOf(highScore));
        p.setProperty("gamesPlayed", String.valueOf(gamesPlayed));
        p.setProperty("lifetimeCoins", String.valueOf(lifetimeCoins));
        p.setProperty("biggestWin", String.valueOf(biggestWin));
        p.setProperty("magnetLevel", String.valueOf(magnetLevel));
        p.setProperty("shields", String.valueOf(shields));
        p.setProperty("soundOn", String.valueOf(soundOn));
        p.setProperty("fullScreen", String.valueOf(fullScreen));
        p.setProperty("selectedSkin", selectedSkin.name());
        StringBuilder sb = new StringBuilder();
        for (Skin s : owned) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s.name());
        }
        p.setProperty("ownedSkins", sb.toString());
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Clappy Bird save data");
            }
        } catch (IOException e) {
            System.err.println("[Clappy Bird] Could not write save: " + e.getMessage());
        }
    }

    // ---- coins ----
    public int getCoins() { return coins; }

    public void addCoins(int amount) {
        coins += amount;
        if (amount > 0) lifetimeCoins += amount;
    }

    /** Casino payouts and losses: changes the balance without counting as "earned" coins. */
    public void adjustCoins(int delta) {
        coins = Math.max(0, coins + delta);
    }

    /** Deducts coins if affordable. */
    public boolean spend(int amount) {
        if (amount > coins) return false;
        coins -= amount;
        return true;
    }

    // ---- scores ----
    public int getHighScore() { return highScore; }

    /** @return true if this is a new high score. */
    public boolean submitScore(int score) {
        gamesPlayed++;
        if (score > highScore) {
            highScore = score;
            return true;
        }
        return false;
    }

    public int getGamesPlayed() { return gamesPlayed; }
    public int getLifetimeCoins() { return lifetimeCoins; }
    public int getBiggestWin() { return biggestWin; }
    public void recordWin(int amount) { biggestWin = Math.max(biggestWin, amount); }

    // ---- shop ----
    public boolean owns(Skin s) { return owned.contains(s); }
    public void unlock(Skin s) { owned.add(s); }
    public Skin getSelectedSkin() { return selectedSkin; }
    public void setSelectedSkin(Skin s) { if (owned.contains(s)) selectedSkin = s; }
    public int getMagnetLevel() { return magnetLevel; }
    public void setMagnetLevel(int level) { magnetLevel = level; }
    public int getShields() { return shields; }
    public void setShields(int shields) { this.shields = Math.max(0, shields); }

    // ---- settings ----
    public boolean isSoundOn() { return soundOn; }
    public void setSoundOn(boolean on) { soundOn = on; }
    public boolean isFullScreen() { return fullScreen; }
    public void setFullScreen(boolean fs) { fullScreen = fs; }
}
