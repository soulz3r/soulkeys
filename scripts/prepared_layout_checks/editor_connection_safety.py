"""Guarded Android editor-connection boundary checks for generated command paths."""

from .common import *

template_root = base / "scripts/prepare_source/templates/editor_mode"
pipeline = (base / "scripts/prepare_source/editor_mode_pipeline.py").read_text(
    encoding="utf-8")


def has_runtime_guard(source: str) -> bool:
    return ("catch (RuntimeException ignored)" in source
            or "catch (RuntimeException | AbstractMethodError ignored)" in source)


safe_dispatch = (
    template_root / "22f_safe_editor_dispatch.javafrag"
).read_text(encoding="utf-8")
if ("safeHandleSoulKeysEditorCommand(primaryCode)" not in pipeline
        or "return handleSoulKeysEditorCommand(primaryCode);" not in safe_dispatch
        or "catch (RuntimeException | AbstractMethodError failure)" not in safe_dispatch
        or "falling back to the upstream key path" not in safe_dispatch):
    sys.exit("Optional editor-command failures must not escape normal Android key dispatch.")

adapter_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEditorAdapter.java"
adapter = adapter_path.read_text(encoding="utf-8")
for method in (
    "public boolean deleteSurroundingText(",
    "public boolean commitText(",
    "public boolean setSelectionForEditing(",
    "public String selectedText(",
    "public ExtractedText extractedText(",
    "public String textBeforeCursor(",
    "public String textAfterCursor(",
    "public ExtractedText completeText(",
):
    if method not in adapter:
        sys.exit("The guarded editor adapter is missing: " + method)

for operation in (
    "connection.deleteSurroundingText(",
    "connection.commitText(",
    "connection.setSelection(",
    "connection.getSelectedText(",
    "connection.getExtractedText(",
    "connection.getTextBeforeCursor(",
    "connection.getTextAfterCursor(",
    "connection.sendKeyEvent(down)",
    "connection.sendKeyEvent(up)",
):
    if operation not in adapter:
        sys.exit("The guarded adapter no longer owns host access: " + operation)
    offset = adapter.find(operation)
    if not has_runtime_guard(adapter[offset:offset + 1200]):
        sys.exit("Host editor failures must fail closed for: " + operation)

keyboard_model = (base / "scripts/prepare_source/keyboard_model_defaults.py").read_text(
    encoding="utf-8")
if "SoulKeysModeLinePreferenceReader.readStoredPreferences(preferences)" not in keyboard_model:
    sys.exit("Keyboard geometry refresh must not migrate or persist mode-line preferences.")
keyboard_preview = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardPreviewModel.java"
).read_text(encoding="utf-8")
if "SoulKeysModeLinePreferenceReader.readStoredPreferences(preferences)" not in keyboard_preview:
    sys.exit("Keyboard preview configuration must use a pure preference read.")

renderer_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java"
)
renderer = renderer_path.read_text(encoding="utf-8")
for source_name, source in (
    ("keyboard model", keyboard_model),
    ("live mode-line update", (template_root / "31_update_soul_keys_mode_line.javafrag").read_text(encoding="utf-8")),
    ("mode-line renderer", renderer),
    ("keyboard preview", keyboard_preview),
):
    if "SoulKeysModeLinePreferenceReader.fromPreferences(" in source:
        sys.exit(source_name + " must not run preference migration during refresh or drawing.")

preference_reader = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreferenceReader.java"
).read_text(encoding="utf-8")
for key, default in (
    ("RIGHT_POSITION_FORMAT_KEY", "column-only"),
    ("RIGHT_LANGUAGE_STYLE_KEY", "globe-code"),
):
    if ("!preferences.contains(SoulKeysModeLinePresets." + key + ")" not in preference_reader
            or "migration.putString(" not in preference_reader
            or default not in preference_reader):
        sys.exit("The v6 preference migration must fill missing " + key + " without overwriting explicit values.")

profiles = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java").read_text(
    encoding="utf-8")
profile_migration = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineProfileMigration.java"
).read_text(encoding="utf-8")
profile_migration_tests = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java"
).read_text(encoding="utf-8")
for marker in (
    "SoulKeysModeLineProfileMigration.migrate(",
    "migration.rightPositionFormat",
    "migration.rightLanguageStyle",
    "migration.sectionVersion",
):
    if marker not in profiles:
        sys.exit("Saved mode-line profiles must use the shared profile migration helper: " + marker)
