"""Contracts for popup dimensions, placement and preview/runtime parity."""

from .common import *

def fail(message: str) -> None:
    sys.exit(message)

popup_source = (
    base / "scripts/prepare_source/keyboard_popup_preview.py"
).read_text(encoding="utf-8")
motion_prepare_source = (
    base / "scripts/soulkeys_motion.py"
).read_text(encoding="utf-8")
geometry_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard" / "SoulKeysPopupGeometry.java"
).read_text(encoding="utf-8")
popup_renderer_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard" / "SoulKeysMotionInteractionRenderer.java"
).read_text(encoding="utf-8")
popup_view_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard" / "SoulKeysMotionDemoView.java"
).read_text(encoding="utf-8")
popup_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysPopupGeometryTest.java"
).read_text(encoding="utf-8")
popup_timing_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPopupTiming.java"
).read_text(encoding="utf-8")
popup_timing_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysPopupTimingTest.java"
).read_text(encoding="utf-8")
foundation_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"
).read_text(encoding="utf-8")
foundation_script = (base / "scripts/test-foundation.sh").read_text(encoding="utf-8")
popup_layout_source = (
    base / "app/src/main/res/layout/key_preview.xml"
).read_text(encoding="utf-8")
preview_settings_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreviewSettings.java"
).read_text(encoding="utf-8")
feedback_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsFeedbackPages.java"
).read_text(encoding="utf-8")
motion_demo_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionDemoView.java"
).read_text(encoding="utf-8")
feedback_position_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsFeedbackPages.java"
).read_text(encoding="utf-8")
settings_controls_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsControls.java"
).read_text(encoding="utf-8")
settings_option_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
).read_text(encoding="utf-8")
popup_timing_template = (
    base / "scripts/soulkeys_motion_templates/preview_and_press.javafrag"
).read_text(encoding="utf-8")
preview_settings_model_source = preview_settings_source

popup_size_replacement = popup_source.split(
    'popup_dimensions_replacement = """', 1)[1].split('"""', 1)[0]
if "key.width" in popup_size_replacement or "key.getWidth()" in popup_size_replacement:
    fail("Automatic character popup width must not inherit physical key width.")
for marker in (
        "SoulKeysPreviewSettings.integer(",
        "SoulKeysPreviewSettings.bool(",
        "SoulKeysPreviewSettings.string(",
        'previewPrefs, "soulkeys_preview_duration"',
        'previewPrefs, "soulkeys_preview_max_duration"',
        'previewPrefs, "soulkeys_preview_hold_visible"',
        'soulPreviewPrefs, "soulkeys_preview_enabled"',
        'soulPreviewPrefs, "soulkeys_preview_special_keys"',
        'soulPreviewPrefs, "soulkeys_preview_width"',
        'soulPreviewPrefs, "soulkeys_preview_height"',
        'soulPreviewPrefs, "soulkeys_preview_size"',
        'soulPreviewPrefs, "soulkeys_preview_background"',
        "SoulKeysTheme.isValid(configuredSoulTheme)"):
    if marker not in popup_source:
        fail("Live popup preferences are not safely normalized: " + marker)
if any((".getInt(\"soulkeys_preview_" in popup_source,
        ".getBoolean(\"soulkeys_preview_" in popup_source,
        ".getString(\"soulkeys_preview_" in popup_source)):
    fail("Live popup rendering must use typed preference readers, not raw SharedPreferences casts.")

for marker in (
        '"soulkeys_preview_enabled"',
        '"soulkeys_preview_size"',
        '"soulkeys_preview_duration"',
        '"soulkeys_preview_max_duration"',
        '"soulkeys_preview_hide_delay"',
        'if ("soulkeys_preview_size".equals(key)) return 26;',
        'if ("soulkeys_preview_duration".equals(key)) return 180;',
        'if ("soulkeys_preview_size".equals(key)) return clamp(value, 20, 34);',
        'if ("soulkeys_preview_duration".equals(key)) return clamp(value, 120, 360);'):
    if marker not in preview_settings_source:
        fail("Typed popup preference schema is incomplete: " + marker)

