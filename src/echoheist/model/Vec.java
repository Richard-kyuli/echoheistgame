package echoheist.model;

/** Immutable 2D point or direction, measured in tiles. */
public record Vec(double x, double y) {
    public static Vec centerOf(int col, int row) { return new Vec(col + 0.5, row + 0.5); }
    public Vec plus(double dx, double dy) { return new Vec(x + dx, y + dy); }
    public double distanceTo(Vec o) { return Math.hypot(o.x - x, o.y - y); }
    public double angleTo(Vec o) { return Math.atan2(o.y - y, o.x - x); }
    public int col() { return (int) Math.floor(x); }
    public int row() { return (int) Math.floor(y); }
}