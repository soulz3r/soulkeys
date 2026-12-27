"""keyboard rendering prepared-source checks."""

from .common import *


settings_activity = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
settings_source = settings_activity.read_text(encoding="utf-8")
for obsolete in ("Function and navigation keys", "Fn, arrows and other utility keys"):
    if obsolete in settings_source:
        sys.exit(f"Obsolete Fn-layer setting is still exposed: {obsolete}")

keyboard_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
backup_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
keyboard_settings_source = keyboard_settings.read_text(encoding="utf-8")
backup_settings_source = backup_settings.read_text(encoding="utf-8")
if keyboard_settings_source.count('"soulkeys_mode_line_layout"') != 2:
    sys.exit("The obsolete Spacebar preference must exist only in top-level and profile cleanup.")
if 'profile.remove("soulkeys_mode_line_layout")' not in keyboard_settings_source:
    sys.exit("Previously saved profiles must drop the obsolete Spacebar mode-line key.")
if '"soulkeys_mode_line_layout"' in backup_settings_source:
    sys.exit("The obsolete Spacebar mode-line preference must not be backed up.")
if '.remove("soulkeys_mode_line_layout")' not in keyboard_settings_source:
    sys.exit("Existing Spacebar mode-line preferences must be removed during migration.")

for marker in (
    "drawSoulKeysModeLine",
    'modeLinePrefs.getInt("soulkeys_mode_line_width", 100)',
    'modeLinePrefs.getInt("soulkeys_mode_line_height", 32)',
    'modeLinePrefs.getString("soulkeys_mode_line_animation", "glow")',
    "postInvalidateOnAnimation()",
    "animationWave",
    '"orbit".equals(modeLineAnimation)',
    '"ripple".equals(modeLineAnimation)',
    "fitSoulKeysModeLineText",
    "SoulKeysTheme.functionBackground(theme)",
    "SoulKeysTheme.pressedBackground(theme)",
    "key.pressed",
    "SoulKeysModes.KEYCODE_MODE_LINE",
    "key.soulKeysModeLineDisplay",
    "display.components()",
    "ComponentId.BRAND",
    "ComponentId.ENGINE",
    "ComponentId.LAYOUT",
    "ComponentId.MODE",
    "ComponentId.STATUS",
    "ComponentId.DETAIL",
    "ComponentId.SUGGESTIONS",
    "ComponentId.POSITION",
    "ComponentId.LANGUAGE",
    "components.get(i).priority",
    "display.density",
    "display.alignment",
    "contentLeft + alignmentOffset",
    "globeCenterX",
    "canvas.drawCircle(globeCenterX",
    "canvas.drawOval",
    "panel.right - 12.0f * unit",
):
    if marker not in renderer_source:
        sys.exit(f"Prepared mode-line renderer is missing: {marker}")
mode_line_dispatch = renderer_source.find("drawSoulKeysModeLine(canvas")
ordinary_key_render = renderer_source.find("boolean shouldDrawIcon = true;")
if (mode_line_dispatch < 0 or ordinary_key_render < mode_line_dispatch
        or "key.codes[0] == ' '" in renderer_source):
    sys.exit("The mode line must render only from its dedicated seventh-row key.")

keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
keymap_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
if not keymap_path.is_file() or not keymap_store_path.is_file():
    sys.exit("Missing the validated keymap resolver or Android preference adapter.")

switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
if not switcher_path.is_file():
    sys.exit("Missing prepared keyboard layout switcher.")
switcher_source = switcher_path.read_text(encoding="utf-8")
for marker in (
    "compactKeyboardXml()",
    "return R.xml.kbd_compact_seventh;",

    "isStandardLayout()",
    "standardKeyboardXml()",
    "standardSymbolsXml(boolean shifted)",
    "SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)",
    '"soulkeys_mode_line_height".equals(key)',
    "mKeyboards.clear();",
    "setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);",
    "R.xml.soulkeys_standard_seventh",
    "R.xml.soulkeys_standard_symbols_shift_seventh",
    "mFullMode > 0 && !isStandardLayout()",
    "standardSymbols",
    "mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary)",
    "R.xml.kbd_symbols_seventh",
    "R.xml.kbd_symbols_shift_seventh",
    "R.xml.kbd_compact_fn_seventh",
    "R.xml.kbd_full_fn_seventh",
    "mInputMethodService.updateSoulKeysModeLine()",
):
    if marker not in switcher_source:
        sys.exit(f"Keyboard switcher is missing live mode-line layout support: {marker}")

keyboard_model_path = base / "build/work/java/org/pocketworkstation/pckeyboard/Keyboard.java"
if not keyboard_model_path.is_file():
    sys.exit("Missing the prepared Keyboard.Key mode-line model.")
