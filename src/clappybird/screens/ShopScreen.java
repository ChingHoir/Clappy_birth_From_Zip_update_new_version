package clappybird.screens;

import clappybird.audio.Sfx;
import clappybird.core.Config;
import clappybird.core.Game;
import clappybird.core.GameState;
import clappybird.data.SaveData;
import clappybird.data.Skin;
import clappybird.ui.Button;
import clappybird.ui.Draw;
import clappybird.world.Bird;
import clappybird.world.ParticleSystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.EnumMap;
import java.util.Map;

/** Spend coins on bird skins and upgrades (coin magnet, crash shields). */
public class ShopScreen extends BaseScreen {
    private static final int CARD_W = 230;
    private static final int CARD_H = 196;
    private static final int GAP = 20;
    private static final int GRID_X = (Config.WIDTH - (CARD_W * 4 + GAP * 3)) / 2;
    private static final int GRID_Y = 108;
    private static final int UPGRADE_Y = 532;

    private final Map<Skin, Button> skinButtons = new EnumMap<>(Skin.class);
    private final Button magnetBtn;
    private final Button shieldBtn;
    private final ParticleSystem particles = new ParticleSystem();
    private double time;

    public ShopScreen(Game game) {
        super(game);
        Skin[] skins = Skin.values();
        for (int i = 0; i < skins.length; i++) {
            Skin s = skins[i];
            double cx = cardX(i), cy = cardY(i);
            Button b = addButton(new Button(cx + 20, cy + CARD_H - 50, CARD_W - 40, 38, "", new Color(80, 190, 90),
                    () -> buySkin(s)));
            b.setFontSize(20);
            b.setDisabledAction(() -> needMore(s.price));
            skinButtons.put(s, b);
        }
        double uw = (CARD_W * 4 + GAP * 3 - GAP) / 2.0;
        magnetBtn = addButton(new Button(GRID_X + uw - 190, UPGRADE_Y + 42, 170, 46, "", new Color(80, 190, 90), this::buyMagnet));
        shieldBtn = addButton(new Button(GRID_X + uw + GAP + uw - 190, UPGRADE_Y + 42, 170, 46, "", new Color(80, 190, 90), this::buyShield));
        magnetBtn.setFontSize(20);
        shieldBtn.setFontSize(20);
        magnetBtn.setDisabledAction(() -> {
            if (game.save().getMagnetLevel() < Config.MAGNET_PRICES.length) {
                needMore(Config.MAGNET_PRICES[game.save().getMagnetLevel()]);
            } else {
                game.showToast("Magnet is fully upgraded");
            }
        });
        shieldBtn.setDisabledAction(() -> needMore(Config.SHIELD_PRICE));
        addButton(new Button(Config.WIDTH - 190, 24, 166, 56, "Back", new Color(100, 120, 210),
                () -> game.setState(GameState.MENU)));
    }

    private static double cardX(int i) { return GRID_X + (i % 4) * (CARD_W + GAP); }
    private static double cardY(int i) { return GRID_Y + (i / 4) * (CARD_H + GAP); }

    @Override
    public void onEnter() {
        particles.clear();
        refresh();
    }

    private void refresh() {
        SaveData s = game.save();
        for (Map.Entry<Skin, Button> e : skinButtons.entrySet()) {
            Skin skin = e.getKey();
            Button b = e.getValue();
            if (s.getSelectedSkin() == skin) {
                b.setLabel("Equipped");
                b.setColor(new Color(120, 120, 150));
                b.setEnabled(true);
            } else if (s.owns(skin)) {
                b.setLabel("Equip");
                b.setColor(new Color(90, 110, 200));
                b.setEnabled(true);
            } else {
                b.setLabel("Buy  " + skin.price);
                b.setColor(new Color(80, 190, 90));
                b.setEnabled(s.getCoins() >= skin.price);
            }
        }
        int lvl = s.getMagnetLevel();
        if (lvl >= Config.MAGNET_PRICES.length) {
            magnetBtn.setLabel("Maxed out");
            magnetBtn.setEnabled(false);
        } else {
            int price = Config.MAGNET_PRICES[lvl];
            magnetBtn.setLabel((lvl == 0 ? "Buy  " : "Upgrade  ") + price);
            magnetBtn.setEnabled(s.getCoins() >= price);
        }
        shieldBtn.setLabel("Buy  " + Config.SHIELD_PRICE);
        shieldBtn.setEnabled(s.getCoins() >= Config.SHIELD_PRICE);
    }

    private void needMore(int price) {
        int missing = price - game.save().getCoins();
        if (missing > 0) game.showToast("You need " + missing + " more coins");
    }

    private void celebrate(double x, double y) {
        game.sound().play(Sfx.PURCHASE);
        particles.emit(ParticleSystem.Kind.CONFETTI, x, y, 36, Color.WHITE, 360, 1.3, 11);
        game.save().save();
        refresh();
    }

    private void buySkin(Skin skin) {
        SaveData s = game.save();
        int idx = skin.ordinal();
        if (s.owns(skin)) {
            s.setSelectedSkin(skin);
            s.save();
            refresh();
            return;
        }
        if (s.spend(skin.price)) {
            s.unlock(skin);
            s.setSelectedSkin(skin);
            game.showToast(skin.displayName + " unlocked!");
            celebrate(cardX(idx) + CARD_W / 2.0, cardY(idx) + 70);
        } else {
            game.sound().play(Sfx.DENY);
            needMore(skin.price);
        }
    }

