"""Mode-line section layout, interaction and persistence checks."""
from .common import *
def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing mode-line source: {relative}")
    return path.read_text(encoding="utf-8")
view_source = source(
    "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
)
if any(marker in view_source for marker in (
        "R.drawable.soulkeys_editor_emacs",
        "R.drawable.soulkeys_editor_vim",
        "emacsLogo.draw(canvas)",
)):
    sys.exit("The generated mode-line renderer must not reference deferred editor logos.")
mode_line_renderer = source("scripts/prepare_source/mode_line_renderer.py")
mode_line_template = source(
    "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
)
mode_line_api = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLine.java"
)
mode_line_actions = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineActions.java"
)
mode_line_profile_store = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
)
mode_line_config = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java"
)
mode_line_preference_reader = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreferenceReader.java"
)
mode_line_sections = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSections.java"
)
mode_line_layout = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineLayout.java"
)
mode_line_presets = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePresets.java"
)
mode_line_settings = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
)
renderer_java = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java"
)
preview_java = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreviewView.java"
)
keymap_api = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
)
keyboard_model = source("scripts/prepare_source/keyboard_model_defaults.py")
editor_mode_pipeline = source("scripts/prepare_source/editor_mode_pipeline.py")
preferences = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreferences.java"
)
keyboard_switcher = source("scripts/prepare_source/keyboard_switcher.py")
default_visible_match = re.search(
    r'DEFAULT_VISIBLE\s*=\s*"([^"]+)"', mode_line_config
)
if default_visible_match is None:
    sys.exit("Mode-line component defaults are missing.")
default_visible = set(default_visible_match.group(1).split(","))
if default_visible.intersection({"brand", "engine", "detail", "modifiers", "custom"}):
    sys.exit("The default statusline must not expose optional developer metadata.")
if ("layout" in default_visible or "position" not in default_visible
        or not {"mode", "status", "prefix", "search", "selection", "suggestions",
                "language"}.issubset(default_visible)):
    sys.exit("The default must keep the redundant layout indicator hidden and retain contextual components.")
if ('p("neovim", "Neovim", DEFAULT_ORDER, DEFAULT_VISIBLE' not in mode_line_presets
        or 'case "neovim": case "lualine": return "theme";' not in mode_line_presets):
    sys.exit("Neovim must remain the canonical theme-matched default preset.")
if 'case "right-rail": case "minimal": case "mono": return "line";' not in mode_line_presets:
    sys.exit("Minimal statusline presets must use the line surface.")
if 'p("lualine", "Lualine"' not in mode_line_presets:
    sys.exit("The minimal preset gallery must include Lualine.")
preset_count = sum(
    1 for line in mode_line_presets.splitlines()
    if line.lstrip().startswith('p("')
)
if preset_count < 30:
    sys.exit("Advanced presets must remain available alongside minimal presets.")
if ("MINIMAL STATUSLINES" not in mode_line_settings
        or "ADVANCED DESIGNS" not in mode_line_settings):
    sys.exit("The preset gallery must separate minimal and advanced designs.")
for marker in ("LEFT_DEFAULTS", "CENTER_DEFAULTS", "RIGHT_DEFAULTS",
               "case SELECTION:", "case PREFIX:", "case LANGUAGE:"):
    if marker not in mode_line_sections:
        sys.exit(f"Semantic section model is missing {marker}.")
if "SoulKeysModeLineSections.Region.CENTER" not in mode_line_layout:
    sys.exit("The layout engine must assign components to semantic regions.")
if ("config.alignment() == SoulKeysModeLineConfig.ALIGN_LEFT" not in mode_line_layout
        or "config.alignment() == SoulKeysModeLineConfig.ALIGN_RIGHT" not in mode_line_layout):
    sys.exit("Center must support independent left, center and right alignment.")
