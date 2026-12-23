package clappybird.screens;

import clappybird.audio.Sfx;
import clappybird.core.Game;
import clappybird.ui.Button;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Shared button handling for screens. */
public abstract class BaseScreen implements Screen {
    protected final Game game;
    protected final List<Button> buttons = new ArrayList<>();

    protected BaseScreen(Game game) {
        this.game = game;
    }

    protected Button addButton(Button b) {
        buttons.add(b);
        return b;
    }

    protected void updateButtons(double dt) {
        for (Button b : buttons) b.update(dt);
    }

    protected void renderButtons(Graphics2D g) {
        for (Button b : buttons) b.render(g);
    }

    /** Returns true if a button consumed the click. */
    protected boolean clickButtons(int x, int y) {
        for (int i = buttons.size() - 1; i >= 0; i--) {
            Button b = buttons.get(i);
            if (b.contains(x, y)) {
                if (b.isEnabled()) {
                    game.sound().play(Sfx.CLICK);
                    b.click();
                } else {
                    game.sound().play(Sfx.DENY);
                    b.clickDisabled();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void mouseMoved(int x, int y) {
        for (Button b : buttons) b.setHover(b.contains(x, y));
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        if (button == MouseEvent.BUTTON1) clickButtons(x, y);
    }
}
