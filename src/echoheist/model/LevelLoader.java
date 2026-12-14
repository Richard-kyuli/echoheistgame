package echoheist.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads text levels from {@code /levels/levelN.txt}.
 * 
 * <pre>
 * name: Title      echoes: 2       par: 1      hint: Text
 * guard: col,row col,row ...(patrol route)
 * guard: col,row facing=degrees (sentry; 0 = east, 90 = south)
 * map:
 * # wall . floor ~ noisy ! laser S start E exit $ loot a-c plate A-C door
 * </pre>
 */

public final class LevelLoader{
    private LevelLoader() {}
    public static List<Level> loadAll() {
        List<Level> levels = new ArrayList<>();
        for (int i = 1; ; i++) {
            try (InputStream in = openLevel("level" + i + ".txt")) {
                if (in == null) break;
                var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                levels.add(parse(reader.lines().toList()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        if (levels.isEmpty()) {
            throw new IllegalStateException("No levels found. Is 'resources' on the classpath?");
        }
        return levels;
    }

    private static InputStream openLevel(String fileName) throws IOException {
        InputStream resource = LevelLoader.class.getResourceAsStream("/levels/" + fileName);
        if (resource != null) return resource;

        Path workingDirectory = Path.of("").toAbsolutePath();
        Path resourceDirectory = workingDirectory.resolve("resources").resolve("levels");
        Path sourceDirectoryResource = workingDirectory.resolve("..").resolve("resources").resolve("levels");
        for (Path directory : List.of(resourceDirectory, sourceDirectoryResource.normalize())) {
            Path file = directory.resolve(fileName);
            if (Files.isRegularFile(file)) return Files.newInputStream(file);
        }
        return null;
    }

    static Level parse(List<String> lines) {
        String name = "Untitled";
        String hint = "";
        int echoes = 3;
        int par = 1;
        List<GuardSpec> guards = new ArrayList<>();
        int i = 0;
        for (; i < lines.size() && ! lines.get(i).startsWith("map:"); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] parts = lines.get(i).split(":", 2);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid level property: " + lines.get(i));
            }
            String value = parts[1].trim();
            switch (parts[0].trim()) {
                case "name" -> name = value;
                case "hint" -> hint = value;
                case "echoes" -> echoes = Integer.parseInt(value);
                case "par" -> par = Integer.parseInt(value);
                case "guard" -> guards.add(parseGuard(value));
                default -> throw new IllegalArgumentException("Unknown key: " + parts[0]);
            }
        }
        Tile[][] tiles = new Tile[Level.ROWS][Level.COLS];
        char[][] channels = new char[Level.ROWS][Level.COLS];
        Vec start = null;
        Vec loot = null;
        for (int row = 0; row <Level.ROWS; row++) {
            int mapLine = i + 1 + row;
            if (mapLine >= lines.size()) {
                throw new IllegalArgumentException(name + ": map is missing row " + row);
            }
            String line = lines.get(mapLine);
            if (line.length() != Level.COLS) {
                throw new IllegalArgumentException(name + ": map row " + row + " has wrong width");
            }
            for (int col = 0; col <Level.COLS; col++) {
                char c = line.charAt(col);
                tiles[row][col] = switch (c) {
                    case '#' -> Tile.WALL;
                    case '~' -> Tile.NOISY;
                    case '!' -> Tile.LASER;
                    case 'E' -> Tile.EXIT;
                    case 'a', 'b', 'c' -> Tile.PLATE;
                    case 'A', 'B', 'C' -> Tile.DOOR;
                    case '.', 'S', '$' -> Tile.FLOOR;
                    default -> throw new IllegalArgumentException(
                        name + ": invalid map character '" + c + "' at row " + row + ", column " + col);
                };
                channels[row][col] = Character.toLowerCase(c);
                if (c == 'S') {
                    if (start != null) throw new IllegalArgumentException(name + ": map contains multiple starts");
                    start = Vec.centerOf(col, row);
                }
                if (c == '$') {
                    if (loot != null) throw new IllegalArgumentException(name + ": map contains multiple loot tiles");
                    loot = Vec.centerOf(col, row);
                }
            }
        }
        if (start == null || loot == null) {
            throw new IllegalArgumentException(name + ": needs both S and $");
        }
        return new Level(name, hint, echoes, par, tiles, channels, start, loot, List.copyOf(guards));
    }
    private static GuardSpec parseGuard(String value) {
        List<Vec> route = new ArrayList<>();
        double facing = 0;
        for (String token : value.split("\\s+")) {
            if (token.startsWith("facing=")) {
                facing = Math.toRadians(Double.parseDouble(token.substring(7)));
            } else {
                String[] xy = token.split(",", -1);
                if (xy.length != 2) {
                    throw new IllegalArgumentException("Invalid guard route position: " + token);
                }
                int col = Integer.parseInt(xy[0]);
                int row = Integer.parseInt(xy[1]);
                if (col < 0 || col >= Level.COLS || row < 0 || row >= Level.ROWS) {
                    throw new IllegalArgumentException("Guard route position is outside the level: " + token);
                }
                route.add(Vec.centerOf(col, row));
            }
        }
        if (route.size() > 1) facing = route.get(0).angleTo(route.get(1));
        return new GuardSpec(List.copyOf(route), facing);
    }
}