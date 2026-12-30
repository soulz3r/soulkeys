"""settings pages prepared-source checks."""
from .common import *


settings_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
if not settings_path.is_file():
    sys.exit("Missing prepared SoulKeys Settings activity.")
settings_source = settings_path.read_text(encoding="utf-8")
for widget_name in (
        "SoulKeysGuidePracticeEditText.java",
        "SoulKeysControlDeckView.java",
        "SoulKeysThemePreviewView.java",
        "SoulKeysModeLinePreviewView.java",
        "SoulKeysGuideMotionDemoView.java",
        "SoulKeysMotionDemoView.java",
        "SoulKeysGuidePages.java",
        "SoulKeysGuideCatalog.java",
        "SoulKeysGuideCommandReference.java",
        "SoulKeysGuidePageExamples.java",
        "SoulKeysGuidePractice.java",
        "SoulKeysGuideScenarioCatalog.java",
        "SoulKeysGuideMotionDemoRenderer.java",
        "SoulKeysSettingsAppearancePages.java",
        "SoulKeysSettingsMotionSoundPages.java",
        "SoulKeysSettingsFeedbackPages.java",
        "SoulKeysSettingsHomePages.java",
        "SoulKeysSettingsKeyboardProfilePages.java",
        "SoulKeysSettingsModeLinePages.java",
        "SoulKeysSettingsProductivityPages.java",
        "SoulKeysSettingsSystemPages.java",
        "SoulKeysSettingsUiComponents.java",
        "SoulKeysSettingsControls.java",
        "SoulKeysSettingsNavigation.java",
        "SoulKeysSettingsPageCache.java",
        "SoulKeysGuideCurriculum.java",
        "SoulKeysGuidePreview.java",
        "SoulKeysGuideProgress.java",
        "SoulKeysGuideProgressUi.java",
        "SoulKeysGuideLessonUi.java",
        "SoulKeysGuidePracticePersistence.java",
        "SoulKeysSettingsKeybindingActions.java"):
    widget_path = base / "build/work/java/org/pocketworkstation/pckeyboard" / widget_name
    if not widget_path.is_file():
        sys.exit(f"Missing extracted Settings UI module: {widget_name}")
    settings_source += "\n" + widget_path.read_text(encoding="utf-8")
if '"Terminal editing (Readline)  ·  default"' not in settings_source:
    sys.exit("Settings must identify Terminal (Readline) as the default editing profile.")
guide_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePages.java"
guide_pages_source = guide_pages_path.read_text(encoding="utf-8")
guide_curriculum_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideCurriculum.java"
guide_curriculum_source = guide_curriculum_path.read_text(encoding="utf-8")
guide_examples_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePageExamples.java"
guide_examples_source = guide_examples_path.read_text(encoding="utf-8")
readline_tip_method = guide_examples_source.find("String guideLessonTip(boolean emacs, String command)")
readline_tip_start = guide_examples_source.find("if (!emacs) {", readline_tip_method)
readline_tip_end = guide_examples_source.find("\n        }\n        if (\"kill-region\".equals(command))", readline_tip_start)
readline_tip = guide_examples_source[readline_tip_start:readline_tip_end]
if ("Readline shares several motions with Emacs" in guide_pages_source
        or "this.relatedMode = emacsRelation(command)" in guide_curriculum_source
        or readline_tip_start < 0 or readline_tip_end < 0 or "Emacs" in readline_tip):
    sys.exit("The active Readline guide must not display deferred Emacs comparisons.")