keyboard_model_source = keyboard_model_path.read_text(encoding="utf-8")
for marker in (
    "SoulKeysModeLine.Display soulKeysModeLineDisplay",
    "currentRow.defaultHeight = modeLineHeightPx",
    "key.height = Math.max(1, modeLineHeightPx);",
    "modeLineHeightDp = Math.max(16, Math.min(42,",
    "lastRowIsModeLine",
    "mTotalHeight = actualHeight;",
):
    if marker not in keyboard_model_source:
        sys.exit(f"Keyboard.Key is missing mode-line metadata: {marker}")

input_language_activity = next(
    (item for item in application.findall("activity")
     if item.get("{http://schemas.android.com/apk/res/android}name")
     == "org.pocketworkstation.pckeyboard.InputLanguageSelection"),
    None)
if input_language_activity is None or input_language_activity.get(
        "{http://schemas.android.com/apk/res/android}exported") != "false":
    sys.exit("The built-in language-selection activity must be available internally.")

settings_activity = next(
    (item for item in application.findall("activity")
     if item.get("{http://schemas.android.com/apk/res/android}name")
     == "org.pocketworkstation.pckeyboard.SoulKeysSettingsActivity"),
    None)
if settings_activity is None or settings_activity.get(
        "{http://schemas.android.com/apk/res/android}exported") != "false":
    sys.exit("The internal SoulKeys settings activity must be registered for the mode-line globe action.")
settings_activity_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java").read_text(encoding="utf-8")
for marker in ("PAGE_EXTRA = \"soulkeys.settings.page\"", "PAGE_KEYBOARD = \"keyboard\""):
    if marker not in settings_activity_source:
        sys.exit(f"SoulKeys keyboard settings is missing the globe destination: {marker}")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared input-method command adapter.")
ime_source = ime_path.read_text(encoding="utf-8")
globe_route = """                if (pressDuration >= android.view.ViewConfiguration.getLongPressTimeout()) {
                    showInputMethodPicker();
                } else {
                    Intent settings = new Intent(this, SoulKeysSettingsActivity.class);
                    settings.putExtra(SoulKeysSettingsActivity.PAGE_EXTRA,
                            SoulKeysSettingsActivity.PAGE_KEYBOARD);
                    settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(settings);
                }"""
if globe_route not in ime_source:
    sys.exit("Mode-line globe must open SoulKeys keyboard settings on tap and Android's IME picker on long-press.")
if "private long mSoulKeysModeLinePressTime;" not in ime_source:
    sys.exit("LatinIME must declare storage for the mode-line key-down timestamp.")
if "mSoulKeysModeLinePressTime = android.os.SystemClock.uptimeMillis();" not in ime_source:
    sys.exit("Mode-line press time must be captured on key-down so long-press can be distinguished.")
if "mSoulKeysModeLinePressTime = 0L;" not in ime_source:
    sys.exit("Mode-line press time must be cleared after dispatch and on cancellation.")
language_hit_start = ime_source.find("private boolean isSoulKeysLanguageControlHit(int x)")
language_hit_end = ime_source.find("private String[] soulKeysModeLineSuggestions()", language_hit_start)
language_hit_source = ime_source[language_hit_start:language_hit_end]
if language_hit_start < 0 or language_hit_end < 0 or "VISIBILITY_KEY" in language_hit_source:
    sys.exit("The fixed globe hit target must remain active when its optional language label is hidden.")
if "panelLeft + panelWidth - 47.3f * density" not in ime_source:
    sys.exit("Mode-line suggestion hit regions must reserve the fixed globe touch target.")
if "panel.right - 47.3f * unit" not in renderer_source:
    sys.exit("Mode-line content must reserve space for the fixed globe when the language label is hidden.")


