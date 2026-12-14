package echoheist.ui;

import javax.swing.JFrame;
/** The top-level application window. */
public final class GameWindow {
    public void open() {
        JFrame frame = new JFrame("Echo Heist");
        GamePanel panel = new GamePanel();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        panel.start();
    }
}