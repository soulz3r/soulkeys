package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure, validated keymap rules. Platform key events and preference storage live in adapters.
 * This keeps bindings testable without Android and keeps the editing engine independent of layout.
 */
public final class SoulKeysKeymap {
    public static final String DISABLED = "disabled";

    private static final LinkedHashMap<String, String> COMMANDS =
            new LinkedHashMap<String, String>();
    private static final LinkedHashMap<String, String> READLINE_DEFAULTS =
            new LinkedHashMap<String, String>();

    static {
        registerCommand("beginning-of-line");
        registerCommand("end-of-line");
        registerCommand("backward-char");
        registerCommand("forward-char");
        registerCommand("previous-line");
        registerCommand("next-line");
        registerCommand("delete-char");
        registerCommand("backward-delete-char");
        registerCommand("kill-line");
        registerCommand("backward-kill-line");
        registerCommand("kill-word");
        registerCommand("backward-kill-word");
        registerCommand("yank");
        registerCommand("rotate-yank");
        registerCommand("backward-word");
        registerCommand("forward-word");
        registerCommand("transpose-chars");
        registerCommand("transpose-words");
        registerCommand("upcase-word");
        registerCommand("downcase-word");
        registerCommand("capitalize-word");
        registerCommand("keyboard-quit");
        registerCommand("set-mark");
        registerCommand("exchange-point-and-mark");
        registerCommand("select-buffer");
        registerCommand("copy-region");
        registerCommand("kill-region");
        registerCommand("beginning-of-buffer");
        registerCommand("end-of-buffer");
        registerCommand(DISABLED);

        bind("C-a", "beginning-of-line");
        bind("C-e", "end-of-line");
        bind("C-b", "backward-char");
        bind("C-f", "forward-char");
        bind("C-p", "previous-line");
        bind("C-n", "next-line");
        bind("C-d", "delete-char");
        bind("C-h", "backward-delete-char");
        bind("C-k", "kill-line");
        bind("C-u", "backward-kill-line");
        bind("C-w", "backward-kill-word");
        bind("C-y", "yank");
        bind("M-y", "rotate-yank");
        bind("C-t", "transpose-chars");
        bind("C-g", "keyboard-quit");
        bind("C-Space", "set-mark");
        bind("C-x C-x", "exchange-point-and-mark");
        bind("C-x h", "select-buffer");
        bind("C-x C-w", "kill-region");
        bind("M-b", "backward-word");
        bind("M-f", "forward-word");
        bind("M-d", "kill-word");
        bind("M-Backspace", "backward-kill-word");
        bind("M-t", "transpose-words");
        bind("M-u", "upcase-word");
        bind("M-l", "downcase-word");
        bind("M-c", "capitalize-word");
        bind("M-w", "copy-region");
        bind("M-<", "beginning-of-buffer");
        bind("M->", "end-of-buffer");
    }

    private SoulKeysKeymap() {
    }

    private static void registerCommand(String command) {
        COMMANDS.put(command, command);
    }

    private static void bind(String shortcut, String command) {
        READLINE_DEFAULTS.put(shortcut, command);
    }

