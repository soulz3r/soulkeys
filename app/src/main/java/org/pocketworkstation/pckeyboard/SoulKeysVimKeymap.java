package org.pocketworkstation.pckeyboard;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Canonical command vocabulary for the independent SoulKeys Vim grammar. */
public final class SoulKeysVimKeymap {
    public static final int MAX_COUNT = 9999;
    public static final long PREFIX_TIMEOUT_MS = 1500L;

    private static final Set<String> MOTIONS = immutable(
            "h", "j", "k", "l", "w", "W", "e", "E", "b", "B", "ge", "gE",
            "0", "^", "$", "g_", "g0", "g^", "gm", "gM", "g$", "gg", "G", "go",
            "f", "F", "t", "T", ";", ",", "%", "{", "}", "(", ")",
            "[[", "]]", "][", "[]", "g*", "g#", "gn", "gN",
            "+", "-", "_", "|", "H", "M", "L", "gj", "gk");

    private static final Set<String> OPERATORS = immutable(
            "d", "c", "y", ">", "<", "=", "gu", "gU", "g~");

    private static final Set<String> ACTIONS = immutable(
            "insert-before", "insert-after", "insert-line-start", "insert-line-end",
            "open-line-below", "open-line-above", "replace-mode",
            "visual-character", "visual-line", "visual-block", "visual-swap",
            "restore-visual", "delete-character", "delete-previous-character",
            "delete-to-line-end", "change-to-line-end", "yank-line",
            "substitute-character", "substitute-line", "replace-character",
            "join-lines", "toggle-case-character", "put-after", "put-before",
            "undo", "redo", "repeat-change", "jump-older", "jump-newer",
            "search-next", "search-previous", "search-word-forward",
            "search-word-backward", "set-mark", "jump-mark-line",
            "jump-mark-exact", "search-begin-forward", "search-begin-backward",
            "indent-lines", "dedent-lines", "reindent-lines");

    private static final Set<String> TEXT_OBJECTS = immutable(
            "iw", "aw", "iW", "aW", "i\"", "a\"", "i'", "a'",
            "i(", "a(", "i)", "a)", "i[", "a[", "i]", "a]",
            "i{", "a{", "i}", "a}", "i<", "a<", "i>", "a>",
            "ib", "ab", "iB", "aB", "is", "as", "it", "at", "ip", "ap");

    private static final Set<String> REGISTERS = buildRegisters();

    private SoulKeysVimKeymap() {
    }

    private static Set<String> immutable(String... values) {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(values)));
    }

    private static Set<String> buildRegisters() {
        LinkedHashSet<String> values = new LinkedHashSet<String>();
        for (char ch = 'a'; ch <= 'z'; ch++) values.add(String.valueOf(ch));
        for (char ch = 'A'; ch <= 'Z'; ch++) values.add(String.valueOf(ch));
        for (char ch = '0'; ch <= '9'; ch++) values.add(String.valueOf(ch));
        values.add("-");
        values.add("_");
        return Collections.unmodifiableSet(values);
    }

    public static Set<String> motions() {
        return MOTIONS;
    }

    public static Set<String> operators() {
        return OPERATORS;
    }

    public static Set<String> actions() {
        return ACTIONS;
    }

    public static Set<String> textObjects() {
        return TEXT_OBJECTS;
    }

    public static Set<String> registers() {
        return REGISTERS;
    }

    public static boolean isMotion(String motion) {
        return MOTIONS.contains(motion);
    }

    public static boolean isOperator(String operator) {
        return OPERATORS.contains(operator);
    }

    public static boolean isRegister(String register) {
        return register != null && REGISTERS.contains(register);
    }

    public static boolean isTextObject(String object) {
        return TEXT_OBJECTS.contains(object);
    }

    public static boolean isWordObject(String object) {
        return "iw".equals(object) || "aw".equals(object)
                || "iW".equals(object) || "aW".equals(object);
    }

    public static boolean isDelimiterObject(String object) {
        return "i\"".equals(object) || "a\"".equals(object)
                || "i'".equals(object) || "a'".equals(object)
                || "i(".equals(object) || "a(".equals(object)
                || "i)".equals(object) || "a)".equals(object)
                || "i[".equals(object) || "a[".equals(object)
                || "i]".equals(object) || "a]".equals(object)
                || "i{".equals(object) || "a{".equals(object)
                || "i}".equals(object) || "a}".equals(object)
                || "i<".equals(object) || "a<".equals(object)
                || "i>".equals(object) || "a>".equals(object)
                || "ib".equals(object) || "ab".equals(object)
                || "iB".equals(object) || "aB".equals(object);
    }

    public static String backtickObject(boolean around) {
        return (around ? "a" : "i") + ((char) 96);
    }
}
