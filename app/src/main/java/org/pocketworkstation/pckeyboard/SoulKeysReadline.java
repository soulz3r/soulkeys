package org.pocketworkstation.pckeyboard;

/** Pure Unicode-aware text operations shared by the Readline editing adapter. */
public final class SoulKeysReadline {
    /** A replacement edit expressed in UTF-16 offsets for InputConnection. */
    public static final class Edit {
        public final int deleteBefore;
        public final int deleteAfter;
        public final String replacement;

        private Edit(int deleteBefore, int deleteAfter, String replacement) {
            this.deleteBefore = deleteBefore;
            this.deleteAfter = deleteAfter;
            this.replacement = replacement;
        }
    }

    private SoulKeysReadline() {
    }

    /** Returns a UTF-16 length suitable for InputConnection.deleteSurroundingText. */
    public static int charsToLineBoundary(String value, boolean backwards) {
        if (value == null || value.isEmpty()) return 0;
        if (backwards) {
            int i = value.length();
            while (i > 0) {
                int codePoint = value.codePointBefore(i);
                if (codePoint == '\n' || codePoint == '\r') break;
                i -= Character.charCount(codePoint);
            }
            return value.length() - i;
        }
        int i = 0;
        while (i < value.length()) {
            int codePoint = value.codePointAt(i);
            if (codePoint == '\n' || codePoint == '\r') break;
            i += Character.charCount(codePoint);
        }
        return i;
    }

    /** GNU Readline C-k also removes the line terminator when already at EOL. */
    public static int charsToKillLine(String value) {
        if (value == null || value.isEmpty()) return 0;
        int length = charsToLineBoundary(value, false);
        if (length != 0) return length;
        if (value.startsWith("\r\n")) return 2;
        return value.charAt(0) == '\n' || value.charAt(0) == '\r' ? 1 : 0;
    }

    public static boolean isWordCharacter(char value) {
        return isWordCharacter((int) value);
    }

