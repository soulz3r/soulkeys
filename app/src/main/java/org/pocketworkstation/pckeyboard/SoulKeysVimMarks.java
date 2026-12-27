package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Editor-session Vim marks with edit-range adjustment. */
public final class SoulKeysVimMarks {
    private final Map<Character, Integer> marks = new HashMap<Character, Integer>();
    private Integer previousContext;

    public synchronized void set(char name, int offset) {
        if (!isMarkName(name) || offset < 0) return;
        marks.put(name, offset);
    }

    public synchronized Integer get(char name) {
        return marks.get(name);
    }

    public synchronized void setPreviousContext(int offset) {
        if (offset >= 0) previousContext = offset;
    }

    public synchronized Integer previousContext() {
        return previousContext;
    }

    public synchronized Integer jump(char name) {
        return marks.get(name);
    }

    public synchronized void adjustEdit(int start, int end, int replacementLength) {
        if (start < 0 || end < start || replacementLength < 0) return;
        int delta = replacementLength - (end - start);
        for (Map.Entry<Character, Integer> entry : marks.entrySet()) {
            int position = entry.getValue();
            if (position < start) continue;
            if (position < end) {
                entry.setValue(start);
            } else {
                entry.setValue(Math.max(0, position + delta));
            }
        }
        if (previousContext != null) {
            if (previousContext < start) return;
            if (previousContext < end) previousContext = start;
            else previousContext = Math.max(0, previousContext + delta);
        }
    }

    public synchronized void clear() {
        marks.clear();
        previousContext = null;
    }

    public synchronized Map<Character, Integer> snapshot() {
        return Collections.unmodifiableMap(new HashMap<Character, Integer>(marks));
    }

    private static boolean isMarkName(char name) {
        return name >= 'a' && name <= 'z';
    }
}
