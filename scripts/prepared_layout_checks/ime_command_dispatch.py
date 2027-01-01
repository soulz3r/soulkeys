"""ime command dispatch prepared-source checks."""

from .common import *


keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java").read_text(encoding="utf-8")
readline_keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java").read_text(encoding="utf-8")
ime_source = (base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java").read_text(encoding="utf-8")
for marker in (
    "private long mSoulKeysGlobePressStartedAtMs = 0L;",
    "mSoulKeysGlobePressStartedAtMs = android.os.SystemClock.uptimeMillis();",
    "long pressedAt = mSoulKeysGlobePressStartedAtMs;",
    "getLongPressTimeout()",
    "showInputMethodPicker();",
    "SoulKeysModes.keyCodeForModeLineComponent(",
    "SoulKeysModes.modeLineComponentForKeyCode(primaryCode)",
    "if (modeLineComponent != null)",
    "executeSoulKeysModeLineComponentAction(modeLineComponent)",
    "getSoulKeysModeLineSuggestionIndex(x)",
    "keyboard.applySoulKeysModeLineLayout(display, modeLinePreferences);",
    "key.soulKeysModeLineDisplay = display",
    "SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE",
    "openSoulKeysSettingsPage(",
):
    if marker not in ime_source and marker not in prepare_source:
        sys.exit(f"The individual mode-line key path is incomplete: {marker}")

onkey_start = ime_source.find(
    "public void onKey(int primaryCode, int[] keyCodes, int x, int y)")
onkey_end = ime_source.find("\n    @Override", onkey_start + 1)
onkey_source = ime_source[onkey_start:onkey_end] if (
    onkey_start >= 0 and onkey_end > onkey_start) else ""
if "SoulKeysModes.modeLineComponentForKeyCode(primaryCode)" not in onkey_source:
    sys.exit("The active onKey callback must dispatch each component's individual keycode.")
if "primaryCode == SoulKeysModes.KEYCODE_MODE_LINE" in onkey_source:
    sys.exit("The active onKey callback must not dispatch the retired single-key mode line.")
if "dispatchSoulKeysModeLineComponentAction(x)" in onkey_source:
    sys.exit("Mode-line taps must not depend on guessed x-coordinate overlay hit regions.")
language_hit_template = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "30_is_soul_keys_language_control_hit.javafrag"
).read_text(encoding="utf-8")
if 'if (visible == null || !visible.contains("language")) return false;' in language_hit_template:
    sys.exit("The fixed globe key must remain available when its language label is hidden.")
for marker in (
    "key.soulKeysModeLineComponentId",
    "SoulKeysModeLine.ComponentId.SUGGESTIONS",
    "float left = key.x + view.getPaddingLeft();",
):
    if marker not in language_hit_template:
        sys.exit(f"Suggestion hit testing is not scoped to its own component key: {marker}")

mode_line_start = ime_source.find(
    "SoulKeysModeLine.ComponentId modeLineComponent =")
mode_line_end = ime_source.find(
    "if (isSoulKeysSoftModifier(primaryCode))", mode_line_start + 1)
mode_line_dispatch = ime_source[mode_line_start:mode_line_end] if (
    mode_line_start >= 0 and mode_line_end > mode_line_start) else ""
for marker in (
    "modeLineComponent == SoulKeysModeLine.ComponentId.LANGUAGE",
    "modeLineComponent == SoulKeysModeLine.ComponentId.SUGGESTIONS",
    "SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE",
    "showInputMethodPicker();",
    "executeSoulKeysModeLineComponentAction(modeLineComponent);",
):
    if marker not in mode_line_dispatch:
        sys.exit("The individual key dispatcher is missing a dedicated component action: " + marker)

action_registry_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineActions.java"
action_registry_source = action_registry_path.read_text(encoding="utf-8")
action_dispatch_path = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "39_dispatch_soul_keys_mode_line_action.javafrag"
)
action_dispatch_source = action_dispatch_path.read_text(encoding="utf-8")
supported_actions = (
    "OPEN_HOME",
    "SWITCH_EDITOR_ENGINE",
    "OPEN_KEYBOARD_SETTINGS",
    "OPEN_LAYOUT_SETTINGS",
    "TOGGLE_LAYOUT",
    "OPEN_ENGINE_SETTINGS",
    "OPEN_MODE_LINE_SETTINGS",
    "OPEN_APPEARANCE_SETTINGS",
    "OPEN_KEYBOARD_PICKER",
)
for action in supported_actions:
    if action not in action_registry_source or f"case {action}:" not in action_dispatch_source:
        sys.exit(f"Mode-line tap action has no real runtime dispatcher: {action}")