for marker in (
    "boolean hasPositionFormat",
    "boolean hasLanguageStyle",
    'storedPositionFormat : "column-only"',
    'storedLanguageStyle : "globe-code"',
    "storedVersion < currentVersion",
):
    if marker not in profile_migration:
        sys.exit("Pure profile migration is missing its compatibility contract: " + marker)
for marker in (
    "legacy profile migration preserves explicit cursor and language choices",
    "legacy profile migration fills missing 0.8.9 mode-line defaults",
    "current profile schema does not rewrite saved user options",
):
    if marker not in profile_migration_tests:
        sys.exit("Saved mode-line profile migration lacks a regression test: " + marker)

for method in ("public boolean supportsUndo()", "public boolean supportsRedo()"):
    offset = adapter.find(method)
    if offset < 0 or not has_runtime_guard(adapter[offset:offset + 500]):
        sys.exit("Optional undo/redo metadata must fail closed when host extras are malformed: " + method)

vim_adapter = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimAndroidEditor.java"
).read_text(encoding="utf-8")
if ("private IBinder optionalExtraBinder(String key)" not in vim_adapter
        or "catch (RuntimeException ignored)" not in vim_adapter
        or "return optionalExtraBinder(key);" in vim_adapter
        or vim_adapter.count("editorInfo.extras.getBinder(") != 1
        or "optionalExtraBinder(SoulKeysVimViewportBridge.EXTRA_KEY)" not in vim_adapter
        or "optionalExtraBinder(SoulKeysVimSemanticBridge.EXTRA_KEY)" not in vim_adapter):
    sys.exit("Optional Vim bridge extras must use a non-recursive guarded binder lookup.")

safe_templates = (
    "02_apply_soul_keys_edit.javafrag",
    "04_get_soul_keys_cursor_offset.javafrag",
    "06_get_soul_keys_marked_text.javafrag",
    "07_handle_soul_keys_region.javafrag",
    "09_handle_soul_keys_region_case.javafrag",
    "10_clear_soul_keys_search.javafrag",
    "12_update_soul_keys_search.javafrag",
    "22a_editor_navigation.javafrag",
    "22b_editor_text_edits.javafrag",
    "22c_editor_word_operations.javafrag",
    "22d_editor_buffer_operations.javafrag",
    "22e_editor_region_operations.javafrag",
    "22_handle_soul_keys_editor_command.javafrag",
    "26_move_soul_keys_cursor_with_selection.javafrag",
    "28_go_to_soul_keys_line.javafrag",
)
unsafe_calls = (
    "ic.deleteSurroundingText(",
    "ic.commitText(",
    "ic.setSelection(",
    "ic.getSelectedText(",
    "ic.getExtractedText(",
    "ic.getTextBeforeCursor(",
    "ic.getTextAfterCursor(",
)
for name in safe_templates:
    source = (template_root / name).read_text(encoding="utf-8")
    for call in unsafe_calls:
        if call in source:
            sys.exit(f"{name} bypasses the guarded editor adapter: {call}")
    if ("SoulKeysEditorAdapter adapter" not in source
            and "SoulKeysEditorAdapter editorAdapter" not in source):
        sys.exit(f"{name} must use the guarded editor adapter.")

raw_host_operations = (
    "deleteSurroundingText",
    "commitText",
    "setSelection",
    "getSelectedText",
    "getExtractedText",
    "getTextBeforeCursor",
    "getTextAfterCursor",
    "sendKeyEvent",
    "beginBatchEdit",
    "endBatchEdit",
    "performPrivateCommand",
)
for fragment_path in sorted(template_root.glob("*.javafrag")):
    fragment = fragment_path.read_text(encoding="utf-8")
    calls = []
    for receiver in ("ic", "connection"):
        for operation in raw_host_operations:
            marker = receiver + "." + operation + "("
            if marker in fragment:
                calls.append(marker)
    if not calls:
        continue
    if fragment_path.name == "20_report_soul_keys_guide_practice_command.javafrag":
        if calls != ["connection.performPrivateCommand("] or (
                "catch (RuntimeException ignored)" not in fragment):
            sys.exit("Guide reporting must remain the only optional raw host command: "
                     + ", ".join(calls))
        continue
    if fragment_path.name == "30_is_soul_keys_language_control_hit.javafrag":
        if any(call not in (
                "connection.beginBatchEdit(", "connection.endBatchEdit(")
                for call in calls):
            sys.exit("Suggestion input must use the guarded adapter for host operations: "
                     + ", ".join(calls))
        for call in calls:
            offset = fragment.find(call)
            if not has_runtime_guard(fragment[offset:offset + 700]):
                sys.exit("Optional suggestion batch edits must fail closed: " + call)
        continue
    sys.exit(fragment_path.name + " bypasses the guarded editor adapter: "
             + ", ".join(calls))

