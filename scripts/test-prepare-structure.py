#!/usr/bin/env python3
"""Guard the modular source-preparation architecture against regressions."""

from __future__ import annotations

import ast
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = ROOT / "scripts/prepare_source"
ENTRY_POINT = ROOT / "scripts/prepare-source.py"
TEMPLATE_DIR = PACKAGE / "templates/editor_mode"


def fail(message: str) -> None:
    sys.exit(f"Preparation structure check failed: {message}")


def line_count(path: Path) -> int:
    return len(path.read_text(encoding="utf-8").splitlines())


CHECK_PACKAGE = ROOT / "scripts/prepared_layout_checks"
if not PACKAGE.is_dir() or not ENTRY_POINT.is_file() or not CHECK_PACKAGE.is_dir():
    fail("the source-preparation or prepared-layout check package is missing")
python_sources = [
    ENTRY_POINT,
    *sorted(PACKAGE.rglob("*.py")),
    *sorted(CHECK_PACKAGE.rglob("*.py")),
]
for path in python_sources:
    try:
        ast.parse(path.read_text(encoding="utf-8"), filename=str(path))
    except SyntaxError as error:
        fail(f"{path.relative_to(ROOT)} has invalid Python syntax: {error}")

module_limits = {
    "entry point": (ENTRY_POINT, 130),
    "keyboard_defaults.py": (PACKAGE / "keyboard_defaults.py", 100),
    "keyboard_switcher.py": (PACKAGE / "keyboard_switcher.py", 300),
    "ime_defaults.py": (PACKAGE / "ime_defaults.py", 300),
    "keyboard_preferences.py": (PACKAGE / "keyboard_preferences.py", 300),
    "compact_layout_defaults.py": (PACKAGE / "compact_layout_defaults.py", 300),
    "fn_layout_defaults.py": (PACKAGE / "fn_layout_defaults.py", 300),
    "keyboard_model_defaults.py": (PACKAGE / "keyboard_model_defaults.py", 300),
    "input_method_defaults.py": (PACKAGE / "input_method_defaults.py", 300),
}
for path in sorted(PACKAGE.rglob("*.py")):
    module_limits[path.relative_to(ROOT).as_posix()] = (path, 600)
for name, (path, limit) in module_limits.items():
    if line_count(path) > limit:
        fail(f"{name} is {line_count(path)} lines; the limit is {limit}")

required_modules = {
    "__init__.py",
    "common.py",
    "resources.py",
    "keyboard_layouts.py",
    "editor_modes.py",
    "keyboard_view.py",
    "appearance.py",
    "platform.py",
    "keyboard_defaults.py",
    "keyboard_switcher.py",
    "ime_defaults.py",
    "keyboard_preferences.py",
    "compact_layout_defaults.py",
    "fn_layout_defaults.py",
    "keyboard_model_defaults.py",
    "input_method_defaults.py",
    "standard_layouts.py",
    "editor_activity.py",
    "editor_mode_pipeline.py",
    "suggestion_engine.py",
    "suggestion_presentation.py",
    "repeatable_keys.py",
    "shift_behavior.py",
    "pointer_tracker.py",
    "keyboard_view_surface.py",
    "keyboard_base_view.py",
    "keyboard_base_setup.py",
    "keyboard_key_rendering.py",
    "keyboard_popup_preview.py",
    "ime_navigation_bar.py",
    "keyboard_appearance.py",
    "mode_line_renderer.py",
    "haptics.py",
    "notification_receiver.py",
    "platform_notifications.py",
    "java_validation.py",
}
available_modules = {path.name for path in PACKAGE.glob("*.py")}
missing_modules = sorted(required_modules - available_modules)
if missing_modules:
    fail("missing focused modules: " + ", ".join(missing_modules))

MOTION_TEMPLATE_DIR = ROOT / "scripts/soulkeys_motion_templates"
if not MOTION_TEMPLATE_DIR.is_dir():
    fail("the modular motion Java template directory is missing")
motion_fragments = sorted(MOTION_TEMPLATE_DIR.glob("*.javafrag"))
if len(motion_fragments) != 3:
    fail(f"expected 3 motion Java fragments, found {len(motion_fragments)}")
for path in motion_fragments:
    if line_count(path) > 350:
        fail(f"{path.name} is still oversized at {line_count(path)} lines")
