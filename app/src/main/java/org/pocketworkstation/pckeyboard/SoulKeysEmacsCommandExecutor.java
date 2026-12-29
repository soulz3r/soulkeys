package org.pocketworkstation.pckeyboard;

import java.util.List;

/**
 * Platform-independent facade for the documented SoulKeys Emacs command
 * contract. Android-specific behavior is supplied by Editor.
 */
public final class SoulKeysEmacsCommandExecutor {
    public static final int KILL_RING_CAPACITY = 16;
    public static final int MAX_ARGUMENT = 10000;
    public static final int MAX_REPETITIONS = 100;

    /** Immutable complete document snapshot. Offsets are UTF-16 positions. */
    public static final class Snapshot {
        public final String text;
        public final int selectionStart;
        public final int selectionEnd;

        public Snapshot(String text, int selectionStart, int selectionEnd) {
            this.text = text == null ? "" : text;
            this.selectionStart = selectionStart;
            this.selectionEnd = selectionEnd;
        }

        public int point() {
            return Math.max(0, Math.min(text.length(), selectionEnd));
        }

        public int selectionLow() {
            return Math.min(selectionStart, selectionEnd);
        }

        public int selectionHigh() {
            return Math.max(selectionStart, selectionEnd);
        }
    }

    /**
     * Minimal host surface. snapshot() must return the complete safe document,
     * never a partial surrounding-text window. replace() replaces [start,end).
     */
    public interface Editor {
        boolean isSafeForTextCommands();
        Snapshot snapshot();
        boolean setSelection(int start, int end);
        boolean replace(int start, int end, String replacement);
        boolean moveVertical(int direction, int count);
        boolean movePage(int direction, int count);
        boolean supportsUndo();
        boolean supportsRedo();
        boolean undo();
        boolean redo();
    }

    private final SoulKeysEmacsCommandDispatch dispatch = new SoulKeysEmacsCommandDispatch();

    public SoulKeysCommandResult execute(String command, int argument, Editor editor) {
        return dispatch.execute(command, argument, editor);
    }

    public SoulKeysCommandResult execute(
            String command, int argument, boolean hasNumericArgument, Editor editor) {
        return dispatch.execute(command, argument, hasNumericArgument, editor);
    }

    public boolean isSearching() { return dispatch.isSearching(); }
    public SoulKeysCommandResult searchInput(int codePoint, Editor editor) { return dispatch.searchInput(codePoint, editor); }
    public SoulKeysCommandResult searchBackspace(Editor editor) { return dispatch.searchBackspace(editor); }
    public SoulKeysCommandResult searchRepeat(boolean backwards, Editor editor) { return dispatch.searchRepeat(backwards, editor); }
    public SoulKeysCommandResult acceptSearch(Editor editor) { return dispatch.acceptSearch(editor); }
    public List<String> killRingNewestFirst() { return dispatch.killRingNewestFirst(); }
    public SoulKeysCommandResult cancel(Editor editor) { return dispatch.cancel(editor); }
    public int mark() { return dispatch.mark(); }
    public String searchQuery() { return dispatch.searchQuery(); }
    public void noteOtherInput() { dispatch.noteOtherInput(); }
    public void reset() { dispatch.reset(); }

    static boolean valid(Snapshot snapshot) {
        return snapshot != null && snapshot.text != null
                && validOffset(snapshot.selectionStart, snapshot.text.length())
                && validOffset(snapshot.selectionEnd, snapshot.text.length());
    }

    private static boolean validOffset(int offset, int length) {
        return offset >= 0 && offset <= length;
    }
}
