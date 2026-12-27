package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Behavioral tests for grapheme boundaries, Vim motions and operator ranges. */
final class SoulKeysVimMotionTest {
    private SoulKeysVimMotionTest() {
    }

    static void run() {
        testGraphemeBoundaries();
        testHorizontalAndLineMotions();
        testWordMotions();
        testOperatorRanges();
        testFindAndDelimiterMotions();
        testParagraphAndVerticalMotions();
    }

    private static void testGraphemeBoundaries() {
        check(SoulKeysVimMotion.graphemeCount("abc") == 3,
                "ASCII characters each form one grapheme");
        check(SoulKeysVimMotion.graphemeCount("\uD83D\uDE00") == 1,
                "a supplementary-plane character is one grapheme");
        check(SoulKeysVimMotion.graphemeCount("e\u0301") == 1,
                "a combining accent remains attached to its base");
        check(SoulKeysVimMotion.graphemeCount("\u2708\uFE0F") == 1,
                "emoji variation selectors remain attached");
        check(SoulKeysVimMotion.graphemeCount("\uD83D\uDC4D\uD83C\uDFFD") == 1,
                "emoji skin-tone modifiers remain attached");
        check(SoulKeysVimMotion.graphemeCount("\uD83C\uDDE7\uD83C\uDDED") == 1,
                "a regional-indicator flag pair is one grapheme");
        check(SoulKeysVimMotion.graphemeCount("\uD83C\uDDE6\uD83C\uDDE7\uD83C\uDDE8") == 2,
                "regional indicators pair from left to right");
        check(SoulKeysVimMotion.graphemeCount("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67\u200D\uD83D\uDC66") == 1,
                "a ZWJ family emoji remains one grapheme");
        check(SoulKeysVimMotion.graphemeCount("\u1100\u1161\u11A8") == 1,
                "Hangul LVT sequences form one grapheme");

        String accented = "e\u0301x";
        check(SoulKeysVimMotion.nextBoundary(accented, 0) == 2
                        && SoulKeysVimMotion.previousBoundary(accented, 2) == 0
                        && SoulKeysVimMotion.nextBoundary(accented, 2) == 3,
                "previous/next boundary traverse full combining graphemes");
        check(!SoulKeysVimMotion.isGraphemeBoundary(accented, 1)
                        && SoulKeysVimMotion.snapToBoundary(accented, 1) == 0,
                "a cursor offset inside a grapheme snaps to its start");
    }

    private static void testHorizontalAndLineMotions() {
        String text = "abc\ndef";
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(text, 1, "h", 1, -1, false);
        check(move.supported && move.target == 0,
                "h moves one grapheme left");
        move = SoulKeysVimMotion.move(text, 1, "l", 1, -1, false);
        check(move.supported && move.target == 2,
                "l moves one grapheme right");
        move = SoulKeysVimMotion.move(text, 2, "l", 1, -1, false);
        check(move.target == 2,
                "l does not cross the logical line ending");
        move = SoulKeysVimMotion.move(text, 5, "0", 1, -1, false);
        check(move.target == 4,
                "0 moves to the logical line start");
        move = SoulKeysVimMotion.move("  alpha", 0, "^", 1, -1, false);
        check(move.target == 2,
                "^ moves to the first non-blank grapheme");
        move = SoulKeysVimMotion.move("abc\nxy", 0, "$", 2, -1, true);
        check(move.target == 5 && move.inclusive,
                "counted dollar moves to the final grapheme of the counted line");
        move = SoulKeysVimMotion.move("abc\ndef\nghi", 0, "G", 1, -1, false);
        check(move.target == 8,
                "G without an explicit count moves to the final line");
        move = SoulKeysVimMotion.move("abc\ndef\nghi", 0, "G", 2, -1, true);
        check(move.target == 4,
                "G with an explicit count moves to the requested 1-based line");
        move = SoulKeysVimMotion.move("abc\ndef\nghi", 8, "gg", 1, -1, false);
        check(move.target == 0,
                "gg moves to the first line");
        move = SoulKeysVimMotion.move("abc\ndef\nghi", 8, "gg", 2, -1, true);
        check(move.target == 4,
                "counted gg moves to the requested line");
    }

