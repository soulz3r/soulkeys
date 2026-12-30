package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysPopupGeometryTest {
    private SoulKeysPopupGeometryTest() { }

    static void run() {
        SoulKeysPopupGeometry.Size automatic = SoulKeysPopupGeometry.resolveSize(
                0, 44, 5, 2.0f, 24, 48, 720, 1280);
        check(automatic.widthPx == 64,
                "automatic popup width must use text plus padding and its 32dp minimum");
        check(automatic.heightPx == 88,
                "popup height must use the configured dp height");
        check(automatic.paddingXPx == 10 && automatic.paddingYPx == 10,
                "normal popup padding must stay at the configured five dp");

        SoulKeysPopupGeometry.Size fixed = SoulKeysPopupGeometry.resolveSize(
                60, 52, 4, 2.0f, 20, 40, 720, 1280);
        check(fixed.widthPx == 120 && fixed.heightPx == 104,
                "fixed popup width and height must be applied to the surface dimensions");

        SoulKeysPopupGeometry.Size smallScreen = SoulKeysPopupGeometry.resolveSize(
                96, 72, 16, 2.0f, 500, 120, 100, 100);
        check(smallScreen.widthPx == 68 && smallScreen.heightPx == 68,
                "popup dimensions must stay inside a small visible display frame");
        check(smallScreen.paddingXPx <= 26 && smallScreen.paddingYPx <= 26,
                "popup padding must shrink to preserve a usable content area");
        check(smallScreen.textScale > 0.0f && smallScreen.textScale < 1.0f,
                "long labels must scale down when the popup is constrained");

        SoulKeysPopupGeometry.Size unconstrainedText = SoulKeysPopupGeometry.resolveSize(
                0, 44, 0, 1.0f, 8, 20, 400, 800);
        check(unconstrainedText.widthPx == 32,
                "narrow glyphs must use a compact but tappable popup surface");
        check(unconstrainedText.paddingXPx == 0 && unconstrainedText.paddingYPx == 0,
                "zero popup padding must remain zero");

        SoulKeysPopupGeometry.Position above = SoulKeysPopupGeometry.resolvePosition(
                100, 200, 50, 400, 60, 40, 0,
                0, 0, 0, 0, 0, 0,
                0, 0, 500, 800, false);
        check(above.xInWindowPx == 95 && above.yInWindowPx == 160
                        && !above.movedBesideKey,
                "above-key popup placement must center over the pressed key");

        SoulKeysPopupGeometry.Position centered = SoulKeysPopupGeometry.resolvePosition(
                100, 200, 50, 400, 60, 40, 0,
                0, 0, 0, 300, 0, 0,
                0, 0, 500, 800, true);
        check(centered.xInWindowPx == 170 && centered.yInWindowPx == 260,
                "centered popup mode must center in the keyboard above its top edge");

        SoulKeysPopupGeometry.Position topFallback = SoulKeysPopupGeometry.resolvePosition(
                20, 5, 40, 400, 60, 40, 0,
                0, 0, 0, 0, 0, 0,
                0, 24, 500, 800, false);
        check(topFallback.movedBesideKey && topFallback.yInWindowPx == 24,
                "popup above the visible top inset must move beside the key and clamp into view");

        SoulKeysPopupGeometry.Position rightEdge = SoulKeysPopupGeometry.resolvePosition(
                380, 300, 40, 420, 100, 48, 0,
                0, 0, 0, 0, 0, 0,
                0, 0, 420, 900, false);
        check(rightEdge.xInWindowPx == 320,
                "popup must clamp against the visible right edge");

        SoulKeysPopupGeometry.Position offsetWindow = SoulKeysPopupGeometry.resolvePosition(
                50, 160, 40, 300, 80, 44, 0,
                12, -6, 20, 30, 100, 200,
                100, 100, 500, 900, false);
        check(offsetWindow.xInWindowPx == 62 && offsetWindow.yInWindowPx == 140,
                "popup placement must translate between view, window and screen coordinates");
        check(SoulKeysPopupGeometry.clampCenter(150.0f, 60.0f, 200.0f) == 150.0f,
                "popup preview clamp must preserve an already-valid center");
        check(SoulKeysPopupGeometry.clampCenter(-40.0f, 60.0f, 200.0f) == 30.0f
                        && SoulKeysPopupGeometry.clampCenter(240.0f, 60.0f, 200.0f) == 170.0f,
                "popup preview clamp must contain extreme offsets inside the canvas");
        check(SoulKeysPopupGeometry.clampCenter(0.0f, 240.0f, 100.0f) == 120.0f,
                "oversized popup preview must use a stable center rather than invert bounds");
        check(SoulKeysPopupGeometry.clampCenter(Float.NaN, 60.0f, 200.0f) == 30.0f,
                "NaN preview centers must resolve to a safe edge-contained center");
        check(SoulKeysPopupGeometry.clampCenter(Float.POSITIVE_INFINITY, 60.0f, 200.0f)
                        == 170.0f,
                "infinite preview centers must clamp without propagating non-finite values");
        check(SoulKeysPopupGeometry.clampCenter(150.0f, Float.NaN, 200.0f) == 150.0f
                        && SoulKeysPopupGeometry.clampCenter(150.0f, 60.0f, Float.NaN) == 30.0f,
                "invalid popup or canvas extents must fall back to finite dimensions");
    }
}
