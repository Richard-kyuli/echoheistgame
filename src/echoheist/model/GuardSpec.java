package echoheist.model;

import java.util.List;
/** A guard's patrol route; a single-point route is a sentry that watches{@code facing}. */
public record GuardSpec(List<Vec> route, double facing) {
    public GuardSpec {
        route = List.copyOf(route);
        if (route.isEmpty()) {
            throw new IllegalArgumentException("A guard route must contain at least one position.");
        }
    }
}