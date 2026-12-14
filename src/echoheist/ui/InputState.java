package echoheist.ui;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

/** Tracks which movement keys are currently held. */

final class InputState{
    private final Set<Integer> held = new HashSet<>();
    void press(int keyCode) { held.add(keyCode); }
    void release(int keyCode) { held.remove(keyCode); }
    void clear() { held.clear(); }
    int dx() { return axis(KeyEvent.VK_A, KeyEvent.VK_LEFT, KeyEvent.VK_D, KeyEvent.VK_RIGHT); }
    int dy() { return axis(KeyEvent.VK_W, KeyEvent.VK_UP, KeyEvent.VK_S, KeyEvent.VK_DOWN); }
    private int axis(int negative, int negativeAlt, int positive, int positiveAlt) {
        int value = 0;
        if (held.contains(negative) || held.contains(negativeAlt)) value--;
        if (held.contains(positive) || held.contains(positiveAlt)) value++;
        return value;
    }
}