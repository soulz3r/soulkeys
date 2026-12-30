package org.pocketworkstation.pckeyboard;

/** Extracts the completed word immediately before a cursor boundary. */
final class SoulKeysModeLineSuggestionContext {
    static final int MAX_CONTEXT_CHARACTERS = 256;

    private SoulKeysModeLineSuggestionContext() {
    }

    static String previousWord(CharSequence beforeCursor,
            String wordSeparators, String sentenceSeparators) {
        if (beforeCursor == null || beforeCursor.length() == 0) return "";
        int end = beforeCursor.length();
        while (end > 0 && isSeparator(
                beforeCursor.charAt(end - 1), wordSeparators, sentenceSeparators)) {
            end--;
        }
        if (end == 0) return "";
        int start = end;
        while (start > 0 && !isSeparator(
                beforeCursor.charAt(start - 1), wordSeparators, sentenceSeparators)) {
            start--;
        }
        if (start == end || (start == 0
                && beforeCursor.length() >= MAX_CONTEXT_CHARACTERS)) return "";
        return beforeCursor.subSequence(start, end).toString();
    }

    /** True when the cursor follows sentence-ending punctuation and optional closing marks. */
    static boolean endsAtSentenceBoundary(
            CharSequence beforeCursor, String sentenceSeparators) {
        if (beforeCursor == null || sentenceSeparators == null
                || sentenceSeparators.isEmpty()) return false;
        int end = beforeCursor.length();
        while (end > 0 && Character.isWhitespace(beforeCursor.charAt(end - 1))) end--;
        while (end > 0 && isClosingMark(beforeCursor.charAt(end - 1))) {
            end--;
            while (end > 0 && Character.isWhitespace(beforeCursor.charAt(end - 1))) end--;
        }
        return end > 0 && sentenceSeparators.indexOf(beforeCursor.charAt(end - 1)) >= 0;
    }

    private static boolean isClosingMark(char value) {
        return value == '\'' || value == '"'
                || value == '\u2019' || value == '\u201D'
                || value == ')' || value == ']' || value == '}';
    }

    private static boolean isSeparator(
            char value, String wordSeparators, String sentenceSeparators) {
        return Character.isWhitespace(value)
                || (wordSeparators != null && wordSeparators.indexOf(value) >= 0)
                || (sentenceSeparators != null && sentenceSeparators.indexOf(value) >= 0);
    }
}
