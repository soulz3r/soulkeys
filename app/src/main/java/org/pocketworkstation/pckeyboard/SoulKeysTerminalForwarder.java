package org.pocketworkstation.pckeyboard;

/** Encodes Ctrl/Alt chords for terminal-owned editors without reading editor text. */
public final class SoulKeysTerminalForwarder {
    private SoulKeysTerminalForwarder() {
    }

    /**
     * Returns a terminal byte sequence for a supported modified key, or null
     * when the key is not in the forwarding set.
     */
    public static String encode(boolean control, boolean meta, String keyName) {
        if ((!control && !meta) || keyName == null || keyName.isEmpty()) return null;

        String navigation = encodeNavigation(control, meta, keyName);
        if (navigation != null) return navigation;

        char payload;
        if ("Backspace".equalsIgnoreCase(keyName)) {
            payload = 0x7f;
        } else if ("Delete".equalsIgnoreCase(keyName)) {
            return encodeTildeKey(control, meta, 3);
        } else if ("Insert".equalsIgnoreCase(keyName)) {
            return encodeTildeKey(control, meta, 2);
        } else if ("PageUp".equalsIgnoreCase(keyName)) {
            return encodeTildeKey(control, meta, 5);
        } else if ("PageDown".equalsIgnoreCase(keyName)) {
            return encodeTildeKey(control, meta, 6);
        } else if ("Space".equalsIgnoreCase(keyName)) {
            payload = control ? 0x00 : ' ';
        } else if ("Enter".equalsIgnoreCase(keyName)) {
            payload = '\r';
        } else if ("Tab".equalsIgnoreCase(keyName)) {
            payload = '\t';
        } else if ("Esc".equalsIgnoreCase(keyName)
                || "Escape".equalsIgnoreCase(keyName)) {
            payload = 0x1b;
        } else if (keyName.length() == 1) {
            char value = keyName.charAt(0);
            if (value < 0x20 || value > 0x7e) return null;
            payload = control ? (char) (value & 0x1f) : value;
        } else {
            String function = encodeFunctionKey(control, meta, keyName);
            if (function != null) return function;
            return null;
        }

        StringBuilder sequence = new StringBuilder(meta ? 2 : 1);
        if (meta) sequence.append((char) 0x1b);
        sequence.append(payload);
        return sequence.toString();
    }

    private static String encodeNavigation(boolean control, boolean meta, String keyName) {
        char finalByte;
        if ("Up".equalsIgnoreCase(keyName)) finalByte = 'A';
        else if ("Down".equalsIgnoreCase(keyName)) finalByte = 'B';
        else if ("Right".equalsIgnoreCase(keyName)) finalByte = 'C';
        else if ("Left".equalsIgnoreCase(keyName)) finalByte = 'D';
        else if ("Home".equalsIgnoreCase(keyName)) finalByte = 'H';
        else if ("End".equalsIgnoreCase(keyName)) finalByte = 'F';
        else return null;

        int modifier = 1 + (meta ? 2 : 0) + (control ? 4 : 0);
        return "\u001b[1;" + modifier + finalByte;
    }

    private static String encodeTildeKey(boolean control, boolean meta, int number) {
        int modifier = 1 + (meta ? 2 : 0) + (control ? 4 : 0);
        return "\u001b[" + number + ";" + modifier + "~";
    }

    private static String encodeFunctionKey(boolean control, boolean meta, String keyName) {
        if (keyName.length() < 2
                || (keyName.charAt(0) != 'F' && keyName.charAt(0) != 'f')) return null;
        int number;
        try {
            number = Integer.parseInt(keyName.substring(1));
        } catch (NumberFormatException ignored) {
            return null;
        }
        int modifier = 1 + (meta ? 2 : 0) + (control ? 4 : 0);
        if (number >= 1 && number <= 4) {
            return "\u001b[1;" + modifier + (char) ('P' + number - 1);
        }
        int code;
        switch (number) {
        case 5: code = 15; break;
        case 6: code = 17; break;
        case 7: code = 18; break;
        case 8: code = 19; break;
        case 9: code = 20; break;
        case 10: code = 21; break;
        case 11: code = 23; break;
        case 12: code = 24; break;
        default: return null;
        }
        return encodeTildeKey(control, meta, code);
    }
}
