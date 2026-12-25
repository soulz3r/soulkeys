package org.pocketworkstation.pckeyboard;

/** Compact, renderer-independent status model for the keyboard's editor mode line. */
public final class SoulKeysModeLine {
    public static final class Display {
        public final String label;
        public final String hint;
        public final String detail;

        private Display(String label, String hint, String detail) {
            this.label = label;
            this.hint = hint;
            this.detail = detail;
        }
    }

    private SoulKeysModeLine() {
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld) {
        String engine = editorMode == null ? "default" : editorMode.trim().toLowerCase();
        if ("vim".equals(engine)) return vim("UNAVAILABLE", pendingPrefix);
        if ("emacs".equals(engine) || "readline".equals(engine)) {
            if (restricted) return new Display("EMACS", "PRIVATE", "PROTECTED");
            if (terminalOwned) return new Display("EMACS", "HOST", "TERMINAL");
            if (searching) return new Display("EMACS",
                    searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 5));
            if (pendingPrefix != null && !pendingPrefix.isEmpty())
                return new Display("EMACS", "NEXT", compact(pendingPrefix, 6));
            if (controlHeld) return new Display("EMACS", "CTRL", "HELD");
            if (altHeld) return new Display("EMACS", "ALT", "HELD");
            if (markSet) return new Display("EMACS", "MARK", "SET");
            return new Display("EMACS", "READY", "");
        }
        return new Display("STANDARD", "HOST", "KEYS");
    }

    /** Shared renderer entry point for Vim's modal states when that engine is enabled. */
    public static Display vim(String modalState, String pendingSequence) {
        String state = modalState == null ? "NORMAL" : modalState.trim().toUpperCase();
        if ("NORMAL".equals(state) || "INSERT".equals(state) || "VISUAL".equals(state)
                || "OPERATOR".equals(state) || "REPLACE".equals(state)
                || "COMMAND".equals(state)) {
            if (pendingSequence != null && !pendingSequence.isEmpty())
                return new Display("VIM", "NEXT", compact(pendingSequence, 6));
            return new Display("VIM", state, "");
        }
        return new Display("VIM", "NOT READY", "");
    }

    private static String compact(String value, int maxCodePoints) {
        if (value == null || value.isEmpty()) return "";
        int count = value.codePointCount(0, value.length());
        if (count <= maxCodePoints) return value;
        int end = value.offsetByCodePoints(0, maxCodePoints);
        return value.substring(0, end) + "…";
    }
}
