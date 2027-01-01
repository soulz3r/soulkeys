package org.pocketworkstation.pckeyboard;

/** Shared mode-line row sizing math for the live keyboard and Settings preview. */
public final class SoulKeysModeLineGeometry {
    private SoulKeysModeLineGeometry() {
    }

    /**
     * All keyboard layouts use one shared mode-line height reference.
     * Terminal has six typing rows; Standard has five. Using the same six-row
     * reference keeps the keyboard's outer height identical when switching layouts.
     */
    public static final int HEIGHT_REFERENCE_ROW_COUNT = 6;

    public static int sharedRowExtent(int typingAreaHeight) {
        return Math.max(1, Math.round(
                Math.max(0, typingAreaHeight) / (float) HEIGHT_REFERENCE_ROW_COUNT));
    }

    /** Compares keys in the same row-major order used by their visible geometry. */
    public static int compareKeyPosition(
            int leftY, int leftX, int rightY, int rightX) {
        if (leftY < rightY) return -1;
        if (leftY > rightY) return 1;
        if (leftX < rightX) return -1;
        if (leftX > rightX) return 1;
        return 0;
    }

    /** Scales an average typing-row extent without changing the typing-row height budget. */
    public static int scaledRowExtent(int baseRowExtent, int heightScalePercent) {
        int base = Math.max(1, baseRowExtent);
        int scale = Math.max(100, Math.min(180, heightScalePercent));
        return Math.max(1, Math.round(base * scale / 100.0f));
    }

    /** Re-scales a measured row from its current setting to a preset's target scale. */
    public static int rescaleRowExtent(
            int currentRowExtent, int currentScalePercent, int targetScalePercent) {
        int currentScale = Math.max(100, Math.min(180, currentScalePercent));
        int baseExtent = Math.max(1, Math.round(
                Math.max(1, currentRowExtent) * 100.0f / currentScale));
        return scaledRowExtent(baseExtent, targetScalePercent);
    }

    /** Places the top status key using the same half-padding inset as upstream keys. */
    public static int topRowTop(float verticalPadding) {
        return (int) (Math.max(0.0f, verticalPadding) * 0.5f);
    }

    /** Removes the row's vertical padding while retaining a drawable key surface. */
    public static int contentHeight(int rowExtent, float verticalPadding) {
        float extent = Math.max(1, rowExtent);
        float padding = Math.max(0.0f, verticalPadding);
        return Math.max(1, Math.round(extent - padding));
    }
}
