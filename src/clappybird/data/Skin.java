package clappybird.data;

import java.awt.Color;

/** The ten illustrated bird skins available in the shop. */
public enum Skin {
    NEON_FALCON("Neon Falcon", 0, "neon-falcon.png", new Color(20, 220, 235), new Color(185, 245, 255), new Color(54, 35, 150), new Color(255, 205, 40)),
    EMBER_PHOENIX("Ember Phoenix", 80, "ember-phoenix.png", new Color(245, 55, 35), new Color(255, 210, 55), new Color(215, 50, 20), new Color(255, 190, 30)),
    FROSTBITE_OWL("Frostbite Owl", 130, "frostbite-owl.png", new Color(100, 190, 250), new Color(235, 248, 255), new Color(30, 75, 155), new Color(255, 200, 55)),
    CYBER_RAVEN("Cyber Raven", 190, "cyber-raven.png", new Color(48, 48, 60), new Color(110, 125, 145), new Color(24, 26, 36), new Color(180, 210, 225)),
    JUNGLE_PARROT("Jungle Parrot", 250, "jungle-parrot.png", new Color(30, 190, 75), new Color(255, 225, 45), new Color(10, 165, 170), new Color(255, 95, 65)),
    ROYAL_PEACOCK("Royal Peacock", 330, "royal-peacock.png", new Color(125, 45, 210), new Color(220, 185, 255), new Color(25, 65, 190), new Color(255, 205, 45)),
    BUBBLEGUM_FLAMINGO("Bubblegum Flamingo", 420, "bubblegum-flamingo.png", new Color(255, 85, 165), new Color(255, 205, 205), new Color(225, 20, 115), new Color(255, 125, 105)),
    SOLAR_EAGLE("Solar Eagle", 540, "solar-eagle.png", new Color(255, 205, 35), new Color(255, 250, 225), new Color(255, 160, 20), new Color(245, 180, 20)),
    SHADOW_BATBIRD("Shadow Batbird", 680, "shadow-batbird.png", new Color(46, 25, 70), new Color(145, 85, 190), new Color(75, 35, 110), new Color(210, 200, 255)),
    GALAXY_COMET("Galaxy Comet", 850, "galaxy-comet.png", new Color(45, 45, 175), new Color(100, 235, 255), new Color(65, 25, 140), new Color(205, 220, 240));

    /** Kept for the renderer API; illustrated skins have no procedural effect. */
    public enum Effect { NONE }

    public final String displayName;
    public final int price;
    public final String assetFile;
    public final Color body;
    public final Color belly;
    public final Color wing;
    public final Color beak;
    public final Effect effect = Effect.NONE;

    Skin(String displayName, int price, String assetFile, Color body, Color belly, Color wing, Color beak) {
        this.displayName = displayName;
        this.price = price;
        this.assetFile = assetFile;
        this.body = body;
        this.belly = belly;
        this.wing = wing;
        this.beak = beak;
    }

    public static Skin byName(String name) {
        for (Skin s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        return NEON_FALCON;
    }
}