if line_count(ROOT / "scripts/soulkeys_motion.py") > 320:
    fail("soulkeys_motion.py should remain a small motion-preparation orchestrator")

if not TEMPLATE_DIR.is_dir():
    fail("the ordered editor-mode Java template directory is missing")
fragments = sorted(TEMPLATE_DIR.glob("*.javafrag"))
if len(fragments) != 46:
    fail(f"expected 46 ordered Java fragments, found {len(fragments)}")
fragment_names = {path.name for path in fragments}
for number in range(1, 36):
    prefix = f"{number:02d}_"
    if not any(name.startswith(prefix) for name in fragment_names):
        fail(f"missing original editor-mode fragment group {prefix}")
for suffix in (
    "22a_editor_navigation.javafrag",
    "22b_editor_text_edits.javafrag",
    "22c_editor_word_operations.javafrag",
    "22d_editor_buffer_operations.javafrag",
    "22e_editor_region_operations.javafrag",
    "22f_safe_editor_dispatch.javafrag",
    "36_handle_soul_keys_vim_command.javafrag",
    "37_schedule_soul_keys_vim_prefix_expiry.javafrag",
    "38_handle_soul_keys_vim_text.javafrag",
    "39_dispatch_soul_keys_mode_line_action.javafrag",
):
    if suffix not in fragment_names:
        fail(f"missing extracted command-family template {suffix}")
for path in fragments:
    if line_count(path) > 350:
        fail(f"{path.name} is still oversized at {line_count(path)} lines")

# Resource preparation runs from scripts/prepare_source; project-owned inputs live at the repository root.
resource_source = (PACKAGE / "resources.py").read_text(encoding="utf-8")
if resource_source.count("Path(__file__).resolve().parents[2]") != 5:
    fail("resource preparation must resolve project-owned inputs from the repository root")
if "Path(__file__).resolve().parents[1] / \"app/src/main/res\"" in resource_source:
    fail("resource preparation resolves project-owned Android resources under scripts/")

# Text transformation helpers must operate only on the source passed by their coordinator.
base_setup_source = (PACKAGE / "keyboard_base_setup.py").read_text(encoding="utf-8")
try:
    base_setup_tree = ast.parse(base_setup_source)
except SyntaxError as error:
    fail(f"keyboard base setup has invalid syntax: {error}")
base_setup_function = next(
    (node for node in base_setup_tree.body
     if isinstance(node, ast.FunctionDef) and node.name == "prepare_base_view_setup"),
    None,
)
if base_setup_function is None or [arg.arg for arg in base_setup_function.args.args] != ["base_text"]:
    fail("keyboard base setup must accept the source text from its coordinator")
base_setup_names = {
    node.id for node in ast.walk(base_setup_function)
    if isinstance(node, ast.Name)
}
if "base_view" in base_setup_names:
    fail("keyboard base setup references an out-of-scope base_view path")

common_source = (PACKAGE / "common.py").read_text(encoding="utf-8")
pipeline_source = (PACKAGE / "editor_mode_pipeline.py").read_text(encoding="utf-8")
if "sorted(directory.glob(\"*.javafrag\"))" not in common_source:
    fail("Java template fragments are not loaded in deterministic order")
if 'load_template_fragments("editor_mode")' not in pipeline_source:
    fail("editor-mode preparation does not use the fragment loader")

required_command_helpers = {
    "handleSoulKeysEditorNavigationCommand",
    "handleSoulKeysEditorTextCommand",
    "handleSoulKeysEditorWordCommand",
    "handleSoulKeysEditorBufferCommand",
    "handleSoulKeysEditorRegionCommand",
}
template_source = "\n".join(path.read_text(encoding="utf-8") for path in fragments)
required_mode_line_actions = {
    "executeSoulKeysModeLineComponentAction",
    "switchSoulKeysEditorEngine",
    "openSoulKeysSettingsPage",
}
missing_actions = sorted(name for name in required_mode_line_actions if name not in template_source)
if missing_actions:
    fail("missing mode-line action helpers: " + ", ".join(missing_actions))

editor_pipeline_source = (
    PACKAGE / "editor_mode_pipeline.py"
).read_text(encoding="utf-8")
for marker in (
    "SoulKeysModes.modeLineComponentForKeyCode(primaryCode)",
    "executeSoulKeysModeLineComponentAction(modeLineComponent)",
):
    if marker not in editor_pipeline_source:
        fail("missing direct component-key input dispatch: " + marker)
