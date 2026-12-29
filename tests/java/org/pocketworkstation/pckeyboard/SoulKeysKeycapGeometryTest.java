package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysKeycapGeometryTest {
    private SoulKeysKeycapGeometryTest() { }

    static void run() {
        check(SoulKeysKeycapGeometry.LABEL_VERTICAL_ADJUSTMENT == 0.55f,
                "live and preview key labels must use the same vertical baseline adjustment");
        check(SoulKeysKeycapGeometry.globalLabelScale(80) == 0.8f
                        && SoulKeysKeycapGeometry.globalLabelScale(100) == 1.0f
                        && SoulKeysKeycapGeometry.globalLabelScale(120) == 1.2f,
                "global label scale must cover the supported minimum, default and maximum");
        check(SoulKeysKeycapGeometry.globalLabelScale(0) == 0.8f
                        && SoulKeysKeycapGeometry.globalLabelScale(1000) == 1.2f,
                "global label scale must safely clamp malformed values");
        check(Math.abs(SoulKeysKeycapGeometry.labelScale(120, 150) - 1.8f) < 0.0001f
                        && Math.abs(SoulKeysKeycapGeometry.labelScale(80, 60) - 0.48f) < 0.0001f,
                "global and per-key label scales must compose independently");
        check(SoulKeysKeycapGeometry.contentInset(48.0f, 12.0f, 2.0f) == 12.0f,
                "per-key padding must never consume more than one quarter of the visible cap");
        check(SoulKeysKeycapGeometry.contentInset(8.0f, 12.0f, 2.0f) == 2.0f,
                "very small utility keys must preserve a usable text region");
        check(SoulKeysKeycapGeometry.contentInset(40.0f, 0.0f, 2.0f) == 0.0f,
                "zero style padding must preserve the keycap bounds");
        check(SoulKeysKeycapGeometry.contentInset(40.0f, 12.0f, Float.NaN) == 10.0f,
                "invalid density must use a safe deterministic fallback");

        check(SoulKeysKeycapGeometry.radius(36.0f, 24.0f, 20.0f,
                "rounded", 2.0f) == 12.0f,
                "rounded corners must not exceed half the smaller cap dimension");
        check(SoulKeysKeycapGeometry.radius(36.0f, 24.0f, 20.0f,
                "pill", 2.0f) == 12.0f,
                "pill corners must fit the cap's actual smaller dimension");
        check(SoulKeysKeycapGeometry.radius(36.0f, 24.0f, 20.0f,
                "square", 2.0f) == 0.0f,
                "square keys must have zero corner radius");

        check(SoulKeysKeycapGeometry.textScale(40.0f, 32.0f,
                30.0f, 20.0f) == 1.0f,
                "labels that already fit must not be scaled up or down");
        float longLabel = SoulKeysKeycapGeometry.textScale(20.0f, 24.0f,
                60.0f, 40.0f);
        check(longLabel > 0.0f && longLabel < 1.0f,
                "long labels must shrink to the usable content bounds");
        check(SoulKeysKeycapGeometry.textScale(0.0f, 0.0f,
                20.0f, 20.0f) == 0.0f,
                "zero-sized content must not produce a non-finite text scale");
        check(SoulKeysKeycapGeometry.textScale(40.0f, 30.0f,
                Float.NaN, Float.POSITIVE_INFINITY) == 1.0f,
                "invalid measured text metrics must fall back without NaN propagation");
        check(SoulKeysKeycapGeometry.fitScale(80.0f, 60.0f,
                100.0f, 90.0f) == 1.0f,
                "real key dimensions must not be enlarged in the preview");
        check(Math.abs(SoulKeysKeycapGeometry.fitScale(240.0f, 60.0f,
                120.0f, 90.0f) - 0.5f) < 0.0001f,
                "wide spacebar previews must preserve the real aspect ratio when fitted");
        check(Math.abs(SoulKeysKeycapGeometry.fitScale(60.0f, 180.0f,
                100.0f, 45.0f) - 0.25f) < 0.0001f,
                "tall utility keys must fit the actual preview viewport without distortion");
        check(SoulKeysKeycapGeometry.fitScale(0.0f, 60.0f,
                100.0f, 90.0f) == 0.0f
                && SoulKeysKeycapGeometry.fitScale(60.0f, 60.0f,
                        Float.NaN, 90.0f) == 0.0f,
                "invalid preview viewports or key dimensions must produce a safe empty fit");
    }
}
