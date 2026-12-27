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
        testParagraphs();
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
        check(selection.supported && !selection.found,
                "an inner-word object on whitespace has no fabricated word");
    }
}
