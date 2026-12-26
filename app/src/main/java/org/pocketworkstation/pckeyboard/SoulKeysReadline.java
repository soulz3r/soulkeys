package org.pocketworkstation.pckeyboard;

/** Pure Unicode-aware text operations shared by the Readline editing adapter. */
public final class SoulKeysReadline {
    /** A replacement edit expressed in UTF-16 offsets for InputConnection. */
    public static final class Edit {
        public final int deleteBefore;
        public final int deleteAfter;
        public final String replacement;
        public final String deletedText;

        private Edit(int deleteBefore, int deleteAfter, String replacement) {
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

        private Region(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

    /**
     * Resolve a region from the persistent mark and active selection endpoint.
     * Falls back to an existing Android selection when no valid mark is stored.
     */
    public static Region resolveRegion(
            int bufferStart, int textLength, int mark, int selectionStart, int selectionEnd) {
        if (bufferStart < 0 || textLength < 0) return null;
        long bufferEndLong = (long) bufferStart + textLength;
        if (bufferEndLong > Integer.MAX_VALUE) return null;
        int bufferEnd = (int) bufferEndLong;

        int anchor;
        int point;
        if (mark >= bufferStart && mark <= bufferEnd
                && selectionEnd >= 0 && selectionEnd <= textLength) {
            anchor = mark;
            point = bufferStart + selectionEnd;
        } else {
            if (selectionStart < 0 || selectionStart > textLength
                    || selectionEnd < 0 || selectionEnd > textLength) return null;
            anchor = bufferStart + selectionStart;
            point = bufferStart + selectionEnd;
        }

        int start = Math.min(anchor, point) - bufferStart;
        int end = Math.max(anchor, point) - bufferStart;
        return start < end ? new Region(start, end) : null;
    }

    /** Resolves a mark and point already expressed as absolute editor offsets. */
    public static Region resolveAbsoluteRegion(int mark, int point) {
        if (mark < 0 || point < 0 || mark == point) return null;
        return new Region(Math.min(mark, point), Math.max(mark, point));
    }

    private SoulKeysReadline() {
    }

    /** Finds the start of the paragraph before the cursor, skipping separator whitespace. */
    public static int paragraphStart(String value, int cursor) {
        if (value == null || value.isEmpty()) return 0;
        int point = Math.max(0, Math.min(cursor, value.length()));
        int before = point;
        while (before > 0 && Character.isWhitespace(value.charAt(before - 1))) before--;
        int boundary = value.lastIndexOf("\n\n", before - 1);
        int target = boundary < 0 ? 0 : boundary + 2;
        if (target >= before && boundary >= 0) {
            int previous = value.lastIndexOf("\n\n", boundary - 1);
            target = previous < 0 ? 0 : previous + 2;
        }
        while (target < value.length() && Character.isWhitespace(value.charAt(target))) target++;
        return Math.min(target, value.length());
    }

    /** Finds the start of the next paragraph after the cursor. */
    public static int paragraphEnd(String value, int cursor) {
        if (value == null || value.isEmpty()) return 0;
        int point = Math.max(0, Math.min(cursor, value.length()));
        int boundary = value.indexOf("\n\n", point);
        int target = boundary < 0 ? value.length() : boundary + 2;
        while (target < value.length() && Character.isWhitespace(value.charAt(target))) target++;
        return Math.min(target, value.length());
    }

    /** Returns a UTF-16 length suitable for InputConnection.deleteSurroundingText. */
    public static int charsToLineBoundary(String value, boolean backwards) {
        if (value == null || value.isEmpty()) return 0;
        if (backwards) {
            int i = value.length();
            while (i > 0) {
                int codePoint = value.codePointBefore(i);
                if (codePoint == 0x0A || codePoint == 0x0D) break;
                i -= Character.charCount(codePoint);
            }
            return value.length() - i;
        }
        int i = 0;
        while (i < value.length()) {
            int codePoint = value.codePointAt(i);
            if (codePoint == 0x0A || codePoint == 0x0D) break;
            i += Character.charCount(codePoint);
        }
        return i;
    }

    /**
     * Resolve a horizontal movement using a bounded InputConnection text window.
     * Cursor offsets stay absolute; the surrounding text is read only on the side
     * being traversed, and UTF-16 surrogate pairs are never split.
     */
    public static int horizontalMoveTarget(
            int cursor, CharSequence surrounding, boolean backwards, int count) {
        if (cursor < 0 || surrounding == null || count < 0) return -1;
        int offset = backwards ? surrounding.length() : 0;
        int moved = 0;
        for (int i = 0; i < count; i++) {
            if (backwards) {
                if (offset <= 0) break;
                int width = Character.charCount(Character.codePointBefore(surrounding, offset));
                offset -= width;
                moved += width;
            } else {
                if (offset >= surrounding.length()) break;
                int width = Character.charCount(Character.codePointAt(surrounding, offset));
                offset += width;
                moved += width;
            }
        }
        int target = cursor + (backwards ? -moved : moved);
        return target < 0 ? -1 : target;
    }

    /** Returns the UTF-16 width of the line ending at offset, or zero when absent. */
    public static int lineTerminatorWidthAfter(CharSequence value, int offset) {
        if (value == null || offset < 0 || offset >= value.length()) return 0;
        char first = value.charAt(offset);
        if (first == '\r') {
            return offset + 1 < value.length() && value.charAt(offset + 1) == '\n' ? 2 : 1;
        }
        return first == '\n' ? 1 : 0;
    }

    /** Returns the UTF-16 width of the line ending immediately before the cursor. */
    public static int lineTerminatorWidthBefore(CharSequence value) {
        if (value == null || value.length() == 0) return 0;
        int last = value.length() - 1;
        char valueLast = value.charAt(last);
        if (valueLast == '\n') {
            return last > 0 && value.charAt(last - 1) == '\r' ? 2 : 1;
        }
        return valueLast == '\r' ? 1 : 0;
    }

    /** Returns the bounded UTF-16 deletion width for a positive Emacs kill-line argument. */
    public static int charsToKillLineAfter(
            String value, int lineCount, int maximumCharacters) {
        if (value == null || value.isEmpty() || lineCount <= 0 || maximumCharacters <= 0) return 0;
        int remaining = value.length();
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        int repetitions = Math.min(100, lineCount);
        for (int i = 0; i < repetitions; i++) {
            String tail = value.substring(value.length() - remaining);
            if (!hasCompleteLineAfter(tail, remainingWindow)) break;
            int lineLength = charsToLineBoundary(tail, false);
            int terminator = lineTerminatorWidthAfter(tail, lineLength);
            int step = lineLength;
            if (step == 0) step = terminator;
            else if (i + 1 < repetitions) step += terminator;
            if (step <= 0 || step > remaining) break;
            deleted += step;
            remaining -= step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted;
    }

    /** Returns the bounded UTF-16 deletion width for a negative Emacs kill-line argument. */
    public static int charsToKillLineBefore(
            String value, int lineCount, int maximumCharacters) {
        if (value == null || value.isEmpty() || lineCount >= 0 || maximumCharacters <= 0) return 0;
        int remaining = value.length();
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        int repetitions = Math.min(100, -lineCount);
        for (int i = 0; i < repetitions; i++) {
            String head = value.substring(0, remaining);
            if (!hasCompleteLineBefore(head, remainingWindow)) break;
            int lineLength = charsToLineBoundary(head, true);
            int step = lineLength;
            if (step == 0) {
                step = lineTerminatorWidthBefore(head);
            } else if (i + 1 < repetitions) {
                String prefix = head.substring(0, head.length() - lineLength);
                step += lineTerminatorWidthBefore(prefix);
            }
            if (step <= 0 || step > remaining) break;
            deleted += step;
            remaining -= step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted;
    }

    /** GNU Readline C-k also removes the line terminator when already at EOL. */
    public static int charsToKillLine(String value) {
        if (value == null || value.isEmpty()) return 0;
        int length = charsToLineBoundary(value, false);
        if (length != 0) return length;
        if (value.startsWith("\r\n")) return 2;
        int first = value.codePointAt(0);
        return first == 0x0A || first == 0x0D ? Character.charCount(first) : 0;
    }

    /** True when the requested before-cursor window contains the full current line. */
    public static boolean hasCompleteLineBefore(String value, int maximumCharacters) {
        if (value == null || maximumCharacters <= 0) return false;
        return value.length() < maximumCharacters
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
    }

    /** True when the requested after-cursor window contains the full current line. */
    public static boolean hasCompleteLineAfter(String value, int maximumCharacters) {
        return hasCompleteLineBefore(value, maximumCharacters);
    }

    /** True when the requested before-cursor window contains the previous complete word. */
    public static boolean hasCompleteWordBefore(String value, int maximumCharacters) {
        if (value == null || maximumCharacters <= 0) return false;
        return value.length() < maximumCharacters || previousWordStart(value) > 0;
    }

    /** True when the requested after-cursor window contains the next complete word. */
    public static boolean hasCompleteWordAfter(String value, int maximumCharacters) {
        if (value == null || maximumCharacters <= 0) return false;
        return value.length() < maximumCharacters || nextWordEnd(value) < value.length();
    }

    public static boolean isWordCharacter(char value) {
        return isWordCharacter((int) value);
    }

    /** Includes combining marks and connector punctuation in Unicode words. */
    public static boolean isWordCharacter(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isLetterOrDigit(codePoint)
                || codePoint == 0x5F
                || codePoint == 0x24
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

    /** UTF-16 width removed by Readline C-w, using whitespace as the boundary. */
    public static int previousWhitespaceWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        int index = value.length();
        while (index > 0) {
            int codePoint = value.codePointBefore(index);
            if (!Character.isWhitespace(codePoint)) break;
            index -= Character.charCount(codePoint);
        }
        while (index > 0) {
            int codePoint = value.codePointBefore(index);
            if (Character.isWhitespace(codePoint)) break;
            index -= Character.charCount(codePoint);
        }
        return value.length() - index;
    }

    /** UTF-16 width removed by a negative Readline rubout argument. */
    public static int nextWhitespaceWordLength(String value) {
        if (value == null || value.isEmpty()) return 0;
        int index = 0;
        while (index < value.length()) {
            int codePoint = value.codePointAt(index);
            if (!Character.isWhitespace(codePoint)) break;
            index += Character.charCount(codePoint);
        }
        while (index < value.length()) {
            int codePoint = value.codePointAt(index);
            if (Character.isWhitespace(codePoint)) break;
            index += Character.charCount(codePoint);
        }
        return index;
    }

    public static boolean hasCompleteWhitespaceWordBefore(
            String value, int maximumCharacters) {
        if (value == null || maximumCharacters <= 0) return false;
        if (value.length() < maximumCharacters) return true;
        for (int index = 0; index < value.length();) {
            int codePoint = value.codePointAt(index);
            if (Character.isWhitespace(codePoint)) return true;
            index += Character.charCount(codePoint);
        }
        return false;
    }

    public static boolean hasCompleteWhitespaceWordAfter(
            String value, int maximumCharacters) {
        return hasCompleteWhitespaceWordBefore(value, maximumCharacters);
    }


    /** Build an InputConnection edit that removes complete Unicode code points before point. */
    public static Edit deleteCodePointsBefore(String value, int count) {
        if (value == null || count <= 0) return null;
        int offset = value.length();
        int deleted = 0;
        for (int i = 0; i < Math.min(100, count) && offset > 0; i++) {
            int width = Character.charCount(value.codePointBefore(offset));
            offset -= width;
            deleted += width;
        }
        return deleted == 0 ? null
                : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
    }

    /** Build an InputConnection edit that removes complete Unicode code points after point. */
    public static Edit deleteCodePointsAfter(String value, int count) {
        if (value == null || count <= 0) return null;
        int offset = 0;
        for (int i = 0; i < Math.min(100, count) && offset < value.length(); i++) {
            offset += Character.charCount(value.codePointAt(offset));
        }
        return offset == 0 ? null : new Edit(0, offset, "", value.substring(0, offset));
    }

    /** Remove Readline whitespace-delimited words before point, respecting truncated windows. */
    public static Edit deleteWhitespaceWordsBefore(
            String value, int count, int maximumCharacters) {
        if (value == null || count <= 0 || maximumCharacters <= 0) return null;
        int remainingLength = value.length();
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        for (int i = 0; i < Math.min(100, count); i++) {
            String remaining = value.substring(0, remainingLength);
            if (!hasCompleteWhitespaceWordBefore(remaining, remainingWindow)) break;
            int step = previousWhitespaceWordLength(remaining);
            if (step <= 0 || step > remainingLength) break;
            deleted += step;
            remainingLength -= step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted == 0 ? null
                : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
    }

    /** Remove Readline whitespace-delimited words after point, respecting truncated windows. */
    public static Edit deleteWhitespaceWordsAfter(
            String value, int count, int maximumCharacters) {
        if (value == null || count <= 0 || maximumCharacters <= 0) return null;
        int offset = 0;
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        for (int i = 0; i < Math.min(100, count); i++) {
            String remaining = value.substring(offset);
            if (!hasCompleteWhitespaceWordAfter(remaining, remainingWindow)) break;
            int step = nextWhitespaceWordLength(remaining);
            if (step <= 0 || step > remaining.length()) break;
            offset += step;
            deleted += step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted == 0 ? null : new Edit(0, deleted, "", value.substring(0, deleted));
    }

    /** Remove Emacs-style previous words, including separators between point and the word. */
    public static Edit deleteWordsBefore(
            String value, int count, int maximumCharacters) {
        if (value == null || count <= 0 || maximumCharacters <= 0) return null;
        int remainingLength = value.length();
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        for (int i = 0; i < Math.min(100, count); i++) {
            String remaining = value.substring(0, remainingLength);
            if (!hasCompleteWordBefore(remaining, remainingWindow)) break;
            int step = previousWordLength(remaining);
            if (step <= 0 || step > remainingLength) break;
            deleted += step;
            remainingLength -= step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted == 0 ? null
                : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
    }

    /** Remove Emacs-style next words, including leading separators after point. */
    public static Edit deleteWordsAfter(
            String value, int count, int maximumCharacters) {
        if (value == null || count <= 0 || maximumCharacters <= 0) return null;
        int offset = 0;
        int remainingWindow = maximumCharacters;
        int deleted = 0;
        for (int i = 0; i < Math.min(100, count); i++) {
            String remaining = value.substring(offset);
            if (!hasCompleteWordAfter(remaining, remainingWindow)) break;
            int step = nextWordEnd(remaining);
            if (step <= 0 || step > remaining.length()) break;
            offset += step;
            deleted += step;
            remainingWindow = Math.max(0, remainingWindow - step);
        }
        return deleted == 0 ? null : new Edit(0, deleted, "", value.substring(0, deleted));
    }

    /** Remove text from point through the requested number of complete lines. */
    public static Edit killLineAfter(String value, int lineCount, int maximumCharacters) {
        if (lineCount <= 0) return null;
        int deleted = charsToKillLineAfter(value, lineCount, maximumCharacters);
        if (deleted <= 0) return null;
        return new Edit(0, deleted, "", value.substring(0, deleted));
    }

    /** Remove text from the requested line boundary up to point; lineCount is negative. */
    public static Edit killLineBefore(String value, int lineCount, int maximumCharacters) {
        if (lineCount >= 0) return null;
        int deleted = charsToKillLineBefore(value, lineCount, maximumCharacters);
        if (deleted <= 0) return null;
        return new Edit(deleted, 0, "", value.substring(value.length() - deleted));
    }

    /** Remove from the start of the current line to point when the whole line is in view. */
    public static Edit killToLineStart(String value, int maximumCharacters) {
        if (!hasCompleteLineBefore(value, maximumCharacters)) return null;
        int deleted = charsToLineBoundary(value, true);
        if (deleted <= 0) return null;
        return new Edit(deleted, 0, "", value.substring(value.length() - deleted));
    }

    public static int beginningOfSentence(String value) {
        if (value == null) return 0;
        int end = value.length();
        while (end > 0) {
            int codePoint = value.codePointBefore(end);
            if (!Character.isWhitespace(codePoint)) break;
            end -= Character.charCount(codePoint);
        }
        boolean cursorAfterSentenceWhitespace = end < value.length();
        int searchLimit = end - 1;
        if (!cursorAfterSentenceWhitespace && searchLimit >= 0) {
            char last = value.charAt(searchLimit);
            if (last == '.' || last == '!' || last == '?') searchLimit--;
        }
        int boundary = Math.max(value.lastIndexOf('.', searchLimit),
                Math.max(value.lastIndexOf('!', searchLimit),
                        value.lastIndexOf('?', searchLimit)));
        int target = boundary + 1;
        while (target < value.length()
                && Character.isWhitespace(value.codePointAt(target))) {
            target += Character.charCount(value.codePointAt(target));
        }
        return target;
    }

    public static int endOfSentence(String value) {
        if (value == null) return -1;
        int boundary = -1;
        for (char punctuation : new char[] {'.', '!', '?'}) {
            int candidate = value.indexOf(punctuation);
            if (candidate >= 0 && (boundary < 0 || candidate < boundary)) {
                boundary = candidate;
            }
        }
        return boundary < 0 ? -1 : boundary + 1;
    }

    /** Resolve the full paragraph range containing point in a complete text snapshot. */
    public static Region paragraphRegion(String value, int point) {
        if (value == null || point < 0 || point > value.length()) return null;
        int start = value.lastIndexOf("\n\n", Math.max(0, point - 1));
        start = start < 0 ? 0 : start + 2;
        int end = value.indexOf("\n\n", point);
        if (end < 0) end = value.length();
        return start < end ? new Region(start, end) : null;
    }

    /** Join the current line to the previous line without dropping text before point. */
    public static Edit deleteIndentation(
            String before, String after, int maximumCharacters) {
        if (before == null || after == null
                || !hasCompleteLineBefore(before, maximumCharacters)) return null;
        int newline = Math.max(before.lastIndexOf('\n'), before.lastIndexOf('\r'));
        if (newline < 0) return null;
        int lineBreakStart = newline;
        if (before.charAt(newline) == '\n' && newline > 0
                && before.charAt(newline - 1) == '\r') {
            lineBreakStart--;
        }
        String prefix = before.substring(newline + 1);
        String currentLine = prefix + after;
        if (!hasCompleteLineAfter(currentLine, maximumCharacters)) return null;

        int indentation = 0;
        while (indentation < currentLine.length()
                && (currentLine.charAt(indentation) == ' '
                        || currentLine.charAt(indentation) == '\t')) {
            indentation++;
        }
        int indentationBeforePoint = 0;
        while (indentationBeforePoint < prefix.length()
                && indentationBeforePoint < indentation
                && (prefix.charAt(indentationBeforePoint) == ' '
                        || prefix.charAt(indentationBeforePoint) == '\t')) {
            indentationBeforePoint++;
        }
        String contentPrefix = prefix.substring(indentationBeforePoint);
        String previousLine = before.substring(0, lineBreakStart);
        boolean needSpace = !previousLine.isEmpty()
                && indentation < currentLine.length()
                && !Character.isWhitespace(previousLine.charAt(previousLine.length() - 1))
                && !Character.isWhitespace(currentLine.charAt(indentation));
        int deleteBefore = before.length() - lineBreakStart;
        int deleteAfter = indentation - indentationBeforePoint;
        String replacement = (needSpace ? " " : "") + contentPrefix;
        return new Edit(deleteBefore, deleteAfter, replacement);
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
            if (candidate > 0 && candidate < text.length()
                    && Character.isLowSurrogate(text.charAt(candidate))) {
                candidate--;
            }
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
