package org.pocketworkstation.pckeyboard;

/** Case-sensitive, wrap-once Vim search state for one editor session. */
public final class SoulKeysVimSearch {
    public static final class Match {
        public final boolean found;
        public final int offset;
        public final String query;
        public final boolean backwards;

        private Match(boolean found, int offset, String query, boolean backwards) {
            this.found = found;
            this.offset = offset;
            this.query = query;
            this.backwards = backwards;
        }
    }

    private String lastQuery;
    private boolean lastBackwards;
    private boolean lastWholeWord;

    public synchronized Match accept(String text, String query, boolean backwards,
            int origin, int count) {
        if (text == null || query == null || query.isEmpty()
                || query.codePointCount(0, query.length()) > 256) {
            return new Match(false, -1, query, backwards);
        }
        Match match = find(text, query, origin, backwards, count);
        if (match.found) {
            lastQuery = query;
            lastBackwards = backwards;
            lastWholeWord = false;
        }
        return match;
    }

    public synchronized Match repeat(String text, int origin, boolean opposite, int count) {
        if (lastQuery == null || lastQuery.isEmpty()) {
            return new Match(false, -1, null, opposite);
        }
        boolean backwards = opposite ? !lastBackwards : lastBackwards;
        return find(text, lastQuery, origin, backwards, count, lastWholeWord);
    }

    /** Repeats the accepted pattern in an explicit direction, as gn/gN do. */
    public synchronized Match repeatDirection(String text, int origin,
            boolean backwards, int count) {
        if (lastQuery == null || lastQuery.isEmpty()) {
            return new Match(false, -1, null, backwards);
        }
        return find(text, lastQuery, origin, backwards, count, lastWholeWord);
    }

    public synchronized Match searchWord(String text, int cursor,
            boolean backwards, int count) {
        return searchWord(text, cursor, backwards, count, true);
    }

    public synchronized Match searchWord(String text, int cursor,
            boolean backwards, int count, boolean wholeWord) {
        String word = wordUnderCursor(text, cursor);
        if (word == null || word.isEmpty()) return new Match(false, -1, null, backwards);
        Match match = find(text, word, cursor, backwards, count, wholeWord);
        if (match.found) {
            lastQuery = word;
            lastBackwards = backwards;
            lastWholeWord = wholeWord;
        }
        return match;
    }

    public synchronized String lastQuery() {
        return lastQuery;
    }

    public synchronized boolean lastBackwards() {
        return lastBackwards;
    }

    public synchronized void clear() {
        lastQuery = null;
        lastBackwards = false;
        lastWholeWord = false;
    }

    public static String wordUnderCursor(String text, int cursor) {
        if (text == null || text.isEmpty() || cursor < 0 || cursor > text.length()) return null;
        int[] boundaries = SoulKeysVimMotion.graphemeBoundaries(text);
        int index = boundaryIndex(boundaries, cursor);
        if (index >= boundaries.length - 1 && index > 0) index--;
        if (index < 0 || index >= boundaries.length - 1) return null;
        int lineStart = SoulKeysVimMotion.lineStart(text, boundaries[index]);
        int lineEnd = SoulKeysVimMotion.lineEnd(text, boundaries[index]);

        int wordClass = SoulKeysVimMotion.wordClassAt(text, boundaries[index], false);
        if (isKeywordClass(text, boundaries[index], wordClass)) {
            return collectWord(text, boundaries, index, wordClass);
        }

        for (int scan = index + 1; scan < boundaries.length - 1
                && boundaries[scan] < lineEnd; scan++) {
            int candidateClass = SoulKeysVimMotion.wordClassAt(
                    text, boundaries[scan], false);
            if (isKeywordClass(text, boundaries[scan], candidateClass)) {
                return collectWord(text, boundaries, scan, candidateClass);
            }
        }

        if (wordClass != 0 && wordClass != 3) {
            return collectWord(text, boundaries, index, wordClass);
        }

        for (int scan = index + 1; scan < boundaries.length - 1
                && boundaries[scan] < lineEnd; scan++) {
            int candidateClass = SoulKeysVimMotion.wordClassAt(
                    text, boundaries[scan], false);
            if (candidateClass != 0 && candidateClass != 3) {
                return collectWord(text, boundaries, scan, candidateClass);
            }
        }
        return null;
    }

    private static String collectWord(
            String text, int[] boundaries, int index, int wordClass) {
        int first = index;
        int last = index + 1;
        while (first > 0 && SoulKeysVimMotion.wordClassAt(
                text, boundaries[first - 1], false) == wordClass) first--;
        while (last < boundaries.length - 1 && SoulKeysVimMotion.wordClassAt(
                text, boundaries[last], false) == wordClass) last++;
        return text.substring(boundaries[first], boundaries[last]);
    }

