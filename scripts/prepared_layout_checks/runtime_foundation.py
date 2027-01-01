"""runtime foundation prepared-source checks."""

from .common import *


pointer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/PointerTracker.java"
if not pointer_path.is_file():
    sys.exit("Missing prepared key repeat tracker.")
pointer_source = pointer_path.read_text(encoding="utf-8")
if "soulkeys_repeat_start_delay" not in pointer_source:
    sys.exit("Initial key repeat delay is not preference-driven.")

if "soulkeys_repeat_interval" not in view_source:
    sys.exit("Key repeat interval is not preference-driven.")

for marker in (
    "interface OnRepeatKeyListener",
    "onKeyRepeat(key.getPrimaryCode())",
    "mIsRepeatableKey && mListener instanceof OnRepeatKeyListener",
):
    if marker not in pointer_source:
        sys.exit(f"Legacy touch repeat is not routed into the normalized controller: {marker}")

activity_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
activity = activity_path.read_text(encoding="utf-8")
for page_module in (
        "SoulKeysSettingsAppearancePages.java",
        "SoulKeysSettingsMotionSoundPages.java",
        "SoulKeysSettingsKeyStylePages.java",
        "SoulKeysSettingsKeyStyleControls.java",
        "SoulKeysSettingsFeedbackPages.java",
        "SoulKeysSettingsHomePages.java",
        "SoulKeysSettingsKeyboardProfilePages.java",
        "SoulKeysSettingsProductivityPages.java",
        "SoulKeysSettingsSystemPages.java",
        "SoulKeysSettingsUiComponents.java",
        "SoulKeysSettingsControls.java",
        "SoulKeysSettingsNavigation.java"):
    page_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard" / page_module
    if not page_path.is_file():
        sys.exit(f"Missing Settings customization owner: {page_module}")
    activity += "\n" + page_path.read_text(encoding="utf-8")
feedback_pages_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsFeedbackPages.java"
)
feedback_pages_source = feedback_pages_path.read_text(encoding="utf-8")
for marker in (
    "host.getResources().getDisplayMetrics().density",
    "android.util.DisplayMetrics display = host.getResources().getDisplayMetrics()",
):
    if marker not in feedback_pages_source:
        sys.exit("Feedback preview geometry must resolve display metrics through its Settings host.")
for obsolete in (
    "float density = getResources().getDisplayMetrics().density;",
    "android.util.DisplayMetrics display = getResources().getDisplayMetrics();",
):
    if obsolete in feedback_pages_source:
        sys.exit("Feedback page helper must not call Activity methods without its host.")

key_press_preview_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
)
key_press_preview_source = key_press_preview_path.read_text(encoding="utf-8")
if "import android.graphics.Color;" not in key_press_preview_source or "Color.argb(" not in key_press_preview_source:
    sys.exit("Keypress preview renderer must import the Android Color API it uses.")

for marker in ("PAGE_FEEDBACK_APPEARANCE", "Preview appearance",
               "PAGE_FEEDBACK_POSITION", "POSITION & SIZE",
               "PREVIEW BEHAVIOUR", "ENTRY ANIMATION", "EXIT ANIMATION",
               "MOTION INTENSITY", "INTERRUPTION BEHAVIOUR",
               "soulkeys_preview_entry_direction", "soulkeys_preview_exit_direction",
               "Shift & alternate hints", "KEYPRESS BEHAVIOUR",
               "LIVE KEYPRESS PREVIEW", "pressAnimation", "pressIntensity",
               "pressSpeed", "pressColor"):
    if marker not in activity:
        sys.exit(f"Settings UI is missing a planned customization section: {marker}")

keyboard_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
if not keyboard_settings.is_file():
    sys.exit("Missing validated keyboard appearance, sound and repeat settings.")
keyboard_settings_source = keyboard_settings.read_text(encoding="utf-8")
for marker in ("soulkeys_hint_font", "soulkeys_hint_scale", "soulkeys_hint_opacity",
               "soulkeys_hint_offset_x", "soulkeys_hint_offset_y"):
    if marker not in keyboard_settings_source:
        sys.exit(f"Profile settings are missing hint typography persistence: {marker}")
