package org.pocketworkstation.pckeyboard;

/** Resolves Vim inner/around text objects to explicit UTF-16 edit ranges. */
public final class SoulKeysVimTextObject {
    public static final class Selection {
        public final boolean supported;
        public final boolean found;
        public final SoulKeysVimMotion.Range range;

        private Selection(boolean supported, boolean found, SoulKeysVimMotion.Range range) {
            this.supported = supported;
            this.found = found;
            this.range = range;
        }
    }

    private static final class Pair {
        final int open;
        final int close;

        Pair(int open, int close) {
            this.open = open;
            this.close = close;
        }
    }

    private SoulKeysVimTextObject() {
    }

    public static Selection select(String text, int cursor, String object, int count) {
        if (text == null || object == null || object.length() < 2
                || cursor < 0 || cursor > text.length()) {
            return unsupported();
        }
        int point = SoulKeysVimMotion.snapToBoundary(text, cursor);
        boolean around = object.charAt(0) == 'a';
        char kind = object.charAt(1);
        int repetitions = Math.max(1, Math.min(9999, count));

        if (kind == 'w' || kind == 'W') {
            return selectWord(text, point, kind == 'W', around, repetitions);
        }
        if (kind == 's') {
            SoulKeysVimMotion.Range range =
                    SoulKeysVimMotion.sentenceRange(text, point, repetitions, around);
            return range == null ? notFound()
                    : new Selection(true, true, range);
        }
        if (kind == 'p') return selectParagraph(text, point, around, repetitions);
        if (kind == 't') return selectTag(text, point, around, repetitions);
        if (kind == '"' || kind == '\'' || kind == 96) {
            return selectQuote(text, point, kind, around, repetitions);
        }

        char open = opening(kind);
        char close = closing(kind);
        if (open != 0 && close != 0) {
            return selectDelimited(text, point, open, close, around, repetitions);
        }
        return unsupported();
    }

