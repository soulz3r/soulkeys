"""readline editor prepared-source checks."""

from .common import *


readline_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java"
if not readline_path.is_file():
    sys.exit("Missing prepared Unicode-safe Readline operations.")
readline_source = readline_path.read_text(encoding="utf-8")
for marker in (
    "hasCompleteLineBefore",
    "hasCompleteLineAfter",
    "hasCompleteWordBefore",
    "hasCompleteWordAfter",
    "hasCompleteWhitespaceWordBefore",
    "hasCompleteWhitespaceWordAfter",
):
    if marker not in readline_source:
        sys.exit(f"Readline text-window guard is missing: {marker}")

window_guards = (
    ('if ("beginning-of-line".equals(command))', "hasCompleteLineBefore(before, 2048)"),
    ('if ("end-of-line".equals(command))', "hasCompleteLineAfter(after, 2048)"),
    ('if ("backward-kill-word".equals(command))', "SoulKeysReadline.deleteWordsBefore(before, argument, 2048)"),
    ('if ("kill-word".equals(command))', "SoulKeysReadline.deleteWordsAfter(after, argument, 2048)"),
    ('if ("backward-word".equals(command))', "hasCompleteWordBefore(remaining, remainingWindow)"),
    ('if ("forward-word".equals(command))', "hasCompleteWordAfter(remaining, remainingWindow)"),
    ('if ("transpose-words".equals(command))', "hasCompleteWordBefore(before, 2048)"),
)
for command_marker, guard_marker in window_guards:
    branch = ime_source.find(command_marker)
    if branch < 0 or guard_marker not in ime_source[branch:branch + 1400]:
        sys.exit(f"Surrounding-text truncation guard is missing for {command_marker}")

readline_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java"
readline_source = readline_path.read_text(encoding="utf-8")
for helper_name in (
        "SoulKeysReadlineNavigation.java",
        "SoulKeysReadlineEditing.java",
        "SoulKeysReadlineSearch.java"):
    helper_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard" / helper_name
    readline_source += "\n" + helper_path.read_text(encoding="utf-8")
for marker in (
    "charsToKillLineAfter",
    "charsToKillLineBefore",
    "hasCompleteLineAfter(tail, remainingWindow)",
    "hasCompleteLineBefore(head, remainingWindow)",
    "lineTerminatorWidthAfter",
    "lineTerminatorWidthBefore",
    "deleteCodePointsBefore",
    "deleteCodePointsAfter",
    "deleteWhitespaceWordsBefore",
    "deleteWordsBefore",
    "killToLineStart",
    "deleteIndentation",
    "paragraphRegion",
):
    if marker not in readline_source:
        sys.exit(f"Numeric Emacs kill-line boundary support is missing: {marker}")

editing_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineEditing.java"
editing_source = editing_path.read_text(encoding="utf-8")
word_edit_guards = (
    ("static Edit deleteWhitespaceWordsBefore(", "hasCompleteWhitespaceWordBefore(remaining, remainingWindow)"),
    ("static Edit deleteWhitespaceWordsAfter(", "hasCompleteWhitespaceWordAfter(remaining, remainingWindow)"),
    ("static Edit deleteWordsBefore(", "hasCompleteWordBefore(remaining, remainingWindow)"),
    ("static Edit deleteWordsAfter(", "hasCompleteWordAfter(remaining, remainingWindow)"),
)
for method_marker, guard_marker in word_edit_guards:
    method = editing_source.find(method_marker)
    if method < 0 or guard_marker not in editing_source[method:method + 2400]:
        sys.exit(f"Shared word edit implementation is missing its complete-window guard: {method_marker}")
if "SoulKeysReadline.killLineAfter(after, argument, 2048)" not in ime_source:
    sys.exit("Positive numeric C-k does not use the shared bounded line edit plan.")
if "SoulKeysReadline.killLineBefore(before, argument, 2048)" not in ime_source:
    sys.exit("Negative numeric C-k does not use the shared bounded line edit plan.")
if "charsToKillLineAfter(value, lineCount, maximumCharacters)" not in readline_source:
    sys.exit("Positive numeric C-k edit plan must use the bounded line calculation.")
