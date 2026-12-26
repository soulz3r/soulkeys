package org.pocketworkstation.pckeyboard;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Behavioral tests for the Emacs executor using a deterministic fake editor. */
public final class SoulKeysEmacsCommandExecutorTest {
    private static final class FakeEditor implements SoulKeysEmacsCommandExecutor.Editor {
        private String text;
        private int selectionStart;
        private int selectionEnd;
        private boolean safe = true;
        private boolean undoSupported;
        private boolean redoSupported;
        private final Deque<String> undo = new ArrayDeque<String>();
        private final Deque<String> redo = new ArrayDeque<String>();

        FakeEditor(String text, int point) {
            this.text = text;
            selectionStart = point;
            selectionEnd = point;
        }

        @Override
        public boolean isSafeForTextCommands() {
            return safe;
        }

        @Override
        public SoulKeysEmacsCommandExecutor.Snapshot snapshot() {
            return safe ? new SoulKeysEmacsCommandExecutor.Snapshot(
                    text, selectionStart, selectionEnd) : null;
        }

        @Override
        public boolean setSelection(int start, int end) {
            if (!safe || start < 0 || end < 0 || start > text.length() || end > text.length()) {
                return false;
            }
            selectionStart = start;
            selectionEnd = end;
            return true;
        }

        @Override
        public boolean replace(int start, int end, String replacement) {
            if (!safe || start < 0 || end < start || end > text.length()) return false;
            undo.push(text);
            redo.clear();
            text = text.substring(0, start) + replacement + text.substring(end);
            selectionStart = start + replacement.length();
            selectionEnd = selectionStart;
            return true;
        }

        @Override
        public boolean moveVertical(int direction, int count) {
            if (!safe) return false;
            int point = selectionEnd;
            int column = point - lineStart(text, point);
            for (int i = 0; i < count; i++) {
                int currentStart = lineStart(text, point);
                int targetStart;
                if (direction < 0) {
                    if (currentStart == 0) break;
                    targetStart = lineStart(text, currentStart - 1);
                } else {
                    int currentEnd = lineContentEnd(text, point);
                    if (currentEnd == text.length()) break;
                    targetStart = currentEnd + terminatorLength(text, currentEnd);
                    if (targetStart > text.length()) targetStart = text.length();
                }
                int targetEnd = lineContentEnd(text, targetStart);
                point = Math.min(targetStart + column, targetEnd);
            }
            selectionStart = selectionEnd = point;
            return true;
        }

        @Override
        public boolean movePage(int direction, int count) {
            return moveVertical(direction, count * 10);
        }

        @Override
        public boolean supportsUndo() {
            return undoSupported;
        }

        @Override
        public boolean supportsRedo() {
            return redoSupported;
        }

        @Override
        public boolean undo() {
            if (!undoSupported || undo.isEmpty()) return false;
            redo.push(text);
            text = undo.pop();
            selectionStart = selectionEnd = Math.min(selectionEnd, text.length());
            return true;
        }

        @Override
        public boolean redo() {
            if (!redoSupported || redo.isEmpty()) return false;
            undo.push(text);
            text = redo.pop();
            selectionStart = selectionEnd = Math.min(selectionEnd, text.length());
            return true;
        }

        private static int lineStart(String value, int point) {
            int i = Math.min(point, value.length());
            while (i > 0 && value.charAt(i - 1) != '\n' && value.charAt(i - 1) != '\r') i--;
            return i;
        }

        private static int lineContentEnd(String value, int point) {
            int i = Math.min(point, value.length());
            while (i < value.length() && value.charAt(i) != '\n' && value.charAt(i) != '\r') i++;
            return i;
        }

