package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Human-readable Emacs command reference. Shortcut strings are always taken
 * from the active binding map; this class owns explanations, not keymap data.
 */
public final class SoulKeysEmacsGuide {
    public static final class Command {
        public final String shortcut;
        public final String name;
        public final String category;
        public final String description;
        public final String example;

        private Command(String shortcut, String name, String category,
                String description, String example) {
            this.shortcut = shortcut;
            this.name = name;
            this.category = category;
            this.description = description;
            this.example = example;
        }
    }

    private static final String[][] DOCUMENTATION = {
        {"beginning-of-line", "Movement", "Move to the first position on the current line.",
                "C-a moves to the line start."},
        {"end-of-line", "Movement", "Move to the end of the current line.",
                "C-e moves to the line end."},
        {"backward-char", "Movement", "Move one character to the left.",
                "C-b moves left; a numeric argument repeats the movement."},
        {"forward-char", "Movement", "Move one character to the right.",
                "C-f moves right."},
        {"previous-line", "Movement", "Move to the visually corresponding position on the previous line.",
                "C-p moves up one line."},
        {"next-line", "Movement", "Move to the visually corresponding position on the next line.",
                "C-n moves down one line."},
        {"scroll-up", "Movement", "Move down by a page-sized amount.",
                "C-v requests a page down."},
        {"scroll-down", "Movement", "Move up by a page-sized amount.",
                "M-v requests a page up."},
        {"backward-word", "Word movement", "Move backward across the previous word and separators.",
                "M-b moves to the beginning of the previous word."},
        {"forward-word", "Word movement", "Move forward across the next word and separators.",
                "M-f moves to the next word boundary."},
        {"beginning-of-sentence", "Word movement", "Move to the beginning of the current or previous sentence.",
                "M-a moves to a sentence start."},
        {"end-of-sentence", "Word movement", "Move to the end of the current sentence.",
                "M-e moves to a sentence end."},
        {"backward-paragraph", "Word movement", "Move to the beginning of the current paragraph, or the previous paragraph when already at its beginning.",
                "M-{ moves backward by paragraph."},
        {"forward-paragraph", "Word movement", "Move to the beginning of the next paragraph.",
                "M-} moves forward by paragraph."},
        {"beginning-of-buffer", "Document navigation", "Move to the beginning of the editor buffer.",
                "M-< moves to the beginning."},
        {"end-of-buffer", "Document navigation", "Move to the end of the editor buffer.",
                "M-> moves to the end."},
        {"goto-line", "Document navigation", "Enter a line number and move to that line.",
                "M-g g, enter a line number, then press Enter."},
        {"set-mark", "Selection and regions", "Set the mark at the current cursor position.",
                "C-Space sets the anchor; move the cursor and use C-w to kill the region."},
        {"mark-word", "Selection and regions", "Select the word around the cursor using the mark.",
                "M-@ marks the current word."},
        {"mark-paragraph", "Selection and regions", "Mark the current paragraph.",
                "M-h sets a paragraph region."},
        {"exchange-point-and-mark", "Selection and regions", "Exchange the cursor position and saved mark.",
                "C-Space, move, then C-x C-x to exchange point and mark."},
        {"select-buffer", "Selection and regions", "Select the entire text exposed by the editor.",
                "C-x h selects the current field when the host exposes its complete text."},
        {"kill-region", "Kill ring and deletion", "Delete the active selection or the region between mark and point, saving it in the kill ring.",
                "Set a mark with C-Space, move, then press C-w. C-w is not backward-word deletion."},
        {"copy-region", "Kill ring and deletion", "Copy the active selection or marked region into the kill ring.",
                "Select text, then press M-w."},
        {"kill-line", "Kill ring and deletion", "Delete text to the end of the line, or the requested number of lines.",
                "C-k kills to the line end; C-u C-k repeats by four lines."},
        {"kill-word", "Kill ring and deletion", "Delete forward through a word.",
                "M-d kills the next word."},
        {"backward-kill-word", "Kill ring and deletion", "Delete backward through a word.",
                "M-Backspace kills the previous word."},
        {"delete-char", "Kill ring and deletion", "Delete the character at point.",
                "C-d deletes forward; a negative argument deletes backward."},
        {"backward-delete-char", "Kill ring and deletion", "Delete the character before point.",
                "C-Backspace deletes backward."},
        {"yank", "Kill ring and deletion", "Insert the most recently killed or copied text.",
                "After C-w or M-w, press C-y to insert the saved text."},
        {"rotate-yank", "Kill ring and deletion", "Replace the most recent yank with the next available kill-ring entry.",
                "Press M-y immediately after C-y to cycle the saved text."},
        {"isearch-forward", "Search and history", "Search forward incrementally as characters are entered.",
                "C-s, type a search term, press C-s for the next match, Enter to finish, or C-g to cancel."},
        {"isearch-backward", "Search and history", "Search backward incrementally as characters are entered.",
                "C-r starts reverse search."},
        {"undo", "Search and history", "Request undo from an editor that explicitly advertises undo support.",
                "C-/ or C-_; support depends on the Android editor."},
        {"redo", "Search and history", "Request redo from an editor that explicitly advertises redo support.",
                "Available only when a custom binding maps to redo and the host advertises support."},
        {"transpose-chars", "Text transformation", "Swap adjacent characters around point.",
                "C-t transposes the character before point with the next character."},
        {"transpose-words", "Text transformation", "Swap adjacent words while preserving their separator.",
                "M-t transposes the neighboring words."},
        {"upcase-word", "Text transformation", "Convert the next word to uppercase.",
                "M-u converts the next word to uppercase."},
        {"downcase-word", "Text transformation", "Convert the next word to lowercase.",
                "M-l converts the next word to lowercase."},
        {"capitalize-word", "Text transformation", "Capitalize the next word and lowercase its remaining letters.",
                "M-c capitalizes the next word."},
        {"upcase-region", "Text transformation", "Convert the active region to uppercase.",
                "Set a region, then C-x C-u."},
        {"downcase-region", "Text transformation", "Convert the active region to lowercase.",
                "Set a region, then C-x C-l."},
        {"open-line", "Insertion and formatting", "Insert a newline before point and leave point on the original line.",
                "C-o opens a line without moving text to the next line."},
        {"newline", "Insertion and formatting", "Insert a newline.",
                "C-Enter inserts a newline."},
        {"newline-and-indent", "Insertion and formatting", "Insert a newline and copy the current line's leading indentation.",
                "C-j inserts a newline with the current indentation."},
        {"indent-tab", "Insertion and formatting", "Insert a tab character.",
                "C-Tab inserts a tab."},
        {"quoted-insert", "Insertion and formatting", "Insert the next printable character literally.",
                "C-q arms quoted insertion; press the character to insert."},
        {"delete-horizontal-space", "Insertion and formatting", "Delete spaces and tabs immediately around point.",
                "M-\\ removes surrounding horizontal whitespace."},
        {"delete-indentation", "Insertion and formatting", "Join the current line to the previous line.",
                "M-^ joins with the previous line."},
        {"delete-blank-lines", "Insertion and formatting", "Remove adjacent blank lines around point.",
                "C-x C-o removes nearby blank lines."},
        {"transpose-lines", "Insertion and formatting", "Swap the current line with the previous line.",
                "C-x C-t transposes the current and previous lines."},
        {"universal-argument", "Arguments and control", "Begin or multiply a universal numeric argument.",
                "C-u supplies an argument; repeated C-u multiplies its value by four."},
        {"digit-argument", "Arguments and control", "Build a numeric argument from digits.",
                "M-4 C-f moves forward four characters."},
        {"negative-argument", "Arguments and control", "Negate the current numeric argument.",
                "M-- C-f moves backward one character."},
        {"keyboard-quit", "Arguments and control", "Cancel a pending prefix, argument, quote, or active incremental search.",
                "C-g cancels the active Emacs operation."},
        {"describe-bindings", "Arguments and control", "Show the active Emacs key bindings, including user overrides.",
                "C-h b opens the binding reference."},
        {"disabled", "Custom commands", "This shortcut has been intentionally disabled by a user override.",
                "Remove the disabled override to restore the built-in binding."}
    };

