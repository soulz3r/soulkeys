package org.pocketworkstation.pckeyboard;

/** Outcome of an editor operation, distinct from whether its shortcut was consumed. */
public enum SoulKeysCommandResult {
    EXECUTED,
    NO_OP,
    UNSUPPORTED,
    FAILED
}