for marker in (
    "config.sections().in(region)",
    "centerX = startX + (rowWidth - rightInset - center.width) / 2",
    "append(entries, left, startX, gap)",
    "append(entries, right,",
    "rowWidth - right.width - rightInset, rightGap",
    "rightGapDp",
    "rightInsetDp",
    "trimCenterToBudget(center, centerBudgetForAnchors",
    "trimCenterToBudget(center, centerLaneWidth",
    "containsSuggestions(center)",
    "fillSuggestionPanel",
    "suggestionPanelActive && id != SoulKeysModeLine.ComponentId.SUGGESTIONS",
    "trimSideToBudget(left, sideLimit",
    "trimSideToBudget(right, sideLimit",
    "case SUGGESTIONS: return 96;",
    "case SUGGESTIONS: return 168;",
):
    if marker not in mode_line_layout:
        sys.exit(f"Section layout is missing its required behavior: {marker}")
if "priority" in mode_line_layout or "priority" in mode_line_renderer:
    sys.exit("Mode-line placement must not use priority eviction or a flat global order.")
if "android.content.SharedPreferences" in mode_line_config:
    sys.exit("The pure mode-line configuration model must not depend on Android APIs.")
if ("SharedPreferences" not in mode_line_preference_reader
        or "SoulKeysModeLineConfig.ALIGNMENT_KEY" not in mode_line_preference_reader
        or "SoulKeysModeLine.ComponentId.POSITION, true" not in mode_line_preference_reader
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in mode_line_preference_reader
        or "CONFIG_VERSION = 6" not in mode_line_config
        or "readStoredPreferences" not in mode_line_preference_reader
        or "preferences.edit()" in mode_line_preference_reader.split("public static SoulKeysModeLineConfig fromPreferences", 1)[0]):
    sys.exit("The platform adapter must load saved center alignment.")
mode_line_host_test = source(
    "tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java"
)
suggestion_test_markers = ("testRightPanelGeometry();", "position.gap == 8", "narrow.rowWidth - 18",
        "one Suggestions panel containing three inner buttons", "fills every pixel between fixed side regions")
if any(marker not in mode_line_host_test for marker in suggestion_test_markers):
    sys.exit("Host tests must cover right-panel geometry and the full-width three-button suggestion panel.")
if "SoulKeysModeLineLayout.arrange(" not in keyboard_model:
    sys.exit("Keyboard geometry is not using the three-section layout engine.")
if ("SoulKeysModeLinePreferenceReader.readStoredPreferences(preferences)" not in keyboard_model
        or "SoulKeysModeLineLayout.arrange(" not in keyboard_model
        or "SoulKeysModes.modeLineComponentForKeyCode" not in keyboard_model
        or "key.soulKeysModeLineComponentId" not in keyboard_model):
    sys.exit("Keyboard geometry must create real, section-positioned component keys.")
if "SoulKeysModeLinePreferenceReader.readStoredPreferences(modeLinePreferences)" not in mode_line_template:
    sys.exit("The live IME display is not reading the canonical section configuration.")
if "display = display.withConfiguration(" not in mode_line_template:
    sys.exit("The IME must apply the immutable configured display snapshot.")
if "key.soulKeysModeLineDisplay = display;" not in mode_line_template:
    sys.exit("Mode-line component keys must receive the immutable display snapshot.")
if "withConfiguration(\\n" in mode_line_template:
    sys.exit("The IME template contains a literal escaped newline in generated Java.")
if "SoulKeysModeLineConfig config =\\n" in keyboard_model:
    sys.exit("The keyboard template contains a literal escaped newline in generated Java.")
if "mSoulKeysSearchBackward ? \"?\" : \"/\"" not in mode_line_template:
    sys.exit("Search context must render its query in the Center section.")
if "display = display.with(SoulKeysModeLine.ComponentId.STATUS, \"\")" not in mode_line_template:
    sys.exit("Temporary context must not be duplicated in both Status and Center.")
if 'String layoutName = "";' not in mode_line_template:
    sys.exit("The separate keyboard-layout component must remain empty and hidden.")
if 'String engineName = "";' not in mode_line_template:
    sys.exit("The default mode-line must not repeat the terminal layout as an engine label.")
