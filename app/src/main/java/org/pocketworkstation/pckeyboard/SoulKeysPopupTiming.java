package org.pocketworkstation.pckeyboard;

/** Pure deadline calculations for printable-key popup visibility and exit transitions. */
public final class SoulKeysPopupTiming {
    private SoulKeysPopupTiming() { }

    /** Delay before exit starts so the complete exit transition fits inside the visibility budget. */
    public static long dismissStartDelay(long maximumVisibleMillis, long exitDurationMillis) {
        long maximum = Math.max(0L, Math.min(2000L, maximumVisibleMillis));
        long exit = Math.max(0L, Math.min(2000L, exitDurationMillis));
        return Math.max(0L, maximum - Math.min(maximum, exit));
    }

    /** Caps an exit animation to the time left before the applicable visibility deadline. */
    public static long remainingExitDuration(long maximumVisibleMillis,
            long elapsedSinceAnchorMillis, long requestedExitDurationMillis) {
        long maximum = Math.max(0L, Math.min(2000L, maximumVisibleMillis));
        long elapsed = Math.max(0L, elapsedSinceAnchorMillis);
        long requested = Math.max(0L, Math.min(2000L, requestedExitDurationMillis));
        long remaining = Math.max(0L, maximum - Math.min(maximum, elapsed));
        return Math.min(requested, remaining);
    }
}