if "OPEN_CHARACTER_PANEL" in action_registry_source:
    sys.exit("Do not expose character-panel actions before a runtime panel exists.")

press_start = ime_source.find("public void onPress(int primaryCode)")
press_end = ime_source.find("public void onRelease(int primaryCode)", press_start + 1)
press_callback = ime_source[press_start:press_end] if (
    press_start >= 0 and press_end > press_start) else ""
if ("SoulKeysModes.keyCodeForModeLineComponent(" not in press_callback
        or "SoulKeysModeLine.ComponentId.LANGUAGE" not in press_callback
        or "mSoulKeysGlobePressStartedAtMs = android.os.SystemClock.uptimeMillis();" not in press_callback):
    sys.exit("Long-press duration must be measured only from the real globe key's onPress callback.")

cancel_start = ime_source.find("public void onCancel()")
cancel_callback = ime_source[cancel_start:cancel_start + 1200] if cancel_start >= 0 else ""
if "mSoulKeysGlobePressStartedAtMs = 0L;" not in cancel_callback:
    sys.exit("An interrupted globe press must not leak into the next key gesture.")

selection_start = ime_source.find("public void onUpdateSelection")
selection_end = ime_source.find("\n    }\n", selection_start)
if selection_start < 0 or selection_end < 0 or "updateSoulKeysModeLine();" not in ime_source[selection_start:selection_end]:
    sys.exit("The existing Android selection callback is not refreshing the mode line.")
default_commands = set(re.findall(r'bind\("[^"]+",\s*"([^"]+)"\)', keymap_source))
for command in sorted(default_commands - {"disabled"}):
    if f'"{command}".equals(command)' not in ime_source and command not in {
        "keyboard-quit", "universal-argument", "digit-argument", "negative-argument"
    }:
        sys.exit(f"Default Emacs binding has no generated execution path: {command}")

readline_commands = set(re.findall(
    r'bind\("[^"]+",\s*"([^"]+)"\)', readline_keymap_source
))
if not readline_commands:
    sys.exit("The Readline preset map must not be empty.")
for command in sorted(readline_commands):
    if f'"{command}".equals(command)' not in ime_source and command not in {
        "keyboard-quit", "negative-argument", "digit-argument"
    }:
        sys.exit(f"Readline binding has no generated execution path: {command}")

if 'SoulKeysReadlineKeymap.defaultBindings()' not in ime_source:
    sys.exit("The generated IME is not selecting the Readline preset map.")
if 'boolean readlineEnabled = "readline".equals(mSoulKeysEditorMode);' not in ime_source:
    sys.exit("The generated IME does not distinguish Readline from Emacs mode.")
if '"unix-word-rubout".equals(command)' not in ime_source:
    sys.exit("Readline Ctrl+W has no whitespace-delimited deletion implementation.")

if 'showSoulKeysBindings()' not in ime_source:
    sys.exit("The C-h b Emacs binding reference is missing from the generated IME.")

if "mSoulKeysSoftInputAdapter.onPress(" not in ime_source:
    sys.exit("The legacy touch renderer is not routed through the normalized soft-input adapter.")
if "mSoulKeysSoftInputAdapter.onRelease(" not in ime_source:
    sys.exit("Touch key release is not routed through the normalized soft-input adapter.")
if "mSoulKeysSoftInputAdapter.cancel()" not in ime_source:
    sys.exit("Touch cancellation is not routed through the normalized soft-input adapter.")
if "mSoulKeysInputController.noteOtherKeyPressed()" not in ime_source:
    sys.exit("Text-backed and hardware inputs must notify the shared controller.")
if "mSoulKeysInputController.consumeLatchedModifiers()" not in ime_source:
    sys.exit("One-shot modifiers must be consumed by the shared controller.")
hardware_dispatch = ime_source.find(
    "handled = handleSoulKeysEditorCommand(primaryCode, hardwareKeyName);")
hardware_consume = ime_source.find(
    "mSoulKeysInputController.consumeLatchedModifiers();", hardware_dispatch)
