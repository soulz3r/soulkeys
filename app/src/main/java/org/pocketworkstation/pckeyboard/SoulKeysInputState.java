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
        if (modifier == CONTROL && controlDown) {
            controlLatched = !controlUsed && !controlLatched;
            controlDown = false;
            controlUsed = false;
        } else if (modifier == META && metaDown) {
            metaLatched = !metaUsed && !metaLatched;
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
        return controlDown || controlLatched;
    }

    public boolean isMetaActive() {
        return metaDown || metaLatched;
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
    }
}
