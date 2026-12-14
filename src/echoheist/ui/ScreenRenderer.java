package echoheist.ui;

import echoheist.model.Level;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Path2D;
import java.util.List;
/** Full-screen title menu and the card overlays shown on top if the game. */
final class ScreenRenderer{
    private static final int CARD_W = 164;
    private static final int CARD_H = 150;
    private static final int CARD_GAP = 16;
    /** Bounds of a level card on the title screen, used for drawing and mouse hits. */
    Rectangle levelCard(int index, int count) {
        int total = count * CARD_W + (count - 1) * CARD_GAP;
        int x = (Theme.WIDTH - total) / 2 + index * (CARD_W + CARD_GAP);
        return new Rectangle(x, 380, CARD_W, CARD_H);
    }
    void title(Graphics2D g, List<Level> levels, ProgressStore progress, int selected, double time) {
        g.setColor(Theme.BACKGROUND);
        g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
        g.setStroke(new BasicStroke(1));
        g.setColor(Theme.GRID);
        for (int x = 0; x <= Theme.WIDTH; x += Theme.TILE) g.drawLine(x, 0, x, Theme.HEIGHT);
        for (int y = 0; y <= Theme.HEIGHT; y += Theme.TILE) g.drawLine(0, y, Theme.WIDTH, y);
        // Offset, fading copies of the title: the "echo" motif.
        for (int i = 3; i >= 0; i--) {
            double drift = Math.sin(time * 1.5) * 4 * i + i * 7;
            Color color = i == 0 ? Theme.TEXT : Theme.alpha(Theme.echo(i - 1), 150 - i * 30);
            Theme.centered(g, "ECHO HEIST", Theme.WIDTH / 2.0 + drift, 190 + i * 5, Theme.bold(82), color);
        }
        Theme.centered(g, "One thief. Thirty seconds. As many of you as it takes.",
            Theme.WIDTH / 2.0, 260, Theme.plain(19), Theme.MUTED);
        for (int i = 0; i < levels.size(); i++) {
            drawLevelCard(g, levels.get(i), i, levels.size(), progress, i == selected);
        }
        Theme.centered(g, "ARROWS to Choose ENTER or click to play", Theme.WIDTH / 2.0, 600,
            Theme.plain(15), Theme.MUTED);
        Theme.centered(g, "Move with WASD or the arrow keys", Theme.WIDTH / 2.0, 626, Theme.plain(15), Theme.MUTED);
    }
    private void drawLevelCard(Graphics2D g, Level level, int i, int count, ProgressStore progress, boolean selected) {
        Rectangle r = levelCard(i, count);
        boolean unlocked = progress.isUnlocked(i);
        g.setColor(Theme.PANEL);
        g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        g.setColor(selected ? Theme.CALM : Theme.GRID);
        g.setStroke(new BasicStroke(selected ? 3 : 1));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        double cx = r.getCenterX();
        Theme.centered(g, String.valueOf(i + 1), cx, r.y + 55, Theme.bold(38), unlocked ? Theme.TEXT : Theme.MUTED);
        Theme.centered(g, unlocked ? level.name() : "Locked", cx, r.y + 88, Theme.bold(14),
            unlocked ? Theme.TEXT : Theme.MUTED);
        stars(g, cx, r.y + 120, 11, progress.stars(i));
    }
    void briefing(Graphics2D g, Level level, int number) {
        card(g, "HEIST" + number, level.name(), Theme.CALM);
        wrapped(g, level.hint(), 350);
        footer(g, "Press ENTER to begin");
    }
    void paused(Graphics2D g, Level level) {
        card(g, "PAUSED", level.name(), Theme.CALM);
        wrapped(g, level.hint(), 350);
        footer(g, "ENTER resume     Q quit to menu");
    }
    void failed(Graphics2D g, String headline, String detail) {
        card(g, "RUN FAILED", headline, Theme.DANGER);
        wrapped(g, detail, 350);
        footer(g, "ENTER retry      U undo last echo    ESC menu");
    }
    void won(Graphics2D g, Level level, int echoesUsed, boolean hasNext) {
        card(g, "HEIST COMPLETE", "Clean getaway", Theme.EXIT);
        stars(g, Theme.WIDTH / 2.0, 355, 26, level.starsFor(echoesUsed));
        Theme.centered(g, "Echoes used: " + echoesUsed + " (par" +level.par() + ")",
            Theme.WIDTH / 2.0, 415, Theme.plain(16), Theme.MUTED);
        footer(g, (hasNext ? "ENTER next heist" : "ENTER finish") + "   R replay    ESC menu");
    }
    private void card(Graphics2D g, String eyebrow, String headline, Color accent) {
        g.setColor(Theme.alpha(Theme.BACKGROUND, 190));
        g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
        g.setColor(Theme.PANEL);
        g.fillRoundRect(220, 200, 520, 290, 24, 24);
        g.setColor(accent);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(220, 200, 520, 290, 24, 24);
        Theme.centered(g, eyebrow, Theme.WIDTH / 2.0, 245, Theme.bold(13), accent);
        Theme.centered(g, headline, Theme.WIDTH / 2.0, 290, Theme.bold(32), Theme.TEXT);
    }
    private void footer(Graphics2D g, String text) {
        Theme.centered(g, text, Theme.WIDTH / 2.0, 462, Theme.bold(14), Theme.CALM);
    }
    private void wrapped(Graphics2D g, String text, int y) {
        g.setFont(Theme.plain(17));
        var metrics = g.getFontMetrics();
        var line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && metrics.stringWidth(line + " " + word) > 440) {
                Theme.centered(g, line.toString(), Theme.WIDTH / 2.0, y, Theme.plain(17), Theme.MUTED);
                line.setLength(0);
                y += 26;
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        Theme.centered(g, line.toString(), Theme.WIDTH / 2.0, y, Theme.plain(17), Theme.MUTED);
    }
    private void stars(Graphics2D g, double cx, double cy, double radius, int earned) {
        for (int s = 0; s < 3; s++) {
            double x = cx + (s - 1) * radius * 2.4;
            Path2D star = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double r = i % 2 == 0 ? radius : radius * 0.45;
                double a = -Math.PI / 2 + i * Math.PI / 5;
                double pointX = x + r * Math.cos(a);
                double pointY = cy + r * Math.sin(a);
                if (i == 0) star.moveTo(pointX, pointY);
                else star.lineTo(pointX, pointY);
            }
            star.closePath();
            g.setColor(s < earned ? Theme.LOOT : Theme.GRID);
            g.fill(star);
        }
    }
}