preview_settings_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreviewSettings.java"
).read_text(encoding="utf-8")
preview_string_keys = preview_settings_source.split("public static final String[] STRING_KEYS", 1)[1].split("};", 1)[0]
preview_integer_keys = preview_settings_source.split("public static final String[] INTEGER_KEYS", 1)[1].split("};", 1)[0]
for marker in ("soulkeys_hint_font", "soulkeys_hint_weight", "soulkeys_hint_color"):
    if marker in preview_string_keys:
        sys.exit(f"Keyboard hint preference has duplicate popup-preview ownership: {marker}")
for marker in ("soulkeys_hint_scale", "soulkeys_hint_opacity",
               "soulkeys_hint_offset_x", "soulkeys_hint_offset_y"):
    if marker in preview_integer_keys:
        sys.exit(f"Keyboard hint preference has duplicate popup-preview ownership: {marker}")

profile_store = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java").read_text(encoding="utf-8")
profile_migration = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineProfileMigration.java").read_text(encoding="utf-8")
profile_migration_tests = (base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java").read_text(encoding="utf-8")
for marker in (
    "SoulKeysModeLineProfileMigration.migrate(",
    "migration.rightPositionFormat",
    "migration.rightLanguageStyle",
    "migration.sectionVersion"):
    if marker not in profile_store:
        sys.exit("Saved mode-line profiles must use the shared profile migration helper: " + marker)
for marker in (
    "boolean hasPositionFormat",
    "boolean hasLanguageStyle",
    '"column-only"',
    '"globe-code"',
    "storedVersion < currentVersion"):
    if marker not in profile_migration:
        sys.exit("Pure profile migration is missing its compatibility contract: " + marker)
for marker in (
    "legacy profile migration preserves explicit cursor and language choices",
    "legacy profile migration fills missing 0.8.9 mode-line defaults",
    "current profile schema does not rewrite saved user options"):
    if marker not in profile_migration_tests:
        sys.exit("Saved mode-line profile migration lacks a regression test: " + marker)

for marker in (
    "SoulKeysModeLinePresets.find(presetId)",
    "SoulKeysModeLinePresets.find(preset)",
    "presetDefaults.width",
    "presetDefaults.height",
    "presetDefaults.palette",
    "presetDefaults.shape",
    "presetDefaults.typeface",
    "presetDefaults.surface",
    "presetDefaults.gap",
    "presetDefaults.radius",
    "presetDefaults.opacity",
    "presetDefaults.animation",
    'value.put("preset", presetId)',
):
    if marker not in profile_store:
        sys.exit("Saved mode-line profiles must derive missing style values from the selected preset: " + marker)

for marker in ("SoulKeysKeyboardSettings.captureProfile", "SoulKeysKeyboardSettings.applyProfile",
               "SoulKeysKeyboardSettings.deleteProfile"):
    if marker not in profile_store:
        sys.exit(f"Saved profiles are missing keyboard settings support: {marker}")

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
for marker in ("SoulKeysKeyboardSettings.PROFILE_MAP_KEY", "soulkeys_key_fill",
               "soulkeys_repeat_start_delay",
               "soulkeys_sound_characters", "soulkeys_key_shape"):
    if marker not in backup_source:
        sys.exit(f"Settings backup is missing keyboard settings support: {marker}")
for marker in ("soulkeys_hint_font", "soulkeys_hint_scale",
               "soulkeys_hint_opacity", "soulkeys_hint_offset_x", "soulkeys_hint_offset_y"):
    if marker not in backup_source:
        sys.exit(f"Settings backup is missing keyboard hint preferences: {marker}")

sound_manager_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
sound_manager = sound_manager_path.read_text(encoding="utf-8")
for marker in ("isSoundEventEnabled", "soundCharacters", "soundSpace",
               "soundDelete", "soundEnter", "soundModifiers", "soundFunction"):
    if marker not in sound_manager:
        sys.exit(f"Sound engine is missing per-event control: {marker}")

for marker in (
    "PER-KEY SOUND EVENTS",
    "soulkeys_sound_characters",
    "soulkeys_sound_space",
    "soulkeys_sound_delete",
    "soulkeys_sound_enter",
    "soulkeys_sound_modifiers",
    "soulkeys_sound_function",
    "Initial repeat delay",
    "Repeat interval",
    "QUICK APPEARANCE PRESETS",
    "Terminal contrast",
    "Colors & palettes",
    "Keycap geometry",
    "Key typography",
    "Shift & alternate hints",
    "buildAppearanceDetail",
    "PAGE_APPEARANCE_COLORS",
    "PAGE_APPEARANCE_KEYS",
    "PAGE_APPEARANCE_LABELS",
    "PAGE_APPEARANCE_HINTS",
    "installedVersion()",
    "isAppearancePage(page)",
    "void showCustomPaletteDialog(String returnPage)",
    "void renderPage(String requestedPage)",
):
    if marker not in activity:
        sys.exit(f"Settings UI is missing a planned 0.0.6 control: {marker}")

home_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsHomePages.java"
home_pages = home_pages_path.read_text(encoding="utf-8")
system_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsSystemPages.java"
system_pages = system_pages_path.read_text(encoding="utf-8")
productivity_pages_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsProductivityPages.java"
productivity_pages = productivity_pages_path.read_text(encoding="utf-8")

backup_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
).read_text(encoding="utf-8")
integer_validator_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysBackupIntegerValidator.java"
).read_text(encoding="utf-8")
for marker in (
    "SoulKeysBackupIntegerValidator.isValid((Number) value)",
    'throw new JSONException("Invalid integer preference: " + key)',
):
    if marker not in backup_source:
        sys.exit(f"Settings backup is missing strict integer validation: {marker}")
