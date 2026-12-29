package org.pocketworkstation.pckeyboard;

import java.util.List;

/** Editing behavior checks for the Emacs command executor. */
final class SoulKeysEmacsEditingTest extends SoulKeysEmacsCommandExecutorTestSupport {
static void testDeleteTransformAndInsertion() {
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

static void testTransposeAndFormatting() {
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

static void testInsertionIndentationAndLineOperations() {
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

static void testDeleteCharReverseLineAndKillArguments() {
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

    static void run() {
        testDeleteTransformAndInsertion();
        testTransposeAndFormatting();
        testInsertionIndentationAndLineOperations();
        testDeleteCharReverseLineAndKillArguments();
    }
}
