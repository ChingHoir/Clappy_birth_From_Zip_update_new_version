package clappybird.screens;

import clappybird.core.Config;
import clappybird.core.Game;
import clappybird.core.GameState;
import clappybird.ui.Button;
import clappybird.ui.Draw;
import clappybird.world.Bird;
import clappybird.world.ParticleSystem;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/** Start menu: play, shop, casino, settings and quit. */
public class MenuScreen extends BaseScreen {
    private final ParticleSystem particles = new ParticleSystem();
    private final Button soundBtn;
    private final Button screenBtn;
    private double time;
    private double quitArmed;

    public MenuScreen(Game game) {
        super(game);
        double cx = Config.WIDTH / 2.0;
        addButton(Button.centered(cx, 250, 340, 78, "PLAY", new Color(80, 190, 90), () -> game.setState(GameState.PLAYING)));
        addButton(Button.centered(cx, 346, 340, 66, "Shop", new Color(230, 150, 40), () -> game.setState(GameState.SHOP)));
        addButton(Button.centered(cx, 428, 340, 66, "Casino", new Color(200, 70, 120), () -> game.setState(GameState.CASINO)));
        soundBtn = addButton(new Button(cx - 170, 512, 164, 54, "", new Color(90, 110, 200), game::toggleSound));
        screenBtn = addButton(new Button(cx + 6, 512, 164, 54, "", new Color(90, 110, 200), game::toggleFullScreen));
        addButton(Button.centered(cx, 584, 340, 54, "Quit", new Color(200, 80, 80), game::quit));
        soundBtn.setFontSize(20);
        screenBtn.setFontSize(20);
    }

    @Override
    public void onEnter() {
        time = 0;
        quitArmed = 0;
        particles.clear();
    }

    @Override
    public void update(double dt) {
        time += dt;
        quitArmed = Math.max(0, quitArmed - dt);
        game.background().update(dt, 60);
        particles.update(dt);
        if (Math.random() < dt * 1.2) {
            particles.emit(ParticleSystem.Kind.SPARK, 140 + Math.random() * 260, 260 + Math.random() * 240, 1,
                    new Color(255, 250, 200), 30, 1.2, 6);
        }
        soundBtn.setLabel(game.save().isSoundOn() ? "Sound: On" : "Sound: Off");
        screenBtn.setLabel(game.isFullScreen() ? "Windowed" : "Full Screen");
        updateButtons(dt);
    }

    @Override
    public void render(Graphics2D g) {
        game.background().renderSky(g);
        game.background().renderGround(g);

        // title with a wave running through the letters
        String title = "CLAPPY BIRD";
        g.setFont(Draw.font(104));
        int total = Draw.textWidth(g, title);
        double x = Config.WIDTH / 2.0 - total / 2.0;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            int w = Draw.textWidth(g, ch);
            double wave = Math.sin(time * 3 - i * 0.5) * 8;
            Color fill = i < 6 ? new Color(255, 214, 80) : new Color(255, 130, 90);
            if (!ch.equals(" ")) Draw.outlined(g, ch, x + w / 2.0, 130 + wave, fill, new Color(90, 40, 20), 7f);
            x += w;
        }
        g.setFont(Draw.font(22));
        Draw.textCentered(g, "Clap your wings. Dodge the pillars. Get rich.", Config.WIDTH / 2.0, 205,
                new Color(255, 255, 255, 230));

        // hero bird
        Bird.draw(g, game.save().getSelectedSkin(), 270, birdY(), Math.sin(time * 3.2 + 1) * 0.08,
                clapPhase(), time, 3.2, 1f);
        particles.render(g);
        g.setFont(Draw.font(20));
        Draw.textCentered(g, game.save().getSelectedSkin().displayName, 270, 520, Color.WHITE);

        // stats
        double sx = 930, sy = 270;
        Draw.panel(g, sx, sy, 270, 230, new Color(40, 34, 70, 200));
        g.setFont(Draw.font(26));
        Draw.textCentered(g, "Stats", sx + 135, sy + 34, new Color(255, 220, 120));
        g.setFont(Draw.font(20));
        Draw.text(g, "Best score", sx + 24, sy + 82, Color.WHITE);
        Draw.text(g, String.valueOf(game.save().getHighScore()), sx + 190, sy + 82, new Color(255, 220, 120));
        Draw.text(g, "Games", sx + 24, sy + 118, Color.WHITE);
        Draw.text(g, String.valueOf(game.save().getGamesPlayed()), sx + 190, sy + 118, new Color(255, 220, 120));
        Draw.text(g, "Coins earned", sx + 24, sy + 154, Color.WHITE);
        Draw.text(g, String.valueOf(game.save().getLifetimeCoins()), sx + 190, sy + 154, new Color(255, 220, 120));
        Draw.text(g, "Top jackpot", sx + 24, sy + 190, Color.WHITE);
        Draw.text(g, String.valueOf(game.save().getBiggestWin()), sx + 190, sy + 190, new Color(255, 220, 120));

        Draw.panel(g, 20, 20, 210, 58, new Color(40, 34, 70, 190));
        Draw.coinCounter(g, 36, 49, game.save().getCoins(), 32);

        renderButtons(g);

        g.setFont(Draw.font(16));
        Draw.textCentered(g, "SPACE play   |   S shop   |   C casino   |   M mute   |   F11 full screen   |   Esc quit",
                Config.WIDTH / 2.0, Config.HEIGHT - 22, new Color(255, 255, 255, 210));
    }

    private double birdY() {
        return 380 + Math.sin(time * 3.2) * 12;
    }

    private double clapPhase() {
        double period = 0.55;
        double t = (time % period) / period;
        return Math.max(0, 1 - t * 2.2);
    }

    @Override
    public void keyPressed(int key) {
        switch (key) {
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_ENTER:
                game.setState(GameState.PLAYING);
                break;
            case KeyEvent.VK_S:
                game.setState(GameState.SHOP);
                break;
            case KeyEvent.VK_C:
                game.setState(GameState.CASINO);
                break;
            case KeyEvent.VK_ESCAPE:
                if (quitArmed > 0) {
                    game.quit();
                } else {
                    quitArmed = 2.2;
                    game.showToast("Press Esc again to quit");
                }
                break;
            default:
                break;
        }
    }
}