    public static boolean isWordCharacter(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isLetterOrDigit(codePoint) || codePoint == '_' || codePoint == '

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

    /** Transposes adjacent Unicode code points, including at either buffer boundary. */
    public static Edit transposeCharacters(String before, String after) {
        String leftSide = before == null ? "" : before;
        String rightSide = after == null ? "" : after;
        int leftLength = codePointLengthBeforeEnd(leftSide);
        int rightLength = codePointLengthAtStart(rightSide);

        if (leftLength > 0 && rightLength > 0) {
            String left = leftSide.substring(leftSide.length() - leftLength);
            String right = rightSide.substring(0, rightLength);
            return new Edit(leftLength, rightLength, right + left);
        }
        if (leftLength > 0) {
            String remaining = leftSide.substring(0, leftSide.length() - leftLength);
            int previousLength = codePointLengthBeforeEnd(remaining);
            if (previousLength > 0) {
                String previous = remaining.substring(remaining.length() - previousLength);
                String current = leftSide.substring(leftSide.length() - leftLength);
                return new Edit(leftLength + previousLength, 0, current + previous);
            }
            return null;
        }
        if (rightLength > 0) {
            String remaining = rightSide.substring(rightLength);
            int nextLength = codePointLengthAtStart(remaining);
            if (nextLength > 0) {
                String current = rightSide.substring(0, rightLength);
                String next = remaining.substring(0, nextLength);
                return new Edit(0, rightLength + nextLength, next + current);
            }
        }
        return null;
    }

    /** Transposes whole adjacent words and preserves the separator text between them. */
    public static Edit transposeWords(String before, String after) {
        String leftSide = before == null ? "" : before;
        String rightSide = after == null ? "" : after;
        boolean splitWordAtCursor = !leftSide.isEmpty() && !rightSide.isEmpty()
                && isWordCharacter(leftSide.codePointBefore(leftSide.length()))
                && isWordCharacter(rightSide.codePointAt(0));

        if (splitWordAtCursor) {
            int currentStart = previousWordStart(leftSide);
            int currentSuffixEnd = nextWordEnd(rightSide);
            String prefix = leftSide.substring(0, currentStart);
            String currentWord = leftSide.substring(currentStart)
                    + rightSide.substring(0, currentSuffixEnd);
            int previousStart = previousWordStart(prefix);
            int previousEnd = previousWordEnd(prefix);
            if (previousStart < previousEnd) {
                String previousWord = prefix.substring(previousStart, previousEnd);
                String separator = prefix.substring(previousEnd);
                return new Edit(leftSide.length() - previousStart, currentSuffixEnd,
                        currentWord + separator + previousWord);
            }

            String remainder = rightSide.substring(currentSuffixEnd);
            int nextStart = nextWordStart(remainder);
            int nextEnd = nextWordEnd(remainder);
            if (nextStart < nextEnd) {
                String nextWord = remainder.substring(nextStart, nextEnd);
                String separator = remainder.substring(0, nextStart);
                return new Edit(leftSide.length() - currentStart,
                        currentSuffixEnd + nextEnd, nextWord + separator + currentWord);
            }
            return null;
        }

        int leftEnd = previousWordEnd(leftSide);
        int leftStart = previousWordStart(leftSide);
        int rightStart = nextWordStart(rightSide);
        int rightEnd = nextWordEnd(rightSide);
        if (leftStart < leftEnd && rightStart < rightEnd) {
            String leftWord = leftSide.substring(leftStart, leftEnd);
            String rightWord = rightSide.substring(rightStart, rightEnd);
            String separator = leftSide.substring(leftEnd) + rightSide.substring(0, rightStart);
            return new Edit(leftSide.length() - leftStart, rightEnd,
                    rightWord + separator + leftWord);
        }

        if (leftStart < leftEnd) {
            String prefix = leftSide.substring(0, leftStart);
            int previousStart = previousWordStart(prefix);
            int previousEnd = previousWordEnd(prefix);
            if (previousStart < previousEnd) {
                String previousWord = prefix.substring(previousStart, previousEnd);
                String currentWord = leftSide.substring(leftStart, leftEnd);
                String separator = prefix.substring(previousEnd);
                String trailing = leftSide.substring(leftEnd);
                return new Edit(leftSide.length() - previousStart, 0,
                        currentWord + separator + previousWord + trailing);
            }
        }

        if (rightStart < rightEnd) {
            String remainder = rightSide.substring(rightEnd);
            int nextStart = nextWordStart(remainder);
            int nextEnd = nextWordEnd(remainder);
            if (nextStart < nextEnd) {
                String nextWord = remainder.substring(nextStart, nextEnd);
                String currentWord = rightSide.substring(rightStart, rightEnd);
                String leading = rightSide.substring(0, rightStart);
                String separator = remainder.substring(0, nextStart);
                return new Edit(0, rightEnd + nextEnd,
                        leading + nextWord + separator + currentWord);
            }
        }
        return null;
    }

    /** Finds a case-insensitive Unicode match without splitting surrogate pairs. */
    public static int findMatch(String text, String query, int fromIndex, boolean backwards) {
        if (text == null || query == null || query.isEmpty()
                || query.length() > text.length()) return -1;

        if (backwards) {
            int limit = Math.min(Math.max(fromIndex, 0), text.length());
            int candidate = limit;
            while (candidate >= 0) {
                int end = matchEndIgnoreCase(text, candidate, query);
                if (end >= 0 && end <= limit) return candidate;
                if (candidate == 0) break;
                int previous = text.codePointBefore(candidate);
                candidate -= Character.charCount(previous);
            }
            return -1;
        }

        int candidate = Math.max(0, fromIndex);
        if (candidate > text.length()) return -1;
        if (candidate > 0 && candidate < text.length()
                && Character.isLowSurrogate(text.charAt(candidate))) {
            candidate++;
        }
        while (candidate <= text.length()) {
            int end = matchEndIgnoreCase(text, candidate, query);
            if (end >= 0) return candidate;
            if (candidate == text.length()) break;
            int current = text.codePointAt(candidate);
            candidate += Character.charCount(current);
        }
        return -1;
    }

    private static int matchEndIgnoreCase(String text, int start, String query) {
        if (start < 0 || start > text.length()
                || (start > 0 && start < text.length()
                && Character.isLowSurrogate(text.charAt(start)))) return -1;
        int textOffset = start;
        int queryOffset = 0;
        while (queryOffset < query.length()) {
            if (textOffset >= text.length()) return -1;
            int textCodePoint = text.codePointAt(textOffset);
            int queryCodePoint = query.codePointAt(queryOffset);
            int textUpper = Character.toUpperCase(textCodePoint);
            int queryUpper = Character.toUpperCase(queryCodePoint);
            if (textUpper != queryUpper
                    && Character.toLowerCase(textUpper) != Character.toLowerCase(queryUpper)) {
                return -1;
            }
            textOffset += Character.charCount(textCodePoint);
            queryOffset += Character.charCount(queryCodePoint);
        }
        return textOffset;
    }
}

                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || type == Character.CONNECTOR_PUNCTUATION;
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

