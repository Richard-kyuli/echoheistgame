package echoheist.engine;

import echoheist.model.Vec;
import java.util.function.BiPredicate;
/** Line-of-sight maths shared by guard detection and cone renderering. */
public final class Vision {
    private static final double STEP = 0.08;
    private Vision() { }
    /** Distance a ray travels before hitting an opaque tile, capped at {@code max}. */
    public static double castRay(Vec from, double angle, double max, BiPredicate<Integer, Integer> opaque) {
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        for (double d = STEP; d < max; d += STEP) {
            Vec p = from.plus(dx * d, dy * d);
            if (opaque.test(p.col(), p.row())) return d;
        }
        return max;
    }
    public static boolean canSee(Vec eye, double facing, Vec target, BiPredicate<Integer, Integer> opaque) {
        double distance = eye.distanceTo(target);
        if (distance > Rules.VIEW_RANGE) return false;
        double angle = eye.angleTo(target);
        boolean inCone = Math.abs(wrap(angle - facing)) <= Rules.VIEW_HALF_ANGLE;
        boolean touching = distance < 0.7;
        return (inCone || touching) && castRay(eye, angle, distance, opaque) >= distance;
    }
    /** Normalizes an angle to the range [-PI, PI]. */
    static double wrap(double angle) {
        return Math.IEEEremainder(angle, Math.PI * 2);
    }
}