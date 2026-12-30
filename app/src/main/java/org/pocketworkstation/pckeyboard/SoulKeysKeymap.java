package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure, validated Emacs keymap rules. Android-specific execution stays in LatinIME.
 * Unsupported desktop-only actions are deliberately not registered.
 */
public final class SoulKeysKeymap {
    public static final String DISABLED = "disabled";
    public static final long PREFIX_TIMEOUT_MS = 1500L;

    private static final LinkedHashMap<String, String> EMACS_DEFAULTS =
            new LinkedHashMap<String, String>();
    private static final Set<String> PREFIX_ROOTS;

    static {
        LinkedHashSet<String> roots = new LinkedHashSet<String>();
        roots.add("C-x");
        roots.add("C-c");
        roots.add("C-h");
        roots.add("M-g");
        PREFIX_ROOTS = Collections.unmodifiableSet(roots);

        bind("C-a", "beginning-of-line");
        bind("C-e", "end-of-line");
        bind("C-b", "backward-char");
        bind("C-f", "forward-char");
        bind("C-p", "previous-line");
        bind("C-n", "next-line");
        bind("C-v", "scroll-up");
        bind("M-v", "scroll-down");
        bind("C-d", "delete-char");
        bind("C-Backspace", "backward-delete-char");
        bind("C-k", "kill-line");
        bind("C-u", "universal-argument");
        bind("C-w", "kill-region");
        bind("C-y", "yank");
        bind("M-y", "rotate-yank");
        bind("C-t", "transpose-chars");
        bind("C-g", "keyboard-quit");
        bind("C-r", "isearch-backward");
        bind("C-s", "isearch-forward");
        bind("C-/", "undo");
        bind("C-_", "undo");
        bind("C-?", "undo");
        bind("C-Space", "set-mark");
        bind("C-@", "set-mark");
        bind("C-o", "open-line");
        bind("C-j", "newline-and-indent");
        bind("C-Enter", "newline");
        bind("C-Tab", "indent-tab");
        bind("C-q", "quoted-insert");

        bind("M-b", "backward-word");
        bind("M-f", "forward-word");
        bind("M-d", "kill-word");
        bind("M-Backspace", "backward-kill-word");
        bind("M-t", "transpose-words");
        bind("M-u", "upcase-word");
        bind("M-l", "downcase-word");
        bind("M-c", "capitalize-word");
        bind("M-w", "copy-region");
        bind("M-@", "mark-word");
        bind("M-h", "mark-paragraph");
        bind("M-a", "beginning-of-sentence");
        bind("M-e", "end-of-sentence");
        bind("M-{", "backward-paragraph");
        bind("M-}", "forward-paragraph");
        bind("M-\\", "delete-horizontal-space");
        bind("M-^", "delete-indentation");
        bind("M-<", "beginning-of-buffer");
        bind("M->", "end-of-buffer");
        bind("M--", "negative-argument");
        for (int digit = 0; digit <= 9; digit++) {
            bind("M-" + digit, "digit-argument");
        }

        bind("C-x C-x", "exchange-point-and-mark");
        bind("C-x h", "select-buffer");
        bind("C-x u", "undo");
        bind("C-x C-_", "undo");
        bind("C-x C-/", "undo");
        bind("C-x C-u", "upcase-region");
        bind("C-x C-l", "downcase-region");
        bind("C-x C-o", "delete-blank-lines");
        bind("C-x C-t", "transpose-lines");

        bind("C-h b", "describe-bindings");
        bind("M-g g", "goto-line");
        bind("M-g M-g", "goto-line");
        bind("M-g n", "goto-line");
    }

    private SoulKeysKeymap() {
    }

    private static void bind(String shortcut, String command) {
        EMACS_DEFAULTS.put(shortcut, command);
    }

    public static Set<String> commands() {
        return SoulKeysEditorCommands.all();
    }

