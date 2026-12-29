"""Keyboard appearance and drawable preparation."""

from .common import *


def prepare_keyboard_appearance(java_dir: Path) -> None:
    """Apply the independent keycap, primary-label and hint preferences to the renderer."""
    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")

    def replace_once(old: str, new: str, description: str) -> None:
        nonlocal source
        count = source.count(old)
        if count != 1:
            fail(f"Could not locate {description} in the generated keyboard renderer (found {count})")
        source = source.replace(old, new)

    replace_once(
        '        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n',
        '''        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);
        final String soulKeyShape = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_shape");
        final String soulKeyFillMode = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_fill");
        final String soulKeyFillCustomColor = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_fill_custom_color");
        int soulConfiguredKeyFillColor = SoulKeysTheme.background(soulTheme);
        if ("custom".equals(soulKeyFillMode)) {
            try {
                soulConfiguredKeyFillColor = Color.parseColor(soulKeyFillCustomColor);
            } catch (IllegalArgumentException ignored) { }
        }
        final int soulKeyShadow = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_shadow");
        final String soulKeyLabelWeight = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_weight");
        final String soulKeyLabelColorMode = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_color");
        final int soulKeyLabelOpacity = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_label_opacity");
        final int soulKeyLabelOffsetY = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_label_offset_y");
        final String soulKeyLabelAlignment = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_alignment");
        int soulConfiguredLabelColor = soulTextColor;
        if ("accent".equals(soulKeyLabelColorMode)) soulConfiguredLabelColor = soulAccentColor;
        else if ("muted".equals(soulKeyLabelColorMode)) soulConfiguredLabelColor = soulHintColor;
        else if ("custom".equals(soulKeyLabelColorMode)) {
            try {
                soulConfiguredLabelColor = Color.parseColor(
                        SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
        final String soulHintWeight = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_weight");
        final String soulHintColorMode = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_color");
        final String soulHintAlignment = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_alignment");
        int soulConfiguredHintColor = soulHintColor;
        if ("accent".equals(soulHintColorMode)) soulConfiguredHintColor = soulAccentColor;
        else if ("muted".equals(soulHintColorMode)) soulConfiguredHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);
        else if ("custom".equals(soulHintColorMode)) {
            try {
                soulConfiguredHintColor = Color.parseColor(
                        SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
''',
        "keyboard appearance preference values",
    )

    replace_once(
        "        paintHint.setColor(soulHintColor);",
        '''        paintHint.setColor(SoulKeysTheme.withOpacity(soulConfiguredHintColor,
                SoulKeysKeyboardSettings.bool(soulHintPrefs, "soulkeys_hint_visible")
                        ? soulHintOpacity : 0));
        paintHint.setAlpha(255);''',
        "hint text color",
    )
    replace_once(
        "        paintHint.setTypeface(Typeface.create(soulHintFamily, Typeface.NORMAL));",
        '''        int soulHintTypefaceStyle = "bold".equals(soulHintWeight) ? Typeface.BOLD : Typeface.NORMAL;
        if ("medium".equals(soulHintWeight) && !"system".equals(soulHintFont)) {
            soulHintTypefaceStyle = Typeface.BOLD;
        }
        Typeface soulHintTypeface = Typeface.create(soulHintFamily, soulHintTypefaceStyle);
        if ("medium".equals(soulHintWeight) && "system".equals(soulHintFont)) {
            soulHintTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        paintHint.setTypeface(soulHintTypeface);
        paintHint.setTextAlign("left".equals(soulHintAlignment) ? Paint.Align.LEFT : Paint.Align.RIGHT);''',
        "hint font weight and alignment",
    )

    replace_once(
        "            paint.setColor(key.isCursor ? soulCursorColor : soulTextColor);",
        '''            paint.setColor(SoulKeysTheme.withOpacity(
                    key.isCursor ? soulCursorColor : soulKeyStyle.labelColor,
                    soulPrimaryLabelsVisible ? soulKeyStyle.labelOpacity : 0));
            paint.setAlpha(255);''',
        "primary label color and opacity",
    )

    replace_once(
        "                int soulFittedLabelSize = labelSize;",
        """                String soulLabelFamily = "monospace".equals(soulKeyStyle.font)
                        ? "monospace" : ("serif".equals(soulKeyStyle.font)
                                ? "serif" : ("sans".equals(soulKeyStyle.font)
                                        ? "sans-serif" : "sans-serif"));
                int soulLabelTypefaceStyle = "bold".equals(soulKeyStyle.labelWeight)
                        || ("medium".equals(soulKeyStyle.labelWeight)
                                && !"system".equals(soulKeyStyle.font))
                        ? Typeface.BOLD : Typeface.NORMAL;
                Typeface soulLabelTypeface = Typeface.create(
                        soulLabelFamily, soulLabelTypefaceStyle);
                if ("medium".equals(soulKeyStyle.labelWeight)
                        && "system".equals(soulKeyStyle.font)) {
                    soulLabelTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
                }
                paint.setTypeface(soulLabelTypeface);
                paint.setFakeBoldText(key.isCursor);
                int soulFittedLabelSize = labelSize;""",
        "primary label family and weight before text fitting",
    )

    replace_once(
        "final int centerX = (key.width + padding.left - padding.right) / 2;",
        '''final int centerX = "left".equals(soulKeyStyle.alignment)
                        ? padding.left + Math.round(keyCapInset
                                + soulDensity * soulKeyStyle.paddingX)
                        : ("right".equals(soulKeyStyle.alignment)
                                ? key.width - padding.right - Math.round(keyCapInset
                                        + soulDensity * soulKeyStyle.paddingX)
                                : (key.width + padding.left - padding.right) / 2);
                paint.setTextAlign("left".equals(soulKeyStyle.alignment) ? Paint.Align.LEFT
                        : ("right".equals(soulKeyStyle.alignment)
                                ? Paint.Align.RIGHT : Paint.Align.CENTER));''',
        "primary label alignment",
    )
    replace_once(
        "final float baseline = centerY\n                        + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR;",
        "final float baseline = centerY + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR\n"
        "                        + Math.round(soulKeyLabelOffsetY * soulDensity);",
        "primary label vertical offset",
    )

    hint_baseline_anchor = "int baseline = padding.top + hintLabelHeight * 12/10;"
    if source.count(hint_baseline_anchor) != 1:
        fail("Could not locate the primary key hint baseline")
    source = source.replace(
        hint_baseline_anchor,
        """int baseline = padding.top + keyCapInset + stylePaddingY
                            + hintLabelHeight * 12/10
                            + Math.round(soulHintOffsetY * soulHintDensity);""",
    )
    alt_hint_baseline_anchor = (
        "int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10;"
    )
    if source.count(alt_hint_baseline_anchor) != 1:
        fail("Could not locate the alternate key hint baseline")
    source = source.replace(
        alt_hint_baseline_anchor,
        """int baseline = padding.top + keyCapInset + stylePaddingY
                            + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10
                            + Math.round(soulHintOffsetY * soulHintDensity);""",
    )

    hint_x_anchor = "int x = key.width - padding.right - hintEdgeInset;"
    if source.count(hint_x_anchor) != 2:
        fail("Expected exactly two generated hint-label positions")
    source = source.replace(
        hint_x_anchor,
        '''int x = "left".equals(soulHintAlignment)
                            ? padding.left + Math.round(keyCapInset
                                    + soulDensity * soulKeyStyle.paddingX) + hintEdgeInset
                            : key.width - padding.right - Math.round(keyCapInset
                                    + soulDensity * soulKeyStyle.paddingX) - hintEdgeInset;''',
    )

    replace_once(
        "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);",
        "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        "        final Paint soulKeyShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);",
        "key shadow paint",
    )

    replace_once(
        '''            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));''',
        '''            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));
            float stylePaddingX = SoulKeysKeycapGeometry.contentInset(
                    keyContentBounds.width(), soulKeyStyle.paddingX, soulDensity);
            float stylePaddingY = SoulKeysKeycapGeometry.contentInset(
                    keyContentBounds.height(), soulKeyStyle.paddingY, soulDensity);
            keyContentBounds.inset(stylePaddingX, stylePaddingY);
            float soulKeyDrawRadius = SoulKeysKeycapGeometry.radius(
                    keyContentBounds.width(), keyContentBounds.height(),
                    soulKeyStyle.radius, soulKeyStyle.shape, soulDensity);''',
        "keycap shape calculation",
    )

    replace_once(
        "            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);",
        '''            if (soulKeyStyle.shadow > 0) {
                canvas.save();
                canvas.clipRect(0.0f, 0.0f, key.width, key.height);
                RectF soulShadowBounds = new RectF(keyContentBounds);
                float soulShadowOffset = soulKeyStyle.shadow * soulDensity * 0.35f;
                soulShadowBounds.offset(0.0f, soulShadowOffset);
                soulKeyShadowPaint.setColor(Color.argb(72, 0, 0, 0));
                soulKeyShadowPaint.setAlpha(Math.max(0, Math.min(72,
                        Math.round(72.0f * mBackgroundAlpha / 255.0f))));
                canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,
                        soulKeyDrawRadius, soulKeyShadowPaint);
                canvas.restore();
            }
            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);''',
        "keycap shadow drawing",
    )
    replace_once(
        "canvas.drawRoundRect(keyContentBounds, keyCapRadius, keyCapRadius,",
        "canvas.drawRoundRect(keyContentBounds, soulKeyDrawRadius, soulKeyDrawRadius,",
        "keycap fill radius",
    )
    replace_once(
        "Math.max(0.0f, keyCapRadius - borderInset),\n                        Math.max(0.0f, keyCapRadius - borderInset), soulKeyBorderPaint);",
        "Math.max(0.0f, soulKeyDrawRadius - borderInset),\n                        Math.max(0.0f, soulKeyDrawRadius - borderInset), soulKeyBorderPaint);",
        "keycap border radius",
    )
    replace_once(
        "keyContentClip.addRoundRect(keyContentBounds, keyCapRadius,\n                    keyCapRadius, Path.Direction.CW);",
        "keyContentClip.addRoundRect(keyContentBounds, soulKeyDrawRadius,\n"
        "                    soulKeyDrawRadius, Path.Direction.CW);",
        "keycap clip radius",
    )

    path.write_text(source, encoding="utf-8")