if "getSoulKeysModeLineSuggestionIndex(x)" in editor_pipeline_source:
    fail("the active IME pipeline must not route custom mode-line suggestions")
missing_helpers = sorted(name for name in required_command_helpers if name not in template_source)
if missing_helpers:
    fail("missing editor command-family helpers: " + ", ".join(missing_helpers))

entry_source = ENTRY_POINT.read_text(encoding="utf-8")
ordered_calls = (
    "prepare_keyboard_defaults(",
    "prepare_standard_layouts(",
    "prepare_repeatable_character_keys(",
    "prepare_main_activity(",
    "prepare_editor_modes(",
    "prepare_shift_behavior(",
    "prepare_keyboard_view(",
    "prepare_motion(",
    "prepare_keyboard_appearance(",
    "prepare_mode_line_renderer(",
    "prepare_sound(",
    "prepare_haptics(",
    "prepare_ime_navigation_bar(",
    "prepare_notification_receiver(",
    "prepare_platform_notifications(",
    "validate_java_braces(",
)
positions = [entry_source.find(name) for name in ordered_calls]
if any(position < 0 for position in positions) or positions != sorted(positions):
    fail("the source-preparation orchestration order changed")

required_check_modules = {
    "__init__.py",
    "common.py",
    "layout_assets.py",
    "mode_line_assets.py",
    "mode_line_geometry.py",
    "mode_line_consistency.py",
    "sound_assets.py",
    "ime_command_dispatch.py",
    "runtime_foundation.py",
    "keyboard_rendering.py",
    "animation_rendering.py",
    "keyboard_height.py",
    "live_appearance_refresh.py",
    "readline_editor.py",
    "settings_pages.py",
    "suggestion_settings.py",
    "settings_command_runtime.py",
    "appearance_page_lifecycle.py",
    "key_customization.py",
    "keycap_geometry.py",
    "popup_geometry.py",
    "settings_guide_walkthrough.py",
    "settings_controls.py",
    "settings_defaults.py",
    "settings_guides.py",
    "practice_input.py",
    "editor_connection_safety.py",
}
available_check_modules = {path.name for path in CHECK_PACKAGE.glob("*.py")}
missing_checks = sorted(required_check_modules - available_check_modules)
if missing_checks:
    fail("missing prepared-layout suites: " + ", ".join(missing_checks))
for path in sorted(CHECK_PACKAGE.glob("*.py")):
    if line_count(path) > 500:
        fail(f"{path.name} is still oversized at {line_count(path)} lines")
runner = ROOT / "scripts/test-prepared-layout.py"
if line_count(runner) > 80:
    fail("prepared-layout test entry point should remain a small orchestrator")