for marker in (
    "Double.isNaN(numeric)",
    "Double.isInfinite(numeric)",
    "Math.rint(numeric) == numeric",
    "numeric >= Integer.MIN_VALUE",
    "numeric <= Integer.MAX_VALUE",
):
    if marker not in integer_validator_source:
        sys.exit(f"Backup integer validator is missing: {marker}")

for marker in (
    "String installedVersion()",
    "host.getPackageManager().getPackageInfo(host.getPackageName(), 0)",
    "info.versionName",
):
    if marker not in system_pages:
        sys.exit(f"Installed version lookup is not package-driven: {marker}")

combined_settings = home_pages + "\n" + system_pages + "\n" + productivity_pages
for marker in (
    "host.installedVersion()",
    'diagnostics.addView(host.text("Version  ·  " + installedVersion()',
    'about.addView(host.text("Version  ·  " + installedVersion()',
    'String report = "SoulKeys " + installedVersion()',
    'intent.putExtra(Intent.EXTRA_TITLE, "soulkeys-settings-" + host.installedVersion() + ".json");',
):
    if marker not in combined_settings:
        sys.exit(f"Settings version display is not package-driven: {marker}")
for stale_version in ('text("0.0.7", 10, mutedColor())',
                      'Version  ·  0.0.6', 'SoulKeys 0.0.6'):
    if stale_version in activity:
        sys.exit(f"Settings UI still contains a stale version string: {stale_version}")

profile_helper = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreviewSettings.java"
if not profile_helper.is_file():
    sys.exit("Missing validated preview preference/profile helper.")

renderer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
if not renderer_path.is_file():
    sys.exit("Missing prepared keyboard mode-line renderer.")
renderer_source = renderer_path.read_text(encoding="utf-8")
for logo in ("soulkeys_editor_emacs.xml", "soulkeys_editor_vim.xml"):
    source_logo = base / "app/src/main/res/drawable" / logo
    generated_logo = base / "build/work/res/drawable" / logo
    if source_logo.exists() or generated_logo.exists():
        sys.exit(f"Deferred editor logo must not be bundled in the active app: {logo}")
if ("R.drawable.soulkeys_editor_emacs" in renderer_source
        or "R.drawable.soulkeys_editor_vim" in renderer_source):
    sys.exit("The active mode-line renderer must not reference deferred editor logos.")

