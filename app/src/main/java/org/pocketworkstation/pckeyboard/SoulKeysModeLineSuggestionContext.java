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
        boolean sentenceBoundary = false;
        while (end > 0 && isSeparator(
                beforeCursor.charAt(end - 1), wordSeparators, sentenceSeparators)) {
            char separator = beforeCursor.charAt(end - 1);
            if (sentenceSeparators != null
                    && sentenceSeparators.indexOf(separator) >= 0) {
                sentenceBoundary = true;
            }
            end--;
        }
        if (sentenceBoundary || end == 0) return "";
        int start = end;
        while (start > 0 && !isSeparator(
                beforeCursor.charAt(start - 1), wordSeparators, sentenceSeparators)) {
            start--;
        }
        if (start == end || (start == 0
                && beforeCursor.length() >= MAX_CONTEXT_CHARACTERS)) return "";
        return beforeCursor.subSequence(start, end).toString();
    }

    private static boolean isSeparator(
            char value, String wordSeparators, String sentenceSeparators) {
        return Character.isWhitespace(value)
                || (wordSeparators != null && wordSeparators.indexOf(value) >= 0)
                || (sentenceSeparators != null && sentenceSeparators.indexOf(value) >= 0);
    }
}
