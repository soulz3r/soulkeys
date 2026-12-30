package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.ArrayList;

/** End-to-end Vim command tests against a deterministic in-memory editor. */
final class SoulKeysVimCommandExecutorTest {
    private SoulKeysVimCommandExecutorTest() {
    }

    static void run() {
        testInsertAndUndoGrouping();
        testRapidInsertBurst();
        testFinishSession();
        testOperatorsAndRegisters();
        testDotRepeatLinewiseDelete();
        testTextObjectsAndChangeTransactions();
        testVisualSelection();
        testPutAndReplaceMode();
        testDotRepeat();
        testSearchAndMarks();
        testFindRepeatAcrossModes();
        testBackwardFindOperators();
        testUnmatchedBlockMotionOperators();
        testSemanticMotionProvider();
        testZeroMotionOperator();
        testViewportBackedMotions();
        testViewportDotRepeat();
        testPreferredColumnResetsAfterSearch();
        testExternalEditInvalidatesUndo();
        testPrivacyAndReadOnlyBoundaries();
    }

    private static SoulKeysVimCommandExecutor.Dispatch key(
            SoulKeysVimCommandExecutor executor, SoulKeysVimFakeEditor editor,
            String key, long time) {
        return executor.dispatch(key, time, editor);
    }

    private static void testInsertAndUndoGrouping() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("cat", 1);

        key(executor, editor, "i", 1L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                "i enters the independent Vim Insert mode");
        int snapshotsBeforeInsertText = editor.snapshotCalls;
        key(executor, editor, "X", 2L);
        key(executor, editor, "Y", 3L);
        key(executor, editor, "Z", 4L);
        check(editor.snapshotCalls == snapshotsBeforeInsertText,
                "ordinary Insert keystrokes do not fetch full-document snapshots");
        check("cXYZat".equals(editor.text()),
                "Insert mode forwards printable input to the host editor");
        key(executor, editor, "Esc", 5L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL
                        && executor.undoDepth() == 1,
                "an Insert session closes as one Vim undo transaction");

