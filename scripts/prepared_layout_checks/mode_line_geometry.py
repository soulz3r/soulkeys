"""Mode-line row height parity checks for runtime, preview and tests."""

import sys

from .common import base


def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing mode-line geometry source: {relative}")
    return path.read_text(encoding="utf-8")


geometry = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineGeometry.java"
)
model = source("scripts/prepare_source/keyboard_model_defaults.py")
preview = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreviewView.java"
)
tests = source("tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java")

for marker in (
    "public static int scaledRowExtent(",
    "public static int contentHeight(",
    "public static int topRowTop(",
    "public static int rescaleRowExtent(",
    "public static int sharedRowExtent(int typingAreaHeight)",
    "HEIGHT_REFERENCE_ROW_COUNT = 6",
):
    if marker not in geometry:
        sys.exit("The shared mode-line geometry API is missing: " + marker)

if "mKeyboardHeight / (float) Math.max(1, mLayoutRows)" in model:
    sys.exit("The mode-line row height must not vary with Standard/Terminal layout row counts.")

for marker in (
    "SoulKeysModeLineGeometry.sharedRowExtent(mKeyboardHeight)",
    "SoulKeysModeLineGeometry.scaledRowExtent(",
    "SoulKeysModeLineGeometry.contentHeight(",
):
    if marker not in model:
        sys.exit("The live keyboard is missing shared row geometry: " + marker)

keyboard_preview_model = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardPreviewModel.java"
)
if ("modeLineKeyHeightPxForScale(heightPercent)" not in preview
        or "getSoulKeysModeLineRowExtent()" not in keyboard_preview_model
        or "getSoulKeysModeLineVerticalPadding()" not in keyboard_preview_model
        or "SoulKeysModeLineGeometry.rescaleRowExtent(" not in keyboard_preview_model
        or "SoulKeysModeLineGeometry.contentHeight(" not in keyboard_preview_model
        or "modeLineKeyHeightPxForScale(rowScale)" not in preview
        or "measuredRowHeight + Math.round(14.0f * density)" not in preview
        or "LinearLayout.LayoutParams.WRAP_CONTENT" not in source(
            "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
        )
        or "Math.round(30.0f * unit)" in preview):
    sys.exit("The Settings preview must derive mode-line height from the measured keyboard row.")

for marker in (
    "candidate.y = SoulKeysModeLineGeometry.topRowTop(mVerticalPad);",
    "candidate.y += mSoulKeysModeLineRowExtent;",
    "mTotalHeight = mKeyboardHeight > 0",
):
    if marker not in model:
        sys.exit("The live keyboard must anchor the mode-line above the typing area: " + marker)
upstream_keyboard = source(
    "third_party/hackerskeyboard/app/src/main/java/org/pocketworkstation/pckeyboard/Keyboard.java"
)
if ("java.util.Collections.sort(mKeys" in model
        or "sortKeysByVisualPosition" in model
        or "private void updateVisualEdgeFlags()" not in model
        or model.count("updateVisualEdgeFlags();") < 2
        or "new java.util.ArrayList<Key>()" not in model
        or "java.util.Collections.sort(visibleKeys" not in model
        or "setEdgeFlags();" not in model
        or "updateVisualEdgeFlags();" not in model
        or "private void setEdgeFlags()" not in upstream_keyboard):
    sys.exit("The mode-line must recalculate visual edge flags without reordering keyboard key indices.")

for forbidden in (
    "bottomRowTop(",
    "candidate.y = SoulKeysModeLineGeometry.bottomRowTop(",
    "mKeys.addAll(modeLineKeys)",
):
    if forbidden in model:
        sys.exit("The mode-line must not be positioned after the typing keys: " + forbidden)

for marker in (
    "compareKeyPosition(0, 0, 40, 0) < 0",
    "compareKeyPosition(40, 0, 40, 80) < 0",
    "compareKeyPosition(40, 900, 80, 0) < 0",
    "compareKeyPosition(40, 80, 40, 80) == 0",
    "HEIGHT_REFERENCE_ROW_COUNT == 6",
    "sharedRowExtent(300) == 50",
    "sharedRowExtent(-20) == 1",
    "scaledRowExtent(40, 100) == 40",
    "scaledRowExtent(40, 180) == 72",
    "contentHeight(20, 24) == 1",
    "topRowTop(8.0f) == 4",
    "topRowTop(7.5f) == 3",
    "rescaleRowExtent(50, 125, 155) == 62",
):
    if marker not in tests:
        sys.exit("Shared mode-line row geometry needs host-JVM coverage: " + marker)

print("[OK] Live keyboard and Settings preview share bounded mode-line row geometry.")
