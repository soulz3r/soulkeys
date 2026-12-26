package org.pocketworkstation.pckeyboard;

/** Capability policy for editor commands that depend on host-provided text access. */
public final class SoulKeysEditorCapabilities {
    private SoulKeysEditorCapabilities() {
    }

    public static boolean supportsIncrementalSearch(
            boolean terminalOwned, boolean sensitive, boolean completeExtractedTextAvailable) {
        return !terminalOwned && !sensitive && completeExtractedTextAvailable;
    }

    public static boolean forwardsHistoryToHost(boolean terminalOwned) {
        return terminalOwned;
    }

    public static boolean allowsSurroundingText(boolean terminalOwned, boolean sensitive) {
        return allowsSurroundingText(true, terminalOwned, sensitive);
    }

    public static boolean allowsSurroundingText(
            boolean editorInfoAvailable, boolean terminalOwned, boolean sensitive) {
        return editorInfoAvailable && !terminalOwned && !sensitive;
    }

    public static boolean supportsUndoRedo(boolean hostExposesSafeUndoOperation) {
        return hostExposesSafeUndoOperation;
    }
}
