"""keyboard rendering prepared-source checks."""
from .common import *
settings_activity = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
settings_source = settings_activity.read_text(encoding="utf-8")
for marker in (
    "float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * 12/10 + Math.round(soulHintOffsetY * soulHintDensity);",
    'float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * (hint.equals("") ? 12 : 26)/10 + Math.round(soulHintOffsetY * soulHintDensity);',
):
    if marker not in renderer_source:
        sys.exit("Prepared key renderer is missing the shared hint-baseline geometry: " + marker)
if renderer_source.count("Math.round(soulHintOffsetY * soulHintDensity)") != 2:
    sys.exit("Primary and alternate key hints must each apply the vertical-offset preference.")
if "int baseline = padding.top + keyCapInset + stylePaddingY" in renderer_source:
    sys.exit("Hint baselines must retain fractional keycap inset and padding geometry.")
appearance_prepare_path = base / "scripts/prepare_source/keyboard_appearance.py"
appearance_prepare_source = appearance_prepare_path.read_text(encoding="utf-8")
for marker in (
    "float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * 12/10 + Math.round(soulHintOffsetY * soulHintDensity);",
    "float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10 + Math.round(soulHintOffsetY * soulHintDensity);",
):
    if marker not in appearance_prepare_source:
        sys.exit("Appearance pass must validate the float hint-baseline expressions emitted by key rendering.")
if "int baseline = padding.top + keyCapInset + stylePaddingY" in appearance_prepare_source:
    sys.exit("Appearance pass still expects integer hint baselines.")

# Animation frames reuse drawing resources and style snapshots instead of
# allocating Android graphics objects or parsing JSON for every key every frame.
for marker in (
    "mSoulKeyBackgroundPaint",
    "mSoulKeyBorderPaint",
    "mSoulKeyPulsePaint",
    "mSoulKeyShadowPaint",
    "mSoulKeyContentClip",
    "mSoulKeyContentBounds",
    "mSoulKeyPulseBounds",
    "mSoulKeyBorderBounds",
    "mSoulKeyShadowBounds",
    "mSoulRecolorIconFilter",
    "mSoulRecolorShadowFilter",
    "getSoulKeyTypeface(",
    "postInvalidateOnAnimation();",
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "final RectF soulShadowBounds = mSoulKeyShadowBounds;",
    "final SoulKeysKeyStyleOverrides.Snapshot soulKeyStyleSnapshot = SoulKeysKeyStyleOverrides.renderingSnapshot(soulPrefs);",
    "final int soulGlobalLabelScalePercent",
    "final boolean soulReduceMotion",
    "SoulKeysKeycapGeometry.labelScale(soulGlobalLabelScalePercent, soulKeyStyle.labelScale)",
    "getSoulKeyTypeface(",
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "final RectF soulShadowBounds = mSoulKeyShadowBounds;",
    "soulShadowBounds.set(keyContentBounds)",
):
    if marker not in renderer_source:
        sys.exit("Animation rendering is missing reusable frame state: " + marker)
for forbidden in (
    "final Paint soulKeyBackgroundPaint = new Paint",
    "final Paint soulKeyBorderPaint = new Paint",
    "final Paint soulKeyPulsePaint = new Paint",
    "final Paint soulKeyShadowPaint = new Paint",
    "final Path keyContentClip = new Path",
    "final RectF keyContentBounds = new RectF",
    "final RectF soulKeyPulseBounds = new RectF",
    "final RectF soulKeyBorderBounds = new RectF",
    "final RectF soulShadowBounds = new RectF",
    "RectF borderBounds = new RectF(keyContentBounds)",
    "RectF soulShadowBounds = new RectF(keyContentBounds)",
    "Typeface.create(soulLabelFamily",
    "Typeface.create(soulHintFamily",
):
    if forbidden in renderer_source:
        sys.exit("The keyboard renderer must not allocate per-frame resources: " + forbidden)

