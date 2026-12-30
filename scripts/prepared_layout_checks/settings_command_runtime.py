"""Built-in editor command/runtime integration checks."""
from .common import *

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

settings_source = (
    read_prepared_source(
        "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePages.java",
        "prepared guide Settings pages")
    + read_prepared_source(
        "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePreview.java",
        "prepared guide preview model")
)

for marker in (
    "addGuideCommandReference",
    "SoulKeysGuidePreview.forCommand(command)",
    "addGuidePrefixCard(root, true)",
    "C- means Ctrl. M- means Meta",
    "Learn the Readline movement, deletion, search and line-editing commands one step at a time.",
):
    if marker not in settings_source:
        sys.exit(f"Settings guide walkthrough support is missing: {marker}")