if hardware_dispatch < 0 or hardware_consume < hardware_dispatch:
    sys.exit("Hardware keys must consume one-shot modifiers after every dispatch.")
touch_dispatch = ime_source.find(
    "boolean soulKeysCommandHandled = safeHandleSoulKeysEditorCommand(primaryCode);")
touch_consume = ime_source.find(
    "mSoulKeysInputController.consumeLatchedModifiers();", touch_dispatch)
if touch_dispatch < 0 or touch_consume < touch_dispatch:
    sys.exit("Touch keys must consume one-shot modifiers even when unbound.")
touch_end = ime_source.find("final boolean distinctMultiTouch", touch_dispatch)
touch_dispatch_source = ime_source[touch_dispatch:touch_end] if (
    touch_dispatch >= 0 and touch_end > touch_dispatch) else ""
if ("mKeyboardSwitcher.onKey(primaryCode);\n            syncSoulKeysModifiers();"
        not in touch_dispatch_source):
    sys.exit("The touch modifier indicator must be restored from controller state after keyboard dispatch.")
text_start = ime_source.find("public void onText(CharSequence text)")
text_end = ime_source.find("public void onCancel()", text_start + 1)
text_callback = ime_source[text_start:text_end] if text_start >= 0 and text_end > text_start else ""
for marker in (
    "mSoulKeysInputController.noteOtherKeyPressed()",
    "mSoulKeysInputController.consumeLatchedModifiers()",
    "syncSoulKeysModifiers()",
    'if ("vim".equals(mSoulKeysEditorMode) && handleSoulKeysVimText(text))',
    "Character.codePointCount(text, 0, text.length()) == 1",
    "handleSoulKeysEditorCommand(primaryCode)",
    "mKeyboardSwitcher.onKey(primaryCode)",
):
    if marker not in text_callback:
        sys.exit("Text-backed keys must use shared modifier state and consume lifecycle.")
hardware_start = ime_source.find("private boolean handleSoulKeysHardwareKeyDown")
hardware_end = ime_source.find("private boolean handleSoulKeysHardwareKeyUp", hardware_start + 1)
hardware_source = ime_source[hardware_start:hardware_end] if hardware_start >= 0 and hardware_end > hardware_start else ""
if ("mSoulKeysInputController.isControlActive()" not in hardware_source
        or "mSoulKeysInputController.isMetaActive()" not in hardware_source
        or "mSoulKeysInputController.noteOtherKeyPressed()" not in hardware_source
        or "mSoulKeysInputController.consumeLatchedModifiers()" not in hardware_source):
    sys.exit("Hardware command dispatch must use the normalized controller snapshot.")
if ("boolean control = (metaState &" in hardware_source
        or "boolean alt = (metaState &" in hardware_source
        or "boolean meta = (metaState &" in hardware_source):
    sys.exit("Android modifier masks must be normalized at the hardware adapter boundary.")
sync_start = ime_source.find("private void syncSoulKeysModifiers()")
sync_end = ime_source.find("\n    private ", sync_start + 1)
sync_source = ime_source[sync_start:sync_end] if (
    sync_start >= 0 and sync_end > sync_start) else ""
if ("mSoulKeysInputController.isControlActive()" not in sync_source
        or "mSoulKeysInputController.isMetaActive()" not in sync_source
        or "setModCtrl(control)" not in sync_source
        or "setModAlt(meta)" not in sync_source):
    sys.exit("Modifier indicators must be synchronized from the shared controller snapshot.")
if ("mSoulKeysSoftInputAdapter.onPress(" not in ime_source
        or "mSoulKeysSoftInputAdapter.onRelease(" not in ime_source):
    sys.exit("On-screen modifier press and release are not routed through the adapter.")
if ("android.os.SystemClock.uptimeMillis()" not in ime_source
        or "android.view.ViewConfiguration.getDoubleTapTimeout()" not in ime_source):
    sys.exit("Touch modifier timing must use the monotonic clock and platform double-tap timeout.")
if "mSoulKeysInputState" in ime_source:
    sys.exit("Prepared IME must not own a second modifier-state instance.")
if "mSoulKeysEmacsEngine.dispatch(" not in ime_source:
    sys.exit("Generated IME is not using the shared Emacs dispatcher.")

