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
