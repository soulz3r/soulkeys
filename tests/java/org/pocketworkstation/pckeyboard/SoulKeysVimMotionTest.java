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
        testDisplayCellColumns();
        testOperatorRanges();
        testFindAndDelimiterMotions();
        testUnmatchedBlockMotions();
        testMotionRegistry();
        testSectionSentenceAndLineTailMotions();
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
        check(SoulKeysVimMotion.graphemeCount("\u0995\u09CD\u09B7") == 1,
                "Bengali consonant-virama-consonant sequences form one grapheme");
        check(SoulKeysVimMotion.graphemeCount("\u0915\u094D\u200D\u0937") == 1,
                "Indic virama-ZWJ conjuncts remain one grapheme");
        check(SoulKeysVimMotion.graphemeCount("#\uFE0F\u20E3") == 1,
                "emoji keycap sequences remain one grapheme");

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
        move = SoulKeysVimMotion.move("\u00A0  alpha", 0, "^", 1, -1, false);
        check(move.target == 3,
                "^ treats non-breaking space as Vim whitespace");
        move = SoulKeysVimMotion.move("\u00A0  alpha\nnext", 0, "gg", 1, -1, false);
        check(move.target == 3,
                "gg skips the complete Unicode whitespace prefix on its target line");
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
        move = SoulKeysVimMotion.move("abc", 2, "go", 1, -1, false);
        check(move.target == 0 && !move.linewise,
                "go defaults to the first byte of the buffer");
        move = SoulKeysVimMotion.move("abc\nxyz", 0, "go", 5, -1, true);
        check(move.target == 4,
                "5go moves to the fifth UTF-8 byte");
        move = SoulKeysVimMotion.move("aé😀z", 0, "go", 3, -1, true);
        check(move.target == 1,
                "go never lands inside a UTF-8 multibyte character");
        move = SoulKeysVimMotion.move("aé😀z", 0, "go", 5, -1, true);
        check(move.target == 2,
                "go resolves a byte inside an emoji to the emoji grapheme boundary");
        move = SoulKeysVimMotion.move("aé😀z", 0, "go", 99, -1, true);
        check(move.target == 5,
                "go clamps positions beyond the buffer to the end");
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
        check(move.target == 3,
                "small-word movement treats a punctuation run as its own word");
        move = SoulKeysVimMotion.move("one,two three", 3, "w", 1, -1, false);
        check(move.target == 4,
                "w advances from a punctuation word to the following keyword word");
        move = SoulKeysVimMotion.move("one,two three", 0, "W", 1, -1, false);
        check(move.target == 8,
                "WORD movement treats punctuation as part of a non-whitespace run");
        move = SoulKeysVimMotion.move("one two three", 0, "e", 2, -1, true);
        check(move.target == 6,
                "2e advances from the first word end to the second word end");
        move = SoulKeysVimMotion.move("a \uD83D\uDE00 b", 0, "w", 2, -1, false);
        check(move.target == 5,
                "word motion traverses supplementary punctuation without splitting it");
        move = SoulKeysVimMotion.move("one\n\ntwo", 0, "w", 1, -1, false);
        check(move.target == 4,
                "an empty logical line is a word position for w");
        move = SoulKeysVimMotion.move("one\n\ntwo", 4, "w", 1, -1, false);
        check(move.target == 5,
                "w advances from an empty-line word to the following line");
        move = SoulKeysVimMotion.move("one\n\ntwo", 4, "e", 1, -1, false);
        check(move.target == 7,
                "e skips an empty-line word and lands at the next non-empty word end");
        move = SoulKeysVimMotion.move("one\n\ntwo", 0, "e", 2, -1, true);
        check(move.target == 7,
                "2e skips empty lines consistently with repeated e commands");
        move = SoulKeysVimMotion.move("latin\u6F22\u5B57\uD83D\uDE00,x", 0, "w", 1, -1, false);
        check(move.target == 5,
                "Vim treats a CJK word class as distinct from the preceding Latin word");
        move = SoulKeysVimMotion.move("latin\u6F22\u5B57\uD83D\uDE00,x", 5, "w", 1, -1, false);
        check(move.target == 7,
                "a CJK word motion advances to the following emoji word class");
        move = SoulKeysVimMotion.move("a\u00B2b", 0, "w", 1, -1, false);
        check(move.target == 1,
                "a Unicode subscript number starts a distinct Unicode word class");
        move = SoulKeysVimMotion.move("a\u00B2b", 1, "w", 1, -1, false);
        check(move.target == 2,
                "word motion leaves the subscript class for the following letter class");
    }

    private static void testDisplayCellColumns() {
        check(SoulKeysVimMotion.column("a\tb", 2) == 8,
                "a tab advances to the next eight-cell display stop");
        check(SoulKeysVimMotion.offsetAtColumn("a\tb", 0, 7) == 1,
                "a display column inside a tab resolves to the tab start");
        check(SoulKeysVimMotion.offsetAtColumn("a\tb", 0, 8) == 2,
                "the display column after a tab resolves to the next grapheme");
        check(SoulKeysVimMotion.column("a界b", 2) == 3,
                "wide CJK graphemes occupy two display cells");
        check(SoulKeysVimMotion.offsetAtColumn("a界b", 0, 2) == 1
                        && SoulKeysVimMotion.offsetAtColumn("a界b", 0, 3) == 2,
                "wide grapheme columns resolve without splitting the character");
        check(SoulKeysVimMotion.column("a😀b", 3) == 3,
                "emoji display width contributes two cells");
        check(SoulKeysVimMotion.column("a\u2708\uFE0Fb", 3) == 3,
                "emoji presentation selectors change an ambiguous symbol to two cells");
        check(SoulKeysVimMotion.column("a#\uFE0F\u20E3b", 4) == 3,
                "keycap emoji occupy two display cells");
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(
                "a\tb\n123456789", 2, "j", 1, -1, false);
        check(move.goalColumn == 8 && move.target == 12,
                "j preserves a display-cell column across lines");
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
        move = SoulKeysVimMotion.move("one\ntwo", 0, "w", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange("one\ntwo", 0, move);
        check(range != null && range.start == 0 && range.end == 3
                        && range.kind == SoulKeysVimMotion.RangeKind.CHARACTERWISE,
                "exclusive dw across a single line break preserves the line terminator");
        move = SoulKeysVimMotion.move("one\n\ntwo", 0, "}", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange("one\n\ntwo", 0, move);
        check(range != null && range.kind == SoulKeysVimMotion.RangeKind.LINEWISE
                        && range.start == 0 && range.end == 4,
                "exclusive } from the first non-blank character applies the linewise exception");
        move = SoulKeysVimMotion.move("one\n\ntwo", 1, "}", 1, -1, false);
        range = SoulKeysVimMotion.operatorRange("one\n\ntwo", 1, move);
        check(range != null && range.kind == SoulKeysVimMotion.RangeKind.CHARACTERWISE
                        && range.start == 1 && range.end == 3,
                "exclusive } from inside a line ends at the previous line content boundary");
        move = SoulKeysVimMotion.supportedMove(6, -1, false, false);
        range = SoulKeysVimMotion.operatorRange("first\nmethod();", 0, move, "]m");
        check(range != null && range.kind == SoulKeysVimMotion.RangeKind.CHARACTERWISE
                        && range.start == 0 && range.end == 6,
                "semantic operator motions preserve the provider's exact exclusive line-start target");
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
        move = SoulKeysVimMotion.move("abcxdef", 6, "Fx", 1, -1, false);
        check(move.supported && move.found && move.target == 3 && !move.inclusive,
                "F remains exclusive when moving backward");
        move = SoulKeysVimMotion.move("abcxdef", 6, "Tx", 1, -1, false);
        check(move.supported && move.found && move.target == 4 && !move.inclusive,
                "T remains exclusive when landing after a backward find");
        SoulKeysVimMotion.Range range = SoulKeysVimMotion.operatorRange("abXcdXef", 7,
                SoulKeysVimMotion.move("abXcdXef", 7, "FX", 1, -1, false));
        check(range != null && range.start == 5 && range.end == 7,
                "dF includes the found grapheme but excludes the far cursor endpoint");
        range = SoulKeysVimMotion.operatorRange("abXcdXef", 7,
                SoulKeysVimMotion.move("abXcdXef", 7, "TX", 1, -1, false));
        check(range != null && range.start == 6 && range.end == 7,
                "dT excludes the far cursor endpoint");
        move = SoulKeysVimMotion.move("call(a[bc])", 4, "%", 1, -1, false);
        check(move.found && move.target == 10,
                "percent finds the matching nested delimiter");
        move = SoulKeysVimMotion.move("no brackets", 0, "%", 1, -1, false);
        check(!move.found,
                "percent with no nearby delimiter is a no-op");
        String escaped = "x \\(skip\\) (ok)";
        move = SoulKeysVimMotion.move(escaped, 0, "%", 1, -1, false);
        check(move.found && move.target == escaped.lastIndexOf(')'),
                "percent skips escaped delimiters and finds the next real pair");
        move = SoulKeysVimMotion.move("prefix (inner)", 0, "%", 1, -1, false);
        check(move.found && move.target == 13,
                "percent searches forward when the cursor is not on a delimiter");
        move = SoulKeysVimMotion.move("first line\n(second)", 0, "%", 1, -1, false);
        check(!move.found && move.target == 0,
                "percent never searches for its starting delimiter on a later line");
        String multiline = "(outer\n(inner)\nend)";
        move = SoulKeysVimMotion.move(multiline, 0, "%", 1, -1, false);
        check(move.found && move.target == multiline.length() - 1,
                "percent follows a delimiter pair across logical lines");
        String quoted = "\"(ignored)\" (real)";
        move = SoulKeysVimMotion.move(quoted, 0, "%", 1, -1, false);
        check(move.found && move.target == quoted.lastIndexOf(')'),
                "percent skips matching brackets inside quoted strings");
    }

    private static void testUnmatchedBlockMotions() {
        String nested = "call(outer(inner) tail) after";
        int tail = nested.indexOf("tail");
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(
                nested, tail, "[(", 1, -1, false);
        check(move.supported && move.found && move.target == nested.indexOf('(')
                        && !move.inclusive,
                "[ ( finds the previous unmatched opening parenthesis across nesting");
        move = SoulKeysVimMotion.move(nested, tail, "])", 1, -1, false);
        check(move.supported && move.found && move.target == nested.lastIndexOf(')')
                        && !move.inclusive,
                "] ) finds the next unmatched closing parenthesis across nesting");

        String braces = "{outer {inner} tail} after";
        int braceTail = braces.indexOf("tail");
        move = SoulKeysVimMotion.move(braces, braceTail, "[{", 1, -1, false);
        check(move.found && move.target == braces.indexOf('{'),
                "[ { finds the previous unmatched opening brace");
        move = SoulKeysVimMotion.move(braces, braceTail, "]}", 1, -1, false);
        check(move.found && move.target == braces.lastIndexOf('}'),
                "] } finds the next unmatched closing brace");

        move = SoulKeysVimMotion.move("(a) )", 1, "])", 2, -1, true);
        check(move.found && move.target == 4,
                "a count repeats unmatched-close navigation without treating earlier text as current nesting");
        move = SoulKeysVimMotion.move("plain text", 0, "[(", 1, -1, false);
        check(move.supported && !move.found && move.target == 0,
                "unmatched-block motions fail as safe no-ops when no delimiter exists");

        String operatorText = "foo(bar)baz";
        move = SoulKeysVimMotion.move(operatorText, 4, "])", 1, -1, false);
        SoulKeysVimMotion.Range range =
                SoulKeysVimMotion.operatorRange(operatorText, 4, move);
        check(range != null && range.start == 4 && range.end == 7
                        && range.kind == SoulKeysVimMotion.RangeKind.CHARACTERWISE,
                "d]) uses an exclusive range and does not consume the closing delimiter");
    }

    private static void testMotionRegistry() {
        check(SoulKeysVimKeymap.motions().equals(SoulKeysVimMotionRegistry.sequences()),
                "the parser keymap and motion registry share one authoritative vocabulary");
        for (SoulKeysVimMotionRegistry.Spec spec : SoulKeysVimMotionRegistry.all()) {
            check(spec != null && spec.sequence != null && !spec.sequence.isEmpty()
                            && SoulKeysVimMotionRegistry.get(spec.sequence) == spec
                            && spec.supportsOperator && spec.supportsVisual,
                    "every registered built-in motion exposes invocation metadata");
        }
        check(SoulKeysVimMotionRegistry.requiresViewport("gj")
                        && SoulKeysVimMotionRegistry.requiresViewport("g0")
                        && !SoulKeysVimMotionRegistry.requiresViewport("w")
                        && SoulKeysVimMotionRegistry.requiresSearchSelection("gn")
                        && SoulKeysVimMotionRegistry.requiresSemanticProvider("]m"),
                "the registry identifies viewport and search-selection providers explicitly");
        check(!SoulKeysVimKeymap.isMotion("g*") && !SoulKeysVimKeymap.isMotion("g#"),
                "partial-word search commands are not misclassified as operator motions");
    }

    private static void testSectionSentenceAndLineTailMotions() {
        SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(
                "abc  \ndef", 0, "g_", 1, -1, false);
        check(move.supported && move.target == 2 && move.inclusive,
                "g_ moves to the final non-blank grapheme on the line");
        move = SoulKeysVimMotion.move("abc  \nxyz  \nq", 0, "g_", 2, -1, true);
        check(move.target == 8 && move.inclusive,
                "2g_ moves to the final non-blank grapheme two lines down");
        move = SoulKeysVimMotion.move(
                "before\n.SH NAME\nbody\n{\ninside\n}\nend",
                0, "]]", 1, -1, false);
        check(move.found && move.target == 7,
                "]] finds the next section heading at column zero");
        move = SoulKeysVimMotion.move(
                "before\n.SH NAME\nbody\n{\ninside\n}\nend",
                32, "[]", 1, -1, false);
        check(move.found && move.target == 30,
                "[] searches backward for a first-column closing brace");
        String sectionText = "before\n{one\n}\n.SH second\nbody\n{two\n}\n.SH third\nend";
        move = SoulKeysVimMotion.move(sectionText, 0, "]]", 2, -1, true);
        check(move.found && move.target == sectionText.indexOf(".SH second"),
                "2]] counts section and first-column brace boundaries");
        move = SoulKeysVimMotion.move(sectionText, sectionText.length() - 1,
                "[[", 2, -1, true);
        check(move.found && move.target == sectionText.indexOf("{two"),
                "2[[ counts backward across section and brace boundaries");
        move = SoulKeysVimMotion.move(sectionText, 0, "][", 1, -1, false);
        check(move.found && move.target == sectionText.indexOf('}'),
                "][ targets the next first-column closing brace");
        move = SoulKeysVimMotion.move(sectionText, sectionText.length() - 1,
                "[]", 1, -1, false);
        check(move.found && move.target == sectionText.lastIndexOf('}'),
                "[] targets the previous first-column closing brace");
        String braceOnly = "start\n.SH section\nbody\n}\nend";
        move = SoulKeysVimMotion.move(braceOnly, 0, "][", 1, -1, false);
        check(move.found && move.target == braceOnly.indexOf('}'),
                "][ skips section headings and finds only a closing brace");
        move = SoulKeysVimMotion.move(braceOnly, braceOnly.length() - 1,
                "[]", 1, -1, false);
        check(move.found && move.target == braceOnly.indexOf('}'),
                "[] skips section headings when searching backward");
        move = SoulKeysVimMotion.move(
                "First sentence.) Next sentence!\n\nThird.", 0, ")", 1, -1, false);
        check(move.target == 17 && !move.inclusive,
                ") skips closing punctuation and whitespace to the next sentence");
        String unicodeSentence = "First.\u00A0Next.";
        move = SoulKeysVimMotion.move(unicodeSentence, 0, ")", 1, -1, false);
        check(move.target == 7,
                ") recognizes a Unicode space separator after sentence punctuation");
        move = SoulKeysVimMotion.move(
                "First sentence. Next sentence!", 20, "(", 1, -1, false);
        check(move.target == 0,
                "( moves to the start of the previous sentence from inside a sentence");
        move = SoulKeysVimMotion.move("abcdefghij", 0, "gM", 1, -1, false);
        check(move.supported && move.target == 5,
                "gM without a count moves to the midpoint of the logical line text");
        move = SoulKeysVimMotion.move("abcdefghij", 0, "gM", 10, -1, true);
        check(move.supported && move.target == 1,
                "10gM moves to ten percent of the logical line text");
        move = SoulKeysVimMotion.move("abcdefghij", 0, "gM", 90, -1, true);
        check(move.supported && move.target == 9,
                "90gM moves near the end of the logical line text");
        move = SoulKeysVimMotion.move("a\tb", 0, "gM", 50, -1, true);
        check(move.target == 1,
                "gM percentage uses display cells when a tab spans several columns");
        move = SoulKeysVimMotion.move("a界bc", 0, "gM", 40, -1, true);
        check(move.target == 1,
                "gM percentage never splits a wide grapheme when targeting its second cell");
        move = SoulKeysVimMotion.move("a界bc", 0, "gM", 60, -1, true);
        check(move.target == 2,
                "gM percentage resolves to the following grapheme at a display-cell boundary");
        move = SoulKeysVimMotion.move("a\nb\nc\nd", 0, "%", 50, -1, true);
        check(move.linewise && move.target == 2,
                "50% moves to the first non-blank character on the midpoint line");
        move = SoulKeysVimMotion.move("one\n.IP item\nbody\nnext", 0, "}", 1, -1, false);
        check(move.target == 4,
                "} recognizes a default nroff paragraph macro at column zero");
        String macroSentence = "First.\n.PP\nSecond.";
        move = SoulKeysVimMotion.move(macroSentence, 0, ")", 1, -1, false);
        check(move.target == macroSentence.indexOf(".PP"),
                ") recognizes a paragraph macro as a sentence boundary");
        move = SoulKeysVimMotion.move("abc \n   \nxyz", 0, "}", 1, -1, false);
        check(move.target == 12,
                "a whitespace-only line is not a Vim paragraph boundary");
        move = SoulKeysVimMotion.move("abc\n\nxyz", 0, "}", 1, -1, false);
        check(move.target == 5,
                "} moves to the first character of the next paragraph after blank lines");
        move = SoulKeysVimMotion.move("one\n\ntwo", 7, "{", 1, -1, false);
        check(move.target == 0,
                "{ moves to the first character of the preceding paragraph");
        move = SoulKeysVimMotion.move("one\n\ntwo\n\nthree", 0, "}", 2, -1, true);
        check(move.target == 10,
                "2} advances to the first character of the second following paragraph");
        move = SoulKeysVimMotion.move("one\ntwo", 4, "$", 2, -1, true);
        check(!move.found && move.target == 4,
                "a counted dollar from the last logical line is rejected without moving");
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
                "right brace moves to the first character of the next paragraph");
        move = SoulKeysVimMotion.move("one\n\ntwo", 7, "{", 1, -1, false);
        check(move.target == 0,
                "left brace moves to the first character of the preceding paragraph");
        for (String viewportMotion : new String[] {
                "g0", "g^", "gm", "g$", "gj", "gk", "H", "M", "L"
        }) {
            move = SoulKeysVimMotion.move("abc\ndef", 1, viewportMotion, 1, -1, false);
            check(!move.supported && !move.found && move.target == 1,
                    viewportMotion + " is unsupported without Android viewport geometry");
        }
    }
}