    private static boolean isKeywordClass(String text, int offset, int wordClass) {
        return wordClass == 1;
    }

    private static boolean isExtendedPictographic(int codePoint) {
        return (codePoint >= 0x1F000 && codePoint <= 0x1FAFF)
                || (codePoint >= 0x2300 && codePoint <= 0x23FF)
                || (codePoint >= 0x2600 && codePoint <= 0x27BF)
                || codePoint == 0x00A9 || codePoint == 0x00AE
                || codePoint == 0x203C || codePoint == 0x2049
                || codePoint == 0x2122 || codePoint == 0x2139;
    }

    private static Match find(String text, String query, int origin,
            boolean backwards, int count) {
        return find(text, query, origin, backwards, count, false);
    }

    private static Match find(String text, String query, int origin,
            boolean backwards, int count, boolean wholeWord) {
        if (text == null || query == null || query.isEmpty()) {
            return new Match(false, -1, query, backwards);
        }
        int start = SoulKeysVimMotion.snapToBoundary(text,
                Math.max(0, Math.min(text.length(), origin)));
        int current = start;
        int target = -1;
        int repetitions = Math.max(1, Math.min(9999, count));
        for (int i = 0; i < repetitions; i++) {
            target = backwards ? findBackward(text, query, current, wholeWord)
                    : findForward(text, query, current, wholeWord);
            if (target < 0) return new Match(false, -1, query, backwards);
            current = target;
        }
        return new Match(true, target, query, backwards);
    }

    private static int findForward(String text, String query, int origin,
            boolean wholeWord) {
        int after = SoulKeysVimMotion.nextBoundary(text, origin);
        int found = scanForward(text, query, after, text.length(), wholeWord);
        if (found >= 0) return found;
        // The wrapped interval ends strictly before the original cursor.
        return scanForward(text, query, 0, Math.max(0, origin), wholeWord);
    }

    private static int findBackward(String text, String query, int origin,
            boolean wholeWord) {
        int before = origin <= 0 ? -1
                : SoulKeysVimMotion.previousBoundary(text, origin);
        int found = before < 0 ? -1 : scanBackward(text, query, before, wholeWord);
        if (found >= 0) return found;
        // The wrapped interval starts strictly after the original cursor.
        return scanBackwardAbove(text, query, text.length(), origin, wholeWord);
    }

    private static int scanForward(String text, String query, int start, int end,
            boolean wholeWord) {
        int position = Math.max(0, start);
        while (position < end) {
            int matchEnd = position + query.length();
            if (matchEnd <= text.length() && text.startsWith(query, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, matchEnd)
                    && (!wholeWord || isWholeWordMatch(text, position, matchEnd, query))) {
                return position;
            }
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return -1;
    }

    private static int scanBackward(String text, String query, int start,
            boolean wholeWord) {
        return scanBackwardAbove(text, query, start, -1, wholeWord);
    }

    private static int scanBackwardAbove(String text, String query, int start,
            int exclusiveMinimum, boolean wholeWord) {
        int position = Math.min(start, text.length());
        while (position > exclusiveMinimum) {
            int matchEnd = position + query.length();
            if (matchEnd <= text.length() && text.startsWith(query, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, matchEnd)
                    && (!wholeWord || isWholeWordMatch(text, position, matchEnd, query))) {
                return position;
            }
            if (position == 0) break;
            int previous = SoulKeysVimMotion.previousBoundary(text, position);
            if (previous >= position) break;
            position = previous;
        }
        return -1;
    }

    private static boolean isWholeWordMatch(
            String text, int start, int end, String query) {
        int wordClass = SoulKeysVimMotion.wordClassAt(query, 0, false);
        if (wordClass == 0 || wordClass == 3) return false;
        if (start > 0) {
            int before = SoulKeysVimMotion.previousBoundary(text, start);
            if (SoulKeysVimMotion.wordClassAt(text, before, false) == wordClass) return false;
        }
        return end >= text.length()
                || SoulKeysVimMotion.wordClassAt(text, end, false) != wordClass;
    }

    private static int boundaryIndex(int[] boundaries, int cursor) {
        for (int i = 0; i < boundaries.length; i++) {
            if (boundaries[i] == cursor) return i;
            if (boundaries[i] > cursor) return Math.max(0, i - 1);
        }
        return boundaries.length - 1;
    }

    private static boolean isWordCodePoint(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isLetterOrDigit(codePoint) || codePoint == '_'
                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }
}
