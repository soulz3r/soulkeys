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
if '"Readline editing  ·  default"' not in settings_source:
    sys.exit("Settings must identify Readline as the default editing profile.")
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
               "PAGE_KEYBOARD_MODE_LINE_MOTION", "host.pinPagePreview(previewSection)",
               "host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE)"):

    if marker not in mode_line_pages_source:
        sys.exit("Mode-line Settings page is missing customization support: " + marker)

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
for marker in (
    "settingsPreviewContainer = new FrameLayout(this)",
    "settingsRoot.addView(settingsPreviewContainer",
    "settingsRoot.addView(settingsScrollView",
    "void pinPagePreview(View preview)",
    "void showPinnedPagePreview(View preview)",
    "settingsPreviewContainer.setVisibility(View.VISIBLE)",
    "Math.min(metrics.widthPixels, metrics.heightPixels)",
    "return Math.max(0.80f, Math.min(1.12f, widthScale))",
    "return value * responsiveScale()",
    "Math.round(value * host.getResources().getDisplayMetrics().density)",
):
    if marker not in settings_source and marker not in ui_components_source:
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
    "tile.setMaxLines(3)",
    "tile.setTextSize(host.sp(12))",
    "LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f",
    "view.setClipChildren(false)",
    "card.setClipToPadding(false)",
    "demo.setTextSize(host.sp(",
    "host.pinPagePreview(previewAppearance)",
):
    if marker not in ui_components_source:
        sys.exit("Responsive Settings text/layout is missing: " + marker)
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
for marker in (
    "pageScrollPositions.put(currentPage, currentScrollY)",
    "settingsPageCache.activate(page, restoreScrollY)",
    "settingsPageCache.install(page, root, restoreScrollY)",
    "soulkeys.settings.scroll_y",
    'state.putBundle("soulkeys.settings.scroll_positions", savedScrollPositions)',
    'state.putStringArrayList("soulkeys.settings.history", new ArrayList<String>(pageHistory))',
    'settingsNavigation.previousPage(currentPage, pageHistory)',
    'settingsBackButton.setContentDescription("Navigate back")',
):
    if marker not in settings_source:
        sys.exit(f"Settings navigation/lifecycle contract is missing: {marker}")

if "setContentView(scroll)" in settings_source:
    sys.exit("Settings must not replace the Activity content when a page is rendered.")
if "scroll.post(() -> scroll.scrollTo(0, restoreScrollY))" in settings_source:
    sys.exit("Settings must not restore scroll through a newly-created ScrollView.")
cache_source = cache_path.read_text(encoding="utf-8")
if "entry.root.post(() -> {" not in cache_source or (
        "settingsScrollView.scrollTo(0, Math.max(0, scrollY))" not in cache_source):
    sys.exit("Cached Settings pages must restore and clamp scroll after the persistent view is laid out.")
render_start = settings_source.find("private void renderPage(String requestedPage, boolean recordHistory)")
render_end = settings_source.find("\n    @Override protected void onCreate", render_start)
if render_start < 0 or render_end < 0 or "setContentView(" in settings_source[render_start:render_end]:
    sys.exit("Settings renderPage must update the persistent page container only.")

