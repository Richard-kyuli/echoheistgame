package echoheist.engine;

import echoheist.model.Level;
import java.util.ArrayList;
import java.util.List;

/** A single attempt at a level: the committed echoes plus the loop being played. */
public final class HeistSession {
    private static final int MIN_ECHO_TICKS = Rules.TICKS_PER_SECOND / 2;
    private final Level level;
    private final List<Echo> echoes = new ArrayList<>();
    private Simulation run;
    public HeistSession(Level level) {
        this.level = level;
        restartRun();
    }
    public Level level() { return level; }
    public Simulation run() { return run; }
    public List<Echo> echoes() { return List.copyOf(echoes); }
    public boolean canCommit() {
        boolean activeRun = run.outcome() == Simulation.Outcome.RUNNING
            || run.outcome() == Simulation.Outcome.TIME_UP;
        return activeRun && echoes.size() < level.maxEchoes() && run.tick() >= MIN_ECHO_TICKS;
    }
/** Turns the current run into an echo and rewinds. */

    public boolean commitEcho() {
        if (!canCommit()) return false;
        echoes.add(run.toEcho());
        restartRun();
        return true;
    }
    public void restartRun() {
        run = new Simulation(level, echoes);
    }
    public boolean removeLastEcho() {
        if (echoes.isEmpty()) return false;
        echoes.remove(echoes.size() - 1);
        restartRun();
        return true;
    }
}