keyboard_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java"
keyboard_pages_source = keyboard_pages_path.read_text(encoding="utf-8")
mode_line_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
mode_line_pages_source = mode_line_pages_path.read_text(encoding="utf-8")
for marker in ("addModeLineLayout", "addModeLineComponents", "withVisibility", "withDensity",
               "currentModeLineConfig", "addPresets", "addGeometry", "addMotion",
               "addSurfaceStyle", "applyPreset", "SoulKeysModeLinePresets.all()",
               "SoulKeysModeLinePresets.HEIGHT_KEY",
               "SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY",
               "SoulKeysModeLinePresets.PALETTE_KEY",
               "SoulKeysModeLinePresets.SHAPE_KEY",
               "SoulKeysModeLinePresets.TYPEFACE_KEY",
               "SoulKeysModeLinePresets.SURFACE_KEY",
               "SoulKeysModeLinePreviewView", "MINIMAL STATUSLINES",
               "ADVANCED DESIGNS", "preset.description", "CUSTOM_TEXT_KEY",
               "chooseTapAction", "SoulKeysModeLineActions.actionFor",
               "SoulKeysModeLineActions.withAction", "setSingleChoiceItems(labels",
               "PAGE_KEYBOARD_MODE_LINE_PRESETS", "PAGE_KEYBOARD_MODE_LINE_LAYOUT",
               "PAGE_KEYBOARD_MODE_LINE_COMPONENTS", "PAGE_KEYBOARD_MODE_LINE_STYLE",
               "PAGE_KEYBOARD_MODE_LINE_MOTION", "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS",
               "addSuggestionsSettings(root)", "host.pinPagePreview(previewSection)",
               "host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE)"):

    if marker not in mode_line_pages_source:
        sys.exit("Mode-line Settings page is missing customization support: " + marker)

mode_line_reset_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsControls.java"
).read_text(encoding="utf-8")
for marker in (
        "PAGE_KEYBOARD_MODE_LINE.equals(page)",
        'key.startsWith("soulkeys_mode_line_")',
        "SoulKeysModeLineConfig.PROFILE_MAP_KEY.equals(key)",
        "SoulKeysProfileStore.captureModeLineProfile(host.prefs, modeLineProfileId)"):
    if marker not in mode_line_reset_source:
        sys.exit("Mode-line reset must clear settings, preserve named profiles and update the active profile.")

mode_line_profile_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
).read_text(encoding="utf-8")
mode_line_backup_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
).read_text(encoding="utf-8")
for marker in (
        "SoulKeysModeLinePresets.WIDTH_KEY",
        "SoulKeysModeLinePresets.HEIGHT_KEY",
        "SoulKeysModeLinePresets.GAP_KEY",
        "SoulKeysModeLinePresets.OPACITY_KEY",
        "SoulKeysModeLinePresets.CUSTOM_TEXT_KEY",
        "SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY",
        "SoulKeysModeLinePresets.PALETTE_KEY",
        "SoulKeysModeLinePresets.SHAPE_KEY",
        "SoulKeysModeLinePresets.TYPEFACE_KEY",
        "SoulKeysModeLinePresets.SURFACE_KEY"):
    if marker not in mode_line_profile_source or marker not in mode_line_backup_source:
        sys.exit("Mode-line geometry is missing profile or backup persistence: " + marker)

for hidden_label in ("Emacs editing", "Vim modal editing",
                     "Open Emacs guide", "Open Vim guide"):
    if hidden_label in keyboard_pages_source:
        sys.exit("Deferred editor mode is still exposed by Keyboard settings: " + hidden_label)

for marker in (
    "SoulKeysSettingsPageCache",
    "settingsPageCache.activate(page, restoreScrollY)",
    "settingsPageCache.deactivate()",
    "settingsPageCache.install(page, root, restoreScrollY)",
):
    if marker not in settings_source:
        sys.exit(f"Settings page-state cache is missing: {marker}")
if "settingsPageContainer.removeAllViews()" in settings_source:
    sys.exit("Settings navigation must not destroy every page view on each render.")