for marker in (
        "SoulKeysTheme.withOpacity(",
        "soulPreviewForeground, soulPreviewOpacity)",
        "soulPreviewFill, soulPreviewBackgroundOpacity)",
        "soulPreviewBorderColor, soulPreviewOpacity)",
        "SoulKeysPopupGeometry.resolveSize(",
        "soulPreviewMeasuredTextWidth",
        "soulPopupSize.paddingXPx",
        "soulPopupSize.paddingYPx",
        "mPreviewText.setWidth(popupWidth)",
        "mPreviewText.setHeight(popupHeight)",
        "getWindowVisibleDisplayFrame(soulVisibleFrame)",
        "getLocationInWindow(mOffsetInWindow)",
        "getLocationOnScreen(soulWindowLocation)",
        "SoulKeysPopupGeometry.resolvePosition(",
        "soulVisibleFrame.left",
        "soulVisibleFrame.bottom"):
    if marker not in popup_source:
        fail("Live popup sizing/placement is missing shared geometry contract: " + marker)

for marker in (
        "public static Size resolveSize(",
        "public static Position resolvePosition(",
        "MIN_AUTO_WIDTH_DP",
        "MAX_WIDTH_DP",
        "EDGE_INSET_DP",
        "configuredWidthDp > 0",
        "measuredTextWidthPx",
        "availableWidthPx",
        "paddingXPx",
        "paddingYPx",
        "textScale",
        "finiteNonNegative(",
        "visibleTop",
        "visibleBottom",
        "windowScreenX",
        "windowScreenY",
        "movedBesideKey"):
    if marker not in geometry_source:
        fail("Popup geometry model is missing a boundary or measurement contract: " + marker)

if "key.width" in popup_source[popup_source.find("popup_dimensions_replacement"):popup_source.find("popup_position_anchor")]:
    fail("Popup size must not depend on a physical key's width.")

if ("private int popupInt(android.content.SharedPreferences prefs, String key)" not in popup_renderer_source
        or "host.previewIntegerSetting(key, SoulKeysPreviewSettings.integer(prefs, key))" not in popup_renderer_source):
    fail("Motion Lab popup integers must use typed preferences and live preview overrides.")

for marker in (
        "SoulKeysPopupGeometry.resolveSize(",
        "popupInt(prefs, \"soulkeys_preview_width\")",
        "popupInt(prefs, \"soulkeys_preview_height\")",
        "popupInt(prefs, \"soulkeys_preview_padding\")",
        "SoulKeysPreviewSettings.string(prefs, \"soulkeys_preview_position\")",
        "popupInt(prefs, \"soulkeys_preview_offset_x\")",
        "popupInt(prefs, \"soulkeys_preview_offset_y\")",
        "boolean centeredPopup",
        "popupBaseCenterY",
        "configuredTextSize",
        "popupSize.paddingXPx",
        "popupSize.paddingYPx",
        "popupSize.textScale",
        "boolean hasSurface",
        "if (shadow > 0)",
        "if (border > 0)",
        "int surfaceOpacity = \"translucent\".equals(backgroundMode)"):
    if marker not in popup_renderer_source:
        fail("Motion Lab popup appearance is not derived from live popup geometry: " + marker)

if "autoPopupWidth" in popup_renderer_source or "host.dp(34) + popupPadding" in popup_renderer_source:
    fail("Motion Lab must not keep its old hard-coded popup width formula.")
if 'paint.measureText("a")' not in popup_renderer_source or (
        'canvas.drawText("a", 0.0f, baseline, paint)' not in popup_renderer_source):
    fail("Motion Lab popup width must be measured from the exact preview glyph it draws.")
