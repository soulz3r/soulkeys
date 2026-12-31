package org.pocketworkstation.pckeyboard;

/** Shared seventh-row sizing math for the live keyboard and Settings preview. */
public final class SoulKeysModeLineGeometry {
    private SoulKeysModeLineGeometry() {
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

    /** Places the bottom status key using the same half-padding inset as upstream keys. */
    public static int bottomRowTop(int typingAreaHeight, float verticalPadding) {
        if (typingAreaHeight <= 0) return 0;
        return typingAreaHeight + (int) (Math.max(0.0f, verticalPadding) * 0.5f);
    }

    /** Removes the row's vertical padding while retaining a drawable key surface. */
    public static int contentHeight(int rowExtent, float verticalPadding) {
        float extent = Math.max(1, rowExtent);
        float padding = Math.max(0.0f, verticalPadding);
        return Math.max(1, Math.round(extent - padding));
    }
}