third_party_assets = base / "app/src/main/assets/third-party"
for license_file in ("EDITOR-LOGOS-NOTICE.txt", "MONKEYTYPE-GPL-3.0.txt", "VIM-LICENSE.txt"):
    if not (third_party_assets / license_file).is_file():
        sys.exit(f"Missing bundled editor logo license material: {license_file}")
editor_adapter = read_prepared_source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEditorAdapter.java",
    "guarded editor adapter",
)
for operation in (
    "connection.getExtractedText(request, 0)",
    "connection.getTextBeforeCursor(maximumCharacters, 0)",
    "connection.getTextAfterCursor(maximumCharacters, 0)",
    "connection.commitText(sequence, 1)",
):
    offset = editor_adapter.find(operation)
    if offset < 0 or not any(
            catch in editor_adapter[offset:offset + 1000]
            for catch in (
                "catch (RuntimeException ignored)",
                "catch (RuntimeException | AbstractMethodError ignored)")):
        sys.exit("Host InputConnection failures must fail closed for: " + operation)
if "AbstractMethodError" not in editor_adapter:
    sys.exit("Legacy editor InputConnection methods must fail closed on older Android versions.")
suggestion_template = (
    base / "scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag"
).read_text(encoding="utf-8")
editor_modes_source = (
    base / "scripts/prepare_source/editor_modes.py"
).read_text(encoding="utf-8")
if suggestion_template.strip():
    sys.exit("The retired custom suggestion interaction template must not inject IME methods.")
if ("prepare_suggestions" in editor_modes_source
        or "prepare_suggestion_presentation" in editor_modes_source):
    sys.exit("The retired custom suggestion providers must not be prepared into the APK.")


terminal_policy_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalAppPolicy.java"
)
if terminal_policy_path.exists():
    sys.exit("Package-name based terminal app overrides must be removed.")
input_session_source = (
    base / "scripts/prepare_source/editor_input_session.py"
).read_text(encoding="utf-8")
if "SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences)" not in input_session_source:
    sys.exit("Input sessions must always use the editor engine selected in Settings.")
prepared_ime_path = (
    base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
)
if not prepared_ime_path.is_file():
    sys.exit("Missing prepared LatinIME source.")
prepared_ime = prepared_ime_path.read_text(encoding="utf-8")
if "setCandidatesViewShown(isPredictionOn());" not in prepared_ime:
    sys.exit("Candidate visibility must follow the configured prediction preference.")

editor_adapter = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEditorAdapter.java"
).read_text(encoding="utf-8")
if ("editorInfo.inputType == InputType.TYPE_NULL" not in editor_adapter
        or "if (connection == null || !isTerminalOwned()) return false;" not in editor_adapter):
    sys.exit("Raw TYPE_NULL terminal fields must retain safe, app-independent key forwarding.")

terminal_command_template = (
    base / "scripts/prepare_source/templates/editor_mode/22_handle_soul_keys_editor_command.javafrag"
).read_text(encoding="utf-8")
for marker in (
        "boolean terminalOwned = editorAdapter.isTerminalOwned();",
        "editorAdapter.forwardTerminalChord(",
        "controlActive, metaActive, keyName)"):
    if marker not in terminal_command_template:
        sys.exit("Raw terminal fields must forward control bytes without app recognition: " + marker)
for forbidden in (
        "mSoulKeysTerminalAppSession",
        "mSoulKeysTerminalReadlineAllowed",
        "terminalAppPassThrough",
        "SoulKeysTerminalAppPolicy"):
    if forbidden in terminal_command_template or forbidden in prepared_ime:
        sys.exit("Generated IME still contains app-recognition based terminal switching: " + forbidden)


terminal_forwarder = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalForwarder.java"
).read_text(encoding="utf-8")
for marker in (
        "value & 0x1f",
        "encodeNavigation(control, meta, keyName)",
        "encodeTildeKey(control, meta, 3)",
        "encodeFunctionKey(control, meta, keyName)"):
    if marker not in terminal_forwarder:
        sys.exit("Terminal byte encoding must cover printable Ctrl/Alt and special keys: " + marker)
