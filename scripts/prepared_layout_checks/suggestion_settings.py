"""Suggestion component Settings, reset and persistence checks."""

from .common import *

settings_mode_line = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
).read_text(encoding="utf-8")
settings_activity = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")
settings_controls = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsControls.java"
).read_text(encoding="utf-8")
profile_store = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
).read_text(encoding="utf-8")
backup = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
).read_text(encoding="utf-8")
presets = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePresets.java"
).read_text(encoding="utf-8")
suggestion_presentation = (
    base / "scripts/prepare_source/suggestion_presentation.py"
).read_text(encoding="utf-8")
suggestion_engine = (
    base / "scripts/prepare_source/suggestion_engine.py"
).read_text(encoding="utf-8")
suggestion_tests = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java"
).read_text(encoding="utf-8")

# The project ships a real offline English dictionary instead of the upstream
# 34-byte "Android" sample; the matching native engine must keep locale packs usable.
bundled_dictionary = base / "app/src/main/res/raw/main.dict"
if not bundled_dictionary.is_file() or bundled_dictionary.stat().st_size < 200000:
    sys.exit("SoulKeys must bundle a full offline English dictionary, not the upstream sample.")
dictionary_notice = (
    base / "app/src/main/assets/third-party/CYANOGENMOD-EN-DICTIONARY-NOTICE.txt"
).read_text(encoding="utf-8")
if ("CM-Archive/android_vendor_cyanogen" not in dictionary_notice
        or "Apache License, Version 2.0" not in dictionary_notice
        or "fd66a679d45a9d8d73557dd82979bf3c81cb2442" not in dictionary_notice):
    sys.exit("Bundled English dictionary attribution and source pin are incomplete.")
for marker in (
        "Prefer an installed locale-specific dictionary pack over bundled English fallback.",
        "PluginManager.getDictionary(context, locale.getLanguage())",
        "if (plug != null)",
        "mMainDict = plug;"):
    if marker not in suggestion_engine:
        sys.exit("Locale dictionary packs must override the bundled English fallback: " + marker)

if "mContactsDictionary" in suggestion_engine:
    sys.exit("Next-word suggestions must not query contacts-derived candidates.")
for marker in (
        "Contacts-derived candidates are intentionally excluded from this path.",
        "mUserBigramDictionary.getBigrams(",
        "mMainDict.getBigrams("):
    if marker not in suggestion_engine:
        sys.exit("Next-word suggestions must use the privacy-safe dictionary and bigram path: " + marker)

binary_dictionary = (
    base / "build/work/java/org/pocketworkstation/pckeyboard/BinaryDictionary.java"
).read_text(encoding="utf-8")
limit_match = re.search(r"MAX_ALTERNATIVES\\s*=\\s*(\\d+)", binary_dictionary)
groups_match = re.search(
    r'String\\[\\] firstLetterGroups = \\{(.*?)\\};',
    suggestion_engine,
    re.DOTALL,
)
if limit_match is None or groups_match is None:
    sys.exit("Next-word lookup must declare alphabet groups and match the pinned dictionary limit.")
max_alternatives = int(limit_match.group(1))
first_letter_groups = re.findall(r'"([a-z]+)"', groups_match.group(1))
covered_letters = "".join(first_letter_groups)
if (not first_letter_groups
        or any(len(group) > max_alternatives for group in first_letter_groups)
        or covered_letters != "abcdefghijklmnopqrstuvwxyz"):
    sys.exit("Next-word lookup must cover a-z exactly once without exceeding BinaryDictionary.MAX_ALTERNATIVES.")
for marker in (
        '"hello. world "',
        '"hello. second "',
        "endsAtSentenceBoundary(",
        "sentence boundaries include closing marks but exclude commas and ordinary spaces",
        "sentence-ending contexts are rejected without corrupting previous-word extraction"):
    if marker not in suggestion_tests:
        sys.exit("Next-word sentence-boundary behavior is missing a regression test: " + marker)

suggestion_renderer = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionRenderer.java"
).read_text(encoding="utf-8")
suggestion_touch = (
    base / "scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag"
).read_text(encoding="utf-8")
suggestion_mode_line = (
    base / "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
).read_text(encoding="utf-8")
mode_line_layout = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineLayout.java"
).read_text(encoding="utf-8")
for marker in (
        "leftMinimum - rightMinimum - leftCenterGap - rightCenterGap",
        "case LANGUAGE: return 44;"):
    if marker not in mode_line_layout:
        sys.exit("Narrow Suggestions and globe hit-target geometry is incomplete: " + marker)

for marker in (
        "SoulKeysModeLineSuggestionSlots.slotWidth(",
        "bounds.width(), gap)",
        "SoulKeysModeLineSuggestionSlots.slotLeft(",
        "bounds.left, bounds.width(), gap, i)",
        "(populated ? 255 : 255 * inactiveOpacity / 100)",
        "if (underline)",
        "label.setTextSize(textSize * (primary ? 1.06f : 1.0f))"):
    if marker not in suggestion_renderer:
        sys.exit("Fixed three-slot suggestion rendering is incomplete: " + marker)
