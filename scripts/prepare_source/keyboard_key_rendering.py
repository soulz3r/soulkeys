"""Keycap drawing, hint placement and press-state rendering."""

from .common import *


def prepare_keyboard_key_rendering(base_text: str) -> str:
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
    return base_text
