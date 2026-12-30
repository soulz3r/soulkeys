package org.pocketworkstation.pckeyboard;

/** Stable three-slot encoding and hit geometry shared by rendering and touch dispatch. */
public final class SoulKeysModeLineSuggestionSlots {
    public static final int SLOT_COUNT = 3;
    public static final int HISTORY_INDEX = 0;
    public static final int MAIN_INDEX = 1;
    public static final int SIMILAR_INDEX = 2;
    public static final char SEPARATOR = '\u001f';

    private SoulKeysModeLineSuggestionSlots() {
    }

    /** Places recent history left, the primary prediction in the middle and its alternative right. */
    public static String[] compose(String history, String main, String similar) {
        return new String[] {safe(history), safe(main), safe(similar)};
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    /** Always returns exactly three slots, including intentionally empty slots. */
    public static String encode(String[] values) {
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (i > 0) encoded.append(SEPARATOR);
            if (values != null && i < values.length && values[i] != null) {
                String value = values[i].trim();
                encoded.append(value.replace(String.valueOf(SEPARATOR), " "));
            }
        }
        return encoded.toString();
    }

    /** Decodes malformed or legacy values safely into the fixed three-slot model. */
    public static String[] decode(String encoded) {
        String[] values = new String[SLOT_COUNT];
        if (encoded == null || encoded.isEmpty()) return values;
        int slot = 0;
        int start = 0;
        for (int i = 0; i <= encoded.length() && slot < SLOT_COUNT; i++) {
            if (i == encoded.length() || encoded.charAt(i) == SEPARATOR) {
                values[slot++] = encoded.substring(start, i);
                start = i + 1;
            }
        }
        return values;
    }

    /** Width of each equal inner button after accounting for the two panel gaps. */
    public static float slotWidth(float panelWidth, float gap) {
        if (panelWidth <= 0.0f || gap < 0.0f) return 0.0f;
        return (panelWidth - gap * (SLOT_COUNT - 1)) / SLOT_COUNT;
    }

    /** Left edge of an inner button, shared by drawing and hit testing. */
    public static float slotLeft(float panelLeft, float panelWidth, float gap, int index) {
        if (index < 0 || index >= SLOT_COUNT) return panelLeft;
        float width = slotWidth(panelWidth, gap);
        return panelLeft + index * (width + gap);
    }

    private static int populatedCount(String[] values) {
        int count = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (isPopulated(values, i)) count++;
        }
        return count;
    }

    private static float effectiveGap(float width, float gap, int count) {
        if (count <= 1) return 0.0f;
        return Math.min(gap, width / (count - 1));
    }

    /** Width of each visible button after empty logical slots collapse. */
    public static float slotWidth(float panelWidth, float gap, String[] values) {
        int count = populatedCount(values);
        if (panelWidth <= 0.0f || gap < 0.0f || count == 0) return 0.0f;
        float fittedGap = effectiveGap(panelWidth, gap, count);
        return Math.max(0.0f, (panelWidth - fittedGap * (count - 1)) / count);
    }

    /** Position of a populated slot, retaining its stable logical index. */
    public static float slotLeft(
            float panelLeft, float panelWidth, float gap, String[] values, int index) {
        if (!isPopulated(values, index)) return -1.0f;
        int count = populatedCount(values);
        float width = slotWidth(panelWidth, gap, values);
        float fittedGap = effectiveGap(panelWidth, gap, count);
        int preceding = 0;
        for (int i = 0; i < index; i++) {
            if (isPopulated(values, i)) preceding++;
        }
        return panelLeft + preceding * (width + fittedGap);
    }

    /** Hit-tests only visible buttons, returning the original logical slot index. */
    public static int hitIndex(
            float x, float left, float width, float gap, String[] values) {
        if (width <= 0.0f || gap < 0.0f || x < left || x >= left + width) return -1;
        int count = populatedCount(values);
        float buttonWidth = slotWidth(width, gap, values);
        if (count == 0 || buttonWidth <= 0.0f) return -1;
        float fittedGap = effectiveGap(width, gap, count);
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!isPopulated(values, i)) continue;
            float buttonLeft = slotLeft(left, width, fittedGap, values, i);
            if (x >= buttonLeft && x < buttonLeft + buttonWidth) return i;
        }
        return -1;
    }

    /** Separator-only snapshots have no visible candidates. */
    public static boolean hasAny(String encoded) {
        return populatedCount(decode(encoded)) > 0;
    }

    /** Returns the active slot under x, or -1 for outer padding, gaps or invalid geometry. */
    public static int hitIndex(float x, float left, float width, float gap) {
        if (width <= 0.0f || gap < 0.0f || x < left || x >= left + width) return -1;
        float buttonWidth = slotWidth(width, gap);
        if (buttonWidth <= 0.0f) return -1;
        for (int i = 0; i < SLOT_COUNT; i++) {
            float buttonLeft = slotLeft(left, width, gap, i);
            if (x >= buttonLeft && x < buttonLeft + buttonWidth) return i;
        }
        return -1;
    }

    /** Rejects a tap when the visible candidate snapshot no longer matches current data. */
    public static boolean matchesSnapshot(String rendered, String[] current) {
        return rendered != null && rendered.equals(encode(current));
    }

    public static boolean isPopulated(String[] values, int index) {
        return values != null && index >= 0 && index < SLOT_COUNT
                && index < values.length && values[index] != null
                && !values[index].trim().isEmpty();
    }
}
