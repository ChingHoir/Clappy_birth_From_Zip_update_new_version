package clappybird.launcher;

import clappybird.core.GameState;
import clappybird.core.GameWindow;

/**
 * "Start Game" from the start menu: opens the game window straight into a run.
 * Choosing "Menu" in the game closes it and reopens the start menu.
 */
public class FlappyBird {
    public FlappyBird() {
        new GameWindow(StartMenu.startFullScreen(), GameState.PLAYING, StartMenu::initializeStartMenu).start();
    }
}
