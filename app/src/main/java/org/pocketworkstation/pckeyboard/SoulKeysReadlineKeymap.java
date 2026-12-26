package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Built-in SoulKeys Readline-style line-editing bindings. */
public final class SoulKeysReadlineKeymap {
    private static final LinkedHashMap<String, String> DEFAULTS =
            new LinkedHashMap<String, String>();

    static {
        bind("C-a", "beginning-of-line");
        bind("C-b", "backward-char");
        bind("C-d", "delete-char");
        bind("C-e", "end-of-line");
        bind("C-f", "forward-char");
        bind("C-g", "keyboard-quit");
        bind("C-h", "backward-delete-char");
        bind("C-j", "newline");
        bind("C-Enter", "newline");
        bind("C-k", "kill-line");
        bind("C-n", "next-line");
        bind("C-p", "previous-line");
        bind("C-q", "quoted-insert");
        bind("C-r", "isearch-backward");
        bind("C-s", "isearch-forward");
        bind("C-t", "transpose-chars");
        bind("C-u", "backward-kill-line");
        bind("C-v", "quoted-insert");
        bind("C-w", "unix-word-rubout");
        bind("C-y", "yank");
        bind("C-_", "undo");
        bind("C-Space", "set-mark");
        bind("C-@", "set-mark");
        bind("C-x C-x", "exchange-point-and-mark");

        bind("M-b", "backward-word");
        bind("M-c", "capitalize-word");
        bind("M-d", "kill-word");
        bind("M-f", "forward-word");
        bind("M-Backspace", "backward-kill-word");
        bind("M-l", "downcase-word");
        bind("M-t", "transpose-words");
        bind("M-u", "upcase-word");
        bind("M-w", "copy-region");
        bind("M-y", "rotate-yank");
        bind("M-<", "beginning-of-buffer");
        bind("M->", "end-of-buffer");
        bind("M--", "negative-argument");
        for (int digit = 0; digit <= 9; digit++) {
            bind("M-" + digit, "digit-argument");
        }
    }

    private SoulKeysReadlineKeymap() {
    }

    private static void bind(String shortcut, String command) {
        DEFAULTS.put(shortcut, command);
    }

    public static Map<String, String> defaultBindings() {
        return Collections.unmodifiableMap(
                new LinkedHashMap<String, String>(DEFAULTS));
    }
}