JAVA_SOURCE = ROOT / "app/src/main/java/org/pocketworkstation/pckeyboard"
JAVA_LIMITS = {
    "SoulKeysSettingsActivity.java": 1000,
    "SoulKeysKeyboardHeight.java": 60,
    "SoulKeysSettingsModeLineReset.java": 100,
    "SoulKeysSettingsAppearanceLayoutAudit.java": 160,
    "SoulKeysSettingsDirectPageHost.java": 100,
    "SoulKeysSettingsLayout.java": 150,
    "SoulKeysSettingsUiComponents.java": 420,
    "SoulKeysSettingsControls.java": 420,
    "SoulKeysSettingsNavigation.java": 420,
    "SoulKeysSettingsAppearancePages.java": 560,
    "SoulKeysSettingsMotionSoundPages.java": 520,
    "SoulKeysSettingsFeedbackPages.java": 520,
    "SoulKeysSettingsHomePages.java": 520,
    "SoulKeysSettingsKeyboardProfilePages.java": 520,
    "SoulKeysSettingsProductivityPages.java": 520,
    "SoulKeysSettingsSystemPages.java": 520,
    "SoulKeysGuidePages.java": 500,
    "SoulKeysGuidePageExamples.java": 420,
    "SoulKeysMotionDemoView.java": 250,
    "SoulKeysMotionDemoRenderer.java": 100,
    "SoulKeysGuideMotionDemoView.java": 100,
    "SoulKeysGuideMotionDemoRenderer.java": 400,
    "SoulKeysMotionDrawingBase.java": 180,
    "SoulKeysMotionTransitionRenderer.java": 150,
    "SoulKeysMotionInteractionRenderer.java": 220,
    "SoulKeysKeyPressPreviewRenderer.java": 240,
    "SoulKeysPopupGeometry.java": 150,
    "SoulKeysPopupTiming.java": 80,
    "SoulKeysKeycapGeometry.java": 120,
    "SoulKeysKeyboardPreviewModel.java": 250,
    "SoulKeysThemePreviewView.java": 350,
    "SoulKeysThemePreviewModeLineRenderer.java": 90,
    "SoulKeysSettingsKeyStylePages.java": 540,
    "SoulKeysGuideCatalog.java": 300,
    "SoulKeysGuideCommandReference.java": 350,
    "SoulKeysGuideCurriculum.java": 330,
    "SoulKeysGuideProgress.java": 120,
    "SoulKeysGuideProgressUi.java": 140,
    "SoulKeysGuideLessonUi.java": 120,
    "SoulKeysGuidePracticePersistence.java": 100,
    "SoulKeysSettingsKeybindingActions.java": 140,
    "SoulKeysGuidePractice.java": 450,
    "SoulKeysGuideScenarioCatalog.java": 350,
    "SoulKeysReadline.java": 300,
    "SoulKeysEmacsCommandExecutor.java": 180,
    "SoulKeysEmacsCommandDispatch.java": 450,
    "SoulKeysEmacsTextOperations.java": 220,
}
for filename, limit in JAVA_LIMITS.items():
    path = JAVA_SOURCE / filename
    if not path.is_file():
        fail(f"missing extracted Java module: {filename}")
    if line_count(path) > limit:
        fail(f"{filename} is {line_count(path)} lines; the limit is {limit}")

editor_mode_pipeline_source = (
    PACKAGE / "editor_mode_pipeline.py").read_text(encoding="utf-8")
editor_input_session_source = (
    PACKAGE / "editor_input_session.py").read_text(encoding="utf-8")
if "public void onStartInput(EditorInfo attribute, boolean restarting)" not in editor_input_session_source:
    fail("Vim mode must initialize from the Android editor-session callback")
if "boolean sameEditorSession = restarting" not in editor_input_session_source:
    fail("Vim restart handling must distinguish the same editor session")
finish_view_block = editor_mode_pipeline_source.split(
    'finish_view_new = """', 1)[1].split('"""', 1)[0]
if "finishSoulKeysVimSession()" in finish_view_block or (
        "mSoulKeysVimCommandExecutor.reset()" in finish_view_block):
    fail("hiding the keyboard view must preserve the active Vim editor session")
finish_input_block = editor_mode_pipeline_source.split(
    'finish_input_new = """', 1)[1].split('"""', 1)[0]
if finish_input_block.find("finishSoulKeysVimSession()") > finish_input_block.find(
        "super.onFinishInput()"):
    fail("Vim edit transactions must finalize before the Android input connection closes")

vim_command_source = (
    TEMPLATE_DIR / "36_handle_soul_keys_vim_command.javafrag").read_text(
        encoding="utf-8")
escape_case = vim_command_source.find("case LatinKeyboardView.KEYCODE_ESCAPE:")
if escape_case < 0 or 'key = "Esc";' not in vim_command_source[escape_case:escape_case + 250]:
    fail("Vim command dispatch must consume the on-screen Escape key before LatinIME fallback")
for command_contract in (
        "final InputConnection connection = getCurrentInputConnection();",
        "final EditorInfo info = getCurrentInputEditorInfo();",
        "if (connection == null || info == null) return false;"):
    if command_contract not in vim_command_source:
        fail("Vim command dispatch is missing stable input-context guard: " + command_contract)

vim_text_source = (
    TEMPLATE_DIR / "38_handle_soul_keys_vim_text.javafrag").read_text(
        encoding="utf-8")
if vim_text_source.count("if (connection == null || info == null) return false;") != 2:
    fail("Vim text dispatch must guard both text and token callbacks before resetting state")

vim_engine_source = (
    JAVA_SOURCE / "SoulKeysVimEngine.java").read_text(encoding="utf-8")
if "return result(Status.CANCELLED, null);" not in vim_engine_source:
    fail("Vim Escape must be consumed even when Normal mode has no pending command")