    public static Map<String, String> defaultBindings() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, String>(EMACS_DEFAULTS));
    }

    public static String normalizeCommand(String command) {
        if (command != null && DISABLED.equalsIgnoreCase(command.trim())) return DISABLED;
        return SoulKeysEditorCommands.normalize(command);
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
                if (control) return null;
                control = true;
                rest = rest.substring(5);
            } else if (rest.regionMatches(true, 0, "Meta-", 0, 5)
                    || rest.regionMatches(true, 0, "Alt-", 0, 4)) {
                if (meta) return null;
                meta = true;
                rest = rest.substring(rest.regionMatches(true, 0, "Meta-", 0, 5) ? 5 : 4);
            } else if (rest.length() > 2 && rest.charAt(1) == '-') {
                char modifier = Character.toUpperCase(rest.charAt(0));
                if (modifier == 'C') {
                    if (control) return null;
                    control = true;
                } else if (modifier == 'M' || modifier == 'A') {
                    if (meta) return null;
                    meta = true;
                } else return null;
                rest = rest.substring(2);
            } else {
                break;
            }
            if (rest.isEmpty()) return null;
        }
        if (!control && !meta && !allowPlain) return null;
        if (rest.isEmpty()) return null;
        if (control && "m".equalsIgnoreCase(rest)) rest = "Enter";
        else if (control && "i".equalsIgnoreCase(rest)) rest = "Tab";
        String key = normalizeKeyName(rest);
        if (key == null) return null;
        StringBuilder result = new StringBuilder();
        if (control) result.append("C-");
        if (meta) result.append("M-");
        result.append(key);
        return result.toString();
    }

    private static String normalizeKeyName(String raw) {
        if (raw == null || raw.isEmpty()) return null;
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
        if ("home".equalsIgnoreCase(raw)) return "Home";
        if ("end".equalsIgnoreCase(raw)) return "End";
        if ("pageup".equalsIgnoreCase(raw) || "page-up".equalsIgnoreCase(raw)) return "PageUp";
        if ("pagedown".equalsIgnoreCase(raw) || "page-down".equalsIgnoreCase(raw)) return "PageDown";
        if ("insert".equalsIgnoreCase(raw) || "ins".equalsIgnoreCase(raw)) return "Insert";
        int codePoint = raw.codePointAt(0);
        if (Character.charCount(codePoint) == raw.length()
                && !Character.isISOControl(codePoint)
                && !Character.isWhitespace(codePoint)
                && (codePoint < Character.MIN_SURROGATE
                        || codePoint > Character.MAX_SURROGATE)) {
            return new String(Character.toChars(Character.toLowerCase(codePoint)));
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
        return resolve(emacsEnabled ? EMACS_DEFAULTS
                        : Collections.<String, String>emptyMap(),
                customBindings, shortcut);
    }

    public static String resolve(Map<String, String> presetBindings,
            Map<String, String> customBindings, String shortcut) {
        String normalized = normalizeShortcut(shortcut);
        if (normalized == null) return null;
        if (customBindings != null && customBindings.containsKey(normalized)) {
            String custom = customBindings.get(normalized);
            return custom == null ? null : normalizeCommand(custom);
        }
        if (presetBindings == null) return null;
        return normalizeCommand(presetBindings.get(normalized));
    }

    public static boolean isPrefix(
            boolean emacsEnabled, Map<String, String> customBindings, String prefix) {
        return isPrefix(emacsEnabled ? EMACS_DEFAULTS
                        : Collections.<String, String>emptyMap(),
                customBindings, prefix);
    }

    public static boolean isPrefix(Map<String, String> presetBindings,
            Map<String, String> customBindings, String prefix) {
        String normalized = normalizeShortcut(prefix);
        if (normalized == null) return false;
        String start = normalized + " ";
        if (presetBindings != null) {
            for (String shortcut : presetBindings.keySet()) {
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

    /** Returns visible, actionable next chords from the same map used by resolve(). */
    public static String availableBindings(
            boolean emacsEnabled, Map<String, String> customBindings, String prefix) {
        return availableBindings(emacsEnabled ? EMACS_DEFAULTS
                : Collections.<String, String>emptyMap(), customBindings, prefix);
    }

    public static String availableBindings(Map<String, String> presetBindings,
            Map<String, String> customBindings, String prefix) {
        String normalized = normalizeShortcut(prefix);
        if (normalized == null) return "";
        LinkedHashMap<String, String> effective = new LinkedHashMap<String, String>();
        if (presetBindings != null) effective.putAll(presetBindings);
        if (customBindings != null) {
            for (Map.Entry<String, String> entry : customBindings.entrySet()) {
                String key = normalizeShortcut(entry.getKey());
                String value = normalizeCommand(entry.getValue());
                if (key != null && value != null) effective.put(key, value);
            }
        }
        String start = normalized + " ";
        StringBuilder result = new StringBuilder();
        int shown = 0;
        for (Map.Entry<String, String> entry : effective.entrySet()) {
            if (!entry.getKey().startsWith(start)) continue;
            if (DISABLED.equals(entry.getValue())) continue;
            if (shown == 9) break;
            if (result.length() > 0) result.append("  ·  ");
            result.append(entry.getKey());
            shown++;
        }
        return result.toString();
    }

    public static String bindingLabel(String command) {
        if ("exchange-point-and-mark".equals(command)) return "Mark";
        if ("select-buffer".equals(command)) return "Mark all";
        if ("upcase-region".equals(command)) return "Upper";
        if ("downcase-region".equals(command)) return "Lower";
        if ("delete-blank-lines".equals(command)) return "Blanks";
        if ("transpose-lines".equals(command)) return "Transpose";
        if ("undo".equals(command)) return "Undo";
        if ("goto-line".equals(command)) return "Line";
        return command == null ? "" : command.replace('-', ' ');
    }

    /**
     * Returns a conflict description when a binding shadows or is shadowed by a prefix.
     * Exact matches are allowed so users can intentionally override preset commands.
     */
    public static String bindingConflict(Map<String, String> customBindings, String shortcut) {
        String normalized = normalizeShortcut(shortcut);
        if (normalized == null) return "Invalid shortcut";
        if (PREFIX_ROOTS.contains(normalized)) {
            return normalized + " is a prefix key and cannot also be a command";
        }
        for (String existing : EMACS_DEFAULTS.keySet()) {
            String conflict = prefixConflict(normalized, existing);
            if (conflict != null) return conflict;
        }
        if (customBindings != null) {
            for (String raw : customBindings.keySet()) {
                String existing = normalizeShortcut(raw);
                if (existing == null || existing.equals(normalized)) continue;
                String conflict = prefixConflict(normalized, existing);
                if (conflict != null) return conflict;
            }
        }
        return null;
    }

    private static String prefixConflict(String candidate, String existing) {
        if (candidate.equals(existing)) return null;
        if (candidate.startsWith(existing + " ")) {
            return existing + " is already a complete binding and cannot be used as a prefix";
        }
        if (existing.startsWith(candidate + " ")) {
            return candidate + " is already a prefix and cannot be assigned directly";
        }
        return null;
    }

    public static boolean isValidBinding(String shortcut, String command) {
        String normalized = normalizeShortcut(shortcut);
        return normalized != null && normalizeCommand(command) != null
                && bindingConflict(null, normalized) == null;
    }
}