suggestion_presentation = (
    base / "scripts/prepare_source/suggestion_presentation.py"
).read_text(encoding="utf-8")
for marker in (
    "private boolean pickSuggestion(CharSequence suggestion, boolean correcting)",
    "if (ic == null || !editorAdapter.mayReadText()) return false;",
    "if (!editorAdapter.commitText(suggestion, 1)) return false;",
    "return true;",
):
    if marker not in suggestion_presentation:
        sys.exit("Upstream suggestion acceptance must require a successful guarded commit: " + marker)
pick_start = suggestion_presentation.find("private boolean pickSuggestion(")
pick_block = suggestion_presentation[pick_start:]
if not (pick_block.find("if (!editorAdapter.commitText(suggestion, 1)) return false;")
        < pick_block.find("mPredicting = false;")):
    sys.exit("Suggestion state must not advance before the editor confirms the commit.")

suggestions = (template_root / "30_is_soul_keys_language_control_hit.javafrag").read_text(
    encoding="utf-8")
suggestion_context = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionContext.java"
).read_text(encoding="utf-8")
if "static boolean endsAtSentenceBoundary(" not in suggestion_context:
    sys.exit("Next-word prediction must expose sentence-boundary detection.")
if suggestions.count("SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(") < 2:
    sys.exit("Next-word suggestions and acceptance must both reject sentence-ending contexts.")

for marker in (
    "adapter.textBeforeCursor(",
    "editorAdapter.textBeforeCursor(",
    "if (!editorAdapter.mayReadText()) return false;",
    "if (batchStarted)",
    "finally {",
):
    if marker not in suggestions:
        sys.exit("Suggestion input must fail closed around host editors: " + marker)
if not has_runtime_guard(suggestions):
    sys.exit("Suggestion input must fail closed around host editors.")
for unsafe in ("connection.getTextBeforeCursor(", "connection.getTextAfterCursor("):
    if unsafe in suggestions:
        sys.exit("Suggestions must not read host text outside SoulKeysEditorAdapter: " + unsafe)

manual_accept = suggestions.find(
    "private boolean executeSoulKeysModeLineSuggestion(int index)")
manual_accept_body = suggestions[manual_accept:suggestions.find(
    "private boolean executeSoulKeysModeLineSuggestionInternal(int index)", manual_accept)]
if (manual_accept < 0
        or "return executeSoulKeysModeLineSuggestionInternal(index);" not in manual_accept_body
        or not has_runtime_guard(manual_accept_body)):
    sys.exit("Manual suggestion acceptance must fail closed when the upstream editor path throws.")
internal_accept = suggestions[suggestions.find(
    "private boolean executeSoulKeysModeLineSuggestionInternal(int index)"):]
if ("pickSuggestionManually(index, suggestions[index]);" not in internal_accept
        or "mSoulKeysSuggestionHistory.remember(suggestions[index]);" not in internal_accept):
    sys.exit("Manual word suggestions must retain the normal acceptance and history path.")

synthetic_dispatch = internal_accept[internal_accept.find("boolean handled = false;"):]
synthetic_dispatch = synthetic_dispatch[:synthetic_dispatch.find("return handled;")]
if (not has_runtime_guard(synthetic_dispatch)
        or "finally {" not in synthetic_dispatch
        or "mSoulKeysSoftInputAdapter.onRelease(" not in synthetic_dispatch
        or "consumeLatchedModifiers()" not in synthetic_dispatch):
    sys.exit("Synthetic Ctrl/Alt command hints must release modifiers even when dispatch fails.")

next_words_call = "nextWords = mSuggest.getNextWordSuggestions(previousWord, 2)"
next_words_offset = suggestions.find(next_words_call)
if (next_words_offset < 0
        or not has_runtime_guard(suggestions[next_words_offset:next_words_offset + 350])):
    sys.exit("Dictionary next-word failures must not escape a typing callback.")