style_overrides_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java"
)
style_overrides_source = style_overrides_path.read_text(encoding="utf-8")
for marker in (
    "public static Snapshot renderingSnapshot(final SharedPreferences preferences)",
    "RENDERING_SNAPSHOTS",
    "RENDERING_LISTENERS",
    "WeakHashMap<SharedPreferences, Snapshot>",
    "WeakHashMap<Keyboard.Key, CachedKeyStyle>",
    "resolvedKeyStyles",
    "private static final class CachedKeyStyle",
    "TextUtils.equals(label, key.label)",
    "TextUtils.equals(shiftLabel, key.shiftLabel)",
    "private static boolean isRenderingPreference(String key)",
    'key.startsWith("soulkeys_key_")',
    'key.startsWith("soulkeys_press_")',
):
    if marker not in style_overrides_source:
        sys.exit("Key appearance must be cached across animation frames: " + marker)
if "return resolvedStyle.set(" in style_overrides_source:
    sys.exit("Resolved key styles must not share one mutable Style instance across keys.")
if "private final SharedPreferences preferences;" in style_overrides_source:
    sys.exit("Cached style snapshots must not retain their SharedPreferences weak-map keys.")

invalidate_all_start = renderer_source.find("public void invalidateAllKeys()")
invalidate_all_end = renderer_source.find("public void invalidateKey(", invalidate_all_start)
if (invalidate_all_start < 0 or invalidate_all_end <= invalidate_all_start
        or "postInvalidateOnAnimation();" not in renderer_source[invalidate_all_start:invalidate_all_end]
        or "invalidate();" in renderer_source[invalidate_all_start:invalidate_all_end]):
    sys.exit("Whole-keyboard animation frames must be scheduled on the next display vsync.")
invalidate_key_start = renderer_source.find("public void invalidateKey(")
invalidate_key_end = renderer_source.find("private boolean openPopupIfRequired", invalidate_key_start)
if (invalidate_key_start < 0 or invalidate_key_end <= invalidate_key_start
        or "postInvalidateOnAnimation(" not in renderer_source[invalidate_key_start:invalidate_key_end]
        or "invalidate(" in renderer_source[invalidate_key_start:invalidate_key_end]):
    sys.exit("Single-key press animations must be scheduled on the next display vsync.")

for marker in (
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "if (soulKeyStyle.shadow > 0)",
    "soulShadowBounds.set(keyContentBounds)",
    "canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,",
    "soulKeyBackgroundPaint.setColor(SoulKeysTheme.withOpacity(",
):
    if marker not in renderer_source:
        sys.exit("Prepared key renderer is missing reusable keycap shadow drawing: " + marker)
shadow_start = renderer_source.find("if (soulKeyStyle.shadow > 0)")
shadow_draw = renderer_source.find("canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,")
key_fill = renderer_source.find("soulKeyBackgroundPaint.setColor(SoulKeysTheme.withOpacity(")
if not (0 <= shadow_start < shadow_draw < key_fill):
    sys.exit("Keycap shadow must be drawn before the key fill.")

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
    "drawSoulKeysModeLineComponent",
    "SoulKeysModeLineKeyRenderer.draw",
    "key.soulKeysModeLineComponentId != null",
    "key.width > 0 && key.height > 0",
        ):
    if marker not in renderer_source:
        sys.exit(f"Prepared mode-line renderer is missing: {marker}")
mode_line_dispatch = renderer_source.find("drawSoulKeysModeLineComponent(canvas")
key_style_setup = renderer_source.find(
    "final SoulKeysKeyStyleOverrides.Style soulKeyStyle =")
