/**
 * Lets the game start with {@code java CB_StartMenu}: compile from the {@code src} folder
 * with {@code javac CB_StartMenu.java} (javac finds and compiles the rest by itself), then
 * run {@code java CB_StartMenu}. It only hands over to the real start menu,
 * {@code clappybird.launcher.CB_StartMenu}.
 */
public final class CB_StartMenu {
    private CB_StartMenu() {}

    public static void main(String[] args) {
        clappybird.launcher.CB_StartMenu.main(args);
    }
}
