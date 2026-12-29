package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Detailed, text-only walkthrough examples shared by the Readline and Emacs guides. */
public final class SoulKeysGuidePreview {
    public static final class Example {
        public final String detail;
        public final String before;
        public final String after;

        private Example(String detail, String before, String after) {
            this.detail = detail;
            this.before = before;
            this.after = after;
        }
    }

    private static final Map<String, Example> EXAMPLES = createExamples();

    private SoulKeysGuidePreview() {
    }

    private static Map<String, Example> createExamples() {
        LinkedHashMap<String, Example> examples = new LinkedHashMap<String, Example>();

        add(examples, "beginning-of-line",
                "Moves the insertion point to the first editable position on the current line. It does not change the text.",
                "The quick ▏brown fox", "▏The quick brown fox");
        add(examples, "end-of-line",
                "Moves the insertion point to the end of the current line, after its last character.",
                "▏The quick brown fox", "The quick brown fox▏");
        add(examples, "backward-char",
                "Moves the cursor one Unicode code point to the left. Text stays exactly where it is.",
                "The quick▏ brown fox", "The quic▏k brown fox");
        add(examples, "forward-char",
                "Moves the cursor one Unicode code point to the right without inserting or deleting anything.",
                "The quick ▏brown fox", "The quick b▏rown fox");
        add(examples, "previous-line",
                "Moves to the visual line above and tries to keep the same horizontal column.",
                "first line\nother l▏ine\nthird line", "first l▏ine\nother line\nthird line");
        add(examples, "next-line",
                "Moves to the visual line below and tries to keep the same horizontal column.",
                "first l▏ine\nother line\nthird line", "first line\nother l▏ine\nthird line");
        add(examples, "scroll-up",
                "Moves the editor view down by approximately one page. It changes the viewport, not the document text.",
                "VIEWPORT\n> line 1\n  line 2\n  line 3", "VIEWPORT\n  line 8\n> line 9\n  line 10");
        add(examples, "scroll-down",
                "Moves the editor view up by approximately one page. The cursor and document text are not rewritten.",
                "VIEWPORT\n  line 8\n> line 9\n  line 10", "VIEWPORT\n> line 1\n  line 2\n  line 3");
        add(examples, "beginning-of-buffer",
                "Moves to the beginning of the text that the host editor makes available to SoulKeys.",
                "first line\nsecond line\nlast▏ line", "▏first line\nsecond line\nlast line");
        add(examples, "end-of-buffer",
                "Moves to the end of the available editor text. Some Android fields expose only a limited surrounding-text window.",
                "▏first line\nsecond line\nlast line", "first line\nsecond line\nlast line▏");
        add(examples, "delete-char",
                "Deletes the character immediately after the cursor. It does nothing when there is no character after the cursor.",
                "The quick ▏brown fox", "The quick ▏rown fox");
        add(examples, "backward-delete-char",
                "Deletes the character immediately before the cursor. The cursor moves back with the deleted character.",
                "The quick▏ brown fox", "The quic▏ brown fox");
        add(examples, "kill-line",
                "Removes text from the cursor to the end of the current line and saves the removed text for a later yank.",
                "The quick ▏brown fox", "The quick ▏");
        add(examples, "backward-kill-line",
                "Removes text from the start of the current line up to the cursor. The removed text can be restored with yank.",
                "The quick ▏brown fox", "▏brown fox");
        add(examples, "unix-word-rubout",
                "Readline's Ctrl+W deletes the previous non-whitespace word but leaves the surrounding whitespace untouched.",
                "one two▏ three", "one ▏ three");
        add(examples, "kill-region",
                "Emacs Ctrl+W removes the active region between the mark and cursor and saves that region in the kill ring.",
                "The [quick brown]▏ fox", "The ▏ fox");
        add(examples, "copy-region",
                "Copies the active selection or marked region without removing it. The copied text becomes available to yank.",
                "The [quick brown]▏ fox", "The [quick brown]▏ fox\nKILL RING: quick brown");
        add(examples, "kill-word",
                "Deletes forward through the next word using SoulKeys word boundaries, saving the removed text in the kill ring.",
                "one ▏two three", "one ▏ three");
        add(examples, "backward-kill-word",
                "Deletes backward through the previous word using SoulKeys word boundaries, saving the removed text in the kill ring.",
                "one two▏ three", "one ▏ three");
        add(examples, "backward-word",
                "Moves the cursor to the previous word boundary. Separators are crossed as part of finding that boundary.",
                "one two▏ three", "one ▏two three");
        add(examples, "forward-word",
                "Moves the cursor forward to the next word boundary without deleting or selecting text.",
                "one ▏two three", "one two▏ three");
        add(examples, "yank",
                "Inserts the newest text in the kill ring at the cursor. Text saved by a kill or copy operation can be restored this way.",
                "The ▏ fox\nKILL RING: quick brown", "The quick brown▏ fox");
        add(examples, "rotate-yank",
                "Immediately after a yank, replaces the text just yanked with the next available kill-ring entry.",
                "The quick brown▏ fox\nLAST YANK: brown\nNEXT ENTRY: red",
                "The quick red▏ fox\nLAST YANK: red");
        add(examples, "set-mark",
                "Stores the current cursor position as an anchor without changing the text or moving point. Move point afterward to create a region.",
                "The quick ▏brown fox\nMARK: not set",
                "The quick ▏brown fox\nMARK: saved at cursor");
        add(examples, "exchange-point-and-mark",
                "Swaps the active cursor position and the saved mark. The same region remains selected, but point moves to its opposite end.",
                "The [quick brown]▏ fox", "The ▏[quick brown] fox");
        add(examples, "mark-word",
                "Sets the mark around the word at point so the word can be copied, transformed, or killed as a region.",
                "The ▏quick brown fox", "The [quick]▏ brown fox");
        add(examples, "mark-paragraph",
                "Marks the paragraph around the cursor. The exact paragraph boundary follows the text exposed by the host editor.",
                "Intro\n\n▏A paragraph of text.\nMore text.\n\nFooter", "Intro\n\n[A paragraph of text.\nMore text.]▏\n\nFooter");
        add(examples, "select-buffer",
                "Selects all text that the Android editor exposes as the current buffer. A host that exposes only a partial window may limit the selection.",
                "The quick brown fox▏", "[The quick brown fox]▏");
        add(examples, "beginning-of-sentence",
                "Moves to the beginning of the current or preceding sentence, based on punctuation and available text.",
                "First sentence. Second ▏sentence.", "First sentence. ▏Second sentence.");
        add(examples, "end-of-sentence",
                "Moves to the end of the current sentence, placing point immediately after its punctuation.",
                "First ▏sentence. Second sentence.", "First sentence.▏ Second sentence.");
        add(examples, "backward-paragraph",
                "Moves to the beginning of the current paragraph, or the preceding paragraph when point is already at its beginning.",
                "First paragraph.\n\nSecond ▏paragraph.", "First paragraph.\n\n▏Second paragraph.");
        add(examples, "forward-paragraph",
                "Moves to the beginning of the next paragraph.",
                "First ▏paragraph.\n\nSecond paragraph.", "First paragraph.\n\n▏Second paragraph.");
        add(examples, "transpose-chars",
                "Swaps the adjacent characters around point. It is a text edit, not cursor movement.",
                "The quic▏k fox", "The quikc▏ fox");
        add(examples, "transpose-words",
                "Swaps neighboring words while keeping their separator, allowing two words to be corrected without retyping them.",
                "red ▏blue green", "blue red▏ green");
        add(examples, "transpose-lines",
                "Swaps the current line with the previous line and keeps point at the same column in the moved line.",
                "first line\n▏second line", "▏second line\nfirst line");
        add(examples, "upcase-word",
                "Converts the next word to uppercase while leaving surrounding text unchanged.",
                "make ▏this bold", "make THIS▏ bold");
        add(examples, "downcase-word",
                "Converts the next word to lowercase.",
                "MAKE ▏THIS QUIET", "MAKE this▏ QUIET");
        add(examples, "capitalize-word",
                "Uppercases the first character of the next word and lowercases its remaining letters.",
                "make ▏tHIS tidy", "make This▏ tidy");
        add(examples, "upcase-region",
                "Converts every character in the active region to uppercase. The selection boundaries remain the target.",
                "make [this bold]▏ please", "make [THIS BOLD]▏ please");
        add(examples, "downcase-region",
                "Converts every character in the active region to lowercase.",
                "MAKE [THIS QUIET]▏ PLEASE", "MAKE [this quiet]▏ PLEASE");
        add(examples, "open-line",
                "Inserts a newline at point, then leaves the cursor before that newline so the new line can be filled.",
                "first ▏line", "first ▏\nline");
        add(examples, "newline",
                "Inserts a line break at the cursor. Unlike newline-and-indent, it does not request copied indentation.",
                "first▏second", "first\n▏second");
        add(examples, "newline-and-indent",
                "Inserts a line break and carries the current line's leading indentation onto the new line.",
                "    first▏second", "    first\n    ▏second");
        add(examples, "indent-tab",
                "Inserts a literal tab character when the host editor accepts it.",
                "    ▏text", "    \t▏text");
        add(examples, "quoted-insert",
                "Arms literal insertion for the next printable key. The next key, shown here as x, is inserted as text rather than interpreted as another SoulKeys shortcut.",
                "TEXT: hello▏", "TEXT: hellox▏");
        add(examples, "delete-horizontal-space",
                "Removes spaces and tabs immediately before and after point without joining separate lines.",
                "one   ▏   two", "one▏two");
        add(examples, "delete-indentation",
                "Joins the current line to the previous line, replacing the line break with the needed separator and keeping point at the join.",
                "first line\n▏second line", "first line ▏second line");
        add(examples, "delete-blank-lines",
                "Removes adjacent blank lines around point while leaving the surrounding nonblank lines in place.",
                "first line\n\n▏\n\nlast line", "first line\n▏last line");
        add(examples, "isearch-forward",
                "Starts incremental forward search. As a query is typed, the current match moves through the available document text.",
                "QUERY: fox\nThe quick brown fox jumps.", "MATCH: fox\nThe quick brown [fox] jumps.");
        add(examples, "isearch-backward",
                "Starts incremental backward search and looks for the query before the current cursor position.",
                "QUERY: fox\nfox one\nfox two▏", "MATCH: fox\n[fox] one\nfox two");
        add(examples, "undo",
                "Requests the host editor to undo its most recent edit. This only works when the Android editor exposes undo support.",
                "Text: quick brown▏", "Text: quick▏\nLAST EDIT UNDONE");
        add(examples, "redo",
                "Requests the host editor to redo an edit that was previously undone. It requires explicit host-editor support and a binding.",
                "Text: quick▏\nREDO AVAILABLE", "Text: quick brown▏");
        add(examples, "goto-line",
                "Opens a line-number prompt. Enter a line number to move the cursor to that line.",
                "PROMPT: Line number = 12", "DOCUMENT: line 12\n▏cursor at line start");
        add(examples, "universal-argument",
                "Starts an Emacs universal argument. Repeating Ctrl+U multiplies the argument by four before the next command.",
                "ARGUMENT: none", "ARGUMENT: 4 (next command repeats four times)");
        add(examples, "digit-argument",
                "Adds a digit to the pending numeric argument. For example, Meta+4 followed by Ctrl+F moves four characters.",
                "ARGUMENT: none", "ARGUMENT: 4");
        add(examples, "negative-argument",
                "Makes the next numeric argument negative. A negative movement runs in the opposite direction.",
                "ARGUMENT: 1", "ARGUMENT: -1");
        add(examples, "keyboard-quit",
                "Cancels a pending prefix, numeric argument, quoted insertion, line prompt, or active incremental search.",
                "PENDING: C-x (waiting for another key)", "PENDING: none (normal typing restored)");
        add(examples, "describe-bindings",
                "Opens the active Emacs binding reference so the current preset and custom overrides can be inspected.",
                "CURRENT STATE: editing text", "RESULT: active key bindings displayed");
        add(examples, "disabled",
                "This shortcut has been deliberately disabled by a user override. It is consumed instead of falling through to an unrelated action.",
                "BINDING STATE: disabled by user override", "RESULT: no editor command runs");

        return Collections.unmodifiableMap(examples);
    }

