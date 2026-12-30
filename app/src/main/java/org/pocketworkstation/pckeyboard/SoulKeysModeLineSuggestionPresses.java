package org.pocketworkstation.pckeyboard;

import java.util.HashMap;

/** Tracks independently pressed suggestion slots for simultaneous keyboard pointers. */
final class SoulKeysModeLineSuggestionPresses {
    private final HashMap<Integer, Integer> pointerSlots =
            new HashMap<Integer, Integer>();
    private final int[] slotCounts = new int[SoulKeysModeLineSuggestionSlots.SLOT_COUNT];

    /** Updates one pointer and returns a bitmask of every currently pressed slot. */
    int update(int pointerId, int slot) {
        if (slot < 0 || slot >= SoulKeysModeLineSuggestionSlots.SLOT_COUNT) slot = -1;
        Integer previousValue = pointerSlots.get(pointerId);
        int previous = previousValue == null ? -1 : previousValue;
        if (previous == slot) return mask();
        if (previous >= 0) slotCounts[previous]--;
        if (slot >= 0) {
            pointerSlots.put(pointerId, slot);
            slotCounts[slot]++;
        } else {
            pointerSlots.remove(pointerId);
        }
        return mask();
    }

    /** Releases every tracked pointer during input-session or view cleanup. */
    int clear() {
        pointerSlots.clear();
        java.util.Arrays.fill(slotCounts, 0);
        return 0;
    }

    private int mask() {
        int result = 0;
        for (int i = 0; i < slotCounts.length; i++) {
            if (slotCounts[i] > 0) result |= 1 << i;
        }
        return result;
    }
}
