package org.pocketworkstation.pckeyboard;

/** Pure text-boundary operations shared by the Readline editing adapter. */
public final class SoulKeysReadline {
    private SoulKeysReadline() {
    }

    public static int charsToLineBoundary(String value, boolean backwards) {
        if (value == null || value.isEmpty()) return 0;
        int count = 0;
        if (backwards) {
            for (int i = value.length() - 1; i >= 0 && value.charAt(i) != '\n'; i--) count++;
        } else {
            for (int i = 0; i < value.length() && value.charAt(i) != '\n'; i++) count++;
        }
        return count;
    }

    public static boolean isWordCharacter(char value) {
        return Character.isLetterOrDigit(value) || value == '_' || value == '$';
    }

    public static int previousWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = value.length() - 1;
        while (i >= 0 && !isWordCharacter(value.charAt(i))) i--;
        while (i >= 0 && isWordCharacter(value.charAt(i))) i--;
        return value.length() - 1 - i;
    }

    public static int nextWordStart(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = 0;
        while (i < value.length() && !isWordCharacter(value.charAt(i))) i++;
        return i;
    }

    public static int nextWordEnd(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = nextWordStart(value);
        while (i < value.length() && isWordCharacter(value.charAt(i))) i++;
        return i;
    }

    /** UTF-16 length through the next word and its trailing separators. */
    public static int nextWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = nextWordEnd(value);
        while (i < value.length() && !isWordCharacter(value.charAt(i))) i++;
        return i;
    }

    public static int codePointLengthBeforeEnd(String value) {
        if (value == null || value.isEmpty()) return 0;
        return Character.charCount(value.codePointBefore(value.length()));
    }

    public static int codePointLengthAtStart(String value) {
        if (value == null || value.isEmpty()) return 0;
        return Character.charCount(value.codePointAt(0));
    }
}
