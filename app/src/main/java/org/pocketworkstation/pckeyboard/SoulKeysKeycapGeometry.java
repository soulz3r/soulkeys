package org.pocketworkstation.pckeyboard;

/** Shared, allocation-free keycap bounds and label-fit calculations for IME and previews. */
public final class SoulKeysKeycapGeometry {
    public static final float LABEL_VERTICAL_ADJUSTMENT = 0.55f;

    private SoulKeysKeycapGeometry() { }

    public static float globalLabelScale(int percent) {
        return Math.max(80, Math.min(120, percent)) / 100.0f;
    }

    public static float labelScale(int globalPercent, int localPercent) {
        int local = Math.max(60, Math.min(150, localPercent));
        return globalLabelScale(globalPercent) * local / 100.0f;
    }

    public static float contentInset(float availablePx, float requestedDp, float density) {
        float safeDensity = safeDensity(density);
        float available = finiteNonNegative(availablePx);
        float requested = finiteNonNegative(requestedDp) * safeDensity;
        return Math.min(requested, available * 0.25f);
    }

    public static float radius(float widthPx, float heightPx, float configuredRadiusDp,
            String shape, float density) {
        float halfMinimum = Math.max(0.0f,
                Math.min(finiteNonNegative(widthPx), finiteNonNegative(heightPx)) * 0.5f);
        if ("square".equals(shape)) return 0.0f;
        if ("pill".equals(shape)) return halfMinimum;
        return Math.min(finiteNonNegative(configuredRadiusDp) * safeDensity(density),
                halfMinimum);
    }

    public static float textScale(float availableWidthPx, float availableHeightPx,
            float measuredTextWidthPx, float measuredTextHeightPx) {
        float width = finiteNonNegative(availableWidthPx);
        float height = finiteNonNegative(availableHeightPx);
        float textWidth = finiteNonNegative(measuredTextWidthPx);
        float textHeight = finiteNonNegative(measuredTextHeightPx);
        float widthScale = textWidth > 0.0f ? width * 0.88f / textWidth : 1.0f;
        float heightScale = textHeight > 0.0f ? height * 0.78f / textHeight : 1.0f;
        return Math.max(0.0f, Math.min(1.0f, Math.min(widthScale, heightScale)));
    }

    /** Fits a real keyboard key into a preview without changing its aspect ratio or enlarging it. */
    public static float fitScale(float keyWidthPx, float keyHeightPx,
            float availableWidthPx, float availableHeightPx) {
        float keyWidth = finiteNonNegative(keyWidthPx);
        float keyHeight = finiteNonNegative(keyHeightPx);
        float availableWidth = finiteNonNegative(availableWidthPx);
        float availableHeight = finiteNonNegative(availableHeightPx);
        if (keyWidth <= 0.0f || keyHeight <= 0.0f
                || availableWidth <= 0.0f || availableHeight <= 0.0f) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f,
                Math.min(availableWidth / keyWidth, availableHeight / keyHeight)));
    }

    private static float safeDensity(float density) {
        return density > 0.0f && !Float.isNaN(density) && !Float.isInfinite(density)
                ? density : 1.0f;
    }

    private static float finiteNonNegative(float value) {
        return Float.isNaN(value) || Float.isInfinite(value)
                ? 0.0f : Math.max(0.0f, value);
    }
}