if ("drawSoulKeysModeLineComponent" not in mode_line_renderer
        or "SoulKeysModeLineKeyRenderer.draw" not in mode_line_renderer
        or "lowestPriority" in mode_line_renderer
        or "soulKeysModeLineHitTargets" in mode_line_renderer):
    sys.exit("Prepared renderer must use the component-key renderer, not the removed flat renderer.")
for marker in (
    "mSoulKeysLayoutPressReleasedAtMs",
    "completedAt - pressedAt",
    "modeLineComponentForKeyCode(primaryCode)",
    "pressedModeLineComponent == SoulKeysModeLine.ComponentId.MODE",
    "releasedModeLineComponent == SoulKeysModeLine.ComponentId.MODE",
    "modeLineComponent == SoulKeysModeLine.ComponentId.MODE",
    "toggleSoulKeysKeyboardLayout()",
    "executeSoulKeysModeLineComponentAction(modeLineComponent)",
    "getSoulKeysModeLineSuggestionIndex(x)",
    "executeSoulKeysModeLineSuggestion(suggestionIndex)",
    "getLongPressTimeout()",
    "showInputMethodPicker()",
    "openSoulKeysSettingsPage(",
):
    if marker not in editor_mode_pipeline:
        sys.exit(f"Visible component action or globe gesture is missing: {marker}")
for marker in (
    'prefs.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "none")',
    'prefs.getBoolean("soulkeys_reduce_motion", false)',
    "postInvalidateOnAnimation()",
    "SoulKeysModeLinePresets.TEXT_SCALE_KEY",
    "drawSuggestions(",
    "drawGlobe(",
    "SoulKeysTheme.keyboardBackground(theme)",
    "segmentPath(segment, corner, isFirst, isLast,",
):
    if marker not in renderer_java:
        sys.exit(f"Component renderer is missing optional visual behavior: {marker}")
right_panel_method_start = renderer_java.find("private static boolean isFirstVisibleRight(")
right_panel_method_end = renderer_java.find("private static void drawCut(", right_panel_method_start)
if right_panel_method_start < 0 or right_panel_method_end <= right_panel_method_start:
    sys.exit("The right-panel layout lookup is missing.")
right_panel_lookup = renderer_java[right_panel_method_start:right_panel_method_end]
if "SoulKeysModeLinePreferenceReader.fromPreferences(" in right_panel_lookup:
    sys.exit("Mode-line drawing must not run preference migration or profile persistence.")
if ("Math.max(0.0f, Math.min(" not in renderer_java
        or "if (markerWidth > 0.0f && bounds.height() > 3.2f * unit)" not in renderer_java):
    sys.exit("The active mode-line marker must reject inverted or empty bounds.")
draw_method_start = renderer_java.find("static void draw(")
draw_method_end = renderer_java.find("private static Path segmentPath(", draw_method_start)
if draw_method_start < 0 or draw_method_end <= draw_method_start:
    sys.exit("Mode-line draw hot path is missing its bounded render method.")
draw_hot_path = renderer_java[draw_method_start:draw_method_end]
for allocation in ("new Paint(", "new RectF(", "new Path(", "new int[", "new float["):
    if allocation in draw_hot_path:
        sys.exit("Mode-line frame renderer must reuse drawing buffers instead of allocating: " + allocation)
for marker in (
    "private static final class RenderScratch",
    "ThreadLocal<RenderScratch>",
    "final float[] cornerRadii = new float[8]",
    "palette(paletteId, theme, themeAccent, themeHint, palette)",
    "resetPaint(scratch.surface)",
    "scratch.path, scratch.cornerRadii",
    "path.reset();",
):
    if marker not in renderer_java:
        sys.exit("Mode-line animation scratch reuse is incomplete: " + marker)