    /** Transposes adjacent Unicode code points, including at either buffer boundary. */
    public static Edit transposeCharacters(String before, String after) {
        String leftSide = before == null ? "" : before;
        String rightSide = after == null ? "" : after;
        int leftLength = codePointLengthBeforeEnd(leftSide);
        int rightLength = codePointLengthAtStart(rightSide);

        if (leftLength > 0 && rightLength > 0) {
            String left = leftSide.substring(leftSide.length() - leftLength);
            String right = rightSide.substring(0, rightLength);
            return new Edit(leftLength, rightLength, right + left);
        }
        if (leftLength > 0) {
            String remaining = leftSide.substring(0, leftSide.length() - leftLength);
            int previousLength = codePointLengthBeforeEnd(remaining);
            if (previousLength > 0) {
                String previous = remaining.substring(remaining.length() - previousLength);
                String current = leftSide.substring(leftSide.length() - leftLength);
                return new Edit(leftLength + previousLength, 0, current + previous);
            }
            return null;
        }
        if (rightLength > 0) {
            String remaining = rightSide.substring(rightLength);
            int nextLength = codePointLengthAtStart(remaining);
            if (nextLength > 0) {
                String current = rightSide.substring(0, rightLength);
                String next = remaining.substring(0, nextLength);
                return new Edit(0, rightLength + nextLength, next + current);
            }
        }
        return null;
    }

