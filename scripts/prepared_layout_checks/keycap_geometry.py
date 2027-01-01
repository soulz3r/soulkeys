"""Verify keycap geometry and text-fit parity across every keyboard renderer."""

from .common import *

def fail(message: str) -> None:
    sys.exit(message)

live_key_source = (
    base / "scripts/prepare_source/keyboard_appearance.py"
).read_text(encoding="utf-8")
live_label_source = (
    base / "scripts/prepare_source/keyboard_key_rendering.py"
).read_text(encoding="utf-8")
full_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewView.java"
).read_text(encoding="utf-8")
mode_line_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewModeLineRenderer.java"
).read_text(encoding="utf-8")
press_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
).read_text(encoding="utf-8")
geometry_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometry.java"
).read_text(encoding="utf-8")
theme_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTheme.java"
).read_text(encoding="utf-8")
geometry_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometryTest.java"
).read_text(encoding="utf-8")
keyboard_model_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardPreviewModel.java"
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
        "SoulKeysTheme.withOpacity(",
        "soulKeyBackgroundColor",
        "soulKeyStyle.fillOpacity",
        "soulKeyStyle.borderColor",
        "soulKeyStyle.pressColor",
        "pulseAlpha = pulseAlpha * Color.alpha(soulKeyPressColor) / 255"):
    if marker not in live_label_source:
        fail("Live key surface and press effects must preserve ARGB alpha: " + marker)

for marker in (
        "int alpha = ((color >>> 24) & 0xff) * percent / 100;",
        "return (color & 0x00ffffff) | (alpha << 24);"):
    if marker not in theme_source:
        fail("Shared opacity composition must preserve the source color's ARGB alpha: " + marker)

for marker in (
        "SoulKeysKeycapGeometry.textScale(",
        "SoulKeysKeycapGeometry.labelScale(",
        "soulKeyStyle.labelScale"):
    if marker not in live_label_source:
        fail("Live key legends are not fitted to their actual content bounds: " + marker)

for marker in (
        "soulLabelFamily",
        "soulLabelTypefaceStyle",
        "soulResolvedLabelFamily",
        "soulResolvedLabelStyle",
        "paint.setTypeface(getSoulKeyTypeface(",
        "padding.left + Math.round(keyCapInset + stylePaddingX)",
        "key.width - padding.right - Math.round(keyCapInset + stylePaddingX)",
        "keyCapInset + stylePaddingY",
        "keyContentBounds.width()",
        "keyContentBounds.height()"):
    if marker not in live_key_source:
        fail("Live key appearance is missing typeface or content-bound geometry: " + marker)

if live_label_source.count("SoulKeysKeycapGeometry.labelScale(") < 2:
    fail("Live keyboard must apply global and per-key label scale to primary labels.")
if "soulLabelScale * soulHintScale" not in live_label_source:
    fail("Live keyboard must apply global label scale to corner hints.")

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
        "public static float globalLabelScale(",
        "Math.max(80, Math.min(120, percent)) / 100.0f",
        "public static float labelScale(",
        "Math.max(60, Math.min(150, localPercent))"):
    if marker not in geometry_source:
        fail("Shared label scaling is missing its bounded global and per-key rules: " + marker)

for marker in (
        "global label scale must cover the supported minimum, default and maximum",
        "global label scale must safely clamp malformed values",
        "global and per-key label scales must compose independently"):
    if marker not in geometry_test_source:
        fail("Global and per-key label scaling lacks regression coverage: " + marker)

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
if "LABEL_VERTICAL_ADJUSTMENT = 0.55f" not in geometry_source:
    fail("Key drawing and Settings previews must share one label baseline adjustment.")
for marker in (
        "SoulKeysKeycapGeometry.LABEL_VERTICAL_ADJUSTMENT",
        "soulKeyLabelOffsetY * soulDensity"):
    if marker not in live_key_source:
        fail("The live key renderer is missing shared baseline positioning: " + marker)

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
        "SoulKeysKeyboardSettings.bool(",
        'host.settingsPreferences(), "soulkeys_key_labels_visible"',
        'host.settingsPreferences(), "soulkeys_hint_visible"',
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
        "keyboardModel.keyboard()",
        "keyboardModel.keyTextSizePx()",
        "SoulKeysKeycapGeometry.LABEL_VERTICAL_ADJUSTMENT",
        'paint.getTextBounds("H", 0, 1, labelHeightBounds)',
        "host.dp(hintOffsetY)",
        "globalLabelScale * hintScale",
        "paint.setFakeBoldText(key.isCursor)",
        "paint.setFakeBoldText(false)",
        "SoulKeysTheme.withOpacity(surface, keyStyle.fillOpacity)",
        'paint.getTextBounds("H", 0, 1, hintBounds)'):
    if marker not in full_preview_source:
        fail("Full keyboard preview must use live keyboard text metrics and alpha rules: " + marker)

