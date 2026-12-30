"""practice input prepared-source checks."""

from .common import *


practice_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePractice.java"
practice_source = practice_path.read_text(encoding="utf-8")
scenario_catalog_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideScenarioCatalog.java"
practice_source += "\n" + scenario_catalog_path.read_text(encoding="utf-8")
for marker in (
    "scenario.expectedCommands",
    "trace.hasExternalSelectionChange()",
    "CheckStatus.COMMAND_MISMATCH",
    '"digit-argument".equals(name) ? "M-4"',
    'sequence.add("prefix:" + prefix.toString());',
):
    if marker not in practice_source:
        sys.exit(f"Guide practice validation is missing: {marker}")
if 'print("[INFO] Default mode line: dedicated seventh row")' not in prepare_source:
    sys.exit("Prepared build setup does not report the dedicated seventh-row default.")
if ("SoulKeysModes.modeLineComponentForKeyCode(primaryCode)" not in ime_source
        or "SoulKeysModes.keyCodeForModeLineComponent(" not in ime_source):
    sys.exit("Prepared IME is missing the dedicated individual mode-line key dispatcher.")
if "key.soulKeysModeLineDisplay = display" not in ime_source:
    sys.exit("Prepared IME is not passing the component snapshot to the renderer.")
if ("compactLanguageModeLine" in ime_source
        or re.search(r"primaryCode\s*==\s*' '\s*&&\s*isSoulKeysLanguageControlHit", ime_source)):
    sys.exit("Space must remain an ordinary typing key, not a mode-line control.")
keyboard_settings_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
keyboard_settings_source = keyboard_settings_path.read_text(encoding="utf-8")
for marker in (
    'private static final String MODE_LINE_SPACEBAR_MIGRATION_KEY',
    '.remove("soulkeys_mode_line_layout")',
    'profile.remove("soulkeys_mode_line_layout")',
    'public static void migrateDefaults(SharedPreferences preferences)',
):
    if marker not in keyboard_settings_source:
        sys.exit(f"Canonical seventh-row default/migration is missing: {marker}")

sound_profile_test = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysProfileThemeSoundTest.java"
).read_text(encoding="utf-8")
foundation_test = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"
).read_text(encoding="utf-8")
if '"akko-lavenders".equals(defaults.getSoundPack())' not in sound_profile_test:
    sys.exit("Host-JVM profile tests do not assert Akko Lavenders as the default sound pack.")
if "SoulKeysProfileThemeSoundTest.run();" not in foundation_test:
    sys.exit("The default sound-pack regression suite is not part of the foundation runner.")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared LatinIME source for normalized input-controller checks.")
ime_source = ime_path.read_text(encoding="utf-8")
for marker in (
    "new SoulKeysInputController()",
    "SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter",
    "mSoulKeysSoftInputAdapter.onPress(",
    "mSoulKeysSoftInputAdapter.onRelease(",
    "mSoulKeysSoftInputAdapter.cancel()",
    "SoulKeysInputController.Source.HARDWARE",
    "mSoulKeysInputController.resetSession()",
    "normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, true)",
    "normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, false)",
    "final boolean controlActive = mSoulKeysInputController.isControlActive()",
):
    if marker not in ime_source:
        sys.exit(f"Prepared IME is missing shared input-controller integration: {marker}")
if "mSoulKeysInputState" in ime_source:
    sys.exit("Prepared IME must not retain a parallel modifier-state owner.")
if "handleSoulKeysSoftModifierPress" in ime_source or "handleSoulKeysSoftModifierRelease" in ime_source:
    sys.exit("Soft modifier transitions must be owned by the soft adapter and shared controller.")

hardware_start = ime_source.find("private boolean handleSoulKeysHardwareKeyDown")
hardware_end = ime_source.find("private boolean handleSoulKeysHardwareKeyUp", hardware_start)
if hardware_start < 0 or hardware_end < 0:
    sys.exit("Prepared IME is missing its hardware input adapter.")
hardware_handler = ime_source[hardware_start:hardware_end]
if ("boolean control = (metaState &" in hardware_handler
        or "boolean alt = (metaState &" in hardware_handler
        or "boolean meta = (metaState &" in hardware_handler):
    sys.exit("Editing command resolution must consume normalized controller state, not Android modifier masks.")

controller_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInputController.java"
controller_source = controller_path.read_text(encoding="utf-8")
for marker in (
    "enum Action { DOWN, UP, CANCEL }",
    "enum Source { SOFT, HARDWARE }",
    "repeatCount > 0",
    "private final SoulKeysInputState modifiers",
    "hardwareControl",
    "hardwareMeta",
    "consumeLatchedModifiers()",
    "public synchronized void cancel(Source source)",
    "public synchronized void cancelPending()",
    "public synchronized void resetSession()",
):
    if marker not in controller_source:
        sys.exit(f"Shared input controller is missing lifecycle support: {marker}")

soft_adapter_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java"
soft_adapter_source = soft_adapter_path.read_text(encoding="utf-8")
for marker in (
    "controller.accept(",
    "Source.SOFT",
    "modifierFor(keyCode)",
    "public SoulKeysInputController.Result onRepeat(",
    "keyName, 1, 0, eventTimeMs",
    "controller.cancel(SoulKeysInputController.Source.SOFT)",
):
    if marker not in soft_adapter_source:
        sys.exit(f"Legacy renderer adapter is missing normalized event routing: {marker}")

print("Prepared layout, input controller, seventh-row default, Akko sound default, guide walkthroughs, scroll restoration and IME checks passed.")