for marker in (
    "void buildGuideOverview(LinearLayout root, boolean emacs)",
    'host.section(root, "START WITH THE BASICS"',
    'host.section(root, "YOUR LEARNING PATH"',
    "void buildGuideChapter(LinearLayout root, boolean emacs, String category)",
    "void buildGuideLesson(LinearLayout root, boolean emacs,",
    "addGuideModeActivation(root, emacs)",
    "addGuideCommandReference(root, selected[0], selected[1],",
    "CharSequence guidePreviewContent(String source)",
    "guideTouchInstruction(shortcut)",
    "guidePages.guideShortcutSteps(shortcut)",
    "CharSequence guideShortcutKeycaps(String shortcut)",
    'new android.text.SpannableStringBuilder("TAP  ")',
    "NO KEYS  ·  POSITION THE CURSOR",
    "keySequence.setText(guideShortcutKeycaps(",
    '"C-Space"',
    '"C-w"',
    '"C-y"',
    "new SoulKeysGuideMotionDemoView(host, shortcut, command, preview,",
    "this.keyStrokes = host.guideShortcutSteps(this.shortcut)",
    "private void drawGuideKeySequence(",
    "drawGuideKeySequence(canvas",
    'action = "TAP " + labels.get(activeToken);',
    "boolean isLatched = modifiers.get(i)",
    'if ("Backspace".equalsIgnoreCase(raw)) return "BKSP";',
    'if ("Space".equalsIgnoreCase(raw)) return "SPACE";',
    'canvas.drawText("→", x + separatorWidth * 0.5f,',
    "KEYS RELEASED",
    "progress < 0.64f",
    "ValueAnimator.ofFloat(0.0f, 1.0f)",
    "drawEditorState(canvas, example.before",
    "drawEditorState(canvas, example.after",
    "ANIMATED EDITOR PREVIEW",
    "Play demo  ▶",
    "KEY PRESSES  /  LIVE EDITOR PREVIEW",
    'if ("READLINE".equals(editorMode))',
    'canvas.drawText(">_", (badgeLeft + badgeRight) * 0.5f',
    "drawGuideModeLine(canvas, height - host.dp(42), height - host.dp(14)",
    "animator.setRepeatCount(0)",
    "android.animation.AnimatorListenerAdapter",
    "if (animator == animation)",
    "animator.setDuration(Math.max(1L, 2200L * 100L / speed))",
    "autoPlayStarted",
    "canvas.drawText(step, (left + right) * 0.5f",
    "SoulKeysGuidePreview.activeStepNumber(totalTokens, progress)",

    "float right = width - host.dp(14)",
    "float x = right - contentWidth * scale",
    "drawGuideKeySequence(canvas, host.dp(67), host.dp(58), host.dp(76)",
    "drawEditorState(canvas, example.before, host.dp(88)",
    "getGlobalVisibleRect(visible)",
    "host.dp(190)",
):
    if marker not in settings_source:
        sys.exit(f"Interactive guide keypress teaching support is missing: {marker}")

guide_demo_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysGuideMotionDemoView.java"
guide_demo_source = guide_demo_path.read_text(encoding="utf-8")
if "ValueAnimator.INFINITE" in guide_demo_source:
    sys.exit("Guide demos must play once and return to the beginning, not loop forever.")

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
    "styleSettingsButton(settingsBackButton, false, 14)",
):
    if marker not in settings_source:
        sys.exit(f"Settings buttons are missing visible palette styling: {marker}")

if "setContentView(settingsRoot)" not in settings_source:
    sys.exit("Settings must install its Activity root exactly once and reuse it.")
if "previewIntegerOverrides.put(key, selected)" not in settings_source:
    sys.exit("Preview sliders must use transient values while dragging.")
if "setSettingsToolbarVisible(!PAGE_HOME.equals(page))" not in settings_source:
    sys.exit("Settings toolbar visibility must use the animated fixed toolbar.")
if "settingsRoot.setLayoutTransition(createSettingsLayoutTransition())" in settings_source:
    sys.exit("Settings layout transitions must not run across the whole Activity root.")