    private static void testWordMotions() {
        String text = "one two";
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(text, 0, "w", 1, -1, false);
        check(move.target == 4 && !move.inclusive,
                "w moves to the next small-word start");
        move = SoulKeysVimMotion.move(text, 0, "e", 1, -1, false);
        check(move.target == 2 && move.inclusive,
                "e moves to the current small-word end inclusively");
        move = SoulKeysVimMotion.move(text, 4, "b", 1, -1, false);
        check(move.target == 0,
                "b moves to the previous small-word start");
        move = SoulKeysVimMotion.move("one two three", 0, "e", 2, -1, true);
        check(move.target == 6,
                "2e advances to the end of the second word");
        move = SoulKeysVimMotion.move("one", 2, "e", 1, -1, false);
        check(move.target == 2,
                "e at the final word end does not move beyond the document");
        move = SoulKeysVimMotion.move("one two three", 8, "ge", 1, -1, false);
        check(move.target == 6,
                "ge from the next word returns to the previous word end");
        move = SoulKeysVimMotion.move(text, 4, "ge", 1, -1, false);
        check(move.target == 2 && move.inclusive,
                "ge moves to the previous small-word end inclusively");
        move = SoulKeysVimMotion.move("one,two three", 0, "w", 1, -1, false);
        check(move.target == 4,
                "small-word movement treats punctuation as a separator");
        move = SoulKeysVimMotion.move("one,two three", 0, "W", 1, -1, false);
        check(move.target == 8,
                "WORD movement treats punctuation as part of a non-whitespace run");
        move = SoulKeysVimMotion.move("a \uD83D\uDE00 b", 0, "w", 2, -1, false);
        check(move.target == 6,
                "word motion traverses supplementary punctuation without splitting it");
    }

    private static void testOperatorRanges() {
        String text = "one two";
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(text, 0, "w", 1, -1, false);
        SoulKeysVimMotion.Range range = SoulKeysVimMotion.operatorRange(text, 0, move);
        check(range != null && range.start == 0 && range.end == 4
                        && range.kind == SoulKeysVimMotion.RangeKind.CHARACTERWISE,
                "dw is exclusive through the separator before the next word");
        move = SoulKeysVimMotion.move(text, 0, "e", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange(text, 0, move);
        check(range != null && range.start == 0 && range.end == 3,
                "de includes the final grapheme of the word");
        move = SoulKeysVimMotion.move("abc\ndef\nghi", 1, "j", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange("abc\ndef\nghi", 1, move);
        check(range != null && range.start == 0 && range.end == 8
                        && range.kind == SoulKeysVimMotion.RangeKind.LINEWISE,
                "dj plans a whole-line range including the line boundary");
        move = SoulKeysVimMotion.move("a\uD83D\uDE00b", 0, "l", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange("a\uD83D\uDE00b", 0, move);
        check(range != null && range.start == 0 && range.end == 1,
                "characterwise ranges never split supplementary graphemes");
    }

    private static void testFindAndDelimiterMotions() {
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move("abcxdef", 0, "fx", 1, -1, false);
        check(move.supported && move.found && move.target == 3 && move.inclusive,
                "fx finds the next target grapheme on the current line");
        move = SoulKeysVimMotion.move("abcxdef", 0, "tx", 1, -1, false);
        check(move.found && move.target == 2,
                "tx lands immediately before its target");
        move = SoulKeysVimMotion.move("abc", 0, "fz", 1, -1, false);
        check(move.supported && !move.found && move.target == 0,
                "a missing find target is a safe no-op");
        move = SoulKeysVimMotion.move("call(a[bc])", 4, "%", 1, -1, false);
        check(move.found && move.target == 10,
                "percent finds the matching nested delimiter");
        move = SoulKeysVimMotion.move("no brackets", 0, "%", 1, -1, false);
        check(!move.found,
                "percent with no nearby delimiter is a no-op");
    }

    private static void testParagraphAndVerticalMotions() {
        String text = "abcd\nxy\nabcdef";
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(text, 2, "j", 1, -1, false);
        check(move.target == 6 && move.goalColumn == 2,
                "j keeps the preferred grapheme column when a line is shorter");
        move = SoulKeysVimMotion.move(text, 6, "j", 1, move.goalColumn, false);
        check(move.target == 10 && move.goalColumn == 2,
                "vertical movement restores the preferred column on a longer line");
        move = SoulKeysVimMotion.move("one\n\ntwo\n\nthree", 0, "}", 1, -1, false);
        check(move.target == 5,
                "right brace moves to the next paragraph start");
        move = SoulKeysVimMotion.move("one\n\ntwo", 7, "{", 1, -1, false);
        check(move.target == 0,
                "left brace moves to the previous paragraph start");
        move = SoulKeysVimMotion.move("abc\ndef", 1, "gj", 1, -1, false);
        check(!move.supported,
                "visual-row movement is unsupported until the Android host provides viewport geometry");
    }
}
