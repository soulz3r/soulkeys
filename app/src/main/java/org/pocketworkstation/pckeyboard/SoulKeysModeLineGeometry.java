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

    /** Returns the first pixel after the configured typing area for the bottom status row. */
    public static int bottomRowTop(int typingAreaHeight) {
        return Math.max(0, typingAreaHeight);
    }

    /** Removes the row's vertical padding while retaining a drawable key surface. */
    public static int contentHeight(int rowExtent, float verticalPadding) {
        float extent = Math.max(1, rowExtent);
        float padding = Math.max(0.0f, verticalPadding);
        return Math.max(1, Math.round(extent - padding));
    }
}
