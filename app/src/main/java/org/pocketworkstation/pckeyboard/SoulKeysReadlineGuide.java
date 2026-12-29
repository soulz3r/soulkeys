package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Human-readable reference generated from the active SoulKeys Readline keymap. */
public final class SoulKeysReadlineGuide {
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
        {"beginning-of-line", "Movement", "Move to the beginning of the current line.",
                "C-a moves to the first position on the line."},
        {"end-of-line", "Movement", "Move to the end of the current line.",
                "C-e moves to the last position on the line."},
        {"backward-char", "Movement", "Move one Unicode code point to the left.",
                "C-b moves left."},
        {"forward-char", "Movement", "Move one Unicode code point to the right.",
                "C-f moves right."},
        {"previous-line", "Movement", "Move to the previous visual line in the current field.",
                "C-p moves up one line rather than navigating shell history."},
        {"next-line", "Movement", "Move to the next visual line in the current field.",
                "C-n moves down one line rather than navigating shell history."},
        {"beginning-of-buffer", "Document navigation", "Move to the beginning of the available editor buffer.",
                "M-< moves to the beginning when the host exposes the buffer."},
        {"end-of-buffer", "Document navigation", "Move to the end of the available editor buffer.",
                "M-> moves to the end when the host exposes the buffer."},
        {"delete-char", "Deletion and kill ring", "Delete the character at the cursor.",
                "C-d deletes forward."},
        {"backward-delete-char", "Deletion and kill ring", "Delete the character before the cursor.",
                "C-h deletes backward."},
        {"kill-line", "Deletion and kill ring", "Delete from the cursor to the end of the current line.",
                "C-k kills to the line end."},
        {"backward-kill-line", "Deletion and kill ring", "Delete from the beginning of the current line to the cursor.",
                "C-u removes text before the cursor on the current line."},
        {"unix-word-rubout", "Deletion and kill ring", "Delete the previous word up to, but not through, the preceding whitespace boundary.",
                "C-w removes the previous whitespace-delimited word; this is not Emacs region killing."},
        {"kill-word", "Deletion and kill ring", "Delete forward through the next word.",
                "M-d kills the next word."},
        {"backward-kill-word", "Deletion and kill ring", "Delete backward through the previous word using SoulKeys word boundaries.",
                "M-Backspace kills the previous word."},
        {"yank", "Deletion and kill ring", "Insert the most recently killed text.",
                "After C-w, C-k, or C-u, C-y restores the saved text."},
        {"rotate-yank", "Deletion and kill ring", "Replace the last yank with another saved kill-ring entry.",
                "Press M-y immediately after C-y to rotate the yanked text."},
        {"backward-word", "Word movement", "Move backward to the previous word boundary.",
                "M-b moves backward by word."},
        {"forward-word", "Word movement", "Move forward to the next word boundary.",
                "M-f moves forward by word."},
        {"transpose-chars", "Text transformation", "Swap characters around the cursor.",
                "C-t transposes adjacent characters."},
        {"transpose-words", "Text transformation", "Swap adjacent words while preserving their separator.",
                "M-t transposes neighboring words."},
        {"upcase-word", "Text transformation", "Convert the next word to uppercase.",
                "M-u uppercases the next word."},
        {"downcase-word", "Text transformation", "Convert the next word to lowercase.",
                "M-l lowercases the next word."},
        {"capitalize-word", "Text transformation", "Capitalize the next word.",
                "M-c capitalizes the next word."},
        {"newline", "Insertion and selection", "Insert a newline into the current editor field.",
                "C-j or C-Enter inserts a newline."},
        {"quoted-insert", "Insertion and selection", "Insert the next printable key literally.",
                "C-q or C-v quotes the next printable key."},
        {"set-mark", "Insertion and selection", "Set a persistent selection anchor at the cursor.",
                "C-Space sets the mark."},
        {"exchange-point-and-mark", "Insertion and selection", "Exchange the current cursor and saved mark.",
                "C-x C-x exchanges point and mark."},
        {"copy-region", "Insertion and selection", "Copy the active selection or marked region.",
                "Set a mark, move the cursor, then press M-w."},
        {"isearch-backward", "Search and control", "Search backward in the current document when complete text is available.",
                "C-r starts reverse search; repeat C-r to find another match."},
        {"isearch-forward", "Search and control", "Search forward in the current document when complete text is available.",
                "C-s starts forward search."},
        {"undo", "Search and control", "Request undo from a host editor that explicitly supports it.",
                "C-_ requests undo; support depends on the host editor."},
        {"keyboard-quit", "Search and control", "Cancel a pending argument or active search.",
                "C-g cancels the current operation."},
        {"negative-argument", "Arguments", "Make the next numeric argument negative.",
                "M-- C-f moves backward one character."},
        {"digit-argument", "Arguments", "Build a numeric argument from Meta digits.",
                "M-4 C-f moves forward four characters."}
    };

    private static final Map<String, String[]> INDEX;

    static {
        LinkedHashMap<String, String[]> index = new LinkedHashMap<String, String[]>();
        for (String[] row : DOCUMENTATION) index.put(row[0], row);
        INDEX = Collections.unmodifiableMap(index);
    }

    private SoulKeysReadlineGuide() {
    }

    public static List<String> categories() {
        ArrayList<String> result = new ArrayList<String>();
        for (String[] row : DOCUMENTATION) {
            if (!result.contains(row[1])) result.add(row[1]);
        }
        return Collections.unmodifiableList(result);
    }

    public static List<Command> commands(Map<String, String> activeBindings) {
        ArrayList<Command> result = new ArrayList<Command>();
        if (activeBindings == null) return result;
        for (Map.Entry<String, String> binding : activeBindings.entrySet()) {
            String shortcut = SoulKeysKeymap.normalizeShortcut(binding.getKey());
            String name = SoulKeysKeymap.normalizeCommand(binding.getValue());
            if (shortcut == null || name == null) continue;
            String[] row = INDEX.get(name);
            if (row == null) {
                row = new String[] {name, "Custom commands",
                        "This command is not part of the built-in Readline profile.",
                        "Use the shortcut registered for this command."};
            }
            result.add(new Command(shortcut, name, row[1], row[2], row[3]));
        }
        return Collections.unmodifiableList(result);
    }

    public static boolean isComplete() {
        for (String command : SoulKeysReadlineKeymap.defaultBindings().values()) {
            if (!INDEX.containsKey(command)) return false;
        }
        return true;
    }
}