for marker in (
    "settingsPageContainer = new FrameLayout(this)",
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

keyboard_defaults_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
keyboard_defaults = keyboard_defaults_path.read_text(encoding="utf-8")
for marker in (
    "MODE_LINE_SPACEBAR_MIGRATION_KEY",
    '.remove("soulkeys_mode_line_layout")',
    'profile.remove("soulkeys_mode_line_layout")',
    "public static void migrateDefaults(SharedPreferences preferences)",
):
    if marker not in keyboard_defaults:
        sys.exit(f"Keyboard settings are missing the seventh-row default/migration: {marker}")

preferences_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreferences.java"
preferences_source = preferences_path.read_text(encoding="utf-8")
if "SoulKeysKeyboardSettings.migrateDefaults(preferences);" not in preferences_source:
    sys.exit("Existing installations are not migrated to the seventh-row mode-line default.")

modes_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java"
modes_source = modes_path.read_text(encoding="utf-8")
if "public static EditorEngine defaultEngine()" not in modes_source or "return READLINE;" not in modes_source:
    sys.exit("Readline must be the default editing engine.")
if "SoulKeysModes.EditorEngine.defaultEngine()" not in preferences_source:
    sys.exit("Missing editor-mode preferences must fall back to the Readline default.")
if "SoulKeysModes.EditorEngine.normalizeForApplication(engine)" not in preferences_source:
    sys.exit("Editor preferences must reject deferred engine selections.")
if ('if ("emacs".equalsIgnoreCase(value) || "vim".equalsIgnoreCase(value))' not in modes_source
        or "return READLINE;" not in modes_source):
    sys.exit("Legacy Emacs/Vim values must migrate to Readline.")

sound_manager_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
sound_manager_source = sound_manager_path.read_text(encoding="utf-8")
for marker in (
    'private String selectedSound = "akko-lavenders";',
    'preferences.getString("soulkeys_sound_pack", "akko-lavenders")',
    'return "akko-lavenders";',
):
    if marker not in sound_manager_source:
        sys.exit(f"Akko Lavenders is not the runtime sound fallback: {marker}")

profile_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfile.java"
profile_source = profile_path.read_text(encoding="utf-8")
for marker in (
    'choose(soundPack, "akko-lavenders"',
    '"akko-lavenders", 65, false, false, true',
):
    if marker not in profile_source:
        sys.exit(f"Default profiles are missing the Akko Lavenders sound pack: {marker}")

profile_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
profile_store_source = profile_store_path.read_text(encoding="utf-8")
if 'preferences.getString("soulkeys_sound_pack", "akko-lavenders")' not in profile_store_source:
    sys.exit("New profile captures do not use Akko Lavenders when no pack is saved.")

motion_sound_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsMotionSoundPages.java"
motion_sound_source = motion_sound_path.read_text(encoding="utf-8")
for marker in (
    'String soundFilter = "Mechanical";',
    'prefs.getString("soulkeys_sound_pack", "akko-lavenders")',
):
    if marker not in settings_source:
        sys.exit("Settings Activity is missing the sound-pack default: " + marker)
if '"Akko Lavenders is selected when no sound pack has been saved.' not in motion_sound_source:
    sys.exit("Sound settings are missing the Akko Lavenders default description.")

for marker in (
    "SoulKeysSettingsActivity.isModeLinePage(page)",
    "new SoulKeysSettingsModeLinePages(host).build(root, page)",
):
    if marker not in keyboard_pages_source:
        sys.exit("Keyboard Settings is missing mode-line subpage routing: " + marker)


mode_line_config_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java"
mode_line_config_source = mode_line_config_path.read_text(encoding="utf-8")
for marker in ("ORDER_KEY", "VISIBILITY_KEY", "DENSITY_KEY", "withVisibility", "move(",
               "withDensity", "withAlignment", "orderStorage", "visibilityStorage"):
    if marker not in mode_line_config_source:
        sys.exit("Mode-line configuration model is missing: " + marker)

profile_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
profile_store_source = profile_store_path.read_text(encoding="utf-8")
for marker in ("captureModeLineProfile", "copyModeLineProfile",
               "applyModeLineProfile", "deleteModeLineProfile",
               'value.put("actions", SoulKeysModeLineActions.normalizeStorage',
               'value.optString("actions", "")'):
    if marker not in profile_store_source:
        sys.exit("Mode-line profile persistence is missing: " + marker)

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
for marker in ("SoulKeysModeLineConfig.ORDER_KEY",
               "SoulKeysModeLineConfig.VISIBILITY_KEY",
               "SoulKeysModeLineConfig.PROFILE_MAP_KEY",
               "SoulKeysModeLineConfig.DENSITY_KEY",
               "SoulKeysModeLineActions.STORAGE_KEY"):
    if marker not in backup_source:
        sys.exit("Mode-line backup/restore is missing: " + marker)
