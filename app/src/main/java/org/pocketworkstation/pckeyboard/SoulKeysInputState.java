package org.pocketworkstation.pckeyboard;

/**
 * Device-independent lifecycle for the on-screen Ctrl and Alt modifiers.
 *
 * A tap latches a modifier for one key. Holding a modifier while pressing
 * another key produces a chord. The state machine does not inspect display
 * capabilities, pointer counts, or Android KeyEvent metadata.
 */
public final class SoulKeysInputState {
    public static final int CONTROL = 1;
    public static final int META = 2;

    private boolean controlDown;
    private boolean metaDown;
    private boolean controlUsed;
    private boolean metaUsed;
    private boolean controlLatched;
    private boolean metaLatched;
    private boolean controlLocked;
    private boolean metaLocked;
    private long lastControlTap = Long.MIN_VALUE;
    private long lastMetaTap = Long.MIN_VALUE;
    private static final long DEFAULT_DOUBLE_TAP_TIMEOUT_MS = 350L;

    public void modifierPressed(int modifier) {
        if (modifier == CONTROL) {
            controlDown = true;
            controlUsed = false;
        } else if (modifier == META) {
            metaDown = true;
            metaUsed = false;
        }
    }

    public void modifierReleased(int modifier) {
        modifierReleased(modifier,
                System.nanoTime() / 1000000L, DEFAULT_DOUBLE_TAP_TIMEOUT_MS);
    }

    public void modifierReleased(int modifier, long eventTimeMs) {
        modifierReleased(modifier, eventTimeMs, DEFAULT_DOUBLE_TAP_TIMEOUT_MS);
    }

    /**
     * Matches Shift: first tap latches, a quick second tap locks, a slow second
     * tap cancels the one-shot latch, and a tap while locked unlocks it.
     */
    public void modifierReleased(
            int modifier, long eventTimeMs, long doubleTapTimeoutMs) {
        long timeout = Math.max(0L, doubleTapTimeoutMs);
        if (modifier == CONTROL && controlDown) {
            if (!controlUsed) {
                if (controlLocked) {
                    controlLocked = false;
                    controlLatched = false;
                    lastControlTap = Long.MIN_VALUE;
                } else if (controlLatched) {
                    boolean doubleTap = eventTimeMs >= lastControlTap
                            && eventTimeMs - lastControlTap <= timeout;
                    controlLatched = false;
                    controlLocked = doubleTap;
                    lastControlTap = Long.MIN_VALUE;
                } else {
                    controlLatched = true;
                    lastControlTap = eventTimeMs;
                }
            }
            controlDown = false;
            controlUsed = false;
        } else if (modifier == META && metaDown) {
            if (!metaUsed) {
                if (metaLocked) {
                    metaLocked = false;
                    metaLatched = false;
                    lastMetaTap = Long.MIN_VALUE;
                } else if (metaLatched) {
                    boolean doubleTap = eventTimeMs >= lastMetaTap
                            && eventTimeMs - lastMetaTap <= timeout;
                    metaLatched = false;
                    metaLocked = doubleTap;
                    lastMetaTap = Long.MIN_VALUE;
                } else {
                    metaLatched = true;
                    lastMetaTap = eventTimeMs;
                }
            }
            metaDown = false;
            metaUsed = false;
        }
    }

    /** Marks physically held modifiers as part of an in-progress chord. */
    public void otherKeyPressed() {
        if (controlDown) controlUsed = true;
        if (metaDown) metaUsed = true;
    }

    public boolean isControlActive() {
        return controlDown || controlLatched || controlLocked;
    }

    public boolean isMetaActive() {
        return metaDown || metaLatched || metaLocked;
    }

    /** Consume one-shot modifiers after a key has entered the command pipeline. */
    public void consumeLatchedModifiers() {
        if (!controlDown) {
            controlLatched = false;
            lastControlTap = Long.MIN_VALUE;
        }
        if (!metaDown) {
            metaLatched = false;
            lastMetaTap = Long.MIN_VALUE;
        }
    }

    /** Prevent a legacy editor fallback from resurrecting a consumed Ctrl tap. */
    public void clearControlLatch() {
        controlLatched = false;
        lastControlTap = Long.MIN_VALUE;
    }

    /** Prevent a legacy editor fallback from resurrecting a consumed Alt tap. */
    public void clearMetaLatch() {
        metaLatched = false;
        lastMetaTap = Long.MIN_VALUE;
    }

    public void clear() {
        controlDown = false;
        metaDown = false;
        controlUsed = false;
        metaUsed = false;
        controlLatched = false;
        metaLatched = false;
        controlLocked = false;
        metaLocked = false;
        lastControlTap = Long.MIN_VALUE;
        lastMetaTap = Long.MIN_VALUE;
    }
}
