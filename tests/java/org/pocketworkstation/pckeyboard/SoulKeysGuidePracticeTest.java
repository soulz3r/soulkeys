package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysGuidePracticeTest {
    private static void testGuidePracticeValidation() {
        SoulKeysGuidePractice.Scenario movement = SoulKeysGuidePractice.forCommand(
                "backward-char", true,
                "The quick▏ brown fox", "The quic▏k brown fox");
        check(movement != null && movement.isCheckable()
                        && movement.checkType == SoulKeysGuidePractice.CheckType.CURSOR_MOVE,
                "cursor-only lessons must use an explicit cursor verification policy");
        SoulKeysGuidePractice.Trace noCommand = new SoulKeysGuidePractice.Trace();
        noCommand.recordTextMutation();
        SoulKeysGuidePractice.CheckResult result = SoulKeysGuidePractice.check(
                movement, movement.after.text,
                movement.after.selectionStart, movement.after.selectionEnd, noCommand);
        check(result.status == SoulKeysGuidePractice.CheckStatus.ACTION_NOT_RECEIVED,
                "moving a cursor by touching the field must not pass a navigation lesson");

        SoulKeysGuidePractice.Trace touchedTrace = new SoulKeysGuidePractice.Trace();
        touchedTrace.recordExternalSelectionChange();
        touchedTrace.recordCommand("backward-char");
        touchedTrace.recordSelection();
        result = SoulKeysGuidePractice.check(movement, movement.after.text,
                movement.after.selectionStart, movement.after.selectionEnd, touchedTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.ACTION_NOT_RECEIVED,
                "touch repositioning must invalidate the practice attempt even after a keyboard action");

        SoulKeysGuidePractice.Trace movementTrace = new SoulKeysGuidePractice.Trace();
        movementTrace.recordCommand("backward-char");
        movementTrace.recordSelection();
        result = SoulKeysGuidePractice.check(movement, movement.after.text,
                movement.after.selectionStart + 1, movement.after.selectionEnd + 1,
                movementTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.CURSOR_MISMATCH,
                "navigation must reject a cursor at the wrong offset");
        SoulKeysGuidePractice.Trace wrongCommand = new SoulKeysGuidePractice.Trace();
        wrongCommand.recordCommand("forward-char");
        wrongCommand.recordSelection();
        result = SoulKeysGuidePractice.check(movement, movement.after.text,
                movement.after.selectionStart, movement.after.selectionEnd, wrongCommand);
        check(result.status == SoulKeysGuidePractice.CheckStatus.COMMAND_MISMATCH,
                "a different command must not satisfy the lesson even when the cursor lands correctly");
        result = SoulKeysGuidePractice.check(movement, movement.after.text,
                movement.after.selectionStart, movement.after.selectionEnd, movementTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.PASSED,
                "navigation passes only after an editor selection operation reaches the exact cursor");

        SoulKeysGuidePractice.Scenario multiline = SoulKeysGuidePractice.forCommand(
                "next-line", true,
                "first l▏ine\nother line\nthird line",
                "first line\nother l▏ine\nthird line");
        check(multiline.before.text.equals("first line\nother line\nthird line")
                        && multiline.after.text.equals(multiline.before.text)
                        && multiline.after.point() > multiline.before.point(),
                "multiline navigation samples must preserve the full document and target cursor");

        SoulKeysGuidePractice.Scenario selection = SoulKeysGuidePractice.forCommand(
                "exchange-point-and-mark", true,
                "The [quick brown]▏ fox", "The ▏[quick brown] fox");
        check(selection.checkType == SoulKeysGuidePractice.CheckType.SELECTION
                        && selection.before.selectionStart == 4
                        && selection.before.selectionEnd == 15
                        && selection.after.selectionStart == 15
                        && selection.after.selectionEnd == 4,
                "region practice must preserve the active end of a reversed selection");
        SoulKeysGuidePractice.Trace selectionTrace = new SoulKeysGuidePractice.Trace();
        selectionTrace.recordCommand("prefix:C-x");
        selectionTrace.recordCommand("exchange-point-and-mark");
        selectionTrace.recordSelection();
        result = SoulKeysGuidePractice.check(selection, selection.after.text,
                selection.after.selectionStart, selection.after.selectionEnd, selectionTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.PASSED,
                "region exercises must verify the exact selected range and active end");

        SoulKeysGuidePractice.Scenario edit = SoulKeysGuidePractice.forCommand(
                "delete-char", true,
                "The quick ▏brown fox", "The quick ▏rown fox");
        SoulKeysGuidePractice.Trace typedExpected = new SoulKeysGuidePractice.Trace();
        typedExpected.recordTextMutation();
        result = SoulKeysGuidePractice.check(edit, edit.after.text,
                edit.after.selectionStart, edit.after.selectionEnd, typedExpected);
        check(result.status == SoulKeysGuidePractice.CheckStatus.ACTION_NOT_RECEIVED,
                "typing or pasting the expected text without the editing command must not pass");

        SoulKeysGuidePractice.Trace editTrace = new SoulKeysGuidePractice.Trace();
        editTrace.recordCommand("delete-char");
        editTrace.recordTextMutation();
        result = SoulKeysGuidePractice.check(edit, edit.after.text,
                edit.after.selectionStart, edit.after.selectionEnd, editTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.PASSED,
                "text-edit exercises must verify both resulting text and cursor");

        SoulKeysGuidePractice.Scenario copy = SoulKeysGuidePractice.forCommand(
                "copy-region", true, "", "");
        check(copy.isCheckable()
                        && copy.before.hasSelection()
                        && copy.after.text.equals("The COPYME71B foxCOPYME71B"),
                "copy-region must be checked through an observable copy-and-yank workflow");
        SoulKeysGuidePractice.Trace copyTrace = new SoulKeysGuidePractice.Trace();
        copyTrace.recordCommand("copy-region");
        copyTrace.recordCommand("end-of-line");
        copyTrace.recordCommand("yank");
        copyTrace.recordTextMutation();
        copyTrace.recordSelection();
        result = SoulKeysGuidePractice.check(copy, copy.after.text,
                copy.after.selectionStart, copy.after.selectionEnd, copyTrace);
        check(result.status == SoulKeysGuidePractice.CheckStatus.PASSED,
                "copy-region workflow must verify that copied text was actually yanked");

        SoulKeysGuidePractice.Scenario readlineMark = SoulKeysGuidePractice.forCommand(
                "set-mark", false, "C-@", "", "");
        check(readlineMark.instructions.contains("C-@")
                        && java.util.Arrays.equals(readlineMark.expectedCommands,
                                new String[] {"set-mark", "forward-word", "copy-region",
                                        "end-of-line", "yank"}),
                "Readline mark practice must teach its actual binding and full command workflow");

        SoulKeysGuidePractice.Scenario emacsMark = SoulKeysGuidePractice.forCommand(
                "set-mark", true, "C-Space", "", "");
        check(emacsMark.instructions.contains("C-Space"),
                "Emacs mark practice must teach C-Space instead of the Readline alias");

        SoulKeysGuidePractice.Scenario digitArgument = SoulKeysGuidePractice.forCommand(
                "digit-argument", true, "", "");
        check(digitArgument.instructions.contains("M-4")
                        && digitArgument.after.point() == 4
                        && java.util.Arrays.equals(digitArgument.expectedCommands,
                                new String[] {"digit-argument", "forward-char"}),
                "the numeric argument lesson must display M-4 and verify a four-character move");

        SoulKeysGuidePractice.Scenario gotoLine = SoulKeysGuidePractice.forCommand(
                "goto-line", true, "", "");
        check(java.util.Arrays.equals(gotoLine.expectedCommands,
                        new String[] {"prefix:M-g", "goto-line"}),
                "multi-key lessons must verify their prefix stroke as well as the command");
        SoulKeysGuidePractice.Trace wrongPrefix = new SoulKeysGuidePractice.Trace();
        wrongPrefix.recordCommand("prefix:C-x");
        wrongPrefix.recordCommand("goto-line");
        result = SoulKeysGuidePractice.check(gotoLine, gotoLine.after.text,
                gotoLine.after.selectionStart, gotoLine.after.selectionEnd, wrongPrefix);
        check(result.status == SoulKeysGuidePractice.CheckStatus.COMMAND_MISMATCH,
                "a multi-key lesson must reject a different prefix even when the final command matches");

        SoulKeysGuidePractice.Scenario cancelPrefix = SoulKeysGuidePractice.forCommand(
                "keyboard-quit", true, "", "");
        check(java.util.Arrays.equals(cancelPrefix.expectedCommands,
                        new String[] {"prefix:C-x", "keyboard-quit"}),
                "keyboard quit practice must prove that C-x was pending before C-g cancelled it");

        SoulKeysGuidePractice.Scenario internalState = SoulKeysGuidePractice.forCommand(
                "quoted-insert", true, "TEXT: hello▏", "TEXT: hellox▏");
        check(internalState != null && !internalState.isCheckable(),
                "commands without an observable distinct field result must not get a fake pass");
    }

    private static void testTraceSnapshot() {
        SoulKeysGuidePractice.Trace original = new SoulKeysGuidePractice.Trace();
        original.recordCommand("prefix:C-x");
        original.recordCommand("kill-region");
        original.recordSelection();
        original.recordTextMutation();
        original.recordExternalSelectionChange();
        String snapshot = original.snapshot();

        SoulKeysGuidePractice.Trace restored = new SoulKeysGuidePractice.Trace();
        restored.restore(snapshot);
        check(restored.commands().equals(original.commands())
                        && restored.hasSelectionAction()
                        && restored.hasTextAction()
                        && restored.hasExternalSelectionChange(),
                "saved practice attempts must restore the exact command trace and operation state");

        restored.restore("invalid|malformed");
        check(restored.commands().isEmpty() && !restored.hasAnyAction()
                        && !restored.hasExternalSelectionChange(),
                "malformed saved practice traces must reset safely instead of granting a pass");
    }

    static void run() {
        testGuidePracticeValidation();
        testTraceSnapshot();
    }
}
