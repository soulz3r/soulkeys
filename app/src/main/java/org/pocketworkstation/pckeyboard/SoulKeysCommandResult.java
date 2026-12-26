package org.pocketworkstation.pckeyboard;

/**
 * Explicit outcome of an editor command. Shortcut consumption and editor
 * success are separate facts.
 */
public enum SoulKeysCommandResult {
    NOT_HANDLED,
    PENDING,
    EXECUTED,
    NO_OP,
    UNSUPPORTED,
    FAILED,
    CANCELLED;

    /** Whether the command executor owns the command and consumed its input. */
    public boolean handled() {
        return this != NOT_HANDLED;
    }

    /** Whether the requested editor operation was accepted by the host. */
    public boolean succeeded() {
        return this == EXECUTED;
    }

    /** Whether an editor operation may safely be treated as successful. */
    public boolean completed() {
        return this == EXECUTED || this == NO_OP;
    }
}