if ("DEFAULT_BORDER_WIDTH" not in renderer_java
        or "DEFAULT_BORDER_SCOPE" not in renderer_java
        or "DEFAULT_BORDER_OPACITY" not in renderer_java
        or "DEFAULT_BORDER_COLOR" not in renderer_java
        or "BORDER_RADIUS_KEY" not in renderer_java
        or "borderRadius * unit" not in renderer_java
        or "DEFAULT_BORDER_WIDTH" not in preview_java
        or "DEFAULT_BORDER_SCOPE" not in preview_java
        or "DEFAULT_BORDER_COLOR" not in preview_java
        or "BORDER_RADIUS_KEY" not in preview_java
        or "borderRadiusDp * unit" not in preview_java
        or "DEFAULT_BORDER_WIDTH" not in mode_line_settings
        or "DEFAULT_BORDER_SCOPE" not in mode_line_settings
        or "DEFAULT_BORDER_COLOR" not in mode_line_settings
        or "BORDER_RADIUS_KEY" not in mode_line_settings
        or "border_defaults_v2" not in preferences
        or "DEFAULT_BORDER_WIDTH" not in preferences
        or "DEFAULT_BORDER_COLOR" not in preferences):
    sys.exit("Mode-line border defaults must be enabled and muted, with an independent corner radius.")
for marker in (
    "BORDER_SCOPE_KEY",
    '"row".equals(borderScope) && borderWidth > 0 && lastDrawn',
    "panelLeft - key.x",
    "BORDER_OPACITY_KEY",
    'componentKey(componentId, "scale")',
    'componentKey(componentId, "padding")',
    'componentKey(componentId, "color")',
    'componentKey(componentId, "weight")',
    "RIGHT_POSITION_FORMAT_KEY",
    "RIGHT_LANGUAGE_STYLE_KEY",
    "RIGHT_GLOBE_SCALE_KEY",
    "RIGHT_DIVIDER_KEY",
):
    if marker not in renderer_java and marker not in mode_line_renderer:
        sys.exit(f"Renderer is missing full-row border or per-component/right-panel behavior: {marker}")
if ("RIGHT_GAP_KEY" not in keyboard_model or "RIGHT_INSET_KEY" not in keyboard_model):
    sys.exit("Right-panel spacing and inset must affect real keyboard geometry.")
if ("showComponentSettings" not in mode_line_settings
        or "FULL MODE-LINE BORDER" not in mode_line_settings
        or "addRightPanelSettings" not in mode_line_settings
        or "RIGHT PANEL" not in mode_line_settings):
    sys.exit("Settings must expose component-level tuning, full-row border and right-panel controls.")
if ("usesLayoutGesture" not in mode_line_actions
        or "Tap: switch layout  ·  Hold: choose editing engine" not in mode_line_settings
        or "Only the far-left Mode glyph switches keyboard layout" not in mode_line_settings
        or "ids.remove(SoulKeysModeLine.ComponentId.LAYOUT)" not in mode_line_settings):
    sys.exit("Settings must expose one layout gesture on the far-left Mode glyph, not a duplicate Layout component.")
if ("!usesLayoutGesture(component)" not in mode_line_actions
        or "normalizeStorage(storedModeLineActions)" not in preferences
        or "legacyDefaultVisibility" not in mode_line_profile_store):
    sys.exit("Fixed gestures must reject custom actions and normalize stored settings and profiles.")
if "HitTarget" in mode_line_api or "priority" in mode_line_api:
    sys.exit("The component model must not retain obsolete hit-target or priority metadata.")
if ("SoulKeysTheme.keyboardBackground(theme)" not in preview_java
        or "layout.startX + entry.x" not in preview_java
        or "canvas.drawRoundRect(chip" in preview_java
        or '"row".equals(borderScope)' not in preview_java
        or "canvas.drawRoundRect(outer" not in preview_java
        or "componentKey(component.id" not in preview_java
        or "RIGHT_GAP_KEY" not in preview_java
        or "RIGHT_INSET_KEY" not in preview_java):
    sys.exit("The preset preview must match the full-row outline, individual component styling and right-panel geometry.")
if ("LEFT / CENTER / RIGHT" not in mode_line_settings
        or "addModeLineSection" not in mode_line_settings
        or "chooseSection" not in mode_line_settings
        or "moveTo(component, regions[which])" not in mode_line_settings
        or "current.sections().move(component" not in mode_line_settings
        or "addCenterAlignment" not in mode_line_settings
        or 'host.section(root, "ALIGNMENT"' in mode_line_settings):
    sys.exit("Settings must edit three sections directly and must not expose global alignment.")