    private static void add(Map<String, Example> examples, String command,
            String detail, String before, String after) {
        examples.put(command, new Example(detail, before, after));
    }

    /**
     * Returns the one-based animated key-tap step for the current demo progress.
     * The key sequence occupies [0.04, 0.64] of the timeline; the final step
     * remains active while the command result is applied.
     */
    public static int activeStepNumber(int totalSteps, float progress) {
        if (totalSteps <= 0) return 0;
        if (progress <= 0.04f) return 1;
        if (progress >= 0.64f) return totalSteps;
        float keyProgress = Math.max(0.0f,
                Math.min(1.0f, (progress - 0.04f) / 0.60f));
        return Math.min(totalSteps, (int) (keyProgress * totalSteps) + 1);
    }

    public static Example unavailable(String mode) {
        String label = mode == null ? "This editing mode" : mode.trim();
        if (label.isEmpty()) label = "This editing mode";
        return new Example(label + " editing is not implemented in this milestone. "
                + "This page is an explanatory placeholder, not an executable command demo.",
                "MODE: " + label + " (not implemented)",
                "RESULT: no editing command is executed");
    }

    public static Example forCommand(String command) {
        String name = SoulKeysKeymap.normalizeCommand(command);
        Example example = EXAMPLES.get(name);
        if (example != null) return example;
        String label = name == null ? "custom command" : name.replace('-', ' ');
        return new Example("This custom binding invokes the registered command. Its behavior is defined by the command provider.",
                "BEFORE: editor is ready", "AFTER: " + label + " is invoked");
    }

    public static boolean isComplete() {
        for (String command : SoulKeysKeymap.defaultBindings().values()) {
            if (!EXAMPLES.containsKey(command)) return false;
        }
        for (String command : SoulKeysReadlineKeymap.defaultBindings().values()) {
            if (!EXAMPLES.containsKey(command)) return false;
        }
        return true;
    }
}