if "SoulKeysCommandResult handleSoulKeysRegion" not in ime_source:
    sys.exit("Region operations must expose execution outcomes.")

if "mSoulKeysEmacsCommandExecutor.execute(" not in ime_source:
    sys.exit("Emacs commands are not routed through the platform-independent executor.")
if "new SoulKeysEmacsCommandExecutor()" not in ime_source:
    sys.exit("The generated IME does not own a session-scoped Emacs command executor.")
if "SoulKeysCommandResult execution" not in ime_source:
    sys.exit("The generated IME is not consuming explicit Emacs execution outcomes.")
if "handleSoulKeysExecutorSearch(" not in ime_source:
    sys.exit("Incremental Emacs search is not routed through the command executor.")
if "mSoulKeysEmacsCommandExecutor.reset()" not in ime_source:
    sys.exit("The Emacs executor is not reset at input-session boundaries.")

if 'if ("vim".equals(mSoulKeysEditorMode))' not in ime_source:
    sys.exit("Vim mode is not routed independently before the Emacs/Readline dispatcher.")
if "mSoulKeysVimCommandExecutor.dispatch(" not in ime_source:
    sys.exit("The generated IME is not dispatching Vim input through its independent executor.")
if "new SoulKeysVimAndroidEditor(" not in ime_source:
    sys.exit("Vim is not using its dedicated Android InputConnection adapter.")
if "mSoulKeysVimCommandExecutor.reset()" not in ime_source:
    sys.exit("The Vim executor is not reset at editor-session boundaries.")
if "finishSoulKeysVimSession();" not in ime_source:
    sys.exit("The Vim editor session is reset without finalizing active Insert/Replace transactions.")
if "private void finishSoulKeysVimSession()" not in ime_source:
    sys.exit("The generated IME is missing its Vim input-session finalization helper.")
if "SoulKeysModeLine.vim(modalState, vimPending)" not in ime_source:
    sys.exit("The keyboard mode line is not rendering Vim's modal state.")
if 'boolean waiting = "vim".equals(mSoulKeysEditorMode)' not in ime_source:
    sys.exit("Physical keyboard input is not routed through Vim mode.")
vim_text_template = (base / "scripts/prepare_source/templates/editor_mode/38_handle_soul_keys_vim_text.javafrag").read_text(encoding="utf-8")
for marker in ("handleSoulKeysVimText(CharSequence input)",
               "SoulKeysVimMotion.nextBoundary(value, offset)",
               "editor.commitText(value)",
               "isBlockInsertActive()",
               "handleSoulKeysVimToken(token)"):
    if marker not in vim_text_template:
        sys.exit("Vim text input path is missing grapheme-aware handling: " + marker)

input_session_source = (
    base / "scripts/prepare_source/editor_input_session.py"
).read_text(encoding="utf-8")
editor_pipeline_source = (
    base / "scripts/prepare_source/editor_mode_pipeline.py"
).read_text(encoding="utf-8")
for forbidden in (
    "SoulKeysTerminalAppPolicy",
    "isTerminalApp(",
    "mSoulKeysTerminalAppSession",
    "mSoulKeysTerminalReadlineAllowed",
    "mSoulKeysTerminalSuggestionsAllowed",
    "nextTerminalAppSession",
    "ALLOW_READLINE_KEY",
    "ALLOW_SUGGESTIONS_KEY",
):
    if forbidden in input_session_source or forbidden in editor_pipeline_source:
        sys.exit("Recognized-app overrides must not change the saved editor engine or suggestions.")
if "SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences)" not in input_session_source:
    sys.exit("Every application must use the editor engine explicitly selected by the user.")

for obsolete_policy_file in (
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalAppPolicy.java",
    "tests/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalAppPolicyTest.java",
):
    if (base / obsolete_policy_file).exists():
        sys.exit("Package-name based terminal app policy must be removed from the branch.")

engine_settings = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java").read_text(encoding="utf-8")
for forbidden in ("Terminal app behaviour", "PAGE_KEYBOARD_TERMINAL_APPS",
                 "SoulKeysTerminalAppPolicy", "ALLOW_READLINE_KEY", "ALLOW_SUGGESTIONS_KEY"):
    if forbidden in engine_settings:
        sys.exit("Settings must not expose package-recognition overrides.")
