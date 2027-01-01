"""Prepared Settings page checks split by responsibility."""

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
        "SoulKeysSettingsFilterChips.java",
        "SoulKeysSettingsNavigation.java",
        "SoulKeysSettingsPageCache.java",
        "SoulKeysGuideCurriculum.java",
        "SoulKeysGuidePreview.java",
        "SoulKeysGuideProgress.java",
        "SoulKeysGuideProgressUi.java",
        "SoulKeysGuideLessonUi.java",
        "SoulKeysGuidePracticePersistence.java",
        "SoulKeysSettingsKeybindingActions.java",
        "SoulKeysSettingsLayout.java"):
    widget_path = base / "build/work/java/org/pocketworkstation/pckeyboard" / widget_name
    if not widget_path.is_file():
        sys.exit(f"Missing extracted Settings UI module: {widget_name}")
    settings_source += "\n" + widget_path.read_text(encoding="utf-8")

cache_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsPageCache.java"
cache_source = cache_path.read_text(encoding="utf-8")
activity_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
activity_source = activity_path.read_text(encoding="utf-8")
ui_components_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
ui_components_source = ui_components_path.read_text(encoding="utf-8")
layout_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsLayout.java"
layout_source = layout_path.read_text(encoding="utf-8")

if settings_source.count("new Button(this)") + settings_source.count("new Button(host)") != 7:
    sys.exit("Every Settings button must be included in shared palette styling.")

for marker in (
    "android.graphics.drawable.StateListDrawable buttonBackground(",
    "button.setBackgroundTintList(null)",
    "button.setBackground(buttonBackground(normal, pressed, radius, outline))",
    "SoulKeysTheme.functionBackground(host.currentTheme())",
    "SoulKeysTheme.pressedBackground(host.currentTheme())",
    "styleSettingsButton(button, primary, 13)",
    "styleSettingsButton(select, selected, 12)",
    "styleSettingsButton(preview, false, 12)",
    "styleSettingsButton(chip, active, 20)",
    "styleSettingsButton(tile, selected, 12)",
    "styleSettingsButton(host.settingsBackButton, false, 14)",
):
    if marker not in settings_source and marker not in layout_source:
        sys.exit(f"Settings buttons are missing visible palette styling: {marker}")

if "host.setContentView(host.settingsRoot)" not in layout_source:
    sys.exit("Settings must install its Activity root exactly once and reuse it.")
if "previewIntegerOverrides.put(key, selected)" not in settings_source:
    sys.exit("Preview sliders must use transient values while dragging.")
if "setSettingsToolbarVisible(!PAGE_HOME.equals(page))" not in settings_source:
    sys.exit("Settings toolbar visibility must use the animated fixed toolbar.")
if "settingsRoot.setLayoutTransition(createSettingsLayoutTransition())" in settings_source:
    sys.exit("Settings layout transitions must not run across the whole Activity root.")
for marker in (
    "host.settingsPageContainer = new FrameLayout(host)",
    "void setSettingsToolbarVisible(boolean visible)",
    "settingsToolbar.setVisibility(visible ? View.VISIBLE : View.GONE)",
    "settingsToolbar.setAlpha(1.0f)",
    "settingsToolbar.setTranslationY(0.0f)",
    "cached.root.setVisibility(View.GONE)",
    "pageRoot.setVisibility(View.VISIBLE)",
    "host.settingsPageContainer.bringChildToFront(pageRoot)",
):
    if marker not in settings_source:
        sys.exit(f"Stable Settings page navigation is missing: {marker}")
if ".animate()" in cache_source or "settingsToolbar.animate()" in activity_source:
    sys.exit("Settings page navigation must not run overlapping property animations.")
if "settingsPageContainer.setLayoutTransition(" in activity_source:
    sys.exit("Settings page container must not animate cached sibling layouts.")
if "enableSmoothLayoutChanges(view)" in settings_source:
    sys.exit("Settings must not install a layout animator on every generic column.")
for marker in (
    "paletteGrid.removeAllViews()",
    "ArrayList<Button> paletteButtons",
    "host.previewIntegerOverrides.put(key, selected)",
    "host.previewIntegerOverrides.remove(key)",
    "updateSoundPackChoices(parent, value)",
    "final Button[] optionButtons",
):
    if marker not in settings_source:
        sys.exit(f"Settings controls must update in place: {marker}")

controls_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsControls.java"
controls_source = controls_path.read_text(encoding="utf-8")
slider_start = controls_source.find("void addSlider(LinearLayout parent")
slider_end = controls_source.find("void addToggle(LinearLayout parent", slider_start)
if slider_start < 0 or slider_end < 0:
    sys.exit("Could not inspect the SettingsControls slider owner.")
slider_source = controls_source[slider_start:slider_end]
progress_start = slider_source.find("onProgressChanged(SeekBar bar")
progress_end = slider_source.find("onStartTrackingTouch(SeekBar bar", progress_start)
if progress_start < 0 or progress_end < 0:
    sys.exit("Settings slider is missing its progress listener.")
if "host.prefs.edit()" in slider_source[progress_start:progress_end]:
    sys.exit("Settings sliders must not persist preferences on every drag frame.")
if "host.prefs.edit().putInt(key, selected).apply()" not in slider_source:
    sys.exit("Settings sliders must persist the final value after release.")

for forbidden in ("Terminal app behaviour", "PAGE_KEYBOARD_TERMINAL_APPS",
                 "SoulKeysTerminalAppPolicy", "ALLOW_READLINE_KEY", "ALLOW_SUGGESTIONS_KEY"):
    if forbidden in settings_source:
        sys.exit("Recognized-app layout overrides must be removed from Settings.")

if "Standard QWERTY layout" not in settings_source or "Terminal layout" not in settings_source:
    sys.exit("Settings must expose both selectable keyboard layouts.")
if ("SoulKeysPreferences.setKeyboardLayout(" not in settings_source
        or "SoulKeysPreferences.getKeyboardLayout(host.prefs)" not in settings_source):
    sys.exit("Keyboard layout selection is not persisted independently by its Settings owner.")
if "SoulKeysPreferences.setEditorEngine(" not in settings_source:
    sys.exit("Editing engine selection must remain a separate Settings control.")
if ('addTextHeightSlider(size, "Portrait height", "settings_height_portrait")' not in settings_source
        or 'addTextHeightSlider(size, "Landscape height", "settings_height_landscape")' not in settings_source):
    sys.exit("Standard keyboard must retain independent portrait and landscape height controls.")

