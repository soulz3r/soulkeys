package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bounded, edit-aware Vim jump history for one editor session. */
public final class SoulKeysVimJumpList {
    public static final int MAX_ENTRIES = 100;

    private final ArrayList<Integer> offsets = new ArrayList<Integer>();
    private int currentIndex = -1;

    /** Records both ends of a jump so Ctrl-O and Ctrl-I can travel in either direction. */
    public synchronized void recordJump(int from, int to) {
        if (from < 0 || to < 0 || from == to) return;
        if (currentIndex + 1 < offsets.size()) {
            offsets.subList(currentIndex + 1, offsets.size()).clear();
        }
        if (offsets.isEmpty() || offsets.get(offsets.size() - 1) != from) {
            offsets.add(from);
        }
        if (offsets.isEmpty() || offsets.get(offsets.size() - 1) != to) {
            offsets.add(to);
        }
        currentIndex = offsets.size() - 1;
        trimOldest();
    }

    /** Moves to the preceding jump location, or returns null when there is none. */
    public synchronized Integer older() {
        if (currentIndex <= 0) return null;
        currentIndex--;
        return offsets.get(currentIndex);
    }

    /** Moves to the following jump location, or returns null when there is none. */
    public synchronized Integer newer() {
        if (currentIndex < 0 || currentIndex + 1 >= offsets.size()) return null;
        currentIndex++;
        return offsets.get(currentIndex);
    }

    /** Adjusts every saved location after an atomic text replacement. */
    public synchronized void adjustEdit(int start, int end, int replacementLength) {
        if (start < 0 || end < start || replacementLength < 0) return;
        int delta = replacementLength - (end - start);
        for (int i = 0; i < offsets.size(); i++) {
            int offset = offsets.get(i);
            if (offset < start) continue;
            if (offset < end) offsets.set(i, start);
            else offsets.set(i, Math.max(0, offset + delta));
        }
    }

    public synchronized void clear() {
        offsets.clear();
        currentIndex = -1;
    }

    public synchronized int size() {
        return offsets.size();
    }

    public synchronized int currentIndex() {
        return currentIndex;
    }

    public synchronized List<Integer> snapshot() {
        return Collections.unmodifiableList(new ArrayList<Integer>(offsets));
    }

    private void trimOldest() {
        while (offsets.size() > MAX_ENTRIES) {
            offsets.remove(0);
            currentIndex--;
        }
        if (offsets.isEmpty()) currentIndex = -1;
        else currentIndex = Math.max(0, Math.min(currentIndex, offsets.size() - 1));
    }
}