for marker in (
        "popupInt(prefs, \"soulkeys_preview_entry_duration\")",
        "popupInt(prefs, \"soulkeys_preview_exit_duration\")",
        "SoulKeysPreviewSettings.string(host.settingsPreferences(), \"soulkeys_preview_easing\")",
        "centeredPopup",
        "popupInt(prefs, \"soulkeys_preview_offset_x\")",
        "popupInt(prefs, \"soulkeys_preview_offset_y\")"):
    if marker not in popup_renderer_source:
        fail("Motion Lab popup geometry/timing is not connected to the live settings: " + marker)
if any(marker in popup_renderer_source for marker in (
        '.getInt("soulkeys_preview_', '.getString("soulkeys_preview_',
        '.getBoolean("soulkeys_preview_')):
    fail("Motion Lab popup appearance must use typed, validated preference reads.")

for marker in (
        "SoulKeysPopupGeometry.resolveSize(",
        "popupSize.paddingXPx", "popupSize.paddingYPx",
        "SoulKeysPreviewSettings.borderColor(prefs, theme)",
        'if ("custom".equals(colorMode))',
        'if (!hasSurface && shadow == 0 && borderWidth == 0)',
        "demo.setAlpha(1.0f)"):
    if marker not in feedback_pages_source:
        fail("Feedback popup sample does not match the live surface geometry: " + marker)
if "demo.setAlpha(opacity / 100.0f)" in feedback_pages_source:
    fail("Popup text opacity must not dim its border, surface shadow or whole view.")
for marker in (
        "SoulKeysPreviewSettings.integer(",
        'host.settingsPreferences(), "soulkeys_preview_entry_duration"',
        "SoulKeysPreviewSettings.string(",
        'host.settingsPreferences(), "soulkeys_preview_exit_animation"',
        'host.settingsPreferences(), "soulkeys_preview_exit_duration"'):
    if marker not in motion_demo_source:
        fail("Motion demo timing must use the typed popup settings schema: " + marker)

if any(marker in popup_renderer_source for marker in (
        '.getInt("soulkeys_preview_', '.getString("soulkeys_preview_',
        '.getBoolean("soulkeys_preview_')):
    fail("Motion Lab popup appearance must use typed, validated preference reads.")
if 'android:layout_height="wrap_content"' not in popup_layout_source:
    fail("Popup TextView resource must not impose a fixed height before runtime sizing.")

for marker in (
        "mSoulKeysPreviewDismissRequestedAt",
        "SoulKeysPreviewSettings.bool(",
        'previewPrefs, "soulkeys_preview_hold_visible"',
        "SoulKeysPopupTiming.dismissStartDelay("):
    if marker not in popup_source:
        fail("Popup visibility deadline is not connected to the live dismiss path: " + marker)
for marker in (
        "final boolean soulPreviewWasShowing = mPreviewPopup.isShowing();",
        "mHandler.scheduleMaximumPreviewDismiss(",
        "SoulKeysPreviewSettings.bool(",
        "soulkeys_preview_max_duration",
        "soulkeys_preview_exit_duration",
        "SoulKeysPopupTiming.dismissStartDelay("):
    if marker not in motion_prepare_source:
        fail("Popup lifecycle preparation is missing its single live scheduling owner: " + marker)
if "boolean soulPreviewWasShowing" in popup_source:
    fail("Popup and motion overlays must not declare duplicate show-state locals.")
if motion_prepare_source.count("final boolean soulPreviewWasShowing = mPreviewPopup.isShowing();") != 1:
    fail("The generated showKey method must have exactly one popup show-state local.")
if motion_prepare_source.count("mHandler.scheduleMaximumPreviewDismiss(") != 1:
    fail("The maximum popup visibility timer must have exactly one scheduling owner.")
if "SoulKeysPopupTiming.remainingExitDuration(" not in popup_timing_template:
    fail("The popup exit animation must be bounded by the visibility deadline.")

for marker in (
        "public static long dismissStartDelay(",
        "public static long remainingExitDuration(",
        "maximum - Math.min(maximum, exit)",
        "Math.min(requested, remaining)"):
    if marker not in popup_timing_source:
        fail("Popup timing model is missing a bounded deadline rule: " + marker)
