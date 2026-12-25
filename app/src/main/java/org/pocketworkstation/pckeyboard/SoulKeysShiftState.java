package org.pocketworkstation.pckeyboard;

/**
 * Small, Android-independent Shift state machine shared by the IME and host tests.
 *
 * State values match Keyboard.SHIFT_* in the pinned Hacker's Keyboard engine.
 */
public final class SoulKeysShiftState {
    public static final int SHIFT_OFF = 0;
    public static final int SHIFT_ON = 1;
    public static final int SHIFT_LOCKED = 2;
    public static final int SHIFT_CAPS = 3;
    public static final int SHIFT_CAPS_LOCKED = 4;

    private SoulKeysShiftState() {
    }

    public static int lockedState(boolean capsLockEnabled) {
        return capsLockEnabled ? SHIFT_CAPS_LOCKED : SHIFT_LOCKED;
    }

    /**
     * A tap enables one-shot Shift. A second tap inside the double-tap window
     * locks it. A later tap unlocks it; a slow second tap cancels one-shot Shift.
     */
    public static int nextTapState(
            int previousState, boolean capsLockEnabled, boolean doubleTap) {
        if (previousState == SHIFT_OFF) {
            return SHIFT_ON;
        }
        if (previousState == SHIFT_ON && doubleTap) {
            return lockedState(capsLockEnabled);
        }
        return SHIFT_OFF;
    }

    /** Temporary state while the Shift key is held down. */
    public static int stateWhilePressed(int savedState) {
        return savedState == SHIFT_LOCKED || savedState == SHIFT_CAPS_LOCKED
                ? SHIFT_CAPS : SHIFT_ON;
    }

    /**
     * Reconcile Shift after editor text changes, preserving a lock and allowing
     * Android's cursor capitalization mode to request temporary capitalization.
     */
    public static int afterEditorUpdate(
            int currentState,
            boolean shiftIsChording,
            int savedState,
            boolean cursorNeedsCaps,
            boolean capsLockEnabled) {
        boolean locked = currentState == SHIFT_CAPS_LOCKED
                || currentState == SHIFT_LOCKED;
        if (shiftIsChording) {
            return savedState == SHIFT_LOCKED || savedState == SHIFT_CAPS_LOCKED
                    ? SHIFT_CAPS : SHIFT_ON;
        }
        if (locked || cursorNeedsCaps) {
            return locked ? lockedState(capsLockEnabled) : SHIFT_CAPS;
        }
        return SHIFT_OFF;
    }
}