        private static int terminatorLength(String value, int point) {
            if (point >= value.length()) return 0;
            if (value.charAt(point) == '\r' && point + 1 < value.length()
                    && value.charAt(point + 1) == '\n') return 2;
            return value.charAt(point) == '\n' || value.charAt(point) == '\r' ? 1 : 0;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void result(SoulKeysCommandResult actual, SoulKeysCommandResult expected,
            String message) {
        check(actual == expected, message + " (expected " + expected + ", got " + actual + ")");
    }

    private static void testCursorAndUnicode() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("A😀bc", 3);
        result(executor.execute("backward-char", 1, editor), SoulKeysCommandResult.EXECUTED,
                "backward-char executes");
        check(editor.selectionEnd == 1, "backward-char moves across a complete supplementary code point");
        result(executor.execute("forward-char", 1, editor), SoulKeysCommandResult.EXECUTED,
                "forward-char executes");
        check(editor.selectionEnd == 3, "forward-char never leaves the cursor inside a surrogate pair");
        result(executor.execute("forward-char", 99, editor), SoulKeysCommandResult.EXECUTED,
                "forward-char clamps at the document end");
        check(editor.selectionEnd == editor.text.length(), "cursor is clamped to document end");
        result(executor.execute("backward-char", -2, editor), SoulKeysCommandResult.EXECUTED,
                "negative backward-char reverses direction");
        check(editor.selectionEnd == 5, "negative backward-char moves right and clamps at document end");
    }

    private static void testWordAndLineMovement() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("one  two three\nlast", 0);
        result(executor.execute("forward-word", 1, editor), SoulKeysCommandResult.EXECUTED,
                "forward-word executes");
        check(editor.selectionEnd == 3, "forward-word stops at the end of the next word");
        result(executor.execute("forward-word", 1, editor), SoulKeysCommandResult.EXECUTED,
                "second forward-word executes");
        check(editor.selectionEnd == 8, "forward-word skips separators then stops at word end");
        result(executor.execute("backward-word", 1, editor), SoulKeysCommandResult.EXECUTED,
                "backward-word executes");
        check(editor.selectionEnd == 5, "backward-word moves to the previous word start");
        result(executor.execute("end-of-line", 1, editor), SoulKeysCommandResult.EXECUTED,
                "end-of-line executes");
        check(editor.selectionEnd == 14, "end-of-line stops before the line terminator");
        result(executor.execute("beginning-of-line", 1, editor), SoulKeysCommandResult.EXECUTED,
                "beginning-of-line executes");
        check(editor.selectionEnd == 0, "beginning-of-line returns to logical line start");
        result(executor.execute("next-line", 1, editor), SoulKeysCommandResult.EXECUTED,
                "next-line executes through editor capability");
        check(editor.selectionEnd == 15, "fake vertical movement preserves the goal column on the next line");
    }

