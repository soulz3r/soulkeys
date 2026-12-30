"""Settings guide and curriculum prepared-source checks."""

from .common import *


java_dir = base / "build/work/java/org/pocketworkstation/pckeyboard"
settings_source = "\n".join(
    path.read_text(encoding="utf-8")
    for path in sorted(java_dir.glob("SoulKeys*.java"))
)

practice_report_template = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "20_report_soul_keys_guide_practice_command.javafrag"
).read_text(encoding="utf-8")
practice_dispatch_template = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "22_handle_soul_keys_editor_command.javafrag"
).read_text(encoding="utf-8")
for marker in ("GUIDE_PRACTICE_COMMAND", "editorInfo.privateImeOptions"):
    if marker not in practice_report_template:
        sys.exit(f"Guide practice reporting template is missing: {marker}")
for marker in (
    "reportSoulKeysGuidePracticeCommand(ic, command);",
    'ic, "prefix:" + dispatch.pendingPrefix',
    'reportSoulKeysGuidePracticeCommand(ic, "keyboard-quit");',
):
    if marker not in practice_dispatch_template:
        sys.exit(f"Guide practice dispatch template is missing: {marker}")
for marker in (
    "final class SoulKeysGuidePracticeEditText extends EditText",
    "if (trace != null && !suppressSelectionTracking && !inputConnectionOperation)",
    'outAttrs.privateImeOptions = "com.soulz3r.soulkeys.GUIDE_PRACTICE"',
    'trace.recordCommand(data.getString("command"))',
    "firstPracticeTouch = true;",
    "firstPracticeTouch = false;",
    "String preferredGuideShortcut(",
    "LinkedHashMap<String, String[]> unique",
):
    if marker not in settings_source:
        sys.exit(f"Guide practice UI is missing: {marker}")

curriculum_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideCurriculum.java"
)
curriculum_source = curriculum_path.read_text(encoding="utf-8")
for marker in (
    "public final List<String> keySequence;",
    "public final SoulKeysGuidePreview.Example demo;",
    "public final SoulKeysGuidePractice.Scenario practice;",
    "SoulKeysGuidePreview.forCommand(command)",
    "SoulKeysGuidePractice.forCommand(",
    "prerequisitesFor(lesson.command)",
):
    if marker not in curriculum_source:
        sys.exit(f"Shared curriculum does not own required lesson data: {marker}")

preview_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePreview.java"
)
preview_source = preview_path.read_text(encoding="utf-8")
for marker in (
    "public static Example unavailable(String mode)",
    "public static boolean isComplete()",
):
    if marker not in preview_source:
        sys.exit(f"Guide demo registry is missing: {marker}")

for marker in (
    "catalog.curriculum(emacs)",
    "progressUi.addGuideProgress(root, emacs, guide)",
    "progressUi.isLessonCompleted(emacs, command)",
    "catalog.lesson(emacs, category, commandName)",
    "SoulKeysGuideLessonUi.addMetadata",
    "SoulKeysGuideLessonUi.addConfigurationActions",
    "commandReference.add(",
    "description, example, emacs, lesson);",
    "SoulKeysGuideCurriculum.Lesson lesson)",
    "promptForCommand(command, shortcut)",
    "restoreCommand(command)",
    "Remove all custom shortcuts",
    "Mark as reviewed",
    "lesson.whenToUse",
    "lesson.commonMistake",
    "lesson.hostLimitations",
    "lesson.activeShortcutSummary()",
    "SoulKeysGuideProgress.reset",
    "removePrefix(PREFIX +",
):
    if marker not in settings_source:
        sys.exit(f"Shared tutorial curriculum integration is missing: {marker}")

practice_persistence_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/"
    "SoulKeysGuidePracticePersistence.java"
)
practice_persistence_source = practice_persistence_path.read_text(encoding="utf-8")
for marker in (
    "soulkeys_guide_practice_v1_",
    "input.restorePracticeState",
    "trace.snapshot()",
    "selection_start",
    "selection_end",
):
    if marker not in practice_persistence_source:
        sys.exit(f"Saved guide practice state is missing: {marker}")

modifier_template = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "15_sync_soul_keys_modifiers.javafrag"
).read_text(encoding="utf-8")
for marker in (
    "isControlLocked()",
    "isMetaLocked()",
    "key.on = activeIndicator",
    "boolean activeIndicator = control || controlLocked",
    "boolean activeIndicator = meta || metaLocked",
    "view.invalidateKey(key)",
):
    if marker not in modifier_template:
        sys.exit(f"Locked Ctrl/Alt visual state is not synchronized: {marker}")

if "mSoulKeysInputController.isMetaLocked()" not in ime_source or (
        "boolean activeIndicator = meta || metaLocked" not in ime_source
        or "key.on = activeIndicator" not in ime_source
        or "view.invalidateKey(key)" not in ime_source):
    sys.exit("Prepared LatinIME must render the persistent Alt lock indicator.")