    public static Set<String> commands() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(COMMANDS.keySet()));
    }

    public static Map<String, String> defaultBindings() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, String>(READLINE_DEFAULTS));
    }

    public static String normalizeCommand(String command) {
        if (command == null) return null;
        String value = command.trim().toLowerCase(Locale.ROOT);
        return COMMANDS.containsKey(value) ? value : null;
    }

    public static String normalizeShortcut(String shortcut) {
        if (shortcut == null) return null;
        String input = shortcut.trim();
        if (input.isEmpty() || input.length() > 48) return null;
        String[] chords = input.split("\\s+");
        if (chords.length > 3) return null;
        StringBuilder normalized = new StringBuilder();
        for (int i = 0; i < chords.length; i++) {
            String value = normalizeChord(chords[i], i > 0);
            if (value == null) return null;
            if (normalized.length() > 0) normalized.append(' ');
            normalized.append(value);
        }
        return normalized.toString();
    }

    private static String normalizeChord(String chord, boolean allowPlain) {
        if (chord == null || chord.isEmpty()) return null;
        String rest = chord;
        boolean control = false;
        boolean meta = false;
        while (true) {
            if (rest.regionMatches(true, 0, "Ctrl-", 0, 5)) {
                control = true;
                rest = rest.substring(5);
            } else if (rest.regionMatches(true, 0, "Meta-", 0, 5)
                    || rest.regionMatches(true, 0, "Alt-", 0, 4)) {
                meta = true;
                rest = rest.substring(rest.regionMatches(true, 0, "Meta-", 0, 5) ? 5 : 4);
            } else if (rest.length() > 2 && rest.charAt(1) == '-') {
                char modifier = Character.toUpperCase(rest.charAt(0));
                if (modifier == 'C') control = true;
                else if (modifier == 'M' || modifier == 'A') meta = true;
                else return null;
                rest = rest.substring(2);
            } else {
                break;
            }
            if (rest.isEmpty()) return null;
        }
        if (!control && !meta && !allowPlain) return null;
        if (rest.isEmpty()) return null;
        String key = normalizeKeyName(rest);
        if (key == null) return null;
        StringBuilder result = new StringBuilder();
        if (control) result.append("C-");
        if (meta) result.append("M-");
        result.append(key);
        return result.toString();
    }

    private static String normalizeKeyName(String raw) {
        if ("backspace".equalsIgnoreCase(raw) || "bs".equalsIgnoreCase(raw)) return "Backspace";
        if ("delete".equalsIgnoreCase(raw) || "del".equalsIgnoreCase(raw)) return "Delete";
        if ("space".equalsIgnoreCase(raw)) return "Space";
        if ("enter".equalsIgnoreCase(raw) || "return".equalsIgnoreCase(raw)) return "Enter";
        if ("tab".equalsIgnoreCase(raw)) return "Tab";
        if ("escape".equalsIgnoreCase(raw) || "esc".equalsIgnoreCase(raw)) return "Esc";
        if ("left".equalsIgnoreCase(raw)) return "Left";
        if ("right".equalsIgnoreCase(raw)) return "Right";
        if ("up".equalsIgnoreCase(raw)) return "Up";
        if ("down".equalsIgnoreCase(raw)) return "Down";
        if (raw.length() == 1 && !Character.isISOControl(raw.charAt(0))) {
            return String.valueOf(Character.toLowerCase(raw.charAt(0)));
        }
        return null;
    }

    public static String chord(boolean control, boolean meta, String key) {
        String normalizedKey = normalizeKeyName(key);
        if (normalizedKey == null) return null;
        if (!control && !meta) return normalizedKey;
        StringBuilder result = new StringBuilder();
        if (control) result.append("C-");
        if (meta) result.append("M-");
        result.append(normalizedKey);
        return result.toString();
    }

    public static String shortcut(boolean control, boolean meta, String key) {
        if (!control && !meta) return null;
        return chord(control, meta, key);
    }

    public static String resolve(
            boolean emacsEnabled, Map<String, String> customBindings, String shortcut) {
        String normalized = normalizeShortcut(shortcut);
        if (normalized == null) return null;
        if (customBindings != null && customBindings.containsKey(normalized)) {
            String custom = customBindings.get(normalized);
            return custom == null ? null : normalizeCommand(custom);
        }
        return emacsEnabled ? READLINE_DEFAULTS.get(normalized) : null;
    }

    public static boolean isPrefix(
            boolean emacsEnabled, Map<String, String> customBindings, String prefix) {
        String normalized = normalizeShortcut(prefix);
        if (normalized == null) return false;
        String start = normalized + " ";
        if (emacsEnabled) {
            for (String shortcut : READLINE_DEFAULTS.keySet()) {
                if (shortcut.startsWith(start)) return true;
            }
        }
        if (customBindings != null) {
            for (String shortcut : customBindings.keySet()) {
                String custom = normalizeShortcut(shortcut);
                if (custom != null && custom.startsWith(start)) return true;
            }
        }
        return false;
    }

    public static boolean isValidBinding(String shortcut, String command) {
        return normalizeShortcut(shortcut) != null && normalizeCommand(command) != null;
    }
}