if ("host.sp(14)" not in mode_line_settings
        or "responsiveScale()" not in source(
            "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
        )):
    sys.exit("Mode-line settings typography must use responsive scaling.")
for key in ("LEFT_KEY", "CENTER_KEY", "RIGHT_KEY", "CONFIG_VERSION_KEY"):
    if key not in mode_line_config or key not in preferences:
        sys.exit(f"Section persistence or migration is missing {key}.")
if ("migrateModeLineSections(preferences)" not in preferences
        or "migrateModeLineDefaults(preferences)" not in preferences):
    sys.exit("Legacy flat configuration must be migrated once into persisted sections.")
if 'key.startsWith("soulkeys_mode_line_")' not in keyboard_switcher:
    sys.exit("Mode-line preference changes must invalidate the live keyboard renderer.")
profile_store = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
)
backup = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
)
for key in ("LEFT_KEY", "CENTER_KEY", "RIGHT_KEY", "CONFIG_VERSION_KEY"):
    if key not in profile_store or key not in backup:
        sys.exit(f"Profiles and backup/restore must preserve {key}.")
for key in (
    "BORDER_SCOPE_KEY", "BORDER_OPACITY_KEY", "BORDER_INSET_KEY",
    "BORDER_RADIUS_KEY", "BORDER_COLOR_KEY", "RIGHT_GAP_KEY", "RIGHT_INSET_KEY",
    "RIGHT_POSITION_FORMAT_KEY", "RIGHT_LANGUAGE_STYLE_KEY",
    "RIGHT_GLOBE_SCALE_KEY", "RIGHT_DIVIDER_KEY",
):
    if key not in mode_line_presets or key not in profile_store or key not in backup:
        sys.exit(f"Profiles and backup/restore must preserve {key}.")
if ("componentSettings" not in profile_store
        or "isModeLineComponentPreference" not in backup
        or "public static String componentKey(" not in mode_line_presets):
    sys.exit("Per-component style overrides must survive profiles and settings backup.")

if ("static String cursorPosition(" not in mode_line_api
        or "formatCursorPosition(" not in mode_line_api
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in renderer_java):
    sys.exit("SoulKeysModeLine must own the cursor-position formatter.")
if ('RIGHT_POSITION_FORMAT_KEY, "column-only"' not in preview_java
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in mode_line_profile_store
        or '"column-only"' not in mode_line_settings):
    sys.exit("Live cursor, Settings preview, profile capture and Settings choices must share the column-only default.")
if ('alignment, value' not in mode_line_config
        or 'left, center, right, visible, density, alignment' not in mode_line_profile_store):
    sys.exit("Mode-line section edits and profile restore must preserve the saved center alignment.")
if ('POSITION_COMPONENT_CONFIG_VERSION' not in mode_line_preference_reader
        or '!preferences.contains(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY)' not in mode_line_preference_reader
        or '!preferences.contains(SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY)' not in mode_line_preference_reader):
    sys.exit("Mode-line migration must preserve explicit visibility, cursor format and language-control choices.")
if "static String availableBindings(" not in keymap_api:
    sys.exit("SoulKeysKeymap must own the prefix-binding formatter.")

suggestion_slots = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionSlots.java"
)
suggestion_renderer = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionRenderer.java"
)
suggestion_history = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionHistory.java"
)
if any(marker not in suggestion_history for marker in (
        "void remember(CharSequence value)", "String match(CharSequence prefix",
        "void clear()", "MAX_ENTRIES = 12")):
    sys.exit("The left suggestion button must expose bounded, prefix-matched accepted-word history.")
