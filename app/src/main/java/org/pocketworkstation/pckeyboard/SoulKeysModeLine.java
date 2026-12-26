package org.pocketworkstation.pckeyboard;

/** Live, renderer-independent editor status and key-hint model. */
public final class SoulKeysModeLine {
    public static final class Display {
        public final String label;
        public final String hint;
        public final String detail;
        public final String position;
        public final String suggestions;

        private Display(String label, String hint, String detail,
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
        String position = safe(cursorPosition);
        String suggestions = safe(availableBindings);
        if ("vim".equals(engine)) {
            Display vim = vim("UNAVAILABLE", pendingPrefix);
            return new Display(vim.label, vim.hint, vim.detail, "", "");
        }
        if ("emacs".equals(engine) || "readline".equals(engine)) {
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
            } else if (codePoint != '\r') {
                column++;
            }
            offset += width;
        }
        return "Ln " + line + " · Col " + column;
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
