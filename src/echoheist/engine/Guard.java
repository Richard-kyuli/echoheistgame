package echoheist.engine;

import echoheist.model.GuardSpec;
import echoheist.model.Vec;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BiPredicate;

/** Guard AI: patrol, investigate a noise, look around, walk back. Fully deterministic. */

public final class Guard{
    public enum State{PATROL, INVESTIGATE, SEARCH, RETURN }
    private final GuardSpec spec;
    private final Deque<Vec> path = new ArrayDeque<>();
    private State state = State.PATROL;
    private Vec position;
    private double facing;
    private double suspicion;
    private int waypoint;
    private int waitTicks;
    Guard(GuardSpec spec) {
        this.spec = spec;
        this.position = spec.route().get(0);
        this.facing = spec.facing();
    }
    public Vec position() { return position; }
    public double facing() { return facing; }
    public double suspicion() { return suspicion; }
    public State state() { return state; }
    void hear(Vec source, BiPredicate<Integer, Integer> blocked) {
        if (position.distanceTo(source) > Rules.NOISE_RADIUS) return;
        path.clear();
        path.addAll(PathFinder.find(position, source, blocked));
        if (!path.isEmpty()) state = State.INVESTIGATE;
    }
    void update(BiPredicate<Integer, Integer> blocked) {
        if (suspicion > 0.15) return; // stops and stares while suspicious
        switch (state) {
            case PATROL -> patrol();
            case INVESTIGATE -> {
                if (followPath()) {
                    state = State.SEARCH;
                    waitTicks = Rules.GUARD_SEARCH;
                }
            }
            case SEARCH -> {
                facing += Math.sin(waitTicks * 0.05) * 0.04;
                if (--waitTicks <= 0) {
                    path.addAll(PathFinder.find(position, spec.route().get(waypoint), blocked));
                    state = State.RETURN;
                }
            }
            case RETURN -> {
                if (followPath()) state = State.PATROL;
            }
        }
    }
    /** Raises or lowers suspicion; returns true once the alarm should sound. */
    boolean observe(boolean seesIntruder) {
        double delta = seesIntruder ? Rules.SUSPICION_RISE: - Rules.SUSPICION_FALL;
        suspicion = Math.max(0.0, Math.min(1.0, suspicion + delta));
        return suspicion >= 1.0;
    }
    private void patrol() {
        if (spec.route().size() == 1) {
            turnTowards(spec.facing());
        } else if (waitTicks > 0) {
            waitTicks--;
        } else if (stepTowards(spec.route().get(waypoint))) {
            waypoint = (waypoint + 1) % spec.route().size();
            waitTicks = Rules.GUARD_PAUSE;
        }
    }
    private boolean followPath() {
        if (!path.isEmpty() && stepTowards(path.peek())) path.poll();
        return path.isEmpty();
    }
    private boolean stepTowards(Vec target) {
        double distance = position.distanceTo(target);
        if (distance <= Rules.GUARD_SPEED) {
            position = target;
            return true;
        }
        double angle = position.angleTo(target);
        turnTowards(angle);
        position = position.plus(Math.cos(angle) * Rules.GUARD_SPEED, Math.sin(angle) * Rules.GUARD_SPEED);
        return false;
    }
    private void turnTowards(double angle) {
        double diff = Vision.wrap(angle - facing);
        facing += Math.max(-Rules.GUARD_TURN_SPEED, Math.min(Rules.GUARD_TURN_SPEED, diff));
    }
}