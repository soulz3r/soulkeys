package org.pocketworkstation.pckeyboard;

/** Cross-profile learning notes. Similarity is semantic, never inferred from key spelling. */
public final class SoulKeysGuideCurriculum {
    private SoulKeysGuideCurriculum() { }

    public static String readlineRelation(String emacsCommand) {
        if (emacsCommand == null) return "";
        switch (emacsCommand) {
            case "beginning-of-line":
                return "Readline: C-a. Same action and shortcut.";
            case "end-of-line":
                return "Readline: C-e. Same action and shortcut.";
            case "backward-char":
                return "Readline: C-b. Same action and shortcut.";
            case "forward-char":
                return "Readline: C-f. Same action and shortcut.";
            case "previous-line":
                return "Readline: C-p. Same action and shortcut.";
            case "next-line":
                return "Readline: C-n. Same action and shortcut.";
            case "kill-line":
                return "Readline: C-k. Similar line-kill behavior; the exact line-ending edge case follows each profile's contract.";
            case "yank":
                return "Readline: C-y. Both insert the newest saved kill.";
            case "backward-word":
                return "Readline: M-b. Both move to the previous word boundary.";
            case "forward-word":
                return "Readline: M-f. Both move to the next word boundary.";
            case "kill-word":
                return "Readline: M-d. Both kill the next word.";
            case "backward-kill-word":
                return "Readline: M-Backspace. Both kill the previous word.";
            case "isearch-forward":
                return "Readline: C-s. Both start forward incremental search when the host supports it.";
            case "isearch-backward":
                return "Readline: C-r. Both start backward incremental search when the host supports it.";
            case "beginning-of-buffer":
                return "Readline: M-<. Both move to the beginning of the available buffer.";
            case "end-of-buffer":
                return "Readline: M->. Both move to the end of the available buffer.";
            case "kill-region":
                return "Readline difference: C-w is unix-word-rubout (delete backward to whitespace). Emacs C-w kills the active mark-to-point region. They are NOT equivalent.";
            case "universal-argument":
                return "Readline difference: C-u is unix-line-discard. Emacs C-u starts a numeric argument. Same key, completely different action.";
            case "copy-region":
                return "Readline has no direct default equivalent for copying the active Emacs region into the kill ring.";
            case "rotate-yank":
                return "Readline has no direct default equivalent for Emacs M-y yank rotation.";
            case "set-mark":
            case "exchange-point-and-mark":
            case "mark-word":
            case "mark-paragraph":
            case "select-buffer":
                return "Readline has no direct default equivalent for Emacs mark and region selection.";
            default:
                return "Readline comparison: no direct equivalent is documented for this command. The Readline profile remains a separate command set.";
        }
    }

    public static String emacsRelation(String readlineCommand) {
        if (readlineCommand == null) return "";
        switch (readlineCommand) {
            case "beginning-of-line": return "Emacs: C-a. Same action and shortcut.";
            case "end-of-line": return "Emacs: C-e. Same action and shortcut.";
            case "backward-char": return "Emacs: C-b. Same action and shortcut.";
            case "forward-char": return "Emacs: C-f. Same action and shortcut.";
            case "previous-line": return "Emacs: C-p. Same action and shortcut.";
            case "next-line": return "Emacs: C-n. Same action and shortcut.";
            case "kill-line": return "Emacs: C-k. Similar line-kill behavior; check the line-ending details.";
            case "yank": return "Emacs: C-y. Both insert the newest saved kill.";
            case "backward-word": return "Emacs: M-b. Same word-navigation intent.";
            case "forward-word": return "Emacs: M-f. Same word-navigation intent.";
            case "kill-word": return "Emacs: M-d. Same forward word-kill intent.";
            case "backward-kill-word": return "Emacs: M-Backspace. Same backward word-kill intent.";
            case "isearch-forward": return "Emacs: C-s. Both start forward incremental search when supported.";
            case "isearch-backward": return "Emacs: C-r. Both start backward incremental search when supported.";
            case "beginning-of-buffer": return "Emacs: M-<. Same buffer-start intent.";
            case "end-of-buffer": return "Emacs: M->. Same buffer-end intent.";
            case "unix-word-rubout":
                return "Emacs difference: C-w kills the active mark-to-point region. Readline C-w deletes backward to whitespace. Same shortcut, different operation.";
            case "unix-line-discard":
                return "Emacs difference: C-u starts a numeric argument. Readline C-u discards text back to the start of the line. Same shortcut, different operation.";
            default:
                return "Emacs comparison: no direct equivalent is documented for this Readline command.";
        }
    }

    public static String vimStatus() {
        return "Vim tutorial framework is shared, but Vim editing is not implemented yet. This lesson must not imply that Vim commands execute.";
    }
}