    private void buyMagnet() {
        SaveData s = game.save();
        int lvl = s.getMagnetLevel();
        if (lvl >= Config.MAGNET_PRICES.length) return;
        if (s.spend(Config.MAGNET_PRICES[lvl])) {
            s.setMagnetLevel(lvl + 1);
            game.showToast("Coin Magnet level " + (lvl + 1));
            celebrate(magnetBtn.getX() + 100, magnetBtn.getY() - 20);
        }
    }

    private void buyShield() {
        SaveData s = game.save();
        if (s.spend(Config.SHIELD_PRICE)) {
            s.setShields(s.getShields() + 1);
            game.showToast("Shield bought (" + s.getShields() + " owned)");
            celebrate(shieldBtn.getX() + 100, shieldBtn.getY() - 20);
        }
    }

    @Override
    public void update(double dt) {
        time += dt;
        game.background().update(dt, 40);
        particles.update(dt);
        updateButtons(dt);
    }

    @Override
    public void render(Graphics2D g) {
        game.background().renderSky(g);
        game.background().renderGround(g);
        g.setColor(new Color(20, 14, 40, 110));
        g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        g.setFont(Draw.font(60));
        Draw.outlined(g, "Shop", Config.WIDTH / 2.0, 56, new Color(255, 214, 80), new Color(90, 40, 20), 5f);
        Draw.panel(g, 20, 24, 210, 56, new Color(40, 34, 70, 220));
        Draw.coinCounter(g, 36, 52, game.save().getCoins(), 32);

        Skin[] skins = Skin.values();
        for (int i = 0; i < skins.length; i++) renderSkinCard(g, skins[i], cardX(i), cardY(i));
        renderUpgrades(g);
        renderButtons(g);
        particles.render(g);
    }

    private void renderSkinCard(Graphics2D g, Skin skin, double x, double y) {
        SaveData s = game.save();
        boolean selected = s.getSelectedSkin() == skin;
        boolean owned = s.owns(skin);
        Draw.panel(g, x, y, CARD_W, CARD_H, owned ? new Color(70, 60, 120, 235) : new Color(50, 44, 80, 235));
        if (selected) {
            float glow = (float) (0.6 + 0.4 * Math.sin(time * 4));
            g.setStroke(new BasicStroke(5f));
            g.setColor(Draw.withAlpha(new Color(255, 220, 90), glow));
            g.draw(new RoundRectangle2D.Double(x - 3, y - 3, CARD_W + 6, CARD_H + 6, 34, 34));
        }
        double clap = Math.max(0, 1 - ((time + skin.ordinal() * 0.13) % 0.7) / 0.7 * 2.2);
        Bird.draw(g, skin, x + CARD_W / 2.0 - 6, y + 60 + Math.sin(time * 3 + skin.ordinal()) * 4, 0,
                clap, time + skin.ordinal(), 1.4, owned ? 1f : 0.85f, false);
        g.setFont(Draw.font(22));
        Draw.textCentered(g, skin.displayName, x + CARD_W / 2.0, y + 110, Color.WHITE);
        if (skin.effect != Skin.Effect.NONE) {
            g.setFont(Draw.font(14));
            String fx = skin.effect == Skin.Effect.RAINBOW ? "shifting colours" : skin.effect == Skin.Effect.GHOST ? "spooky glow" : "shiny";
            Draw.textCentered(g, fx, x + CARD_W / 2.0, y + 132, new Color(200, 200, 255));
        }
    }

    private void renderUpgrades(Graphics2D g) {
        double uw = (CARD_W * 4 + GAP * 3 - GAP) / 2.0;
        double h = 130;
        SaveData s = game.save();

        // magnet
        double x = GRID_X;
        Draw.panel(g, x, UPGRADE_Y, uw, h, new Color(50, 44, 80, 235));
        Draw.magnet(g, x + 60, UPGRADE_Y + 62, 1.4);
        g.setFont(Draw.font(24));
        Draw.text(g, "Coin Magnet", x + 110, UPGRADE_Y + 38, Color.WHITE);
        g.setFont(Draw.font(16));
        Draw.text(g, "Pulls nearby", x + 110, UPGRADE_Y + 62, new Color(210, 210, 240));
        Draw.text(g, "coins to you.", x + 110, UPGRADE_Y + 82, new Color(210, 210, 240));
        int lvl = s.getMagnetLevel();
        for (int i = 0; i < Config.MAGNET_PRICES.length; i++) {
            g.setColor(i < lvl ? new Color(255, 210, 70) : new Color(90, 84, 130));
            g.fill(new RoundRectangle2D.Double(x + 200 + i * 30, UPGRADE_Y + 106, 24, 14, 7, 7));
        }
        g.setFont(Draw.font(14));
        Draw.text(g, "Level " + lvl + "/" + Config.MAGNET_PRICES.length, x + 110, UPGRADE_Y + 118, new Color(210, 210, 240));

        // shield
        x = GRID_X + uw + GAP;
        Draw.panel(g, x, UPGRADE_Y, uw, h, new Color(50, 44, 80, 235));
        Bird.drawShield(g, x + 60, UPGRADE_Y + 62, time);
        g.setFont(Draw.font(24));
        Draw.text(g, "Crash Shield", x + 110, UPGRADE_Y + 38, Color.WHITE);
        g.setFont(Draw.font(16));
        Draw.text(g, "Survive one crash", x + 110, UPGRADE_Y + 62, new Color(210, 210, 240));
        Draw.text(g, "on your next run.", x + 110, UPGRADE_Y + 82, new Color(210, 210, 240));
        g.setFont(Draw.font(14));
        Draw.text(g, "Owned: " + s.getShields(), x + 110, UPGRADE_Y + 118, new Color(170, 235, 255));
    }

    @Override
    public void keyPressed(int key) {
        if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_BACK_SPACE) game.setState(GameState.MENU);
    }
}