    /** Transposes whole adjacent words and preserves the separator text between them. */
    public static Edit transposeWords(String before, String after) {
        String leftSide = before == null ? "" : before;
        String rightSide = after == null ? "" : after;
        boolean splitWordAtCursor = !leftSide.isEmpty() && !rightSide.isEmpty()
                && isWordCharacter(leftSide.codePointBefore(leftSide.length()))
                && isWordCharacter(rightSide.codePointAt(0));

        if (splitWordAtCursor) {
            int currentStart = previousWordStart(leftSide);
            int currentSuffixEnd = nextWordEnd(rightSide);
            String prefix = leftSide.substring(0, currentStart);
            String currentWord = leftSide.substring(currentStart)
                    + rightSide.substring(0, currentSuffixEnd);
            int previousStart = previousWordStart(prefix);
            int previousEnd = previousWordEnd(prefix);
            if (previousStart < previousEnd) {
                String previousWord = prefix.substring(previousStart, previousEnd);
                String separator = prefix.substring(previousEnd);
                return new Edit(leftSide.length() - previousStart, currentSuffixEnd,
                        currentWord + separator + previousWord);
            }

            String remainder = rightSide.substring(currentSuffixEnd);
            int nextStart = nextWordStart(remainder);
            int nextEnd = nextWordEnd(remainder);
            if (nextStart < nextEnd) {
                String nextWord = remainder.substring(nextStart, nextEnd);
                String separator = remainder.substring(0, nextStart);
                return new Edit(leftSide.length() - currentStart,
                        currentSuffixEnd + nextEnd, nextWord + separator + currentWord);
            }
            return null;
        }

        int leftEnd = previousWordEnd(leftSide);
        int leftStart = previousWordStart(leftSide);
        int rightStart = nextWordStart(rightSide);
        int rightEnd = nextWordEnd(rightSide);
        if (leftStart < leftEnd && rightStart < rightEnd) {
            String leftWord = leftSide.substring(leftStart, leftEnd);
            String rightWord = rightSide.substring(rightStart, rightEnd);
            String separator = leftSide.substring(leftEnd) + rightSide.substring(0, rightStart);
            return new Edit(leftSide.length() - leftStart, rightEnd,
                    rightWord + separator + leftWord);
        }

        if (leftStart < leftEnd) {
            String prefix = leftSide.substring(0, leftStart);
            int previousStart = previousWordStart(prefix);
            int previousEnd = previousWordEnd(prefix);
            if (previousStart < previousEnd) {
                String previousWord = prefix.substring(previousStart, previousEnd);
                String currentWord = leftSide.substring(leftStart, leftEnd);
                String separator = prefix.substring(previousEnd);
                String trailing = leftSide.substring(leftEnd);
                return new Edit(leftSide.length() - previousStart, 0,
                        currentWord + separator + previousWord + trailing);
            }
        }

        if (rightStart < rightEnd) {
            String remainder = rightSide.substring(rightEnd);
            int nextStart = nextWordStart(remainder);
            int nextEnd = nextWordEnd(remainder);
            if (nextStart < nextEnd) {
                String nextWord = remainder.substring(nextStart, nextEnd);
                String currentWord = rightSide.substring(rightStart, rightEnd);
                String leading = rightSide.substring(0, rightStart);
                String separator = remainder.substring(0, nextStart);
                return new Edit(0, rightEnd + nextEnd,
                        leading + nextWord + separator + currentWord);
            }
        }
        return null;
    }

    /** Finds a case-insensitive Unicode match without splitting surrogate pairs. */
    public static int findMatch(String text, String query, int fromIndex, boolean backwards) {
        if (text == null || query == null || query.isEmpty()
                || query.length() > text.length()) return -1;

        if (backwards) {
            int limit = Math.min(Math.max(fromIndex, 0), text.length());
            int candidate = limit;
            while (candidate >= 0) {
                int end = matchEndIgnoreCase(text, candidate, query);
                if (end >= 0 && end <= limit) return candidate;
                if (candidate == 0) break;
                int previous = text.codePointBefore(candidate);
                candidate -= Character.charCount(previous);
            }
            return -1;
        }

        int candidate = Math.max(0, fromIndex);
        if (candidate > text.length()) return -1;
        if (candidate > 0 && candidate < text.length()
                && Character.isLowSurrogate(text.charAt(candidate))) {
            candidate++;
        }
        while (candidate <= text.length()) {
            int end = matchEndIgnoreCase(text, candidate, query);
            if (end >= 0) return candidate;
            if (candidate == text.length()) break;
            int current = text.codePointAt(candidate);
            candidate += Character.charCount(current);
        }
        return -1;
    }

    private static int matchEndIgnoreCase(String text, int start, String query) {
        if (start < 0 || start > text.length()
                || (start > 0 && start < text.length()
                && Character.isLowSurrogate(text.charAt(start)))) return -1;
        int textOffset = start;
        int queryOffset = 0;
        while (queryOffset < query.length()) {
            if (textOffset >= text.length()) return -1;
            int textCodePoint = text.codePointAt(textOffset);
            int queryCodePoint = query.codePointAt(queryOffset);
            int textUpper = Character.toUpperCase(textCodePoint);
            int queryUpper = Character.toUpperCase(queryCodePoint);
            if (textUpper != queryUpper
                    && Character.toLowerCase(textUpper) != Character.toLowerCase(queryUpper)) {
                return -1;
            }
            textOffset += Character.charCount(textCodePoint);
            queryOffset += Character.charCount(queryCodePoint);
        }
        return textOffset;
    }
}
