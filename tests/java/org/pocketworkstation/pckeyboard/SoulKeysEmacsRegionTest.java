package org.pocketworkstation.pckeyboard;

import java.util.List;

/** Region behavior checks for the Emacs command executor. */
final class SoulKeysEmacsRegionTest extends SoulKeysEmacsCommandExecutorTestSupport {
static void testMarkRegionAndKillRing() {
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

static void testMarkWordAndParagraph() {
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

static void testMarkExchangeRegionAndBuffer() {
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

static void testKillWordsAndYankRotation() {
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

static void testMarkFallbackAndWordTransformations() {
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

static void testMarkSurvivesRejectedEditorOperations() {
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

    static void run() {
        testMarkRegionAndKillRing();
        testMarkWordAndParagraph();
        testMarkExchangeRegionAndBuffer();
        testKillWordsAndYankRotation();
        testMarkFallbackAndWordTransformations();
        testMarkSurvivesRejectedEditorOperations();
    }
}
