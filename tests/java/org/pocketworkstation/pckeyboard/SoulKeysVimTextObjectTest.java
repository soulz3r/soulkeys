package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Behavioral tests for inner/around Vim text-object range selection. */
final class SoulKeysVimTextObjectTest {
    private SoulKeysVimTextObjectTest() {
    }

    static void run() {
        testWords();
        testQuotes();
        testDelimiters();
        testSentences();
        testParagraphs();
        testTags();
        testMissingObjects();
    }

    private static void testWords() {
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select("hello world", 2, "iw", 1);
        check(selection.supported && selection.found
                        && selection.range.start == 0 && selection.range.end == 5,
                "iw selects the current small word without adjacent whitespace");

        selection = SoulKeysVimTextObject.select("hello world", 2, "aw", 1);
        check(selection.found && selection.range.start == 0 && selection.range.end == 6,
                "aw prefers the trailing separator when one exists");

        selection = SoulKeysVimTextObject.select("  hello", 3, "aw", 1);
        check(selection.found && selection.range.start == 0 && selection.range.end == 7,
                "aw includes leading whitespace when no trailing separator exists");

        selection = SoulKeysVimTextObject.select("hello,world next", 6, "iW", 1);
        check(selection.found && selection.range.start == 0 && selection.range.end == 11,
                "iW treats punctuation as part of one non-whitespace WORD");

        selection = SoulKeysVimTextObject.select("one two three", 1, "iw", 2);
        check(selection.found && selection.range.start == 0 && selection.range.end == 7,
                "a counted inner-word object spans the requested number of words");
        selection = SoulKeysVimTextObject.select("hello, world", 5, "iw", 1);
        check(selection.found
                        && "hello, world".substring(
                                selection.range.start, selection.range.end).equals(","),
                "iw treats punctuation runs as small words");
        selection = SoulKeysVimTextObject.select("hello, world", 5, "aw", 1);
        check(selection.found
                        && "hello, world".substring(
                                selection.range.start, selection.range.end).equals(", "),
                "aw includes the separator following a punctuation word");
        selection = SoulKeysVimTextObject.select("hello   world", 6, "iw", 1);
        check(selection.found
                        && "hello   world".substring(
                                selection.range.start, selection.range.end).equals("   "),
                "iw on whitespace selects the contiguous whitespace run");
        selection = SoulKeysVimTextObject.select("hello   world", 6, "aw", 1);
        check(selection.found
                        && "hello   world".substring(
                                selection.range.start, selection.range.end).equals("   world"),
                "aw on whitespace includes the following word");
        selection = SoulKeysVimTextObject.select("latin漢字😀,x", 5, "iw", 1);
        check(selection.found
                        && "latin漢字😀,x".substring(
                                selection.range.start, selection.range.end).equals("漢字"),
                "iw selects the CJK word class independently from Latin letters");
    }

    private static void testQuotes() {
        String text = "say \"hello world\" now";
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select(text, 8, "i\"", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("hello world"),
                "inner double-quote object excludes both quotes");

        selection = SoulKeysVimTextObject.select(text, 8, "a\"", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("\"hello world\""),
                "around double-quote object includes both quotes");

        text = "say 'hello' now";
        selection = SoulKeysVimTextObject.select(text, 7, "i'", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("hello"),
                "single-quote object selects the nearest unescaped pair");

        String tick = String.valueOf((char) 96);
        text = "say " + tick + "hello" + tick + " now";
        selection = SoulKeysVimTextObject.select(text, 7, "i" + tick, 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("hello"),
                "backtick quote objects are supported without an Ex parser");
    }