if "public synchronized long pendingGeneration()" not in vim_engine_source:
    fail("Vim parser must expose a generation token for pending-prefix timers")
vim_expiry_source = (
    TEMPLATE_DIR / "37_schedule_soul_keys_vim_prefix_expiry.javafrag").read_text(
        encoding="utf-8")
for expiry_contract in (
        "final String pendingSequence, final long pendingGeneration",
        "pendingGeneration != engine.pendingGeneration()"):
    if expiry_contract not in vim_expiry_source:
        fail("Vim timeout callback is missing stale-generation protection: " + expiry_contract)

vim_android_adapter_source = (
    JAVA_SOURCE / "SoulKeysVimAndroidEditor.java").read_text(encoding="utf-8")
for adapter_contract in (
        "public boolean isTerminalOwned()",
        "return terminalOwned;",
        "SoulKeysVimEditor.isValid(current)",
        "private static final Map<InputConnection, Session> SESSIONS",
        "private static synchronized Session sessionFor(InputConnection connection)",
        "session.revision.incrementAndGet()"):
    if adapter_contract not in vim_android_adapter_source:
        fail("Vim Android editor adapter is missing contract: " + adapter_contract)
if "if (!isValid(current)" in vim_android_adapter_source:
    fail("Vim Android editor must qualify snapshot validation through its interface")

motion_catalog_source = (JAVA_SOURCE / "SoulKeysInteractionMotion.java").read_text(
    encoding="utf-8")
for helper in (
        "public static long pressDurationMillis(String style, boolean pressing)",
        "public static long popupEntryDurationMillis(String style)",
        "public static long popupExitDurationMillis(String style)"):
    if helper not in motion_catalog_source:
        fail("shared motion catalog is missing duration helper: " + helper)

duration_contracts = {
    "SoulKeysMotionDemoView.java": (
        "pressDurationMillis(", "popupEntryDurationMillis(", "popupExitDurationMillis("),
    "SoulKeysMotionInteractionRenderer.java": (
        "popupEntryDurationMillis(", "popupExitDurationMillis("),
    "SoulKeysKeyPressPreviewRenderer.java": ("pressDurationMillis(",),
}
for filename, helpers in duration_contracts.items():
    renderer_source = (JAVA_SOURCE / filename).read_text(encoding="utf-8")
    for helper in helpers:
        if "SoulKeysInteractionMotion." + helper not in renderer_source:
            fail(filename + " must use shared duration helper: " + helper)

interaction_renderer_source = (
    JAVA_SOURCE / "SoulKeysMotionInteractionRenderer.java").read_text(encoding="utf-8")
if "keyPressPreview.draw(" not in interaction_renderer_source:
    fail("motion interaction renderer must delegate keypress previews to the shared key renderer")

settings_activity_source = (JAVA_SOURCE / "SoulKeysSettingsActivity.java").read_text(
    encoding="utf-8")
for call in (
        "guidePages.buildGuideChapter(root, false,",
        "guidePages.buildGuideLesson(root, false,"):
    if call not in settings_activity_source:
        fail("settings navigation must delegate the active Readline guide: " + call)
if ("guidePages.buildGuideChapter(root, true," in settings_activity_source
        or "guidePages.buildGuideLesson(root, true," in settings_activity_source):
    fail("Settings navigation must not expose deferred Emacs guide builders")
if "            buildGuideChapter(root," in settings_activity_source or (
        "            buildGuideLesson(root," in settings_activity_source):
    fail("settings activity calls guide page builders outside their owner")

appearance_pages_source = (JAVA_SOURCE / "SoulKeysSettingsAppearancePages.java").read_text(
    encoding="utf-8")
feedback_pages_source = (JAVA_SOURCE / "SoulKeysSettingsFeedbackPages.java").read_text(
    encoding="utf-8")
if "host.IllegalArgumentException" in appearance_pages_source or (
        "host.IllegalArgumentException" in feedback_pages_source):
    fail("settings page exception types must not be qualified through host")

productivity_pages_source = (JAVA_SOURCE / "SoulKeysSettingsProductivityPages.java").read_text(
    encoding="utf-8")
if "getSystemService(android.content.Context.CLIPBOARD_SERVICE)" not in productivity_pages_source or (
        "getSystemService(CLIPBOARD_SERVICE)" in productivity_pages_source):
    fail("productivity pages must qualify the Android clipboard service constant")

