package echoheist.engine;

import echoheist.model.Vec;
import java.util.List;
/** A recorded run: one position per tick. When it ends, the ghost holds its final spot. */

public record Echo(List<Vec> path) {
    public Echo {
        path = List.copyOf(path);
        if (path.isEmpty()) {
            throw new IllegalArgumentException("An echo path must contain at least one position.");
        }
    }
    public Vec positionAt(int tick) {
        return path.get(Math.max(0, Math.min(tick, path.size() - 1)));
    }
}