        key(executor, editor, "u", 6L);
        check("cat".equals(editor.text()) && executor.redoDepth() == 1,
                "u restores the complete document before the Insert session");
        key(executor, editor, "Ctrl-r", 7L);
        check("cXYZat".equals(editor.text()) && executor.undoDepth() == 1,
                "Ctrl-r redoes the complete Insert session");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("cat", 1);
        key(executor, editor, "a", 10L);
        key(executor, editor, "!", 11L);
        key(executor, editor, "Esc", 12L);
        check("ca!t".equals(editor.text()),
                "a enters Insert after the cursor grapheme");
    }

    private static void testRapidInsertBurst() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("start", 0);
        key(executor, editor, "i", 100L);
        String payload = "rapid typing 123";
        long time = 101L;
        for (int i = 0; i < payload.length(); i++) {
            key(executor, editor, String.valueOf(payload.charAt(i)), time++);
            check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                    "a rapid Insert burst must remain in Insert mode");
        }
        check((payload + "start").equals(editor.text()),
                "a rapid Insert burst preserves every committed character");
        key(executor, editor, "Esc", time);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL
                        && executor.undoDepth() == 1,
                "Escape finalizes a rapid Insert burst as one undo transaction");
        key(executor, editor, "u", time + 1L);
        check("start".equals(editor.text()),
                "one undo restores the document after a rapid Insert burst");
    }

    private static void testFinishSession() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("cat", 1);
        key(executor, editor, "i", 1L);
        key(executor, editor, "X", 2L);
        executor.finishSession(editor);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL
                        && executor.undoDepth() == 1
                        && "cXat".equals(editor.text()),
                "ending an Insert session finalizes one undo transaction and returns to Normal");
        key(executor, editor, "u", 3L);
        check("cat".equals(editor.text()),
                "the finalized input-session transaction remains undoable");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcdef", 1);
        key(executor, editor, "v", 10L);
        key(executor, editor, "l", 11L);
        check(editor.snapshot().hasSelection(), "Visual test has an active selection");
        executor.finishSession(editor);
        check(!editor.snapshot().hasSelection()
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "ending a Visual session collapses its host selection safely");
    }

    private static void testOperatorsAndRegisters() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("one two three", 0);
        key(executor, editor, "d", 1L);
        key(executor, editor, "w", 2L);
        check("two three".equals(editor.text()),
                "dw deletes the word and separator selected by its exclusive motion");
        check("one ".equals(executor.registers().get(null).text),
                "dw writes the exact deleted text to the unnamed register");

        key(executor, editor, "u", 3L);
        check("one two three".equals(editor.text()),
                "Vim undo restores an operator deletion");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo", 0);
        key(executor, editor, "d", 4L);
        key(executor, editor, "w", 5L);
        check("\ntwo".equals(editor.text())
                        && "one".equals(executor.registers().get(null).text),
                "dw at column one of the next line uses Vim's cross-line exclusive exception");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("hello world", 2);
        key(executor, editor, "c", 6L);
        key(executor, editor, "w", 7L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT
                        && "he world".equals(editor.text()),
                "cw on a non-blank character uses ce semantics and preserves following whitespace");
        key(executor, editor, "X", 8L);
        key(executor, editor, "Esc", 9L);
        check("heX world".equals(editor.text()),
                "cw inserts at the original cursor after the special-case change range");
        key(executor, editor, "u", 10L);
        check("hello world".equals(editor.text()),
                "one undo restores the complete cw change transaction");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo", 0);
        key(executor, editor, "d", 8L);
        key(executor, editor, "g", 9L);
        SoulKeysCommandResult unsupportedWrappedDelete =
                key(executor, editor, "j", 10L).result;
        check(unsupportedWrappedDelete == SoulKeysCommandResult.UNSUPPORTED
                        && "one\ntwo".equals(editor.text())
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "dgj reports unsupported viewport movement without editing or sticking in Operator-pending");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo\nthree", 0);
        key(executor, editor, "2", 10L);
        key(executor, editor, "d", 11L);
        key(executor, editor, "d", 12L);
        check("three".equals(editor.text()),
                "2dd deletes exactly two logical lines");
        check("one\ntwo\n".equals(executor.registers().get("1").text),
                "linewise deletion retains its newline and register type");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\n\ntwo", 0);
        key(executor, editor, "d", 16L);
        SoulKeysCommandResult paragraphDelete =
                key(executor, editor, "}", 17L).result;
        check(paragraphDelete == SoulKeysCommandResult.EXECUTED
                        && "\ntwo".equals(editor.text())
                        && executor.registers().get(null).kind
                                == SoulKeysVimRegisters.Kind.LINEWISE,
                "d} from the first non-blank position applies Vim's exclusive-linewise rule");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\n\ntwo", 1);
        key(executor, editor, "d", 18L);
        SoulKeysCommandResult characterDelete =
                key(executor, editor, "}", 19L).result;
        check(characterDelete == SoulKeysCommandResult.EXECUTED
                        && "o\n\ntwo".equals(editor.text())
                        && executor.registers().get(null).kind
                                == SoulKeysVimRegisters.Kind.CHARACTERWISE,
                "d} from inside a line remains characterwise and stops before the line break");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abc", 1);
        key(executor, editor, "x", 20L);
        check("ac".equals(editor.text())
                        && "b".equals(executor.registers().get("-").text),
                "x deletes one grapheme and records a small delete");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("a\uD83D\uDE00b", 1);
        key(executor, editor, "x", 30L);
        check("ab".equals(editor.text()),
                "x deletes a full supplementary grapheme without splitting its surrogate pair");
    }

    private static void testDotRepeatLinewiseDelete() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor(
                "one\ntwo\nthree\nfour", 0);
        key(executor, editor, "d", 1L);
        key(executor, editor, "d", 2L);
        check("two\nthree\nfour".equals(editor.text()),
                "dd deletes the current logical line");
        editor.setSelection(4, 4);
        SoulKeysCommandResult repeated = key(executor, editor, ".", 3L).result;
        check(repeated == SoulKeysCommandResult.EXECUTED
                        && "two\nfour".equals(editor.text()),
                "dot repeats a linewise delete at the current line");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo\nthree\nfour\nfive", 0);
        key(executor, editor, "2", 10L);
        key(executor, editor, "d", 11L);
        key(executor, editor, "d", 12L);
        check("three\nfour\nfive".equals(editor.text()),
                "2dd deletes two logical lines");
        key(executor, editor, ".", 13L);
        check("five".equals(editor.text()),
                "dot preserves the original count of a counted linewise delete");
    }

    private static void testTextObjectsAndChangeTransactions() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("hello world", 2);
        key(executor, editor, "d", 1L);
        key(executor, editor, "i", 2L);
        key(executor, editor, "w", 3L);
        check(" world".equals(editor.text()),
                "diw deletes the inner word selected by the text-object resolver");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("hello world", 2);
        key(executor, editor, "c", 10L);
        key(executor, editor, "i", 11L);
        key(executor, editor, "w", 12L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT
                        && " world".equals(editor.text()),
                "ciw deletes the inner word and enters Insert mode");
        key(executor, editor, "h", 13L);
        key(executor, editor, "i", 14L);
        key(executor, editor, "Esc", 15L);
        check("hi world".equals(editor.text()) && executor.undoDepth() == 1,
                "the ciw delete and its following Insert text are one undo transaction");
        key(executor, editor, "u", 16L);
        check("hello world".equals(editor.text()),
                "one undo reverses both the change operator and inserted text");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("call(a(b)c)", 7);
        key(executor, editor, "d", 20L);
        key(executor, editor, "a", 21L);
        key(executor, editor, ")", 22L);
        check("call(ac)".equals(editor.text()),
                "da) deletes the nearest around-parentheses range");
    }

    private static void testVisualSelection() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("abcdef", 1);
        key(executor, editor, "v", 1L);
        key(executor, editor, "l", 2L);
        check(editor.snapshot().selectionStart == 1
                        && editor.snapshot().selectionEnd == 3,
                "Visual mode preserves its anchor while the active endpoint moves");
        key(executor, editor, "d", 3L);
        check("adef".equals(editor.text())
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "Visual delete edits the selected range and exits Visual mode");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo\nthree", 1);
        key(executor, editor, "V", 10L);
        key(executor, editor, "j", 11L);
        key(executor, editor, "d", 12L);
        check("three".equals(editor.text()),
                "linewise Visual deletion removes complete selected logical lines");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("AbCd", 0);
        key(executor, editor, "v", 20L);
        key(executor, editor, "l", 21L);
        key(executor, editor, "u", 22L);
        check("abCd".equals(editor.text()),
                "Visual u lowercases the selected character range");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abCd", 0);
        key(executor, editor, "v", 30L);
        key(executor, editor, "l", 31L);
        key(executor, editor, "U", 32L);
        check("ABCd".equals(editor.text()),
                "Visual U uppercases the selected character range");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcdef", 1);
        key(executor, editor, "v", 40L);
        key(executor, editor, "l", 41L);
        SoulKeysCommandResult exitVisual = key(executor, editor, "v", 42L).result;
        check(exitVisual == SoulKeysCommandResult.EXECUTED
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL
                        && !editor.snapshot().hasSelection()
                        && editor.cursor() == 2,
                "toggling Visual mode off collapses the selection at the active endpoint");

        key(executor, editor, "g", 43L);
        SoulKeysCommandResult restored = key(executor, editor, "v", 44L).result;
        check(restored == SoulKeysCommandResult.EXECUTED
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && editor.snapshot().selectionStart == 1
                        && editor.snapshot().selectionEnd == 3,
                "gv restores the previous Visual selection and re-enters Visual mode");
        key(executor, editor, "l", 45L);
        check(editor.snapshot().selectionStart == 1
                        && editor.snapshot().selectionEnd == 4,
                "motion after gv extends the restored Visual selection");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcdef", 1);
        key(executor, editor, "v", 50L);
        key(executor, editor, "l", 51L);
        SoulKeysVimEditor.Snapshot beforeExpiry = editor.snapshot();
        key(executor, editor, "g", 52L);
        check(executor.expire(1600L, editor)
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && editor.snapshot().selectionStart == beforeExpiry.selectionStart
                        && editor.snapshot().selectionEnd == beforeExpiry.selectionEnd,
                "an expired g prefix preserves the active Visual selection");
        key(executor, editor, "l", 1601L);
        check(editor.snapshot().selectionEnd == 4,
                "Visual motions continue correctly after a prefix timeout");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one\ntwo\nthree", 1);
        key(executor, editor, "V", 60L);
        key(executor, editor, "j", 61L);
        key(executor, editor, "V", 62L);
        key(executor, editor, "g", 63L);
        restored = key(executor, editor, "v", 64L).result;
        check(restored == SoulKeysCommandResult.EXECUTED
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_LINE
                        && editor.snapshot().selectionStart == 0
                        && editor.snapshot().selectionEnd == 8,
                "gv restores a linewise selection as linewise Visual mode");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcd\nefgh", 1);
        key(executor, editor, "Ctrl-v", 70L);
        key(executor, editor, "j", 71L);
        key(executor, editor, "l", 72L);
        key(executor, editor, "Ctrl-v", 73L);
        key(executor, editor, "g", 74L);
        restored = key(executor, editor, "v", 75L).result;
        check(restored == SoulKeysCommandResult.EXECUTED
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_BLOCK
                        && editor.snapshot().selectionStart == 1
                        && editor.snapshot().selectionEnd == 7,
                "gv restores a blockwise selection as blockwise Visual mode");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("AbC\nNext\nTAIL", 1);
        key(executor, editor, "g", 50L);
        key(executor, editor, "u", 51L);
        key(executor, editor, "u", 52L);
        check("abc\nNext\nTAIL".equals(editor.text())
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "guu lowercases the current logical line");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("AbC\nNext\nTAIL", 1);
        key(executor, editor, "g", 60L);
        key(executor, editor, "U", 61L);
        key(executor, editor, "U", 62L);
        check("ABC\nNext\nTAIL".equals(editor.text()),
                "gUU uppercases the current logical line");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("AbC\nNext\nTAIL", 1);
        key(executor, editor, "g", 70L);
        key(executor, editor, "~", 71L);
        key(executor, editor, "~", 72L);
        check("aBc\nNext\nTAIL".equals(editor.text()),
                "g~~ toggles the case of the current logical line");
    }

    private static void testVisualBlockEditing() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor(
                "abcdef\nghijkl\nmnopqr", 1);
        key(executor, editor, "Ctrl-v", 1L);
        key(executor, editor, "j", 2L);
        key(executor, editor, "l", 3L);
        key(executor, editor, "d", 4L);
        check("adef\ngjkl\nmnopqr".equals(editor.text())
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "blockwise Visual delete removes the same grapheme columns from each selected row");
        check(executor.registers().get(null).kind == SoulKeysVimRegisters.Kind.BLOCKWISE
                        && executor.registers().get(null).width == 2,
                "blockwise Visual delete stores a typed rectangular register");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcd\nxy\nabcdef", 1);
        key(executor, editor, "Ctrl-v", 10L);
        key(executor, editor, "j", 11L);
        key(executor, editor, "I", 12L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                "Visual-block I enters block insertion mode");
        key(executor, editor, "Z", 13L);
        key(executor, editor, "Esc", 14L);
        check("aZbcd\nxZy\nabcdef".equals(editor.text())
                        && executor.undoDepth() == 1,
                "block insertion applies to every selected row as one undo transaction");
        key(executor, editor, "u", 15L);
        check("abcd\nxy\nabcdef".equals(editor.text()),
                "one undo restores the entire multi-row block insertion");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcd\nefgh", 1);
        key(executor, editor, "Ctrl-v", 20L);
        key(executor, editor, "j", 21L);
        key(executor, editor, "c", 22L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT
                        && "acd\negh".equals(editor.text()),
                "Visual-block c deletes all selected rows before entering Insert");
        key(executor, editor, "Q", 23L);
        key(executor, editor, "Esc", 24L);
        check("aQcd\neQgh".equals(editor.text()) && executor.undoDepth() == 1,
                "block change inserts on every row and is one undo transaction");
    }

    private static void testPutAndReplaceMode() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("!", 0);
        executor.registers().yank("abc", SoulKeysVimRegisters.Kind.CHARACTERWISE, null);
        key(executor, editor, "p", 1L);
        check("!abc".equals(editor.text()),
                "p puts the unnamed characterwise register after the cursor");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcdef\nuvwxyz", 1);
        executor.registers().yankBlock("XY\n12", 2, null);
        key(executor, editor, "p", 2L);
        check("abXYcdef\nuv12wxyz".equals(editor.text()),
                "block register put inserts each row at the cursor's grapheme column");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("cat", 0);
        key(executor, editor, "R", 10L);
        key(executor, editor, "X", 11L);
        key(executor, editor, "Y", 12L);
        key(executor, editor, "Esc", 13L);
        check("XYt".equals(editor.text()) && executor.undoDepth() == 1,
                "Replace mode overwrites graphemes until Escape and groups the change");
        key(executor, editor, "u", 14L);
        check("cat".equals(editor.text()),
                "one undo restores a multi-character Replace session");
    }

    private static void testDotRepeat() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("cat", 0);
        key(executor, editor, "i", 1L);
        key(executor, editor, "X", 2L);
        key(executor, editor, "Y", 3L);
        key(executor, editor, "Esc", 4L);
        check("XYcat".equals(editor.text()),
                "an Insert session records its inserted text as a relative change recipe");
        editor.setSelection(2, 2);
        SoulKeysCommandResult insertedRepeat = key(executor, editor, ".", 5L).result;
        check(insertedRepeat == SoulKeysCommandResult.EXECUTED
                        && "XYXYcat".equals(editor.text()),
                "dot repeats an Insert session at the current Normal cursor");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("hello world", 2);
        key(executor, editor, "c", 10L);
        key(executor, editor, "i", 11L);
        key(executor, editor, "w", 12L);
        key(executor, editor, "h", 13L);
        key(executor, editor, "i", 14L);
        key(executor, editor, "Esc", 15L);
        editor.setSelection(4, 4);
        SoulKeysCommandResult changeRepeat = key(executor, editor, ".", 16L).result;
        check(changeRepeat == SoulKeysCommandResult.EXECUTED
                        && "hi hi".equals(editor.text()),
                "dot repeats ciw with the full inserted text, not only its changed suffix");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("cat", 0);
        key(executor, editor, "r", 20L);
        key(executor, editor, "X", 21L);
        editor.setSelection(1, 1);
        SoulKeysCommandResult replaceRepeat = key(executor, editor, ".", 22L).result;
        check(replaceRepeat == SoulKeysCommandResult.EXECUTED
                        && "XXt".equals(editor.text()),
                "dot repeats a grapheme replacement over the same relative range");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("HELLO WORLD", 0);
        key(executor, editor, "g", 30L);
        key(executor, editor, "u", 31L);
        key(executor, editor, "w", 32L);
        check("hello WORLD".equals(editor.text()),
                "guw lowercases the selected word");
        editor.setSelection(6, 6);
        SoulKeysCommandResult caseRepeat = key(executor, editor, ".", 33L).result;
        check(caseRepeat == SoulKeysCommandResult.EXECUTED
                        && "hello world".equals(editor.text()),
                "dot repeats a case operator over the next motion range");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one two three four", 0);
        key(executor, editor, "2", 40L);
        key(executor, editor, "c", 41L);
        key(executor, editor, "w", 42L);
        key(executor, editor, "X", 43L);
        key(executor, editor, "Space", 44L);
        key(executor, editor, "Esc", 45L);
        check("X  three four".equals(editor.text()),
                "2cw preserves the whitespace after the second changed word");
        editor.setSelection(3, 3);
        SoulKeysCommandResult countedChangeRepeat = key(executor, editor, ".", 46L).result;
        check(countedChangeRepeat == SoulKeysCommandResult.EXECUTED
                        && "X  X ".equals(editor.text()),
                "dot preserves the two-word change range without duplicating its Insert payload");
    }

    private static void testSearchAndMarks() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("one\ntwo\ntwo", 0);
        key(executor, editor, "m", 1L);
        key(executor, editor, "a", 2L);
        key(executor, editor, "j", 3L);
        check(executor.marks().get('a') == 0,
                "ma stores a session mark at the current text offset");
        SoulKeysVimCommandExecutor.Dispatch markJump = key(executor, editor, "'", 5L);
        key(executor, editor, "a", 6L);
        check(markJump.result == SoulKeysCommandResult.PENDING
                        || markJump.result == SoulKeysCommandResult.EXECUTED,
                "apostrophe mark prefix is accepted");
        check(editor.cursor() == 0 && executor.marks().previousContext() != null
                        && executor.marks().previousContext() == 4,
                "apostrophe mark jump saves the cursor's previous context");
        key(executor, editor, "'", 7L);
        SoulKeysVimCommandExecutor.Dispatch previousJump = key(executor, editor, "'", 8L);
        check(previousJump.result == SoulKeysCommandResult.EXECUTED
                        && editor.cursor() == 4,
                "double apostrophe jumps to the previous context");
        key(executor, editor, "`", 9L);
        key(executor, editor, "a", 10L);
        check(editor.cursor() == 0, "backtick jumps to the exact mark position");
        key(executor, editor, "`", 11L);
        key(executor, editor, "`", 12L);
        check(editor.cursor() == 4, "double backtick jumps to the previous exact position");

        key(executor, editor, "/", 13L);
        key(executor, editor, "t", 14L);
        key(executor, editor, "w", 15L);
        key(executor, editor, "o", 16L);
        key(executor, editor, "Enter", 17L);
        check(editor.cursor() == 8,
                "forward search starts after the cursor and finds the next occurrence");
        key(executor, editor, "n", 9L);
        check(editor.cursor() == 4,
                "n wraps to the next occurrence after reaching the document end");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("cat scatter cat", 0);
        key(executor, editor, "*", 20L);
        check(editor.cursor() == 12,
                "* searches for the complete small word and skips substring matches");
        key(executor, editor, "n", 21L);
        check(editor.cursor() == 0,
                "n preserves whole-word semantics when repeating a * search");
        key(executor, editor, "N", 22L);
        check(editor.cursor() == 12,
                "N repeats a whole-word search in the opposite direction");
        editor.setSelection(12, 12);
        key(executor, editor, "#", 23L);
        check(editor.cursor() == 0,
                "# searches backward for the complete small word");
        key(executor, editor, "n", 24L);
        check(editor.cursor() == 12,
                "n preserves backward whole-word search direction and wraps");

        key(executor, editor, "a", 10L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                "the search integration leaves Normal mode ready for editing");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("cat scatter cat", 0);
        key(executor, editor, "g", 25L);
        key(executor, editor, "*", 26L);
        check(editor.cursor() == 5,
                "g* searches for a partial word occurrence");
        key(executor, editor, "n", 27L);
        check(editor.cursor() == 12,
                "n retains partial-match state after g*");
        editor.setSelection(12, 12);
        key(executor, editor, "g", 28L);
        key(executor, editor, "#", 29L);
        check(editor.cursor() == 5,
                "g# searches backward for a partial word occurrence");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one foo two foo three foo", 0);
        key(executor, editor, "/", 30L);
        key(executor, editor, "f", 31L);
        key(executor, editor, "o", 32L);
        key(executor, editor, "o", 33L);
        key(executor, editor, "Enter", 34L);
        check(editor.cursor() == 4, "search accepts the first foo match");
        key(executor, editor, "g", 35L);
        key(executor, editor, "n", 36L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && editor.snapshot().selectionLow() == 12
                        && editor.snapshot().selectionHigh() == 15,
                "gn starts Visual mode with the next complete match selected");
        key(executor, editor, "g", 37L);
        key(executor, editor, "n", 38L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && editor.snapshot().selectionLow() == 12
                        && editor.snapshot().selectionHigh() == 25,
                "gn in Visual mode extends through the end of the following match");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one foo two foo three foo", 0);
        key(executor, editor, "/", 40L);
        key(executor, editor, "f", 41L);
        key(executor, editor, "o", 42L);
        key(executor, editor, "o", 43L);
        key(executor, editor, "Enter", 44L);
        editor.setSelection(22, 22);
        key(executor, editor, "g", 45L);
        key(executor, editor, "N", 46L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && editor.snapshot().selectionLow() == 12
                        && editor.snapshot().selectionHigh() == 15,
                "gN selects the previous match regardless of the original search direction");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("one foo two foo three foo", 0);
        key(executor, editor, "/", 50L);
        key(executor, editor, "f", 51L);
        key(executor, editor, "o", 52L);
        key(executor, editor, "o", 53L);
        key(executor, editor, "Enter", 54L);
        key(executor, editor, "d", 55L);
        key(executor, editor, "g", 56L);
        SoulKeysCommandResult deleteNextMatch = key(executor, editor, "n", 57L).result;
        check(deleteNextMatch == SoulKeysCommandResult.EXECUTED
                        && "one foo two  three foo".equals(editor.text())
                        && "foo".equals(executor.registers().get(null).text),
                "dgn deletes only the next complete search match");

    }

    private static void testFindRepeatAcrossModes() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("aXbXc", 0);
        key(executor, editor, "f", 1L);
        key(executor, editor, "X", 2L);
        check(editor.cursor() == 1, "fX establishes the last character-find recipe");
        key(executor, editor, "d", 3L);
        SoulKeysVimCommandExecutor.Dispatch deleted = key(executor, editor, ";", 4L);
        check(deleted.result == SoulKeysCommandResult.EXECUTED
                        && "ac".equals(editor.text()),
                "d; repeats the last forward find as an operator motion");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("aXbXc", 0);
        key(executor, editor, "f", 10L);
        key(executor, editor, "X", 11L);
        editor.setSelection(4, 4);
        key(executor, editor, "d", 12L);
        SoulKeysCommandResult reverseDelete = key(executor, editor, ",", 13L).result;
        check(reverseDelete == SoulKeysCommandResult.EXECUTED
                        && "aXbc".equals(editor.text()),
                "d, applies Vim's exclusive backward-F range");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("aXbXc", 0);
        key(executor, editor, "f", 20L);
        key(executor, editor, "X", 21L);
        key(executor, editor, "v", 22L);
        SoulKeysCommandResult visualRepeat = key(executor, editor, ";", 23L).result;
        SoulKeysVimEditor.Snapshot selected = editor.snapshot();
        check(visualRepeat == SoulKeysCommandResult.EXECUTED
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                        && selected.hasSelection()
                        && selected.selectionLow() == 1
                        && selected.selectionHigh() == 4,
                "Visual ; repeats the last find and extends the active selection");
    }

    private static void testBackwardFindOperators() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("abXcdXef", 7);
        key(executor, editor, "d", 1L);
        key(executor, editor, "F", 2L);
        SoulKeysCommandResult backwardFind = key(executor, editor, "X", 3L).result;
        check(backwardFind == SoulKeysCommandResult.EXECUTED
                        && "abXcdf".equals(editor.text()),
                "dFX deletes through the found character but excludes the far cursor endpoint");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abXcdXef", 7);
        key(executor, editor, "d", 10L);
        key(executor, editor, "T", 11L);
        SoulKeysCommandResult backwardTill = key(executor, editor, "X", 12L).result;
        check(backwardTill == SoulKeysCommandResult.EXECUTED
                        && "abXcdXf".equals(editor.text()),
                "dTX deletes the till landing character but excludes the far cursor endpoint");
    }

    private static void testUnmatchedBlockMotionOperators() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("foo(bar)baz", 4);
        key(executor, editor, "d", 1L);
        key(executor, editor, "]", 2L);
        SoulKeysCommandResult forward = key(executor, editor, ")", 3L).result;
        check(forward == SoulKeysCommandResult.EXECUTED && "foo()baz".equals(editor.text()),
                "d]) deletes up to but not including the next unmatched closing parenthesis");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("foo(bar)baz", 4);
        key(executor, editor, "d", 4L);
        key(executor, editor, "[", 5L);
        SoulKeysCommandResult backward = key(executor, editor, "(", 6L).result;
        check(backward == SoulKeysCommandResult.EXECUTED && "foobar)baz".equals(editor.text()),
                "d[( includes the unmatched opening parenthesis at the backward endpoint");
    }

    private static void testSemanticMotionProvider() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("first\nmethod();\nlast", 0);
        key(executor, editor, "]", 1L);
        SoulKeysCommandResult unavailable = key(executor, editor, "m", 2L).result;
        check(unavailable == SoulKeysCommandResult.UNSUPPORTED
                        && editor.cursor() == 0 && editor.text().startsWith("first"),
                "]m remains safely unsupported when the editor has no structural provider");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("first\nmethod();\nlast", 0);
        editor.setSemanticMotion("]m",
                SoulKeysVimMotion.supportedMove(6, -1, false, false));
        key(executor, editor, "]", 3L);
        SoulKeysCommandResult resolved = key(executor, editor, "m", 4L).result;
        check(resolved == SoulKeysCommandResult.EXECUTED && editor.cursor() == 6,
                "]m accepts a validated method boundary supplied by the editor");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("first\\nmethod();", 0);
        editor.setSemanticMotion("]m", SoulKeysVimMotion.notFoundMove(0, -1));
        key(executor, editor, "]", 41L);
        check(key(executor, editor, "m", 42L).result == SoulKeysCommandResult.NO_OP
                        && editor.cursor() == 0 && "first\\nmethod();".equals(editor.text()),
                "a supported semantic search with no method is a no-op, not unsupported");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("first\\nmethod();", 0);
        editor.setSemanticMotion("]m",
                SoulKeysVimMotion.supportedMove(6, -1, false, false));
        key(executor, editor, "v", 43L);
        key(executor, editor, "]", 44L);
        SoulKeysCommandResult visual = key(executor, editor, "m", 45L).result;
        check(visual == SoulKeysCommandResult.EXECUTED
                        && editor.snapshot().selectionStart == 0
                        && editor.snapshot().selectionEnd == 7,
                "a semantic motion extends a Visual selection using the same resolved destination");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("first\nmethod();", 0);
        editor.setSemanticMotion("]m",
                SoulKeysVimMotion.supportedMove(6, -1, false, false));
        key(executor, editor, "d", 5L);
        key(executor, editor, "]", 6L);
        SoulKeysCommandResult deleted = key(executor, editor, "m", 7L).result;
        check(deleted == SoulKeysCommandResult.EXECUTED && "method();".equals(editor.text()),
                "d]m uses the editor-provided target through the shared operator range resolver");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("first\nmethod();", 0);
        editor.setSemanticMotion("]m",
                SoulKeysVimMotion.supportedMove(editor.text().length() + 1, -1, false, false));
        key(executor, editor, "]", 8L);
        SoulKeysCommandResult malformed = key(executor, editor, "m", 9L).result;
        check(malformed == SoulKeysCommandResult.UNSUPPORTED
                        && "first\nmethod();".equals(editor.text()),
                "the executor rejects semantic providers returning out-of-document offsets");
    }

    private static void testZeroMotionOperator() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("abc def", 4);
        key(executor, editor, "d", 1L);
        SoulKeysCommandResult deleted = key(executor, editor, "0", 2L).result;
        check(deleted == SoulKeysCommandResult.EXECUTED
                        && "def".equals(editor.text())
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.NORMAL,
                "d0 deletes to the line start and leaves Operator-pending mode");
    }

    private static void testViewportBackedMotions() {
        SoulKeysVimCommandExecutor executor=new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor=new SoulKeysVimFakeEditor("abcdef",1);
        editor.setViewport(viewportFor(editor.snapshot()));
        key(executor,editor,"g",1L);
        SoulKeysCommandResult moved=key(executor,editor,"j",2L).result;
        check(moved==SoulKeysCommandResult.EXECUTED&&editor.cursor()==4,
                "gj uses host visual-row offsets and preserves screen X");

        executor.reset();
        editor=new SoulKeysVimFakeEditor("abcdef",1);
        editor.setViewport(viewportFor(editor.snapshot()));
        key(executor,editor,"d",3L);
        key(executor,editor,"g",4L);
        SoulKeysCommandResult deleted=key(executor,editor,"j",5L).result;
        check(deleted==SoulKeysCommandResult.EXECUTED&&"aef".equals(editor.text())
                        &&"bcd".equals(executor.registers().get(null).text),
                "dgj reuses its validated viewport result for operator range calculation");

        executor.reset();
        editor=new SoulKeysVimFakeEditor("abcdef",1);
        key(executor,editor,"g",6L);
        check(key(executor,editor,"j",7L).result==SoulKeysCommandResult.UNSUPPORTED
                        &&editor.cursor()==1,
                "visual-row motions remain unsupported without an opted-in editor bridge");

        executor.reset();
        editor=new SoulKeysVimFakeEditor("abcdef",1);
        editor.setViewport(viewportFor(editor.snapshot()));
        key(executor,editor,"Ctrl-v",8L);
        key(executor,editor,"g",9L);
        check(key(executor,editor,"j",10L).result==SoulKeysCommandResult.UNSUPPORTED
                        &&executor.engine().mode()==SoulKeysVimEngine.Mode.VISUAL_BLOCK,
                "visual-row motions do not corrupt logical-line block selection state");
    }

    private static SoulKeysVimViewport viewportFor(SoulKeysVimEditor.Snapshot s) {
        ArrayList<SoulKeysVimViewport.VisualRow> rows=new ArrayList<SoulKeysVimViewport.VisualRow>();
        rows.add(viewportRow(0,3,0,20));
        rows.add(viewportRow(3,6,20,40));
        return new SoulKeysVimViewport(1L,s.text.length(),s.selectionStart,s.selectionEnd,
                SoulKeysVimViewport.fingerprint(s.text),0,40,0,40,0,0,1,rows);
    }

    private static SoulKeysVimViewport.VisualRow viewportRow(int start,int end,
            float top,float bottom) {
        ArrayList<SoulKeysVimViewport.CaretStop> stops=new ArrayList<SoulKeysVimViewport.CaretStop>();
        for(int i=0;i<=end-start;i++) {
            stops.add(new SoulKeysVimViewport.CaretStop(start+i,10+i*10));
        }
        return new SoulKeysVimViewport.VisualRow(start,end,top,bottom,bottom-3,stops);
    }

    private static void testViewportDotRepeat() {
        SoulKeysVimCommandExecutor executor=new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor=new SoulKeysVimFakeEditor("abcdefghi",1);
        editor.setViewport(viewportForThreeRows(editor.snapshot()));
        key(executor,editor,"d",1L);
        key(executor,editor,"g",2L);
        SoulKeysCommandResult deleted=key(executor,editor,"j",3L).result;
        check(deleted==SoulKeysCommandResult.EXECUTED&&"aefghi".equals(editor.text()),
                "dgj records a viewport-aware change recipe");

        SoulKeysVimEditor.Snapshot after=editor.snapshot();
        editor.setViewport(viewportForRepeatedRows(after));
        SoulKeysCommandResult repeated=key(executor,editor,".",4L).result;
        check(repeated==SoulKeysCommandResult.EXECUTED&&"aghi".equals(editor.text()),
                "dot-repeat resolves the original visual-row motion through the current bridge");
    }

    private static SoulKeysVimViewport viewportForThreeRows(SoulKeysVimEditor.Snapshot s) {
        ArrayList<SoulKeysVimViewport.VisualRow> rows=new ArrayList<SoulKeysVimViewport.VisualRow>();
        rows.add(viewportRow(0,3,0,20));
        rows.add(viewportRow(3,6,20,40));
        rows.add(viewportRow(6,9,40,60));
        return new SoulKeysVimViewport(1L,s.text.length(),s.selectionStart,s.selectionEnd,
                SoulKeysVimViewport.fingerprint(s.text),0,40,0,60,0,0,2,rows);
    }

    private static SoulKeysVimViewport viewportForRepeatedRows(SoulKeysVimEditor.Snapshot s) {
        ArrayList<SoulKeysVimViewport.VisualRow> rows=new ArrayList<SoulKeysVimViewport.VisualRow>();
        rows.add(viewportRow(0,2,0,20));
        rows.add(viewportRow(2,4,20,40));
        rows.add(viewportRow(4,6,40,60));
        return new SoulKeysVimViewport(2L,s.text.length(),s.selectionStart,s.selectionEnd,
                SoulKeysVimViewport.fingerprint(s.text),0,40,0,60,0,0,2,rows);
    }

    private static void testPreferredColumnResetsAfterSearch() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor =
                new SoulKeysVimFakeEditor("abcd\nx\nazzz\nabcd", 3);
        key(executor, editor, "j", 1L);
        check(editor.cursor() == 5,
                "j clamps on a short line while retaining its preferred display column");
        key(executor, editor, "/", 2L);
        key(executor, editor, "z", 3L);
        key(executor, editor, "Enter", 4L);
        check(editor.cursor() == 8,
                "search can move the cursor independently of the previous vertical motion");
        key(executor, editor, "j", 5L);
        check(editor.cursor() == 13,
                "j derives a fresh preferred column after a search jump");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("abcd\nx\nabcdef\nabcdef", 3);
        key(executor, editor, "j", 10L);
        key(executor, editor, "j", 11L);
        check(editor.cursor() == 10,
                "successive j motions preserve the preferred column across a short line");
        editor.setSelection(8, 8);
        key(executor, editor, "j", 12L);
        check(editor.cursor() == 15,
                "an external cursor reposition invalidates the previous preferred column");
    }

    private static void testExternalEditInvalidatesUndo() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("abc", 0);
        key(executor, editor, "x", 1L);
        check("bc".equals(editor.text()) && executor.undoDepth() == 1,
                "a successful deletion is journaled");
        editor.replace(0, 0, "external ");
        SoulKeysVimCommandExecutor.Dispatch result = key(executor, editor, "u", 2L);
        check(result.result == SoulKeysCommandResult.UNSUPPORTED
                        && "external bc".equals(editor.text())
                        && executor.undoDepth() == 0,
                "undo refuses to overwrite text changed externally after the Vim transaction");
    }

    private static void testPrivacyAndReadOnlyBoundaries() {
        SoulKeysVimCommandExecutor executor = new SoulKeysVimCommandExecutor();
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor("secret", 0);
        editor.setSafe(false);
        int snapshots = editor.snapshotCalls;
        SoulKeysVimCommandExecutor.Dispatch result = key(executor, editor, "w", 1L);
        check(result.result == SoulKeysCommandResult.UNSUPPORTED
                        && editor.snapshotCalls == snapshots,
                "Normal commands fail closed without reading an unsafe editor snapshot");

        result = key(executor, editor, "i", 2L);
        check(executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                "Insert mode can be entered without reading sensitive text");
        result = key(executor, editor, "X", 3L);
        check("Xsecret".equals(editor.text()),
                "sensitive-field Insert input is forwarded without reading document contents");
        key(executor, editor, "Esc", 4L);

        executor.reset();
        editor = new SoulKeysVimFakeEditor("\u00A0  value", 0);
        key(executor, editor, "I", 20L);
        check(editor.cursor() == 3
                        && executor.engine().mode() == SoulKeysVimEngine.Mode.INSERT,
                "I skips Unicode whitespace and enters Insert at the first non-blank grapheme");

        executor.reset();
        editor = new SoulKeysVimFakeEditor("locked", 0);
        editor.setWritable(false);
        result = key(executor, editor, "x", 10L);
        check(result.result == SoulKeysCommandResult.FAILED
                        && "locked".equals(editor.text()),
                "a host edit rejection is never reported as a successful Vim delete");
    }
}
