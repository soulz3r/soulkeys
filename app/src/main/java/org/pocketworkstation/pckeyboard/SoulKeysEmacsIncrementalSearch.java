package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Editor;
import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Snapshot;

/** Stateful incremental search for one Emacs editor session. */
final class SoulKeysEmacsIncrementalSearch {
    private boolean searchActive;
    private boolean searchBackward;
    private String searchQuery = "";
    private int searchOriginStart = -1;
    private int searchOriginEnd = -1;
    private int searchMatchStart = -1;
    SoulKeysCommandResult beginSearch(Editor editor, boolean backwards) {
        if (!editor.isSafeForTextCommands()) return SoulKeysCommandResult.UNSUPPORTED;
        Snapshot snapshot = editor.snapshot();
        if (!SoulKeysEmacsCommandExecutor.valid(snapshot)) return SoulKeysCommandResult.UNSUPPORTED;
        searchActive = true;
        searchBackward = backwards;
        searchQuery = "";
        searchOriginStart = snapshot.selectionStart;
        searchOriginEnd = snapshot.selectionEnd;
        searchMatchStart = -1;
        return SoulKeysCommandResult.PENDING;
    }

    public boolean isSearching() {
        return searchActive;
    }

    public SoulKeysCommandResult searchInput(int codePoint, Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        if (!Character.isValidCodePoint(codePoint) || Character.isISOControl(codePoint)
                || (codePoint <= Character.MAX_VALUE
                        && Character.isSurrogate((char) codePoint))) return SoulKeysCommandResult.NO_OP;
        if (searchQuery.codePointCount(0, searchQuery.length()) >= 128) {
            return SoulKeysCommandResult.NO_OP;
        }
        searchQuery += new String(Character.toChars(codePoint));
        return updateSearch(editor, false);
    }

    public SoulKeysCommandResult searchBackspace(Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        if (!searchQuery.isEmpty()) searchQuery = SoulKeysReadline.removeLastCodePoint(searchQuery);
        return updateSearch(editor, false);
    }

    public SoulKeysCommandResult searchRepeat(boolean backwards, Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        searchBackward = backwards;
        return updateSearch(editor, true);
    }

    public SoulKeysCommandResult acceptSearch(Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        boolean changed = searchMatchStart >= 0
                ? editor.setSelection(searchMatchStart + searchQuery.length(),
                        searchMatchStart + searchQuery.length())
                : editor.setSelection(searchOriginStart, searchOriginEnd);
        clearSearch();
        return changed ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    private SoulKeysCommandResult updateSearch(Editor editor, boolean advance) {
        Snapshot snapshot = editor.snapshot();
        if (!SoulKeysEmacsCommandExecutor.valid(snapshot)) {
            clearSearch();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        if (searchQuery.isEmpty()) {
            boolean restored = editor.setSelection(searchOriginStart, searchOriginEnd);
            searchMatchStart = -1;
            return restored ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
        }
        int from;
        if (advance && searchMatchStart >= 0) {
            from = searchBackward ? searchMatchStart : searchMatchStart + searchQuery.length();
        } else {
            from = searchBackward ? searchOriginStart : searchOriginEnd;
        }
        int match = SoulKeysReadline.findMatch(snapshot.text, searchQuery, from, searchBackward);
        if (match < 0) return SoulKeysCommandResult.PENDING;
        searchMatchStart = match;
        boolean selected = editor.setSelection(match, match + searchQuery.length());
        return selected ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
    }

    private void clearSearch() {
        searchActive = false;
        searchBackward = false;
        searchQuery = "";
        searchOriginStart = -1;
        searchOriginEnd = -1;
        searchMatchStart = -1;
    }

    void reset() {
        clearSearch();
    }

    SoulKeysCommandResult cancel(Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NO_OP;
        boolean restored = editor.setSelection(searchOriginStart, searchOriginEnd);
        clearSearch();
        return restored ? SoulKeysCommandResult.CANCELLED : SoulKeysCommandResult.FAILED;
    }

    String query() {
        return searchQuery;
    }
}