ordinary_key_render = renderer_source.find("boolean shouldDrawIcon = true;")
if (mode_line_dispatch < 0 or key_style_setup <= mode_line_dispatch
        or ordinary_key_render < key_style_setup
        or "key.codes[0] == ' '" in renderer_source):
    sys.exit("The mode line must dispatch before ordinary key styling from its dedicated seventh-row key.")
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
    "fullTerminalKeyboardXml()",
    "return R.xml.kbd_full_seventh;",
    "isStandardLayout()",
    "standardKeyboardXml()",
    "standardSymbolsXml(boolean shifted)",
    "SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)",
    '"settings_height_portrait".equals(key)',
    '"settings_height_landscape".equals(key)',
    '"soulkeys_mode_line_height".equals(key)',
    "SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY.equals(key)",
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
    "updateSoulKeysKeyboardHeightPercent();",
    "SoulKeysKeyboardHeight.forOrientation(",
    'heightPreferences.getString("settings_height_portrait", "30")',
    'heightPreferences.getString("settings_height_landscape", "30")',
    "LatinIME.sKeyboardSettings.keyboardHeightPercent = nextHeightPercent;",
    "mSymbolsId = new KeyboardId(previous.mXml, previous.mKeyboardMode,",
):
    if marker not in switcher_source:
        sys.exit(f"Keyboard switcher is missing live mode-line layout support: {marker}")
keyboard_model_path = base / "build/work/java/org/pocketworkstation/pckeyboard/Keyboard.java"
if not keyboard_model_path.is_file():
    sys.exit("Missing the prepared Keyboard.Key mode-line model.")
keyboard_model_source = keyboard_model_path.read_text(encoding="utf-8")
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
if "mKeyboard.getHeight() + getPaddingTop() + getPaddingBottom()" not in view_source:
    sys.exit("The keyboard view must include bottom gesture padding without resizing key geometry.")
if "hideSoulKeysImeNavigationBar" in ime_source:
    sys.exit("The IME must not unconditionally hide gesture navigation.")
for marker in (
    "mSoulKeysGestureBottomInset",
    "mSoulKeysGestureNavigation",
    "mSoulKeysImeNavigationModeInitialized = false;",
    "getSystemGestureInsets()",
    "getMandatorySystemGestureInsets()",
    "WindowInsets.Type.systemGestures()",
    "WindowInsets.Type.mandatorySystemGestures()",
    "applySoulKeysImeGesturePadding()",
    "configureSoulKeysImeNavigationBar()",
    "setOnApplyWindowInsetsListener",
    "inputView.setPadding(",
    "getPaddingRight(), bottom",
    "imeWindow.setNavigationBarColor(android.graphics.Color.TRANSPARENT)",
    "imeWindow.setDecorFitsSystemWindows(false)",
    "android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS",
    "controller.show(WindowInsets.Type.navigationBars())",
    "applySoulKeysImePreferredRefreshRate(imeWindow)",
    "display.getSupportedRefreshRates()",
    "params.preferredRefreshRate = maximumRate",
):
    if marker not in ime_source:
        sys.exit("IME gesture-area background integration is missing: " + marker)
view_start = ime_source.find("public void onStartInputView(EditorInfo attribute, boolean restarting)")
view_ready = ime_source.find("checkReCorrectionOnStart();", view_start)
sync_modifiers = ime_source.find("syncSoulKeysModifiers();", view_ready)
mode_line_refresh = ime_source.find("updateSoulKeysModeLine();", sync_modifiers)
if not (0 <= view_start < view_ready < sync_modifiers < mode_line_refresh):
    sys.exit("The mode line must refresh after the active keyboard layout is selected.")
ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared input-method command adapter.")
ime_source = ime_path.read_text(encoding="utf-8")
mode_line_key_renderer_path = (
    base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java"
)
if not mode_line_key_renderer_path.is_file():
    sys.exit("Missing the independent mode-line keycap renderer.")
