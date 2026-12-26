package org.pocketworkstation.pckeyboard;

import java.util.Map;

public final class SoulKeysFoundationTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static String repeat(char value, int count) {
        StringBuilder result = new StringBuilder(count);
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }


    private static final class AppliedEdit {
        final String text;
        final int cursor;

        AppliedEdit(String text, int cursor) {
            this.text = text;
            this.cursor = cursor;
        }
    }

    private static AppliedEdit applyEdit(String text, int cursor, SoulKeysReadline.Edit edit) {
        check(edit != null, "an expected edit plan must exist");
        check(cursor >= edit.deleteBefore
                        && cursor + edit.deleteAfter <= text.length(),
                "edit plan must stay inside the editor buffer");
        int start = cursor - edit.deleteBefore;
        int end = cursor + edit.deleteAfter;
        String result = text.substring(0, start) + edit.replacement + text.substring(end);
        return new AppliedEdit(result, start + edit.replacement.length());
    }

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

    private static void testEditorModeDefaults() {
        check(SoulKeysModes.EditorEngine.defaultEngine()
                        == SoulKeysModes.EditorEngine.READLINE,
                "Readline must be the default editing engine");
        check(SoulKeysModes.EditorEngine.fromStorage("readline")
                        == SoulKeysModes.EditorEngine.READLINE,
                "saved Readline mode must remain Readline");
        check(SoulKeysModes.EditorEngine.fromStorage("default")
                        == SoulKeysModes.EditorEngine.STANDARD,
                "an explicitly saved legacy Standard choice must remain Standard");
        check(SoulKeysModes.EditorEngine.fromStorage("emacs")
                        == SoulKeysModes.EditorEngine.EMACS,
                "saved Emacs mode must remain Emacs");
        check(SoulKeysProfile.fromMap(new java.util.HashMap<String, String>())
                        .getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                "a profile without an editor mode must inherit the Readline default");
    }

    private static void testCharacterPanelCatalog() {
        check(SoulKeysCharacterPanel.size() >= 32,
                "the Standard character picker must contain a useful range of characters");
        String[] labels = SoulKeysCharacterPanel.labels();
        check(labels.length == SoulKeysCharacterPanel.size(),
                "every character choice must have a matching readable label");
        java.util.HashSet<String> unique = new java.util.HashSet<String>();
        for (int i = 0; i < labels.length; i++) {
            String character = SoulKeysCharacterPanel.characterAt(i);
            check(labels[i] != null && !labels[i].trim().isEmpty(),
                    "every character choice must have a visible label");
            check(character != null && !character.isEmpty()
                            && character.codePointCount(0, character.length()) == 1,
                    "every picker item must insert exactly one Unicode code point");
            check(unique.add(character),
                    "the character picker must not contain duplicate entries");
        }
        check("Ω".equals(SoulKeysCharacterPanel.characterAt(24))
                        && "₹".equals(SoulKeysCharacterPanel.characterAt(37)),
                "the character picker must include Greek and currency symbols");
        check("".equals(SoulKeysCharacterPanel.characterAt(-1))
                        && "".equals(SoulKeysCharacterPanel.characterAt(labels.length)),
                "invalid character-picker indices must be safe no-ops");
        String[] copy = SoulKeysCharacterPanel.labels();
        copy[0] = "corrupted";
        check("©  Copyright".equals(SoulKeysCharacterPanel.labels()[0]),
                "callers must not be able to mutate the shared character labels");
        check(SoulKeysModes.KEYCODE_CHARACTER_PANEL == -29002,
                "character-picker keycode must be stable and distinct from the mode line");
    }

    private static void testKeyboardLayoutSeparation() {
        check(SoulKeysModes.KeyboardLayout.fromStorage("standard")
                        == SoulKeysModes.KeyboardLayout.STANDARD,
                "Standard QWERTY layout preference must resolve independently");
        check(SoulKeysModes.KeyboardLayout.fromStorage("terminal")
                        == SoulKeysModes.KeyboardLayout.TERMINAL,
                "Terminal layout preference must remain independently selectable");
        check(SoulKeysModes.KeyboardLayout.fromStorage(null)
                        == SoulKeysModes.KeyboardLayout.TERMINAL,
                "Existing installs without a saved layout must retain the Terminal layout");
        check(SoulKeysModes.EditorEngine.defaultEngine()
                        == SoulKeysModes.EditorEngine.READLINE,
                "Changing the keyboard layout must not change the default editing engine");
        check(SoulKeysModes.EditorEngine.fromStorage("emacs")
                        == SoulKeysModes.EditorEngine.EMACS,
                "An explicit Emacs editing engine must remain an independent setting");
    }

    private static void testEditorOperations() {
        String value = "one two three";
        int cursor = 7;
        AppliedEdit result = applyEdit(value, cursor,
                SoulKeysReadline.deleteWhitespaceWordsBefore(
                        value.substring(0, cursor), 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Readline C-w removes the previous whitespace-delimited token at the cursor");

        result = applyEdit("one two", 7,
                SoulKeysReadline.deleteWhitespaceWordsBefore("one two", 1, 2048));
        check("one ".equals(result.text) && result.cursor == 4,
                "Readline C-w preserves the whitespace boundary before the deleted word");
        result = applyEdit("one two", 4,
                SoulKeysReadline.deleteWhitespaceWordsBefore("one ", 1, 2048));
        check("two".equals(result.text) && result.cursor == 0,
                "Readline C-w also removes trailing whitespace when the cursor is after it");

        result = applyEdit("one two three", 7,
                SoulKeysReadline.deleteWordsBefore("one two", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Emacs backward-kill-word removes the previous word without consuming the following separator");
        result = applyEdit("one two three", 4,
                SoulKeysReadline.deleteWordsAfter("two three", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Emacs kill-word removes the next word while leaving both surrounding separators intact");

        result = applyEdit("one two three", 4,
                SoulKeysReadline.deleteWhitespaceWordsAfter("two three", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "negative Readline word-rubout arguments remove the next whitespace-delimited token");

        result = applyEdit("alpha\nbeta", 10,
                SoulKeysReadline.killToLineStart("alpha\nbeta", 2048));
        check("alpha\n".equals(result.text) && result.cursor == 6,
                "Readline C-u removes to the current line start without deleting its newline");

        result = applyEdit("alpha\nbeta", 6,
                SoulKeysReadline.killLineAfter("beta", 1, 2048));
        check("alpha\n".equals(result.text) && result.cursor == 6,
                "C-k at the end of a line deletes the line content only");
        result = applyEdit("alpha\nbeta", 5,
                SoulKeysReadline.killLineAfter("\nbeta", 1, 2048));
        check("alphabeta".equals(result.text) && result.cursor == 5,
                "C-k at the start of a line removes the line terminator");

        result = applyEdit("a😀b", 3,
                SoulKeysReadline.deleteCodePointsBefore("a😀", 1));
        check("ab".equals(result.text) && result.cursor == 1,
                "backward deletion removes a supplementary Unicode code point atomically");
        result = applyEdit("a😀b", 1,
                SoulKeysReadline.deleteCodePointsAfter("😀b", 1));
        check("ab".equals(result.text) && result.cursor == 1,
                "forward deletion removes a supplementary Unicode code point atomically");

        result = applyEdit("first line\n    second line", 18,
                SoulKeysReadline.deleteIndentation(
                        "first line\n    sec", "ond line", 2048));
        check("first line second line".equals(result.text) && result.cursor == 14,
                "Emacs delete-indentation joins lines while preserving text before point");
        result = applyEdit("first line\r\n    second", 22,
                SoulKeysReadline.deleteIndentation(
                        "first line\r\n    second", "", 2048));
        check("first line second".equals(result.text) && result.cursor == 17,
                "Emacs delete-indentation handles CRLF without leaving a carriage return");

        String paragraphText = "Intro\n\nFirst paragraph.\nMore text.\n\nFooter";
        SoulKeysReadline.Region paragraph = SoulKeysReadline.paragraphRegion(
                paragraphText, paragraphText.indexOf("paragraph") + 4);
        check(paragraph != null
                        && paragraphText.substring(paragraph.start, paragraph.end)
                                .equals("First paragraph.\nMore text."),
                "mark-paragraph resolves the entire containing paragraph, not only the suffix after point");

        check(SoulKeysReadline.beginningOfSentence("First sentence.") == 0,
                "beginning-of-sentence at a sentence end moves back to that sentence start");
        check(SoulKeysReadline.beginningOfSentence("First sentence. ") == 16,
                "beginning-of-sentence after sentence-ending whitespace starts at the next sentence position");
        String sentenceBefore = "😀 First sentence.  Second sentence.";
        int sentenceStart = SoulKeysReadline.beginningOfSentence(sentenceBefore);
        check(sentenceBefore.substring(sentenceStart).startsWith("Second sentence."),
                "beginning-of-sentence locates the next sentence after an earlier supplementary code point");
        check(sentenceBefore.codePointCount(sentenceStart, sentenceBefore.length())
                        == 16,
                "sentence-start cursor movement counts Unicode code points rather than UTF-16 units");

        String sentenceAfter = "😀 Second sentence! trailing";
        int sentenceEnd = SoulKeysReadline.endOfSentence(sentenceAfter);
        check(sentenceEnd >= 0
                        && sentenceAfter.substring(0, sentenceEnd).equals("😀 Second sentence!"),
                "end-of-sentence stops immediately after punctuation and preserves following whitespace");
        check(sentenceAfter.codePointCount(0, sentenceEnd) == 18,
                "sentence-end cursor movement counts Unicode code points rather than UTF-16 units");

        String truncated = repeat('x', 2048);
        check(SoulKeysReadline.deleteWordsBefore(truncated, 1, 2048) == null
                        && SoulKeysReadline.deleteWhitespaceWordsBefore(truncated, 1, 2048) == null,
                "word deletion must not edit a potentially truncated word window");
    }

    private static SoulKeysEmacsEngine.Dispatch dispatchShortcut(
            SoulKeysEmacsEngine engine, Map<String, String> bindings,
            String shortcut, long now) {
        String[] chords = shortcut.split(" ");
        SoulKeysEmacsEngine.Dispatch result = null;
        for (int i = 0; i < chords.length; i++) {
            String key = chords[i];
            boolean control = false;
            boolean meta = false;
            boolean parsing = true;
            while (parsing) {
                if (key.startsWith("C-")) {
                    control = true;
                    key = key.substring(2);
                } else if (key.startsWith("M-")) {
                    meta = true;
                    key = key.substring(2);
                } else {
                    parsing = false;
                }
            }
            result = engine.dispatch(
                    bindings, null, control, meta, key, now + (i * 10L));
        }
        return result;
    }

    private static void assertAllBindingsDispatch(
            Map<String, String> bindings, String profile) {
        for (Map.Entry<String, String> binding : bindings.entrySet()) {
            SoulKeysEmacsEngine engine = new SoulKeysEmacsEngine();
            SoulKeysEmacsEngine.Dispatch result = dispatchShortcut(
                    engine, bindings, binding.getKey(), 1000L);
            check(result != null
                            && result.status == SoulKeysEmacsEngine.Status.COMMAND
                            && binding.getValue().equals(result.command),
                    profile + " binding must resolve through the active dispatcher: "
                            + binding.getKey());
        }
    }

    private static void testEmacsEngine() {
        SoulKeysEmacsEngine engine = new SoulKeysEmacsEngine();
        Map<String, String> defaults = SoulKeysKeymap.defaultBindings();

        SoulKeysEmacsEngine.Dispatch readlineCw = engine.dispatch(
                SoulKeysReadlineKeymap.defaultBindings(), null,
                true, false, "w", 75L);
        check(readlineCw.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "unix-word-rubout".equals(readlineCw.command),
                "Readline C-w must resolve to whitespace-delimited word deletion");
        SoulKeysEmacsEngine.Dispatch emacsCw = engine.dispatch(
                defaults, null, true, false, "w", 76L);
        check(emacsCw.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "kill-region".equals(emacsCw.command),
                "Emacs C-w must remain region killing");

        check(SoulKeysReadlineGuide.isComplete(),
                "every built-in Readline command must have a learning explanation");
        check(SoulKeysReadlineGuide.commands(
                        SoulKeysReadlineKeymap.defaultBindings()).size()
                        == SoulKeysReadlineKeymap.defaultBindings().size(),
                "Readline guide must list every built-in shortcut");

        check(SoulKeysEmacsGuide.isComplete(),
                "every built-in Emacs command must have a learning-panel explanation");
        check(SoulKeysEmacsGuide.commands(defaults).size() == defaults.size(),
                "the learning panel must list every active built-in binding");
        check(SoulKeysGuidePreview.isComplete(),
                "every built-in Readline and Emacs command must have its own walkthrough preview");
        for (String command : defaults.values()) {
            SoulKeysGuidePreview.Example preview = SoulKeysGuidePreview.forCommand(command);
            check(preview.detail.length() > 20
                            && preview.before.length() > 0
                            && preview.after.length() > 0,
                    "every Emacs binding must show a detailed before/after preview: " + command);
        }
        for (String command : SoulKeysReadlineKeymap.defaultBindings().values()) {
            SoulKeysGuidePreview.Example preview = SoulKeysGuidePreview.forCommand(command);
            check(preview.detail.length() > 20
                            && preview.before.length() > 0
                            && preview.after.length() > 0,
                    "every Readline binding must show a detailed before/after preview: " + command);
        }
        check(SoulKeysGuidePreview.forCommand("unix-word-rubout").after.contains("one"),
                "Readline Ctrl+W preview must demonstrate whitespace-boundary deletion");

        SoulKeysGuidePreview.Example backwardChar = SoulKeysGuidePreview.forCommand("backward-char");
        check("The quick▏ brown fox".equals(backwardChar.before)
                        && "The quic▏k brown fox".equals(backwardChar.after),
                "backward-char preview must move left by exactly one character");
        SoulKeysGuidePreview.Example backwardDelete =
                SoulKeysGuidePreview.forCommand("backward-delete-char");
        check("The quick▏ brown fox".equals(backwardDelete.before)
                        && "The quic▏ brown fox".equals(backwardDelete.after),
                "backward-delete-char preview must remove exactly the character before point");
        SoulKeysGuidePreview.Example transpose =
                SoulKeysGuidePreview.forCommand("transpose-chars");
        check("The quic▏k fox".equals(transpose.before)
                        && "The quikc▏ fox".equals(transpose.after),
                "transpose-chars preview must swap the adjacent characters");
        SoulKeysGuidePreview.Example endSentence =
                SoulKeysGuidePreview.forCommand("end-of-sentence");
        check("First sentence.▏ Second sentence.".equals(endSentence.after),
                "end-of-sentence preview must put point after the punctuation");
        SoulKeysGuidePreview.Example openLine = SoulKeysGuidePreview.forCommand("open-line");
        check("first ▏\nline".equals(openLine.after),
                "open-line preview must leave point before its inserted newline");
        SoulKeysGuidePreview.Example joinLine =
                SoulKeysGuidePreview.forCommand("delete-indentation");
        check("first line ▏second line".equals(joinLine.after),
                "delete-indentation preview must keep point at the line join");
        SoulKeysGuidePreview.Example deleteBlankLines =
                SoulKeysGuidePreview.forCommand("delete-blank-lines");
        check("first line\n▏last line".equals(deleteBlankLines.after),
                "delete-blank-lines preview must remove all adjacent blank lines");
        SoulKeysGuidePreview.Example transposeLines =
                SoulKeysGuidePreview.forCommand("transpose-lines");
        check("▏second line\nfirst line".equals(transposeLines.after),
                "transpose-lines preview must keep point in the moved line at the same column");
        SoulKeysGuidePreview.Example setMark = SoulKeysGuidePreview.forCommand("set-mark");
        check("The quick ▏brown fox\nMARK: not set".equals(setMark.before)
                        && "The quick ▏brown fox\nMARK: saved at cursor".equals(setMark.after)
                        && setMark.detail.contains("without changing the text"),
                "set-mark preview must show the saved anchor without moving point or editing text");
        SoulKeysGuidePreview.Example exchangeMark =
                SoulKeysGuidePreview.forCommand("exchange-point-and-mark");
        check("The ▏[quick brown] fox".equals(exchangeMark.after),
                "exchange-point-and-mark preview must keep the same region and move point");
        SoulKeysGuidePreview.Example rotateYank =
                SoulKeysGuidePreview.forCommand("rotate-yank");
        check("The quick red▏ fox\nLAST YANK: red".equals(rotateYank.after),
                "rotate-yank preview must replace the text that was actually yanked");
        SoulKeysGuidePreview.Example previousLine =
                SoulKeysGuidePreview.forCommand("previous-line");
        check("first line\nother l▏ine\nthird line".equals(previousLine.before)
                        && "first l▏ine\nother line\nthird line".equals(previousLine.after),
                "previous-line preview must preserve the demonstrated horizontal column");
        SoulKeysGuidePreview.Example nextLine =
                SoulKeysGuidePreview.forCommand("next-line");
        check("first l▏ine\nother line\nthird line".equals(nextLine.before)
                        && "first line\nother l▏ine\nthird line".equals(nextLine.after),
                "next-line preview must preserve the demonstrated horizontal column");
        SoulKeysGuidePreview.Example quotedInsert =
                SoulKeysGuidePreview.forCommand("quoted-insert");
        check("TEXT: hello▏".equals(quotedInsert.before)
                        && "TEXT: hellox▏".equals(quotedInsert.after),
                "quoted-insert preview must show the next printable key as an insertion, not existing document text");
        check(SoulKeysGuidePreview.forCommand("backward-paragraph").detail
                        .contains("current paragraph"),
                "backward-paragraph preview must describe its current-paragraph behavior");
        check("DOCUMENT: line 12\n▏cursor at line start".equals(
                        SoulKeysGuidePreview.forCommand("goto-line").after),
                "goto-line preview must show cursor movement, not a text selection");
        check(SoulKeysGuidePreview.activeStepNumber(2, 0.10f) == 1
                        && SoulKeysGuidePreview.activeStepNumber(2, 0.40f) == 2
                        && SoulKeysGuidePreview.activeStepNumber(4, 0.25f) == 2
                        && SoulKeysGuidePreview.activeStepNumber(4, 0.34f) == 3
                        && SoulKeysGuidePreview.activeStepNumber(2, 0.80f) == 2,
                "guide step counter must advance for each animated key tap and hold the final step");
        check(SoulKeysGuidePreview.activeStepNumber(0, 0.30f) == 0,
                "guide step counter must handle commands without a key sequence");


        assertAllBindingsDispatch(
                SoulKeysReadlineKeymap.defaultBindings(), "Readline");
        assertAllBindingsDispatch(defaults, "Emacs");

        SoulKeysEmacsEngine readlinePrefixEngine = new SoulKeysEmacsEngine();
        SoulKeysEmacsEngine.Dispatch readlinePrefix = readlinePrefixEngine.dispatch(
                SoulKeysReadlineKeymap.defaultBindings(), null,
                true, false, "x", 90L);
        check(readlinePrefix.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING
                        && "C-x".equals(readlinePrefix.pendingPrefix),
                "Readline C-x must enter its own multi-key prefix state");
        readlinePrefix = readlinePrefixEngine.dispatch(
                SoulKeysReadlineKeymap.defaultBindings(), null,
                true, false, "x", 95L);
        check(readlinePrefix.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "exchange-point-and-mark".equals(readlinePrefix.command),
                "Readline C-x C-x must resolve through the Readline keymap");

        SoulKeysEmacsEngine.Dispatch dispatch = engine.dispatch(
                true, null, true, false, "x", 100L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING
                        && "C-x".equals(dispatch.pendingPrefix),
                "C-x must enter the shared Emacs prefix state");

        dispatch = engine.dispatch(true, null, true, false, "x", 200L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "exchange-point-and-mark".equals(dispatch.command)
                        && !engine.hasPending(),
                "C-x C-x must resolve and clear the prefix");

        dispatch = engine.dispatch(true, null, true, false, "h", 300L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING,
                "C-h must enter the help prefix state");
        dispatch = engine.dispatch(true, null, false, false, "b", 350L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "describe-bindings".equals(dispatch.command),
                "C-h b must resolve when the second chord has no modifier");

        dispatch = engine.dispatch(true, null, false, true, "g", 400L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING,
                "M-g must enter the goto prefix state");
        dispatch = engine.dispatch(true, null, false, false, "g", 450L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "goto-line".equals(dispatch.command),
                "M-g g must resolve through the same engine");

        dispatch = engine.dispatch(true, null, true, false, "x", 500L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING,
                "a new prefix can be started after a completed command");
        dispatch = engine.dispatch(true, null, false, false, "q", 550L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.UNBOUND_SEQUENCE
                        && !engine.hasPending(),
                "an invalid continuation must be consumed and clear the pending prefix");

        dispatch = engine.dispatch(true, null, true, false, "x", 600L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING,
                "prefix timeout test must first enter a prefix");
        dispatch = engine.dispatch(true, null, false, false, "a",
                600L + SoulKeysKeymap.PREFIX_TIMEOUT_MS + 1L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.NOT_HANDLED
                        && !engine.hasPending(),
                "expired prefixes must not swallow the next ordinary character");

        Map<String, String> custom = new java.util.LinkedHashMap<String, String>();
        custom.put("C-a", "end-of-line");
        dispatch = engine.dispatch(false, custom, true, false, "a", 4000L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "end-of-line".equals(dispatch.command),
                "custom bindings must work without enabling Emacs defaults");

        custom.put("C-a", SoulKeysKeymap.DISABLED);
        dispatch = engine.dispatch(true, custom, true, false, "a", 4100L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.DISABLED,
                "an explicitly disabled binding must remain consumed");
        boolean disabledIsDocumented = false;
        for (SoulKeysEmacsGuide.Command command : SoulKeysEmacsGuide.commands(custom)) {
            if ("disabled".equals(command.name)) disabledIsDocumented = true;
        }
        check(disabledIsDocumented,
                "disabled custom overrides must remain visible in the live guide");

        dispatch = engine.dispatch(true, null, false, false, "z", 4200L);
        check(dispatch.status == SoulKeysEmacsEngine.Status.NOT_HANDLED,
                "ordinary unmodified typing must bypass the Emacs command engine");

        Map<String, String> bothSources = SoulKeysKeymap.defaultBindings();
        SoulKeysEmacsEngine softPath = new SoulKeysEmacsEngine();
        SoulKeysEmacsEngine hardwarePath = new SoulKeysEmacsEngine();
        SoulKeysEmacsEngine.Dispatch soft = softPath.dispatch(
                true, bothSources, true, false, "f", 5000L);
        SoulKeysEmacsEngine.Dispatch hardware = hardwarePath.dispatch(
                true, bothSources, true, false, "f", 5000L);
        check(soft.status == hardware.status
                        && "forward-char".equals(soft.command)
                        && soft.command.equals(hardware.command),
                "normalized touch and hardware chords must resolve identically");
    }

    private static void testSoulKeysInputState() {
        final long timeout = 300L;
        SoulKeysInputState state = new SoulKeysInputState();

        state.modifierPressed(SoulKeysInputState.CONTROL, 1000L);
        check(state.isControlActive(),
                "a physically held Ctrl modifier must be active");
        state.modifierReleased(SoulKeysInputState.CONTROL, 1100L, timeout);
        check(state.isControlActive(),
                "one Ctrl tap must enable a one-shot modifier");
        SoulKeysEmacsEngine tapEngine = new SoulKeysEmacsEngine();
        SoulKeysEmacsEngine.Dispatch tapDispatch = tapEngine.dispatch(
                true, null, state.isControlActive(), false, "f", 50L);
        check(tapDispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "forward-char".equals(tapDispatch.command),
                "a latched touch Ctrl must reach the same Emacs command resolver");

        state.modifierPressed(SoulKeysInputState.CONTROL, 1401L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 1500L, timeout);
        check(!state.isControlActive(),
                "a slow second Ctrl tap must cancel one-shot Ctrl like Shift");

        state.modifierPressed(SoulKeysInputState.CONTROL, 2000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 2200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2600L, timeout);
        check(state.isControlActive(),
                "a quick second Ctrl key-down must lock Ctrl even if its release is later");
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(state.isControlActive(),
                "locked Ctrl must survive ordinary key presses");
        state.modifierPressed(SoulKeysInputState.CONTROL, 2700L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2800L, timeout);
        check(!state.isControlActive(),
                "tapping locked Ctrl must release it");

        state.modifierPressed(SoulKeysInputState.META, 3000L);
        state.modifierReleased(SoulKeysInputState.META, 3100L, timeout);
        check(state.isMetaActive(), "one Alt tap must enable one-shot Alt");
        state.modifierPressed(SoulKeysInputState.META, 3401L);
        state.modifierReleased(SoulKeysInputState.META, 3500L, timeout);
        check(!state.isMetaActive(),
                "a slow second Alt tap must cancel one-shot Alt like Shift");

        state.modifierPressed(SoulKeysInputState.META, 4000L);
        state.modifierReleased(SoulKeysInputState.META, 4100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 4200L);
        state.modifierReleased(SoulKeysInputState.META, 4300L, timeout);
        check(state.isMetaActive(), "a quick second Alt tap must lock Alt");
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(state.isMetaActive(), "locked Alt must survive ordinary key presses");
        state.modifierPressed(SoulKeysInputState.META, 4600L);
        state.modifierReleased(SoulKeysInputState.META, 4700L, timeout);
        check(!state.isMetaActive(), "tapping locked Alt must release it");

        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.otherKeyPressed();
        check(state.isControlActive(),
                "a held Ctrl chord must remain active while its key is down");
        state.modifierReleased(SoulKeysInputState.CONTROL, 5000L, timeout);
        check(!state.isControlActive(),
                "a held Ctrl chord must not become latched after release");

        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.modifierPressed(SoulKeysInputState.META);
        state.otherKeyPressed();
        check(state.isControlActive() && state.isMetaActive(),
                "Ctrl and Alt must support a combined held chord");
        state.modifierReleased(SoulKeysInputState.CONTROL, 5100L, timeout);
        state.modifierReleased(SoulKeysInputState.META, 5100L, timeout);
        check(!state.isControlActive() && !state.isMetaActive(),
                "a combined held chord must clear both modifiers after release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 6000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 6100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 6200L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.CONTROL, 6300L, timeout);
        check(!state.isControlActive(),
                "using a one-shot Ctrl latch for a held chord must consume it on release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.META, 6400L);
        state.modifierReleased(SoulKeysInputState.META, 6500L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 6600L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.META, 6700L, timeout);
        check(!state.isMetaActive(),
                "using a one-shot Alt latch for a held chord must consume it on release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 7000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 7200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7300L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 7400L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.CONTROL, 7500L, timeout);
        check(state.isControlActive(),
                "a locked Ctrl modifier must remain locked after a held chord");
        state.modifierPressed(SoulKeysInputState.CONTROL, 7600L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7700L, timeout);
        check(!state.isControlActive(),
                "a locked Ctrl modifier must still unlock on a later tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.META, 7800L);
        state.modifierReleased(SoulKeysInputState.META, 7900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 8000L);
        state.modifierReleased(SoulKeysInputState.META, 8100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 8200L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.META, 8300L, timeout);
        check(state.isMetaActive(),
                "a locked Alt modifier must remain locked after a held chord");
        state.modifierPressed(SoulKeysInputState.META, 8400L);
        state.modifierReleased(SoulKeysInputState.META, 8500L, timeout);
        check(!state.isMetaActive(),
                "a locked Alt modifier must still unlock on a later tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 8600L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 8700L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 8800L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 8900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9000L);
        state.modifierReleased(SoulKeysInputState.META, 9100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9200L);
        state.modifierReleased(SoulKeysInputState.META, 9300L, timeout);
        state.cancelPending();
        check(state.isControlActive() && state.isMetaActive(),
                "pointer cancellation must preserve deliberate Ctrl and Alt locks");
        state.modifierPressed(SoulKeysInputState.CONTROL, 9400L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 9500L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9600L);
        state.modifierReleased(SoulKeysInputState.META, 9700L, timeout);
        check(!state.isControlActive() && !state.isMetaActive(),
                "locked modifiers preserved through cancellation must still unlock on tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 9800L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 9900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 10000L);
        state.modifierReleased(SoulKeysInputState.META, 10100L, timeout);
        state.cancelPending();
        check(!state.isControlActive() && !state.isMetaActive(),
                "pointer cancellation must clear one-shot modifiers without locks");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.modifierPressed(SoulKeysInputState.META);
        state.cancelPending();
        check(!state.isControlActive() && !state.isMetaActive(),
                "pointer cancellation must release physically held soft modifiers");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 11000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 11100L, timeout);
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(!state.isControlActive(),
                "a consumed one-shot Ctrl tap must clear its latch");
        state.modifierPressed(SoulKeysInputState.CONTROL, 11200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 11300L, timeout);
        check(state.isControlActive(),
                "a consumed Ctrl tap must not count toward a later double tap");
        state.clearControlLatch();

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 12000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 12100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 12200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 12300L, timeout);
        state.clearControlLatch();
        check(state.isControlActive(),
                "clearing a one-shot Ctrl latch must not clear a persistent lock");
        state.clear();
        check(!state.isControlActive() && !state.isMetaActive(),
                "cancelling the keyboard session must clear every modifier state");
    }

    private static void testNormalizedInputController() {
        SoulKeysInputController controller = new SoulKeysInputController();
        SoulKeysInputController.KeyEvent down = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 100L);
        SoulKeysInputController.Result first = controller.accept(down);
        check(first.accepted && first.firstDown && !first.repeated,
                "first soft key-down must be accepted exactly once");
        check(controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A"),
                "normalized soft key-down must enter the held-key set");

        SoulKeysInputController.KeyEvent repeat = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 1, 0, 150L);
        SoulKeysInputController.Result repeated = controller.accept(repeat);
        check(repeated.accepted && !repeated.firstDown && repeated.repeated,
                "repeated key-down must be distinguished from the initial press");

        SoulKeysInputController.KeyEvent up = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 180L);
        SoulKeysInputController.Result released = controller.accept(up);
        check(released.accepted && released.released
                        && !controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A"),
                "key-up must release the matching source-specific key");

        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, 0, 200L));
        check(!controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A")
                        && controller.isHeld(SoulKeysInputController.Source.HARDWARE, 29, "A"),
                "soft and hardware keys with the same key identity must remain independently tracked");

        long beforeReset = controller.sessionId();
        controller.resetSession();
        check(controller.sessionId() == beforeReset + 1
                        && !controller.isHeld(SoulKeysInputController.Source.HARDWARE, 29, "A"),
                "new input session must clear all held keys and advance its generation");

        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                30, "B", 0, 0, 300L));
        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.HARDWARE,
                0, "", 0, 0, 320L));
        check(!controller.isHeld(SoulKeysInputController.Source.HARDWARE, 30, "B"),
                "cancellation must clear held keys from every input source");

        boolean rejected = false;
        try {
            new SoulKeysInputController.KeyEvent(SoulKeysInputController.Action.DOWN,
                    SoulKeysInputController.Source.SOFT, 1, "A", -1, 0, 0L);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "negative repeat counts must be rejected");

        SoulKeysInputController lifecycle = new SoulKeysInputController();
        SoulKeysSoftInputAdapter soft = new SoulKeysSoftInputAdapter(lifecycle, -1001, -1002);
        soft.onPress(-1001, "Ctrl", 1000L, 350L);
        check(lifecycle.isControlActive(),
                "soft Ctrl down must enter the controller-owned modifier lifecycle");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 1010L));
        soft.onRelease(-1001, "Ctrl", 1020L, 350L);
        check(!lifecycle.isControlActive(),
                "a held Ctrl chord must not turn into a one-shot latch on release");

        soft.onPress(31, "X", 1500L, 350L);
        SoulKeysInputController.Result softRepeat = soft.onRepeat(31, "X", 1550L);
        check(softRepeat.accepted && softRepeat.repeated && !softRepeat.firstDown,
                "legacy renderer repeat callbacks must enter the same held-key lifecycle");
        soft.onRelease(31, "X", 1600L, 350L);

        soft.onPress(-1001, "Ctrl", 2000L, 350L);
        soft.onRelease(-1001, "Ctrl", 2010L, 350L);
        check(lifecycle.isControlActive(),
                "a soft Ctrl tap must latch inside the shared controller");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                30, "B", 0, 0, 2020L));
        lifecycle.consumeLatchedModifiers();
        check(!lifecycle.isControlActive(),
                "the controller must consume a one-shot modifier after the next key");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, SoulKeysInputController.META_CONTROL, 3000L));
        check(lifecycle.isControlActive(),
                "normalized hardware modifier metadata must activate Ctrl in the same state snapshot");
        soft.onPress(-1001, "Ctrl", 3005L, 350L);
        soft.cancel();
        check(lifecycle.isControlActive(),
                "cancelling touch input must not erase a still-held physical Ctrl modifier");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, 0, 3010L));
        check(!lifecycle.isControlActive(),
                "hardware key-up metadata must release the normalized Ctrl state");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                31, "C", 0, SoulKeysInputController.META_ALT, 3100L));
        check(lifecycle.isMetaActive(),
                "normalized hardware Alt metadata must share the controller snapshot");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.SOFT,
                0, "cancel", 0, 0, 3110L));
        check(lifecycle.isMetaActive(),
                "a soft cancellation must not erase a physical Alt modifier");
        soft.onPress(-1001, "Ctrl", 3125L, 350L);
        soft.onRelease(-1001, "Ctrl", 3130L, 350L);
        check(lifecycle.isControlActive(),
                "soft Ctrl tap must remain independently latched beside physical Alt");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.HARDWARE,
                0, "cancel", 0, 0, 3140L));
        check(!lifecycle.isMetaActive() && lifecycle.isControlActive(),
                "hardware cancellation must clear hardware Alt without clearing a soft Ctrl latch");

        lifecycle.resetSession();
        soft.onPress(-1002, "Alt", 4000L, 350L);
        soft.onRelease(-1002, "Alt", 4010L, 350L);
        check(lifecycle.isMetaActive(),
                "soft Alt tap must use the same controller-owned latch lifecycle");
        lifecycle.resetSession();
        check(!lifecycle.isMetaActive(),
                "session reset must clear locked and latched modifiers");
    }

    public static void main(String[] args) {
        check(SoulKeysShiftState.nextTapState(
                        SoulKeysShiftState.SHIFT_OFF, true, false)
                        == SoulKeysShiftState.SHIFT_ON,
                "one Shift tap must enable one-shot Shift and reveal shifted labels");
        check(SoulKeysShiftState.nextTapState(
                        SoulKeysShiftState.SHIFT_ON, true, true)
                        == SoulKeysShiftState.SHIFT_CAPS_LOCKED,
                "a double-tap must lock Caps Lock");
        check(SoulKeysShiftState.nextTapState(
                        SoulKeysShiftState.SHIFT_ON, true, false)
                        == SoulKeysShiftState.SHIFT_OFF,
                "a slow second tap must cancel one-shot Shift, not lock it");
        check(SoulKeysShiftState.nextTapState(
                        SoulKeysShiftState.SHIFT_CAPS_LOCKED, true, false)
                        == SoulKeysShiftState.SHIFT_OFF,
                "tapping locked Shift must unlock it");
        check(SoulKeysShiftState.nextTapState(
                        SoulKeysShiftState.SHIFT_OFF, false, false)
                        == SoulKeysShiftState.SHIFT_ON
                        && SoulKeysShiftState.nextTapState(
                                SoulKeysShiftState.SHIFT_ON, false, true)
                                == SoulKeysShiftState.SHIFT_LOCKED,
                "double-tap must respect the configured Shift-lock style");
        check(SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_OFF)
                        == SoulKeysShiftState.SHIFT_ON
                        && SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_LOCKED)
                                == SoulKeysShiftState.SHIFT_CAPS
                        && SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_CAPS_LOCKED)
                                == SoulKeysShiftState.SHIFT_CAPS,
                "holding Shift must show the shifted key labels in both lock styles");
        check(SoulKeysShiftState.afterEditorUpdate(
                        SoulKeysShiftState.SHIFT_ON, false, SoulKeysShiftState.SHIFT_OFF,
                        false, true) == SoulKeysShiftState.SHIFT_OFF,
                "typing one character must consume one-shot Shift");
        check(SoulKeysShiftState.afterEditorUpdate(
                        SoulKeysShiftState.SHIFT_CAPS_LOCKED, false, SoulKeysShiftState.SHIFT_OFF,
                        false, true) == SoulKeysShiftState.SHIFT_CAPS_LOCKED,
                "typing must preserve Caps Lock");
        check(SoulKeysShiftState.afterEditorUpdate(
                        SoulKeysShiftState.SHIFT_CAPS_LOCKED, true,
                        SoulKeysShiftState.SHIFT_CAPS_LOCKED, false, true)
                        == SoulKeysShiftState.SHIFT_CAPS,
                "Shift chords must preserve Caps Lock's letter-only state");
        check(SoulKeysShiftState.afterEditorUpdate(
                        SoulKeysShiftState.SHIFT_OFF, false, SoulKeysShiftState.SHIFT_OFF,
                        true, true) == SoulKeysShiftState.SHIFT_CAPS,
                "Android cursor capitalization must remain temporary, not locked");

        check(SoulKeysModes.EditorEngine.fromStorage("emacs") == SoulKeysModes.EditorEngine.EMACS,
                "legacy Emacs setting must remain Emacs");
        check(SoulKeysModes.EditorEngine.fromStorage("readline") == SoulKeysModes.EditorEngine.READLINE,
                "Readline setting must round-trip");
        check(SoulKeysModes.EditorEngine.fromStorage("vim") == SoulKeysModes.EditorEngine.VIM,
                "Vim setting must be recognized");
        check(SoulKeysModes.EditorEngine.fromStorage("unknown") == SoulKeysModes.EditorEngine.STANDARD,
                "unknown editor engine must fall back safely");

        SoulKeysModeLine.Display modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "", false, false, "", false, false, false);
        check("EMACS".equals(modeLine.label) && "READY".equals(modeLine.hint)
                        && modeLine.detail.isEmpty(),
                "Emacs mode line starts in a clear ready state");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "C-x", false, false, "", false, false, false);
        check("EMACS".equals(modeLine.label) && "C-X".equals(modeLine.hint)
                        && modeLine.detail.isEmpty(),
                "mode line promotes a pending Emacs prefix to the primary state chip");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "C-x", false, false, "", false, false, false,
                "Ln 8 · Col 14", "C-x C-x  ·  C-x h  ·  C-x u");
        check(modeLine.position.isEmpty()
                        && "C-x C-x  ·  C-x h  ·  C-x u".equals(modeLine.suggestions),
                "pending-prefix hints take priority over cursor position");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "", false, false, "", false, false, false,
                "Ln 8 · Col 14", "");
        check("Ln 8 · Col 14".equals(modeLine.position),
                "normal status state retains the live cursor position");
        check("Ln 2 · Col 4".equals(SoulKeysModeLine.cursorPosition("one\n😀x", 7))
                        && "Ln 1 · Col 9".equals(SoulKeysModeLine.cursorPosition("a\tx", 2))
                        && "Ln 1 · Col 2".equals(SoulKeysModeLine.cursorPosition("e\u0301x", 2))
                        && "".equals(SoulKeysModeLine.cursorPosition("one", 4)),
                "cursor position follows visual tab, wide-codepoint and combining-mark columns");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "", true, true, "find", false, false, false);
        check("REVERSE".equals(modeLine.hint) && "find".equals(modeLine.detail),
                "mode line shows reverse incremental-search state and query");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, true, "", false, false, "", false, false, false);
        check("PRIVATE".equals(modeLine.hint) && "PROTECTED".equals(modeLine.detail),
                "mode line communicates that private fields are protected");
        modeLine = SoulKeysModeLine.describe(
                "emacs", true, false, "", false, false, "", false, false, false);
        check("HOST".equals(modeLine.hint) && "TERMINAL".equals(modeLine.detail),
                "mode line makes terminal-owned editing visible without claiming its state");
        modeLine = SoulKeysModeLine.describe(
                "emacs", false, false, "", false, false, "", true, false, false);
        check("MARK".equals(modeLine.hint) && "SET".equals(modeLine.detail),
                "mode line shows when a mark is active");
        modeLine = SoulKeysModeLine.vim("VISUAL", "");
        check("VIM".equals(modeLine.label) && "VISUAL".equals(modeLine.hint),
                "shared mode-line model supports Vim modal states");
        modeLine = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "", false, false, false);
        check("READLINE".equals(modeLine.label) && "READY".equals(modeLine.hint),
                "Readline must have a distinct mode-line identity");
        modeLine = SoulKeysModeLine.describe(
                "vim", false, false, "", false, false, "", false, false, false);
        check("VIM".equals(modeLine.label) && "NOT READY".equals(modeLine.hint),
                "mode line never implies the not-yet-implemented Vim engine is active");
        check(SoulKeysModes.KEYCODE_MODE_LINE == -29001,
                "mode-line display key uses its reserved non-text keycode");
        check(SoulKeysModes.KeyboardLayout.fromStorage("standard") == SoulKeysModes.KeyboardLayout.STANDARD,
                "Standard layout identifier must be recognized");
        check(SoulKeysModes.KeyboardLayout.fromStorage("unknown") == SoulKeysModes.KeyboardLayout.TERMINAL,
                "unknown layout must preserve the current Terminal default");

        check(SoulKeysReadline.horizontalMoveTarget(10, "a😀", true, 1) == 8
                        && SoulKeysReadline.horizontalMoveTarget(10, "a😀", true, 2) == 7
                        && SoulKeysReadline.horizontalMoveTarget(10, "😀a", false, 1) == 12
                        && SoulKeysReadline.horizontalMoveTarget(10, "😀a", false, 2) == 13
                        && SoulKeysReadline.horizontalMoveTarget(1, "a", true, 8) == 0
                        && SoulKeysReadline.horizontalMoveTarget(-1, "a", true, 1) == -1,
                "horizontal cursor movement uses absolute offsets without splitting Unicode code points");
        check(SoulKeysReadline.charsToLineBoundary("alpha\nbeta", true) == 4,
                "backward line boundary");
        check(SoulKeysReadline.charsToLineBoundary("alpha\nbeta", false) == 5,
                "forward line boundary");
        check(SoulKeysReadline.charsToLineBoundary(null, true) == 0,
                "null line input");
        check(SoulKeysReadline.previousWordLength("hello world") == 5,
                "previous word length");
        check(SoulKeysReadline.previousWhitespaceWordLength("hello world") == 5
                        && SoulKeysReadline.previousWhitespaceWordLength("hello ") == 6
                        && SoulKeysReadline.previousWhitespaceWordLength("hello.world") == 11
                        && SoulKeysReadline.previousWhitespaceWordLength("😀 hello") == 5
                        && SoulKeysReadline.previousWhitespaceWordLength("😀world") == 7,
                "Readline C-w uses whitespace boundaries and Unicode-safe offsets");
        check(SoulKeysReadline.previousWordLength("hello ") == 6,
                "previous word includes separating whitespace");
        check(SoulKeysReadline.nextWordLength("world hello") == 6,
                "next word includes separating whitespace");
        check(SoulKeysReadline.previousWordLength("") == 0, "empty previous word");
        check(SoulKeysReadline.nextWordLength(null) == 0, "null next word");
        check(SoulKeysReadline.codePointLengthBeforeEnd("a\uD83D\uDE00") == 2,
                "backspace must delete a full supplementary code point");
        check(SoulKeysReadline.codePointLengthAtStart("\uD83D\uDE00a") == 2,
                "delete must remove a full supplementary code point");
        check(SoulKeysReadline.codePointLengthBeforeEnd("a") == 1, "single BMP code point");
        check(SoulKeysReadline.codePointLengthAtStart("") == 0, "empty forward deletion");
        check(SoulKeysReadline.nextWordStart("  alpha beta") == 2,
                "forward word movement skips leading separators");
        check(SoulKeysReadline.nextWordEnd("  alpha beta") == 7,
                "forward word boundary finds the end of the first word");
        check(SoulKeysReadline.nextWordEnd("world hello") == 5,
                "forward-word stops at the end of the word, before trailing whitespace");
        check(SoulKeysReadline.nextWordLength("  alpha beta") == 8,
                "kill-word boundary can include the following separator");
        check(SoulKeysReadline.nextWordLength("world hello") == 6,
                "next-word length helper includes the following separator");
        check(SoulKeysReadline.isWordCharacter('_') && SoulKeysReadline.isWordCharacter('7')
                        && !SoulKeysReadline.isWordCharacter('-'),
                "word classification handles identifiers and punctuation");
        check(SoulKeysReadline.nextWordStart("\uD83D\uDE00alpha") == 2,
                "word scanning skips supplementary punctuation without splitting it");
        check(SoulKeysReadline.previousWordStart("go \uD801\uDC00x") == 3,
                "backward word scanning recognizes supplementary Unicode letters");
        check(SoulKeysReadline.previousWordLength("go \uD801\uDC00x") == 3,
                "backward word length preserves supplementary code points");
        check(SoulKeysReadline.previousWordStart("e\u0301 ") == 0,
                "word scanning keeps combining marks attached to their base letter");
        check(SoulKeysReadline.charsToKillLine("\nnext") == 1,
                "kill-line includes the newline when already at end of line");
        check(SoulKeysReadline.charsToKillLine("line\nnext") == 4,
                "kill-line stops before the line terminator when text remains");
        check(SoulKeysReadline.charsToLineBoundary("line\r\nnext", false) == 4,
                "end-of-line stops before a CRLF terminator");
        check(SoulKeysReadline.charsToKillLine("\r\nnext") == 2,
                "kill-line removes both characters of a CRLF terminator at EOL");

        StringBuilder longWordBuilder = new StringBuilder();
        for (int i = 0; i < 2048; i++) longWordBuilder.append('a');
        String fullWindowWord = longWordBuilder.toString();
        check(!SoulKeysReadline.hasCompleteLineBefore(fullWindowWord, 2048)
                        && !SoulKeysReadline.hasCompleteLineAfter(fullWindowWord, 2048),
                "a full surrounding-text window without a line break is treated as truncated");
        check(SoulKeysReadline.hasCompleteLineBefore(fullWindowWord.substring(0, 2047), 2048)
                        && SoulKeysReadline.hasCompleteLineAfter(fullWindowWord.substring(0, 2047), 2048),
                "a shorter surrounding-text window is considered complete");
        check(SoulKeysReadline.hasCompleteLineBefore("x\n" + fullWindowWord.substring(0, 2046), 2048)
                        && SoulKeysReadline.hasCompleteLineAfter("x\r" + fullWindowWord.substring(0, 2046), 2048),
                "a line separator proves the active line boundary is inside the window");

        String paragraphs = "one\n\ntwo\n\nthree";
        check(SoulKeysReadline.paragraphStart(paragraphs, 6) == 5
                        && SoulKeysReadline.paragraphStart(paragraphs, 5) == 0
                        && SoulKeysReadline.paragraphEnd(paragraphs, 6) == 10,
                "Emacs paragraph movement crosses separators in both directions, including paragraph starts");
        check(SoulKeysReadline.lineTerminatorWidthAfter("one\r\ntwo", 3) == 2
                        && SoulKeysReadline.lineTerminatorWidthAfter("one\ntwo", 3) == 1
                        && SoulKeysReadline.lineTerminatorWidthBefore("one\r\n") == 2
                        && SoulKeysReadline.lineTerminatorWidthBefore("one\n") == 1,
                "numeric kill-line counts CRLF as one line boundary");
        check(SoulKeysReadline.charsToKillLineAfter("current\nnext\nlast", 1, 2048) == 7
                        && SoulKeysReadline.charsToKillLineAfter("current\nnext\nlast", 2, 2048) == 12
                        && SoulKeysReadline.charsToKillLineAfter("curr\r\nnext", 2, 2048) == 10
                        && SoulKeysReadline.charsToKillLineAfter("\nnext", 1, 2048) == 1,
                "positive numeric C-k counts lines and handles LF and CRLF");
        check(SoulKeysReadline.charsToKillLineBefore("prev\ncurrent", -1, 2048) == 7
                        && SoulKeysReadline.charsToKillLineBefore("prev\ncurrent", -2, 2048) == 12
                        && SoulKeysReadline.charsToKillLineBefore("prev\r\ncurrent", -2, 2048) == 13
                        && SoulKeysReadline.charsToKillLineBefore("prev\n", -1, 2048) == 1,
                "negative numeric C-k counts previous lines and handles LF and CRLF");
        String longTail = "a\n" + repeat('b', 2046);
        String longHead = repeat('a', 2046) + "\nb";
        check(SoulKeysReadline.charsToKillLineAfter(longTail, 2, 2048) == 2
                        && SoulKeysReadline.charsToKillLineBefore(longHead, -2, 2048) == 2,
                "numeric C-k stops at a truncated second line instead of deleting the partial window");
        check(!SoulKeysReadline.hasCompleteWordBefore(fullWindowWord, 2048)
                        && !SoulKeysReadline.hasCompleteWordAfter(fullWindowWord, 2048),
                "a word reaching the edge of a full window is treated as truncated");
        check(SoulKeysReadline.hasCompleteWordBefore("!" + fullWindowWord.substring(0, 2047), 2048)
                        && SoulKeysReadline.hasCompleteWordAfter(
                                fullWindowWord.substring(0, 2047) + " ", 2048),
                "a word with a visible boundary inside the full window is complete");
        check("a".equals(SoulKeysReadline.removeLastCodePoint("a\uD83D\uDE00")),
                "incremental-search backspace removes one complete code point");
        check(SoulKeysReadline.findMatch("one Two two", "TWO", 0, false) == 4,
                "incremental search finds a case-insensitive forward match");
        check(SoulKeysReadline.findMatch("one Two two", "two", 11, true) == 8,
                "incremental search finds the previous case-insensitive match");
        check(SoulKeysReadline.findMatch("one Two", "missing", 0, false) == -1,
                "incremental search reports a missing match");

        SoulKeysReadline.Edit transposeChars =
                SoulKeysReadline.transposeCharacters("a", "b");
        check(transposeChars != null && transposeChars.deleteBefore == 1
                        && transposeChars.deleteAfter == 1
                        && "ba".equals(transposeChars.replacement),
                "transpose characters swaps the pair around the cursor");
        transposeChars = SoulKeysReadline.transposeCharacters("ab", "");
        check(transposeChars != null && transposeChars.deleteBefore == 2
                        && transposeChars.deleteAfter == 0
                        && "ba".equals(transposeChars.replacement),
                "transpose characters works at end of buffer");
        transposeChars = SoulKeysReadline.transposeCharacters("", "ab");
        check(transposeChars != null && transposeChars.deleteBefore == 0
                        && transposeChars.deleteAfter == 2
                        && "ba".equals(transposeChars.replacement),
                "transpose characters works at start of buffer");
        transposeChars = SoulKeysReadline.transposeCharacters("\uD83D\uDE00", "x");
        check(transposeChars != null && transposeChars.deleteBefore == 2
                        && transposeChars.deleteAfter == 1
                        && "x\uD83D\uDE00".equals(transposeChars.replacement),
                "transpose characters preserves supplementary code points");
        check(SoulKeysReadline.transposeCharacters("a", "") == null,
                "transpose characters is a no-op with fewer than two code points");

        SoulKeysReadline.Edit transposeWords = SoulKeysReadline.transposeWords("one ", "two");
        check(transposeWords != null && transposeWords.deleteBefore == 4
                        && transposeWords.deleteAfter == 3
                        && "two one".equals(transposeWords.replacement),
                "transpose words swaps adjacent words across the cursor");
        transposeWords = SoulKeysReadline.transposeWords("one two", "");
        check(transposeWords != null && transposeWords.deleteBefore == 7
                        && transposeWords.deleteAfter == 0
                        && "two one".equals(transposeWords.replacement),
                "transpose words works at end of buffer");
        transposeWords = SoulKeysReadline.transposeWords("", "one two");
        check(transposeWords != null && transposeWords.deleteBefore == 0
                        && transposeWords.deleteAfter == 7
                        && "two one".equals(transposeWords.replacement),
                "transpose words works at start of buffer");
        transposeWords = SoulKeysReadline.transposeWords("one t", "wo three");
        check(transposeWords != null && transposeWords.deleteBefore == 5
                        && transposeWords.deleteAfter == 2
                        && "two one".equals(transposeWords.replacement),
                "transpose words handles a cursor inside a word");
        transposeWords = SoulKeysReadline.transposeWords("one, ", "two!");
        check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                "transpose words preserves separators and punctuation");
        check(SoulKeysReadline.transposeWords("onet", "wo") == null,
                "transpose words does not split a single unseparated word");
        transposeWords = SoulKeysReadline.transposeWords("fo", "o bar");
        check(transposeWords != null && transposeWords.deleteBefore == 2
                        && transposeWords.deleteAfter == 5
                        && "bar foo".equals(transposeWords.replacement),
                "transpose words swaps a word split at the cursor with its successor");
        transposeWords = SoulKeysReadline.transposeWords("one, two", "");
        check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                "transpose words preserves punctuation when moving backward at buffer end");
        transposeWords = SoulKeysReadline.transposeWords("", "one, two");
        check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                "transpose words preserves punctuation when moving forward at buffer start");
        check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uD801\uDC00", 0, false) == 0,
                "incremental search folds supplementary Unicode letters");
        check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uDC28", 0, false) == -1,
                "incremental search never starts inside a surrogate pair");
        check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uD801\uDC00", 2, true) == 0,
                "reverse search compares supplementary code points");

        check("\u0001".equals(SoulKeysTerminalForwarder.encode(true, false, "a")),
                "terminal Ctrl-letter becomes its canonical control byte");
        check("\u001ba".equals(SoulKeysTerminalForwarder.encode(false, true, "a")),
                "terminal Meta-letter uses an Escape prefix");
        check("\u001b\u0001".equals(SoulKeysTerminalForwarder.encode(true, true, "a")),
                "terminal Ctrl-Meta preserves both modifiers");
        check("\u0000".equals(SoulKeysTerminalForwarder.encode(true, false, "Space")),
                "terminal Ctrl-Space becomes NUL");
        check("\u001b\u007f".equals(SoulKeysTerminalForwarder.encode(false, true, "Backspace")),
                "terminal Meta-Backspace becomes Escape-DEL");
        check(SoulKeysTerminalForwarder.encode(true, false, "Left") == null
                        && SoulKeysTerminalForwarder.encode(false, false, "a") == null,
                "unsupported terminal chords remain on Android's normal event path");
        check("\u0000".equals(SoulKeysTerminalForwarder.encode(true, false, "@")),
                "terminal Ctrl-@ also produces NUL");
        check("\u001b".equals(SoulKeysTerminalForwarder.encode(true, false, "[")),
                "terminal Ctrl-[ produces Escape");
        check("\u001c".equals(SoulKeysTerminalForwarder.encode(true, false, "\\")),
                "terminal Ctrl-backslash produces FS");
        check(SoulKeysEditorCapabilities.supportsIncrementalSearch(false, false, true)
                        && !SoulKeysEditorCapabilities.supportsIncrementalSearch(true, false, true)
                        && !SoulKeysEditorCapabilities.supportsIncrementalSearch(false, true, true)
                        && !SoulKeysEditorCapabilities.supportsIncrementalSearch(false, false, false),
                "incremental search is enabled only for complete non-sensitive text editors");
        check(SoulKeysEditorCapabilities.forwardsHistoryToHost(true)
                        && !SoulKeysEditorCapabilities.forwardsHistoryToHost(false),
                "history commands remain terminal-owned");
        check(!SoulKeysEditorCapabilities.allowsSurroundingText(true, false)
                        && !SoulKeysEditorCapabilities.allowsSurroundingText(false, true)
                        && SoulKeysEditorCapabilities.allowsSurroundingText(false, false),
                "surrounding-text access is denied to terminal and sensitive hosts");
        check(!SoulKeysEditorCapabilities.allowsSurroundingText(false, false, false)
                        && SoulKeysEditorCapabilities.allowsSurroundingText(true, false, false),
                "surrounding-text access fails closed when EditorInfo is unavailable");
        check(!SoulKeysEditorCapabilities.supportsUndoRedo(false)
                        && SoulKeysEditorCapabilities.supportsUndoRedo(true),
                "undo and redo require an explicit safe host capability");

        SoulKeysReadline.Region region =
                SoulKeysReadline.resolveRegion(0, 20, 5, 10, 10);
        check(region != null && region.start == 5 && region.end == 10,
                "copy and kill region use the stored mark after cursor movement collapses selection");
        region = SoulKeysReadline.resolveRegion(100, 20, 115, 10, 10);
        check(region != null && region.start == 10 && region.end == 15,
                "region offsets account for extracted-text start offsets");
        region = SoulKeysReadline.resolveRegion(0, 20, -1, 10, 5);
        check(region != null && region.start == 5 && region.end == 10,
                "region resolution handles reversed Android selections");
        region = SoulKeysReadline.resolveRegion(0, 20, -1, 7, 7);
        check(region == null,
                "a collapsed selection without a stored mark is not a region");
        region = SoulKeysReadline.resolveRegion(0, 20, 25, 7, 7);
        check(region == null,
                "stale marks outside the extracted buffer are rejected");
        region = SoulKeysReadline.resolveAbsoluteRegion(25, 10);
        check(region != null && region.start == 10 && region.end == 25,
                "region editing can use absolute Android cursor offsets without a full extracted buffer");
        check(SoulKeysReadline.resolveAbsoluteRegion(-1, 10) == null
                        && SoulKeysReadline.resolveAbsoluteRegion(10, 10) == null,
                "absolute region ranges reject missing marks and collapsed selections");

        check("C-M-k".equals(SoulKeysKeymap.normalizeShortcut("M-C-K")),
                "keymap shortcuts normalize modifier order and case");
        check("M-Backspace".equals(SoulKeysKeymap.normalizeShortcut("Alt-Backspace")),
                "Alt and Meta aliases normalize consistently");
        check("C-Home".equals(SoulKeysKeymap.normalizeShortcut("Ctrl-Home"))
                        && "M-End".equals(SoulKeysKeymap.normalizeShortcut("Meta-End"))
                        && "C-PageUp".equals(SoulKeysKeymap.normalizeShortcut("C-Page-Up"))
                        && "M-PageDown".equals(SoulKeysKeymap.normalizeShortcut("M-PageDown"))
                        && "C-Insert".equals(SoulKeysKeymap.normalizeShortcut("C-Ins")),
                "hardware navigation key names normalize through the shared keymap");
        SoulKeysKeySequence sequence = new SoulKeysKeySequence();
        check(!sequence.hasPending() && "C-x".equals(sequence.candidate("C-x")),
                "empty prefix state starts a standalone chord");
        sequence.begin("C-x", 100L);
        check(sequence.hasPending() && "C-x C-x".equals(sequence.candidate("C-x")),
                "pending prefix composes the next chord");
        check(!sequence.expire(1600L, SoulKeysKeymap.PREFIX_TIMEOUT_MS),
                "prefix remains active through the exact timeout boundary");
        check(sequence.expire(1601L, SoulKeysKeymap.PREFIX_TIMEOUT_MS)
                        && !sequence.hasPending(),
                "prefix expires immediately after the timeout");
        sequence.begin("C-h", 2000L);
        sequence.cancel();
        check(!sequence.hasPending() && "C-c".equals(sequence.candidate("C-c")),
                "C-g cancellation returns the sequence state to idle");

        check(SoulKeysKeymap.normalizeShortcut("C-x C-s") != null,
                "multi-chord key sequences are accepted");
        check("C-x h".equals(SoulKeysKeymap.normalizeShortcut("C-X h")),
                "unmodified suffix keys are allowed after a prefix");
        check(SoulKeysKeymap.normalizeShortcut("C-x C-s C-q C-r") == null,
                "key sequences are limited to three chords");
        check(SoulKeysKeymap.normalizeShortcut("Ctrl-") == null,
                "modifier-only shortcuts are rejected");
        check(SoulKeysKeymap.normalizeShortcut("C-C-x") == null
                        && SoulKeysKeymap.normalizeShortcut("M-M-x") == null,
                "duplicate modifiers are rejected");
        check("M-\uD801\uDC28".equals(
                        SoulKeysKeymap.normalizeShortcut("Meta-\uD801\uDC28")),
                "custom keymaps preserve supplementary Unicode key names");
        check(SoulKeysKeymap.chord(false, true, "\uD801\uDC28") != null
                        && SoulKeysKeymap.chord(true, false, null) == null,
                "key chord normalization handles Unicode and null input safely");
        check(SoulKeysKeymap.normalizeCommand("ISearch-Backward") != null
                        && SoulKeysKeymap.commands().contains("isearch-forward"),
                "command registration is independent and case-normalized");
        check(SoulKeysKeymap.resolve(true, null, "C-Backspace") != null
                        && SoulKeysKeymap.resolve(true, null, "C-h") == null,
                "C-Backspace deletes while C-h remains available as a prefix");
        java.util.Map<String, String> prefixBindings =
                new java.util.LinkedHashMap<String, String>();
        prefixBindings.put("C-c C-b", "backward-char");
        prefixBindings.put("C-h C-f", "forward-char");
        check(SoulKeysKeymap.isPrefix(true, prefixBindings, "C-c")
                        && SoulKeysKeymap.isPrefix(true, prefixBindings, "C-h"),
                "C-c and C-h can begin user-defined multi-key sequences");
        check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x C-s") == null,
                "independent multi-key bindings can share a prefix");
        check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x") != null,
                "a prefix root cannot also be a complete command");
        check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x C-x C-s") != null,
                "a sequence cannot extend an existing complete binding");
        check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-c C-b C-f") != null,
                "a complete custom binding cannot also be a prefix");
        check(SoulKeysKeymap.DISABLED.equals(SoulKeysKeymap.resolve(true,
                        java.util.Collections.singletonMap("C-a", SoulKeysKeymap.DISABLED), "C-a")),
                "a custom disabled binding overrides its built-in command");
        check("beginning-of-line".equals(
                SoulKeysKeymap.resolve(true, null, "C-A")),
                "default Readline bindings resolve case-insensitively");
        check("undo".equals(SoulKeysKeymap.resolve(true, null, "C-/"))
                        && "undo".equals(SoulKeysKeymap.resolve(true, null, "C-_"))
                        && "undo".equals(SoulKeysKeymap.resolve(true, null, "C-x u")),
                "built-in undo shortcuts resolve to the opt-in host operation");
        check("redo".equals(SoulKeysKeymap.resolve(true,
                        java.util.Collections.singletonMap("C-x C-r", "redo"), "C-x C-r")),
                "custom keymaps can select the opt-in redo operation");
        check("exchange-point-and-mark".equals(
                SoulKeysKeymap.resolve(true, null, "C-x C-x")),
                "prefix key sequences resolve to complete commands");
        check(SoulKeysKeymap.resolve(true, null, "C-x C-w") == null,
                "unsupported Emacs write-file binding is not mislabelled as kill-region");
        check(SoulKeysKeymap.isPrefix(true, null, "C-x"),
                "prefix resolver recognizes incomplete built-in sequences");
        check("rotate-yank".equals(
                SoulKeysKeymap.resolve(true, null, "M-y")),
                "kill-ring rotation has a default binding");
        check("kill-region".equals(SoulKeysKeymap.resolve(true, null, "C-w"))
                        && "copy-region".equals(SoulKeysKeymap.resolve(true, null, "M-w")),
                "Emacs C-w and M-w operate on the active region");
        check("universal-argument".equals(SoulKeysKeymap.resolve(true, null, "C-u"))
                        && "negative-argument".equals(SoulKeysKeymap.resolve(true, null, "M--"))
                        && "digit-argument".equals(SoulKeysKeymap.resolve(true, null, "M-4")),
                "Emacs numeric prefix arguments have their standard bindings");
        check("upcase-region".equals(SoulKeysKeymap.resolve(true, null, "C-x C-u"))
                        && "downcase-region".equals(SoulKeysKeymap.resolve(true, null, "C-x C-l"))
                        && "delete-blank-lines".equals(SoulKeysKeymap.resolve(true, null, "C-x C-o"))
                        && "transpose-lines".equals(SoulKeysKeymap.resolve(true, null, "C-x C-t")),
                "common Emacs C-x editing commands resolve to implemented operations");
        check("goto-line".equals(SoulKeysKeymap.resolve(true, null, "M-g g"))
                        && "quoted-insert".equals(SoulKeysKeymap.resolve(true, null, "C-q"))
                        && "newline".equals(SoulKeysKeymap.resolve(true, null, "C-Enter")),
                "Emacs extended navigation and insertion commands are registered");
        check("backward-paragraph".equals(SoulKeysKeymap.resolve(true, null, "M-{"))
                        && "forward-paragraph".equals(SoulKeysKeymap.resolve(true, null, "M-}"))
                        && "goto-line".equals(SoulKeysKeymap.resolve(true, null, "M-g n")),
                "Emacs paragraph navigation and goto-line aliases are registered");
        check("describe-bindings".equals(SoulKeysKeymap.resolve(true, null, "C-h b"))
                        && SoulKeysKeymap.availableBindings(true, null, "C-h").contains("C-h b"),
                "C-h b opens the active Emacs binding reference and appears in prefix hints");
        check("newline".equals(SoulKeysKeymap.resolve(true, null, "C-m"))
                        && "indent-tab".equals(SoulKeysKeymap.resolve(true, null, "C-Tab"))
                        && "indent-tab".equals(SoulKeysKeymap.resolve(true, null, "C-i")),
                "Emacs control-byte and Android soft-key aliases resolve consistently");
        for (Map.Entry<String, String> binding : SoulKeysKeymap.defaultBindings().entrySet()) {
            check(SoulKeysKeymap.commands().contains(binding.getValue()),
                    "every built-in Emacs binding must resolve to a registered command: "
                            + binding.getKey());
        }
        String nextBindings = SoulKeysKeymap.availableBindings(true, null, "C-x");
        check(nextBindings.contains("C-x C-x") && nextBindings.contains("C-x h")
                        && nextBindings.contains("C-x C-u"),
                "prefix hints are generated from the same built-in keymap as command resolution");
        java.util.Map<String, String> customBindings =
                new java.util.LinkedHashMap<String, String>();
        customBindings.put("C-b", "end-of-line");
        customBindings.put("M-q", "disabled");
        customBindings.put("C-x C-z", "yank");
        customBindings.put("C-x C-x", "disabled");
        String customPrefixHints = SoulKeysKeymap.availableBindings(
                true, customBindings, "C-x");
        check(customPrefixHints.contains("C-x C-z")
                        && !customPrefixHints.contains("C-x C-x"),
                "prefix hints reflect custom additions and hide explicitly disabled commands");
        check("end-of-line".equals(SoulKeysKeymap.resolve(true, customBindings, "C-b")),
                "custom bindings override preset commands");
        check("disabled".equals(SoulKeysKeymap.resolve(true, customBindings, "M-q")),
                "custom bindings can explicitly disable a preset");
        check("forward-word".equals(
                SoulKeysKeymap.resolve(false,
                        java.util.Collections.singletonMap("M-f", "forward-word"), "M-f")),
                "custom bindings also work with standard editing mode");
        check(SoulKeysKeymap.resolve(false, null, "C-a") == null,
                "standard editing does not silently enable Emacs defaults");
        check(!SoulKeysKeymap.isValidBinding("C-x C-s", "save-file"),
                "unknown editing actions cannot enter a keymap");

        SoulKeysProfile defaults = SoulKeysProfile.terminalDefault();
        check(defaults.getLayout() == SoulKeysModes.KeyboardLayout.TERMINAL,
                "Terminal default layout");
        check(defaults.getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                "Terminal profile must default to Readline");
        check(defaults.getKeyRadius() == 10 && defaults.getKeyGap() == 2,
                "current geometry defaults");
        check(!defaults.isSoundEnabled() && defaults.isPreviewEnabled(),
                "current sound and preview defaults");
        check("akko-lavenders".equals(defaults.getSoundPack()),
                "new profiles must use Akko Lavenders by default");

        SoulKeysProfile custom = new SoulKeysProfile(
                "developer", "  Developer  ", SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 99, 15, "amber", 99, -3, "flip", "slide",
                "impact", "soft", "razer-green", 140, true, true, false);
        SoulKeysProfile motionPresets = new SoulKeysProfile(
                "motion", "Motion", SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 10, 2,
                "ripple", "ripple", "tilt", "elastic", "gboard",
                65, false, false, true);
        check("tilt".equals(motionPresets.getPressAnimation()),
                "tilt press preset must be accepted");
        SoulKeysProfile squishPreset = new SoulKeysProfile(
                "squish", "Squish", SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 10, 2,
                "ripple", "ripple", "squish", "elastic", "gboard",
                65, false, false, true);
        check("squish".equals(squishPreset.getPressAnimation()),
                "squish press preset must be accepted");
        SoulKeysProfile complete = new SoulKeysProfile(
                "complete", "Complete", SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 32, 28, "phosphor", 12, 3,
                "cascade", "ripple", "tilt", "elastic", "gboard",
                72, true, true, true, 115, 2, 80, 125, true, 90, 24, 31, 240,
                "monospace", 120, 90, 110, 80, 125);
        SoulKeysProfile completeRestored = SoulKeysProfile.fromMap(complete.toMap());
        check("monospace".equals(completeRestored.getKeyFont())
                        && completeRestored.getKeyLabelScale() == 115
                        && completeRestored.getKeyBorderWidth() == 2
                        && completeRestored.getFunctionKeyTint() == 80
                        && completeRestored.getMotionSpeed() == 125
                        && completeRestored.getShiftSpeed() == 120
                        && completeRestored.getFnSpeed() == 90
                        && completeRestored.getPressSpeed() == 110
                        && completeRestored.getPopupSpeed() == 80
                        && completeRestored.getPressIntensity() == 125
                        && completeRestored.isReduceMotion()
                        && completeRestored.getHapticStrength() == 90
                        && completeRestored.getHapticDuration() == 24
                        && completeRestored.getPreviewSize() == 31
                        && completeRestored.getPreviewDuration() == 240,
                "complete profiles must round-trip every appearance, motion and feedback setting");

        check("Developer".equals(custom.getName()), "profile name trimming");
        check(custom.getKeyboardHeightPortraitPercent() == 45
                && custom.getKeyboardHeightLandscapePercent() == 20,
                "profile keyboard height bounds");
        check(custom.getKeyRadius() == 16 && custom.getKeyGap() == 0
                && custom.getSoundVolume() == 100, "profile numeric bounds");
        SoulKeysProfile minimumGeometry = new SoulKeysProfile(
                "minimum", "Minimum", SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 0, 99,
                "morph", "morph", "spring", "bounce", "gboard",
                65, false, false, true);
        check(minimumGeometry.getKeyRadius() == 4 && minimumGeometry.getKeyGap() == 6,
                "minimum geometry bounds must match the appearance controls");
        Map<String, String> saved = custom.toMap();
        SoulKeysProfile restored = SoulKeysProfile.fromMap(saved);
        check(restored.getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                "profile editor engine round-trip");
        check(restored.getKeyboardHeightPortraitPercent() == 45
                && restored.getKeyboardHeightLandscapePercent() == 20,
                "profile keyboard height round-trip");
        check("razer-green".equals(restored.getSoundPack()), "profile sound pack round-trip");
        check(restored.isHapticsEnabled() && !restored.isPreviewEnabled(),
                "profile boolean round-trip");
        check("phosphor".equals(SoulKeysProfile.fromMap(null).getTheme()),
                "missing profile data must use safe defaults");
        check(SoulKeysTheme.isValid("catppuccin-mocha")
                && SoulKeysTheme.isValid("tokyo-storm")
                && SoulKeysTheme.isValid("phosphor-rose")
                && SoulKeysTheme.isValid("phosphor-high-contrast")
                && SoulKeysTheme.isValid("kanagawa-dragon")
                && SoulKeysTheme.isValid("solarized-light")
                && SoulKeysTheme.isValid("github-dark")
                && SoulKeysTheme.isValid("dracula-alucard")
                && SoulKeysTheme.isValid("ayu-mirage")
                && SoulKeysTheme.isValid("material-ocean"),
                "named theme families and variants must be recognized");
        check(SoulKeysTheme.keyboardBackground("phosphor")
                        != SoulKeysTheme.background("phosphor")
                && SoulKeysTheme.keyboardBackground("catppuccin-latte")
                        != SoulKeysTheme.background("catppuccin-latte")
                && SoulKeysTheme.keyboardBackground("tokyo-night")
                        != SoulKeysTheme.background("tokyo-night")
                && SoulKeysTheme.keyboardBackground("dracula")
                        != SoulKeysTheme.background("dracula"),
                "keyboard deck must differ from normal keycaps across default, light and dark themes");
        check(!SoulKeysTheme.isValid("made-up-theme"),
                "unknown theme identifiers must be rejected");
        String customPalette = "custom:#151822,#1B1F2A,#22283A,#3A4057,"
                + "#C6CAD8,#777D99,#B8E49B";
        check(SoulKeysTheme.isValid(customPalette),
                "seven-color custom palettes must be accepted");
        check(SoulKeysTheme.background(customPalette) == 0xff151822
                        && SoulKeysTheme.functionBackground(customPalette) == 0xff1b1f2a
                        && SoulKeysTheme.pressedBackground(customPalette) == 0xff22283a
                        && SoulKeysTheme.text(customPalette, 0) == 0xff3a4057
                        && SoulKeysTheme.hint(customPalette, 0) == 0xffc6cad8
                        && SoulKeysTheme.accent(customPalette) == 0xff777d99
                        && SoulKeysTheme.cursor(customPalette, 0) == 0xffb8e49b,
                "custom palette colors must map to stable keyboard roles");
        check(!SoulKeysTheme.isValid("custom:#000000,#000000")
                        && !SoulKeysTheme.isValid("custom:#GGGGGG,#000000,#000000,#000000,#000000,#000000,#000000"),
                "malformed custom palettes must be rejected");


        String[] toneModes = {
            "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone"
        };
        for (String mode : toneModes) {
            short[] pcm = SoulKeysToneGenerator.synthesize(mode, -65, 0.65f, 22050, 1190);
            check(pcm.length == 1190, "tone sample count for " + mode);
            boolean audible = false;
            for (short sample : pcm) {
                check(sample != Short.MIN_VALUE && sample != Short.MAX_VALUE,
                        "tone must retain headroom for " + mode);
                audible |= sample != 0;
            }
            check(audible, "tone must contain audible samples for " + mode);
        }
        short[] lowerA = SoulKeysToneGenerator.synthesize("sine", 'a', 0.65f, 22050, 1190);
        short[] upperA = SoulKeysToneGenerator.synthesize("sine", 'A', 0.65f, 22050, 1190);
        short[] lowerB = SoulKeysToneGenerator.synthesize("sine", 'b', 0.65f, 22050, 1190);
        check(java.util.Arrays.equals(lowerA, upperA),
                "synthesized note must be stable across Shift state");
        check(!java.util.Arrays.equals(lowerA, lowerB),
                "adjacent letters must produce distinct synthesized notes");
        short[] silentTone = SoulKeysToneGenerator.synthesize("sine", 65, 0.0f, 22050, 1190);
        for (short sample : silentTone) {
            check(sample == 0, "zero tone volume must produce silence");
        }

        Map<String, String> malformed = new java.util.HashMap<String, String>();
        malformed.put("id", "Invalid Profile ID");
        malformed.put("name", "   ");
        malformed.put("theme", "unknown-theme");
        malformed.put("key_radius", "not-a-number");
        malformed.put("sound_volume", "999999999999999999999");
        malformed.put("sound_pack", "unknown-pack");
        malformed.put("haptics_enabled", "not-a-boolean");
        SoulKeysProfile sanitized = SoulKeysProfile.fromMap(malformed);
        check("terminal".equals(sanitized.getId()) && "Terminal".equals(sanitized.getName()),
                "malformed profile identity must use defaults");
        check("phosphor".equals(sanitized.getTheme())
                && sanitized.getKeyRadius() == 10 && sanitized.getSoundVolume() == 65
                && sanitized.getKeyboardHeightPortraitPercent() == 30,
                "malformed profile options must use defaults");
        check("akko-lavenders".equals(sanitized.getSoundPack())
                && !sanitized.isHapticsEnabled(),
                "malformed sound and haptic options must use defaults");

        boolean rejected = false;
        try {
            new SoulKeysProfile("Not A Stable ID", "Broken",
                    SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.STANDARD, 30, 30, "phosphor", 10, 2,
                    "morph", "cascade", "spring", "bounce", "akko-lavenders",
                    65, false, false, true);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "invalid profile IDs must be rejected");
        testGuidePracticeValidation();
        testEditorModeDefaults();
        testKeyboardLayoutSeparation();
        testCharacterPanelCatalog();
        testEditorOperations();
        testEmacsEngine();
        testSoulKeysInputState();
        testNormalizedInputController();
        System.out.println("SoulKeys foundation tests passed.");
    }
}
