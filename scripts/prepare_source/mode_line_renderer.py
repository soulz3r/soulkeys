"""Mode-line renderer preparation."""

from .common import *


def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Draw immutable, responsive components in the dedicated seventh-row mode line."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line component metadata")
    keyboard_source = keyboard_source.replace(
        key_class_anchor,
        key_class_anchor + "\n"
        + "        public SoulKeysModeLine.Display soulKeysModeLineDisplay;\n",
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
            int accentColor, int hintColor, float density, String theme) {
        SoulKeysModeLine.Display display = key.soulKeysModeLineDisplay;
        if (display == null) return;
        final float unit = Math.max(1.0f, density);
        final float centerY = key.height * 0.5f;
        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);
        RectF panel = new RectF(2.0f * unit, 1.5f * unit,
                Math.max(2.0f * unit, key.width - 2.0f * unit),
                Math.max(1.5f * unit, key.height - 1.5f * unit));

        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setColor(key.pressed
                ? SoulKeysTheme.pressedBackground(theme)
                : SoulKeysTheme.functionBackground(theme));
        canvas.drawRoundRect(panel, 8.0f * unit, 8.0f * unit, panelPaint);
        Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Math.max(1.0f, 0.55f * unit));
        edgePaint.setColor(Color.argb(100, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        canvas.drawRoundRect(panel, 8.0f * unit, 8.0f * unit, edgePaint);
        canvas.clipRect(panel);

        Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        accentPaint.setColor(accentColor);
        canvas.drawRoundRect(new RectF(panel.left, panel.top + 5.0f * unit,
                panel.left + 2.0f * unit, panel.bottom - 5.0f * unit),
                1.0f * unit, 1.0f * unit, accentPaint);

        String brand = display.componentText(SoulKeysModeLine.ComponentId.BRAND);
        Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        brandPaint.setColor(accentColor);
        brandPaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        brandPaint.setTextAlign(Paint.Align.LEFT);
        brandPaint.setTextSize(12.0f * unit);
        float brandBaseline = centerY
                - (brandPaint.ascent() + brandPaint.descent()) * 0.5f;
        float left = panel.left + 9.0f * unit;
        canvas.drawText(brand, left, brandBaseline, brandPaint);

        Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Color.argb(88, Color.red(hintColor),
                Color.green(hintColor), Color.blue(hintColor)));
        dividerPaint.setStrokeWidth(Math.max(1.0f, 0.6f * unit));
        float dividerX = left + Math.max(20.0f * unit,
                brandPaint.measureText(brand) + 8.0f * unit);
        canvas.drawLine(dividerX, panel.top + 5.0f * unit,
                dividerX, panel.bottom - 5.0f * unit, dividerPaint);

        String mode = display.componentText(SoulKeysModeLine.ComponentId.MODE);
        Paint modePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        modePaint.setColor(hintColor);
        modePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        modePaint.setTextAlign(Paint.Align.CENTER);
        modePaint.setTextSize(7.6f * unit);
        float modeLeft = dividerX + 7.0f * unit;
        float leadingAvailable = Math.max(0.0f,
                panel.right - 48.0f * unit - modeLeft - 8.0f * unit);
        float modeWidth = Math.min(
                Math.min(54.0f * unit, modePaint.measureText(mode) + 12.0f * unit),
                leadingAvailable * 0.42f);
        RectF modePill = new RectF(modeLeft, centerY - 8.0f * unit,
                modeLeft + modeWidth, centerY + 8.0f * unit);
        Paint modeBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
        modeBackground.setColor(Color.argb(30, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        canvas.drawRoundRect(modePill, 5.0f * unit, 5.0f * unit, modeBackground);
        float modeBaseline = centerY - (modePaint.ascent() + modePaint.descent()) * 0.5f;
        String fittedMode = fitSoulKeysModeLineText(mode, modePaint, modeWidth - 8.0f * unit);
        if (!fittedMode.isEmpty()) {
            canvas.drawText(fittedMode, modePill.centerX(), modeBaseline, modePaint);
        }

        String status = display.componentText(SoulKeysModeLine.ComponentId.STATUS);
        Paint statusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        statusPaint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
        statusPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        statusPaint.setTextAlign(Paint.Align.CENTER);
        statusPaint.setTextSize(8.0f * unit);
        float statusLeft = modePill.right + 7.0f * unit;
        float statusAvailable = Math.max(0.0f,
                panel.right - 52.0f * unit - statusLeft - 4.0f * unit);
        float statusWidth = Math.min(
                Math.min(68.0f * unit, statusPaint.measureText(status) + 13.0f * unit),
                statusAvailable);
        RectF statusPill = new RectF(statusLeft, centerY - 8.0f * unit,
                statusLeft + statusWidth, centerY + 8.0f * unit);
        Paint statusBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
        statusBackground.setColor(Color.argb(55, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        canvas.drawRoundRect(statusPill, 5.0f * unit, 5.0f * unit, statusBackground);
        float statusBaseline = centerY - (statusPaint.ascent() + statusPaint.descent()) * 0.5f;
        String fittedStatus = fitSoulKeysModeLineText(
                status, statusPaint, statusWidth - 8.0f * unit);
        if (!fittedStatus.isEmpty()) {
            canvas.drawText(fittedStatus, statusPill.centerX(), statusBaseline, statusPaint);
        }

        Paint contextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        contextPaint.setColor(hintColor);
        contextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        contextPaint.setTextAlign(Paint.Align.LEFT);
        contextPaint.setTextSize(8.0f * unit);
        Paint positionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        positionPaint.setColor(hintColor);
        positionPaint.setAlpha(190);
        positionPaint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        positionPaint.setTextAlign(Paint.Align.RIGHT);
        positionPaint.setTextSize(7.2f * unit);

        String suggestions = display.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        String detail = display.componentText(SoulKeysModeLine.ComponentId.DETAIL);
        String position = display.componentText(SoulKeysModeLine.ComponentId.POSITION);
        String context = !detail.isEmpty() ? detail : suggestions;
        float contextLeft = statusPill.right + 8.0f * unit;
        float contentRight = panel.right - 52.0f * unit;
        float availableContent = Math.max(0.0f, contentRight - contextLeft);
        float positionWidth = 0.0f;
        if (!position.isEmpty()
                && (context.isEmpty() || availableContent >= 96.0f * unit)) {
            float positionLimit = context.isEmpty()
                    ? availableContent : availableContent * 0.36f;
            positionWidth = Math.min(Math.min(65.0f * unit,
                    positionPaint.measureText(position)), positionLimit);
        }
        float contextRight = contentRight - (positionWidth > 0.0f
                ? positionWidth + 8.0f * unit : 0.0f);
        float contextAvailable = Math.max(0.0f, contextRight - contextLeft);
        float contextBaseline = centerY
                - (contextPaint.ascent() + contextPaint.descent()) * 0.5f;
        if (!context.isEmpty() && contextAvailable > 4.0f * unit) {
            String fittedContext = fitSoulKeysModeLineText(
                    context, contextPaint, contextAvailable);
            if (!fittedContext.isEmpty()) {
                canvas.drawText(fittedContext, contextLeft, contextBaseline, contextPaint);
            }
        }
        if (!position.isEmpty() && contentRight - contextLeft > 25.0f * unit
                && positionWidth > 0.0f) {
            float positionBaseline = centerY
                    - (positionPaint.ascent() + positionPaint.descent()) * 0.5f;
            String fittedPosition = fitSoulKeysModeLineText(
                    position, positionPaint, positionWidth);
            if (!fittedPosition.isEmpty()) {
                canvas.drawText(fittedPosition, contentRight, positionBaseline, positionPaint);
            }
        }

        float globeCenterX = panel.right - 12.0f * unit;
        float globeRadius = 5.3f * unit;
        Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        globePaint.setStyle(Paint.Style.STROKE);
        globePaint.setStrokeWidth(Math.max(1.0f, 1.0f * unit));
        globePaint.setColor(accentColor);
        canvas.drawCircle(globeCenterX, centerY, globeRadius, globePaint);
        canvas.drawOval(new RectF(globeCenterX - globeRadius * 0.46f,
                centerY - globeRadius, globeCenterX + globeRadius * 0.46f,
                centerY + globeRadius), globePaint);
        canvas.drawLine(globeCenterX - globeRadius * 0.9f, centerY,
                globeCenterX + globeRadius * 0.9f, centerY, globePaint);

        String language = display.componentText(SoulKeysModeLine.ComponentId.LANGUAGE);
        Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        languagePaint.setColor(hintColor);
        languagePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        languagePaint.setTextAlign(Paint.Align.RIGHT);
        languagePaint.setTextSize(6.8f * unit);
        float languageBaseline = centerY
                - (languagePaint.ascent() + languagePaint.descent()) * 0.5f;
        String fittedLanguage = fitSoulKeysModeLineText(
                language, languagePaint, 18.0f * unit);
        if (!fittedLanguage.isEmpty()) {
            canvas.drawText(fittedLanguage, globeCenterX - globeRadius - 6.0f * unit,
                    languageBaseline, languagePaint);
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
                        soulAccentColor, soulHintColor, soulDensity, soulTheme);
                continue;
            }'''
    source = source.replace(color_anchor, color_anchor + "\n" + mode_line_branch)
    path.write_text(source, encoding="utf-8")
