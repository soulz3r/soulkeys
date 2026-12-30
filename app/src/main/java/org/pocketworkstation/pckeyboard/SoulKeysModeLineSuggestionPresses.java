package org.pocketworkstation.pckeyboard;

import java.util.HashMap;

/** Tracks pressed suggestion slots and their immutable press-time display snapshots. */
final class SoulKeysModeLineSuggestionPresses {
    private final HashMap<Integer, Integer> pointerSlots =
            new HashMap<Integer, Integer>();
    private final HashMap<Integer, SoulKeysModeLine.Display> pointerDisplays =
            new HashMap<Integer, SoulKeysModeLine.Display>();
    private final int[] slotCounts = new int[SoulKeysModeLineSuggestionSlots.SLOT_COUNT];

    /** Legacy slot update helper for callers that treat -1 as release. */
    int update(int pointerId, int slot) {
        if (slot < 0) return release(pointerId);
        return update(pointerId, slot, null);
    }

    /**
     * Updates one pointer during its gesture. The first non-null display snapshot is
     * retained until release, even while the pointer slides across or outside slots.
     */
    int update(int pointerId, int slot, SoulKeysModeLine.Display display) {
        if (slot < 0 || slot >= SoulKeysModeLineSuggestionSlots.SLOT_COUNT) slot = -1;
        Integer previousValue = pointerSlots.get(pointerId);
        int previous = previousValue == null ? -1 : previousValue;
        if (previousValue == null) pointerSlots.put(pointerId, -1);
        if (display != null && !pointerDisplays.containsKey(pointerId)) {
            pointerDisplays.put(pointerId, display);
        }
        if (previous != slot) {
            if (previous >= 0) slotCounts[previous]--;
            if (slot >= 0) slotCounts[slot]++;
            pointerSlots.put(pointerId, slot);
        }
        return mask();
    }

    /** Snapshot captured for the pointer before its release key action is dispatched. */
    SoulKeysModeLine.Display displayForPointer(int pointerId) {
        return pointerDisplays.get(pointerId);
    }

    /** Currently highlighted logical slot for the pointer, or -1 when outside buttons. */
    int slotForPointer(int pointerId) {
        Integer slot = pointerSlots.get(pointerId);
        return slot == null ? -1 : slot;
    }

    /** Releases one pointer after its key action has consumed the saved snapshot. */
    int release(int pointerId) {
        Integer previousValue = pointerSlots.remove(pointerId);
        pointerDisplays.remove(pointerId);
        if (previousValue != null && previousValue >= 0) {
            slotCounts[previousValue]--;
        }
        return mask();
    }

    /** Press-time display identity retained until the pointer's key action completes. */
    SoulKeysModeLine.Display displayForPointer(int pointerId) {
        return pointerDisplays.get(pointerId);
    }

    /** Current logical slot for the pointer, or -1 when outside populated buttons. */
    int slotForPointer(int pointerId) {
        Integer slot = pointerSlots.get(pointerId);
        return slot == null ? -1 : slot;
    }

    /** Releases every tracked pointer during input-session or view cleanup. */
    int clear() {
        pointerSlots.clear();
        pointerDisplays.clear();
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