for marker in ("Standard editing", "Terminal editing (Readline)  ·  default"):
    if marker not in engine_settings:
        sys.exit("Supported editing behaviour is missing from Settings: " + marker)
for hidden_label in ("Emacs editing", "Vim modal editing",
                     "Open Emacs guide", "Open Vim guide"):
    if hidden_label in engine_settings:
        sys.exit("Deferred editor mode is still exposed in Settings: " + hidden_label)
modes_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java").read_text(encoding="utf-8")
if ('if ("emacs".equalsIgnoreCase(value) || "vim".equalsIgnoreCase(value))' not in modes_source
        or "return READLINE;" not in modes_source):
    sys.exit("The generated IME must map saved Emacs/Vim values to Readline.")

vim_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysVimAndroidEditor.java"
if not vim_adapter_path.is_file():
    sys.exit("The dedicated Vim Android editor adapter is missing from prepared sources.")
vim_adapter_source = vim_adapter_path.read_text(encoding="utf-8")
for marker in ("SoulKeysVimEditor.isValid(current)", "getExtractedText(request, 0)",
               "IME_FLAG_NO_PERSONALIZED_LEARNING", "replaceRanges(List<Edit> edits)",
               "rollbackDocument(Snapshot original, String replacement)",
               "restoreSelection(Snapshot snapshot)",
               "if (!isSafeForTextCommands()) return false;"):
    if marker not in vim_adapter_source:
        sys.exit("Vim Android editor adapter is missing required safety/validation logic: " + marker)

if 'mSoulKeysGotoLinePromptActive' not in ime_source or 'goToSoulKeysLine' not in ime_source:
    sys.exit("The M-g g interactive line-navigation command is missing from the generated IME.")

for marker in (
    'soulkeys_preview_font',
    'soulkeys_preview_text_color',
    'soulkeys_preview_background',
    'soulkeys_preview_position',
    'soulkeys_preview_entry_direction',
    'soulkeys_preview_exit_direction',
    'soulkeys_preview_movement_intensity',
    'soulkeys_preview_scale_intensity',
    'soulkeys_preview_hold_visible',
    'soulkeys_preview_max_duration',
    'soulkeys_preview_offset_x',
    'scheduleMaximumPreviewDismiss',
    'soulPreviewShadow',
    'soulkeys_hint_scale',
    'soulkeys_hint_opacity',
    'soulkeys_hint_offset_y',
):
    if marker not in view_source:
        sys.exit(f"Prepared renderer is missing preview/hint support: {marker}")

for marker in (
    "soulkeys_key_shape",
    "soulkeys_key_fill",
    "soulkeys_key_fill_custom_color",
    "soulkeys_key_shadow",
    "soulkeys_key_label_weight",
    "soulkeys_key_label_alignment",
    "soulkeys_key_label_opacity",
    "soulkeys_hint_weight",
    "soulkeys_hint_color",
    "soulkeys_hint_alignment",
    "soulKeyDrawRadius",
    "soulKeyFillMode",
    "soulKeyBaseFillColor",
    "soulKeyShadowPaint",
    "soulConfiguredLabelColor",
    "soulConfiguredHintColor",
):
    if marker not in view_source:
        sys.exit(f"Prepared renderer is missing keyboard appearance support: {marker}")

popup_preview_source = (
    base / "scripts/prepare_source/keyboard_popup_preview.py"
).read_text(encoding="utf-8")
popup_geometry_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPopupGeometry.java"
).read_text(encoding="utf-8")
for marker in (
    "getWindowVisibleDisplayFrame(soulVisibleFrame)",
    "SoulKeysPopupGeometry.resolvePosition(",
    "soulVisibleFrame.left, soulVisibleFrame.top",
    "soulVisibleFrame.right, soulVisibleFrame.bottom",
):
    if marker not in popup_preview_source:
        sys.exit(f"Prepared popup placement is missing visible-window geometry: {marker}")
for marker in (
    "Position resolvePosition(",
    "int localX = centered ? (keyboardWidth - popupWidth) / 2",
    "int localY = (centered ? -popupHeight : keyY - popupHeight) + previewOffsetY",
    "screenX = clamp(",
    "screenY = clamp(",
):
    if marker not in popup_geometry_source:
        sys.exit(f"Shared popup geometry is missing bounded placement behavior: {marker}")
