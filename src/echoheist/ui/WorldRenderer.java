package echoheist.ui;

import static echoheist.ui.Theme.TILE;
import echoheist.engine.Echo;
import echoheist.engine.Guard;
import echoheist.engine.Rules;
import echoheist.engine.Simulation;
import echoheist.engine.Vision;
import echoheist.model.Tile;
import echoheist.model.Level;
import echoheist.model.Vec;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Draws the map and everything on it. Origin is the map's top-left corner. */
final class WorldRenderer{
    private static final int CONE_RAYS = 48;
    private static final int TRAIL_TICKS = 90;
    /** Draws the world; {@code time} is a free-running clock in seconds for animation. */

    void draw(Graphics2D g, Simulation run, double time) {
        drawTiles(g, run, time);
        drawNoises(g, run);
        drawLoot(g, run, time);
        run.guards().forEach(guard -> drawCone(g, run, guard));
        drawEchoes(g, run);
        drawThief(g, run.player(), Theme.PLAYER, 1f);
        if (run.hasLoot()) fillCircle(g, run.player().plus(0.2, -0.28), 7, Theme.LOOT);
        run.guards().forEach(guard -> drawGuard(g, guard));
    }
    private void drawTiles(Graphics2D g, Simulation run, double time) {
        Level level = run.level();
        for (int row = 0; row < Level.ROWS; row++) {
            for (int col = 0; col < Level.COLS; col++) {
                int x = col * TILE;
                int y = row * TILE;
                g.setColor(Theme.FLOOR);
                g.fillRect(x, y, TILE, TILE);
                g.setColor(Theme.GRID);
                g.setStroke(new BasicStroke(1));
                g.drawRect(x, y, TILE, TILE);
                switch (level.tile(col, row)) {
                    case WALL -> drawWall(g, level, col, row);
                    case NOISY -> drawCreaky(g, x, y);
                    case LASER -> drawLaser(g, level, col, row, run.tick());
                    case PLATE -> drawPlate(g, x, y, level.channel(col, row), run.isChannelActive(level.channel(col, row)));
                    case DOOR -> drawDoor(g, x, y, level.channel(col, row), !run.isSolid(col, row));
                    case EXIT -> drawExit(g, x, y, run.hasLoot(), time);
                    case FLOOR -> { }
                }
            }
        }
    }
    private void drawWall(Graphics2D g, Level level, int col, int row) {
        int x = col * TILE;
        int y = row * TILE;
        g.setColor(Theme.WALL);
        g.fillRect(x, y, TILE, TILE);
        g.setColor(Theme.WALL_EDGE);
        g.setStroke(new BasicStroke(2));
        // Outline only the faces that border open space, so walls read as solid blocks.
        if (row > 0 && level.tile(col, row - 1) != Tile.WALL) g.drawLine(x, y, x + TILE, y);
        if (row < Level.ROWS - 1 && level.tile(col, row + 1) != Tile.WALL) g.drawLine(x, y + TILE, x + TILE, y + TILE);
        if (col > 0 && level.tile(col - 1, row) != Tile.WALL) g.drawLine(x, y, x, y + TILE);
        if (col < Level.COLS - 1 && level.tile(col + 1, row) != Tile.WALL) g.drawLine(x + TILE, y, x + TILE, y + TILE);
    }
    private void drawCreaky(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x3A2F2A));
        g.fillRect(x + 2, y + 2, TILE - 3, TILE - 3);
        g.setColor(new Color(0xA68A6D));
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(x + 2, y + 16, x + TILE - 2, y + 16);
        g.drawLine(x + 2, y + 32, x + TILE - 2, y + 32);
        g.drawLine(x + 14, y + 20, x + 24, y + 27);
        g.drawLine(x + 24, y + 27, x + 33, y + 23);
    }
    private void drawLaser(Graphics2D g, Level level, int col, int row, int tick) {
        int x = col * TILE;
        int y = row * TILE;
        boolean on = Rules.laserOn(tick);
        boolean warning = !on && tick % Rules.LASER_PERIOD > Rules.LASER_PERIOD - 30;
        // Beams run between the walls that flank the opening.
        boolean verticalBeam = level.tile(col, row - 1) == Tile.WALL;
        for (int offset = 14; offset <= 34; offset += 10) {
            int x1 = verticalBeam ? x + offset : x;
            int y1 = verticalBeam ? y : y + offset;
            int x2 = verticalBeam ? x1 : x + TILE;
            int y2 = verticalBeam ? y + TILE : y1;
            if (on) {
                g.setColor(Theme.alpha(Theme.DANGER, 70));
                g.setStroke(new BasicStroke(7));
                g.drawLine(x1, y1, x2, y2);
            }
            g.setColor(Theme.alpha(Theme.DANGER, on ? 255 : warning && tick % 8 < 4 ? 160 : 40));
            g.setStroke(new BasicStroke(2));
            g.drawLine(x1, y1, x2, y2);
        }
    }
    private void drawPlate(Graphics2D g, int x, int y, char channel, boolean pressed) {
        Color color = Theme.channel(channel);
        int inset = pressed ? 11 : 8;
        g.setColor(Theme.alpha(color, pressed ? 150 : 45));
        g.fillRoundRect(x + inset, y + inset, TILE - 2 * inset, TILE - 2 * inset, 10, 10);
        Theme.centered(g, label(channel), x + TILE / 2.0, y + TILE / 2.0 + 6, Theme.bold(16), Theme.TEXT);
    }
    private void drawDoor(Graphics2D g, int x, int y, char channel, boolean open) {
        Color color = Theme.channel(channel);
        g.setColor(color);
        g.setStroke(new BasicStroke(2));
        if (open) {
            g.fillRect(x, y, TILE, 5);
            g.fillRect(x, y + TILE - 5, TILE, 5);
        } else {
            g.setColor(Theme.alpha(color, 90));
            g.fillRect(x + 4, y, TILE - 8, TILE);
            g.setColor(color);
            g.drawRect(x + 4, y + 1, TILE - 8, TILE - 2);
            Theme.centered(g, label(channel), x + TILE / 2.0, y + TILE / 2.0 + 7, Theme.bold(20), Theme.TEXT);
        }
    }
    private static String label(char channel) {
        return String.valueOf(Character.toUpperCase(channel));
    }
    private void drawExit(Graphics2D g, int x, int y, boolean armed, double time) {
        int glow = armed ? (int) (90 + 60 * Math.sin(time * 6)) : 30;
        g.setColor(Theme.alpha(Theme.EXIT, glow));
        g.fillRect(x + 3, y + 3, TILE - 6, TILE - 6);
        Theme.centered(g, "EXIT", x + TILE / 2.0, y + TILE / 2.0 + 4, Theme.bold(12),
            armed ? Theme.TEXT : Theme.EXIT);
    }
    private void drawLoot(Graphics2D g, Simulation run, double time) {
        if (run.hasLoot()) return;
        Vec p = run.level().loot();
        double cx = p.x() * TILE;
        double cy = p.y() * TILE + Math.sin(time * 3) * 3;
        glow(g, cx, cy, 34, Theme.LOOT, 110);
        Path2D gem = new Path2D.Double();
        gem.moveTo(cx, cy + 13);
        gem.lineTo(cx - 14, cy - 3);
        gem.lineTo(cx - 7, cy - 11);
        gem.lineTo(cx + 7, cy - 11);
        gem.lineTo(cx + 14, cy - 3);
        gem.closePath();
        g.setColor(Theme.LOOT);
        g.fill(gem);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(gem);
    }
    private void drawNoises(Graphics2D g, Simulation run) {
        for (Simulation.Noise noise : run.noises()) {
            double age = (run.tick() - noise.tick()) / (double) Rules.TICKS_PER_SECOND;
            if (age > 1.0) continue;
            double r = age * Rules.NOISE_RADIUS * TILE * 0.5;
            g.setColor(Theme.alpha(Theme.LOOT, (int) (170 * (1 - age))));
            g.setStroke(new BasicStroke(2));
            g.draw(new Ellipse2D.Double(noise.position().x() * TILE - r, noise.position().y() * TILE - r, 2 * r, 2 * r));
        }
    }
    private void drawCone(Graphics2D g, Simulation run, Guard guard) {
        Vec eye = guard.position();
        Path2D cone = new Path2D.Double();
        cone.moveTo(eye.x() * TILE, eye.y() * TILE);
        for (int i = 0; i <= CONE_RAYS; i++) {
            double angle = guard.facing() - Rules.VIEW_HALF_ANGLE + 2 * Rules.VIEW_HALF_ANGLE * i / CONE_RAYS;
            double d = Vision.castRay(eye, angle, Rules.VIEW_RANGE, run::isSolid);
            cone.lineTo((eye.x() + Math.cos(angle) * d) * TILE, (eye.y() + Math.sin(angle) * d) * TILE);
        }
        cone.closePath();
        Color color = guard.suspicion() > 0 ? Theme.DANGER : Theme.LOOT;
        g.setColor(Theme.alpha(color, 45 + (int) (guard.suspicion() * 100)));
        g.fill(cone);
        g.setColor(Theme.alpha(color, 110));
        g.setStroke(new BasicStroke(1));
        g.draw(cone);
    }
    private void drawGuard(Graphics2D g, Guard guard) {
        Vec p = guard.position();
        fillCircle(g, p, 15, Theme.DANGER);
        fillCircle(g, p.plus(Math.cos(guard.facing()) * 0.18, Math.sin(guard.facing()) * 0.18), 6, Theme.BACKGROUND);
        int x = (int) (p.x() * TILE);
        int y = (int) (p.y() * TILE) - 22;
        if (guard.suspicion() > 0) {
            g.setColor(Theme.BACKGROUND);
            g.fillRoundRect(x - 18, y - 4, 36, 7, 4, 4);
            g.setColor(Theme.DANGER);
            g.fillRoundRect(x - 18, y - 4, (int) (36 * guard.suspicion()), 7, 4,4);
        } else if (guard.state() == Guard.State.INVESTIGATE || guard.state() == Guard.State.SEARCH) {
            Theme.centered(g, "?", x, y + 3, Theme.bold(22), Theme.LOOT);
        }
    }
    private void drawEchoes(Graphics2D g, Simulation run) {
        for (int i = 0; i < run.echoes().size(); i++) {
            Echo echo = run.echoes().get(i);
            Color color = Theme.echo(i);
            // A dotted line shows where this ghost is about to go.
            for (int t = run.tick() + 6; t < Math.min(echo.path().size(), run.tick() + TRAIL_TICKS); t += 6) {
                fillCircle(g, echo.positionAt(t), 2.5, Theme.alpha(color, 110));
            }
            Vec p = echo.positionAt(run.tick());
            drawThief(g, p, color, 0.7f);
            Theme.centered(g, String.valueOf(i + 1), p.x() * TILE, p.y() * TILE + 5, Theme.bold(13), Theme.BACKGROUND);
        }
    }
    private void drawThief(Graphics2D g, Vec p, Color color, float opacity) {
        var previous = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
        glow(g, p.x() * TILE, p.y() * TILE, 28, color, 90);
        fillCircle(g, p, 13, color);
        g.setComposite(previous);
    }
    private void glow(Graphics2D g, double cx, double cy, float radius, Color color, int strength) {
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, radius, new float[] {0f, 1f},
            new Color[] {Theme.alpha(color, strength), Theme.alpha(color, 0)}));
        g.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
    }
    private void fillCircle(Graphics2D g, Vec center, double radius, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(center.x() * TILE - radius, center.y() * TILE - radius, radius * 2, radius * 2));
    }
}
