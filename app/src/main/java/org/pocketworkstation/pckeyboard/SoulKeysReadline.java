package org.pocketworkstation.pckeyboard;

/** Pure Unicode-aware text operations shared by the Readline editing adapter. */
public final class SoulKeysReadline {
    private SoulKeysReadline() {
    }

    /** Returns a UTF-16 length suitable for InputConnection.deleteSurroundingText. */
    public static int charsToLineBoundary(String value, boolean backwards) {
        if (value == null || value.isEmpty()) return 0;
        if (backwards) {
            int i = value.length();
            while (i > 0 && value.charAt(i - 1) != '\n') {
                int codePoint = value.codePointBefore(i);
                i -= Character.charCount(codePoint);
            }
            return value.length() - i;
        }
        int i = 0;
        while (i < value.length() && value.charAt(i) != '\n') {
            int codePoint = value.codePointAt(i);
            i += Character.charCount(codePoint);
        }
        return i;
    }

    /** GNU Readline C-k also removes the line terminator when already at EOL. */
    public static int charsToKillLine(String value) {
        if (value == null || value.isEmpty()) return 0;
        int length = charsToLineBoundary(value, false);
        return length == 0 && value.charAt(0) == '\n' ? 1 : length;
    }

    public static boolean isWordCharacter(char value) {
        return isWordCharacter((int) value);
    }

    public static boolean isWordCharacter(int codePoint) {
        return Character.isLetterOrDigit(codePoint) || codePoint == '_' || codePoint == '$';
    }

    /** UTF-16 offset of the start of the word immediately before the cursor. */
    public static int previousWordStart(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = value.length();
        while (i > 0) {
            int codePoint = value.codePointBefore(i);
            if (isWordCharacter(codePoint)) break;
            i -= Character.charCount(codePoint);
        }
        while (i > 0) {
            int codePoint = value.codePointBefore(i);
            if (!isWordCharacter(codePoint)) break;
            i -= Character.charCount(codePoint);
        }
        return i;
    }

    /** UTF-16 offset just after the word immediately before the cursor. */
    public static int previousWordEnd(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = value.length();
        while (i > 0) {
            int codePoint = value.codePointBefore(i);
            if (isWordCharacter(codePoint)) break;
            i -= Character.charCount(codePoint);
        }
        return i;
    }

    /** UTF-16 length through the previous word and any trailing separators. */
    public static int previousWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        return value.length() - previousWordStart(value);
    }

    /** UTF-16 offset of the next word, skipping leading separators. */
    public static int nextWordStart(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = 0;
        while (i < value.length()) {
            int codePoint = value.codePointAt(i);
            if (isWordCharacter(codePoint)) break;
            i += Character.charCount(codePoint);
        }
        return i;
    }

    /** UTF-16 offset immediately after the next word. */
    public static int nextWordEnd(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = nextWordStart(value);
        while (i < value.length()) {
            int codePoint = value.codePointAt(i);
            if (!isWordCharacter(codePoint)) break;
            i += Character.charCount(codePoint);
        }
        return i;
    }

    /** UTF-16 length through the next word and its trailing separators. */
    public static int nextWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        int i = nextWordEnd(value);
        while (i < value.length()) {
            int codePoint = value.codePointAt(i);
            if (isWordCharacter(codePoint)) break;
            i += Character.charCount(codePoint);
        }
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

    public static String removeLastCodePoint(String value) {
        if (value == null || value.isEmpty()) return "";
        return value.substring(0, value.length() - codePointLengthBeforeEnd(value));
    }

    /** Finds a case-insensitive match without splitting surrogate pairs. */
    public static int findMatch(String text, String query, int fromIndex, boolean backwards) {
        if (text == null || query == null || query.isEmpty() || query.length() > text.length()) {
            return -1;
        }
        if (backwards) {
            int candidate = Math.min(fromIndex - query.length(), text.length() - query.length());
            for (int i = candidate; i >= 0; i--) {
                if (text.regionMatches(true, i, query, 0, query.length())) return i;
            }
            return -1;
        }
        int candidate = Math.max(0, fromIndex);
        for (int i = candidate; i <= text.length() - query.length(); i++) {
            if (text.regionMatches(true, i, query, 0, query.length())) return i;
        }
        return -1;
    }
}
