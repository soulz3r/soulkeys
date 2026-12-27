package org.pocketworkstation.pckeyboard;

/** Live, renderer-independent editor status and key-hint model. */
public final class SoulKeysModeLine {
    public static final class Display {
        public final String label;
        public final String hint;
        public final String detail;
        public final String position;
        public final String suggestions;

        public Display(String label, String hint, String detail,
                String position, String suggestions) {
            this.label = label;
            this.hint = hint;
            this.detail = detail;
            this.position = position;
            this.suggestions = suggestions;
        }
    }

    private SoulKeysModeLine() {
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld) {
        return describe(editorMode, terminalOwned, restricted, pendingPrefix,
                searching, searchBackward, searchQuery, markSet, controlHeld,
                altHeld, "", "");
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld,
            String cursorPosition, String availableBindings) {
        String engine = editorMode == null ? "default" : editorMode.trim().toLowerCase();
        if ("emacs".equals(engine) || "vim".equals(engine)) engine = "readline";
        String position = safe(cursorPosition);
        String suggestions = safe(availableBindings);
        if ("vim".equals(engine)) {
            Display vim = vim("NORMAL", pendingPrefix);
            return new Display(vim.label, vim.hint, vim.detail, position, "");
        }
        if ("readline".equals(engine)) {
            if (restricted) return new Display("READLINE", "PRIVATE", "PROTECTED", "", "");
            if (terminalOwned) return new Display("READLINE", "HOST", "TERMINAL", "", "");
            if (searching) return new Display("READLINE",
                    searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 12),
                    position, "");
            if (pendingPrefix != null && !pendingPrefix.isEmpty())
                return new Display("READLINE", pendingPrefix.toUpperCase(), "",
                        "", suggestions);
            if (controlHeld) return new Display("READLINE", "CTRL", "HELD", position, "");
            if (altHeld) return new Display("READLINE", "ALT", "HELD", position, "");
            return new Display("READLINE", "READY", "", position, "");
        }
        if ("emacs".equals(engine)) {
            if (restricted) return new Display("EMACS", "PRIVATE", "PROTECTED", "", "");
            if (terminalOwned) return new Display("EMACS", "HOST", "TERMINAL", "", "");
            if (searching) return new Display("EMACS",
                    searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 12),
                    position, "");
            if (pendingPrefix != null && !pendingPrefix.isEmpty())
                return new Display("EMACS", pendingPrefix.toUpperCase(), "",
                        "", suggestions);
            if (controlHeld) return new Display("EMACS", "CTRL", "HELD", position, "");
            if (altHeld) return new Display("EMACS", "ALT", "HELD", position, "");
            if (markSet) return new Display("EMACS", "MARK", "SET", position, "");
            return new Display("EMACS", "READY", "", position, "");
        }
        return new Display("STANDARD", "HOST", "KEYS", "", "");
    }

    /** Compact line/column position calculated only from a complete, permitted editor snapshot. */
    public static String cursorPosition(CharSequence text, int cursor) {
        if (text == null || cursor < 0 || cursor > text.length()) return "";
        int line = 1;
        int column = 1;
        int offset = 0;
        while (offset < cursor) {
            int codePoint = Character.codePointAt(text, offset);
            int width = Character.charCount(codePoint);
            if (offset + width > cursor) break;
            if (codePoint == '\n') {
                line++;
                column = 1;
            } else if (codePoint == '\r') {
                // CR is part of CRLF and does not add a visible column.
            } else if (codePoint == '\t') {
                int zeroBased = column - 1;
                column = ((zeroBased / 8) + 1) * 8 + 1;
            } else {
                column += displayWidth(codePoint);
            }
            offset += width;
        }
        return "Ln " + line + " · Col " + column;
    }

    private static int displayWidth(int codePoint) {
        int type = Character.getType(codePoint);
        if (type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || Character.isISOControl(codePoint)
                || codePoint == 0x200D
                || (codePoint >= 0xFE00 && codePoint <= 0xFE0F)
                || (codePoint >= 0xE0100 && codePoint <= 0xE01EF)) {
            return 0;
        }
        if (codePoint >= 0x1100 && (
                codePoint <= 0x115F
                || codePoint == 0x2329 || codePoint == 0x232A
                || (codePoint >= 0x2E80 && codePoint <= 0xA4CF && codePoint != 0x303F)
                || (codePoint >= 0xAC00 && codePoint <= 0xD7A3)
                || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                || (codePoint >= 0xFE10 && codePoint <= 0xFE19)
                || (codePoint >= 0xFE30 && codePoint <= 0xFE6F)
                || (codePoint >= 0xFF00 && codePoint <= 0xFF60)
                || (codePoint >= 0xFFE0 && codePoint <= 0xFFE6)
                || (codePoint >= 0x1F300 && codePoint <= 0x1FAFF)
                || (codePoint >= 0x20000 && codePoint <= 0x3FFFD))) {
            return 2;
        }
        return 1;
    }

    /** Shared renderer entry point for Vim's modal states when that engine is enabled. */
    public static Display vim(String modalState, String pendingSequence) {
        String state = modalState == null ? "NORMAL" : modalState.trim().toUpperCase();
        if ("NORMAL".equals(state) || "INSERT".equals(state) || "VISUAL".equals(state)
                || "OPERATOR".equals(state) || "REPLACE".equals(state)
                || "COMMAND".equals(state)) {
            if (pendingSequence != null && !pendingSequence.isEmpty())
                return new Display("VIM", "NEXT", compact(pendingSequence, 6), "", "");
            return new Display("VIM", state, "", "", "");
        }
        return new Display("VIM", "NOT READY", "", "", "");
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static String compact(String value, int maxCodePoints) {
        if (value == null || value.isEmpty()) return "";
        int count = value.codePointCount(0, value.length());
        if (count <= maxCodePoints) return value;
        int end = value.offsetByCodePoints(0, maxCodePoints);
        return value.substring(0, end) + "…";
    }
}
