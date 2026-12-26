package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Editor;
import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Snapshot;

/** Owns incremental-search state and selection restoration for one Emacs session. */
final class SoulKeysEmacsIncrementalSearch {
    private boolean active;
    private boolean backwards;
    private String query = "";
    private int originStart = -1;
    private int originEnd = -1;
    private int matchStart = -1;

        SoulKeysCommandResult beginSearch(Editor editor, boolean backwards) {
            if (!editor.isSafeForTextCommands()) return SoulKeysCommandResult.UNSUPPORTED;
            Snapshot snapshot = editor.snapshot();
            if (!SoulKeysEmacsCommandExecutor.valid(snapshot)) return SoulKeysCommandResult.UNSUPPORTED;
            active = true;
            backwards = backwards;
            query = "";
            originStart = snapshot.selectionStart;
            originEnd = snapshot.selectionEnd;
            matchStart = -1;
            return SoulKeysCommandResult.PENDING;
        }

        public boolean undefined() {
            return active;
        }

        public SoulKeysCommandResult undefined(int codePoint, Editor editor) {
            if (!active) return SoulKeysCommandResult.NOT_HANDLED;
            if (!Character.isValidCodePoint(codePoint) || Character.isISOControl(codePoint)
                    || (codePoint <= Character.MAX_VALUE
                            && Character.isSurrogate((char) codePoint))) return SoulKeysCommandResult.NO_OP;
            if (query.codePointCount(0, query.length()) >= 128) {
                return SoulKeysCommandResult.NO_OP;
            }
            query += new String(Character.toChars(codePoint));
            return updateSearch(editor, false);
        }

        public SoulKeysCommandResult undefined(Editor editor) {
            if (!active) return SoulKeysCommandResult.NOT_HANDLED;
            if (!query.isEmpty()) query = SoulKeysReadline.removeLastCodePoint(query);
            return updateSearch(editor, false);
        }

        public SoulKeysCommandResult undefined(boolean backwards, Editor editor) {
            if (!active) return SoulKeysCommandResult.NOT_HANDLED;
            backwards = backwards;
            return updateSearch(editor, true);
        }

        public SoulKeysCommandResult undefined(Editor editor) {
            if (!active) return SoulKeysCommandResult.NOT_HANDLED;
            boolean changed = matchStart >= 0
                    ? editor.setSelection(matchStart + query.length(),
                            matchStart + query.length())
                    : editor.setSelection(originStart, originEnd);
            clearSearch();
            return changed ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }

        SoulKeysCommandResult updateSearch(Editor editor, boolean advance) {
            Snapshot snapshot = editor.snapshot();
            if (!SoulKeysEmacsCommandExecutor.valid(snapshot)) {
                clearSearch();
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            if (query.isEmpty()) {
                boolean restored = editor.setSelection(originStart, originEnd);
                matchStart = -1;
                return restored ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
            }
            int from;
            if (advance && matchStart >= 0) {
                from = backwards ? matchStart : matchStart + query.length();
            } else {
                from = backwards ? originStart : originEnd;
            }
            int match = SoulKeysReadline.findMatch(snapshot.text, query, from, backwards);
            if (match < 0) return SoulKeysCommandResult.PENDING;
            matchStart = match;
            boolean selected = editor.setSelection(match, match + query.length());
            return selected ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
        }

        void clearSearch() {
            active = false;
            backwards = false;
            query = "";
            originStart = -1;
            originEnd = -1;
            matchStart = -1;
        }

    SoulKeysCommandResult cancel(Editor editor) {
        if (!active) return SoulKeysCommandResult.NO_OP;
        boolean restored = editor.setSelection(originStart, originEnd);
        reset();
        return restored ? SoulKeysCommandResult.CANCELLED : SoulKeysCommandResult.FAILED;
    }

    String query() {
        return query;
    }
}