    private static Selection selectWord(String text, int cursor,
            boolean bigWord, boolean around, int count) {
        int[] bounds = SoulKeysVimMotion.graphemeBoundaries(text);
        if (bounds.length < 2) return notFound();
        int index = boundaryIndex(bounds, cursor);
        if (index >= bounds.length - 1) index = bounds.length - 2;
        if (index < 0) return notFound();

        int wordClass = SoulKeysVimMotion.wordClassAt(
                text, bounds[index], bigWord);
        int startIndex = index;
        int endIndex = index + 1;

        if (wordClass == 0) {
            while (startIndex > 0 && SoulKeysVimMotion.wordClassAt(
                    text, bounds[startIndex - 1], bigWord) == 0) startIndex--;
            while (endIndex < bounds.length - 1 && SoulKeysVimMotion.wordClassAt(
                    text, bounds[endIndex], bigWord) == 0) endIndex++;
            if (around) {
                int nextClass = endIndex < bounds.length - 1
                        ? SoulKeysVimMotion.wordClassAt(text, bounds[endIndex], bigWord) : 0;
                if (nextClass != 0) {
                    while (endIndex < bounds.length - 1
                            && SoulKeysVimMotion.wordClassAt(
                                    text, bounds[endIndex], bigWord) == nextClass) endIndex++;
                } else {
                    int previousClass = startIndex > 0
                            ? SoulKeysVimMotion.wordClassAt(
                                    text, bounds[startIndex - 1], bigWord) : 0;
                    while (startIndex > 0 && previousClass != 0
                            && SoulKeysVimMotion.wordClassAt(
                                    text, bounds[startIndex - 1], bigWord) == previousClass) {
                        startIndex--;
                    }
                }
            }
            return found(bounds[startIndex], bounds[endIndex],
                    SoulKeysVimMotion.RangeKind.CHARACTERWISE);
        }

        while (startIndex > 0 && SoulKeysVimMotion.wordClassAt(
                text, bounds[startIndex - 1], bigWord) == wordClass) startIndex--;
        while (endIndex < bounds.length - 1 && SoulKeysVimMotion.wordClassAt(
                text, bounds[endIndex], bigWord) == wordClass) endIndex++;

        for (int i = 1; i < count; i++) {
            int next = endIndex;
            while (next < bounds.length - 1
                    && SoulKeysVimMotion.wordClassAt(text, bounds[next], bigWord) == 0) next++;
            if (next >= bounds.length - 1) break;
            int nextClass = SoulKeysVimMotion.wordClassAt(text, bounds[next], bigWord);
            endIndex = next + 1;
            while (endIndex < bounds.length - 1
                    && SoulKeysVimMotion.wordClassAt(
                            text, bounds[endIndex], bigWord) == nextClass) endIndex++;
        }

        int start = bounds[startIndex];
        int end = bounds[endIndex];
        if (around) {
            int trailing = endIndex;
            while (trailing < bounds.length - 1
                    && SoulKeysVimMotion.isWhitespaceAt(text, bounds[trailing])) trailing++;
            if (trailing > endIndex) {
                end = bounds[trailing];
            } else {
                int leading = startIndex;
                while (leading > 0
                        && SoulKeysVimMotion.isWhitespaceAt(
                                text, bounds[leading - 1])) leading--;
                start = bounds[leading];
            }
        }
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectQuote(String text, int cursor,
            char quote, boolean around, int count) {
        int lineStart = SoulKeysVimMotion.lineStart(text, cursor);
        int lineEnd = SoulKeysVimMotion.lineEnd(text, cursor);
        Pair best = null;
        int open = -1;
        int position = lineStart;
        while (position < lineEnd) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            if (text.charAt(position) == quote && !isEscaped(text, position)) {
                if (open < 0) {
                    open = position;
                } else {
                    Pair candidate = new Pair(open, position);
                    if (cursor >= candidate.open && cursor <= candidate.close
                            && (best == null || candidate.close - candidate.open
                                    < best.close - best.open)) {
                        best = candidate;
                    }
                    open = -1;
                }
            }
            position = next;
        }
        if (best == null) return notFound();
        int start = around ? best.open : SoulKeysVimMotion.nextBoundary(text, best.open);
        int end = around ? SoulKeysVimMotion.nextBoundary(text, best.close) : best.close;
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectDelimited(String text, int cursor,
            char open, char close, boolean around, int count) {
        java.util.ArrayList<Pair> enclosing = new java.util.ArrayList<Pair>();
        int position = 0;
        while (position < text.length()) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            if (text.charAt(position) == open && !isEscaped(text, position)) {
                int depth = 1;
                int scan = next;
                while (scan < text.length()) {
                    int scanNext = SoulKeysVimMotion.nextBoundary(text, scan);
                    if (!isEscaped(text, scan)) {
                        if (text.charAt(scan) == open) depth++;
                        else if (text.charAt(scan) == close) {
                            depth--;
                            if (depth == 0) {
                                if (cursor >= position && cursor <= scan) {
                                    enclosing.add(new Pair(position, scan));
                                }
                                break;
                            }
                        }
                    }
                    if (scanNext <= scan) break;
                    scan = scanNext;
                }
            }
            position = next;
        }
        if (enclosing.isEmpty()) return notFound();
        java.util.Collections.sort(enclosing, (left, right) ->
                Integer.compare(right.open, left.open));
        if (count > enclosing.size()) return notFound();
        Pair selected = enclosing.get(count - 1);
        int start = around ? selected.open
                : SoulKeysVimMotion.nextBoundary(text, selected.open);
        int end = around ? SoulKeysVimMotion.nextBoundary(text, selected.close)
                : selected.close;
        if (!around && start >= end) return notFound();
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectParagraph(String text, int cursor,
            boolean around, int count) {
        if (text.isEmpty()) return notFound();
        int line = SoulKeysVimMotion.lineNumber(text, cursor);
        int total = SoulKeysVimMotion.lineCount(text);
        int startLine = line;
        int endLine = line;
        boolean blank = isBlankLine(text, line);

        if (blank) {
            while (startLine > 0 && isBlankLine(text, startLine - 1)) startLine--;
            while (endLine + 1 < total && isBlankLine(text, endLine + 1)) endLine++;
            if (!around) {
                int start = SoulKeysVimMotion.lineStartByNumber(text, startLine);
                int last = SoulKeysVimMotion.lineStartByNumber(text, endLine);
                int end = SoulKeysVimMotion.lineEnd(text, last);
                return found(start, end, SoulKeysVimMotion.RangeKind.LINEWISE);
            }
            int next = endLine + 1;
            if (next < total) {
                endLine = paragraphEndLine(text, next);
            } else if (startLine > 0) {
                startLine = paragraphStartLine(text, startLine - 1);
            }
        } else {
            startLine = paragraphStartLine(text, line);
            endLine = paragraphEndLine(text, line);
        }

        for (int i = 1; i < count; i++) {
            int candidate = endLine + 1;
            while (candidate < total
                    && SoulKeysVimMotion.isParagraphBoundaryAt(text,
                            SoulKeysVimMotion.lineStartByNumber(text, candidate), true)) {
                candidate++;
            }
            if (candidate >= total) break;
            endLine = paragraphEndLine(text, candidate);
        }

        int start = SoulKeysVimMotion.lineStartByNumber(text, startLine);
        int lastStart = SoulKeysVimMotion.lineStartByNumber(text, endLine);
        int end = SoulKeysVimMotion.lineEnd(text, lastStart);
        if (around && !blank) {
            int nextLine = endLine + 1;
            if (nextLine < total && isBlankLine(text, nextLine)) {
                while (nextLine < total && isBlankLine(text, nextLine)) nextLine++;
                end = nextLine < total
                        ? SoulKeysVimMotion.lineStartByNumber(text, nextLine)
                        : text.length();
            } else if (startLine > 0 && isBlankLine(text, startLine - 1)) {
                int previous = startLine - 1;
                while (previous > 0 && isBlankLine(text, previous - 1)) previous--;
                start = SoulKeysVimMotion.lineStartByNumber(text, previous);
            }
        }
        return found(start, end, SoulKeysVimMotion.RangeKind.LINEWISE);
    }

    private static int paragraphStartLine(String text, int line) {
        int start = Math.max(0, Math.min(SoulKeysVimMotion.lineCount(text) - 1, line));
        while (start > 0) {
            int previous = start - 1;
            int previousStart = SoulKeysVimMotion.lineStartByNumber(text, previous);
            if (SoulKeysVimMotion.isParagraphBoundaryAt(text, previousStart, true)) break;
            start = previous;
        }
        return start;
    }

    private static int paragraphEndLine(String text, int line) {
        int total = SoulKeysVimMotion.lineCount(text);
        int end = Math.max(0, Math.min(total - 1, line));
        while (end + 1 < total) {
            int next = end + 1;
            int nextStart = SoulKeysVimMotion.lineStartByNumber(text, next);
            if (SoulKeysVimMotion.isParagraphBoundaryAt(text, nextStart, true)) break;
            end = next;
        }
        return end;
    }

    private static Selection selectTag(String text, int cursor,
            boolean around, int count) {
        java.util.ArrayList<Pair> pairs = new java.util.ArrayList<Pair>();
        java.util.ArrayList<TagOpen> stack = new java.util.ArrayList<TagOpen>();
        int position = 0;
        while (position < text.length()) {
            int open = text.indexOf('<', position);
            if (open < 0 || open >= text.length()) break;
            TagToken token = parseTag(text, open);
            if (token == null) {
                position = open + 1;
                continue;
            }
            position = token.end;
            if (token.closing) {
                if (!stack.isEmpty()) {
                    TagOpen candidate = stack.get(stack.size() - 1);
                    if (candidate.name.equalsIgnoreCase(token.name)) {
                        stack.remove(stack.size() - 1);
                        if (cursor >= candidate.start && cursor <= token.end) {
                            pairs.add(new Pair(candidate.start, token.end));
                        }
                    }
                }
            } else if (!token.selfClosing && !isVoidTag(token.name)) {
                stack.add(new TagOpen(token.name, open, token.end));
            }
        }
        if (pairs.isEmpty()) return notFound();
        java.util.Collections.sort(pairs, (left, right) ->
                Integer.compare(right.open, left.open));
        if (count > pairs.size()) return notFound();
        Pair selected = pairs.get(count - 1);
        TagToken opening = parseTag(text, selected.open);
        TagToken closing = previousTag(text, selected.close - 1);
        if (opening == null || closing == null) return notFound();
        int start = around ? selected.open : opening.end;
        int end = around ? selected.close : closing.start;
        if (start >= end) return notFound();
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static final class TagOpen {
        final String name;
        final int start;
        final int end;

        TagOpen(String name, int start, int end) {
            this.name = name;
            this.start = start;
            this.end = end;
        }
    }

    private static final class TagToken {
        final String name;
        final int start;
        final int end;
        final boolean closing;
        final boolean selfClosing;

        TagToken(String name, int start, int end, boolean closing, boolean selfClosing) {
            this.name = name;
            this.start = start;
            this.end = end;
            this.closing = closing;
            this.selfClosing = selfClosing;
        }
    }

    private static TagToken parseTag(String text, int start) {
        if (start < 0 || start >= text.length() || text.charAt(start) != '<'
                || isEscaped(text, start) || start + 1 >= text.length()) return null;
        if (text.startsWith("<!--", start)) return null;
        int position = start + 1;
        boolean closing = false;
        if (text.charAt(position) == '/') {
            closing = true;
            position++;
        }
        if (position >= text.length()
                || !(Character.isLetter(text.charAt(position))
                    || text.charAt(position) == '_' || text.charAt(position) == ':')) return null;
        int nameStart = position++;
        while (position < text.length()) {
            char ch = text.charAt(position);
            if (!(Character.isLetterOrDigit(ch) || ch == '_' || ch == '-'
                    || ch == ':' || ch == '.')) break;
            position++;
        }
        String name = text.substring(nameStart, position);
        char quote = 0;
        while (position < text.length()) {
            char ch = text.charAt(position++);
            if (quote != 0) {
                if (ch == quote && !isEscaped(text, position - 1)) quote = 0;
            } else if (ch == '"' || ch == '\'') {
                quote = ch;
            } else if (ch == '>') {
                int end = position;
                int scan = end - 2;
                while (scan >= start && Character.isWhitespace(text.charAt(scan))) scan--;
                boolean selfClosing = !closing && scan >= start && text.charAt(scan) == '/';
                return new TagToken(name, start, end, closing, selfClosing);
            }
        }
        return null;
    }

    private static TagToken previousTag(String text, int before) {
        int position = text.lastIndexOf('<', Math.max(0, before));
        while (position >= 0) {
            TagToken token = parseTag(text, position);
            if (token != null && token.end - 1 <= before) return token;
            if (position == 0) break;
            position = text.lastIndexOf('<', position - 1);
        }
        return null;
    }

    private static boolean isVoidTag(String name) {
        return "area".equalsIgnoreCase(name) || "base".equalsIgnoreCase(name)
                || "br".equalsIgnoreCase(name) || "col".equalsIgnoreCase(name)
                || "embed".equalsIgnoreCase(name) || "hr".equalsIgnoreCase(name)
                || "img".equalsIgnoreCase(name) || "input".equalsIgnoreCase(name)
                || "link".equalsIgnoreCase(name) || "meta".equalsIgnoreCase(name)
                || "param".equalsIgnoreCase(name) || "source".equalsIgnoreCase(name)
                || "track".equalsIgnoreCase(name) || "wbr".equalsIgnoreCase(name);
    }

    private static boolean isBlankLine(String text, int line) {
        int start = SoulKeysVimMotion.lineStartByNumber(text, line);
        int end = SoulKeysVimMotion.lineEnd(text, start);
        for (int i = start; i < end;) {
            if (!SoulKeysVimMotion.isWhitespaceAt(text, i)) return false;
            int next = SoulKeysVimMotion.nextBoundary(text, i);
            if (next <= i) return false;
            i = next;
        }
        return true;
    }

    private static boolean isBlankLineAt(String text, int start) {
        int end = SoulKeysVimMotion.lineEnd(text, start);
        for (int i = start; i < end;) {
            if (!SoulKeysVimMotion.isWhitespaceAt(text, i)) return false;
            int next = SoulKeysVimMotion.nextBoundary(text, i);
            if (next <= i) return false;
            i = next;
        }
        return true;
    }

    private static boolean isEscaped(String text, int position) {
        int backslashes = 0;
        for (int i = position - 1; i >= 0 && text.charAt(i) == '\\'; i--) backslashes++;
        return backslashes % 2 == 1;
    }

    private static int boundaryIndex(int[] boundaries, int offset) {
        for (int i = 0; i < boundaries.length; i++) {
            if (boundaries[i] == offset) return i;
            if (boundaries[i] > offset) return Math.max(0, i - 1);
        }
        return boundaries.length - 1;
    }

    private static char opening(char kind) {
        if (kind == '(' || kind == ')' || kind == 'b') return '(';
        if (kind == '[' || kind == ']') return '[';
        if (kind == '{' || kind == '}' || kind == 'B') return '{';
        if (kind == '<' || kind == '>') return '<';
        return 0;
    }

    private static char closing(char kind) {
        if (kind == '(' || kind == ')' || kind == 'b') return ')';
        if (kind == '[' || kind == ']') return ']';
        if (kind == '{' || kind == '}' || kind == 'B') return '}';
        if (kind == '<' || kind == '>') return '>';
        return 0;
    }

    private static Selection found(int start, int end, SoulKeysVimMotion.RangeKind kind) {
        if (start < 0 || end < start) return notFound();
        return new Selection(true, true, SoulKeysVimMotion.createRange(start, end, kind));
    }

    private static Selection notFound() {
        return new Selection(true, false, null);
    }

    private static Selection unsupported() {
        return new Selection(false, false, null);
    }
}
