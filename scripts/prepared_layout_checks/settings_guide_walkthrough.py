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

cache_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsPageCache.java"
cache_source = cache_path.read_text(encoding="utf-8")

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
