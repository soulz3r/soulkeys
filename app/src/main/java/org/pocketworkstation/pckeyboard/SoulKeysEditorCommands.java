package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Canonical registry of commands that SoulKeys can safely execute in Android text editors. */
public final class SoulKeysEditorCommands {
    private static final Set<String> COMMANDS;

    static {
        LinkedHashSet<String> commands = new LinkedHashSet<String>();
        add(commands,
                "beginning-of-line", "end-of-line",
                "backward-char", "forward-char", "previous-line", "next-line",
                "delete-char", "backward-delete-char",
                "kill-line", "backward-kill-line", "kill-word", "backward-kill-word",
                "yank", "rotate-yank", "backward-word", "forward-word",
                "transpose-chars", "transpose-words",
                "upcase-word", "downcase-word", "capitalize-word",
                "isearch-backward", "isearch-forward",
                "undo", "redo", "keyboard-quit", "set-mark", "exchange-point-and-mark",
                "select-buffer", "copy-region", "kill-region",
                "beginning-of-buffer", "end-of-buffer",
                SoulKeysKeymap.DISABLED);
        COMMANDS = Collections.unmodifiableSet(commands);
    }

    private SoulKeysEditorCommands() {
    }

    private static void add(Set<String> commands, String... values) {
        Collections.addAll(commands, values);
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
