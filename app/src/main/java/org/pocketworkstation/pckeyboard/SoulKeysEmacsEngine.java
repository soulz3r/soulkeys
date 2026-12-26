package org.pocketworkstation.pckeyboard;

import java.util.Map;

/**
 * Platform-independent modifier-key dispatcher shared by Readline and Emacs profiles.
 *
 * Both soft-keyboard and hardware-keyboard adapters normalize their events to
 * modifier flags plus a key name, then enter this same state machine. Android
 * text editing remains behind the IME/editor adapter.
 */
public final class SoulKeysEmacsEngine {
    public enum Status {
        NOT_HANDLED,
        PREFIX_PENDING,
        COMMAND,
        DISABLED,
        UNBOUND_SEQUENCE
    }

    public static final class Dispatch {
        public final Status status;
        public final String command;
        public final String pendingPrefix;

        private Dispatch(Status status, String command, String pendingPrefix) {
            this.status = status;
            this.command = command;
            this.pendingPrefix = pendingPrefix;
        }

        public boolean consumed() {
            return status != Status.NOT_HANDLED;
        }
    }

    private final SoulKeysKeySequence sequence = new SoulKeysKeySequence();

    public Dispatch dispatch(
            boolean emacsPreset,
            Map<String, String> customBindings,
            boolean control,
            boolean meta,
            String keyName,
            long now) {
        return dispatch(emacsPreset ? SoulKeysKeymap.defaultBindings()
                        : java.util.Collections.<String, String>emptyMap(),
                customBindings, control, meta, keyName, now);
    }

    /** Shared multi-key dispatcher for modifier-key editing profiles. */
    public Dispatch dispatch(
            Map<String, String> presetBindings,
            Map<String, String> customBindings,
            boolean control,
            boolean meta,
            String keyName,
            long now) {
        sequence.expire(now, SoulKeysKeymap.PREFIX_TIMEOUT_MS);
        boolean wasPending = sequence.hasPending();

        if (!control && !meta && !wasPending) {
            return result(Status.NOT_HANDLED, null);
        }

        String chord = SoulKeysKeymap.chord(control, meta, keyName);
        if (chord == null) {
            sequence.clear();
            return result(wasPending ? Status.UNBOUND_SEQUENCE : Status.NOT_HANDLED, null);
        }

        String candidate = sequence.candidate(chord);
        String command = SoulKeysKeymap.resolve(
                presetBindings, customBindings, candidate);
        if (command == null && SoulKeysKeymap.isPrefix(
                presetBindings, customBindings, candidate)) {
            sequence.begin(candidate, now);
            return result(Status.PREFIX_PENDING, null);
        }

        sequence.clear();
        if (command == null) {
            return result(wasPending ? Status.UNBOUND_SEQUENCE : Status.NOT_HANDLED, null);
        }
        if (SoulKeysKeymap.DISABLED.equals(command)) {
            return result(Status.DISABLED, null);
        }
        return result(Status.COMMAND, command);
    }

    private Dispatch result(Status status, String command) {
        return new Dispatch(status, command, sequence.pending());
    }

    public boolean hasPending() {
        return sequence.hasPending();
    }

    public String pending() {
        return sequence.pending();
    }

    public boolean expire(long now, long timeoutMillis) {
        return sequence.expire(now, timeoutMillis);
    }

    public void cancel() {
        sequence.cancel();
    }

    public void clear() {
        sequence.clear();
    }
}
