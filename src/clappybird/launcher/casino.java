package clappybird.launcher;

import clappybird.core.GameState;
import clappybird.core.GameWindow;

/**
 * "Casino" from the start menu: opens the game window on the slot machine.
 * "Back" closes it and reopens the start menu.
 *
 * <p>The lower-case class name is kept on purpose, so that the menu can call
 * {@code new casino()} as the specification requires.</p>
 */
public class casino {
    public casino() {
        new GameWindow(CB_StartMenu.startFullScreen(), GameState.CASINO, CB_StartMenu::initializeStartMenu).start();
    }
}
