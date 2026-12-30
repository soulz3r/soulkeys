package org.pocketworkstation.pckeyboard;

/** Pure geometry for the independently-sized character popup surface and its window position. */
public final class SoulKeysPopupGeometry {
    public static final int MIN_AUTO_WIDTH_DP = 32;
    public static final int MAX_WIDTH_DP = 96;
    public static final int MIN_HEIGHT_DP = 32;
    public static final int MAX_HEIGHT_DP = 72;
    public static final int EDGE_INSET_DP = 8;
    private static final int MIN_CONTENT_DP = 8;

    public static final class Size {
        public final int widthPx;
        public final int heightPx;
        public final int paddingXPx;
        public final int paddingYPx;
        public final float textScale;

        private Size(int widthPx, int heightPx, int paddingXPx,
                int paddingYPx, float textScale) {
            this.widthPx = widthPx;
            this.heightPx = heightPx;
            this.paddingXPx = paddingXPx;
            this.paddingYPx = paddingYPx;
            this.textScale = textScale;
        }
    }

    public static final class Position {
        public final int xInWindowPx;
        public final int yInWindowPx;
        public final boolean movedBesideKey;

        private Position(int xInWindowPx, int yInWindowPx, boolean movedBesideKey) {
            this.xInWindowPx = xInWindowPx;
            this.yInWindowPx = yInWindowPx;
            this.movedBesideKey = movedBesideKey;
        }
    }

    private SoulKeysPopupGeometry() { }

    /**
     * Resolves the actual popup surface size. Automatic width is based only on the label
     * and surface padding; the physical key width is deliberately not an input.
     */
    public static Size resolveSize(int configuredWidthDp, int configuredHeightDp,
            int configuredPaddingDp, float density, int measuredTextWidthPx,
            int measuredTextHeightPx, int availableWidthPx, int availableHeightPx) {
        float safeDensity = density > 0.0f && !Float.isInfinite(density) && !Float.isNaN(density)
                ? density : 1.0f;
        int edgeInset = dp(EDGE_INSET_DP, safeDensity);
        int maxWidth = Math.max(1, availableWidthPx - edgeInset * 2);
        maxWidth = Math.min(maxWidth, dp(MAX_WIDTH_DP, safeDensity));
        int desiredPadding = dp(clamp(configuredPaddingDp, 0, 16), safeDensity);
        int minAutoWidth = Math.min(maxWidth, dp(MIN_AUTO_WIDTH_DP, safeDensity));
        int desiredWidth;
        if (configuredWidthDp > 0) {
            desiredWidth = dp(clamp(configuredWidthDp, 1, MAX_WIDTH_DP), safeDensity);
        } else {
            desiredWidth = Math.max(minAutoWidth,
                    Math.max(0, measuredTextWidthPx) + desiredPadding * 2);
        }
        int width = Math.max(1, Math.min(maxWidth, desiredWidth));

        int maxHeight = Math.max(1, availableHeightPx - edgeInset * 2);
        int desiredHeight = dp(clamp(configuredHeightDp, MIN_HEIGHT_DP, MAX_HEIGHT_DP),
                safeDensity);
        int height = Math.max(1, Math.min(maxHeight, desiredHeight));

        int minimumContent = dp(MIN_CONTENT_DP, safeDensity);
        int paddingX = Math.min(desiredPadding,
                Math.max(0, (width - minimumContent) / 2));
        int paddingY = Math.min(desiredPadding,
                Math.max(0, (height - minimumContent) / 2));
        int contentWidth = Math.max(1, width - paddingX * 2);
        int contentHeight = Math.max(1, height - paddingY * 2);
        float widthScale = measuredTextWidthPx > 0
                ? contentWidth / (float) measuredTextWidthPx : 1.0f;
        float heightScale = measuredTextHeightPx > 0
                ? contentHeight / (float) measuredTextHeightPx : 1.0f;
        float textScale = Math.max(0.0f, Math.min(1.0f,
                Math.min(widthScale, heightScale)));
        return new Size(width, height, paddingX, paddingY, textScale);
    }

    /**
     * Resolves popup position in parent-window coordinates. The key anchors the popup but
     * never determines its size. Screen-frame clamping also handles split-window and inset cases.
     */
    public static Position resolvePosition(int keyX, int keyY, int keyWidth,
            int keyboardWidth, int popupWidth, int popupHeight, int previewOffsetY,
            int userOffsetX, int userOffsetY, int viewWindowX, int viewWindowY,
            int windowScreenX, int windowScreenY, int visibleLeft, int visibleTop,
            int visibleRight, int visibleBottom, boolean centered) {
        int localX = centered ? (keyboardWidth - popupWidth) / 2
                : keyX - (popupWidth - keyWidth) / 2;
        int localY = (centered ? -popupHeight : keyY - popupHeight) + previewOffsetY;
        int xInWindow = localX + viewWindowX + userOffsetX;
        int yInWindow = localY + viewWindowY + userOffsetY;
        int screenX = xInWindow + windowScreenX;
        int screenY = yInWindow + windowScreenY;

        boolean besideKey = screenY < visibleTop;
        if (besideKey) {
            int direction = keyX + keyWidth <= keyboardWidth / 2 ? 1 : -1;
            xInWindow += Math.round(keyWidth * 2.5f) * direction;
            yInWindow += popupHeight;
            screenX = xInWindow + windowScreenX;
            screenY = yInWindow + windowScreenY;
        }

        int right = Math.max(visibleLeft + 1, visibleRight);
        int bottom = Math.max(visibleTop + 1, visibleBottom);
        screenX = clamp(screenX, visibleLeft, Math.max(visibleLeft, right - popupWidth));
        screenY = clamp(screenY, visibleTop, Math.max(visibleTop, bottom - popupHeight));
        return new Position(screenX - windowScreenX, screenY - windowScreenY, besideKey);
    }

    /** Keeps a popup surface fully inside a preview canvas after applying user offsets. */
    public static float clampCenter(float center, float extent, float available) {
        float safeExtent = Math.max(0.0f, finiteNonNegative(extent));
        float safeAvailable = Math.max(0.0f, finiteNonNegative(available));
        float half = safeExtent * 0.5f;
        float maximum = Math.max(half, safeAvailable - half);
        return Math.max(half, Math.min(maximum, Float.isNaN(center) ? half : center));
    }

    private static float finiteNonNegative(float value) {
        return Float.isNaN(value) || Float.isInfinite(value)
                ? 0.0f : Math.max(0.0f, value);
    }

    private static int dp(int value, float density) {
        return Math.max(0, Math.round(value * density));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
