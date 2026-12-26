package org.pocketworkstation.pckeyboard;

import java.util.HashSet;
import java.util.Set;

/**
 * Platform-independent input lifecycle shared by soft and hardware adapters.
 * Android callbacks are translated into KeyEvent values before entering here.
 */
public final class SoulKeysInputController {
    public enum Action { DOWN, UP, CANCEL }
    public enum Source { SOFT, HARDWARE }

    public static final class KeyEvent {
        public final Action action;
        public final Source source;
        public final int keyCode;
        public final String keyName;
        public final int repeatCount;
        public final int metaState;
        public final long eventTimeMs;

        public KeyEvent(Action action, Source source, int keyCode, String keyName,
                int repeatCount, int metaState, long eventTimeMs) {
            if (action == null || source == null) throw new IllegalArgumentException("action/source");
            if (repeatCount < 0) throw new IllegalArgumentException("repeatCount");
            this.action = action;
            this.source = source;
            this.keyCode = keyCode;
            this.keyName = keyName == null ? "" : keyName;
            this.repeatCount = repeatCount;
            this.metaState = metaState;
            this.eventTimeMs = eventTimeMs;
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

        private Result(boolean accepted, boolean firstDown, boolean repeated,
                boolean released, boolean control, boolean meta) {
            this.accepted = accepted;
            this.firstDown = firstDown;
            this.repeated = repeated;
            this.released = released;
            this.control = control;
            this.meta = meta;
        }
    }

    private final SoulKeysInputState modifiers;
    private final Set<String> heldKeys = new HashSet<String>();
    private long sessionId;

    public SoulKeysInputController() {
        this(new SoulKeysInputState());
    }

    public SoulKeysInputController(SoulKeysInputState sharedModifiers) {
        if (sharedModifiers == null) throw new IllegalArgumentException("sharedModifiers");
        modifiers = sharedModifiers;
    }

    public synchronized Result accept(KeyEvent event) {
        if (event == null) throw new IllegalArgumentException("event");
        if (event.action == Action.CANCEL) {
            cancelPending();
            return snapshot(true, false, false, false);
        }

        String identity = event.source.name() + ":" + event.keyCode + ":" + event.keyName;
        if (event.action == Action.DOWN) {
            boolean first = heldKeys.add(identity);
            if (!first) {
                modifiers.otherKeyPressed();
                return snapshot(true, false, true, false);
            }
            modifiers.otherKeyPressed();
            return snapshot(true, true, false, false);
        }

        boolean released = heldKeys.remove(identity);
        return snapshot(released, false, false, released);
    }

    public synchronized SoulKeysInputState modifiers() {
        return modifiers;
    }

    public synchronized boolean isHeld(Source source, int keyCode, String keyName) {
        String identity = source.name() + ":" + keyCode + ":" + (keyName == null ? "" : keyName);
        return heldKeys.contains(identity);
    }

    public synchronized void cancelPending() {
        heldKeys.clear();
        modifiers.cancelPending();
    }

    /** Full reset at a new editor/input session boundary. */
    public synchronized void resetSession() {
        heldKeys.clear();
        modifiers.clear();
        sessionId++;
    }

    public synchronized long sessionId() {
        return sessionId;
    }

    private Result snapshot(boolean accepted, boolean firstDown,
            boolean repeated, boolean released) {
        return new Result(accepted, firstDown, repeated, released,
                modifiers.isControlActive(), modifiers.isMetaActive());
    }
}
