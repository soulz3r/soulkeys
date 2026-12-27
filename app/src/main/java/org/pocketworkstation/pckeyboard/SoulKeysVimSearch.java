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
        }
        return match;
    }

    public synchronized Match repeat(String text, int origin, boolean opposite, int count) {
        if (lastQuery == null || lastQuery.isEmpty()) {
            return new Match(false, -1, null, opposite);
        }
        boolean backwards = opposite ? !lastBackwards : lastBackwards;
        return find(text, lastQuery, origin, backwards, count);
    }

    public synchronized Match searchWord(String text, int cursor,
            boolean backwards, int count) {
        String word = wordUnderCursor(text, cursor);
        if (word == null || word.isEmpty()) return new Match(false, -1, null, backwards);
        Match match = find(text, word, cursor, backwards, count);
        if (match.found) {
            lastQuery = word;
            lastBackwards = backwards;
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
    }

    public static String wordUnderCursor(String text, int cursor) {
        if (text == null || text.isEmpty() || cursor < 0 || cursor > text.length()) return null;
        int[] boundaries = SoulKeysVimMotion.graphemeBoundaries(text);
        int index = boundaryIndex(boundaries, cursor);
        if (index >= boundaries.length - 1 && index > 0) index--;
        if (index < 0 || index >= boundaries.length - 1
                || !isWordCodePoint(text.codePointAt(boundaries[index]))) return null;
        int first = index;
        int last = index + 1;
        while (first > 0 && isWordCodePoint(text.codePointAt(boundaries[first - 1]))) first--;
        while (last < boundaries.length - 1
                && isWordCodePoint(text.codePointAt(boundaries[last]))) last++;
        return text.substring(boundaries[first], boundaries[last]);
    }

    private static Match find(String text, String query, int origin,
            boolean backwards, int count) {
        int start = SoulKeysVimMotion.snapToBoundary(text,
                Math.max(0, Math.min(text.length(), origin)));
        int current = start;
        int target = -1;
        int repetitions = Math.max(1, Math.min(9999, count));
        for (int i = 0; i < repetitions; i++) {
            target = backwards ? findBackward(text, query, current)
                    : findForward(text, query, current);
            if (target < 0) return new Match(false, -1, query, backwards);
            current = target;
        }
        return new Match(true, target, query, backwards);
    }

    private static int findForward(String text, String query, int origin) {
        int after = SoulKeysVimMotion.nextBoundary(text, origin);
        int found = scanForward(text, query, after, text.length());
        if (found >= 0) return found;
        return scanForward(text, query, 0, after);
    }

    private static int findBackward(String text, String query, int origin) {
        int before = SoulKeysVimMotion.previousBoundary(text, origin);
        int found = scanBackward(text, query, before);
        if (found >= 0) return found;
        return scanBackward(text, query, text.length());
    }

    private static int scanForward(String text, String query, int start, int end) {
        int position = Math.max(0, start);
        while (position < end) {
            if (position + query.length() <= text.length()
                    && text.startsWith(query, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position + query.length())) {
                return position;
            }
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return -1;
    }

    private static int scanBackward(String text, String query, int start) {
        int position = Math.min(start, text.length());
        while (position >= 0) {
            if (position + query.length() <= text.length()
                    && text.startsWith(query, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position)
                    && SoulKeysVimMotion.isGraphemeBoundary(text, position + query.length())) {
                return position;
            }
            if (position == 0) break;
            int previous = SoulKeysVimMotion.previousBoundary(text, position);
            if (previous >= position) break;
            position = previous;
        }
        return -1;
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