if ("A dictionary learning failure must not undo accepted text." not in suggestions
        or "if (connection == null || !editorAdapter.mayReadText()) return false;" not in suggestions
        or "private boolean acceptSoulKeysNextWordSuggestion(" not in suggestions
        or "if (!pickSuggestion(suggestion, correcting)) return false;" not in suggestions):
    sys.exit("Next-word acceptance must honor privacy and require a successful editor commit.")
accept_offset = suggestions.find("private boolean acceptSoulKeysNextWordSuggestion(")
accept_block = suggestions[accept_offset:suggestions.find(
    "private int getSoulKeysModeLineSuggestionIndex(", accept_offset)]
if not (accept_block.find("pickSuggestion(suggestion, correcting)")
        < accept_block.find("mUserBigramDictionary.addBigrams(")):
    sys.exit("Next-word bigrams must be recorded only after the normal acceptance path.")
execute_offset = suggestions.find("private boolean executeSoulKeysModeLineSuggestion(")
execute_block = suggestions[execute_offset:]
if not (execute_block.find("if (!acceptSoulKeysNextWordSuggestion(")
        < execute_block.find("mSoulKeysSuggestionHistory.remember(suggestions[index])")):
    sys.exit("Suggestion history must be recorded only after acceptance succeeds.")

if not (execute_block.find("pickSuggestionManually(index, suggestions[index])")
        < execute_block.rfind("mSoulKeysSuggestionHistory.remember(suggestions[index])")):
    sys.exit("Manual candidate history must be recorded only after acceptance is dispatched.")

mode_line_refresh = (
    template_root / "31_update_soul_keys_mode_line.javafrag"
).read_text(encoding="utf-8")
refresh_start = mode_line_refresh.find("public void updateSoulKeysModeLine()")
refresh_block = mode_line_refresh[refresh_start:refresh_start + 500]
if (refresh_start < 0
        or not (refresh_block.find("if (mKeyboardSwitcher == null) return;")
                < refresh_block.find("mKeyboardSwitcher.getInputView()"))):
    sys.exit("Mode-line refresh must tolerate keyboard-switcher teardown at its own entry point.")

modifier_sync = (
    template_root / "15_sync_soul_keys_modifiers.javafrag"
).read_text(encoding="utf-8")
if not (modifier_sync.find(
        "if (mKeyboardSwitcher == null || mKeyboardSwitcher.getInputView() == null) return;")
        < modifier_sync.find("mKeyboardSwitcher.getInputView()")):
    sys.exit("Modifier synchronization must tolerate an unavailable keyboard view.")

for marker in (
    'soft_press_new = """',
    'soft_release_new = """',
    'soft_cancel_new = """'):
    if marker not in pipeline:
        sys.exit("Input callback replacement is missing: " + marker)
press_callback = pipeline.split('soft_press_new = """', 1)[1].split('"""', 1)[0]
release_callback = pipeline.split('soft_release_new = """', 1)[1].split('"""', 1)[0]
cancel_callback = pipeline.split('soft_cancel_new = """', 1)[1].split('"""', 1)[0]
if ("pressedInputView = mKeyboardSwitcher == null" not in press_callback
        or "if (pressedInputView == null || pressedInputView.getKeyboard() == null) return;"
                not in press_callback):
    sys.exit("Key press must not dereference a detached keyboard view.")
if not (release_callback.find(
        "if (mKeyboardSwitcher == null || releasedInputView == null")
        < release_callback.find("mKeyboardSwitcher.hasDistinctMultitouch()")):
    sys.exit("Key release must stop safely when its keyboard view has detached.")
if "releasedKeyboard == null" not in release_callback:
    sys.exit("Key release must guard a replaced keyboard model.")
if ("if (mKeyboardSwitcher != null) mKeyboardSwitcher.onCancelInput();" not in cancel_callback
        or "clearSoulKeysModeLineSuggestionPresses();" not in cancel_callback):
    sys.exit("Touch cancellation must clear suggestion press state and tolerate an unavailable keyboard switcher.")

pointer_tracker = (base / "scripts/prepare_source/pointer_tracker.py").read_text(
    encoding="utf-8")
release_replacements = pointer_tracker.split('    up_replacement = """')
if len(release_replacements) != 2:
    sys.exit("Pointer release must have exactly one replacement block.")
release_callback = release_replacements[1].split('"""', 1)[0]
snapshot_position = release_callback.find("onKeyReleaseSnapshot(")
dispatch_position = release_callback.find("detectAndSendKey(")
release_position = release_callback.find("onKeyReleasePosition(")
if not (0 <= snapshot_position < dispatch_position < release_position):
    sys.exit("Suggestion press snapshots must be captured before key dispatch and released afterward.")

