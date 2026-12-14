package echoheist.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/** Colors, fonts and small drawing helpers for the "midnight blueprint" look. */

final class Theme{
    static final int TILE = 48;
    static final int WIDTH = 960;
    static final int HUD_HEIGHT = 64;
    static final int MAP_HEIGHT = 576;
    static final int FOOTER_HEIGHT = 64;
    static final int HEIGHT = HUD_HEIGHT + MAP_HEIGHT + FOOTER_HEIGHT;
    static final Color BACKGROUND = new Color(0x0B1020);
    static final Color FLOOR = new Color(0x111A30);
    static final Color GRID = new Color(0x1B2846);
    static final Color WALL = new Color(0x243459);
    static final Color WALL_EDGE = new Color(0x4C6BA8);
    static final Color PANEL = new Color(0x131C33);
    static final Color TEXT = new Color(0xE6EEFF);
    static final Color MUTED = new Color(0x8294BD);
    static final Color PLAYER = new Color(0xF5F7FF);
    static final Color LOOT = new Color(0xFFD166);
    static final Color DANGER = new Color(0xFF4D6D);
    static final Color CALM = new Color(0x7CC6FF);
    static final Color EXIT = new Color(0x4ADE80);
    private static final Color[] ECHOES = {new Color(0x38E8D0), new Color(0xB48CFF), new Color(0xFF9F5A)};
    private static final Color[] CHANNELS = {new Color(0x38BDF8), new Color(0xF472B6), new Color(0xA3E635)};
    private Theme() { }
    static Color echo(int index) { return ECHOES[index % ECHOES.length]; }
    static Color channel(char letter) { return CHANNELS[(letter - 'a') % CHANNELS.length]; }
    static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
    static Font bold(int size) { return new Font(Font.SANS_SERIF, Font.BOLD, size); }
    static Font plain(int size) { return new Font(Font.SANS_SERIF, Font.PLAIN, size); }
    static void centered(Graphics2D g, String text, double cx, double baseline, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, (float) (cx - g.getFontMetrics().stringWidth(text) / 2.0), (float) baseline);
        g.setColor(color);
        g.drawString(text, (float) (cx - g.getFontMetrics().stringWidth(text) / 2.0), (float) baseline);
    }
    static void text(Graphics2D g, String text, int x, int y, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
