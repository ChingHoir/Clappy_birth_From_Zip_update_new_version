package clappybird.data;

import java.awt.Color;

/** Bird skins sold in the shop. */
public enum Skin {
    ROBIN("Robin", 0, new Color(232, 96, 60), new Color(255, 214, 170), new Color(196, 66, 40), new Color(255, 176, 40), Effect.NONE),
    BLUEJAY("Bluejay", 60, new Color(70, 140, 235), new Color(220, 236, 255), new Color(40, 92, 190), new Color(255, 190, 60), Effect.NONE),
    MINT("Mint Finch", 90, new Color(90, 214, 160), new Color(230, 255, 240), new Color(40, 160, 112), new Color(255, 140, 70), Effect.NONE),
    GRAPE("Grape Owl", 150, new Color(150, 90, 210), new Color(236, 214, 255), new Color(100, 50, 160), new Color(255, 200, 90), Effect.NONE),
    PENGUIN("Tux", 200, new Color(52, 56, 70), new Color(245, 245, 250), new Color(30, 32, 42), new Color(255, 150, 30), Effect.NONE),
    GHOST("Ghost", 300, new Color(220, 230, 255), new Color(255, 255, 255), new Color(170, 186, 230), new Color(200, 210, 255), Effect.GHOST),
    GOLDEN("Golden", 500, new Color(255, 200, 40), new Color(255, 240, 160), new Color(220, 150, 10), new Color(255, 120, 40), Effect.SHINE),
    RAINBOW("Prism", 800, new Color(255, 80, 80), new Color(255, 255, 255), new Color(200, 40, 40), new Color(255, 220, 60), Effect.RAINBOW);

    public enum Effect { NONE, GHOST, SHINE, RAINBOW }

    public final String displayName;
    public final int price;
    public final Color body;
    public final Color belly;
    public final Color wing;
    public final Color beak;
    public final Effect effect;

    Skin(String displayName, int price, Color body, Color belly, Color wing, Color beak, Effect effect) {
        this.displayName = displayName;
        this.price = price;
        this.body = body;
        this.belly = belly;
        this.wing = wing;
        this.beak = beak;
        this.effect = effect;
    }

    public static Skin byName(String name) {
        for (Skin s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        return ROBIN;
    }
}