cache_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsPageCache.java"
cache_source = cache_path.read_text(encoding="utf-8")
ui_components_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
ui_components_source = ui_components_path.read_text(encoding="utf-8")
layout_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsLayout.java"
layout_source = layout_path.read_text(encoding="utf-8")
for marker in (
    "host.settingsPreviewContainer = new FrameLayout(host)",
    "host.settingsRoot.addView(host.settingsPreviewContainer",
    "host.settingsRoot.addView(host.settingsScrollView",
    "void pinPagePreview(View preview)",
    "void showPinnedPagePreview(View preview)",
    "settingsPreviewContainer.setVisibility(View.VISIBLE)",
    "Math.min(metrics.widthPixels, metrics.heightPixels)",
    "return Math.max(0.80f, Math.min(1.12f, widthScale))",
    "return value * responsiveScale()",
    "Math.round(value * host.getResources().getDisplayMetrics().density)",
):
    if (marker not in settings_source and marker not in ui_components_source
            and marker not in layout_source):
        sys.exit("Responsive pinned Settings preview is missing: " + marker)
for marker in (
    "host.takePendingPagePreview()",
    "final View pinnedPreview",
    "host.showPinnedPagePreview(entry.pinnedPreview)",
):
    if marker not in cache_source:
        sys.exit("Settings page cache must preserve its pinned preview: " + marker)
for marker in (
    "view.setHorizontallyScrolling(false)",
    "tile.setMaxLines(2)",
    "tile.setTextSize(sp(13))",
    "LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f",
    "view.setClipChildren(false)",
    "card.setClipToPadding(false)",
):
    if marker not in ui_components_source:
        sys.exit("Responsive Settings text/layout is missing: " + marker)

guide_demo_renderer_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideMotionDemoRenderer.java"
guide_demo_renderer_source = guide_demo_renderer_path.read_text(encoding="utf-8")
if "paint.setTextSize(host.dp(10))" not in guide_demo_renderer_source:
    sys.exit("Animated guide demo typography must scale with display density.")

appearance_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearancePages.java"
appearance_pages_source = appearance_pages_path.read_text(encoding="utf-8")
key_style_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStylePages.java"
).read_text(encoding="utf-8")
key_style_controls_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStyleControls.java"
).read_text(encoding="utf-8")
key_style_pages_source += "\n" + key_style_controls_source
motion_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsMotionSoundPages.java"
).read_text(encoding="utf-8")
foundation_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"
).read_text(encoding="utf-8")
for marker in (
        "PAGE_APPEARANCE_CLASSES", "PAGE_APPEARANCE_CLASS_STYLES",
        "PAGE_APPEARANCE_INDIVIDUAL", "buildKeyClassEditor(root)",
        "buildIndividualKeyEditor(root)", "SoulKeysKeyStyleOverrides.setClassValue",
        "SoulKeysKeyStyleOverrides.setKeyValue", "KEY CLASS",
        "INDIVIDUAL KEY OVERRIDE", "LIVE KEYPRESS PREVIEW"):
    if marker not in appearance_pages_source + key_style_pages_source:
        sys.exit("Key appearance editor is missing customization support: " + marker)
if ("isAppearancePage(requestedPage)" not in settings_source
        or "PAGE_APPEARANCE_CLASS_STYLES.equals(page)" not in settings_source
        or "PAGE_APPEARANCE_INDIVIDUAL.equals(page)" not in settings_source):
    sys.exit("Focused key-appearance editors are not connected to Settings navigation.")
for page_id in ("PAGE_APPEARANCE_CLASS_STYLES", "PAGE_APPEARANCE_INDIVIDUAL"):
    if page_id + ".equals(page)" not in appearance_pages_source:
        sys.exit("Appearance destination is missing from its shared page registry: " + page_id)
key_style_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java"
).read_text(encoding="utf-8")
for marker in (
        "CLASS_STYLES_KEY",
        "KEY_OVERRIDES_KEY",
        "public Style resolve(Keyboard.Key key)",
        "classStyles.optJSONObject(role)",
        "keyOverrides.optJSONObject(keyId(key))",
        "keyOverrides.optJSONObject(codeId)",
        "public static String keyCodeId(Keyboard.Key key)",
        "SoulKeysKeyIdentity.classForLabel(keyLabel)",
        "paddingX", "paddingY", "labelScale", "borderCustomColor"):
    if marker not in key_style_source:
        sys.exit("Key appearance model is missing: " + marker)
