package org.pocketworkstation.pckeyboard;

import java.util.Map;
import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysEmacsEngineFoundationTest {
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

    static void run() {
        testEmacsEngine();
    }
}