if "charsToKillLineBefore(value, lineCount, maximumCharacters)" not in readline_source:
    sys.exit("Negative numeric C-k edit plan must use the bounded line calculation.")

region_branch = ime_source.find('if ("copy-region".equals(command) || "kill-region".equals(command))')
if region_branch < 0 or "handleSoulKeysRegion(ic," not in ime_source[
        region_branch:region_branch + 300]:
    sys.exit("Copy/kill-region must use the partial-snapshot-compatible region handler.")
region_handler = ime_source.find("private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill)")
if region_handler < 0:
    sys.exit("Missing the result-based InputConnection region handler.")
region_handler_source = ime_source[region_handler:region_handler + 5200]
for marker in (
    "adapter.selectedText()",
    "getSoulKeysActiveRegion(point)",
    "getSoulKeysMarkedText(ic, region, point)",
    "mLastSelectionStart != mLastSelectionEnd",
    "adapter.setSelectionForEditing(start, end)",
    'adapter.commitText("", 1)',
    "SoulKeysCommandResult.EXECUTED",
    "SoulKeysCommandResult.NO_OP",
    "SoulKeysCommandResult.UNSUPPORTED",
    "SoulKeysCommandResult.FAILED",
    "if (!adapter.mayReadText())",
    "mSoulKeysMark = -1;",
):
    if marker not in region_handler_source:
        sys.exit(f"Region handler is missing cross-editor compatibility: {marker}")
active_region = ime_source.find("private SoulKeysReadline.Region getSoulKeysActiveRegion(int point)")
if active_region < 0 or "resolveAbsoluteRegion(mSoulKeysMark, point)" not in ime_source[
        active_region:active_region + 700]:
    sys.exit("Region handling must support both stored marks and native Android selections.")
exchange_branch = ime_source.find('if ("exchange-point-and-mark".equals(command))')
if exchange_branch < 0 or "adapter.setSelectionForEditing(point, mSoulKeysMark)" not in ime_source[
        exchange_branch:exchange_branch + 500]:
    sys.exit("Exchange-point-and-mark must swap the active point and stored mark.")

editor_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysEditorAdapter.java"
if not editor_adapter_path.is_file():
    sys.exit("Missing the Android host editor adapter.")
editor_adapter = editor_adapter_path.read_text(encoding="utf-8")
for marker in (
    "isTerminalOwned",
    "isSensitive",
    "isPasswordField",
    "editorInfo != null",
    "mayReadText",
    "textBeforeCursor",
    "textAfterCursor",
    "completeText",
    "forwardTerminalChord",
    "EXTRA_SUPPORTS_UNDO",
    "EXTRA_SUPPORTS_REDO",
    "supportsUndo",
    "supportsRedo",
    "performUndo",
    "performRedo",
    "sendControlKey",
    "SoulKeysTerminalForwarder.encode",
):
    if marker not in editor_adapter:
        sys.exit(f"Android host editor adapter is missing capability handling: {marker}")

for marker in (
    "if (handleSoulKeysHardwareKeyDown(keyCode, event)) return true;",
    "if (handleSoulKeysHardwareKeyUp(keyCode)) return true;",
    "boolean control = mSoulKeysInputController.isControlActive();",
    "boolean alt = mSoulKeysInputController.isMetaActive();",
    "if (!control && !alt && !waiting)",
    "mSoulKeysInputController.noteOtherKeyPressed();",
    "mSoulKeysInputController.consumeLatchedModifiers();",
    "syncSoulKeysModifiers();",
    "mSoulKeysConsumedHardwareKeys.add(keyCode);",
):
    if marker not in ime_source:
        sys.exit(f"Hardware Emacs modifier normalization is missing: {marker}")

if "if (editorAdapter.isPasswordField() && !terminalOwned)" not in ime_source:
    sys.exit("Password fields must remain a hard boundary for Emacs commands.")
if "textRestricted ? \"\" : editorAdapter.textBeforeCursor(2048)" not in ime_source:
    sys.exit("No-personalized-learning fields must not read surrounding text.")