for marker in (
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_gap")',
        'SoulKeysKeyboardSettings.bool(prefs, "soulkeys_key_labels_visible")',
        "host.dp(SoulKeysKeyboardSettings.integer(",
        'prefs, "soulkeys_key_label_offset_y")) * geometryScale',
        "if (!enabled) press = progress < 0.82f ? 1.0f : 0.0f"):
    if marker not in press_preview_source:
        fail("Interactive keypress preview diverges from the live keycap state: " + marker)
for marker in (
        "public static float fitScale(",
        "availableWidth / keyWidth",
        "availableHeight / keyHeight"):
    if marker not in geometry_source:
        fail("Real key preview fitting is missing a bounded aspect-ratio contract: " + marker)

for marker in (
        "keyboardModel.keyboard()",
        "keyboardModel.keyTextSizePx()"):
    if marker not in full_preview_source:
        fail("Whole-keyboard preview must use the shared active layout and text metrics: " + marker)
for marker in (
        "SoulKeysKeyboardPreviewModel keyboardModel",
        "keyboardModel.fitKey(",
        "keyboardModel.previewKeyWidthPx()",
        "keyboardModel.previewKeyHeightPx()",
        "canvas.clipRect(left, -keyHeight * 0.5f",
        'Typeface.create("sans-serif-medium", Typeface.NORMAL)',
        "canvas.clipRect(bounds)",
        "previewClass.toUpperCase"):
    if marker not in press_preview_source:
        fail("Press preview must use actual key geometry and the live physical-key clip: " + marker)
for marker in (
        "keyboardModel.keyTextSizePx()",
        "keyboardModel.previewKeyScale()",
        "SoulKeysKeycapGeometry.labelScale(",
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_label_scale")',
        "keyStyle.labelScale);",
        "keyStyle.paddingX * geometryScale",
        "keyStyle.radius * geometryScale",
        "host.dp(keyStyle.borderWidth) * geometryScale",
        "intensity * density * geometryScale",
        "compactLegend ? 0.75f : 1.0f",
        "SoulKeysKeycapGeometry.LABEL_VERTICAL_ADJUSTMENT",
        "SoulKeysKeyboardPreviewModel.previewLabel(previewClass, keyLabel)",
        "float spread = (frame.glow * 2.4f + frame.ripple * 3.2f",
        "intensity * density * geometryScale",
        "labelBaseline = fittedLabelHeight",
        "pulseBounds.inset(-density * geometryScale",
        "radius + density * geometryScale + spread"):
    if marker not in press_preview_source:
        fail("Press preview must use the live key typography and scaled geometry: " + marker)

for marker in (
        "keyboard.applySoulKeysModeLineLayout(display, preferences)",
        "new SoulKeysModeLine.Display(",
        "SoulKeysModeLinePreferenceReader.readStoredPreferences(preferences)",
        "key.soulKeysModeLineDisplay = display",
        "key.soulKeysModeLineComponentId"):
    if marker not in keyboard_model_source:
        fail("Full keyboard preview must apply the live mode-line layout model: " + marker)
for marker in (
        "drawModeLinePreview(canvas, theme)",
        "modeLineRenderer.draw(this, canvas, keyboard, theme,",
        "key.soulKeysModeLineComponentId != null"):
    if marker not in full_preview_source:
        fail("Full keyboard preview must render real mode-line components, not XML placeholders: " + marker)
if "SoulKeysModeLineKeyRenderer.draw(view, canvas, key, 0, 0," not in mode_line_preview_source:
    fail("Full keyboard preview must draw the real mode-line key components.")

for marker in (
        "R.xml.soulkeys_standard_seventh",
        "R.xml.kbd_compact_seventh",
        "new LatinKeyboard(context, resource(preferences), 0",
        "keyboard.getKeys()",
        "SoulKeysKeyStyleOverrides.classify(key)",
        "SoulKeysKeyIdentity.fromLabel(key.shiftLabel.toString())",
        "key.width",
        "key.height",
        "displayHeightPixels",
        "displayDensityDpi",
        "modeLineRowHeightScale",
        "SoulKeysKeycapGeometry.fitScale("):
    if marker not in keyboard_model_source:
        fail("Press preview geometry must originate from the selected XML keyboard model: " + marker)
for marker in (
        "float keyTextSizePx = 18.0f",
        "Math.min(widths[count / 2], heights[count / 2]) * 0.6f",
        "float previewKeyScale = 1.0f",
        "float previewKeyScale()"):
    if marker not in keyboard_model_source:
        fail("Shared keyboard preview model must expose real key typography and fit scale: " + marker)
for marker in (
        "real key dimensions must not be enlarged",
        "wide spacebar previews must preserve the real aspect ratio",
        "tall utility keys must fit the actual preview viewport",
        "invalid preview viewports or key dimensions"):
    if marker not in geometry_test_source:
        fail("Real-key press-preview fitting lacks regression coverage: " + marker)

if "if (scale <= 0.0f) scale = 1.0f;" in keyboard_model_source:
    fail("An unfit keyboard preview must not enlarge a key beyond the available viewport.")
