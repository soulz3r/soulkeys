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
        private boolean allowSelection = true;
        private boolean allowReplace = true;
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
            if (!safe || !allowSelection || start < 0 || end < 0
                    || start > text.length() || end > text.length()) {
                return false;
            }
            selectionStart = start;
            selectionEnd = end;
            return true;
        }

        @Override
        public boolean replace(int start, int end, String replacement) {
            if (!safe || !allowReplace || start < 0 || end < start
                    || end > text.length()) return false;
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
        result(executor.execute("backward-char", -2, editor), SoulKeysCommandResult.EXECUTED,
                "negative backward-char reverses direction");
        check(editor.selectionEnd == 5, "negative backward-char moves right two code points");
        result(executor.execute("forward-char", 99, editor), SoulKeysCommandResult.NO_OP,
                "forward-char at the document end is a no-op");
        check(editor.selectionEnd == editor.text.length(), "cursor remains at document end");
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
        check(editor.selectionStart == 14 && editor.selectionEnd == 17,
                "search repeat selects the next occurrence");
        result(executor.searchBackspace(editor), SoulKeysCommandResult.PENDING,
                "search backspace removes the final query code point");
        check(executor.searchQuery().equals("tw"), "search backspace removes exactly one query code point");
        check(editor.selectionStart == 4 && editor.selectionEnd == 6,
                "shortened search recomputes from the original forward-search origin");
        result(executor.cancel(editor), SoulKeysCommandResult.CANCELLED,
                "C-g cancels search");
        check(editor.selectionStart == 0 && editor.selectionEnd == 0 && !executor.isSearching(),
                "search cancellation restores the original cursor");
        editor.setSelection(8, 8);
        result(executor.execute("isearch-backward", 1, editor), SoulKeysCommandResult.PENDING,
                "reverse search enters pending state from the current point");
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


    private static void testSentenceAndPageMovement() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor sentence = new FakeEditor("First. Second! Third?", 0);
        result(executor.execute("end-of-sentence", 1, sentence), SoulKeysCommandResult.EXECUTED,
                "end-of-sentence executes");
        check(sentence.selectionEnd == 6, "end-of-sentence stops immediately after punctuation");
        sentence.setSelection(sentence.text.length(), sentence.text.length());
        result(executor.execute("beginning-of-sentence", 1, sentence), SoulKeysCommandResult.EXECUTED,
                "beginning-of-sentence executes");
        check(sentence.selectionEnd == 15,
                "beginning-of-sentence skips punctuation and following whitespace");

        FakeEditor pages = new FakeEditor("0\n1\n2\n3\n4\n5\n6\n7\n8\n9\n10\n11", 0);
        result(executor.execute("scroll-up", 1, pages), SoulKeysCommandResult.EXECUTED,
                "scroll-up delegates a page movement to the editor");
        check(pages.selectionEnd == 20, "scroll-up advances ten visual lines in the fake editor");
        result(executor.execute("scroll-down", 1, pages), SoulKeysCommandResult.EXECUTED,
                "scroll-down delegates a page movement to the editor");
        check(pages.selectionEnd == 0, "scroll-down returns to the original visual line");
    }

    private static void testMarkExchangeRegionAndBuffer() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("alpha beta", 2);
        result(executor.execute("set-mark", 1, editor), SoulKeysCommandResult.EXECUTED,
                "set-mark records the current point");
        editor.setSelection(8, 8);
        result(executor.execute("exchange-point-and-mark", 1, editor),
                SoulKeysCommandResult.EXECUTED, "exchange-point-and-mark executes");
        check(editor.selectionStart == 8 && editor.selectionEnd == 2 && executor.mark() == 8,
                "exchange-point-and-mark swaps point and mark while retaining the region");
        result(executor.execute("exchange-point-and-mark", 1, editor),
                SoulKeysCommandResult.EXECUTED, "exchange-point-and-mark can be reversed");
        check(editor.selectionStart == 2 && editor.selectionEnd == 8 && executor.mark() == 2,
                "second exchange restores the original anchor and point");

        result(executor.execute("upcase-region", 1, editor), SoulKeysCommandResult.EXECUTED,
                "upcase-region uses the selected mark region");
        check(editor.text.equals("alPHA BEta") && editor.selectionEnd == 8,
                "upcase-region changes only the selected range and leaves point after it");
        editor.setSelection(0, 5);
        result(executor.execute("downcase-region", 1, editor), SoulKeysCommandResult.EXECUTED,
                "downcase-region uses a native editor selection");
        check(editor.text.equals("alpha BEta"), "downcase-region changes the native selection only");

        result(executor.execute("select-buffer", 1, editor), SoulKeysCommandResult.EXECUTED,
                "select-buffer selects the complete safe document");
        check(editor.selectionStart == 0 && editor.selectionEnd == editor.text.length()
                        && executor.mark() == 0,
                "select-buffer places mark at buffer start and point at buffer end");
    }

    private static void testKillWordsAndYankRotation() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor forward = new FakeEditor("one two three", 4);
        result(executor.execute("kill-word", 1, forward), SoulKeysCommandResult.EXECUTED,
                "kill-word deletes the next word");
        check(forward.text.equals("one  three") && forward.selectionEnd == 4,
                "kill-word leaves point at the deletion start");
        check(executor.killRingNewestFirst().get(0).equals("two"),
                "kill-word stores the removed text in the kill ring");

        FakeEditor backward = new FakeEditor("one two", 7);
        SoulKeysEmacsCommandExecutor backwardExecutor = new SoulKeysEmacsCommandExecutor();
        result(backwardExecutor.execute("backward-kill-word", 1, backward),
                SoulKeysCommandResult.EXECUTED, "backward-kill-word deletes the previous word");
        check(backward.text.equals("one ") && backward.selectionEnd == 4,
                "backward-kill-word leaves point at the deletion start");
        check(backwardExecutor.killRingNewestFirst().get(0).equals("two"),
                "backward-kill-word stores its deleted text");

        FakeEditor line = new FakeEditor("one\ntwo", 7);
        result(backwardExecutor.execute("backward-kill-line", 1, line),
                SoulKeysCommandResult.EXECUTED, "custom backward-kill-line executes");
        check(line.text.equals("one\n") && line.selectionEnd == 4,
                "backward-kill-line removes only text before point on the current line");

        FakeEditor ring = new FakeEditor("alpha beta", 0);
        SoulKeysEmacsCommandExecutor ringExecutor = new SoulKeysEmacsCommandExecutor();
        ring.setSelection(0, 5);
        result(ringExecutor.execute("copy-region", 1, ring), SoulKeysCommandResult.EXECUTED,
                "first copy populates the kill ring");
        ring.setSelection(6, 10);
        result(ringExecutor.execute("copy-region", 1, ring), SoulKeysCommandResult.EXECUTED,
                "second copy becomes the newest kill");
        ring.setSelection(6, 10);
        result(ringExecutor.execute("copy-region", 1, ring), SoulKeysCommandResult.EXECUTED,
                "duplicate kills remain separate ring entries");
        check(ringExecutor.killRingNewestFirst().size() == 3,
                "kill ring retains duplicate entries in insertion order");
        ring.setSelection(0, 0);
        result(ringExecutor.execute("yank", 1, ring), SoulKeysCommandResult.EXECUTED,
                "yank inserts the newest kill");
        check(ring.text.equals("betaalpha beta") && ring.selectionEnd == 4,
                "yank inserts at point and places point after inserted text");
        result(ringExecutor.execute("rotate-yank", 1, ring), SoulKeysCommandResult.EXECUTED,
                "rotate-yank replaces the immediately preceding yank");
        check(ring.text.equals("alphaalpha beta") && ring.selectionEnd == 5,
                "yank rotation replaces the old yank without disturbing surrounding text");
        ringExecutor.noteOtherInput();
        result(ringExecutor.execute("rotate-yank", 1, ring), SoulKeysCommandResult.NO_OP,
                "unrelated input invalidates yank rotation");
    }

    private static void testInsertionIndentationAndLineOperations() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor indent = new FakeEditor("    item", 4);
        result(executor.execute("newline-and-indent", 1, indent), SoulKeysCommandResult.EXECUTED,
                "newline-and-indent executes");
        check(indent.text.equals("    \n    item") && indent.selectionEnd == 9,
                "newline-and-indent copies the current line's leading indentation");

        FakeEditor tab = new FakeEditor("x", 1);
        result(executor.execute("indent-tab", 1, tab), SoulKeysCommandResult.EXECUTED,
                "indent-tab executes");
        check(tab.text.equals("x\t") && tab.selectionEnd == 2,
                "indent-tab inserts one literal tab and advances point");

        FakeEditor quote = new FakeEditor("x", 1);
        result(executor.execute("quoted-insert", 1, quote), SoulKeysCommandResult.PENDING,
                "quoted-insert arms the next-character operation");
        check(quote.text.equals("x") && quote.selectionEnd == 1,
                "quoted-insert does not edit until the literal character arrives");

        FakeEditor join = new FakeEditor("hello\n    world", 10);
        result(executor.execute("delete-indentation", 1, join), SoulKeysCommandResult.EXECUTED,
                "delete-indentation joins the current line to the previous line");
        check(join.text.equals("hello world") && join.selectionEnd == 6,
                "delete-indentation removes newline and indentation and inserts one separator");

        FakeEditor blanks = new FakeEditor("first\n\n\nsecond", 0);
        result(executor.execute("delete-blank-lines", 1, blanks), SoulKeysCommandResult.EXECUTED,
                "delete-blank-lines executes on a nonblank line");
        check(blanks.text.equals("first\nsecond") && blanks.selectionEnd == 6,
                "delete-blank-lines collapses the blank lines after point");

        FakeEditor lines = new FakeEditor("one\ntwo\nthree", 5);
        result(executor.execute("transpose-lines", 1, lines), SoulKeysCommandResult.EXECUTED,
                "transpose-lines swaps the current line with its predecessor");
        check(lines.text.equals("two\none\nthree") && lines.selectionEnd == 5,
                "transpose-lines preserves line terminators and the cursor column");
    }

    private static void testArgumentBoundsAndPendingCommands() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("x", 1);
        result(executor.execute("goto-line", 1, false, editor), SoulKeysCommandResult.PENDING,
                "goto-line without a numeric argument waits for line input");
        result(executor.execute("newline", -1, editor), SoulKeysCommandResult.NO_OP,
                "newline rejects a non-positive repetition count");
        result(executor.execute("newline", 101, editor), SoulKeysCommandResult.EXECUTED,
                "newline accepts a bounded positive numeric argument");
        check(editor.text.length() == 101 && editor.selectionEnd == 101,
                "numeric repetitions are capped at one hundred edits");
    }

    private static void testSearchNoMatchAndQueryReset() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("alpha beta", 2);
        result(executor.execute("isearch-forward", 1, editor), SoulKeysCommandResult.PENDING,
                "search starts from the active cursor");
        result(executor.searchInput('z', editor), SoulKeysCommandResult.PENDING,
                "search remains pending when no match exists");
        check(editor.selectionStart == 2 && editor.selectionEnd == 2,
                "a missing search match does not move the editor selection");
        result(executor.searchBackspace(editor), SoulKeysCommandResult.PENDING,
                "search backspace accepts an empty query");
        check(executor.searchQuery().isEmpty() && editor.selectionStart == 2
                        && editor.selectionEnd == 2,
                "removing the entire query restores the original selection");
        result(executor.searchInput('b', editor), SoulKeysCommandResult.PENDING,
                "search can continue after clearing a no-match query");
        check(editor.selectionStart == 6 && editor.selectionEnd == 7,
                "new search input is evaluated against the original search origin");
        result(executor.acceptSearch(editor), SoulKeysCommandResult.EXECUTED,
                "search accepts a new match after a no-match query");
        check(editor.selectionStart == 7 && editor.selectionEnd == 7,
                "accepted search leaves point at the end of the match");
    }


    private static void testMarkFallbackAndWordTransformations() {
        SoulKeysEmacsCommandExecutor regionExecutor = new SoulKeysEmacsCommandExecutor();
        FakeEditor region = new FakeEditor("alpha beta", 2);
        result(regionExecutor.execute("set-mark", 1, region), SoulKeysCommandResult.EXECUTED,
                "mark fallback saves an anchor without creating a native selection");
        region.setSelection(5, 5);
        result(regionExecutor.execute("copy-region", 1, region), SoulKeysCommandResult.EXECUTED,
                "copy-region resolves a collapsed selection through mark and point");
        check(regionExecutor.killRingNewestFirst().get(0).equals("pha"),
                "mark fallback copies the exact mark-to-point range");
        result(regionExecutor.execute("kill-region", 1, region), SoulKeysCommandResult.EXECUTED,
                "kill-region resolves the same mark-to-point range");
        check(region.text.equals("al beta") && region.selectionEnd == 2
                        && regionExecutor.mark() == -1,
                "kill-region deletes the resolved range, collapses point and clears mark");

        SoulKeysEmacsCommandExecutor transform = new SoulKeysEmacsCommandExecutor();
        FakeEditor words = new FakeEditor("ONE two THREE", 0);
        result(transform.execute("downcase-word", 1, words), SoulKeysCommandResult.EXECUTED,
                "downcase-word executes");
        check(words.text.equals("one two THREE") && words.selectionEnd == 3,
                "downcase-word changes the next word and advances point");
        words.setSelection(4, 4);
        result(transform.execute("capitalize-word", 1, words), SoulKeysCommandResult.EXECUTED,
                "capitalize-word executes");
        check(words.text.equals("one Two THREE") && words.selectionEnd == 7,
                "capitalize-word uppercases the first code point and lowercases the rest");
        result(transform.execute("upcase-word", -1, words), SoulKeysCommandResult.EXECUTED,
                "negative upcase-word operates on the previous word");
        check(words.text.equals("one TWO THREE") && words.selectionEnd == 4,
                "negative word transformation leaves point at the transformed word start");

        SoulKeysEmacsCommandExecutor unicode = new SoulKeysEmacsCommandExecutor();
        FakeEditor expanding = new FakeEditor("straße", 0);
        result(unicode.execute("upcase-word", 1, expanding), SoulKeysCommandResult.EXECUTED,
                "Unicode uppercase transformation executes");
        check(expanding.text.equals("STRASSE") && expanding.selectionEnd == 7,
                "Unicode case expansion updates the text and cursor by the converted UTF-16 length");
    }


    private static void testMarkSurvivesRejectedEditorOperations() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("alpha beta", 2);
        result(executor.execute("set-mark", 1, editor), SoulKeysCommandResult.EXECUTED,
                "mark is established before testing rejected operations");
        editor.setSelection(5, 5);
        editor.allowReplace = false;
        result(executor.execute("kill-region", 1, editor), SoulKeysCommandResult.FAILED,
                "kill-region reports a host replacement failure");
        check(editor.text.equals("alpha beta") && executor.mark() == 2,
                "failed region deletion preserves both document text and mark");

        editor.allowReplace = true;
        editor.allowSelection = false;
        result(executor.execute("select-buffer", 1, editor), SoulKeysCommandResult.FAILED,
                "select-buffer reports a rejected host selection");
        check(executor.mark() == 2, "failed full-buffer selection preserves the prior mark");
        result(executor.execute("mark-word", 1, editor), SoulKeysCommandResult.FAILED,
                "mark-word reports a rejected host selection");
        check(executor.mark() == 2, "failed mark-word selection preserves the prior mark");
    }


    private static void testDeleteCharReverseLineAndKillArguments() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor unicode = new FakeEditor("A😀B", 1);
        result(executor.execute("delete-char", 1, unicode), SoulKeysCommandResult.EXECUTED,
                "delete-char removes the code point at point");
        check(unicode.text.equals("AB") && unicode.selectionEnd == 1,
                "delete-char removes a complete supplementary character");
        result(executor.execute("delete-char", -1, unicode), SoulKeysCommandResult.EXECUTED,
                "negative delete-char deletes backward");
        check(unicode.text.equals("B") && unicode.selectionEnd == 0,
                "negative delete-char reverses direction and updates point");

        FakeEditor vertical = new FakeEditor("a\nbb\nccc", 6);
        result(executor.execute("previous-line", 1, vertical), SoulKeysCommandResult.EXECUTED,
                "previous-line delegates vertical movement to the host");
        check(vertical.selectionEnd == 3,
                "previous-line preserves the preferred horizontal column");

        FakeEditor reverseKill = new FakeEditor("one\ntwo\nthree", 6);
        result(executor.execute("kill-line", -1, reverseKill), SoulKeysCommandResult.EXECUTED,
                "negative kill-line deletes backward to the current line start");
        check(reverseKill.text.equals("one\no\nthree") && reverseKill.selectionEnd == 4,
                "negative kill-line preserves the text after point and moves point to the deletion start");

        FakeEditor boundedRing = new FakeEditor("a b", 0);
        SoulKeysEmacsCommandExecutor ringExecutor = new SoulKeysEmacsCommandExecutor();
        for (int i = 0; i < 18; i++) {
            boundedRing.setSelection(i % 2 == 0 ? 0 : 2, i % 2 == 0 ? 1 : 3);
            result(ringExecutor.execute("copy-region", 1, boundedRing),
                    SoulKeysCommandResult.EXECUTED, "copy-region adds a kill-ring entry");
        }
        List<String> newestFirst = ringExecutor.killRingNewestFirst();
        check(newestFirst.size() == SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY,
                "kill ring retains no more than its configured capacity");
        check(newestFirst.get(0).equals("b") && newestFirst.get(1).equals("a"),
                "kill ring wraps while retaining newest-first insertion order");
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
        testSentenceAndPageMovement();
        testMarkExchangeRegionAndBuffer();
        testKillWordsAndYankRotation();
        testInsertionIndentationAndLineOperations();
        testArgumentBoundsAndPendingCommands();
        testSearchNoMatchAndQueryReset();
        testMarkFallbackAndWordTransformations();
        testMarkSurvivesRejectedEditorOperations();
        testDeleteCharReverseLineAndKillArguments();
        System.out.println("SoulKeys Emacs executor tests passed.");
    }

    private SoulKeysEmacsCommandExecutorTest() {
    }
}