forward_word_branch = ime_source.find('if ("forward-word".equals(command))')
if forward_word_branch < 0 or "nextWordEnd(remaining)" not in ime_source[forward_word_branch:forward_word_branch + 1400]:
    sys.exit("Forward-word must land at the end of the next word.")

kill_word_branch = ime_source.find('if ("kill-word".equals(command))')
if kill_word_branch < 0 or "SoulKeysReadline.deleteWordsAfter(after, argument, 2048)" not in ime_source[
        kill_word_branch:kill_word_branch + 700]:
    sys.exit("Kill-word must use the shared, bounded editor-operation helper.")
kill_word_operation = editing_source.find("static Edit deleteWordsAfter(")
if kill_word_operation < 0 or "nextWordEnd(remaining)" not in editing_source[
        kill_word_operation:kill_word_operation + 1800]:
    sys.exit("Kill-word must stop at the end of the next word without consuming trailing whitespace.")

emacs_engine_test_path = base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsEngineFoundationTest.java"
editor_operations_test_path = base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysEditorOperationsTest.java"
input_controller_test_path = base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysInputControllerTest.java"
for test_path in (emacs_engine_test_path, editor_operations_test_path, input_controller_test_path):
    if not test_path.is_file():
        sys.exit(f"Missing focused host-JVM regression suite: {test_path.name}")

emacs_engine_test_source = emacs_engine_test_path.read_text(encoding="utf-8")
if "assertAllBindingsDispatch" not in emacs_engine_test_source:
    sys.exit("Host-JVM suite must dispatch every built-in Emacs binding.")

editor_operations_test_source = editor_operations_test_path.read_text(encoding="utf-8")
for marker in (
    "testEditorOperations()",
    "SoulKeysReadline.deleteIndentation(",
    "SoulKeysReadline.paragraphRegion(",
    "SoulKeysReadline.beginningOfSentence(sentenceBefore)",
    "SoulKeysReadline.endOfSentence(sentenceAfter)",
    "sentenceBefore.codePointCount(sentenceStart, sentenceBefore.length())",
    "sentenceAfter.codePointCount(0, sentenceEnd)",
):
    if marker not in editor_operations_test_source:
        sys.exit(f"Host-JVM editor-operation coverage is missing: {marker}")

input_controller_test_source = input_controller_test_path.read_text(encoding="utf-8")
for marker in (
    "slow second Ctrl tap",
    "slow second Alt tap",
    "quick second Ctrl key-down must expose the persistent lock state",
    "a quick second Alt tap must expose the persistent lock state",
    "tapping locked Ctrl must clear its persistent lock state",
    "tapping locked Alt must clear its persistent lock state",
    "isControlLocked()",
    "isMetaLocked()",
    "a double-tapped soft Ctrl modifier must expose its lock state",
    "tapping the locked soft Ctrl key must clear its lock state",
    "consumed Ctrl tap must not count toward a later double tap",
    "using a one-shot Ctrl latch for a held chord must consume it on release",
    "using a one-shot Alt latch for a held chord must consume it on release",
    "a locked Ctrl modifier must remain locked after a held chord",
    "a locked Alt modifier must remain locked after a held chord",
    "pointer cancellation must preserve deliberate Ctrl and Alt locks",
    "locked modifiers preserved through cancellation must still unlock on tap",
    "pointer cancellation must clear one-shot modifiers without locks",
    "pointer cancellation must release physically held soft modifiers",
):
    if marker not in input_controller_test_source:
        sys.exit(f"Normalized input-controller regression coverage is missing: {marker}")

unbound_command_branch = ime_source.find(
    "dispatch.status == SoulKeysEmacsEngine.Status.UNBOUND_SEQUENCE")
disabled_command_branch = ime_source.find(
    "dispatch.status == SoulKeysEmacsEngine.Status.DISABLED", unbound_command_branch)
if unbound_command_branch < 0 or disabled_command_branch < unbound_command_branch:
    sys.exit("Explicitly disabled bindings and unbound prefix sequences must be consumed by the shared dispatcher.")

