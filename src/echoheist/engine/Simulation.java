package echoheist.engine;

import echoheist.model.Level;
import echoheist.model.Tile;
import echoheist.model.Vec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One 30-second loop: the live thief, the replaying echoes and the world around them. */

public final class Simulation{
    public enum Outcome { RUNNING, TIME_UP, SPOTTED, ECHO_SPOTTED, LASER, ECHO_LASER, WON }
    /** A noise emitted at some tick, kept so the UI can draw ripples. */
    public record Noise(Vec position, int tick) { }
    private final Level level;
    private final List<Echo> echoes;
    private final List<Guard> guards = new ArrayList<>();
    private final List<Vec> recording = new ArrayList<>();
    private final List<Noise> noises = new ArrayList<>();
    private final Set<Character> activeChannels = new HashSet<>();
    private final List<Vec> previousActors = new ArrayList<>();
    private Vec player;
    private boolean hasLoot;
    private int tick;
    private Outcome outcome = Outcome.RUNNING;
    public Simulation(Level level, List<Echo> echoes) {
        this.level = level;
        this.echoes = List.copyOf(echoes);
        this.player = level.start();
        level.guards().forEach(spec -> guards.add(new Guard(spec)));
        recording.add(player);
        previousActors.addAll(actors());
        updateChannels(previousActors);
    }
    public Level level() { return level; }
    public Vec player() { return player; }
    public List<Echo> echoes() { return echoes; }
    public List<Guard> guards() { return List.copyOf(guards); }
    public List<Noise> noises() { return List.copyOf(noises); }
    public boolean hasLoot() { return hasLoot; }
    public int tick() { return tick; }
    public Outcome outcome() { return outcome; }
    public Echo toEcho() { return new Echo(recording); }
    public boolean isChannelActive(char channel) { return activeChannels.contains(channel); }
    /** True for walls and closed doors; blocks both movement and sight. */
    public boolean isSolid(int col, int row) {
        Tile tile = level.tile(col, row);
        if (tile == Tile.WALL) return true;
        return tile == Tile.DOOR && ! isChannelActive(level.channel(col, row)) && !isOccupied(col, row);
    }
    /** Advances one tick. {@code dx} and {@code dy} are each -1, 0 or 1. */
    public void step(int dx, int dy) {
        if (dx < -1 || dx > 1 || dy < -1 || dy > 1) {
            throw new IllegalArgumentException("Movement inputs must be -1, 0, or 1.");
        }
        if (dx < -1 || dx > 1 || dy < -1 || dy > 1) {
            throw new IllegalArgumentException("Movement inputs must be -1, 0, or 1.");
        }
        if (outcome != Outcome.RUNNING) return;
        tick++;
        move(dx, dy);
        recording.add(player);
        List<Vec> actors = actors();
        updateChannels(actors);
        emitNoises(actors);
        updateGuards(actors);
        checkLasers(actors);
        checkObjectives();
        if (outcome == Outcome.RUNNING && tick >= Rules.LOOP_TICKS) outcome = Outcome.TIME_UP;
    }
    /** Index 0 is the live player; the rest are echoes. */
    private List<Vec> actors() {
        List<Vec> actors = new ArrayList<>();
        actors.add(player);
        echoes.forEach(e -> actors.add(e.positionAt(tick)));
        return actors;
    }
    private boolean isOccupied(int col, int row) {
        return previousActors.stream().anyMatch(a -> a.col() == col && a.row() == row);
    }
    private void move(int dx, int dy) {
        double speed = dx != 0 && dy != 0 ? Rules.PLAYER_SPEED / Math.sqrt(2) : Rules.PLAYER_SPEED;
        boolean movedX = dx != 0 && tryMove(dx * speed, 0);
        boolean movedY = dy != 0 && tryMove(0, dy * speed);

        // Corner assist: slide towards the tile centre so doorways are easy to enter.

        if (dx != 0 && dy == 0 && !movedX) nudge(0, player.row() + 0.5 - player.y());
        if (dy != 0 && dx == 0 && !movedY) nudge(player.col() + 0.5 - player.x(), 0);
    }
    private void nudge(double offsetX, double offsetY) {
        double s = Rules.PLAYER_SPEED;
        tryMove(Math.max(-s, Math.min(s, offsetX)), Math.max(-s, Math.min(s, offsetY)));
    }
    private boolean tryMove(double dx, double dy) {
        Vec next = player.plus(dx, dy);
        double h = Rules.PLAYER_HALF_SIZE;
        for (double ox : new double[] {-h, h}) {
            for (double oy : new double[] {-h, h}) {
                Vec corner = next.plus(ox, oy);
                if (isSolid(corner.col(), corner.row())) return false;
            }
        }
        player = next;
        return true;
    }
    private void updateChannels(List<Vec> actors) {
        activeChannels.clear();
        for (Vec a : actors) {
            if (level.tile(a.col(), a.row()) == Tile.PLATE) {
                activeChannels.add(level.channel(a.col(), a.row()));
            }
        }
    }
    private void emitNoises(List<Vec> actors) {
        for (int i = 0; i < actors.size(); i++) {
            Vec now = actors.get(i);
            Vec before = previousActors.get(i);
            boolean enteredTile = now.col() != before.col() || now.row() != before.row();
            if (enteredTile && level.tile(now.col(), now.row()) == Tile.NOISY) {
                Vec source = Vec.centerOf(now.col(), now.row());
                noises.add(new Noise(source, tick));
                guards.forEach(g -> g.hear(source, this::isSolid));
            }
        }
        previousActors.clear();
        previousActors.addAll(actors);
    }
    private void updateGuards(List<Vec> actors) {
        for (Guard guard : guards) {
            guard.update(this::isSolid);
            int seen = firstSeen(guard, actors);
            if (guard.observe(seen >= 0)) {
                outcome = seen == 0 ? Outcome.SPOTTED : Outcome.ECHO_SPOTTED;
            }
        }
    }
    private int firstSeen(Guard guard, List<Vec> actors) {
        for (int i = 0; i < actors.size(); i++) {
            if (Vision.canSee(guard.position(), guard.facing(), actors.get(i), this::isSolid)) return i;
        }
        return -1;
    }
    private void checkLasers(List<Vec> actors) {
        if (!Rules.laserOn(tick) || outcome != Outcome.RUNNING) return;
        for (int i = 0; i < actors.size(); i++) {
            Vec a = actors.get(i);
            if (level.tile(a.col(), a.row()) == Tile.LASER) {
                outcome = i == 0 ? Outcome.LASER : Outcome.ECHO_LASER;
                return;
            }
        }
    }
    private void checkObjectives() {
        if (outcome != Outcome.RUNNING) return;
        if (player.distanceTo(level.loot()) < 0.5) hasLoot = true;
        if (hasLoot && level.tile(player.col(), player.row()) == Tile.EXIT) outcome = Outcome.WON;
    }
}