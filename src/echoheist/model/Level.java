package echoheist.model;

import java.util.List;
/** An immutable level definition. */

public record Level(
    String name,
    String hint,
    int maxEchoes,
    int par,
    Tile[][] tiles,
    char[][] channels,
    Vec start,
    Vec loot,
    List<GuardSpec> guards) {
    public static final int COLS = 20;
    public static final int ROWS = 12;

    public Level {
        tiles = copyTiles(tiles);
        channels = copyChannels(channels);
        guards = List.copyOf(guards);
        if (tiles.length != ROWS || channels.length != ROWS) {
            throw new IllegalArgumentException("Level maps must have " + ROWS + " rows.");
        }
        for (int row = 0; row < ROWS; row++) {
            if (tiles[row].length != COLS || channels[row].length != COLS) {
                throw new IllegalArgumentException("Level map row " + row + " must have " + COLS + " columns.");
            }
        }
        if (maxEchoes < 0 || par < 0) {
            throw new IllegalArgumentException("Echo count and par must not be negative.");
        }
    }

    @Override public Tile[][] tiles() { return copyTiles(tiles); }
    @Override public char[][] channels() { return copyChannels(channels); }

    private static Tile[][] copyTiles(Tile[][] source) {
        Tile[][] copy = new Tile[source.length][];
        for (int row = 0; row < source.length; row++) copy[row] = source[row].clone();
        return copy;
    }

    private static char[][] copyChannels(char[][] source) {
        char[][] copy = new char[source.length][];
        for (int row = 0; row < source.length; row++) copy[row] = source[row].clone();
        return copy;
    }

    public Tile tile(int col, int row) {
        boolean inside = col >= 0 && row >= 0 && col < COLS && row < ROWS;
        return inside ? tiles[row][col] : Tile.WALL;
    }
    /** Channel letter ('a', 'b', ...) of a plate or door tile. */
    public char channel(int col, int row) { return channels[row][col]; }
    public int starsFor(int echoesUsed) {
        return Math.max(1, 3 - Math.max(0, echoesUsed - par));
    }
}