keyboard_profile_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
).read_text(encoding="utf-8")
if ("SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY" not in keyboard_profile_source
        or "SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY" not in keyboard_profile_source
        or "SoulKeysKeyStyleOverrides.normalizeJson(key, value)" not in keyboard_profile_source):
    sys.exit("Per-key appearance overrides must be normalized and profile-persistent.")
key_style_read_block = key_style_source.split(
    "private static JSONObject readObject(", 1)[1].split("\n    }", 1)[0]
if "normalizeJson(key, encoded)" not in key_style_read_block:
    sys.exit("Per-key JSON must be bounded and normalized on every runtime and Settings read.")
if "MAX_ENCODED_LENGTH" not in key_style_source or (
        "encoded.length() > MAX_ENCODED_LENGTH" not in key_style_source):
    sys.exit("Per-key JSON must reject oversized stored override data.")
preview_profile_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreviewSettings.java"
).read_text(encoding="utf-8")
keymap_profile_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
).read_text(encoding="utf-8")
profile_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java"
).read_text(encoding="utf-8")
for source, marker in (
        (keyboard_profile_source, "public static void copyProfile("),
        (preview_profile_source, "public static void copyProfile("),
        (keymap_profile_source, "public static void copyProfile("),
        (profile_pages_source, "SoulKeysKeyboardSettings.copyProfile("),
        (profile_pages_source, "SoulKeysPreviewSettings.copyProfile("),
        (profile_pages_source, "SoulKeysKeymapStore.copyProfile(")):
    if marker not in source:
        sys.exit("Duplicated profiles must preserve every extended configuration: " + marker)
for marker in (
        '"borderColor"',
        '"font"',
        'addOverrideColor(keyStyle, null, keyLabel, "borderCustomColor"',
        'SoulKeysKeyStyleOverrides.keyString(host.prefs, keyLabel, field, fallback)',
        'input.setText(initialValue)',
    ):
    if marker not in key_style_pages_source:
        sys.exit("Individual-key editor is missing a style control: " + marker)
for marker in (
        'borderMode = string(layer, "borderColor", borderMode',
        'labelColorMode = string(layer, "labelColor",',
        'customBorder = string(layer, "borderCustomColor", customBorder',
        'customLabel = string(layer, "labelCustomColor", customLabel',
    ):
    if marker not in key_style_source:
        sys.exit("Key appearance layers must inherit unset properties: " + marker)
key_identity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentity.java"
).read_text(encoding="utf-8")
if ("public static String fromLabel(String label)" not in key_identity_source
        or "public static String fromCode(int primaryCode)" not in key_identity_source
        or "public static String keyId(Keyboard.Key key)" not in key_style_source):
    sys.exit("Text and icon-only keys need stable individual override identities.")
motion_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionInteractionRenderer.java"
).read_text(encoding="utf-8")
motion_model_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInteractionMotion.java"
).read_text(encoding="utf-8")
motion_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysInteractionMotionTest.java"
).read_text(encoding="utf-8")
visual_presets_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVisualPresets.java"
).read_text(encoding="utf-8")
visual_applier_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVisualPresetApplier.java"
).read_text(encoding="utf-8")
visual_preset_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysVisualPresetsTest.java"
).read_text(encoding="utf-8")
backup_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
).read_text(encoding="utf-8")
for marker in (
        "fillOpacity", "soulkeys_key_fill_opacity",
        "soulkeys_key_labels_visible", "soulkeys_hint_visible"):
    if marker not in key_style_source + keyboard_profile_source + appearance_pages_source:
        sys.exit("Key fill opacity and legend visibility are incomplete: " + marker)
