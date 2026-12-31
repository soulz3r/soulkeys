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
    "public static int bottomRowTop(",
    "public static int rescaleRowExtent(",
):
    if marker not in geometry:
        sys.exit("The shared mode-line geometry API is missing: " + marker)

for marker in (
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
    "candidate.y = SoulKeysModeLineGeometry.bottomRowTop(mKeyboardHeight, mVerticalPad);",
    "mTotalHeight = mKeyboardHeight > 0",
):
    if marker not in model:
        sys.exit("The live keyboard must keep the status panel below the typing area: " + marker)
for forbidden in (
    "candidate.y += mSoulKeysModeLineRowExtent",
    "candidate.y = Math.round(mVerticalPad * 0.5f)",
    "mKeys.addAll(modeLineKeys)",
):
    if forbidden in model:
        sys.exit("The mode-line must not be relocated above the typing keys: " + forbidden)

for marker in (
    "scaledRowExtent(40, 100) == 40",
    "scaledRowExtent(40, 180) == 72",
    "contentHeight(20, 24) == 1",
    "bottomRowTop(360, 8.0f) == 364",
    "bottomRowTop(360, 7.5f) == 363",
    "rescaleRowExtent(50, 125, 155) == 62",
):
    if marker not in tests:
        sys.exit("Shared mode-line row geometry needs host-JVM coverage: " + marker)

print("[OK] Live keyboard and Settings preview share bounded mode-line row geometry.")