for marker in (
        "exit animation must fit before the maximum popup deadline",
        "exit animations must be shortened to the remaining visibility budget",
        "expired popup deadlines must dismiss without an extra exit delay"):
    if marker not in popup_timing_test_source:
        fail("Popup timing regression coverage is missing: " + marker)
if "SoulKeysPopupTimingTest.run();" not in foundation_source:
    fail("Popup timing tests must run in the foundation suite.")
if "SoulKeysPopupTiming.java" not in foundation_script or (
        "SoulKeysPopupTimingTest.java" not in foundation_script):
    fail("The foundation javac invocation must compile popup timing tests.")

for marker in (
        "automatic popup width must use text plus padding",
        "fixed popup width and height",
        "popup dimensions must stay inside a small visible display frame",
        "long labels must scale down",
        "above-key popup placement",
        "centered popup mode",
        "visible top inset",
        "visible right edge",
        "window and screen coordinates"):
    if marker not in popup_test_source:
        fail("Popup geometry regression coverage is missing: " + marker)

for marker in (
        "SoulKeysPopupGeometry.clampCenter(",
        "clampCenter(0.0f, 240.0f, 100.0f)"):
    if marker not in geometry_source and marker not in popup_test_source:
        fail("Popup preview canvas clamp is missing: " + marker)

if not all(marker in feedback_position_pages_source for marker in (
        '"LIVE POSITION PREVIEW"',
        'host.motionDemoKind = "soulkeys_preview_entry_animation"',
        "new SoulKeysMotionDemoView(host)",
        "SoulKeysPreviewSettings.string(host.prefs, \"soulkeys_preview_entry_animation\")")):
    fail("Popup position Settings page must render a live motion preview.")
for marker in (
        "PAGE_FEEDBACK_POSITION.equals(host.currentPage)",
        "host.previewIntegerOverrides.put(key, selected)",
        "host.motionPreview.invalidate()",
        "PAGE_FEEDBACK_POSITION.equals(host.currentPage)"):
    if marker not in settings_controls_source:
        fail("Popup position slider changes are not live in the preview: " + marker)
if "PAGE_FEEDBACK_POSITION.equals(host.currentPage)" not in settings_option_source:
    fail("Popup position option tiles must refresh their live preview.")

if "SoulKeysPopupGeometryTest.run();" not in foundation_source:
    fail("Popup geometry tests must run in the foundation suite.")
if "SoulKeysPopupGeometry.java" not in foundation_script or (
        "SoulKeysPopupGeometryTest.java" not in foundation_script):
    fail("The foundation javac invocation must compile the popup geometry model and tests.")

for marker in (
        "SoulKeysPreviewSettings.string(",
        'prefs, "soulkeys_preview_entry_animation"',
        "SoulKeysPreviewSettings.string(prefs, \"soulkeys_preview_exit_animation\")",
        "SoulKeysPreviewSettings.integer(prefs, \"soulkeys_preview_entry_duration\")",
        "SoulKeysPreviewSettings.string(prefs, \"soulkeys_preview_easing\")",
        "SoulKeysPreviewSettings.integer(prefs, \"soulkeys_preview_movement_intensity\")",
        "SoulKeysPreviewSettings.integer(prefs, \"soulkeys_preview_scale_intensity\")",
        "SoulKeysPreferences.getBoolean(prefs, \"soulkeys_reduce_motion\", false)"):
    if marker not in popup_timing_template:
        fail("Popup animation must use validated preference readers: " + marker)
if any(marker in popup_timing_template for marker in (
        'prefs.getInt("soulkeys_preview_', 'prefs.getString("soulkeys_preview_',
        'prefs.getBoolean("soulkeys_preview_',
        'prefs.getBoolean("soulkeys_reduce_motion"')):
    fail("Popup motion must not cast unvalidated SharedPreferences values.")
if 'oneOf(legacy, "bounce",' not in preview_settings_model_source or (
        "withOff(SoulKeysInteractionMotion.popupEntryStyles())" not in preview_settings_model_source):
    fail("Legacy popup animation defaults must be normalized before use.")