if "if (!populated) continue" in suggestion_renderer:
    sys.exit("Empty logical slots must render as visibly inactive placeholders.")
slot_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionSlots.java"
).read_text(encoding="utf-8")
for marker in (
        "return slotWidth(panelWidth, gap);",
        "return slotLeft(panelLeft, panelWidth, gap, index);",
        "if (!isPopulated(values, index)) return -1.0f;",
        "float buttonLeft = slotLeft(left, width, gap, i);",
        "if (!isPopulated(values, i)) continue;"):
    if marker not in slot_source:
        sys.exit("Suggestion hit targets must preserve fixed geometry and reject empty slots: " + marker)
for marker in (
        "SoulKeysModeLineSuggestionSlots.hitIndex(",
        "x, left, width, gap, suggestions)",
        "matchesSnapshot(rendered, suggestions)"):
    if marker not in suggestion_touch:
        sys.exit("Suggestion drawing and touch geometry must share the same fixed-slot snapshot: " + marker)
if "value.equalsIgnoreCase(mSoulKeysWordSuggestionPrefix)" not in suggestion_touch:
    sys.exit("The typed composing prefix must not occupy a word-suggestion slot.")
if "if (commandSuggestionMode)" not in suggestion_mode_line:
    sys.exit("Command hints must be explicitly distinguished from word candidates.")
if "&& mSuggest != null && isPredictionOn() && !mPasswordText" not in suggestion_touch:
    sys.exit("Mode-line suggestions must respect upstream editor-specific prediction eligibility.")
if "AbstractMethodError" not in suggestion_touch:
    sys.exit("Suggestion acceptance must tolerate legacy editors with incomplete InputConnection implementations.")
if "hasAny(component.value)" not in mode_line_layout:
    sys.exit("Empty encoded suggestion slots must collapse the entire center component.")

for marker in (
        "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS",
        "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)",
        "addSuggestionsSettings(root)",
        "SUGGESTIONS_ENABLED_KEY",
        "SUGGESTIONS_SOURCE_KEY",
        "SUGGESTIONS_LEARN_KEY",
        "Learn from typing",
        "Button shape",
        "Button surface",
        "Horizontal inset",
        "Inactive slot opacity",
        "Save custom button colors"):
    if marker not in settings_mode_line:
        sys.exit("Suggestion customization page is incomplete: " + marker)

if "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)" not in settings_activity:
    sys.exit("Suggestion settings page is not registered with mode-line navigation.")
if ("Words uses dictionary/history candidates only" not in settings_mode_line
        or "Commands shows pending Emacs/Readline actions only" not in settings_mode_line):
    sys.exit("Suggestion source modes must be documented separately.")

if ("learning_anchor =" not in suggestion_presentation
        or "SUGGESTIONS_LEARN_KEY, false" not in suggestion_presentation
        or "Could not gate Hacker's Keyboard automatic word and bigram learning" not in suggestion_presentation):
    sys.exit("The Learn from typing setting must guard upstream AutoDictionary and bigram writes.")

mode_line_reset = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLineReset.java"
).read_text(encoding="utf-8")
for marker in (
        'key.startsWith("soulkeys_mode_line_")',
        "SoulKeysModeLineConfig.PROFILE_MAP_KEY.equals(key)",
        "SoulKeysProfileStore.captureModeLineProfile(preferences, profileId)"):
    if marker not in mode_line_reset:
        sys.exit("Mode-line reset must clear settings, preserve named profiles and update the active profile.")
if "SoulKeysSettingsModeLineReset.reset(host.prefs)" not in settings_controls:
    sys.exit("Settings controls must delegate mode-line reset to its focused owner.")

for key in ("SUGGESTIONS_ENABLED_KEY", "SUGGESTIONS_SOURCE_KEY",
            "SUGGESTIONS_LEARN_KEY"):
    if key not in presets or key not in profile_store or key not in backup:
        sys.exit("Suggestion source preferences must persist through profiles and backups: " + key)

for setting in (
        '"shape"', '"fill"', '"radius"', '"gap"', '"border"', '"borderColor"',
        '"fillColor"', '"textColor"', '"borderColorValue"', '"inactiveOpacity"'):
    if setting not in settings_mode_line or setting not in profile_store or setting not in backup:
        sys.exit("Suggestion button appearance must persist through all settings paths: " + setting)

for marker in (
        "addComponentStepper(appearance, \"Button spacing\"",
        "addComponentStepper(appearance, \"Button corner radius\"",
        "suggestionColorInput(customFillColorKey",
        "suggestionColorInput(customTextColorKey",
        "suggestionColorInput(customBorderColorKey",
        "isValidColor(borderValue)"):
    if marker not in settings_mode_line:
        sys.exit("Suggestion styling control is missing: " + marker)

