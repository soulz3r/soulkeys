package org.pocketworkstation.pckeyboard;

/** Small, deterministic state machine for multi-chord editor shortcuts. */
public final class SoulKeysKeySequence {
    private String pending = "";
    private long startedAt;

    public boolean hasPending() {
        return !pending.isEmpty();
    }

    public String pending() {
        return pending;
    }

    public String candidate(String chord) {
        if (chord == null || chord.isEmpty()) return null;
        return pending.isEmpty() ? chord : pending + " " + chord;
    }

    public void begin(String prefix, long now) {
        if (prefix == null || prefix.isEmpty()) {
            clear();
            return;
        }
        pending = prefix;
        startedAt = now;
    }

    /** Expires a sequence only after the configured timeout has elapsed. */
    public boolean expire(long now, long timeoutMillis) {
        if (!pending.isEmpty() && timeoutMillis >= 0L
                && now >= startedAt && now - startedAt > timeoutMillis) {
            clear();
            return true;
        }
        return false;
    }

    public void cancel() {
        clear();
    }

    public void clear() {
        pending = "";
        startedAt = 0L;
    }
}
