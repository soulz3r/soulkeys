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
    "drawSoulKeysModeLineComponent",
    "SoulKeysModeLineKeyRenderer.draw",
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
    "The globe is a fixed action, independent of the optional language label.",
    "key.soulKeysModeLineComponentId != null",
    "SoulKeysModeLineActions.resolve(actionOverrides)",
    "SoulKeysModeLineActions.actionFor",
    "new SoulKeysModeLine.HitTarget",
    "key.x + paddingLeft + cursorX",
    "key.soulKeysModeLineHitTargets",
    "soulKeysModeLineBasePill",
    "canvas.drawCircle(globeCenterX",
    "canvas.drawOval",
    "panel.right - 12.0f * unit",
    "panel.right - 47.3f * unit",
):
    if marker not in renderer_source:
        sys.exit(f"Prepared mode-line renderer is missing: {marker}")
globe_start = renderer_source.find("Paint globePaint =")
globe_end = renderer_source.find("canvas.restore();", globe_start + 1)
globe_source = renderer_source[max(0, globe_start - 160):globe_end] if (
    globe_start >= 0 and globe_end > globe_start) else ""
if (not globe_source or "if (language != null)" in globe_source
        or "The globe is a fixed action" not in globe_source):
    sys.exit("The globe must render independently from the optional language label.")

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
    "java.util.List<SoulKeysModeLine.HitTarget> soulKeysModeLineHitTargets",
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

mode_line_layout_path = base / "scripts/prepare_source/mode_line_layout.py"
mode_line_layout_source = mode_line_layout_path.read_text(encoding="utf-8")
for marker in (
    "COMPONENTS = (",
    "def create_mode_line_row()",
    'keyboard_attr("codes"): f"@integer/soulkeys_keycode_mode_line_{component}"',
    'keyboard_attr("keyWidth"): "1%p"',
):
    if marker not in mode_line_layout_source:
        sys.exit("Mode-line XML factory is missing independent component keys: " + marker)
if mode_line_layout_source.count('"brand"') != 1:
    sys.exit("Mode-line component factory must define one stable component catalogue.")

for marker in (
    "key.soulKeysModeLineComponentId",
    "SoulKeysModeLineLayout.arrange(",
    "applySoulKeysModeLineLayout(",
    "mSoulKeysModeLineRowHeight",
    "SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY",
):
    if marker not in keyboard_model_source:
        sys.exit("Keyboard model is missing individual-key row layout support: " + marker)

if "key.soulKeysModeLineComponentId" not in renderer_source:
    sys.exit("The renderer must draw and identify independent component keys.")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared input-method command adapter.")
ime_source = ime_path.read_text(encoding="utf-8")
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
    "private long mSoulKeysGlobePressStartedAtMs = 0L;",
    "mSoulKeysGlobePressStartedAtMs = android.os.SystemClock.uptimeMillis();",
    "SoulKeysModeLine.ComponentId.LANGUAGE",
    "SoulKeysModeLine.ComponentId.CUSTOM",
    'key.label = "Mode-line controls. Tap globe to open SoulKeys settings; hold to open the Android keyboard picker.";',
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