guide_examples_source = (JAVA_SOURCE / "SoulKeysGuidePageExamples.java").read_text(
    encoding="utf-8")
if "host.guideShortcutSteps(shortcut)" not in guide_examples_source or (
        "ArrayList<String[]> steps = guideShortcutSteps(shortcut);" in guide_examples_source):
    fail("guide examples must resolve shortcut steps through the settings host")

FOUNDATION_TEST = ROOT / "scripts/test-foundation.sh"
foundation_source = FOUNDATION_TEST.read_text(encoding="utf-8")
required_foundation_sources = {
    "SoulKeysKeyboardHeight.java",
    "SoulKeysKeyboardHeightTest.java",
    "SoulKeysReadlineNavigation.java",
    "SoulKeysReadlineEditing.java",
    "SoulKeysReadlineSearch.java",
    "SoulKeysEmacsIncrementalSearch.java",
    "SoulKeysEmacsKillRing.java",
    "SoulKeysEmacsLineNavigation.java",
    "SoulKeysGuideScenarioCatalog.java",
    "SoulKeysTestSupport.java",
    "SoulKeysPopupGeometryTest.java",
    "SoulKeysKeycapGeometryTest.java",
    "SoulKeysGuidePracticeTest.java",
    "SoulKeysConfigurationTest.java",
    "SoulKeysEditorOperationsTest.java",
    "SoulKeysEmacsEngineFoundationTest.java",
    "SoulKeysInputControllerTest.java",
    "SoulKeysModeAndReadlineTest.java",
    "SoulKeysKeymapTest.java",
    "SoulKeysProfileThemeSoundTest.java",
    "SoulKeysEmacsTextOperations.java",
    "SoulKeysEmacsCommandDispatch.java",
    "SoulKeysEmacsCommandExecutorTestSupport.java",
    "SoulKeysEmacsNavigationTest.java",
    "SoulKeysEmacsRegionTest.java",
    "SoulKeysEmacsEditingTest.java",
    "SoulKeysEmacsSearchTest.java",
}
missing_test_sources = sorted(name for name in required_foundation_sources
                              if name not in foundation_source)
if missing_test_sources:
    fail("foundation compiler is missing extracted sources: "
         + ", ".join(missing_test_sources))

readline_source = (JAVA_SOURCE / "SoulKeysReadline.java").read_text(encoding="utf-8")
if "Edit(int deleteBefore, int deleteAfter, String replacement, String deletedText)" not in readline_source:
    fail("Readline edit constructor must be package-visible to editing helpers")

readline_search_source = (JAVA_SOURCE / "SoulKeysReadlineSearch.java").read_text(
    encoding="utf-8")
if "static int matchEndIgnoreCase(String text, int start, String query)" not in (
        readline_search_source):
    fail("Readline search match helper must be package-visible to the facade")

guide_practice_source = (JAVA_SOURCE / "SoulKeysGuidePractice.java").read_text(
    encoding="utf-8")
if "static EditorState parse(String marked)" not in guide_practice_source:
    fail("guide scenario parser must be shared with the scenario catalog")
scenario_catalog_source = (JAVA_SOURCE / "SoulKeysGuideScenarioCatalog.java").read_text(
    encoding="utf-8")
if "SoulKeysGuidePractice.parse(before)" not in scenario_catalog_source or (
        "SoulKeysGuidePractice.parse(after)" not in scenario_catalog_source):
    fail("guide scenario catalog must call the shared EditorState parser")
if "EditorState initial = parse(before)" in scenario_catalog_source or (
        "EditorState expected = parse(after)" in scenario_catalog_source):
    fail("guide scenario catalog contains an unresolved local parser call")

search_source = (JAVA_SOURCE / "SoulKeysEmacsIncrementalSearch.java").read_text(encoding="utf-8")
for state_field in (
        "private boolean searchActive;",
        "private boolean searchBackward;",
        'private String searchQuery = "";',
        "private int searchOriginStart = -1;",
        "private int searchOriginEnd = -1;",
        "private int searchMatchStart = -1;"):
    if state_field not in search_source:
        fail("incremental search is missing owned state: " + state_field)

line_navigation_source = (JAVA_SOURCE / "SoulKeysEmacsLineNavigation.java").read_text(
    encoding="utf-8")