suggestion_template = source(
    "scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag"
)
suggestion_mode_line_template = source(
    "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
)
suggestion_engine = source("scripts/prepare_source/suggestion_engine.py")
suggestion_presentation = source("scripts/prepare_source/suggestion_presentation.py")
for marker in (
    "SLOT_COUNT = 3", "HISTORY_INDEX = 0", "MAIN_INDEX = 1", "SIMILAR_INDEX = 2",
    "compose(String history, String main, String similar)",
    "public static String encode(String[] values)",
    "public static int hitIndex(",
    "public static boolean isPopulated(",
    "public static boolean matchesSnapshot(",
):
    if marker not in suggestion_slots:
        sys.exit("Three-slot suggestion model is missing: " + marker)
for marker in (
    "if (!underline && !outlineOnly)",
    "int effectiveBorder = underline ? 0",
    "if (underline)",
    "canvas.drawRoundRect(line, lineHeight * 0.5f, lineHeight * 0.5f, fill)",
    "label.setTextSize(textSize * (primary ? 1.06f : 1.0f))",
):
    if marker not in suggestion_renderer:
        sys.exit("Suggestion button shape or per-slot label fitting is incomplete: " + marker)
for marker in (
    "SoulKeysModeLineSuggestionSlots.decode(encoded)",
    'componentKey(component, "shape")',
    'componentKey(component, "fill")',
    'componentKey(component, "gap")',
    'componentKey(component, "radius")',
    'componentKey(component, "border")',
    'componentKey(component, "borderColor")',
    'componentKey(component, "fillColor")',
    'componentKey(component, "textColor")',
    'componentKey(component, "borderColorValue")',
    'componentKey(component, "inactiveOpacity")',
    "for (int i = 0; i < SoulKeysModeLineSuggestionSlots.SLOT_COUNT; i++)",
    "SoulKeysModeLineSuggestionSlots.slot",
):
    if marker not in suggestion_renderer:
        sys.exit("Shared suggestion-button renderer is missing: " + marker)
for marker in (
    "if (enabled && terminalSuggestionsAllowed",
    "&& !\"commands\".equals(source) && !mCompletionOn", "&& mSuggest != null && isPredictionOn() && !mPasswordText",
    "!adapter.isSensitive() && !adapter.isTerminalOwned() && adapter.mayReadText()",
):
    if marker not in suggestion_template:
        sys.exit("Lexical suggestions must remain disabled in protected and terminal-owned fields: " + marker)
for marker in (
    "soulKeysModeLineCommandSuggestions()",
    "mSoulKeysWordSuggestionSlots",
    "mSoulKeysSuggestionHistory.match(", "mSoulKeysWordSuggestionPrefix",
    "mSoulKeysWordSuggestionIsNextWord",
    "getNextWordSuggestions(previousWord",
    "getSoulKeysModeLineSuggestionIndex(int x)",
    "SoulKeysModeLineSuggestionSlots.hitIndex(",
    "syncSoulKeysModeLineCandidateView(suggestions)", "pickSuggestionManually(index, suggestions[index])",
    "acceptSoulKeysNextWordSuggestion(suggestions[index], previousWord)",
    "String beforeContext = adapter.textBeforeCursor(",
    "mSoulKeysNextWordContext.contentEquals(currentContext)",
    "mSoulKeysWordSuggestionPrefix = mComposing == null",
    "mSoulKeysWordSuggestionPrefix.contentEquals(mComposing)",
    "mSoulKeysWordSuggestionPrefix.contentEquals(beforePrefix)",
    "SoulKeysModeLineSuggestionContext.previousWord(",
    "SoulKeysModeLineSuggestionContext.MAX_CONTEXT_CHARACTERS",
    "SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY",
    "mUserBigramDictionary.addBigrams(",
    "matchesSnapshot(rendered, suggestions)",
    "mUserBigramDictionary.addBigrams(",
    "pickSuggestion(suggestion, correcting)",
):
    if marker not in suggestion_template:
        sys.exit("Source-aware suggestion selection is missing: " + marker)
for marker in (
    "getNextWordSuggestions(",
    "mUserBigramDictionary.getBigrams(empty, normalizedPreviousWord",
    "mMainDict.getBigrams(prefix, normalizedPreviousWord",
    "Contacts-derived candidates are intentionally excluded",
):
    if marker not in suggestion_engine:
        sys.exit("Upstream next-word prediction integration is missing: " + marker)
