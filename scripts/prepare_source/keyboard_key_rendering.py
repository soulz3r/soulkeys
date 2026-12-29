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
        + "        final float soulHintScale = Math.max(0.60f, Math.min(1.40f, SoulKeysKeyboardSettings.integer(soulHintPrefs, \"soulkeys_hint_scale\") / 100.0f));\n"
        + "        final int soulHintOpacity = Math.max(10, Math.min(100, SoulKeysKeyboardSettings.integer(soulHintPrefs, \"soulkeys_hint_opacity\")));\n"
        + "        final int soulHintOffsetX = Math.max(-12, Math.min(12, SoulKeysKeyboardSettings.integer(soulHintPrefs, \"soulkeys_hint_offset_x\")));\n"
        + "        final int soulHintOffsetY = Math.max(-12, Math.min(12, SoulKeysKeyboardSettings.integer(soulHintPrefs, \"soulkeys_hint_offset_y\")));\n"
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
         "float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * 12/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
        ("int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10;",
         "float baseline = padding.top + keyCapInset + stylePaddingY + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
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
        + "        final float soulLabelScale = SoulKeysKeycapGeometry.globalLabelScale(SoulKeysKeyboardSettings.integer(soulPrefs, \"soulkeys_key_label_scale\"));\n"
        + "        final float soulFunctionKeyTint = Math.max(0, Math.min(100, SoulKeysKeyboardSettings.integer(soulPrefs, \"soulkeys_function_key_tint\"))) / 100.0f;\n"
        + "        final float keyCapInset = soulDensity * Math.max(0, Math.min(6, SoulKeysKeyboardSettings.integer(soulPrefs, \"soulkeys_key_gap\"))) * 0.5f;\n"
        + "        String soulTheme = \"phosphor\";\n"
        + "        try { String configuredSoulTheme = soulPrefs.getString(\"soulkeys_theme\", \"phosphor\"); if (SoulKeysTheme.isValid(configuredSoulTheme)) soulTheme = configuredSoulTheme; } catch (RuntimeException ignored) { }\n"
        + "        canvas.drawColor(SoulKeysTheme.keyboardBackground(soulTheme));\n"
        + "        final int soulTextColor = SoulKeysTheme.text(soulTheme, mKeyTextColor);\n"
        + "        final int soulHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);\n"
        + "        final int soulAccentColor = SoulKeysTheme.accent(soulTheme);\n"
        + "        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n"
        + "        final SoulKeysKeyStyleOverrides.Snapshot soulKeyStyleSnapshot = SoulKeysKeyStyleOverrides.snapshot(soulPrefs);\n"
        + "        final boolean soulPrimaryLabelsVisible = SoulKeysKeyboardSettings.bool(soulPrefs, \"soulkeys_key_labels_visible\");\n"
        + "        paintHint.setColor(soulHintColor);\n"
        + "        paintHint.setAlpha(255);\n"
        + "        String soulHintFont = SoulKeysKeyboardSettings.string(soulHintPrefs, \"soulkeys_hint_font\");\n"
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
        "            final SoulKeysKeyStyleOverrides.Style soulKeyStyle =\n"
        "                    soulKeyStyleSnapshot.resolve(key);\n"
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
            for (int state : drawableState) {
                if (state == android.R.attr.state_pressed) soulKeyPressed = true;
                else if (state == android.R.attr.state_checked) soulKeyChecked = true;
            }
            boolean soulKeyFunction =
                    SoulKeysKeyIdentity.isFunctionClass(soulKeyStyle.keyClass);
            final String soulKeyPressAnimation = soulKeyStyle.pressAnimation;
            final float soulPressIntensity = Math.max(0.0f,
                    Math.min(2.0f, soulKeyStyle.pressIntensity / 100.0f));
            final int soulKeyPressColor = soulKeyStyle.pressColor;
            float soulPressRaw = getSoulPressProgress(key);
            boolean soulPressAnimationEnabled = SoulKeysInteractionMotion.isAnimationEnabled(
                    soulKeyPressAnimation, SoulKeysPreferences.getBoolean(soulPrefs, "soulkeys_reduce_motion", false));
            float soulPressVisual = !soulPressAnimationEnabled
                    ? (soulKeyPressed ? 1.0f : 0.0f)
                    : Math.max(0.0f, Math.min(1.0f, soulPressRaw));
            SoulKeysInteractionMotion.Frame soulPressFrame =
                    !soulPressAnimationEnabled ? null
                    : SoulKeysInteractionMotion.evaluatePress(
                            soulKeyPressAnimation, soulPressVisual,
                            SoulKeysInteractionMotion.reusableFrame());
            if (soulPressFrame != null) {
                float scaleX = 1.0f
                        + (soulPressFrame.scaleX - 1.0f) * soulPressIntensity;
                float scaleY = 1.0f
                        + (soulPressFrame.scaleY - 1.0f) * soulPressIntensity;
                canvas.translate(soulPressFrame.translateX * soulDensity * soulPressIntensity,
                        soulPressFrame.translateY * soulDensity * soulPressIntensity);
                canvas.rotate(soulPressFrame.rotation * soulPressIntensity,
                        key.width * 0.5f, key.height * 0.5f);
                canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY),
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
                if ("accent".equals(soulKeyStyle.fillMode)) {
                    soulKeyBaseFillColor = soulAccentColor;
                } else if ("function".equals(soulKeyStyle.fillMode)) {
                    soulKeyBaseFillColor = SoulKeysTheme.functionBackground(soulTheme);
                } else if ("custom".equals(soulKeyStyle.fillMode)) {
                    soulKeyBaseFillColor = soulKeyStyle.fillColor;
                }
                if (soulKeyFunction && !"function".equals(soulKeyStyle.fillMode)) {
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
            if (soulPressFrame != null && soulPressFrame.colorMix > 0.001f) {
                soulKeyBackgroundColor = blendSoulMotionColor(
                        soulKeyBackgroundColor, soulKeyPressColor,
                        soulPressFrame.colorMix * soulPressIntensity);
            }
            if (soulPressFrame != null && (soulPressFrame.glow > 0.001f
                    || soulPressFrame.ripple > 0.001f)) {
                canvas.save();
                canvas.clipRect(0.0f, 0.0f, key.width, key.height);
                soulKeyPulsePaint.setColor(soulKeyPressColor);
                int glowPasses = soulPressFrame.glow > 0.62f ? 3 : 1;
                for (int glowPass = 0; glowPass < glowPasses; glowPass++) {
                    soulKeyPulseBounds.set(keyContentBounds);
                    float spread = (soulPressFrame.glow * 2.4f
                            + soulPressFrame.ripple * 3.2f
                            + glowPass * 1.25f) * soulPressIntensity * soulDensity;
                    soulKeyPulseBounds.inset(-soulDensity - spread, -soulDensity - spread);
                    float strength = Math.max(soulPressFrame.glow,
                            soulPressFrame.ripple * 0.65f);
                    int pulseAlpha = Math.max(0, Math.min(190,
                            Math.round(150.0f * strength * soulPressIntensity
                                    * (mBackgroundAlpha / 255.0f)
                                    * (1.0f - glowPass * 0.22f))));
                    pulseAlpha = pulseAlpha * Color.alpha(soulKeyPressColor) / 255;
                    soulKeyPulsePaint.setAlpha(pulseAlpha);
                    soulKeyPulsePaint.setStrokeWidth(soulDensity
                            * Math.max(0.5f, 1.5f - glowPass * 0.28f));
                    canvas.drawRoundRect(soulKeyPulseBounds,
                            soulKeyDrawRadius + soulDensity + spread,
                            soulKeyDrawRadius + soulDensity + spread, soulKeyPulsePaint);
                }
                canvas.restore();
            }
            soulKeyBackgroundPaint.setColor(SoulKeysTheme.withOpacity(
                    soulKeyBackgroundColor, Math.max(0, Math.min(100,
                            Math.round(mBackgroundAlpha * soulKeyStyle.fillOpacity / 255.0f)))));
            soulKeyBackgroundPaint.setAlpha(255);
            canvas.drawRoundRect(keyContentBounds, keyCapRadius, keyCapRadius,
                    soulKeyBackgroundPaint);
            if (soulKeyStyle.borderWidth > 0) {
                soulKeyBorderPaint.setColor(SoulKeysTheme.withOpacity(
                        soulKeyStyle.borderColor, Math.max(0, Math.min(100,
                                Math.round(mBackgroundAlpha * 100.0f / 255.0f)))));
                soulKeyBorderPaint.setAlpha(255);
                soulKeyBorderPaint.setStrokeWidth(soulDensity * soulKeyStyle.borderWidth);
                float borderInset = soulDensity * soulKeyStyle.borderWidth * 0.5f;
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
         "labelSize = (int)(mLabelTextSize * mLabelScale * SoulKeysKeycapGeometry.labelScale(SoulKeysKeyboardSettings.integer(soulPrefs, \"soulkeys_key_label_scale\"), soulKeyStyle.labelScale));", 1),
        ("labelSize = (int)(mKeyTextSize * mLabelScale);",
         "labelSize = (int)(mKeyTextSize * mLabelScale * SoulKeysKeycapGeometry.labelScale(SoulKeysKeyboardSettings.integer(soulPrefs, \"soulkeys_key_label_scale\"), soulKeyStyle.labelScale));", 1),
        ("int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale);",
         "int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale * soulLabelScale * soulHintScale);", 2),
    )
    for old_label, new_label, expected_count in label_scales:
        if base_text.count(old_label) != expected_count:
            fail("Could not locate all upstream key-label size calculations")
        base_text = base_text.replace(old_label, new_label)

    label_fit_anchor = """                paint.setTextSize(labelSize);

                final int labelHeight = getLabelHeight(paint, labelSize);"""
    label_fit_replacement = """                int soulFittedLabelSize = labelSize;
                paint.setTextSize(soulFittedLabelSize);
                float soulMeasuredLabelWidth = Math.max(1.0f, paint.measureText(label));
                int soulMeasuredLabelHeight = Math.max(1,
                        getLabelHeight(paint, soulFittedLabelSize));
                float soulLabelFit = SoulKeysKeycapGeometry.textScale(
                        keyContentBounds.width(), keyContentBounds.height(),
                        soulMeasuredLabelWidth, soulMeasuredLabelHeight);
                if (soulLabelFit < 1.0f) {
                    soulFittedLabelSize = Math.max(1,
                            Math.round(soulFittedLabelSize * soulLabelFit));
                    paint.setTextSize(soulFittedLabelSize);
                }
                final int labelHeight = getLabelHeight(paint, soulFittedLabelSize);"""
    if base_text.count(label_fit_anchor) != 1:
        fail("Could not locate the primary key-label measurement block")
    base_text = base_text.replace(label_fit_anchor, label_fit_replacement)

    font_anchor = "                paint.setFakeBoldText(key.isCursor);\n"
    if base_text.count(font_anchor) != 1:
        fail("Could not locate the key label typeface assignment")
    font_replacement = """                if ("monospace".equals(soulKeyStyle.font)) {
                    paint.setTypeface(Typeface.MONOSPACE);
                } else if ("sans".equals(soulKeyStyle.font)) {
                    paint.setTypeface(Typeface.SANS_SERIF);
                } else if ("serif".equals(soulKeyStyle.font)) {
                    paint.setTypeface(Typeface.SERIF);
                }
    """ + font_anchor
    base_text = base_text.replace(font_anchor, font_replacement)

    key_restore_anchor = "            canvas.translate(-key.x - kbdPaddingLeft, -key.y - kbdPaddingTop);\n"
    if base_text.count(key_restore_anchor) != 1:
        fail("Could not locate the per-key canvas restore")
    base_text = base_text.replace(key_restore_anchor, "            canvas.restore();\n")
    return base_text