handler_start = ime_source.find("private boolean handleSoulKeysEditorCommand")
password_policy_guard = ime_source.find(
    "if (editorAdapter.isPasswordField() && !terminalOwned)", handler_start)
text_policy_guard = ime_source.find(
    "boolean textRestricted = !terminalOwned && !editorAdapter.mayReadText()", handler_start)
search_state_branch = ime_source.find("if (mSoulKeysSearchActive) {", handler_start)
region_handler_start = ime_source.find(
    "private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill)")
restricted_region_guard = ime_source.find(
    "if (!adapter.mayReadText())", region_handler_start)
if (handler_start < 0 or password_policy_guard < handler_start
        or text_policy_guard < password_policy_guard
        or search_state_branch < text_policy_guard
        or restricted_region_guard < 0):
    sys.exit("Editor commands must block password fields and gate all text reads before editor operations.")

cursor_helper = ime_source.find("private int getSoulKeysCursorOffset(InputConnection ic)")
cursor_read = ime_source.find("adapter.extractedText()", cursor_helper)
cursor_privacy_guard = ime_source.find("if (!adapter.mayReadText())", cursor_helper)
if (cursor_helper < 0 or cursor_privacy_guard < cursor_helper
        or cursor_read < cursor_privacy_guard):
    sys.exit("Cursor lookup must use cached offsets instead of reading restricted editor text.")

before_text_read = ime_source.find(
    'final String before = textRestricted ? "" : editorAdapter.textBeforeCursor(2048)',
    handler_start)
after_text_read = ime_source.find(
    'final String after = textRestricted ? "" : editorAdapter.textAfterCursor(2048)',
    handler_start)
if before_text_read < text_policy_guard or after_text_read < text_policy_guard:
    sys.exit("Surrounding text must never be requested when the host disallows text access.")

terminal_branch = ime_source.find("if (terminalOwned)")
terminal_forward = ime_source.find("forwardTerminalChord", terminal_branch)
text_read = ime_source.find("textBeforeCursor", terminal_branch)
if terminal_branch < 0 or terminal_forward < terminal_branch or text_read < terminal_forward:
    sys.exit("Terminal chords must be forwarded before any surrounding-text read.")

sequence_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysKeySequence.java"
if not sequence_path.is_file():
    sys.exit("Missing the testable multi-key sequence state machine.")
sequence_source = sequence_path.read_text(encoding="utf-8")
for marker in ("hasPending", "candidate", "begin", "expire", "cancel", "clear"):
    if marker not in sequence_source:
        sys.exit(f"Multi-key sequence state is missing: {marker}")

keymap_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
keymap_store = keymap_store_path.read_text(encoding="utf-8")
for marker in ("bindingConflict", "resetToPreset", "captureProfile", "applyProfile"):
    if marker not in keymap_store:
        sys.exit(f"Keymap persistence is missing: {marker}")

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
for marker in ("SoulKeysKeymapStore.PREFERENCES_KEY", "SoulKeysKeymapStore.PROFILE_MAP_KEY"):
    if marker not in backup_source:
        sys.exit(f"Keymap backup/restore is missing: {marker}")

pointer_tracker_path = base / "build/work/java/org/pocketworkstation/pckeyboard/PointerTracker.java"
if not pointer_tracker_path.is_file():
    sys.exit("Missing prepared keyboard pointer tracker.")
pointer_tracker_source = pointer_tracker_path.read_text(encoding="utf-8")
cancel_start = pointer_tracker_source.find("public void onCancelEvent(")
if (cancel_start < 0 or "mListener.onCancel();" not in pointer_tracker_source[
        cancel_start:cancel_start + 1000]):
    sys.exit("Pointer cancellation must reach LatinIME to clear modifier state.")

ime_cancel_start = ime_source.find("public void onCancel()")
ime_cancel_end = ime_source.find("\n    private ", ime_cancel_start + 1)
ime_cancel_source = ime_source[ime_cancel_start:ime_cancel_end] if (
    ime_cancel_start >= 0 and ime_cancel_end > ime_cancel_start) else ""