for marker in (
        "if (mKeyboardSwitcher != null) mKeyboardSwitcher.onKey(primaryCode);",
        "if (mKeyboardSwitcher != null) mKeyboardSwitcher.setCtrlIndicator(val);",
        "if (mKeyboardSwitcher != null) mKeyboardSwitcher.setAltIndicator(val);"):
    if marker not in pipeline:
        sys.exit("Text-backed input and modifier updates must tolerate keyboard teardown: " + marker)
on_key_callback = pipeline[pipeline.find("onkey_body_new = "):]
if ("activeInputView = mKeyboardSwitcher == null" not in on_key_callback
        or "if (activeInputView == null || activeInputView.getKeyboard() == null)" not in on_key_callback):
    sys.exit("Normal key dispatch must reject detached keyboard views.")

if "if (suggestionIndex >= 0" not in pipeline or not (
        pipeline.find("executeSoulKeysModeLineSuggestion(suggestionIndex))")
        < pipeline.find("animateSoulKeysSuggestionAcceptance(suggestionIndex)")):
    sys.exit("Accepted-slot feedback must animate only after suggestion execution succeeds.")


on_key_start = pipeline.find("    onkey_body_new = ")
if on_key_start < 0:
    sys.exit("Generated key dispatch replacement is missing.")
on_key_block = pipeline[on_key_start:pipeline.find('"""', pipeline.find('"""', on_key_start) + 3)]
if ("activeInputView = mKeyboardSwitcher == null" not in on_key_block
        or "if (activeInputView == null || activeInputView.getKeyboard() == null)" not in on_key_block):
    sys.exit("Normal key dispatch must stop safely when the keyboard view has detached.")

practice = (template_root / "20_report_soul_keys_guide_practice_command.javafrag").read_text(
    encoding="utf-8")
if ("connection.performPrivateCommand(" not in practice
        or "catch (RuntimeException ignored)" not in practice):
    sys.exit("Optional guide-practice callbacks must not interrupt text input.")

if 'soft_release_new = """' not in pipeline:
    sys.exit("Key release must define a replacement callback.")
release_block = pipeline.split('soft_release_new = """', 1)[1].split('"""', 1)[0]
if ("releasedInputView = mKeyboardSwitcher == null" not in release_block
        or "releasedKeyboard instanceof LatinKeyboard" not in release_block
        or "mKeyboardSwitcher.getInputView().getKeyboard()" in release_block):
    sys.exit("Key release must tolerate a detached or replaced keyboard view.")

navigation = (template_root / "27_move_soul_keys_cursor.javafrag").read_text(
    encoding="utf-8")
if ("sendDownUpKeyEvents(actualCode)" not in navigation
        or "catch (RuntimeException ignored)" not in navigation):
    sys.exit("Host navigation failures must not escape the IME callback.")

print("[OK] Guarded editor-connection contracts are consistent.")


for marker in (
        "forwardTerminalChord(",
        "boolean control, boolean meta, String keyName, boolean terminalAppPassThrough",
        "if (isTerminalOwned()) {",
        "return connection.commitText(sequence, 1);",
        "if (!terminalAppPassThrough) return false;",
        "KeyEvent.KEYCODE_A + value - 'A'",
        "KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON",
        "KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON",
        "connection.sendKeyEvent(down)",
        "connection.sendKeyEvent(up)"):
    if marker not in adapter:
        sys.exit("Detected terminal apps must forward Ctrl/Alt as host key events: " + marker)


for marker in (
        "KeyEvent.KEYCODE_A + value - 'a'",
        "KeyEvent.KEYCODE_MINUS",
        "KeyEvent.KEYCODE_LEFT_BRACKET",
        "KeyEvent.KEYCODE_SEMICOLON",
        "KeyEvent.KEYCODE_APOSTROPHE",
        "KeyEvent.KEYCODE_COMMA",
        "KeyEvent.KEYCODE_PERIOD",
        "KeyEvent.KEYCODE_SLASH",
        "KeyEvent.KEYCODE_GRAVE",
        "KeyEvent.KEYCODE_DPAD_LEFT",
        "KeyEvent.KEYCODE_PAGE_UP",
        "KeyEvent.KEYCODE_F1 + functionNumber - 1",
        "KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON"):
    if marker not in adapter:
        sys.exit("Terminal app key forwarding must map printable, shifted and navigation keys: " + marker)
