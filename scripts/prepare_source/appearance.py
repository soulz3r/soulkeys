"""appearance source transformations."""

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
        "        paintHint.setColor(soulConfiguredHintColor);",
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
        '''            paint.setColor(key.isCursor ? soulCursorColor : soulConfiguredLabelColor);
            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);''',
        "primary label color and opacity",
    )

    replace_once(
        '''                paint.setFakeBoldText(key.isCursor);
''',
        '''                int soulLabelTypefaceStyle = "bold".equals(soulKeyLabelWeight)
                        ? Typeface.BOLD : Typeface.NORMAL;
                if ("medium".equals(soulKeyLabelWeight) && !"system".equals(soulKeyFont)) {
                    soulLabelTypefaceStyle = Typeface.BOLD;
                }
                Typeface soulLabelTypeface = Typeface.create(
                        paint.getTypeface(), soulLabelTypefaceStyle);
                if ("medium".equals(soulKeyLabelWeight) && "system".equals(soulKeyFont)) {
                    soulLabelTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
                }
                paint.setTypeface(soulLabelTypeface);
                paint.setFakeBoldText(key.isCursor);
''',
        "primary label font weight",
    )

    replace_once(
        "final int centerX = (key.width + padding.left - padding.right) / 2;",
        '''final int centerX = "left".equals(soulKeyLabelAlignment) ? padding.left
                        : ("right".equals(soulKeyLabelAlignment) ? key.width - padding.right
                                : (key.width + padding.left - padding.right) / 2);
                paint.setTextAlign("left".equals(soulKeyLabelAlignment) ? Paint.Align.LEFT
                        : ("right".equals(soulKeyLabelAlignment) ? Paint.Align.RIGHT : Paint.Align.CENTER));''',
        "primary label alignment",
    )
    replace_once(
        "final float baseline = centerY\n                        + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR;",
        "final float baseline = centerY + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR\n"
        "                        + Math.round(soulKeyLabelOffsetY * soulDensity);",
        "primary label vertical offset",
    )

    hint_x_anchor = "int x = key.width - padding.right - hintEdgeInset;"
    if source.count(hint_x_anchor) != 2:
        fail("Expected exactly two generated hint-label positions")
    source = source.replace(
        hint_x_anchor,
        '''int x = "left".equals(soulHintAlignment)
                            ? padding.left + hintEdgeInset : key.width - padding.right - hintEdgeInset;''',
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
            float soulKeyDrawRadius = "square".equals(soulKeyShape) ? 0.0f
                    : ("pill".equals(soulKeyShape)
                            ? Math.min(keyContentBounds.width(), keyContentBounds.height()) * 0.5f
                            : keyCapRadius);''',
        "keycap shape calculation",
    )

    replace_once(
        "            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);",
        '''            if (soulKeyShadow > 0) {
                RectF soulShadowBounds = new RectF(keyContentBounds);
                float soulShadowOffset = soulKeyShadow * soulDensity * 0.35f;
                soulShadowBounds.offset(0.0f, soulShadowOffset);
                soulKeyShadowPaint.setColor(Color.argb(72, 0, 0, 0));
                canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,
                        soulKeyDrawRadius, soulKeyShadowPaint);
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

def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Draw the SoulKeys terminal mark and compact editor status as a real mode line."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line engine metadata")
    keyboard_source = keyboard_source.replace(
        key_class_anchor,
        key_class_anchor + "\n"
        + "        public String soulKeysModeLineEngine;\n"
        + "        public String soulKeysModeLinePosition;\n"
        + "        public String soulKeysModeLineSuggestions;\n"
        + "        public String soulKeysModeLineLanguage;\n"
        + "        public int soulKeysModeLineLanguageCount;\n",
    )
    keyboard_path.write_text(keyboard_source, encoding="utf-8")

    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")

    draw_anchor = "    private void onBufferDraw(Canvas canvas) {"
    if source.count(draw_anchor) != 1:
        fail("Could not locate the keyboard renderer for the mode-line surface")

    helper = r'''
    private String fitSoulKeysModeLineText(String value, Paint paint, float maximumWidth) {
        if (value == null || value.length() == 0 || maximumWidth <= 0.0f) return "";
        if (paint.measureText(value) <= maximumWidth) return value;
        int end = value.length();
        while (end > 0) {
            int points = value.codePointCount(0, end);
            if (points <= 1) return "";
            end = value.offsetByCodePoints(0, points - 1);
            String candidate = value.substring(0, end) + "\u2026";
            if (paint.measureText(candidate) <= maximumWidth) return candidate;
        }
        return "";
    }

    private void drawSoulKeysModeLine(
            Canvas canvas, Key key, int paddingLeft, int paddingTop,
            int accentColor, int hintColor, float density, String theme,
            boolean compact) {
        final float unit = Math.max(1.0f, density);
        final float insetX = 2.0f * unit;
        final float insetY = compact ? 4.0f * unit : 2.0f * unit;
        final float radius = 6.0f * unit;
        final float centerY = key.height * 0.5f;
        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);

        RectF panel = new RectF(insetX, insetY,
                Math.max(insetX, key.width - insetX),
                Math.max(insetY, key.height - insetY));
        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setColor(compact && key.pressed
                ? SoulKeysTheme.pressedBackground(theme)
                : SoulKeysTheme.functionBackground(theme));
        canvas.drawRoundRect(panel, radius, radius, panelPaint);

        Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Math.max(1.0f, 0.55f * unit));
        edgePaint.setColor(Color.argb(115, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        canvas.drawRoundRect(panel, radius, radius, edgePaint);

        final float globeCenterX = panel.left + 10.0f * unit;
        final float globeRadius = 5.6f * unit;
        Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        globePaint.setStyle(Paint.Style.STROKE);
        globePaint.setStrokeWidth(Math.max(1.0f, 1.0f * unit));
        globePaint.setColor(accentColor);
        globePaint.setAlpha(key.soulKeysModeLineLanguageCount > 1 ? 245 : 175);
        canvas.drawCircle(globeCenterX, centerY, globeRadius, globePaint);
        RectF longitude = new RectF(globeCenterX - globeRadius * 0.48f,
                centerY - globeRadius, globeCenterX + globeRadius * 0.48f,
                centerY + globeRadius);
        canvas.drawOval(longitude, globePaint);
        canvas.drawLine(globeCenterX - globeRadius * 0.92f, centerY,
                globeCenterX + globeRadius * 0.92f, centerY, globePaint);
        RectF latitude = new RectF(globeCenterX - globeRadius,
                centerY - globeRadius * 0.38f, globeCenterX + globeRadius,
                centerY + globeRadius * 0.38f);
        canvas.drawOval(latitude, globePaint);
        globePaint.setAlpha(255);
        String language = key.soulKeysModeLineLanguage == null
                ? "" : key.soulKeysModeLineLanguage.trim();
        if (!language.isEmpty()) {
            Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            languagePaint.setColor(hintColor);
            languagePaint.setAlpha(key.soulKeysModeLineLanguageCount > 1 ? 235 : 175);
            languagePaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            languagePaint.setTextAlign(Paint.Align.LEFT);
            languagePaint.setTextSize((compact ? 6.0f : 6.8f) * unit);
            float languageBaseline = centerY
                    - (languagePaint.ascent() + languagePaint.descent()) * 0.5f;
            canvas.drawText(language, panel.left + 18.0f * unit,
                    languageBaseline, languagePaint);
        }

        final float blockSize = Math.min(compact ? 21.0f : 23.0f,
                Math.max(15.0f, key.height / unit - (compact ? 9.0f : 5.0f))) * unit;
        final float blockWidth = blockSize + (compact ? 8.0f : 10.0f) * unit;
        final float identityLeft = panel.left + 33.0f * unit;
        RectF identity = new RectF(identityLeft,
                centerY - blockSize * 0.5f,
                identityLeft + blockWidth,
                centerY + blockSize * 0.5f);

        String engine = key.soulKeysModeLineEngine == null
                ? "STANDARD" : key.soulKeysModeLineEngine.trim();
        boolean emacsIdentity = "EMACS".equals(engine);
        boolean readlineIdentity = "READLINE".equals(engine);
        if (emacsIdentity) {
            android.graphics.drawable.Drawable emacsLogo =
                    getContext().getDrawable(R.drawable.soulkeys_editor_emacs);
            if (emacsLogo != null) {
                int logoSize = Math.max(1, Math.round(blockSize));
                int logoLeft = Math.round(identity.centerX() - logoSize * 0.5f);
                int logoTop = Math.round(centerY - logoSize * 0.5f);
                emacsLogo.setBounds(logoLeft, logoTop,
                        logoLeft + logoSize, logoTop + logoSize);
                emacsLogo.draw(canvas);
            }
        } else if (readlineIdentity) {
            Paint terminalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            terminalPaint.setColor(accentColor);
            terminalPaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            terminalPaint.setTextAlign(Paint.Align.CENTER);
            terminalPaint.setTextSize((compact ? 13.0f : 15.0f) * unit);
            float terminalBaseline = centerY
                    - (terminalPaint.ascent() + terminalPaint.descent()) * 0.5f;
            canvas.drawText(">_", identity.centerX(), terminalBaseline, terminalPaint);
        } else {
            Paint identityPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            identityPaint.setColor(accentColor);
            canvas.drawRoundRect(identity, 4.0f * unit, 4.0f * unit, identityPaint);
            String identityText = "VIM".equals(engine) ? "V" : ">_";
            Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            brandPaint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
            brandPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            brandPaint.setTextAlign(Paint.Align.CENTER);
            brandPaint.setTextSize((compact ? 8.5f : 9.0f) * unit);
            float brandBaseline = centerY - (brandPaint.ascent() + brandPaint.descent()) * 0.5f;
            canvas.drawText(identityText, identity.centerX(), brandBaseline, brandPaint);
        }

        final float dividerX = identity.right + 6.0f * unit;
        Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Color.argb(100, Color.red(hintColor),
                Color.green(hintColor), Color.blue(hintColor)));
        dividerPaint.setStrokeWidth(Math.max(1.0f, 0.6f * unit));
        canvas.drawLine(dividerX, panel.top + 5.0f * unit,
                dividerX, panel.bottom - 5.0f * unit, dividerPaint);

        String state = key.hint == null ? "READY" : key.hint.trim();
        String detail = key.altHint == null ? "" : key.altHint.trim();
        String position = key.soulKeysModeLinePosition == null
                ? "" : key.soulKeysModeLinePosition.trim();
        String suggestions = key.soulKeysModeLineSuggestions == null
                ? "" : key.soulKeysModeLineSuggestions.trim();
        boolean detailIsContext = "SEARCH".equals(state) || "REVERSE".equals(state)
                || "PRIVATE".equals(state) || "HOST".equals(state);
        String rightText = !suggestions.isEmpty() ? suggestions
                : (detailIsContext && !detail.isEmpty() ? detail : position);
        if (rightText.isEmpty()) rightText = detail;

        Paint statePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        statePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        statePaint.setTextSize((compact ? 8.5f : 9.0f) * unit);
        statePaint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
        statePaint.setTextAlign(Paint.Align.LEFT);

        Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        detailPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        detailPaint.setTextSize((compact ? 7.0f : 7.5f) * unit);
        detailPaint.setColor(hintColor);
        detailPaint.setAlpha(suggestions.isEmpty() ? 190 : 135);
        detailPaint.setTextAlign(Paint.Align.RIGHT);

        final float textX = dividerX + 7.0f * unit;
        final float baseline = centerY - (statePaint.ascent() + statePaint.descent()) * 0.5f;
        float available = Math.max(0.0f, panel.right - textX - 7.0f * unit);
        float rightWidth = rightText.isEmpty() ? 0.0f
                : Math.min(available * 0.60f, detailPaint.measureText(rightText));
        float stateAvailable = Math.max(12.0f * unit,
                available - rightWidth - (rightText.isEmpty() ? 0.0f : 9.0f * unit));
        state = fitSoulKeysModeLineText(state, statePaint, stateAvailable);
        if (!state.isEmpty()) {
            float stateWidth = statePaint.measureText(state);
            float pillHalfHeight = Math.max(4.0f * unit,
                    Math.min(8.0f * unit, (panel.bottom - panel.top) * 0.5f - 2.0f * unit));
            RectF statePill = new RectF(textX - 4.0f * unit,
                    centerY - pillHalfHeight,
                    textX + stateWidth + 4.0f * unit,
                    centerY + pillHalfHeight);
            Paint stateBlockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            stateBlockPaint.setColor(Color.argb(54, Color.red(accentColor),
                    Color.green(accentColor), Color.blue(accentColor)));
            canvas.drawRoundRect(statePill, 3.5f * unit, 3.5f * unit, stateBlockPaint);
            canvas.drawText(state, textX, baseline, statePaint);
        }

        if (!rightText.isEmpty()) {
            float maximum = Math.max(0.0f, Math.min(available * 0.60f,
                    available - statePaint.measureText(state) - 18.0f * unit));
            String fitted = fitSoulKeysModeLineText(rightText, detailPaint, maximum);
            if (!fitted.isEmpty()) {
                canvas.drawText(fitted, panel.right - 7.0f * unit, baseline, detailPaint);
            }
        }
        canvas.restore();
    }

'''
    source = source.replace(draw_anchor, helper + draw_anchor)

    color_anchor = "            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);"
    if source.count(color_anchor) != 1:
        fail("Could not locate the renderer key-label setup for the mode-line branch")
    mode_line_branch = r'''
            if (key.codes != null && key.codes.length > 0
                    && key.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE) {
                drawSoulKeysModeLine(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                        soulAccentColor, soulHintColor, soulDensity, soulTheme, false);
                continue;
            }
            if (key.codes != null && key.codes.length > 0 && key.codes[0] == ' '
                    && "space".equals(android.preference.PreferenceManager
                            .getDefaultSharedPreferences(getContext())
                            .getString("soulkeys_mode_line_layout", "seventh"))) {
                drawSoulKeysModeLine(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                        soulAccentColor, soulHintColor, soulDensity, soulTheme, true);
                continue;
            }'''
    source = source.replace(color_anchor, color_anchor + "\n" + mode_line_branch)
    path.write_text(source, encoding="utf-8")
