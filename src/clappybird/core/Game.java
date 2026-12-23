package clappybird.core;

import clappybird.audio.Sfx;
import clappybird.audio.SoundManager;
import clappybird.data.SaveData;
import clappybird.screens.CasinoScreen;
import clappybird.screens.MenuScreen;
import clappybird.screens.PlayScreen;
import clappybird.screens.Screen;
import clappybird.screens.ShopScreen;
import clappybird.ui.Draw;
import clappybird.world.Background;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.Map;

/**
 * Central game context: owns shared services (save data, sound, scenery)
 * and the screen state machine, and routes input to the active screen.
 */
public class Game {
    private final GameWindow window;
    private final SaveData save;
    private final SoundManager sound;
    private final Background background;
    private final Map<GameState, Screen> screens = new EnumMap<>(GameState.class);

    private GameState state;
    private Screen current;
    private double fade;          // 1 = black, fades to 0 after a screen change
    private String toast;
    private double toastTime;
    private double time;

    public Game(GameWindow window) {
        this(window, GameState.MENU);
    }

    public Game(GameWindow window, GameState initial) {
        this.window = window;
        this.save = new SaveData();
        this.sound = new SoundManager();
        this.sound.setMuted(!save.isSoundOn());
        this.background = new Background();

        screens.put(GameState.MENU, new MenuScreen(this));
        screens.put(GameState.PLAYING, new PlayScreen(this));
        screens.put(GameState.SHOP, new ShopScreen(this));
        screens.put(GameState.CASINO, new CasinoScreen(this));
        setState(initial, false);
    }

    public void setState(GameState next) {
        setState(next, true);
    }

    private void setState(GameState next, boolean withSound) {
        if (next == GameState.MENU && window != null && window.hasExternalMenu()) {
            // launched from the start menu: close this window and go back to it
            if (current != null) current.onExit();
            sound.play(Sfx.CLICK);
            SwingUtilities.invokeLater(window::returnToMenu);
            return;
        }
        if (current != null) current.onExit();
        state = next;
        current = screens.get(next);
        current.onEnter();
        fade = 1;
        if (withSound) sound.play(Sfx.SWOOSH, 0.6f, 1f);
    }

    public void update(double dt) {
        time += dt;
        fade = Math.max(0, fade - dt * 4);
        if (toastTime > 0) toastTime -= dt;
        current.update(dt);
    }

    public void render(Graphics2D g) {
        current.render(g);

        if (toastTime > 0 && toast != null) {
            double a = Math.min(1, toastTime * 3);
            g.setFont(Draw.font(26));
            int w = Draw.textWidth(g, toast) + 60;
            double y = 90 - (1 - Math.min(1, (2.2 - toastTime) * 6)) * 30;
            Draw.panel(g, (Config.WIDTH - w) / 2.0, y, w, 52, Draw.withAlpha(new Color(40, 30, 60), 0.9 * a));
            Draw.textCentered(g, toast, Config.WIDTH / 2.0, y + 26, Draw.withAlpha(Color.WHITE, a));
        }

        if (fade > 0) {
            g.setColor(Draw.withAlpha(Color.BLACK, fade * 0.85));
            g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);
        }
    }

    // ---- input routing ----
    public void mousePressed(int x, int y, int button) { current.mousePressed(x, y, button); }
    public void mouseReleased(int x, int y, int button) { current.mouseReleased(x, y, button); }
    public void mouseMoved(int x, int y) { current.mouseMoved(x, y); }

    public void keyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_F11) {
            toggleFullScreen();
            return;
        }
        if (keyCode == KeyEvent.VK_M) {
            toggleSound();
            return;
        }
        current.keyPressed(keyCode);
    }

    // ---- services ----
    public SaveData save() { return save; }
    public SoundManager sound() { return sound; }
    public Background background() { return background; }
    public GameState state() { return state; }
    public double time() { return time; }
    public boolean isFullScreen() { return window != null && window.isFullScreen(); }
    public void toggleFullScreen() { if (window != null) window.toggleFullScreen(); }

    public void toggleSound() {
        boolean on = !save.isSoundOn();
        save.setSoundOn(on);
        sound.setMuted(!on);
        save.save();
        if (on) sound.play(Sfx.CLICK);
        showToast(on ? "Sound on" : "Sound off");
    }

    public void showToast(String message) {
        toast = message;
        toastTime = 2.2;
    }

    public void quit() {
        if (window != null) window.quit();
        else shutdown();
    }

    public void shutdown() {
        save.save();
        sound.shutdown();
    }
}
