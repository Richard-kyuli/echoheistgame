package echoheist.ui;

import echoheist.engine.HeistSession;
import echoheist.engine.Rules;
import echoheist.engine.Simulation;
import java.awt.Graphics2D;

/** The header (level, objective, echo slots) and the footer timeline. */
final class HudRenderer {
    private static final int BAR_X = 24;
    private static final int BAR_WIDTH = 600;
    void draw(Graphics2D g, HeistSession session, int levelNumber) {
        drawHeader(g, session, levelNumber);
        drawTimeline(g, session);
    }
    private void drawHeader(Graphics2D g, HeistSession session, int levelNumber) {
        g.setColor(Theme.PANEL);
        g.fillRect(0, 0, Theme.WIDTH, Theme.HUD_HEIGHT);
        Theme.text(g, "HEIST " + levelNumber, 24, 24, Theme.bold(12), Theme.MUTED);
        Theme.text(g, session.level().name(), 24, 49, Theme.bold(22), Theme.TEXT);
        boolean hasLoot = session.run().hasLoot();
        Theme.centered(g, hasLoot ? "Get to the EXIT!" : "Steal the gem", Theme.WIDTH / 2.0, 40,
            Theme.bold(17), hasLoot ? Theme.EXIT : Theme.LOOT);
        int slots = session.level().maxEchoes();
        int x = Theme.WIDTH - 24 - slots * 34;
        Theme.text(g, "ECHOES (par " + session.level().par() + ")", x - 4, 20, Theme.bold(11), Theme.MUTED);
        for (int i = 0; i < slots; i++) {
            boolean used = i < session.echoes().size();
            g.setColor(used ? Theme.echo(i) : Theme.GRID);
            g.fillOval(x + i * 34, 28, 24, 24);
            Theme.centered(g, String.valueOf(i + 1), x + i * 34 + 12, 45, Theme.bold(12),
                used ? Theme.BACKGROUND : Theme.MUTED);
        }
    }
    private void drawTimeline(Graphics2D g, HeistSession session) {
        int top = Theme.HUD_HEIGHT + Theme.MAP_HEIGHT;
        g.setColor(Theme.PANEL);
        g.fillRect(0, top, Theme.WIDTH, Theme.FOOTER_HEIGHT);
        Simulation run = session.run();
        double progress = run.tick() / (double) Rules.LOOP_TICKS;
        double secondsLeft = (Rules.LOOP_TICKS - run.tick()) / (double) Rules.TICKS_PER_SECOND;
        g.setColor(Theme.GRID);
        g.fillRoundRect(BAR_X, top + 14, BAR_WIDTH, 10, 10, 10);
        g.setColor(secondsLeft < 5 ? Theme.DANGER : Theme.CALM);
        g.fillRoundRect(BAR_X, top + 14, (int) (BAR_WIDTH * progress), 10, 10, 10);
        // One thin track per echo, showing how long each past self keeps moving.

        for (int i = 0; i < session.echoes().size(); i++) {
            int width = BAR_WIDTH * (session.echoes().get(i).path().size() - 1) / Rules.LOOP_TICKS;
            g.setColor(Theme.echo(i));
            g.fillRoundRect(BAR_X, top + 31 + i * 8, width, 4, 4, 4);
        }
        Theme.text(g, String.format("%04.1fs", secondsLeft), BAR_X + BAR_WIDTH + 16, top + 25,
            Theme.bold(18), secondsLeft < 5 ? Theme.DANGER : Theme.TEXT);
        Theme.text(g, "SPACE save echo  R retry", 726, top + 25, Theme.plain(12), Theme.MUTED);
        Theme.text(g, "U    undo echo ESC   pause", 726, top + 45, Theme.plain(12), Theme.MUTED);
    }
}