for marker in (
        '"soulkeys_theme"', '"soulkeys_key_font"', '"soulkeys_press_animation"',
        '"soulkeys_key_radius"', '"soulkeys_key_gap"', '"soulkeys_key_border_width"',
        '"soulkeys_key_label_scale"', '"soulkeys_press_speed"',
        '"soulkeys_press_intensity"', '"soulkeys_popup_speed"', '"soulkeys_reduce_motion"'):
    if marker not in mode_line_profile_source:
        sys.exit("Legacy profile snapshot is missing a visual setting: " + marker)
for marker in (
        "soulkeys_preview_border_color", "soulkeys_preview_border_custom_color",
        "public static int borderColor("):
    if marker not in preview_profile_source:
        sys.exit("Popup border color is missing from its typed settings model: " + marker)
for marker in (
        "soulkeys_preview_border_color", "soulkeys_preview_border_custom_color",
        "soulkeys_key_fill_opacity", "soulkeys_key_labels_visible", "soulkeys_hint_visible"):
    if marker not in backup_source:
        sys.exit("Visual customization is missing from JSON backup: " + marker)
for marker in (
        "SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY",
        "SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY"):
    if marker not in backup_source:
        sys.exit("Key class and individual overrides must survive backup/restore: " + marker)
for marker in (
        "keyAppearances()", "popupAppearances()", "pressMotions()",
        "popupMotions()", "complete()"):
    if marker not in visual_presets_source:
        sys.exit("An independent visual preset family is missing: " + marker)
for marker in (
        "applyKeyAppearance(", "applyPopupAppearance(", "applyPressMotion(",
        "applyPopupMotion(", "applyComplete("):
    if marker not in visual_applier_source:
        sys.exit("Visual preset application is incomplete: " + marker)
for marker in (
        "addKeyAppearancePresetGrid(root)", "addCompletePresetGrid(root)",
        "addPressMotionPresets(root)", "addPopupAppearancePresets(root)",
        "addPopupMotionPresets(root)"):
    if marker not in appearance_pages_source + motion_pages_source:
        sys.exit("A visual preset family is not exposed in Settings: " + marker)
for marker in (
        'remove("soulkeys_key_fill_opacity")',
        'remove("soulkeys_key_labels_visible")',
        'remove("soulkeys_hint_visible")',
        "PAGE_APPEARANCE_CLASSES.equals(page)",
        "SoulKeysPreviewSettings.resetPopupAppearance(editor)",
        "SoulKeysPreviewSettings.resetMotion(editor)"):
    if marker not in settings_source:
        sys.exit("Visual customization reset path is incomplete: " + marker)
if "public static void resetPopupAppearance(SharedPreferences.Editor editor)" not in preview_profile_source:
    sys.exit("Popup appearance controls need an independent reset path.")
theme_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewView.java"
).read_text(encoding="utf-8")
for marker in (
        "boolean primaryLabelsVisible = SoulKeysKeyboardSettings.bool(",
        "boolean secondaryHintsVisible = SoulKeysKeyboardSettings.bool(",
        "if (primaryLabelsVisible && key.icon == null",
        "if (secondaryHintsVisible && (!hint.isEmpty() || !alternate.isEmpty()))",
        'previewInt("soulkeys_hint_opacity", 75)'):
    if marker not in theme_preview_source:
        sys.exit("Keyboard layout preview is missing a visibility/opacity setting: " + marker)
if ("host.dp(borderWidth)" in theme_preview_source
        or "float border = host.dp(borderWidth);" in theme_preview_source):
    sys.exit("Keyboard layout preview must resolve border width from the selected key style.")
if "float outlineWidth = host.dp(keyStyle.borderWidth);" not in theme_preview_source:
    sys.exit("Keyboard layout preview must render each key's configured border width.")
for nullable_varargs in (
        'string(layer, "borderCustomColor", customBorder, null)',
        'string(layer, "labelCustomColor", customLabel, null)',
        'string(layer, "pressCustomColor", pressCustomColor, null)'):
    if nullable_varargs in key_style_source:
        sys.exit("Key style parsing must not pass null as a varargs array: " + nullable_varargs)