    private static void testParagraphAndBufferMovement() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("first\n\nsecond\nthird\n\nfourth", 2);
        result(executor.execute("forward-paragraph", 1, editor), SoulKeysCommandResult.EXECUTED,
                "forward-paragraph executes");
        check(editor.selectionEnd == 7, "forward-paragraph lands at the next paragraph start");
        result(executor.execute("backward-paragraph", 1, editor), SoulKeysCommandResult.EXECUTED,
                "backward-paragraph executes");
        check(editor.selectionEnd == 0, "backward-paragraph lands at current paragraph start");
        result(executor.execute("end-of-buffer", 1, editor), SoulKeysCommandResult.EXECUTED,
                "end-of-buffer executes");
        check(editor.selectionEnd == editor.text.length(), "end-of-buffer selects document end");
        result(executor.execute("beginning-of-buffer", 1, editor), SoulKeysCommandResult.EXECUTED,
                "beginning-of-buffer executes");
        check(editor.selectionEnd == 0, "beginning-of-buffer selects document start");
        result(executor.execute("goto-line", 3, editor), SoulKeysCommandResult.EXECUTED,
                "argumented goto-line executes");
        check(editor.selectionEnd == 7, "goto-line is one-based and targets line start");
    }

    private static void testMarkRegionAndKillRing() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("alpha beta gamma", 0);
        result(executor.execute("set-mark", 1, editor), SoulKeysCommandResult.EXECUTED,
                "set-mark saves point");
        check(executor.mark() == 0 && editor.text.equals("alpha beta gamma"),
                "set-mark does not alter text or point");
        editor.setSelection(0, 5);
        result(executor.execute("copy-region", 1, editor), SoulKeysCommandResult.EXECUTED,
                "copy-region copies selected text");
        check(executor.killRingNewestFirst().get(0).equals("alpha"),
                "copy-region pushes the selected text into kill ring");
        editor.setSelection(0, 5);
        result(executor.execute("kill-region", 1, editor), SoulKeysCommandResult.EXECUTED,
                "kill-region deletes selected text");
        check(editor.text.equals(" beta gamma"), "kill-region updates document content");
        check(editor.selectionEnd == 0, "kill-region leaves point at the deleted region start");
        result(executor.execute("yank", 1, editor), SoulKeysCommandResult.EXECUTED,
                "yank inserts newest kill-ring entry");
        check(editor.text.equals("alpha beta gamma") && editor.selectionEnd == 5,
                "yank restores text at point and advances point");
        result(executor.execute("rotate-yank", 1, editor), SoulKeysCommandResult.NO_OP,
                "yank rotation without a distinct older entry is a no-op");
        result(executor.execute("kill-region", 1, editor), SoulKeysCommandResult.NO_OP,
                "kill-region without region is a no-op");
    }

    private static void testMarkWordAndParagraph() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("one two\n\nthree four", 5);
        result(executor.execute("mark-word", 1, editor), SoulKeysCommandResult.EXECUTED,
                "mark-word executes");
        check(editor.selectionStart == 4 && editor.selectionEnd == 7,
                "mark-word selects the complete word at point");
        editor.setSelection(10, 10);
        result(executor.execute("mark-paragraph", 1, editor), SoulKeysCommandResult.EXECUTED,
                "mark-paragraph executes");
        check(editor.selectionStart == 9 && editor.selectionEnd == 19,
                "mark-paragraph selects the entire paragraph");
    }

    private static void testDeleteTransformAndInsertion() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("one two", 3);
        result(executor.execute("kill-line", 1, editor), SoulKeysCommandResult.EXECUTED,
                "kill-line executes");
        check(editor.text.equals("one"), "kill-line removes text through line end");
        result(executor.execute("yank", 1, editor), SoulKeysCommandResult.EXECUTED,
                "yank restores killed line text");
        check(editor.text.equals("one two"), "kill ring restores line content");
        editor.setSelection(4, 4);
        result(executor.execute("upcase-word", 1, editor), SoulKeysCommandResult.EXECUTED,
                "upcase-word executes");
        check(editor.text.equals("one TWO"), "upcase-word transforms the next word and preserves its separator");
        result(executor.execute("backward-delete-char", 1, editor), SoulKeysCommandResult.EXECUTED,
                "backward-delete-char executes");
        check(editor.text.equals("one TW"), "backward-delete-char deletes the code point before point");
        result(executor.execute("newline", 2, editor), SoulKeysCommandResult.EXECUTED,
                "newline supports a positive numeric argument");
        check(editor.text.equals("one TW\n\n"), "newline inserts the requested number of line terminators");
        check(editor.selectionEnd == editor.text.length(), "newline leaves point after inserted line terminators");
    }

    private static void testTransposeAndFormatting() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("ab cd", 1);
        result(executor.execute("transpose-chars", 1, editor), SoulKeysCommandResult.EXECUTED,
                "transpose-chars executes");
        check(editor.text.equals("ba cd"), "transpose-chars swaps adjacent code points");
        editor.setSelection(2, 2);
        result(executor.execute("transpose-words", 1, editor), SoulKeysCommandResult.EXECUTED,
                "transpose-words executes");
        check(editor.text.equals("cd ba"), "transpose-words swaps words and preserves separator");
        editor.setSelection(2, 2);
        result(executor.execute("delete-horizontal-space", 1, editor), SoulKeysCommandResult.EXECUTED,
                "delete-horizontal-space executes");
        check(editor.text.equals("cdba"), "delete-horizontal-space removes spaces around point");
        editor.setSelection(editor.text.length(), editor.text.length());
        result(executor.execute("open-line", 1, editor), SoulKeysCommandResult.EXECUTED,
                "open-line executes");
        check(editor.text.equals("cdba\n") && editor.selectionEnd == 4,
                "open-line leaves point before inserted newline");
    }

    private static void testSearchAndCancellation() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("one Two three two", 0);
        result(executor.execute("isearch-forward", 1, editor), SoulKeysCommandResult.PENDING,
                "forward search enters pending state");
        result(executor.searchInput('t', editor), SoulKeysCommandResult.PENDING,
                "search accepts input");
        result(executor.searchInput('w', editor), SoulKeysCommandResult.PENDING,
                "search extends its query");
        result(executor.searchInput('o', editor), SoulKeysCommandResult.PENDING,
                "search extends the complete word query");
        check(editor.selectionStart == 4 && editor.selectionEnd == 7,
                "incremental search selects the first case-insensitive match");
        result(executor.searchRepeat(false, editor), SoulKeysCommandResult.PENDING,
                "search repeat advances to the next match");
        check(editor.selectionStart == 13 && editor.selectionEnd == 16,
                "search repeat selects the next occurrence");
        result(executor.searchBackspace(editor), SoulKeysCommandResult.PENDING,
                "search backspace removes the final query code point");
        check(executor.searchQuery().equals("t"), "search backspace updates its query");
        result(executor.cancel(editor), SoulKeysCommandResult.CANCELLED,
                "C-g cancels search");
        check(editor.selectionStart == 0 && editor.selectionEnd == 0 && !executor.isSearching(),
                "search cancellation restores the original cursor");
        result(executor.execute("isearch-backward", 1, editor), SoulKeysCommandResult.PENDING,
                "reverse search enters pending state");
        editor.setSelection(8, 8);
        result(executor.searchInput('t', editor), SoulKeysCommandResult.PENDING,
                "reverse search accepts input");
        result(executor.acceptSearch(editor), SoulKeysCommandResult.EXECUTED,
                "Enter accepts a search match");
        check(editor.selectionStart == 5 && editor.selectionEnd == 5,
                "accepted reverse search leaves point at the match end");
    }

    private static void testCapabilitiesAndExplicitResults() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("hello", 2);
        result(executor.execute("command-that-does-not-exist", 1, editor),
                SoulKeysCommandResult.NOT_HANDLED, "unknown command is not handled");
        editor.safe = false;
        result(executor.execute("forward-char", 1, editor),
                SoulKeysCommandResult.UNSUPPORTED, "unsafe text fields do not expose snapshots");
        editor.safe = true;
        result(executor.execute("undo", 1, editor),
                SoulKeysCommandResult.UNSUPPORTED, "undo is unsupported without host opt-in");
        editor.undoSupported = true;
        result(executor.execute("newline", 1, editor), SoulKeysCommandResult.EXECUTED,
                "fake editor accepts an edit");
        result(executor.execute("undo", 1, editor), SoulKeysCommandResult.EXECUTED,
                "undo runs when explicitly advertised");
        check(editor.text.equals("hello"), "undo restores the prior document");
        editor.redoSupported = true;
        result(executor.execute("redo", 1, editor), SoulKeysCommandResult.EXECUTED,
                "redo runs when explicitly advertised");
        check(editor.text.equals("hello\n"), "redo reapplies the document change");
        result(executor.execute("keyboard-quit", 1, editor), SoulKeysCommandResult.NO_OP,
                "quit with no pending operation is a no-op");
    }

    public static void main(String[] args) {
        testCursorAndUnicode();
        testWordAndLineMovement();
        testParagraphAndBufferMovement();
        testMarkRegionAndKillRing();
        testMarkWordAndParagraph();
        testDeleteTransformAndInsertion();
        testTransposeAndFormatting();
        testSearchAndCancellation();
        testCapabilitiesAndExplicitResults();
        System.out.println("SoulKeys Emacs executor tests passed.");
    }

    private SoulKeysEmacsCommandExecutorTest() {
    }
}
