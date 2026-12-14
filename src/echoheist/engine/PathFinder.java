package echoheist.engine;

import echoheist.model.Vec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
/** Breadth-first search over the tile grid (4-connected). */

public final class PathFinder{
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private PathFinder() { }
    private record Cell(int col, int row) { }
    /** Tile centres from just after {@code from} to {@code to}; empty if unreachable. */
    public static List<Vec> find(Vec from, Vec to, BiPredicate<Integer, Integer> blocked) {
        Cell start = new Cell(from.col(), from.row());
        Cell goal = new Cell(to.col(), to.row());
        Map<Cell, Cell> parent = new HashMap<>();
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        parent.put(start, start);
        queue.add(start);
        while (!queue.isEmpty() && !parent.containsKey(goal)) {
            Cell cell = queue.poll();
            for (int[] s : STEPS) {
                Cell next = new Cell(cell.col + s[0], cell.row + s[1]);
                if (!parent.containsKey(next) && !blocked.test(next.col, next.row)) {
                    parent.put(next, cell);
                    queue.add(next);
                }
            }
        }
        List<Vec> path = new ArrayList<>();
        if (parent.containsKey(goal)) {
            for (Cell c = goal; !c.equals(start); c = parent.get(c)) {
                path.add(Vec.centerOf(c.col, c.row));
            }
            Collections.reverse(path);
        }
        return path;
    }
}