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

keyboard_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java"
keyboard_pages_source = keyboard_pages_path.read_text(encoding="utf-8")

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
