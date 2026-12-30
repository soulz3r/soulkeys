package org.pocketworkstation.pckeyboard;

import java.util.Locale;

/** Stable preference identity for a visible keyboard key label. */
public final class SoulKeysKeyIdentity {
    private SoulKeysKeyIdentity() { }

    public static String fromLabel(String label) {
        if (label == null || label.isEmpty()) return "key:unknown";
        if (label.startsWith("code:")) {
            try {
                return fromCode(Integer.parseInt(label.substring(5).trim()));
            } catch (NumberFormatException ignored) {
                return "key:unknown";
            }
        }
        if (label.trim().isEmpty()) return "key:space";

        String normalized = label.trim().toLowerCase(Locale.ROOT);
        if ("space".equals(normalized)) return "key:space";
        if (normalized.isEmpty()) return "key:unknown";

        boolean simple = true;
        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            if (!Character.isLetterOrDigit(codePoint)) {
                simple = false;
                break;
            }
            offset += Character.charCount(codePoint);
        }
        if (simple && normalized.length() <= 28) return "key:" + normalized;

        StringBuilder encoded = new StringBuilder("key:cp-");
        boolean first = true;
        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            if (!first) encoded.append('-');
            encoded.append(Integer.toString(codePoint, 36));
            first = false;
            offset += Character.charCount(codePoint);
        }
        if (encoded.length() <= 32) return encoded.toString();
        return "key:h" + Long.toHexString(hash64(normalized));
    }

    /** Returns the physical key class implied by a user-entered key label. */
    public static String classForLabel(String label) {
        if (label == null || label.isEmpty()) return null;
        String value = label.trim();
        if (value.isEmpty() || "space".equalsIgnoreCase(value)) return "space";
        if (value.startsWith("code:")) {
            try {
                return classForPrimaryCode(Integer.parseInt(value.substring(5).trim()));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        String normalized = value.toLowerCase(Locale.ROOT);
        if ("enter".equals(normalized) || "return".equals(normalized)
                || "done".equals(normalized) || "go".equals(normalized)
                || "send".equals(normalized) || "search".equals(normalized)
                || "delete".equals(normalized) || "backspace".equals(normalized)
                || "⌫".equals(normalized) || "↵".equals(normalized)
                || "⏎".equals(normalized)) return "action";
        if ("esc".equals(normalized) || "escape".equals(normalized)
                || "tab".equals(normalized) || "ctrl".equals(normalized)
                || "control".equals(normalized) || "alt".equals(normalized)
                || "fn".equals(normalized) || "globe".equals(normalized)
                || "settings".equals(normalized) || "←".equals(normalized)
                || "→".equals(normalized) || "↑".equals(normalized)
                || "↓".equals(normalized)) return "utility";
        if ("shift".equals(normalized) || "⇧".equals(normalized)
                || "caps".equals(normalized) || "caps lock".equals(normalized)
                || "scroll lock".equals(normalized) || "meta".equals(normalized)) return "modifier";
        if ("ins".equals(normalized) || "insert".equals(normalized)
                || "pgup".equals(normalized) || "page up".equals(normalized)
                || "pgdn".equals(normalized) || "page down".equals(normalized)
                || "◁".equals(normalized) || "▷".equals(normalized)
                || "△".equals(normalized) || "▽".equals(normalized)) return "utility";

        if (normalized.codePointCount(0, normalized.length()) == 1) {
            int codePoint = normalized.codePointAt(0);
            if (Character.isLetter(codePoint)) return "letter";
            if (!Character.isISOControl(codePoint)) return "symbol";
        }
        return null;
    }

    /**
     * Maps Hacker's Keyboard primary codes to their physical key role.
     * Special negative codes are not Unicode code points even when their numeric values
     * overlap printable characters.
     */
    public static String classForPrimaryCode(int code) {
        if (code == 32) return "space";
        if (code == 9) return "utility";
        if (code == 10 || code == 13 || code == -5 || code == -112) return "action";
        if (code == -1 || code == -115 || code == -116 || code == -117) return "modifier";
        if (code <= 0) return "utility";
        if (!Character.isValidCodePoint(code) || Character.isISOControl(code)) return null;
        return Character.isLetter(code) ? "letter" : "symbol";
    }

    /** True for physical modifier and utility keys, never merely repeatable text keys. */
    public static boolean isFunctionClass(String keyClass) {
        return "modifier".equals(keyClass) || "utility".equals(keyClass);
    }

    /** Returns a useful editable sample target for a key class. */
    public static String sampleLabelForClass(String keyClass) {
        if ("symbol".equals(keyClass)) return "@";
        if ("modifier".equals(keyClass)) return "code:-1";
        if ("space".equals(keyClass)) return "code:32";
        if ("action".equals(keyClass)) return "code:10";
        if ("utility".equals(keyClass)) return "Tab";
        return "q";
    }

    /** Returns a printable label fallback for a primary key code, or null for controls. */
    public static String labelForCode(int primaryCode) {
        if (primaryCode <= 0 || !Character.isValidCodePoint(primaryCode)
                || Character.isISOControl(primaryCode)) return null;
        return new String(Character.toChars(primaryCode));
    }

    public static String fromCode(int primaryCode) {
        return primaryCode == 0 ? "key:unknown" : "key:code-" + primaryCode;
    }

    private static long hash64(String value) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < value.length(); i++) {
            hash ^= value.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
