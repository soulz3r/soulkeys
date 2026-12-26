package org.pocketworkstation.pckeyboard;

/** Public compatibility facade for the modular Unicode-aware Readline operations. */
public final class SoulKeysReadline {
    /** A replacement edit expressed in UTF-16 offsets for InputConnection. */
    public static final class Edit {
        public final int deleteBefore;
        public final int deleteAfter;
        public final String replacement;
        public final String deletedText;

        Edit(int deleteBefore, int deleteAfter, String replacement) {
            this(deleteBefore, deleteAfter, replacement, "");
        }

        private Edit(int deleteBefore, int deleteAfter, String replacement, String deletedText) {
            this.deleteBefore = deleteBefore;
            this.deleteAfter = deleteAfter;
            this.replacement = replacement;
            this.deletedText = deletedText == null ? "" : deletedText;
        }
    }

    /** A selected region represented as offsets relative to an extracted text snapshot. */
    public static final class Region {
        public final int start;
        public final int end;

        Region(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

public static Region resolveRegion(
            int bufferStart, int textLength, int mark, int selectionStart, int selectionEnd) {
        return SoulKeysReadlineNavigation.resolveRegion(bufferStart, textLength, mark, selectionStart, selectionEnd);
    }

public static Region resolveAbsoluteRegion(int mark, int point) {
        return SoulKeysReadlineNavigation.resolveAbsoluteRegion(mark, point);
    }

public static int paragraphStart(String value, int cursor) {
        return SoulKeysReadlineNavigation.paragraphStart(value, cursor);
    }

public static int paragraphEnd(String value, int cursor) {
        return SoulKeysReadlineNavigation.paragraphEnd(value, cursor);
    }

public static int charsToLineBoundary(String value, boolean backwards) {
        return SoulKeysReadlineNavigation.charsToLineBoundary(value, backwards);
    }

public static int horizontalMoveTarget(
            int cursor, CharSequence surrounding, boolean backwards, int count) {
        return SoulKeysReadlineNavigation.horizontalMoveTarget(cursor, surrounding, backwards, count);
    }

public static int lineTerminatorWidthAfter(CharSequence value, int offset) {
        return SoulKeysReadlineNavigation.lineTerminatorWidthAfter(value, offset);
    }

public static int lineTerminatorWidthBefore(CharSequence value) {
        return SoulKeysReadlineNavigation.lineTerminatorWidthBefore(value);
    }

public static int charsToKillLineAfter(
            String value, int lineCount, int maximumCharacters) {
        return SoulKeysReadlineNavigation.charsToKillLineAfter(value, lineCount, maximumCharacters);
    }

public static int charsToKillLineBefore(
            String value, int lineCount, int maximumCharacters) {
        return SoulKeysReadlineNavigation.charsToKillLineBefore(value, lineCount, maximumCharacters);
    }

public static int charsToKillLine(String value) {
        return SoulKeysReadlineNavigation.charsToKillLine(value);
    }

public static boolean hasCompleteLineBefore(String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteLineBefore(value, maximumCharacters);
    }

public static boolean hasCompleteLineAfter(String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteLineAfter(value, maximumCharacters);
    }

public static boolean hasCompleteWordBefore(String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteWordBefore(value, maximumCharacters);
    }

public static boolean hasCompleteWordAfter(String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteWordAfter(value, maximumCharacters);
    }

public static boolean isWordCharacter(char value) {
        return SoulKeysReadlineNavigation.isWordCharacter(value);
    }

public static boolean isWordCharacter(int codePoint) {
        return SoulKeysReadlineNavigation.isWordCharacter(codePoint);
    }

public static int previousWordStart(String value) {
        return SoulKeysReadlineNavigation.previousWordStart(value);
    }

public static int previousWordEnd(String value) {
        return SoulKeysReadlineNavigation.previousWordEnd(value);
    }

public static int previousWordLength(String value) {
        return SoulKeysReadlineNavigation.previousWordLength(value);
    }

public static int nextWordStart(String value) {
        return SoulKeysReadlineNavigation.nextWordStart(value);
    }

public static int nextWordEnd(String value) {
        return SoulKeysReadlineNavigation.nextWordEnd(value);
    }

public static int nextWordLength(String value) {
        return SoulKeysReadlineNavigation.nextWordLength(value);
    }

public static int previousWhitespaceWordLength(String value) {
        return SoulKeysReadlineNavigation.previousWhitespaceWordLength(value);
    }

public static int nextWhitespaceWordLength(String value) {
        return SoulKeysReadlineNavigation.nextWhitespaceWordLength(value);
    }

public static boolean hasCompleteWhitespaceWordBefore(
            String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteWhitespaceWordBefore(value, maximumCharacters);
    }

public static boolean hasCompleteWhitespaceWordAfter(
            String value, int maximumCharacters) {
        return SoulKeysReadlineNavigation.hasCompleteWhitespaceWordAfter(value, maximumCharacters);
    }

public static Edit deleteCodePointsBefore(String value, int count) {
        return SoulKeysReadlineEditing.deleteCodePointsBefore(value, count);
    }

public static Edit deleteCodePointsAfter(String value, int count) {
        return SoulKeysReadlineEditing.deleteCodePointsAfter(value, count);
    }

public static Edit deleteWhitespaceWordsBefore(
            String value, int count, int maximumCharacters) {
        return SoulKeysReadlineEditing.deleteWhitespaceWordsBefore(value, count, maximumCharacters);
    }

public static Edit deleteWhitespaceWordsAfter(
            String value, int count, int maximumCharacters) {
        return SoulKeysReadlineEditing.deleteWhitespaceWordsAfter(value, count, maximumCharacters);
    }

public static Edit deleteWordsBefore(
            String value, int count, int maximumCharacters) {
        return SoulKeysReadlineEditing.deleteWordsBefore(value, count, maximumCharacters);
    }

public static Edit deleteWordsAfter(
            String value, int count, int maximumCharacters) {
        return SoulKeysReadlineEditing.deleteWordsAfter(value, count, maximumCharacters);
    }

public static Edit killLineAfter(String value, int lineCount, int maximumCharacters) {
        return SoulKeysReadlineEditing.killLineAfter(value, lineCount, maximumCharacters);
    }

public static Edit killLineBefore(String value, int lineCount, int maximumCharacters) {
        return SoulKeysReadlineEditing.killLineBefore(value, lineCount, maximumCharacters);
    }

public static Edit killToLineStart(String value, int maximumCharacters) {
        return SoulKeysReadlineEditing.killToLineStart(value, maximumCharacters);
    }

public static int beginningOfSentence(String value) {
        return SoulKeysReadlineNavigation.beginningOfSentence(value);
    }

public static int endOfSentence(String value) {
        return SoulKeysReadlineNavigation.endOfSentence(value);
    }

public static Region paragraphRegion(String value, int point) {
        return SoulKeysReadlineNavigation.paragraphRegion(value, point);
    }

public static Edit deleteIndentation(
            String before, String after, int maximumCharacters) {
        return SoulKeysReadlineEditing.deleteIndentation(before, after, maximumCharacters);
    }

public static int codePointLengthBeforeEnd(String value) {
        return SoulKeysReadlineEditing.codePointLengthBeforeEnd(value);
    }

public static int codePointLengthAtStart(String value) {
        return SoulKeysReadlineEditing.codePointLengthAtStart(value);
    }

public static String removeLastCodePoint(String value) {
        return SoulKeysReadlineEditing.removeLastCodePoint(value);
    }

public static Edit transposeCharacters(String before, String after) {
        return SoulKeysReadlineEditing.transposeCharacters(before, after);
    }

public static Edit transposeWords(String before, String after) {
        return SoulKeysReadlineEditing.transposeWords(before, after);
    }

public static int findMatch(String text, String query, int fromIndex, boolean backwards) {
        return SoulKeysReadlineSearch.findMatch(text, query, fromIndex, backwards);
    }

private static int matchEndIgnoreCase(String text, int start, String query) {
        return SoulKeysReadlineSearch.matchEndIgnoreCase(text, start, query);
    }
}
