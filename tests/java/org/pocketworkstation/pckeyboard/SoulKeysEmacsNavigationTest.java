package org.pocketworkstation.pckeyboard;

import java.util.List;

/** Navigation behavior checks for the Emacs command executor. */
final class SoulKeysEmacsNavigationTest extends SoulKeysEmacsCommandExecutorTestSupport {
static void testCursorAndUnicode() {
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

static void testWordAndLineMovement() {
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

static void testParagraphAndBufferMovement() {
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

static void testSentenceAndPageMovement() {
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

    static void run() {
        testCursorAndUnicode();
        testWordAndLineMovement();
        testParagraphAndBufferMovement();
        testSentenceAndPageMovement();
    }
}