motion_interaction_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionInteractionRenderer.java"
).read_text(encoding="utf-8")
motion_demo_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionDemoView.java"
).read_text(encoding="utf-8")
motion_base_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionDrawingBase.java"
).read_text(encoding="utf-8")
for marker in ("configuredPopupWidth", "configuredPopupPadding", "popupPaddingX", "popupPaddingY", "innerHeight", "SoulKeysPopupGeometry.resolveSize(", "popupWidth = popupSize.widthPx"):
    if marker not in motion_interaction_source:
        sys.exit("Motion Lab popup preview is missing a real appearance setting: " + marker)
for marker in (
        "SoulKeysInteractionMotion.pressDurationMillis(",
        "SoulKeysInteractionMotion.popupEntryDurationMillis(",
        "SoulKeysInteractionMotion.popupExitDurationMillis("):
    if marker not in motion_demo_source:
        sys.exit("Motion Lab timing must use the shared motion catalog: " + marker)
for obsolete in ("protected long pressDownDuration(", "protected long popupEntryDuration("):
    if obsolete in motion_base_source:
        sys.exit("Duplicate hard-coded Motion Lab timing remains: " + obsolete)
if "resolvedStyle.set(role, fillMode, fillColor, fillOpacity" not in key_style_source:
    sys.exit("Per-key appearance resolution must reuse a style object per snapshot.")
if "SoulKeysVisualPresetsTest.run()" not in foundation_test_source:
    sys.exit("Independent visual preset catalogs need foundation coverage.")
if ("SoulKeysInteractionMotion.applyEasing(" not in motion_source
        or "public static float applyEasing(String easing, float progress)" not in motion_model_source
        or "verifyEasingCurves()" not in motion_test_source):
    sys.exit("Motion Lab easing must affect both the preview and the live evaluator.")
if ('key.startsWith("soulkeys_guide_practice_v1_")' not in cache_source
        or "private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener =" in cache_source):
    sys.exit("Settings cache listener must ignore practice writes and initialize after host assignment.")
for marker in (
    "MAX_CACHED_SETTINGS_PAGES",
    "settingsPreferenceRevision",
    "preferenceListener",
    "private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener;",
    "this.preferenceListener = (preferences, key) -> onPreferenceChanged(key);",
    "private void onPreferenceChanged(String key)",
    "target.preferenceRevision != settingsPreferenceRevision",
    "settingsPageContainer.bringChildToFront(pageRoot)",
    "restoreScroll(entry, restoreScrollY)",
    "private void trim(String keepPage)",
):
    if marker not in cache_source:
        sys.exit(f"Settings page cache is missing: {marker}")
if "settingsRoot.setLayoutTransition(createSettingsLayoutTransition())" in settings_source:
    sys.exit("Settings layout transitions must not be installed on the entire Activity root.")
activity_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
activity_source = activity_path.read_text(encoding="utf-8")
if "import android.animation.LayoutTransition;" in activity_source or "setLayoutTransition(" in activity_source:
    sys.exit("Settings page navigation must not use competing LayoutTransition animations.")
if "settingsToolbar.animate()" in activity_source:
    sys.exit("Settings toolbar visibility must not animate independently of page navigation.")
if ("normalizeVisiblePage(String page)" not in activity_source
        or "guidePages.isEmacsChapterPage(page)" not in activity_source
        or "guidePages.isEmacsLessonPage(page)" not in activity_source):
    sys.exit("Legacy deferred-engine deep links must be redirected to the supported guide page.")

ui_components_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
ui_components_source = ui_components_path.read_text(encoding="utf-8")
if "enableSmoothLayoutChanges(view);" in ui_components_source:
    sys.exit("LayoutTransition must not be attached to every Settings column.")