for signature in (
        "static int lineNavigationTarget(",
        "static int lineNumberStart(",
        "static int lineStart(",
        "static int lineContentEnd(",
        "static int lineTerminatorLength(",
        "static int lineEndAfterTerminator(",
        "static int previousLineContentEnd(",
        "static boolean isHorizontalSpace("):
    if signature not in line_navigation_source:
        fail("line-navigation helper must be static: " + signature)

test_root = ROOT / "tests/java/org/pocketworkstation/pckeyboard"
test_support = (test_root / "SoulKeysEmacsCommandExecutorTestSupport.java").read_text(
    encoding="utf-8")
for fixture_field in (
        "String text;",
        "int selectionStart;",
        "int selectionEnd;",
        "boolean safe = true;",
        "boolean allowSelection = true;",
        "boolean allowReplace = true;",
        "boolean undoSupported;",
        "boolean redoSupported;",
        "final Deque<String> undo",
        "final Deque<String> redo"):
    if "private " + fixture_field in test_support:
        fail("Emacs fake-editor fixture field must be visible to test suites: "
             + fixture_field)
    if fixture_field not in test_support:
        fail("Emacs fake-editor fixture is missing field: " + fixture_field)

keymap_test = (test_root / "SoulKeysKeymapTest.java").read_text(encoding="utf-8")
if "import java.util.Map;" not in keymap_test:
    fail("SoulKeysKeymapTest must import java.util.Map")

profile_test = (test_root / "SoulKeysProfileThemeSoundTest.java").read_text(
    encoding="utf-8")
for misplaced_test in (
        "testGuidePracticeValidation();",
        "testEditorModeDefaults();",
        "testKeyboardLayoutSeparation();",
        "testCharacterPanelCatalog();",
        "testEditorOperations();",
        "testEmacsEngine();",
        "testSoulKeysInputState();",
        "testNormalizedInputController();"):
    if misplaced_test in profile_test:
        fail("profile/theme suite still calls a test owned by another suite: "
             + misplaced_test)

prepared_runner_source = runner.read_text(encoding="utf-8")
if '"appearance_page_lifecycle"' not in prepared_runner_source:
    fail("Appearance page lifecycle checks are not imported by the prepared-layout runner")
if "from importlib import import_module" not in prepared_runner_source:
    fail("prepared-layout suites must be imported as isolated Python modules")
if "import_module(f\".{module}\", package=\"prepared_layout_checks\")" not in prepared_runner_source:
    fail("prepared-layout runner does not execute each suite through its package")
if "exec(" in prepared_runner_source or "namespace" in prepared_runner_source:
    fail("prepared-layout runner must not share mutable execution globals")

check_common_source = (CHECK_PACKAGE / "common.py").read_text(encoding="utf-8")
for shared_input in (
        'prepare_source = read_prepared_source(',
        'view_source = read_prepared_source(',
        'ime_source = read_prepared_source(',
        'renderer_source = view_source',
        'manifest_source = read_prepared_source(',
        'application = manifest.find("application")'):
    if shared_input not in check_common_source:
        fail("prepared-layout common context is missing explicit input: " + shared_input)

readline_check_source = (CHECK_PACKAGE / "readline_editor.py").read_text(
    encoding="utf-8")
for implementation_owner in (
        'editing_source = editing_path.read_text(encoding="utf-8")',
        "method = editing_source.find(method_marker)"):
    if implementation_owner not in readline_check_source:
        fail("Readline word-edit checks must inspect the implementation owner: "
             + implementation_owner)

if "keyboard_profile_source = keyboard_profile_path.read_text(encoding=\"utf-8\")" not in readline_check_source:
    fail("Readline integration checks must inspect the owning Settings keyboard/profile module.")


for module_name in (
        "layout_assets.py",
        "mode_line_assets.py",
        "ime_command_dispatch.py",
        "runtime_foundation.py",
        "keyboard_rendering.py",
        "animation_rendering.py",
        "readline_editor.py",
        "settings_pages.py",
        "suggestion_settings.py",
        "appearance_page_lifecycle.py",
        "settings_guides.py",
        "practice_input.py"):
    module_source = (CHECK_PACKAGE / module_name).read_text(encoding="utf-8")
    if "from .common import *" not in module_source:
        fail("prepared-layout suite must import its explicit common context: " + module_name)

dispatch_check_source = (CHECK_PACKAGE / "ime_command_dispatch.py").read_text(
    encoding="utf-8")
