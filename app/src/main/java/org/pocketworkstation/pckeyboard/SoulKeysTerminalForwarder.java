package org.pocketworkstation.pckeyboard;

/** Encodes Ctrl and Meta chords for terminal-owned line editors without reading editor text. */
public final class SoulKeysTerminalForwarder {
    private SoulKeysTerminalForwarder() {
    }

    /**
     * Returns the canonical terminal byte sequence for a supported chord, or null when the
     * chord should be left to Android's normal key-event path.
     */
    public static String encode(boolean control, boolean meta, String keyName) {
        if ((!control && !meta) || keyName == null || keyName.isEmpty()) return null;

        String key = keyName.length() == 1
                ? keyName
                : keyName;
        char payload;

        if (control) {
            if (key.length() == 1) {
                char value = key.charAt(0);
                char lower = Character.toLowerCase(value);
                if (lower >= 'a' && lower <= 'z') {
                    payload = (char) (lower & 0x1f);
                } else if (value == ' ') {
                    payload = 0;
                } else if (value == '@' || value == ' ') {
                    payload = 0x00;
                } else if (value == '[') {
                    payload = 0x1b;
                } else if (value == '\\') {
                    payload = 0x1c;
                } else if (value == ']') {
                    payload = 0x1d;
                } else if (value == '^') {
                    payload = 0x1e;
                } else if (value == '_') {
                    payload = 0x1f;
                } else if (value == '?') {
                    payload = 0x7f;
                } else {
                    return null;
                }
            } else if ("Space".equalsIgnoreCase(key)) {
                payload = 0x00;
            } else if ("Backspace".equalsIgnoreCase(key)) {
                payload = 0x7f;
            } else {
                return null;
            }
        } else if ("Backspace".equalsIgnoreCase(key)) {
            payload = 0x7f;
        } else if ("Space".equalsIgnoreCase(key)) {
            payload = ' ';
        } else if (key.length() == 1 && key.charAt(0) >= 32 && key.charAt(0) <= 126) {
            payload = key.charAt(0);
        } else {
            return null;
        }

        StringBuilder sequence = new StringBuilder(meta ? 2 : 1);
        if (meta) sequence.append((char) 0x1b);
        sequence.append(payload);
        return sequence.toString();
    }
}