system_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsSystemPages.java"
system_pages_source = system_pages_path.read_text(encoding="utf-8")
if "enableSmoothLayoutChanges(results);" in system_pages_source:
    sys.exit("Search results must not animate every item on each keystroke.")
if "PAGE_EMACS" in system_pages_source or "PAGE_VIM" in system_pages_source:
    sys.exit("Settings search must not expose deferred editor guides.")
keyboard_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java"
keyboard_pages_source = keyboard_pages_path.read_text(encoding="utf-8")
for hidden_label in ("Emacs editing", "Vim modal editing",
                     "Open Emacs guide", "Open Vim guide"):
    if hidden_label in keyboard_pages_source:
        sys.exit("Deferred editor mode is still exposed in Keyboard settings: " + hidden_label)

home_start = settings_source.rfind("void buildHome(LinearLayout root)")
home_end = settings_source.find("\n    }", home_start + 1)
if home_start < 0 or home_end < 0:
    sys.exit("Could not inspect the Settings home navigation.")
home_source = settings_source[home_start:home_end]
if ('addDeckTile(fifthRow, "09", "Readline guide"' not in home_source
        and 'addDeckTile(fifthRow, "10", "Readline guide"' not in home_source):
    sys.exit("The Settings home page must expose the Readline guide as a visible module.")
if "PAGE_READLINE" not in home_source:
    sys.exit("The Settings home Readline guide tile must open the Readline guide page.")

emacs_keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
readline_keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java"
for keymap_path in (emacs_keymap_path, readline_keymap_path):
    if not keymap_path.is_file():
        sys.exit(f"Missing built-in editing keymap: {keymap_path.name}")

built_in_commands = set()
for keymap_path in (emacs_keymap_path, readline_keymap_path):
    keymap_source = keymap_path.read_text(encoding="utf-8")
    built_in_commands.update(re.findall(
        r'bind\([^,\n]*,\s*"([a-z][a-z0-9-]+)"\)', keymap_source))

runtime_commands = set(re.findall(
    r'"([a-z][a-z0-9-]+)"\.equals\(command\)', ime_source))
missing_runtime_commands = sorted(built_in_commands - runtime_commands)
if missing_runtime_commands:
    sys.exit("Built-in keymap commands have no runtime executor: "
             + ", ".join(missing_runtime_commands))

for marker in (
    "private boolean applySoulKeysEdit(",
    "SoulKeysReadline.deleteCodePointsBefore(before, -argument)",
    "SoulKeysReadline.deleteCodePointsAfter(after, argument)",
    "SoulKeysReadline.deleteWhitespaceWordsBefore(before, argument, 2048)",
    "SoulKeysReadline.deleteWordsBefore(before, argument, 2048)",
    "SoulKeysReadline.killLineAfter(after, argument, 2048)",
    "SoulKeysReadline.deleteIndentation(before, after, 2048)",
    "SoulKeysReadline.paragraphRegion(value, point)",
    "SoulKeysReadline.beginningOfSentence(before)",
    "SoulKeysReadline.endOfSentence(after)",
    "before.codePointCount(target, before.length())",
    "after.codePointCount(0, boundary)",
    "if (!\"yank\".equals(command) && !\"rotate-yank\".equals(command))",
    "if (mSoulKeysSearchActive) clearSoulKeysSearch(current, true);",
    "mSoulKeysGotoLinePromptActive = false;",
    "mSoulKeysQuotedInsertActive = false;",
    "mSoulKeysCanRotateYank = false;",
):
    if marker not in ime_source:
        sys.exit(f"Prepared editor runtime is missing an audited behavior: {marker}")

for marker in (
    "addGuideCommandReference",
    "SoulKeysGuidePreview.forCommand(command)",
    "addGuidePrefixCard(root, true)",
    "C- means Ctrl. M- means Meta",
    "Learn the Readline movement, deletion, search and line-editing commands one step at a time.",
):
    if marker not in settings_source:
        sys.exit(f"Settings guide walkthrough support is missing: {marker}")