mode_line_key_renderer_source = mode_line_key_renderer_path.read_text(encoding="utf-8")
for marker in (
    "drawComponentValue",
    "drawSuggestions",
    "drawGlobe",
    "PALETTE_KEY",
    "SHAPE_KEY",
    "TYPEFACE_KEY",
    "SURFACE_KEY",
    "postInvalidateOnAnimation()",
    "key.pressed",
):
    if marker not in mode_line_key_renderer_source:
        sys.exit("Individual mode-line key renderer is missing: " + marker)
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
    "SoulKeysModeLine.ComponentId modeLineComponent =",
    "SoulKeysModes.modeLineComponentForKeyCode(primaryCode)",
    "executeSoulKeysModeLineComponentAction(modeLineComponent)",
    "keyboard.applySoulKeysModeLineLayout(display, modeLinePreferences);",
    "key.soulKeysModeLineDisplay = display",
    "private long mSoulKeysGlobePressStartedAtMs = 0L;",
    "mSoulKeysGlobePressStartedAtMs = android.os.SystemClock.uptimeMillis();",
    "SoulKeysModeLine.ComponentId.LANGUAGE",
    "SoulKeysModeLine.ComponentId.CUSTOM",
    "mSoulKeysLayoutPressHandler.postDelayed(mSoulKeysLayoutLongPressRunnable",
    "mSoulKeysLayoutPressStartedAtMs = android.os.SystemClock.uptimeMillis()",
    "ViewConfiguration.getLongPressTimeout()",
    "showSoulKeysEditorEnginePicker()",
    "boolean longPressTriggered = mSoulKeysLayoutLongPressTriggered",
    "setSingleChoiceItems(engines, selected",
    '"Terminal (Readline)"',
    "setSoulKeysEditorEngine(",
    "mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable)",
    "boolean layoutLongPressConsumed = mSoulKeysLayoutLongPressTriggered",
    "SoulKeysModeLine.ComponentId.LANGUAGE",
    "scheduleSoulKeysPrefixExpiry",
    "modeLineComponentForKeyCode(primaryCode)",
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
    "adapter.selectedText()",
    "deleteSurroundingText",
    "moveSoulKeysCursorWithSelection",
    "horizontalMoveTarget",
    "adapter.setSelectionForEditing(target, target)",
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
# SoulKeys 0.0.8.9 must transform the prepared renderer, not only Settings demos.
mode_line_prepare_path = base / "scripts/prepare_source/mode_line_renderer.py"
mode_line_prepare_source = mode_line_prepare_path.read_text(encoding="utf-8")
if ("render_branch_anchor = (" not in mode_line_prepare_source or
        "soulKeyStyleSnapshot.resolve(key)" not in mode_line_prepare_source or
        'soulPrefs.getBoolean("soulkeys_key_labels_visible", true)'
        in mode_line_prepare_source):
    sys.exit("Mode-line preparation must use the cached primary-label visibility value.")
appearance_prepare_path = base / "scripts/prepare_source/keyboard_appearance.py"
appearance_prepare_source = appearance_prepare_path.read_text(encoding="utf-8")
prepare_entry_source = (base / "scripts/prepare-source.py").read_text(encoding="utf-8")
keyboard_view_prepare_source = (
    base / "scripts/prepare_source/keyboard_view.py"
).read_text(encoding="utf-8")
for marker in (
        'paint.setColor(key.isCursor ? soulCursorColor : soulTextColor);',
        "SoulKeysKeycapGeometry.radius(",
        "SoulKeysKeycapGeometry.contentInset("):
    if marker not in appearance_prepare_source:
        sys.exit("Appearance transformation is disconnected from the transformed key renderer: " + marker)
if "legacy global key radius" in appearance_prepare_source:
    sys.exit("Appearance transformation still expects the removed legacy keyCapRadius declaration.")
if 'paint.setColor(key.isCursor ? mKeyCursorColor : mKeyTextColor);' in appearance_prepare_source:
    sys.exit("Appearance transformation still targets the pre-key-style renderer label color line.")
if prepare_entry_source.find("prepare_keyboard_view(work / \"java\")") > prepare_entry_source.find(
        "prepare_keyboard_appearance(work / \"java\")"):
    sys.exit("Keyboard appearance overlay must run after the key renderer and popup transformations.")
if "prepare_keyboard_base_view(java_dir)" not in keyboard_view_prepare_source:
    sys.exit("Keyboard view preparation must run its base-view renderer before appearance overlays.")
