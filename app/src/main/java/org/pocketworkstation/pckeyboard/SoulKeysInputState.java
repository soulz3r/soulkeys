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
    private static final long DOUBLE_TAP_TIMEOUT_MS = 350L;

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
        modifierReleased(modifier, System.currentTimeMillis());
    }

    /** A quick second tap locks the modifier until it is tapped again. */
    public void modifierReleased(int modifier, long eventTimeMs) {
        if (modifier == CONTROL && controlDown) {
            if (!controlUsed) {
                if (controlLocked) {
                    controlLocked = false;
                    controlLatched = false;
                } else if (controlLatched
                        && eventTimeMs >= lastControlTap
                        && eventTimeMs - lastControlTap <= DOUBLE_TAP_TIMEOUT_MS) {
                    controlLatched = false;
                    controlLocked = true;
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
                } else if (metaLatched
                        && eventTimeMs >= lastMetaTap
                        && eventTimeMs - lastMetaTap <= DOUBLE_TAP_TIMEOUT_MS) {
                    metaLatched = false;
                    metaLocked = true;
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
        if (!controlDown) controlLatched = false;
        if (!metaDown) metaLatched = false;
    }

    /** Prevent a legacy editor fallback from resurrecting a consumed Ctrl tap. */
    public void clearControlLatch() {
        controlLatched = false;
    }

    /** Prevent a legacy editor fallback from resurrecting a consumed Alt tap. */
    public void clearMetaLatch() {
        metaLatched = false;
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