    private static final Map<String, String[]> INDEX;

    static {
        LinkedHashMap<String, String[]> index = new LinkedHashMap<String, String[]>();
        for (String[] row : DOCUMENTATION) {
            index.put(row[0], row);
        }
        INDEX = Collections.unmodifiableMap(index);
    }

    private SoulKeysEmacsGuide() {
    }

    public static List<String> categories() {
        ArrayList<String> result = new ArrayList<String>();
        for (String[] row : DOCUMENTATION) {
            if (!result.contains(row[1])) result.add(row[1]);
        }
        if (!result.contains("Custom commands")) result.add("Custom commands");
        return Collections.unmodifiableList(result);
    }

    public static List<Command> commands(Map<String, String> activeBindings) {
        ArrayList<Command> result = new ArrayList<Command>();
        if (activeBindings == null) return result;
        for (Map.Entry<String, String> binding : activeBindings.entrySet()) {
            String shortcut = SoulKeysKeymap.normalizeShortcut(binding.getKey());
            String name = SoulKeysKeymap.DISABLED.equalsIgnoreCase(binding.getValue())
                    ? SoulKeysKeymap.DISABLED
                    : SoulKeysKeymap.normalizeCommand(binding.getValue());
            if (shortcut == null || name == null) continue;
            String[] row = INDEX.get(name);
            if (row == null) {
                row = new String[] {name, "Custom commands",
                        "This registered command is available through a custom key binding.",
                        "Use the assigned shortcut to run this command."};
            }
            result.add(new Command(shortcut, name, row[1], row[2], row[3]));
        }
        return Collections.unmodifiableList(result);
    }

    public static boolean hasDocumentation(String command) {
        String normalized = SoulKeysKeymap.normalizeCommand(command);
        return INDEX.containsKey(normalized);
    }

    public static boolean isComplete() {
        for (String command : SoulKeysKeymap.defaultBindings().values()) {
            if (!SoulKeysKeymap.DISABLED.equals(command) && !hasDocumentation(command)) return false;
        }
        return true;
    }
}