for marker in (
    "candidate_strip_anchor =",
    "isSoulKeysModeLineSuggestionsEnabled()",
    "super.setCandidatesViewShown(false);",
    "if (mCandidateViewContainer == null) onCreateCandidatesView();",
    "finish_candidates_anchor =",
    "if (!isSoulKeysModeLineSuggestionsEnabled()",
    "suggestion_preference_anchor =",
    "SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY.equals(key)",
    "SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY.equals(key)",
    "key.startsWith(\"soulkeys_mode_line_component_suggestions_\")",
    "setCandidatesViewShown(isPredictionOn());",
    "updateSoulKeysModeLineWordSuggestions(",
    "mCandidateView == null ? null : mCandidateView.getSuggestions()",
):
    if marker not in suggestion_presentation:
        sys.exit("Mode-line suggestion visibility integration is incomplete: " + marker)
candidate_strip_start = suggestion_presentation.find("candidate_strip_anchor =")
candidate_strip_end = suggestion_presentation.find("finish_candidates_anchor =", candidate_strip_start)
candidate_strip_hook = suggestion_presentation[candidate_strip_start:candidate_strip_end]
if candidate_strip_start < 0 or candidate_strip_end <= candidate_strip_start:
    sys.exit("Candidate-strip visibility and candidate-store lifecycle hooks are incomplete.")
if "removeCandidateViewContainer()" in candidate_strip_hook:
    sys.exit("Candidate-strip suppression must preserve the upstream CandidateView data store.")
if "isSoulKeysModeLineSuggestionsEnabled()" not in suggestion_mode_line_template:
    sys.exit("Candidate-strip visibility must be controlled by the mode-line suggestion setting.")
for marker in (
    "String[] suggestionSlots = restricted",
    "if (!suggestionsEnabled || restricted)",
):
    if marker not in suggestion_mode_line_template:
        sys.exit("Terminal command hints must remain available without exposing terminal text: " + marker)
if "restricted || terminalOwned ? new String[3]" in suggestion_mode_line_template:
    sys.exit("Terminal ownership must suppress lexical predictions, not static editor command hints.")

for marker in (
    "suggestion_preference_anchor =",
    "SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY.equals(key)",
    "setCandidatesViewShown(isPredictionOn());",
    "updateSoulKeysModeLineWordSuggestions(",
):
    if marker not in suggestion_presentation:
        sys.exit("Suggestion visibility changes must refresh both live surfaces immediately: " + marker)
if any(marker not in editor_mode_pipeline for marker in (
        "updateSoulKeysModeLineWordSuggestions(suggestions)",
        "clearSoulKeysModeLineWordSuggestions();", "mSoulKeysSuggestionHistory.clear();")):
    sys.exit("IME suggestion lifecycle is missing: " + marker)

suggestion_input_template = source("scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag")
if "editorAdapter.textBeforeCursor(" not in suggestion_input_template or "connection.getTextBeforeCursor(" in suggestion_input_template: sys.exit("Suggestion refresh must route host text reads through the guarded editor adapter.")

suggestion_presentation_source = source(
    "scripts/prepare_source/suggestion_presentation.py"
)
for marker in (
    "isSoulKeysModeLineWordPredictionsEnabled()",
    "mShowSuggestions || mSuggestionForceOn || soulKeysWordPredictions",
    "!suggestionsDisabled() || soulKeysWordPredictions",
    "SUGGESTIONS_SOURCE_KEY",
):
    if marker not in suggestion_presentation_source:
        sys.exit("SoulKeys word suggestions must not depend on legacy candidate visibility: " + marker)
if ("SoulKeysModeLineSuggestionRenderer.draw(" not in renderer_java
        or "SoulKeysModeLineSuggestionRenderer.draw(" not in preview_java):
    sys.exit("Live keyboard and Settings preview must use the same suggestion renderer.")
