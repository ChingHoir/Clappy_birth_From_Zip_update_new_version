package clappybird.launcher;

import clappybird.core.GameState;
import clappybird.core.GameWindow;

import javax.swing.JFrame;

/**
 * "Shop" from the start menu: opens the game window on the shop screen while the
 * (hidden) menu frame and its music stay alive. "Back" closes the shop and shows
 * the same menu frame again.
 */
public class CB_Shop {
    public CB_Shop(JFrame menuFrame) {
        new GameWindow(CB_StartMenu.startFullScreen(), GameState.SHOP, () -> {
            menuFrame.setVisible(true);
            menuFrame.toFront();
        }).start();
    }
}
