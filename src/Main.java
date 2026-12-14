import echoheist.ui.GameWindow;
import javax.swing.SwingUtilities;
/** Application entry point. */

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        System.setProperty("sun.java2d.opengl", "true");
        SwingUtilities.invokeLater(() -> new GameWindow().open());
    }
}