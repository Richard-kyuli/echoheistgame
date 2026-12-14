package echoheist.ui;

import java.util.prefs.Preferences;
/** Remembers the best star rating per level between launches. */
final class ProgressStore{
    private final Preferences prefs = Preferences.userNodeForPackage(ProgressStore.class);
    int stars(int level) { return prefs.getInt("stars" + level, 0); }
    boolean isUnlocked(int level) { return level == 0 || stars(level - 1) > 0; }
    void record(int level, int stars) {
        if (stars > stars(level)) prefs.putInt("stars" + level, stars);
    }
}