pointer_tracker = (
    base / "scripts/prepare_source/pointer_tracker.py"
).read_text(encoding="utf-8")
mode_line_renderer_source = (
    base / "scripts/prepare_source/mode_line_renderer.py"
).read_text(encoding="utf-8")
mode_line_template = (
    base / "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
).read_text(encoding="utf-8")
mode_line_template += "\n" + (
    base / "scripts/prepare_source/templates/editor_mode/31a_suggestion_interaction.javafrag"
).read_text(encoding="utf-8")
mode_line_runtime = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java"
).read_text(encoding="utf-8")
suggestion_mode_line = mode_line_template
press_model = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionPresses.java"
).read_text(encoding="utf-8")
provider_getter = mode_line_renderer_source.split(
    "public android.view.accessibility.AccessibilityNodeProvider getAccessibilityNodeProvider()",
    1,
)[1].split("private int findSoulKeysSuggestionAccessibilitySlotAt", 1)[0]
provider_assignment = provider_getter.find("mSoulKeysSuggestionAccessibilityProvider =")
importance_update = provider_getter.find(
    "setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES)")
if (provider_assignment < 0 or importance_update < 0
        or provider_assignment > importance_update):
    sys.exit("Accessibility provider must be cached before changing importance to prevent recursive getter entry.")

for marker in (
        "SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE",
        "getAccessibilityNodeProvider()",
        "onInitializeAccessibilityNodeInfo(",
        "dispatchHoverEvent(android.view.MotionEvent event)",
        "ACTION_ACCESSIBILITY_FOCUS",
        "performSoulKeysSuggestionAccessibilityClick(slot)",
        "Double-tap to insert this text.",
        "Double-tap to run this command.",
        "bounds.set(",
        "setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES)",
        "addChild(this, SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE + slot)"):
    if marker not in mode_line_renderer_source:
        sys.exit("Suggestion slots must expose distinct TalkBack virtual buttons: " + marker)
if "TYPE_WINDOW_CONTENT_CHANGED" not in mode_line_template:
    sys.exit("TalkBack suggestion nodes must refresh when candidate text changes.")
for marker in (
        "adapter.textBeforeCursor(4096)",
        "Full-buffer formats are opt-in",
        "SoulKeysModeLine.formatCursorPosition("):
    if marker not in mode_line_template:
        sys.exit("Mode-line cursor display must use bounded editor context by default: " + marker)
if "(5.0f + componentPadding) * unit" not in mode_line_runtime:
    sys.exit("Suggestion visuals must retain their 5 dp inner horizontal inset.")
if ("float inset = (5.0f + padding) * density;" not in suggestion_touch
        or "float inset = (5.0f + padding) * density;" not in mode_line_renderer_source):
    sys.exit("Suggestion touch and TalkBack bounds must match the renderer's 5 dp inset.")
for marker in (
        "mKeys[keyIndex].codes.length > 0",
        "mKeys[activeKeyIndex].codes.length > 0"):
    if marker not in pointer_tracker:
        sys.exit("Pointer callbacks must reject key objects with empty code arrays: " + marker)
if ("animateSoulKeysSuggestionAcceptance(final int slot)" not in suggestion_mode_line
        or "setDuration(150L)" not in suggestion_mode_line
        or "key.soulKeysModeLineSuggestionAcceptProgress =" not in suggestion_mode_line
        or "mSoulKeysSuggestionAcceptProgress;" not in suggestion_mode_line):
    sys.exit("Accepted suggestions must animate and forward their progress to the live renderer.")

for marker in (
        "onKeyPressPosition(int pointerId, int primaryCode, int x, int y)",
        "onKeyReleasePosition(int pointerId, int primaryCode)",
        "onKeyPressPosition(",
        "onKeyReleasePosition("):
    if marker not in pointer_tracker:
        sys.exit("Pointer tracking must report per-slot press, move and release: " + marker)
if ("soulKeysModeLinePressedSuggestionMask = 0" not in mode_line_renderer_source
        or "key.soulKeysModeLinePressedSuggestionMask," not in mode_line_runtime
        or "pointerId, pressedIndex, displaySnapshot)" not in suggestion_mode_line
        or "mSoulKeysPressedSuggestionMask" not in suggestion_mode_line
        or "int update(int pointerId, int slot)" not in press_model
        or "int clear()" not in press_model):
    sys.exit("The live keyboard must render an independent pressed suggestion slot.")


for marker in (
        "isSoulKeysTerminalSuggestionsAllowed()",
        "if (!isSoulKeysTerminalSuggestionsAllowed()) return false;"):
    if marker not in suggestion_presentation:
        sys.exit("The upstream prediction path must honor terminal app opt-outs: " + marker)
if "terminalSuggestionsAllowed = isSoulKeysTerminalSuggestionsAllowed()" not in suggestion_touch:
    sys.exit("Mode-line word candidates must honor terminal app opt-outs.")
if "if (!isSoulKeysTerminalSuggestionsAllowed()) return new String[3];" not in suggestion_touch:
    sys.exit("Terminal app sessions must render empty mode-line suggestion slots.")
if "isSoulKeysTerminalReadlineAllowed()" not in suggestion_touch:
    sys.exit("Terminal app Readline command hints must be independently gated.")
