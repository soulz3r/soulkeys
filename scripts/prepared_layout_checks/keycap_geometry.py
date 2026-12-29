"""Verify keycap geometry and text-fit parity across every keyboard renderer."""

from .common import *

live_key_source = (
    base / "scripts/prepare_source/keyboard_appearance.py"
).read_text(encoding="utf-8")
live_label_source = (
    base / "scripts/prepare_source/keyboard_key_rendering.py"
).read_text(encoding="utf-8")
full_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewView.java"
).read_text(encoding="utf-8")
press_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
).read_text(encoding="utf-8")
geometry_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometry.java"
).read_text(encoding="utf-8")
geometry_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometryTest.java"
).read_text(encoding="utf-8")
foundation_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"
).read_text(encoding="utf-8")
foundation_script = (base / "scripts/test-foundation.sh").read_text(encoding="utf-8")

for marker in (
        "SoulKeysKeycapGeometry.contentInset(",
        "SoulKeysKeycapGeometry.radius(",
        "keyCapInset",
        "soulKeyStyle.paddingX",
        "soulKeyStyle.paddingY",
        "Math.round(keyCapInset"):
    if marker not in live_key_source:
        fail("Live keycap renderer is missing the shared geometry rule: " + marker)

for marker in (
        "SoulKeysKeycapGeometry.textScale(",
        "soulLabelFamily",
        "soulLabelTypefaceStyle",
        "paint.setTypeface(soulLabelTypeface)",
        "padding.left + Math.round(keyCapInset + stylePaddingX)",
        "key.width - padding.right - Math.round(keyCapInset + stylePaddingX)",
        "keyCapInset + stylePaddingY",
        "keyContentBounds.width()",
        "keyContentBounds.height()",
        "soulKeyStyle.labelScale"):
    if marker not in live_label_source:
        fail("Live key legends are not fitted to their actual content bounds: " + marker)

for source_name, source in (
        ("full keyboard Settings preview", full_preview_source),
        ("interactive keypress preview", press_preview_source)):
    for marker in (
            "SoulKeysKeycapGeometry.contentInset(",
            "SoulKeysKeycapGeometry.radius(",
            "SoulKeysKeycapGeometry.textScale("):
        if marker not in source:
            fail(source_name + " does not share live keycap geometry: " + marker)

for marker in (
        "public static float contentInset(",
        "available * 0.25f",
        "public static float radius(",
        "halfMinimum",
        "public static float textScale(",
        "width * 0.88f",
        "height * 0.78f",
        "safeDensity(",
        "finiteNonNegative("):
    if marker not in geometry_source:
        fail("Shared keycap geometry is missing a safe bound: " + marker)

for marker in (
        "per-key padding must never consume more than one quarter",
        "very small utility keys",
        "rounded corners must not exceed half",
        "pill corners must fit",
        "long labels must shrink",
        "zero-sized content must not produce a non-finite text scale"):
    if marker not in geometry_test_source:
        fail("Keycap geometry regression coverage is missing: " + marker)

if "SoulKeysKeycapGeometryTest.run();" not in foundation_source:
    fail("Keycap geometry tests are not executed by the foundation suite.")
if "SoulKeysKeycapGeometry.java" not in foundation_script or (
        "SoulKeysKeycapGeometryTest.java" not in foundation_script):
    fail("Keycap geometry model/tests are not compiled in the foundation suite.")

for marker in (
        'SoulKeysKeyboardSettings.bool(prefs, "soulkeys_key_labels_visible")',
        'SoulKeysKeyboardSettings.bool(prefs, "soulkeys_hint_visible")',
        "getHintLabel(true, hintMode >= 2)",
        "getAltHintLabel(true, hintMode >= 2)",
        "keyStyle.labelOpacity",
        "SoulKeysKeyIdentity.isFunctionClass(keyStyle.keyClass)",
        "SoulKeysTheme.withOpacity(primaryColor, keyStyle.labelOpacity)",
        "SoulKeysTheme.withOpacity(hintColor, hintOpacity)",
        "labelOffsetY"):
    if marker not in full_preview_source:
        fail("Full keyboard preview is missing live key labels or hints: " + marker)

for marker in (
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_gap")',
        'SoulKeysKeyboardSettings.bool(prefs, "soulkeys_key_labels_visible")',
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_label_offset_y")',
        "if (!enabled) press = progress < 0.82f ? 1.0f : 0.0f"):
    if marker not in press_preview_source:
        fail("Interactive keypress preview diverges from the live keycap state: " + marker)
