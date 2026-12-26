"""keyboard view source transformations."""

from .common import *


def prepare_keyboard_view(java_dir: Path) -> None:
    # Repeat timing is configurable and is loaded when each pointer tracker is created.
    tracker = java_dir / "org/pocketworkstation/pckeyboard/PointerTracker.java"
    tracker_text = tracker.read_text(encoding="utf-8")
    tracker_import = "import android.content.res.Resources;\n"
    if tracker_text.count(tracker_import) != 1:
        fail("Could not locate PointerTracker resource imports")
    tracker_text = tracker_text.replace(
        tracker_import,
        "import android.content.Context;\n"
        "import android.content.SharedPreferences;\n"
        "import android.preference.PreferenceManager;\n"
        + tracker_import,
    )
    tracker_signature = "Resources res, boolean slideKeyHack)"
    if tracker_text.count(tracker_signature) != 1:
        fail("Could not locate PointerTracker constructor signature")
    tracker_text = tracker_text.replace(
        tracker_signature,
        "Resources res, boolean slideKeyHack, Context context)",
    )
    tracker_delay = "mDelayBeforeKeyRepeatStart = res.getInteger(R.integer.config_delay_before_key_repeat_start);"
    if tracker_text.count(tracker_delay) != 1:
        fail("Could not locate the initial repeat delay assignment")
    tracker_text = tracker_text.replace(
        tracker_delay,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mDelayBeforeKeyRepeatStart = Math.max(200, Math.min(800,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_start_delay\",\n"
        "                        res.getInteger(R.integer.config_delay_before_key_repeat_start))));",
    )

    tracker_class_anchor = "public class PointerTracker {"
    if tracker_text.count(tracker_class_anchor) != 1:
        fail("Could not locate PointerTracker class for normalized repeat callbacks")
    tracker_text = tracker_text.replace(
        tracker_class_anchor,
        tracker_class_anchor + """
    public interface OnRepeatKeyListener {
        void onKeyRepeat(int primaryCode);
    }
""",
    )

    repeat_key_anchor = """    public void repeatKey(int keyIndex) {
        Key key = getKey(keyIndex);
        if (key != null) {
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    repeat_key_replacement = """    public void repeatKey(int keyIndex) {
        Key key = getKey(keyIndex);
        if (key != null) {
            if (mIsRepeatableKey && mListener instanceof OnRepeatKeyListener) {
                ((OnRepeatKeyListener) mListener).onKeyRepeat(key.getPrimaryCode());
            }
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    if tracker_text.count(repeat_key_anchor) != 1:
        fail("Could not locate PointerTracker repeat dispatch")
    tracker_text = tracker_text.replace(repeat_key_anchor, repeat_key_replacement)
    cancel_anchor = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
    }"""
    cancel_replacement = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
        if (mListener != null) mListener.onCancel();
    }"""
    if tracker_text.count(cancel_anchor) != 1:
        fail("Could not locate PointerTracker cancellation callback")
    tracker_text = tracker_text.replace(cancel_anchor, cancel_replacement)
    tracker.write_text(tracker_text, encoding="utf-8")

    view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardView.java"
    text = view.read_text(encoding="utf-8")
    anchor = "        final Resources res = getResources();"
    replacement = (
        "        // SoulKeys keeps the animated key preview but never opens the "
        "legacy alternate-character mini keyboard.\n"
        "        previewLayout = R.layout.key_preview;\n"
        "        mPopupLayout = 0;\n"
        "        a.recycle();\n\n"
        + anchor
    )
    if text.count(anchor) != 1:
        fail("LatinKeyboardView constructor anchor changed upstream")
    text = text.replace(anchor, replacement)
    preview_parent_anchor = "        if (previewLayout != 0) {"
    if text.count(preview_parent_anchor) != 1:
        fail("Could not locate preview popup initialization in LatinKeyboardView")
    text = text.replace(
        preview_parent_anchor,
        preview_parent_anchor + "\n            // The preview popup needs a valid attached window anchor even "
        "when alternate-key popups are disabled.\n"
        "            mMiniKeyboardParent = this;"
    )
    # Persist the keyboard-view constructor changes before editing the base preview renderer.
    view.write_text(text, encoding="utf-8")

    # LatinKeyboardBaseView replaces the preview layout background at runtime.
    # Pin that runtime assignment to the SoulKeys preview surface as well.
    base_view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    base_text = base_view.read_text(encoding="utf-8")
    import_anchor = "import android.graphics.PorterDuff;\n"
    if base_text.count(import_anchor) != 1:
        fail("Could not locate graphics imports for key settings")
    base_text = base_text.replace(
        import_anchor,
        import_anchor + "import android.graphics.Path;\nimport android.graphics.RectF;\n"
        + "import android.content.SharedPreferences;\n"
        + "import android.preference.PreferenceManager;\n",
    )

    repeat_interval_anchor = "mKeyRepeatInterval = res.getInteger(R.integer.config_key_repeat_interval);"
    if base_text.count(repeat_interval_anchor) != 1:
        fail("Could not locate the repeat interval assignment")
    base_text = base_text.replace(
        repeat_interval_anchor,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mKeyRepeatInterval = Math.max(25, Math.min(120,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_interval\",\n"
        "                        res.getInteger(R.integer.config_key_repeat_interval))));",
    )

    tracker_call = "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack());"
    if base_text.count(tracker_call) != 1:
        fail("Could not locate PointerTracker construction")
    base_text = base_text.replace(
        tracker_call,
        "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack(), getContext());",
    )

    hint_padding_anchor = "        final Rect padding = mPadding;\n"
    if base_text.count(hint_padding_anchor) != 1:
        fail("Could not locate the key-hint drawing padding")
    base_text = base_text.replace(
        hint_padding_anchor,
        hint_padding_anchor
        + "        // Read hint controls once per keyboard redraw.\n"
        + "        final SharedPreferences soulHintPrefs = PreferenceManager.getDefaultSharedPreferences(getContext());\n"
        + "        final float soulHintDensity = getResources().getDisplayMetrics().density;\n"
        + "        final float soulHintScale = Math.max(0.60f, Math.min(1.40f, soulHintPrefs.getInt(\"soulkeys_hint_scale\", 100) / 100.0f));\n"
        + "        final int soulHintOpacity = Math.max(10, Math.min(100, soulHintPrefs.getInt(\"soulkeys_hint_opacity\", 75)));\n"
        + "        final int soulHintOffsetX = Math.max(-12, Math.min(12, soulHintPrefs.getInt(\"soulkeys_hint_offset_x\", 0)));\n"
        + "        final int soulHintOffsetY = Math.max(-12, Math.min(12, soulHintPrefs.getInt(\"soulkeys_hint_offset_y\", 0)));\n"
        + "        final int hintEdgeInset = Math.round((10.0f + soulHintOffsetX) * soulHintDensity);\n",
    )

    hint_position_anchor = "int x = key.width - padding.right;"
    if base_text.count(hint_position_anchor) != 2:
        fail("Expected exactly two upper-right hint-label positions")
    base_text = base_text.replace(
        hint_position_anchor,
        "int x = key.width - padding.right - hintEdgeInset;",
    )

    hint_baseline_replacements = (
        ("int baseline = padding.top + hintLabelHeight * 12/10;",
         "int baseline = padding.top + hintLabelHeight * 12/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
        ("int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10;",
         "int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
    )
    for old_baseline, new_baseline in hint_baseline_replacements:
        if base_text.count(old_baseline) != 1:
            fail("Could not locate both shift-hint baseline positions")
        base_text = base_text.replace(old_baseline, new_baseline)

    draw_anchor = "        final int keyCount = keys.length;\n"
    if base_text.count(draw_anchor) != 1:
        fail("Could not locate the key drawing loop for content clipping")
    base_text = base_text.replace(
        draw_anchor,
        draw_anchor
        + "        // Read visual preferences once per redraw, never once per key.\n"
        + "        final SharedPreferences soulPrefs = PreferenceManager.getDefaultSharedPreferences(getContext());\n"
        + "        final float soulDensity = getResources().getDisplayMetrics().density;\n"
        + "        final float soulLabelScale = Math.max(0.80f, Math.min(1.20f, soulPrefs.getInt(\"soulkeys_key_label_scale\", 100) / 100.0f));\n"
        + "        final String soulKeyFont = soulPrefs.getString(\"soulkeys_key_font\", \"system\");\n"
        + "        final int soulKeyBorderWidth = Math.max(0, Math.min(3, soulPrefs.getInt(\"soulkeys_key_border_width\", 0)));\n"
        + "        final float soulFunctionKeyTint = Math.max(0, Math.min(100, soulPrefs.getInt(\"soulkeys_function_key_tint\", 100))) / 100.0f;\n"
        + "        final float keyCapInset = soulDensity * Math.max(0, soulPrefs.getInt(\"soulkeys_key_gap\", 2)) * 0.5f;\n"
        + "        final float keyCapRadius = soulDensity * Math.max(4, Math.min(20, soulPrefs.getInt(\"soulkeys_key_radius\", 10)));\n"
        + "        final String soulPressAnimation = soulPrefs.getString(\"soulkeys_press_animation\", soulPrefs.getBoolean(\"soulkeys_press_scale\", true) ? \"spring\" : \"off\");\n"
        + "        final float soulPressIntensity = Math.max(50, Math.min(150, soulPrefs.getInt(\"soulkeys_press_intensity\", 100))) / 100.0f;\n"
        + "        final String soulTheme = soulPrefs.getString(\"soulkeys_theme\", \"phosphor\");\n"
        + "        canvas.drawColor(SoulKeysTheme.keyboardBackground(soulTheme));\n"
        + "        final int soulTextColor = SoulKeysTheme.text(soulTheme, mKeyTextColor);\n"
        + "        final int soulHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);\n"
        + "        final int soulAccentColor = SoulKeysTheme.accent(soulTheme);\n"
        + "        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n"
        + "        paintHint.setColor(soulHintColor);\n"
        + "        paintHint.setAlpha(Math.round(soulHintOpacity * 2.55f));\n"
        + "        String soulHintFont = soulHintPrefs.getString(\"soulkeys_hint_font\", \"system\");\n"
        + "        String soulHintFamily = \"monospace\".equals(soulHintFont) ? \"monospace\" : (\"serif\".equals(soulHintFont) ? \"serif\" : \"sans-serif\");\n"
        + "        paintHint.setTypeface(Typeface.create(soulHintFamily, Typeface.NORMAL));\n"
        + "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        final Paint soulKeyBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        soulKeyBorderPaint.setStyle(Paint.Style.STROKE);\n"
        + "        final Paint soulKeyPulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        soulKeyPulsePaint.setStyle(Paint.Style.STROKE);\n"
        + "        final Path keyContentClip = new Path();\n"
        + "        final RectF keyContentBounds = new RectF();\n"
        + "        final RectF soulKeyPulseBounds = new RectF();\n",
    )

    paint_color_anchor = "            paint.setColor(key.isCursor ? mKeyCursorColor : mKeyTextColor);"
    if base_text.count(paint_color_anchor) != 1:
        fail("Could not locate the key label color assignment")
    base_text = base_text.replace(
        paint_color_anchor,
        "            paint.setColor(key.isCursor ? soulCursorColor : soulTextColor);",
    )

    background_draw_anchor = """            float yscale = 1.0f;
            final Rect bounds = keyBackground.getBounds();
            if (key.width != bounds.right || key.height != bounds.bottom) {
                int minHeight = keyBackground.getMinimumHeight();
                if (minHeight > key.height) {
                    yscale = (float) key.height / minHeight;
                    keyBackground.setBounds(0, 0, key.width, minHeight);
                } else {
                    keyBackground.setBounds(0, 0, key.width, key.height);
                }
            }
            canvas.translate(key.x + kbdPaddingLeft, key.y + kbdPaddingTop);
            if (yscale != 1.0f) {
                canvas.save();
                canvas.scale(1.0f, yscale);
            }
            if (mBackgroundAlpha != 255) {
                keyBackground.setAlpha(mBackgroundAlpha);
            }
            keyBackground.draw(canvas);
            if (yscale != 1.0f)  canvas.restore();"""
    background_draw_replacement = """            canvas.save();
            canvas.translate(key.x + kbdPaddingLeft, key.y + kbdPaddingTop);
            boolean soulKeyPressed = false;
            boolean soulKeyChecked = false;
            boolean soulKeyFunction = false;
            for (int state : drawableState) {
                if (state == android.R.attr.state_pressed) soulKeyPressed = true;
                else if (state == android.R.attr.state_checked) soulKeyChecked = true;
                else if (state == android.R.attr.state_single) soulKeyFunction = true;
            }
            float soulPressRaw = getSoulPressProgress(key);
            float soulPressLimit = "spring".equals(soulPressAnimation) ? 1.12f : 1.0f;
            float soulPressVisual = "off".equals(soulPressAnimation)
                    ? (soulKeyPressed ? 1.0f : 0.0f)
                    : Math.max(0.0f, Math.min(soulPressLimit, soulPressRaw));
            float soulPressStrength = "impact".equals(soulPressAnimation) ? 0.075f
                    : ("bounce".equals(soulPressAnimation) ? 0.085f
                    : ("glow".equals(soulPressAnimation) ? 0.025f
                    : ("pulse".equals(soulPressAnimation) ? 0.06f
                    : ("squish".equals(soulPressAnimation) ? 0.09f
                    : ("tilt".equals(soulPressAnimation) ? 0.035f
                    : ("soft".equals(soulPressAnimation) ? 0.032f : 0.055f)))))) * soulPressIntensity;
            if (!"off".equals(soulPressAnimation)) {
                float pressProgress = Math.max(0.0f,
                        Math.min(soulPressLimit, soulPressRaw));
                float pressScaleX = 1.0f - pressProgress * soulPressStrength;
                float pressScaleY = pressScaleX;
                if ("squish".equals(soulPressAnimation)) {
                    pressScaleX = 1.0f + 0.025f * pressProgress * soulPressIntensity;
                    pressScaleY = 1.0f - 0.09f * pressProgress * soulPressIntensity;
                } else if ("tilt".equals(soulPressAnimation)) {
                    float direction = key.x + key.width * 0.5f
                            < mKeyboard.getMinWidth() * 0.5f ? 1.0f : -1.0f;
                    canvas.rotate(direction * 1.35f * pressProgress * soulPressIntensity,
                            key.width * 0.5f, key.height * 0.5f);
                    pressScaleX = 1.0f - 0.02f * pressProgress * soulPressIntensity;
                    pressScaleY = pressScaleX;
                }
                canvas.scale(pressScaleX, pressScaleY,
                        key.width * 0.5f, key.height * 0.5f);
            }
            float soulLayerProgress = getSoulLayerFrameProgress(key);
            if (mSoulLayerAnimator != null && soulLayerProgress < 1.0f) {
                float layerFold = Math.abs(2.0f * soulLayerProgress - 1.0f);
                float layerWave = (float) Math.sin(Math.PI * soulLayerProgress);
                float layerScaleX = 0.84f + 0.16f * layerFold;
                float layerScaleY = 0.94f + 0.06f * layerFold;
                float layerDirection = key.x + key.width * 0.5f
                        < mKeyboard.getMinWidth() * 0.5f ? -1.0f : 1.0f;
                canvas.rotate(layerDirection * 2.6f * layerWave,
                        key.width * 0.5f, key.height * 0.5f);
                canvas.scale(layerScaleX, layerScaleY,
                        key.width * 0.5f, key.height * 0.5f);
            }
            float soulShiftProgress = getSoulShiftFrameProgress(key);
            if (mSoulShiftAnimator != null && soulShiftProgress < 1.0f) {
                float shiftWave = (float) Math.sin(Math.PI * soulShiftProgress);
                boolean soulShiftKey = key.codes != null && key.codes.length > 0
                        && key.codes[0] == Keyboard.KEYCODE_SHIFT;
                float shiftStrength = soulShiftKey ? 1.8f : 1.0f;
                canvas.rotate(shiftWave * shiftStrength,
                        key.width * 0.5f, key.height * 0.5f);
                float shiftScale = 1.0f - 0.025f * shiftWave;
                canvas.scale(shiftScale, shiftScale,
                        key.width * 0.5f, key.height * 0.5f);
            }
            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));
            int soulKeyRestColor;
            if (soulKeyChecked) {
                soulKeyRestColor = SoulKeysTheme.pressedBackground(soulTheme);
            } else {
                int soulKeyBaseFillColor = SoulKeysTheme.background(soulTheme);
                if ("accent".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = soulAccentColor;
                } else if ("function".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = SoulKeysTheme.functionBackground(soulTheme);
                } else if ("custom".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = soulConfiguredKeyFillColor;
                }
                if (soulKeyFunction && !"function".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = blendSoulMotionColor(
                            soulKeyBaseFillColor,
                            SoulKeysTheme.functionBackground(soulTheme), soulFunctionKeyTint);
                }
                soulKeyRestColor = soulKeyBaseFillColor;
            }
            int soulKeyBackgroundColor = blendSoulMotionColor(
                    soulKeyRestColor, SoulKeysTheme.pressedBackground(soulTheme), soulPressVisual);
            if (mSoulLayerAnimator != null && soulLayerProgress < 1.0f) {
                float transitionPulse = 0.18f
                        * (float) Math.sin(Math.PI * soulLayerProgress);
                soulKeyBackgroundColor = blendSoulMotionColor(
                        soulKeyBackgroundColor, soulAccentColor, transitionPulse);
            }
            if (mSoulShiftAnimator != null && soulShiftProgress < 1.0f) {
                float shiftPulse = 0.13f
                        * (float) Math.sin(Math.PI * soulShiftProgress);
                soulKeyBackgroundColor = blendSoulMotionColor(
                        soulKeyBackgroundColor, soulAccentColor, shiftPulse);
            }
            if (soulPressVisual > 0.001f && !"off".equals(soulPressAnimation)) {
                soulKeyPulsePaint.setColor(soulAccentColor);
                int glowPasses = "glow".equals(soulPressAnimation) ? 3 : 1;
                for (int glowPass = 0; glowPass < glowPasses; glowPass++) {
                    soulKeyPulseBounds.set(keyContentBounds);
                    float spread = "glow".equals(soulPressAnimation)
                            ? (0.8f + glowPass * 1.7f) * soulPressIntensity * soulDensity
                            : ("pulse".equals(soulPressAnimation)
                                    ? (1.0f - Math.min(1.0f, soulPressVisual)) * 2.5f * soulPressIntensity * soulDensity
                                    : 0.0f);
                    soulKeyPulseBounds.inset(-soulDensity - spread, -soulDensity - spread);
                    int pulseAlpha = "impact".equals(soulPressAnimation) ? 82
                            : ("glow".equals(soulPressAnimation) ? 76 - glowPass * 18
                                    : ("pulse".equals(soulPressAnimation) ? 132 : 60));
                    soulKeyPulsePaint.setAlpha(Math.max(0, Math.min(255,
                            Math.round(pulseAlpha * Math.min(1.0f, soulPressVisual)
                                    * (mBackgroundAlpha / 255.0f)))));
                    float stroke = "impact".equals(soulPressAnimation) ? 1.1f
                            : ("glow".equals(soulPressAnimation) ? 1.5f - glowPass * 0.3f
                                    : ("pulse".equals(soulPressAnimation) ? 1.35f : 0.75f));
                    soulKeyPulsePaint.setStrokeWidth(soulDensity * stroke);
                    canvas.drawRoundRect(soulKeyPulseBounds,
                            soulKeyDrawRadius + soulDensity + spread,
                            soulKeyDrawRadius + soulDensity + spread, soulKeyPulsePaint);
                }
            }
            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);
            soulKeyBackgroundPaint.setAlpha(mBackgroundAlpha);
            canvas.drawRoundRect(keyContentBounds, keyCapRadius, keyCapRadius,
                    soulKeyBackgroundPaint);
            if (soulKeyBorderWidth > 0) {
                soulKeyBorderPaint.setColor(SoulKeysTheme.functionBackground(soulTheme));
                soulKeyBorderPaint.setAlpha(Math.max(0, Math.min(255, mBackgroundAlpha)));
                soulKeyBorderPaint.setStrokeWidth(soulDensity * soulKeyBorderWidth);
                float borderInset = soulDensity * soulKeyBorderWidth * 0.5f;
                RectF borderBounds = new RectF(keyContentBounds);
                borderBounds.inset(borderInset, borderInset);
                canvas.drawRoundRect(borderBounds, Math.max(0.0f, keyCapRadius - borderInset),
                        Math.max(0.0f, keyCapRadius - borderInset), soulKeyBorderPaint);
            }
            keyContentClip.reset();
            keyContentClip.addRoundRect(keyContentBounds, keyCapRadius,
                    keyCapRadius, Path.Direction.CW);
            canvas.clipPath(keyContentClip);"""
    if base_text.count(background_draw_anchor) != 1:
        fail("Could not locate the upstream key-background drawing block")
    base_text = base_text.replace(background_draw_anchor, background_draw_replacement)


    # Scale primary labels and corner hints from SoulKeys appearance preferences.
    label_scales = (
        ("labelSize = (int)(mLabelTextSize * mLabelScale);",
         "labelSize = (int)(mLabelTextSize * mLabelScale * soulLabelScale);", 1),
        ("labelSize = (int)(mKeyTextSize * mLabelScale);",
         "labelSize = (int)(mKeyTextSize * mLabelScale * soulLabelScale);", 1),
        ("int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale);",
         "int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale * soulLabelScale * soulHintScale);", 2),
    )
    for old_label, new_label, expected_count in label_scales:
        if base_text.count(old_label) != expected_count:
            fail("Could not locate all upstream key-label size calculations")
        base_text = base_text.replace(old_label, new_label)

    font_anchor = "                paint.setFakeBoldText(key.isCursor);\n"
    if base_text.count(font_anchor) != 1:
        fail("Could not locate the key label typeface assignment")
    font_replacement = """                if ("monospace".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.MONOSPACE);
                } else if ("sans".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.SANS_SERIF);
                } else if ("serif".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.SERIF);
                }
    """ + font_anchor
    base_text = base_text.replace(font_anchor, font_replacement)

    key_restore_anchor = "            canvas.translate(-key.x - kbdPaddingLeft, -key.y - kbdPaddingTop);\n"
    if base_text.count(key_restore_anchor) != 1:
        fail("Could not locate the per-key canvas restore")
    base_text = base_text.replace(key_restore_anchor, "            canvas.restore();\n")


    preview_time_anchor = "    protected int mPopupPreviewDisplayedY;"
    if base_text.count(preview_time_anchor) != 1:
        fail("Could not locate the preview timestamp field anchor")
    base_text = base_text.replace(
        preview_time_anchor,
        preview_time_anchor + "\n"
        "    private long mSoulKeysPreviewShownAt;",
    )

    dismiss_preview_anchor = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), delay);
            }
        }"""
    dismiss_preview_replacement = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                long elapsed = SystemClock.uptimeMillis() - mSoulKeysPreviewShownAt;
                SharedPreferences previewPrefs =
                        PreferenceManager.getDefaultSharedPreferences(getContext());
                long minimumVisible = Math.max(120L, Math.min(360L,
                        previewPrefs.getInt("soulkeys_preview_duration", 180)));
                long remaining = Math.max(0L, minimumVisible - elapsed);
                long hideDelay = Math.max(0L, Math.min(300L,
                        previewPrefs.getInt("soulkeys_preview_hide_delay", 0)));
                long maximumVisible = Math.max(200L, Math.min(2000L,
                        previewPrefs.getInt("soulkeys_preview_max_duration", 900)));
                boolean holdVisibleWhilePressed =
                        previewPrefs.getBoolean("soulkeys_preview_hold_visible", true);
                long maximumRemaining = holdVisibleWhilePressed
                        ? maximumVisible : Math.max(0L, maximumVisible - elapsed);
                removeMessages(MSG_DISMISS_PREVIEW);
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW),
                        Math.min(Math.max(delay + hideDelay, remaining), maximumRemaining));
            }
        }

        public void scheduleMaximumPreviewDismiss(long delay) {
            removeMessages(MSG_DISMISS_PREVIEW);
            sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), Math.max(0L, delay));
        }"""
    if base_text.count(dismiss_preview_anchor) != 1:
        fail("Could not locate the preview dismissal timer")
    base_text = base_text.replace(dismiss_preview_anchor, dismiss_preview_replacement)

    preview_typeface_anchor = "mPreviewText.setTypeface(mKeyTextStyle);"
    if base_text.count(preview_typeface_anchor) != 1:
        fail("Could not locate the preview typeface assignment")
    base_text = base_text.replace(
        preview_typeface_anchor,
        'mPreviewText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));\n'
        '        mPreviewText.setTextSize(Math.max(20, Math.min(34, soulPreviewPrefs.getInt("soulkeys_preview_size", 26))));',
    )
    # The pinned upstream showKey() method lives in LatinKeyboardBaseView.
    # Hide all non-printable previews before any label/icon rendering.
    preview_key_anchor = """        if (key == null)
            return;
        //Log.i(TAG, "showKey() for " + this);"""
    preview_key_replacement = """        if (key == null)
            return;
        SharedPreferences soulPreviewPrefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        if (!soulPreviewPrefs.getBoolean("soulkeys_preview_enabled", true)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        // Optional short text labels can be previewed; modifier and icon keys stay excluded.
        boolean allowSpecialPreview =
                soulPreviewPrefs.getBoolean("soulkeys_preview_special_keys", false);
        boolean validPreviewLabel = key.label != null && key.label.length() > 0
                && key.label.length() <= (allowSpecialPreview ? 8 : 1)
                && !key.label.toString().trim().isEmpty();
        boolean invalidPreviewCharacter = false;
        if (validPreviewLabel) {
            for (int i = 0; i < key.label.length(); i++) {
                if (Character.isISOControl(key.label.charAt(i))) invalidPreviewCharacter = true;
            }
        }
        if (key.modifier || key.icon != null || key.codes == null
                || key.codes.length == 0 || (!allowSpecialPreview && key.codes[0] <= 0)
                || !validPreviewLabel || invalidPreviewCharacter
                || (!allowSpecialPreview && key.label.length() != 1)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        if (!mPreviewPopup.isShowing()) {
            mSoulKeysPreviewShownAt = SystemClock.uptimeMillis();
        }
        //Log.i(TAG, "showKey() for " + this);"""
    if base_text.count(preview_key_anchor) != 1:
        fail("Could not locate the upstream showKey preview method in LatinKeyboardBaseView")
    base_text = base_text.replace(preview_key_anchor, preview_key_replacement)
    preview_style_anchor = "        mPreviewText.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),"
    if base_text.count(preview_style_anchor) != 1:
        fail("Could not locate the preview measurement point")
    preview_style = """        String soulPreviewFont = soulPreviewPrefs.getString("soulkeys_preview_font", "system");
        String soulPreviewFamily = "monospace".equals(soulPreviewFont) ? "monospace"
                : ("serif".equals(soulPreviewFont) ? "serif" : "sans-serif");
        String soulPreviewWeight = soulPreviewPrefs.getString("soulkeys_preview_weight", "medium");
        int soulPreviewTypefaceStyle = "regular".equals(soulPreviewWeight)
                ? Typeface.NORMAL : Typeface.BOLD;
        mPreviewText.setTypeface(Typeface.create(soulPreviewFamily, soulPreviewTypefaceStyle));
        int soulPreviewTextSize = Math.max(20, Math.min(34,
                soulPreviewPrefs.getInt("soulkeys_preview_size", 26)));
        if (key.label.length() > 1) {
            soulPreviewTextSize = Math.max(12,
                    soulPreviewTextSize - (key.label.length() - 1) * 2);
        }
        mPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, soulPreviewTextSize);
        String soulPreviewTextColor = soulPreviewPrefs.getString("soulkeys_preview_text_color", "accent");
        String soulPreviewTheme = soulPreviewPrefs.getString("soulkeys_theme", "phosphor");
        int soulPreviewForeground = "key".equals(soulPreviewTextColor)
                ? SoulKeysTheme.text(soulPreviewTheme, mKeyTextColor)
                : SoulKeysTheme.accent(soulPreviewTheme);
        if ("custom".equals(soulPreviewTextColor)) {
            try {
                soulPreviewForeground = Color.parseColor(
                        soulPreviewPrefs.getString("soulkeys_preview_custom_text_color", "#B8E49B"));
            } catch (IllegalArgumentException ignored) { }
        }
        int soulPreviewOpacity = Math.max(20, Math.min(100,
                soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
        soulPreviewForeground = Color.argb(Math.round(soulPreviewOpacity * 2.55f),
                Color.red(soulPreviewForeground), Color.green(soulPreviewForeground),
                Color.blue(soulPreviewForeground));
        mPreviewText.setTextColor(soulPreviewForeground);
        float soulPreviewDensity = getResources().getDisplayMetrics().density;
        int soulPreviewPadding = Math.max(0, Math.min(16,
                soulPreviewPrefs.getInt("soulkeys_preview_padding", 5)));
        int soulPreviewPaddingPx = Math.round(soulPreviewPadding * soulPreviewDensity);
        mPreviewText.setPadding(soulPreviewPaddingPx, soulPreviewPaddingPx,
                soulPreviewPaddingPx, soulPreviewPaddingPx);
        String soulPreviewBackground = soulPreviewPrefs.getString("soulkeys_preview_background", "none");
        int soulPreviewShadow = Math.max(0, Math.min(12,
                soulPreviewPrefs.getInt("soulkeys_preview_shadow", 0)));
        if ("none".equals(soulPreviewBackground)) {
            if (soulPreviewShadow > 0) {
                android.graphics.drawable.GradientDrawable transparentSurface =
                        new android.graphics.drawable.GradientDrawable();
                transparentSurface.setColor(Color.TRANSPARENT);
                mPreviewText.setBackgroundDrawable(transparentSurface);
            } else {
                mPreviewText.setBackgroundDrawable(null);
            }
        } else {
            String soulPreviewBackgroundColor = soulPreviewPrefs.getString(
                    "soulkeys_preview_background_color", "surface");
            int soulPreviewFill = "accent".equals(soulPreviewBackgroundColor)
                    ? SoulKeysTheme.accent(soulPreviewTheme)
                    : ("key".equals(soulPreviewBackgroundColor)
                        ? SoulKeysTheme.pressedBackground(soulPreviewTheme)
                        : SoulKeysTheme.background(soulPreviewTheme));
            int soulPreviewBackgroundOpacity = Math.max(20, Math.min(100,
                    soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
            if ("translucent".equals(soulPreviewBackground)) {
                soulPreviewBackgroundOpacity = Math.min(soulPreviewBackgroundOpacity, 65);
            }
            soulPreviewFill = Color.argb(Math.round(soulPreviewBackgroundOpacity * 2.55f),
                    Color.red(soulPreviewFill), Color.green(soulPreviewFill),
                    Color.blue(soulPreviewFill));
            android.graphics.drawable.GradientDrawable soulPreviewSurface =
                    new android.graphics.drawable.GradientDrawable();
            soulPreviewSurface.setColor(soulPreviewFill);
            String soulPreviewShape = soulPreviewPrefs.getString("soulkeys_preview_shape", "rounded");
            float soulPreviewRadius = Math.max(0, Math.min(24,
                    soulPreviewPrefs.getInt("soulkeys_preview_radius", 8))) * soulPreviewDensity;
            if ("pill".equals(soulPreviewShape)) soulPreviewRadius = 36 * soulPreviewDensity;
            else if ("square".equals(soulPreviewShape)) soulPreviewRadius = 0;
            else if ("keycap".equals(soulPreviewShape)) soulPreviewRadius = 5 * soulPreviewDensity;
            soulPreviewSurface.setCornerRadius(soulPreviewRadius);
            int soulPreviewBorder = Math.max(0, Math.min(3,
                    soulPreviewPrefs.getInt("soulkeys_preview_border_width", 0)));
            if (soulPreviewBorder > 0) {
                soulPreviewSurface.setStroke(Math.max(1,
                        Math.round(soulPreviewBorder * soulPreviewDensity)),
                        SoulKeysTheme.accent(soulPreviewTheme));
            }
            mPreviewText.setBackgroundDrawable(soulPreviewSurface);
        }
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mPreviewText.setElevation(soulPreviewShadow * soulPreviewDensity);
        }
        """ + preview_style_anchor
    base_text = base_text.replace(preview_style_anchor, preview_style)

    old_background = """        // Set the preview background state.
        // Retrieve and cache the popup keyboard if any.
        boolean hasPopup = (getLongPressKeyboard(key) != null);
        // Set background manually, the StateListDrawable doesn't work.
        mPreviewText.setBackgroundDrawable(getResources().getDrawable(hasPopup ? R.drawable.keyboard_key_feedback_more_background : R.drawable.keyboard_key_feedback_background));"""
    new_background = """        // The appearance is already supplied by the independent SoulKeys preview preferences."""
    if base_text.count(old_background) != 1:
        fail("LatinKeyboardBaseView preview-background anchor changed upstream")
    base_text = base_text.replace(old_background, new_background)

    popup_dimensions_anchor = """        int popupWidth = Math.max(mPreviewText.getMeasuredWidth(), key.width
                + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        final int popupHeight = mPreviewHeight;"""
    popup_dimensions_replacement = """        int popupWidth = Math.max(mPreviewText.getMeasuredWidth(), key.width
                + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        int fixedPreviewWidth = Math.max(0, Math.min(96,
                soulPreviewPrefs.getInt("soulkeys_preview_width", 0)));
        if (fixedPreviewWidth > 0) {
            popupWidth = Math.max(popupWidth,
                    Math.round(fixedPreviewWidth * soulPreviewDensity));
        }
        final int popupHeight = Math.round(Math.max(32, Math.min(72,
                soulPreviewPrefs.getInt("soulkeys_preview_height", 44)))
                * soulPreviewDensity);"""
    if base_text.count(popup_dimensions_anchor) != 1:
        fail("Could not locate popup width and height calculation")
    base_text = base_text.replace(popup_dimensions_anchor, popup_dimensions_replacement)

    popup_position_anchor = """        int popupPreviewX = key.x - (popupWidth - key.width) / 2;
        int popupPreviewY = key.y - popupHeight + mPreviewOffset;"""
    popup_position_replacement = """        int popupPreviewX;
        int popupPreviewY;
        if ("centered".equals(soulPreviewPrefs.getString("soulkeys_preview_position", "above_key"))) {
            popupPreviewX = (getWidth() - popupWidth) / 2;
            popupPreviewY = -popupHeight + mPreviewOffset;
        } else {
            popupPreviewX = key.x - (popupWidth - key.width) / 2;
            popupPreviewY = key.y - popupHeight + mPreviewOffset;
        }"""
    if base_text.count(popup_position_anchor) != 1:
        fail("Could not locate popup position calculation")
    base_text = base_text.replace(popup_position_anchor, popup_position_replacement)

    popup_offset_anchor = """        popupPreviewX += mOffsetInWindow[0];
        popupPreviewY += mOffsetInWindow[1];"""
    popup_offset_replacement = """        popupPreviewX += mOffsetInWindow[0]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_x", 0))) * soulPreviewDensity);
        popupPreviewY += mOffsetInWindow[1]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_y", 0))) * soulPreviewDensity);
        int displayWidth = getResources().getDisplayMetrics().widthPixels;
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, displayWidth - popupWidth)));"""
    if base_text.count(popup_offset_anchor) != 1:
        fail("Could not locate popup window offset calculation")
    base_text = base_text.replace(popup_offset_anchor, popup_offset_replacement)

    popup_fallback_anchor = """        if (popupPreviewY + mWindowY < 0) {
            // If the key you're pressing is on the left side of the keyboard, show the popup on
            // the right, offset by enough to see at least one key to the left/right.
            if (key.x + key.width <= getWidth() / 2) {
                popupPreviewX += (int) (key.width * 2.5);
            } else {
                popupPreviewX -= (int) (key.width * 2.5);
            }
            popupPreviewY += popupHeight;
        }

        if (mPreviewPopup.isShowing()) {"""
    if base_text.count(popup_fallback_anchor) != 1:
        fail("Could not locate popup fallback for final screen-edge clamping")
    popup_fallback_replacement = popup_fallback_anchor.replace(
        "        if (mPreviewPopup.isShowing()) {",
        """        // Clamp after fallback placement so the final popup never crosses screen edges.
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, getWidth() - popupWidth)));
        int displayHeight = getResources().getDisplayMetrics().heightPixels;
        popupPreviewY = Math.max(-mWindowY, Math.min(popupPreviewY,
                displayHeight - popupHeight - mWindowY));

        if (mPreviewPopup.isShowing()) {""",
    )
    base_text = base_text.replace(popup_fallback_anchor, popup_fallback_replacement)

    # Animate the preview glyph itself so all six popup styles behave consistently.
    # The motion helpers own popup entry, label handoff and delayed exit animation.
    base_view.write_text(base_text, encoding="utf-8")

def prepare_ime_navigation_bar(java_dir: Path) -> None:
    """Hide the system IME caption bar without drawing replacement navigation controls."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")

    window_import = "import android.view.Window;\n"
    if text.count(window_import) != 1:
        fail("Could not locate the LatinIME Window import")
    text = text.replace(
        window_import,
        window_import
        + "import android.view.WindowInsets;\n"
        + "import android.view.WindowInsetsController;\n",
    )

    input_view_anchor = """    @Override
    public View onCreateInputView() {"""
    input_view_code = """    private void hideSoulKeysImeNavigationBar() {
        if (Build.VERSION.SDK_INT < 30) {
            return;
        }
        final android.app.Dialog imeDialog = getWindow();
        final Window imeWindow = imeDialog != null ? imeDialog.getWindow() : null;
        if (imeWindow == null) {
            return;
        }
        final View imeDecor = imeWindow.getDecorView();
        // Keep the legacy immersive request as an OEM compatibility fallback.
        final int navigationFlags = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        imeDecor.setSystemUiVisibility(navigationFlags);

        final WindowInsetsController controller = imeWindow.getInsetsController();
        if (controller != null) {
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsets.Type.navigationBars()
                    | WindowInsets.Type.captionBar());
        }
        // Apply again after attachment because the IME decor may receive its insets later.
        imeDecor.post(() -> {
            imeDecor.setSystemUiVisibility(navigationFlags);
            final WindowInsetsController retryController = imeWindow.getInsetsController();
            if (retryController != null) {
                retryController.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                retryController.hide(WindowInsets.Type.navigationBars()
                        | WindowInsets.Type.captionBar());
            }
        });
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        hideSoulKeysImeNavigationBar();
    }

    @Override
    public View onCreateInputView() {"""
    if text.count(input_view_anchor) != 1:
        fail("Could not locate LatinIME.onCreateInputView")
    text = text.replace(input_view_anchor, input_view_code)

    start_input_anchor = "    public void onStartInputView(EditorInfo attribute, boolean restarting) {\n"
    if text.count(start_input_anchor) != 1:
        fail("Could not locate LatinIME.onStartInputView")
    text = text.replace(
        start_input_anchor,
        start_input_anchor + "        hideSoulKeysImeNavigationBar();\n",
    )

    ime.write_text(text, encoding="utf-8")
