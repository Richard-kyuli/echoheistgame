package echoheist.engine;

/** Tuning constants. Distances are in tiles, times in ticks. */
public final class Rules{
    private Rules() {}
    public static final int TICKS_PER_SECOND = 60;
    public static final int LOOP_TICKS = 30 * TICKS_PER_SECOND;
    public static final double PLAYER_SPEED = 3.5 / TICKS_PER_SECOND;
    public static final double PLAYER_HALF_SIZE = 0.3;
    public static final double GUARD_SPEED = 1.6 / TICKS_PER_SECOND;
    public static final double GUARD_TURN_SPEED = 4.0 / TICKS_PER_SECOND;
    public static final int GUARD_PAUSE = TICKS_PER_SECOND;
    public static final int GUARD_SEARCH = 3 * TICKS_PER_SECOND;
    public static final double VIEW_RANGE = 4.5;
    public static final double VIEW_HALF_ANGLE = Math.toRadians(35);
    public static final double SUSPICION_RISE = 1.0 / (0.45 * TICKS_PER_SECOND);
    public static final double SUSPICION_FALL = 1.0 / (1.5 * TICKS_PER_SECOND);
    public static final double NOISE_RADIUS = 8.0;
    public static final int LASER_ON = 2 * TICKS_PER_SECOND;
    public static final int LASER_PERIOD = LASER_ON + 3 * TICKS_PER_SECOND / 2;
    public static boolean laserOn(int tick) { return tick % LASER_PERIOD <LASER_ON; }
}