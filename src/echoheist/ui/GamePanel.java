package echoheist.ui;

import echoheist.engine.Echo;
import echoheist.engine.HeistSession;
import echoheist.engine.Rules;
import echoheist.engine.Simulation;
import echoheist.engine.Simulation.Outcome;
import echoheist.model.Level;
import echoheist.model.LevelLoader;
import echoheist.model.Vec;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Owns the game loop and screen flow; all drawing is delegated to renderers. */
@SuppressWarnings("serial") // the panel is never serialized

final class GamePanel extends JPanel {
    private enum Screen { TITLE, BRIEFING, PLAYING, PAUSED, REWIND, FAILED, WON }
    private static final double REWIND_SECONDS = 0.8;
    private static final double TICK_NANOS = 1_000_000_000.0 / Rules.TICKS_PER_SECOND;
    private final List<Level> levels = LevelLoader.loadAll();
    private final ProgressStore progress = new ProgressStore();
    private final InputState input = new InputState();
    private final WorldRenderer world = new WorldRenderer();
    private final HudRenderer hud = new HudRenderer();
    private final ScreenRenderer screens = new ScreenRenderer();
    private Screen screen = Screen.TITLE;
    private HeistSession session;
    private int levelIndex;
    private Simulation rewinding;
    private double rewindTime;
    private double clock;
    private double accumulator;
    private long lastFrame = System.nanoTime();
    GamePanel() {
        setPreferredSize(new Dimension(Theme.WIDTH, Theme.HEIGHT));
        setBackground(java.awt.Color.BLACK);
        setFocusable(true);
        installListeners();
    }
    void start() {
        new Timer(8, e -> frame()).start();
        requestFocusInWindow();
    }
    /** Fixed-timestep loop: simulation speed is independent of frame rate. */
    private void frame() {
        long now = System.nanoTime();
        double elapsed = Math.min(now - lastFrame, 250_000_000L);
        lastFrame = now;
        clock += elapsed / 1e9;
        if (screen == Screen.PLAYING) {
            accumulator += elapsed;
            while (accumulator >= TICK_NANOS && screen == Screen.PLAYING) {
                accumulator -= TICK_NANOS;
                tick();
            }
        } else if (screen == Screen.REWIND) {
            rewindTime += elapsed / 1e9;
            if (rewindTime >= REWIND_SECONDS) screen = Screen.PLAYING;
        }
        repaint();
    }
    private void tick() {
        Simulation run = session.run();
        run.step(input.dx(), input.dy());
        switch (run.outcome()) {
            case RUNNING -> { }
            case TIME_UP -> {
                if (!saveEcho()) retry();
            }
            case WON -> {
                progress.record(levelIndex, session.level().starsFor(session.echoes().size()));
                screen = Screen.WON;
            }
            default -> screen = Screen.FAILED;
        }
    }
    //----------------------------actions--------------------
    private void openLevel(int index) {
        levelIndex = index;
        session = new HeistSession(levels.get(index));
        screen = Screen.BRIEFING;
    }
    private boolean saveEcho() {
        Simulation finished = session.run();
        if (!session.commitEcho()) return false;
        beginRewind(finished);
        return true;
    }
    private void retry() {
        Simulation finished = session.run();
        session.restartRun();
        beginRewind(finished);
    }
    private void beginRewind(Simulation finished) {
        rewinding = finished;
        rewindTime = 0;
        accumulator = 0;
        screen = Screen.REWIND;
    }
    private void play() {
        accumulator = 0;
        screen = Screen.PLAYING;
    }
    //-----------------------input----------------------------------
    private void installListeners() {
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                input.press(e.getKeyCode());
                handleKey(e.getKeyCode());
            }
            @Override public void keyReleased(KeyEvent e) { input.release(e.getKeyCode()); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                input.clear();
                if (screen == Screen.PLAYING) screen = Screen.PAUSED;
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (screen == Screen.TITLE) clickTitle(e.getPoint());
                if (screen == Screen.TITLE) clickTitle(e.getPoint());
            }
        });
    }
    private void handleKey(int key) {
        boolean confirm = key == KeyEvent.VK_ENTER;
        boolean escape = key == KeyEvent.VK_ESCAPE;
        switch (screen) {
            case TITLE -> {
                if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) select(levelIndex - 1);
                else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) select(levelIndex + 1);
                else if (confirm) openLevel(levelIndex);
            }
            case BRIEFING -> {
                if (confirm) play();
                else if (escape) screen = Screen.TITLE;
            }
            case PLAYING -> {
                if (key == KeyEvent.VK_SPACE) saveEcho();
                else if (key == KeyEvent.VK_R) retry();
                else if (key == KeyEvent.VK_U) undoEcho();
                else if (escape) screen = Screen.PAUSED;
            }
            case PAUSED -> {
                if (confirm || escape) play();
                else if (key == KeyEvent.VK_Q) screen = Screen.TITLE;
            }
            case FAILED -> {
                if (confirm || key == KeyEvent.VK_R) retry();
                else if (key == KeyEvent.VK_U) undoEcho();
                else if (escape) screen = Screen.TITLE;
            }
            case WON -> {
                if (confirm && levelIndex + 1 < levels.size()) openLevel(levelIndex + 1);
                else if (key == KeyEvent.VK_R) openLevel(levelIndex);
                else if (confirm || escape) screen = Screen.TITLE;
            }
            case REWIND -> { }
        }
    }
    private void undoEcho() {
        Simulation finished = session.run();
        if (session.removeLastEcho()) beginRewind(finished);
    }
    private void select(int index) {
        if (index >= 0 && index < levels.size() && progress.isUnlocked(index)) levelIndex = index;
    }
    private void clickTitle(Point screenPoint) {
        try {
            Point p = new Point();
            viewTransform().inverseTransform(screenPoint, p);
            for (int i = 0; i < levels.size(); i++) {
                if (screens.levelCard(i, levels.size()).contains(p) && progress.isUnlocked(i)) openLevel(i);
            }
        } catch (NoninvertibleTransformException ignored) {
            // The window has zero size, so there is nothing to click.
        }
    }
    // ----------------drawing----------------------------------------------
    /** Scales the fixed logical canvas to the window, lettering as needed. */
    private AffineTransform viewTransform() {
        double scale = Math.min(getWidth() / (double) Theme.WIDTH, getHeight() / (double) Theme.HEIGHT);
        AffineTransform t = AffineTransform.getTranslateInstance(
            (getWidth() - Theme.WIDTH * scale) / 2, (getHeight() - Theme.HEIGHT * scale) / 2);
        t.scale(scale, scale);
        return t;
    }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.transform(viewTransform());
        g.clipRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (screen == Screen.TITLE) {
            screens.title(g, levels, progress, levelIndex, clock);
        } else {
            drawGame(g);
            drawOverlay(g);
        }
        g.dispose();
    }
    private void drawGame(Graphics2D g) {
        hud.draw(g, session, levelIndex + 1);
        Graphics2D map = (Graphics2D) g.create(0, Theme.HUD_HEIGHT, Theme.WIDTH, Theme.MAP_HEIGHT);
        world.draw(map, session.run(), clock);
        if (screen == Screen.REWIND) drawRewind(map);
        map.dispose();
    }
    /** Runs the finished loop's paths backwards over the freshly reset map. */
    private void drawRewind(Graphics2D g) {
        double remaining = 1 - rewindTime / REWIND_SECONDS;
        g.setColor(Theme.alpha(Theme.CALM, (int) (60 * remaining)));
        g.fillRect(0, 0, Theme.WIDTH, Theme.MAP_HEIGHT);
        g.setColor(Theme.alpha(Theme.TEXT, 25));
        for (int y = (int) (clock * 240) % 12; y < Theme.MAP_HEIGHT; y += 12) g.fillRect(0, y, Theme.WIDTH, 3);
        Echo path = rewinding.toEcho();
        int head = (int) ((path.path().size() - 1) * remaining);
        for (int i = 0; i < 24; i++) {
            Vec p = path.positionAt(Math.min(path.path().size() - 1, head + i * 5));
        g.setColor(Theme.alpha(Theme.PLAYER, 200 - i * 8));
        g.fillOval((int) (p.x() * Theme.TILE) - 7, (int) (p.y() * Theme.TILE) - 7, 14, 14);
        }
        Theme.centered(g, "⏪ REWIND", Theme.WIDTH / 2.0, 44, Theme.bold(24), Theme.TEXT);
    }
    private void drawOverlay(Graphics2D g) {
        Level level = session.level();
        switch (screen) {
            case BRIEFING -> screens.briefing(g, level, levelIndex + 1);
            case PAUSED -> screens.paused(g, level);
            case WON -> screens.won(g, level, session.echoes().size(), levelIndex + 1 < levels.size());
            case FAILED -> drawFailure(g, session.run().outcome());
            case TITLE, PLAYING, REWIND -> { }
        }
    }
    private void drawFailure(Graphics2D g, Outcome outcome) {
        switch (outcome) {
            case SPOTTED -> screens.failed(g, "You were spotted", "Stay out of the cones, or break line of sight.");
            case ECHO_SPOTTED -> screens.failed(g, "An echo was spotted",
                "Your past self got seen. Change what you do now, or undo that echo.");
            case LASER -> screens.failed(g, "Laser tripped", "Wait for the beams to go dark.");
            case ECHO_LASER -> screens.failed(g, "An echo tripped a laser", "Undo that echo and record it again.");
            default -> { }
        }
    }
}