if "mSoulKeysSoftInputAdapter.cancel();" not in ime_cancel_source:
    sys.exit("Touch cancellation must clear transient modifiers through the shared controller.")
if "mSoulKeysInputController.resetSession();" in ime_cancel_source:
    sys.exit("Pointer cancellation must not reset the complete input session.")

finish_input_start = ime_source.find("public void onFinishInput()")
finish_input_end = ime_source.find("\n    public void onFinishInputView", finish_input_start + 1)
finish_input_source = ime_source[finish_input_start:finish_input_end] if (
    finish_input_start >= 0 and finish_input_end > finish_input_start) else ""
if ("mSoulKeysInputController.resetSession();" not in finish_input_source
        or "syncSoulKeysModifiers();" not in finish_input_source):
    sys.exit("Finishing the editor input must reset held and latched controller state.")

finish_view_start = ime_source.find("public void onFinishInputView(boolean finishingInput)")
finish_view_end = ime_source.find("\n    public ", finish_view_start + 1)
finish_view_source = ime_source[finish_view_start:finish_view_end] if (
    finish_view_start >= 0 and finish_view_end > finish_view_start) else ""
if ("mSoulKeysInputController.resetSession();" not in finish_view_source
        or "syncSoulKeysModifiers();" not in finish_view_source):
    sys.exit("Dismissing the keyboard view must reset held and latched controller state.")

shift_ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not shift_ime_path.is_file():
    sys.exit("Missing prepared input-method Shift handler.")
shift_ime_source = shift_ime_path.read_text(encoding="utf-8")
for marker in (
    "SoulKeysShiftState.afterEditorUpdate",
    "SoulKeysShiftState.stateWhilePressed",
    "SoulKeysShiftState.nextTapState",
    "ViewConfiguration.getDoubleTapTimeout()",
    "mSoulKeysLastShiftTapTime",
    "mSoulKeysShiftPressTime",
):
    if marker not in shift_ime_source:
        sys.exit(f"Prepared Shift behavior is missing: {marker}")
if "nextShiftState(" in shift_ime_source or "getCapsOrShiftLockState()" in shift_ime_source:
    sys.exit("Legacy un-timed Shift state cycling is still present.")

for marker in (
    "configureSoulKeysImeNavigationBar",
    "if (Build.VERSION.SDK_INT < 29) return;",
    "applySoulKeysImeGesturePadding()",
    "WindowInsets.Type.captionBar()",
    "WindowInsets.Type.navigationBars()",
    "BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE",
    "View.SYSTEM_UI_FLAG_HIDE_NAVIGATION",
    "View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY",
    "View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION",
    "imeDecor.setSystemUiVisibility(layoutFlags",
):
    if marker not in ime_source:
        sys.exit(f"Prepared IME is missing Android navigation-bar handling: {marker}")

for marker in (
    "createSoulKeysInputRoot",
    "mSoulKeysSwitcherButtonRequestedVisible",
    "switcherBar",
    "onCustomImeSwitcherButtonRequestedVisible",
    "setSoulKeysInputView",
):
    if marker in ime_source:
        sys.exit(f"Prepared IME unexpectedly recreates a navigation control: {marker}")

if ime_source.count("configureSoulKeysImeNavigationBar();") < 2:
    sys.exit("Prepared IME does not reapply navigation-bar hiding when shown.")

switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
if not switcher_path.is_file():
    sys.exit("Missing prepared keyboard switcher.")
switcher_source = switcher_path.read_text(encoding="utf-8")
if "setSoulKeysInputView" in switcher_source:
    sys.exit("KeyboardSwitcher references a removed SoulKeys input-view wrapper.")
if "mInputMethodService.setInputView(mInputView);" not in switcher_source:
    sys.exit("KeyboardSwitcher does not attach its input view directly.")

keyboard_profile_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyboardProfilePages.java"
keyboard_profile_source = keyboard_profile_path.read_text(encoding="utf-8")
for marker in ("KEYBINDINGS", "addKeybindingEditor", "promptForKeyBinding"):
    if marker not in keyboard_profile_source:
        sys.exit(f"Settings keyboard/profile page is missing custom keybinding support: {marker}")
