package org.pocketworkstation.pckeyboard;

import java.util.List;

/** Search behavior checks for the Emacs command executor. */
final class SoulKeysEmacsSearchTest extends SoulKeysEmacsCommandExecutorTestSupport {
static void testSearchAndCancellation() {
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

static void testCapabilitiesAndExplicitResults() {
        SoulKeysEmacsCommandExecutor executor = new SoulKeysEmacsCommandExecutor();
        FakeEditor editor = new FakeEditor("hello", 5);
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

static void testArgumentBoundsAndPendingCommands() {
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

static void testSearchNoMatchAndQueryReset() {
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

    static void run() {
        testSearchAndCancellation();
        testCapabilitiesAndExplicitResults();
        testArgumentBoundsAndPendingCommands();
        testSearchNoMatchAndQueryReset();
    }
}
