package clappybird.launcher;

import clappybird.core.Config;
import clappybird.core.GameState;
import clappybird.core.GameWindow;

/**
 * The casino mini-game in its own window, opened by "Casino" in the start menu: the Lucky
 * Feather slot machine with bets, a lever and double-or-nothing, played with saved coins.
 * "Back" closes it and reopens the start menu.
 *
 * <p>The lower-case class name is kept on purpose, so that the menu can call
 * {@code new casino()} as the specification requires.</p>
 */
public class casino extends GameWindow {
    public casino() {
        super(CB_StartMenu.startFullScreen(), GameState.CASINO, CB_StartMenu::initializeStartMenu);
        setTitle(Config.TITLE + " - Casino");
        start();
    }
}