for marker in (
    "private void reportSoulKeysGuidePracticeCommand(",
    'reportSoulKeysGuidePracticeCommand(ic, command);',
    'ic, "prefix:" + dispatch.pendingPrefix',
    '"com.soulz3r.soulkeys.GUIDE_PRACTICE".equals(editorInfo.privateImeOptions)',
    "handleSoulKeysEditorCommand",
    "SoulKeysModeLine.describe",
    "updateSoulKeysModeLine",
    "public void updateSoulKeysModeLine()",
    "getSoulKeysModeLineSuggestionIndex",
    "executeSoulKeysModeLineSuggestion",
    "modeLinePresetBindings",
    "SoulKeysReadlineKeymap.defaultBindings()",
    "soulKeysModeLineSuggestions",
    "key.codes[0] != SoulKeysModes.KEYCODE_MODE_LINE",
    "key.soulKeysModeLineDisplay = display",
    "SoulKeysModeLine.ComponentId.LANGUAGE",
    "SoulKeysModeLine.ComponentId.CUSTOM",
    'key.label = "Editor status.',
    "scheduleSoulKeysPrefixExpiry",
    "KEYCODE_MODE_LINE",
    "KEYCODE_CHARACTER_PANEL",
    "showSoulKeysCharacterPanel()",
    "SoulKeysCharacterPanel.labels()",
    "SoulKeysCharacterPanel.characterAt(which)",
    '"capitalize-word".equals(command)',
    '"copy-region".equals(command) || "kill-region".equals(command)',
    '"beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)',
    "SoulKeysEmacsEngine.Dispatch dispatch",
    "mSoulKeysEmacsEngine.dispatch",
    "SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter",
    "mSoulKeysSoftInputAdapter.onPress(",
    "mSoulKeysSoftInputAdapter.onRepeat(",
    "mSoulKeysSoftInputAdapter.onRelease(",
    "PointerTracker.OnRepeatKeyListener",
    "public void onKeyRepeat(int primaryCode)",
    "mSoulKeysInputController.noteOtherKeyPressed()",
    "mSoulKeysInputController.consumeLatchedModifiers()",
    "isSoulKeysSoftModifier(primaryCode)",
    "SoulKeysKeymapStore.customBindings",
    "mSoulKeysEmacsEngine.expire",
    "mSoulKeysEmacsEngine.pending",
    "mSoulKeysEmacsEngine.cancel",
    "mSoulKeysEmacsEngine.clear",
    "beginSoulKeysSearch",
    "updateSoulKeysSearch",
    "performUndo",
    "performRedo",
    "rotate-yank",
    "transpose-chars",
    "transpose-words",
    "exchange-point-and-mark",
    "SoulKeysEditorAdapter",
    "forwardTerminalChord",
    "getSoulKeysCursorOffset",
    "getSoulKeysMarkedText",
    "handleSoulKeysRegion",
    "handleSoulKeysRegionCase",
    "handleSoulKeysHardwareKeyDown",
    "handleSoulKeysHardwareKeyUp",
    "event.getRepeatCount() == 0",
    "event.getDisplayLabel()",
    "hardwareKeyName = \"Delete\"",
    "hardwareKeyName = \"PageUp\"",
    "handleSoulKeysEditorCommand(primaryCode, hardwareKeyName)",
    "getSelectedText(0)",
    "deleteSurroundingText",
    "moveSoulKeysCursorWithSelection",
    "horizontalMoveTarget",
    "ic.setSelection(target, target)",
    "mSoulKeysConsumedHardwareKeys",
    "boolean textRestricted",
):
    if marker not in ime_source:
        sys.exit(f"Prepared editor engine is missing keymap support: {marker}")

input_state_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysInputState.java"
if not input_state_path.is_file():
    sys.exit("Missing the device-independent soft modifier state machine.")
input_state_source = input_state_path.read_text(encoding="utf-8")
for marker in (
    "modifierPressed",
    "modifierReleased",
    "otherKeyPressed",
    "consumeLatchedModifiers",
    "cancelPending",
    "clear",
    "long doubleTapTimeoutMs",
    "boolean doubleTap",
    "controlPressTime",
    "metaPressTime",
    "modifierPressed(int modifier, long eventTimeMs)",
    "controlLocked = doubleTap",
    "metaLocked = doubleTap",
    "if (controlUsed)",
    "if (metaUsed)",
    "controlLatched = false;",
    "metaLatched = false;",
):

    if marker not in input_state_source:
        sys.exit(f"Soft modifier state machine is missing: {marker}")

cancel_pending_start = input_state_source.find("public void cancelPending()")
cancel_method_end = input_state_source.find("public void clear()", cancel_pending_start + 1)
cancel_pending_source = input_state_source[cancel_pending_start:cancel_method_end] if (
    cancel_pending_start >= 0 and cancel_method_end > cancel_pending_start) else ""
if ("controlDown = false;" not in cancel_pending_source
        or "metaDown = false;" not in cancel_pending_source
        or "controlLocked = false;" in cancel_pending_source
        or "metaLocked = false;" in cancel_pending_source):
    sys.exit("Cancelled gestures must clear held state while preserving persistent modifier locks.")

soft_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java"
if not soft_adapter_path.is_file():
    sys.exit("Missing the legacy renderer's normalized input adapter.")
soft_adapter_source = soft_adapter_path.read_text(encoding="utf-8")
for marker in (
    "controller.accept(",
    "SoulKeysInputController.Source.SOFT",
    "modifierFor(keyCode)",
    "public SoulKeysInputController.Result onRepeat(",
    "Action.DOWN, SoulKeysInputController.Source.SOFT",
    "keyName, 1, 0, eventTimeMs",
    "controller.cancel(SoulKeysInputController.Source.SOFT)",
):
    if marker not in soft_adapter_source:
        sys.exit(f"Soft renderer adapter is missing: {marker}")
for callback in ("mSoulKeysSoftInputAdapter.onPress(", "mSoulKeysSoftInputAdapter.onRelease("):
    start = ime_source.find(callback)
    end = ime_source.find(");", start)
    call = ime_source[start:end + 2] if start >= 0 and end >= 0 else ""
    if ("android.os.SystemClock.uptimeMillis()" not in call
            or "android.view.ViewConfiguration.getDoubleTapTimeout()" not in call):
        sys.exit(f"Soft modifier callback must preserve monotonic tap timing: {callback}")
