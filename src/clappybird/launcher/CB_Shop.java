package clappybird.launcher;

import clappybird.core.Config;
import clappybird.core.GameState;
import clappybird.core.GameWindow;

import javax.swing.JFrame;

/**
 * The shop window, opened by "Shop" in the start menu: bird skins, the coin magnet and
 * crash shields, paid for with the coins saved by every game mode.
 *
 * <p>The menu frame is passed in and only hidden meanwhile, so its music keeps playing.
 * "Back" closes the shop and shows that same menu frame again.</p>
 */
public class CB_Shop extends GameWindow {
    public CB_Shop(JFrame menuFrame) {
        super(CB_StartMenu.startFullScreen(), GameState.SHOP, () -> {
            menuFrame.setVisible(true);
            menuFrame.toFront();
        });
        setTitle(Config.TITLE + " - Shop");
        start();
    }
}
