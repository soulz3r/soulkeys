package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Canonical registry of editing commands implemented by SoulKeys. */
public final class SoulKeysEditorCommands {
    private static final Set<String> COMMANDS;

    static {
        LinkedHashSet<String> commands = new LinkedHashSet<String>();
        Collections.addAll(commands,
                "beginning-of-line", "end-of-line",
                "backward-char", "forward-char", "previous-line", "next-line",
                "scroll-up", "scroll-down",
                "delete-char", "backward-delete-char",
                "kill-line", "backward-kill-line", "unix-word-rubout",
                "kill-word", "backward-kill-word",
                "kill-region", "copy-region", "yank", "rotate-yank",
                "backward-word", "forward-word", "transpose-chars", "transpose-words",
                "upcase-word", "downcase-word", "capitalize-word",
                "upcase-region", "downcase-region",
                "beginning-of-sentence", "end-of-sentence",
                "backward-paragraph", "forward-paragraph",
                "open-line", "newline", "newline-and-indent", "indent-tab", "quoted-insert",
                "delete-horizontal-space", "delete-indentation", "delete-blank-lines",
                "transpose-lines", "mark-word", "mark-paragraph",
                "isearch-backward", "isearch-forward", "describe-bindings",
                "undo", "redo", "keyboard-quit", "universal-argument",
                "digit-argument", "negative-argument", "goto-line",
                "set-mark", "exchange-point-and-mark", "select-buffer",
                "beginning-of-buffer", "end-of-buffer", SoulKeysKeymap.DISABLED);
        COMMANDS = Collections.unmodifiableSet(commands);
    }

    private SoulKeysEditorCommands() {
    }

    public static Set<String> all() {
        return COMMANDS;
    }

    public static String normalize(String command) {
        if (command == null) return null;
        String value = command.trim().toLowerCase(Locale.ROOT);
        return COMMANDS.contains(value) ? value : null;
    }
}
