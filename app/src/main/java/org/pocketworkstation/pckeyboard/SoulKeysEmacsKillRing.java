package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Editor;
import org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutor.Snapshot;

/** Owns the bounded kill ring and validates whether a previous yank may rotate. */
final class SoulKeysEmacsKillRing {
    private final String[] killRing = new String[SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY];
    private int killRingIndex = -1;
    private int lastYankStart = -1;
    private int lastYankEnd = -1;
    private boolean canRotateYank;

        private SoulKeysCommandResult undefined(Editor editor, Snapshot snapshot, int count) {
            String value = newestKill();
            if (value == null || value.isEmpty()) return SoulKeysCommandResult.NO_OP;
            int start = snapshot.selectionLow();
            int end = snapshot.selectionHigh();
            String insertion = repeat(value, Math.min(Math.max(1, count), SoulKeysEmacsCommandExecutor.MAX_REPETITIONS));
            if (!editor.replace(start, end, insertion)) return SoulKeysCommandResult.FAILED;
            int cursor = start + insertion.length();
            if (!editor.setSelection(cursor, cursor)) return SoulKeysCommandResult.FAILED;
            lastYankStart = start;
            lastYankEnd = cursor;
            canRotateYank = true;
            return SoulKeysCommandResult.EXECUTED;
        }
    
        private SoulKeysCommandResult undefined(Editor editor, Snapshot snapshot, int count) {
            if (!canRotateYank || lastYankStart < 0 || lastYankEnd > snapshot.text.length()
                    || snapshot.point() != lastYankEnd
                    || !snapshot.text.substring(lastYankStart, lastYankEnd).equals(newestKill())) {
                return SoulKeysCommandResult.NO_OP;
            }
            String next = nextKill(newestKill());
            if (next == null) return SoulKeysCommandResult.NO_OP;
            int repetitions = Math.max(1, Math.min(Math.abs(count), SoulKeysEmacsCommandExecutor.MAX_REPETITIONS));
            String replacement = next;
            for (int i = 1; i < repetitions; i++) {
                String candidate = nextKill(replacement);
                if (candidate == null) break;
                replacement = candidate;
            }
            if (!editor.replace(lastYankStart, lastYankEnd, replacement)) return SoulKeysCommandResult.FAILED;
            lastYankEnd = lastYankStart + replacement.length();
            if (!editor.setSelection(lastYankEnd, lastYankEnd)) return SoulKeysCommandResult.FAILED;
            canRotateYank = true;
            return SoulKeysCommandResult.EXECUTED;
        }
    
        private void undefined(String text) {
            if (text == null || text.isEmpty()) return;
            killRingIndex = (killRingIndex + 1) % SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY;
            killRing[killRingIndex] = text;
        }
    
        private String undefined() {
            return killRingIndex < 0 ? null : killRing[killRingIndex];
        }
    
        private String undefined(String current) {
            if (killRingIndex < 0) return null;
            for (int i = 1; i < SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY; i++) {
                String candidate = killRing[(killRingIndex - i + SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY) % SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY];
                if (candidate != null && !candidate.equals(current)) return candidate;
            }
            return null;
        }
    
        private void undefined() {
            canRotateYank = false;
            lastYankStart = -1;
            lastYankEnd = -1;
        }
    
        public List<String> killRingNewestFirst() {
            ArrayList<String> values = new ArrayList<String>();
            for (int i = 0; i < SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY; i++) {
                int index = killRingIndex - i;
                while (index < 0) index += SoulKeysEmacsCommandExecutor.KILL_RING_CAPACITY;
                String value = killRing[index];
                if (value != null) values.add(value);
            }
            return Collections.unmodifiableList(values);
        }

    void reset() {
        for (int i = 0; i < killRing.length; i++) killRing[i] = null;
        killRingIndex = -1;
        invalidateYank();
    }

    private static String repeat(String value, int count) {
        StringBuilder result = new StringBuilder(value.length() * count);
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }
}