    private static void testDelimiters() {
        String text = "f(a[b]c)";
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select(text, 4, "i[", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("b"),
                "inner square-bracket object selects only its content");

        selection = SoulKeysVimTextObject.select(text, 4, "a[", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("[b]"),
                "around square-bracket object includes its delimiters");

        text = "call(a(b)c)";
        selection = SoulKeysVimTextObject.select(text, 7, "i(", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("b"),
                "nested parenthesis selection chooses the nearest enclosing pair");

        selection = SoulKeysVimTextObject.select(text, 7, "a)", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("(b)"),
                "closing-delimiter alias selects the same balanced pair");

        selection = SoulKeysVimTextObject.select(text, 7, "ib", 2);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("a(b)c"),
                "counted ib expands to the inner contents of the enclosing parenthesis block");
        selection = SoulKeysVimTextObject.select(text, 7, "ab", 2);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("(a(b)c)"),
                "counted ab expands to the requested around parenthesis block");

        text = "f{a{b}c}";
        selection = SoulKeysVimTextObject.select(text, 4, "iB", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("b"),
                "iB selects the inner brace block");
        selection = SoulKeysVimTextObject.select(text, 4, "aB", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("{b}"),
                "aB includes the braces around a block");

        text = "wrap <node>value</node> tail";
        selection = SoulKeysVimTextObject.select(text, 7, "i<", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("node"),
                "i< selects the contents of the nearest angle block");
        selection = SoulKeysVimTextObject.select(text, 7, "a>", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("<node>"),
                "a> is an alias for the around angle block");

        text = "f(a\\)b)";
        selection = SoulKeysVimTextObject.select(text, 4, "i(", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("a\\)b"),
                "escaped closing delimiters do not terminate an enclosing block");
    }

    private static void testSentences() {
        String text = "One. Two!)\n\nThree?";
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select(text, 1, "is", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("One."),
                "is selects the current sentence without following whitespace");
        selection = SoulKeysVimTextObject.select(text, 1, "as", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("One. "),
                "as includes the adjacent trailing sentence separator");
        selection = SoulKeysVimTextObject.select(text, 1, "is", 2);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("One. Two!)"),
                "a counted sentence object spans the requested sentence count");
    }

    private static void testParagraphs() {
        String text = "alpha\nbeta\n\nnext\nparagraph\n\nlast";
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select(text, 2, "ip", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("alpha\nbeta"),
                "ip selects all non-blank lines in the current paragraph");

        selection = SoulKeysVimTextObject.select(text, 2, "ap", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("alpha\nbeta\n\n"),
                "ap includes the adjacent blank-line separator");

        selection = SoulKeysVimTextObject.select(text, 16, "ip", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("next\nparagraph"),
                "paragraph object resolves the paragraph under the cursor");

        String unicodeSeparator = "alpha\n\u00A0\nnext";
        selection = SoulKeysVimTextObject.select(unicodeSeparator, 2, "ap", 1);
        check(selection.found
                        && unicodeSeparator.substring(selection.range.start, selection.range.end)
                                .equals("alpha\n\u00A0\n"),
                "ap recognizes non-breaking-space-only lines as paragraph separators");
    }

    private static void testTags() {
        String text = "<root><node data=\">\">value</node></root>";
        int cursor = text.indexOf("value") + 1;
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select(text, cursor, "it", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("value"),
                "it matches nested tag names and ignores > characters inside quoted attributes");
        selection = SoulKeysVimTextObject.select(text, cursor, "at", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("<node data=\">\">value</node>"),
                "at includes the matching opening and closing tags");
        selection = SoulKeysVimTextObject.select(text, cursor, "at", 2);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("<root><node data=\">\">value</node></root>"),
                "counted at expands to the enclosing parent tag");

        text = "<root><br/><item>ok</item></root>";
        selection = SoulKeysVimTextObject.select(text, text.indexOf("ok"), "it", 1);
        check(selection.found && text.substring(selection.range.start, selection.range.end)
                        .equals("ok"),
                "self-closing and void tags do not corrupt tag pairing");

        selection = SoulKeysVimTextObject.select("<root><item>oops</root>", 14, "it", 1);
        check(!selection.found,
                "malformed tag nesting never fabricates a tag block");
    }

    private static void testMissingObjects() {
        SoulKeysVimTextObject.Selection selection =
                SoulKeysVimTextObject.select("unclosed ( text", 10, "i(", 1);
        check(selection.supported && !selection.found,
                "unmatched delimiters do not fabricate a text-object range");

        selection = SoulKeysVimTextObject.select("plain text", 2, "i\"", 1);
        check(selection.supported && !selection.found,
                "missing quote pairs report a safe no-op");

        selection = SoulKeysVimTextObject.select("  ", 1, "iw", 1);
        check(selection.supported && selection.found
                        && selection.range.start == 0 && selection.range.end == 2,
                "iw on whitespace selects the full whitespace run");
    }
}