for marker in (
    "import android.view.animation.LinearInterpolator;",
    "SoulKeysKeyStyleOverrides.snapshot(soulPrefs)",
    "soulKeyStyleSnapshot.resolve(key)",
    "SoulKeysInteractionMotion.evaluatePress(",
    "SoulKeysInteractionMotion.reusableFrame()",
    "soulKeyStyle.pressAnimation",
    "soulKeyStyle.pressIntensity",
    "soulMotionDurationForSpeed(keyStyle.pressSpeed,",
    "soulKeyStyle.pressColor",
    "SoulKeysInteractionMotion.isAnimationEnabled(style,",
    "soulKeyDrawRadius",
    "SoulKeysKeycapGeometry.radius(",
    "SoulKeysKeycapGeometry.contentInset(",
    "soulKeyStyle.borderWidth",
    "soulKeyStyle.labelColor",
    'final boolean soulPrimaryLabelsVisible = SoulKeysKeyboardSettings.bool(soulPrefs, "soulkeys_key_labels_visible")',
    "soulPrimaryLabelsVisible ? soulKeyStyle.labelOpacity : 0",
    'SoulKeysKeyboardSettings.bool(soulHintPrefs, "soulkeys_hint_visible")',
    "SoulKeysKeycapGeometry.textScale(",
    "soulFittedLabelSize",
    "soulKeyStyle.fillOpacity",
    "soulKeyStyle.paddingX",
    "SoulKeysKeyIdentity.isFunctionClass(soulKeyStyle.keyClass)",
    "canvas.clipPath(keyContentClip)",
    "animateSoulPreviewEntry(",
    "animateSoulPreviewSwap(",
    "SoulKeysInteractionMotion.evaluatePopupEntry(",
    "SoulKeysInteractionMotion.evaluatePopupExit(",
    "cancelSoulPreviewAnimator()",
    "mSoulPressAnimators",
    "SoulKeysInteractionMotion.applyEasing(",
    "SoulKeysPopupGeometry.resolveSize(",
    "popupWidth = soulPopupSize.widthPx;",
    "mPreviewText.setWidth(popupWidth);",
    "mPreviewText.setHeight(popupHeight);",
    "soulPreviewLayoutParams.width = popupWidth;",
    "SoulKeysPreviewSettings.borderColor(",
):
    if marker not in view_source:
        sys.exit("Live keyboard customization/motion integration is missing: " + marker)
if "keyCapRadius" in view_source:
    sys.exit("Prepared keyboard renderer retained the legacy, unbounded key radius.")
if "android.R.attr.state_single" in view_source:
    sys.exit("Prepared key renderer references a drawable state not provided by Android.")
preview_renderer_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
if not preview_renderer_path.is_file():
    sys.exit("Missing the live-keypress Settings preview renderer.")
preview_renderer_source = preview_renderer_path.read_text(encoding="utf-8")
for marker in (
        "SoulKeysKeyStyleOverrides.Style keyStyle",
        "SoulKeysInteractionMotion.evaluatePress(animation, press",
        "keyStyle.pressIntensity",
        "keyStyle.pressColor"):
    if marker not in preview_renderer_source:
        sys.exit("Keypress preview renderer is disconnected from its resolved style: " + marker)
preview_view_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionDemoView.java"
if not preview_view_path.is_file():
    sys.exit("Missing the keypress preview animator.")
preview_view_source = preview_view_path.read_text(encoding="utf-8")
for marker in (
        "resolvedKeyStyle = SoulKeysKeyStyleOverrides.snapshot(",
        ".resolve(keyStyleClass, keyStyleLabel)",
        "keyStyleSpeed = resolvedKeyStyle.pressSpeed;",
        "nextStyle = resolvedKeyStyle.pressAnimation;",
        "Math.min(300, globalSpeed * localSpeed / 100)"):
    if marker not in preview_view_source:
        sys.exit("Keypress preview timing is not derived from the resolved key style: " + marker)
key_style_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java").read_text(encoding="utf-8")
for marker in (
        "public String pressAnimation;",
        "public int pressIntensity;",
        "public int pressSpeed;",
        "public int pressColor;",
        "public Style resolve(String keyClass, String keyLabel)"):
    if marker not in key_style_source:
        sys.exit("Per-key press customization model is incomplete: " + marker)
