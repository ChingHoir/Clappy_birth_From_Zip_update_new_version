package clappybird.screens;

import java.awt.Graphics2D;

/** A full-screen game mode (menu, gameplay, shop, casino). Coordinates are virtual. */
public interface Screen {
    void onEnter();

    default void onExit() {}

    void update(double dt);

    void render(Graphics2D g);

    default void mousePressed(int x, int y, int button) {}

    default void mouseReleased(int x, int y, int button) {}

    default void mouseMoved(int x, int y) {}

    default void keyPressed(int keyCode) {}
}
