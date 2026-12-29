package org.pocketworkstation.pckeyboard;

import java.util.HashSet;
import java.util.Set;

/**
 * Device-independent owner of normalized key, modifier, and input-session state.
 * Platform adapters translate native callbacks into this event model.
 */
public final class SoulKeysInputController {
    public enum Action { DOWN, UP, CANCEL }
    public enum Source { SOFT, HARDWARE }

    public static final int MODIFIER_NONE = 0;
    public static final int MODIFIER_CONTROL = SoulKeysInputState.CONTROL;
    public static final int MODIFIER_META = SoulKeysInputState.META;

    /** Normalized hardware modifier bits. Android-specific masks stay in the adapter. */
    public static final int META_CONTROL = 1;
    public static final int META_ALT = 1 << 1;

    private static final long DEFAULT_DOUBLE_TAP_TIMEOUT_MS = 350L;

    public static final class KeyEvent {
        public final Action action;
        public final Source source;
        public final int keyCode;
        public final String keyName;
        public final int repeatCount;
        public final int metaState;
        public final long eventTimeMs;
        public final int modifier;
        public final long doubleTapTimeoutMs;

        public KeyEvent(Action action, Source source, int keyCode, String keyName,
                int repeatCount, int metaState, long eventTimeMs) {
            this(action, source, keyCode, keyName, repeatCount, metaState, eventTimeMs,
                    MODIFIER_NONE, DEFAULT_DOUBLE_TAP_TIMEOUT_MS);
        }

        public KeyEvent(Action action, Source source, int keyCode, String keyName,
                int repeatCount, int metaState, long eventTimeMs,
                int modifier, long doubleTapTimeoutMs) {
            if (action == null || source == null) {
                throw new IllegalArgumentException("action/source");
            }
            if (repeatCount < 0) throw new IllegalArgumentException("repeatCount");
            if (modifier != MODIFIER_NONE && modifier != MODIFIER_CONTROL
                    && modifier != MODIFIER_META) {
                throw new IllegalArgumentException("modifier");
            }
            if (modifier != MODIFIER_NONE && source != Source.SOFT) {
                throw new IllegalArgumentException("Only soft adapters declare tap modifiers");
            }
            this.action = action;
            this.source = source;
            this.keyCode = keyCode;
            this.keyName = keyName == null ? "" : keyName;
            this.repeatCount = repeatCount;
            this.metaState = metaState;
            this.eventTimeMs = eventTimeMs;
            this.modifier = modifier;
            this.doubleTapTimeoutMs = Math.max(0L, doubleTapTimeoutMs);
        }

        public boolean isRepeat() {
            return action == Action.DOWN && repeatCount > 0;
        }
    }

    public static final class Result {
        public final boolean accepted;
        public final boolean firstDown;
        public final boolean repeated;
        public final boolean released;
        public final boolean control;
        public final boolean meta;
        public final long sessionId;

        private Result(boolean accepted, boolean firstDown, boolean repeated,
                boolean released, boolean control, boolean meta, long sessionId) {
            this.accepted = accepted;
            this.firstDown = firstDown;
            this.repeated = repeated;
            this.released = released;
            this.control = control;
            this.meta = meta;
            this.sessionId = sessionId;
        }
    }

    private final SoulKeysInputState modifiers = new SoulKeysInputState();
    private final Set<String> heldKeys = new HashSet<String>();
    private boolean hardwareControl;
    private boolean hardwareMeta;
    private long sessionId;

    public synchronized Result accept(KeyEvent event) {
        if (event == null) throw new IllegalArgumentException("event");
        if (event.action == Action.CANCEL) {
            cancel(event.source);
            return snapshot(true, false, false, false);
        }

        if (event.source == Source.HARDWARE) {
            hardwareControl = (event.metaState & META_CONTROL) != 0;
            hardwareMeta = (event.metaState & META_ALT) != 0;
        }

        String identity = event.source.name() + ":" + event.keyCode + ":" + event.keyName;
        if (event.action == Action.DOWN) {
            boolean first = heldKeys.add(identity);
            boolean repeated = event.isRepeat() || !first;
            if (first && event.modifier != MODIFIER_NONE) {
                modifiers.modifierPressed(event.modifier, event.eventTimeMs);
            } else if (first) {
                modifiers.otherKeyPressed();
            }
            return snapshot(true, first && !event.isRepeat(), repeated, false);
        }

        boolean released = heldKeys.remove(identity);
        if (released && event.modifier != MODIFIER_NONE) {
            modifiers.modifierReleased(event.modifier, event.eventTimeMs,
                    event.doubleTapTimeoutMs);
        }
        return snapshot(released, false, false, released);
    }

    /** Mark an editor/text callback as a non-modifier key in the active chord. */
    public synchronized void noteOtherKeyPressed() {
        modifiers.otherKeyPressed();
    }

    /** Consume one-shot touch modifiers after a key enters command resolution. */
    public synchronized void consumeLatchedModifiers() {
        modifiers.consumeLatchedModifiers();
    }

    public synchronized void clearControlLatch() {
        modifiers.clearControlLatch();
    }

    public synchronized void clearMetaLatch() {
        modifiers.clearMetaLatch();
    }

    public synchronized boolean isControlActive() {
        return hardwareControl || modifiers.isControlActive();
    }

    public synchronized boolean isMetaActive() {
        return hardwareMeta || modifiers.isMetaActive();
    }

    public synchronized boolean isControlLocked() {
        return modifiers.isControlLocked();
    }

    public synchronized boolean isMetaLocked() {
        return modifiers.isMetaLocked();
    }

    public synchronized boolean isHeld(Source source, int keyCode, String keyName) {
        if (source == null) throw new IllegalArgumentException("source");
        String identity = source.name() + ":" + keyCode + ":" + (keyName == null ? "" : keyName);
        return heldKeys.contains(identity);
    }

    /** Cancel only one adapter's held keys without disturbing the other source. */
    public synchronized void cancel(Source source) {
        if (source == null) throw new IllegalArgumentException("source");
        String prefix = source.name() + ":";
        java.util.Iterator<String> iterator = heldKeys.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().startsWith(prefix)) iterator.remove();
        }
        if (source == Source.SOFT) {
            modifiers.cancelPending();
        } else {
            hardwareControl = false;
            hardwareMeta = false;
        }
    }

    /** Full cancellation when the owner has lost the entire input session. */
    public synchronized void cancelPending() {
        heldKeys.clear();
        hardwareControl = false;
        hardwareMeta = false;
        modifiers.cancelPending();
    }

    /** Full reset at a new editor/input session boundary. */
    public synchronized void resetSession() {
        heldKeys.clear();
        hardwareControl = false;
        hardwareMeta = false;
        modifiers.clear();
        sessionId++;
    }

    public synchronized long sessionId() {
        return sessionId;
    }

    private Result snapshot(boolean accepted, boolean firstDown,
            boolean repeated, boolean released) {
        return new Result(accepted, firstDown, repeated, released,
                isControlActive(), isMetaActive(), sessionId);
    }
}