if r"mKeyboardSwitcher.onKey(primaryCode);\\n" in dispatch_check_source:
    fail("touch modifier regression check must match a real newline, not a literal backslash-n")

settings_check_source = (CHECK_PACKAGE / "settings_guides.py").read_text(
    encoding="utf-8")
if "practice_report_template =" not in settings_check_source or (
        "practice_dispatch_template =" not in settings_check_source):
    fail("guide-practice source checks must inspect their owning Java templates")
if "if marker not in prepare_source:" in settings_check_source:
    fail("guide-practice checks must not search the top-level preparation orchestrator")

practice_check_source = (CHECK_PACKAGE / "practice_input.py").read_text(
    encoding="utf-8")
if ('"SoulKeysModes.modeLineComponentForKeyCode(primaryCode)" not in ime_source'
        not in practice_check_source
        or '"SoulKeysModes.keyCodeForModeLineComponent(" not in ime_source'
        not in practice_check_source):
    fail("prepared IME checks must verify the dedicated component-key dispatcher")
for marker in (
        'keyboard_settings_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"',
        'private static final String MODE_LINE_SPACEBAR_MIGRATION_KEY',
        '.remove("soulkeys_mode_line_layout")',
        'profile.remove("soulkeys_mode_line_layout")',
        'public static void migrateDefaults(SharedPreferences preferences)'):
    if marker not in practice_check_source:
        fail("seventh-row layout and obsolete Spacebar preference migration must be checked: "
             + marker)

foundation_runner = (ROOT / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java").read_text(
    encoding="utf-8")
mode_line_test = (ROOT / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java").read_text(
    encoding="utf-8")
if "SoulKeysModeLineTest.run();" not in foundation_runner or "testImmutableSnapshots();" not in mode_line_test:
    fail("the immutable mode-line component regression suite must be part of host-JVM acceptance")
if "ime_source.count(" in practice_check_source:
    fail("prepared IME behavior must not be defined by literal occurrence counts")

runtime_check_source = (CHECK_PACKAGE / "runtime_foundation.py").read_text(
    encoding="utf-8")
for page_module in (
        "SoulKeysSettingsAppearancePages.java",
        "SoulKeysSettingsMotionSoundPages.java",
        "SoulKeysSettingsFeedbackPages.java",
        "SoulKeysSettingsHomePages.java",
        "SoulKeysSettingsKeyboardProfilePages.java",
        "SoulKeysSettingsProductivityPages.java",
        "SoulKeysSettingsSystemPages.java",
        "SoulKeysSettingsUiComponents.java",
        "SoulKeysSettingsControls.java",
        "SoulKeysSettingsNavigation.java"):
    if page_module not in runtime_check_source:
        fail("Settings customization checks must inspect the owning page module: "
             + page_module)
if 'activity += "\\n" + page_path.read_text(encoding="utf-8")' not in runtime_check_source:
    fail("Settings customization source aggregation must preserve real line boundaries")
if "void renderPage(String requestedPage)" not in runtime_check_source or (
        "renderPage(currentPage)" in runtime_check_source):
    fail("Settings navigation checks must match the current renderPage API")

sound_settings_source = (JAVA_SOURCE / "SoulKeysSettingsMotionSoundPages.java").read_text(
    encoding="utf-8")
for event_setting in (
        "soulkeys_sound_characters",
        "soulkeys_sound_space",
        "soulkeys_sound_delete",
        "soulkeys_sound_enter",
        "soulkeys_sound_modifiers",
        "soulkeys_sound_function"):
    if event_setting not in sound_settings_source:
        fail("Sound event preference is not exposed in Settings: " + event_setting)

smoke_source = (ROOT / "scripts/smoke-settings-emulator.sh").read_text(encoding="utf-8")
if 'APK="$ROOT/build/$(bash "$ROOT/scripts/version.sh" --apk)"' not in smoke_source:
    fail("emulator smoke test must use the APK name derived from VERSION")
if "soulkeys-0.0.5.apk" in smoke_source:
    fail("emulator smoke test still points at an obsolete APK")
if "assert_edit_text_value()" not in smoke_source or (
        'assert_edit_text_value "keyboard"' not in smoke_source):
    fail("emulator smoke test must verify Settings search state survives cached navigation")

print("[OK] Modular source-preparation structure is consistent.")
