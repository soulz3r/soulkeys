"""Mode-line renderer preparation."""

from .common import *


def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Render configured components with priority-aware overflow on the seventh row."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line component metadata")
    keyboard_source = keyboard_source.replace(
        key_class_anchor,
        key_class_anchor + "\n"
        + "        public SoulKeysModeLine.Display soulKeysModeLineDisplay;\n"
        + "        public SoulKeysModeLine.ComponentId soulKeysModeLineComponentId;\n"
        + "        public java.util.List<SoulKeysModeLine.HitTarget> soulKeysModeLineHitTargets;\n",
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
        float originalSize = paint.getTextSize();
        float minimumSize = Math.max(5.0f, originalSize * 0.68f);
        for (int attempt = 0; attempt <= 4; attempt++) {
            float candidateSize = Math.max(minimumSize,
                    originalSize * (1.0f - attempt * 0.08f));
            paint.setTextSize(candidateSize);
            if (paint.measureText(value) <= maximumWidth) return value;
        }
        paint.setTextSize(minimumSize);
        int end = value.length();
        while (end > 0) {
            int points = value.codePointCount(0, end);
            if (points <= 1) return "";
            end = value.offsetByCodePoints(0, points - 1);
            String candidate = value.substring(0, end) + "\\u2026";
            if (paint.measureText(candidate) <= maximumWidth) return candidate;
        }
        return "";
    }

    private Paint soulKeysModeLinePaint(
            SoulKeysModeLine.Component component, float unit, float scale,
            int accentColor, int hintColor, String theme) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (component.id) {
        case BRAND:
            paint.setColor(accentColor);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(11.5f * unit * scale);
            break;
        case MODE:
            paint.setColor(hintColor);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(7.7f * unit * scale);
            break;
        case STATUS:
            paint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(7.7f * unit * scale);
            break;
        case ENGINE:
        case LAYOUT:
            paint.setColor(accentColor);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            paint.setTextSize(8.0f * unit * scale);
            break;
        case SELECTION:
        case SEARCH:
        case PREFIX:
        case MODIFIERS:
            paint.setColor(accentColor);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(7.2f * unit * scale);
            break;
        case POSITION:
            paint.setColor(hintColor);
            paint.setAlpha(190);
            paint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            paint.setTextSize(7.2f * unit * scale);
            break;
        case DETAIL:
        case SUGGESTIONS:
        default:
            paint.setColor(hintColor);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            paint.setTextSize(8.0f * unit * scale);
            break;
        }
        return paint;
    }

    private float soulKeysModeLineNaturalWidth(
            SoulKeysModeLine.Component component, Paint paint, float unit, float scale) {
        float width = paint.measureText(component.value);
        if (component.id == SoulKeysModeLine.ComponentId.MODE) {
            return Math.min(54.0f * unit * scale, width + 12.0f * unit * scale);
        }
        if (component.id == SoulKeysModeLine.ComponentId.STATUS) {
            return Math.min(68.0f * unit * scale, width + 13.0f * unit * scale);
        }
        if (component.id == SoulKeysModeLine.ComponentId.BRAND) {
            return Math.min(30.0f * unit * scale, width);
        }
        if (component.id == SoulKeysModeLine.ComponentId.DETAIL
                || component.id == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            return Math.min(88.0f * unit * scale, width);
        }
        if (component.id == SoulKeysModeLine.ComponentId.POSITION) {
            return Math.min(68.0f * unit * scale, width);
        }
        if (component.id == SoulKeysModeLine.ComponentId.ENGINE
                || component.id == SoulKeysModeLine.ComponentId.LAYOUT
                || component.id == SoulKeysModeLine.ComponentId.SELECTION
                || component.id == SoulKeysModeLine.ComponentId.SEARCH
                || component.id == SoulKeysModeLine.ComponentId.PREFIX
                || component.id == SoulKeysModeLine.ComponentId.MODIFIERS) {
            return Math.min(88.0f * unit * scale, width + 12.0f * unit * scale);
        }
        return Math.max(0.0f, width);
    }

    private boolean soulKeysModeLineBasePill(SoulKeysModeLine.ComponentId id) {
        return id == SoulKeysModeLine.ComponentId.MODE
                || id == SoulKeysModeLine.ComponentId.STATUS
                || id == SoulKeysModeLine.ComponentId.ENGINE
                || id == SoulKeysModeLine.ComponentId.LAYOUT
                || id == SoulKeysModeLine.ComponentId.SELECTION
                || id == SoulKeysModeLine.ComponentId.SEARCH
                || id == SoulKeysModeLine.ComponentId.PREFIX
                || id == SoulKeysModeLine.ComponentId.MODIFIERS;
    }

    private void drawSoulKeysModeLine(
            Canvas canvas, Key key, int paddingLeft, int paddingTop,
            int accentColor, int hintColor, float density, String theme) {
        key.soulKeysModeLineHitTargets = java.util.Collections.emptyList();
        SoulKeysModeLine.Display display = key.soulKeysModeLineDisplay;
        if (display == null) return;
        android.content.SharedPreferences modeLinePrefs =
                android.preference.PreferenceManager.getDefaultSharedPreferences(getContext());
        String actionOverrides = modeLinePrefs.getString(
                SoulKeysModeLineActions.STORAGE_KEY, "");
        SoulKeysModeLineActions.Action[] tapActions =
                SoulKeysModeLineActions.resolve(actionOverrides);
        java.util.ArrayList<SoulKeysModeLine.HitTarget> hitTargets =
                new java.util.ArrayList<SoulKeysModeLine.HitTarget>();
        String accentOverride = modeLinePrefs.getString("soulkeys_mode_line_accent", "theme");
        if (!"theme".equals(accentOverride)) {
            try {
                accentColor = Color.parseColor(accentOverride);
            } catch (IllegalArgumentException ignored) {
                // A malformed preference must fall back to the active keyboard theme.
            }
        }
        final float unit = Math.max(1.0f, density);
        final float densityScale = display.density == 0 ? 0.88f
                : (display.density == 2 ? 1.14f : 1.0f);
        final float textScale = Math.max(0.75f, Math.min(1.40f,
                modeLinePrefs.getInt("soulkeys_mode_line_text_scale", 100) / 100.0f));
        final float scale = densityScale * textScale;
        final float centerY = key.height * 0.5f;
        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);

        float widthRatio = Math.max(0.60f, Math.min(1.0f,
                modeLinePrefs.getInt("soulkeys_mode_line_width", 100) / 100.0f));
        float requestedHeight = Math.max(16.0f, Math.min(42.0f,
                modeLinePrefs.getInt("soulkeys_mode_line_height", 32))) * unit;
        float panelWidth = Math.max(0.0f, (key.width - 4.0f * unit) * widthRatio);
        float panelHeight = Math.min(Math.max(0.0f, key.height), requestedHeight);
        float panelLeft = (key.width - panelWidth) * 0.5f;
        float panelTop = (key.height - panelHeight) * 0.5f;
        float panelRadius = Math.max(0.0f, Math.min(16.0f,
                modeLinePrefs.getInt("soulkeys_mode_line_radius", 8))) * unit;
        int panelOpacity = Math.max(20, Math.min(100,
                modeLinePrefs.getInt("soulkeys_mode_line_opacity", 92)));
        String panelStyle = modeLinePrefs.getString("soulkeys_mode_line_style", "glass");
        int borderWidth = Math.max(0, Math.min(3,
                modeLinePrefs.getInt("soulkeys_mode_line_border", 1)));
        String modeLineAnimation = modeLinePrefs.getBoolean("soulkeys_reduce_motion", false)
                ? "none" : modeLinePrefs.getString("soulkeys_mode_line_animation", "glow");
        RectF panel = new RectF(panelLeft, panelTop,
                panelLeft + panelWidth, panelTop + panelHeight);
        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setColor(key.pressed
                ? SoulKeysTheme.pressedBackground(theme)
                : SoulKeysTheme.functionBackground(theme));
        panelPaint.setAlpha("outline".equals(panelStyle) ? 0
                : ("solid".equals(panelStyle) ? 255 : panelOpacity * 255 / 100));
        canvas.drawRoundRect(panel, panelRadius, panelRadius, panelPaint);

        Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(borderWidth * unit);
        if (borderWidth == 0) edgePaint.setAlpha(0);
        edgePaint.setColor(Color.argb(panelOpacity, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        int motionSpeed = Math.max(50, Math.min(150,
                modeLinePrefs.getInt("soulkeys_mode_line_animation_speed", 100)));
        long animationDuration = Math.max(320L, Math.min(1440L,
                72000L / motionSpeed));
        float animationPhase = (android.os.SystemClock.uptimeMillis() % animationDuration)
                / (float) animationDuration;
        float animationWave = 0.5f + 0.5f
                * (float) Math.sin(animationPhase * Math.PI * 2.0);
        float borderOpacity = panelOpacity / 100.0f;
        if (!"none".equals(modeLineAnimation)) {
            postInvalidateOnAnimation();
        }
        if ("glow".equals(modeLineAnimation)) {
            edgePaint.setShadowLayer((1.5f + 4.5f * animationWave) * unit,
                    0.0f, 0.0f, accentColor);
            edgePaint.setAlpha(Math.round((70.0f + 185.0f * animationWave) * borderOpacity));
        } else if ("pulse".equals(modeLineAnimation)) {
            edgePaint.setStrokeWidth((0.7f + 1.6f * animationWave) * unit);
            edgePaint.setAlpha(Math.round((55.0f + 190.0f * animationWave) * borderOpacity));
        } else if ("soft".equals(modeLineAnimation)) {
            edgePaint.setAlpha(Math.round((35.0f + 105.0f * animationWave) * borderOpacity));
        } else if ("breathe".equals(modeLineAnimation)) {
            edgePaint.setStrokeWidth((0.5f + 1.0f * animationWave) * unit);
            edgePaint.setAlpha(Math.round((35.0f + 115.0f * animationWave) * borderOpacity));
        }
        if (borderWidth == 0) edgePaint.setAlpha(0);
        canvas.drawRoundRect(panel, panelRadius, panelRadius, edgePaint);
        edgePaint.clearShadowLayer();
        if ("scan".equals(modeLineAnimation)) {
            Paint scanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            scanPaint.setColor(accentColor);
            scanPaint.setAlpha(Math.round(165.0f * borderOpacity));
            float scanX = panel.left + animationPhase * panel.width();
            canvas.drawRoundRect(new RectF(scanX - 1.2f * unit, panel.top,
                    scanX + 1.2f * unit, panel.top + 2.0f * unit),
                    1.0f * unit, 1.0f * unit, scanPaint);
        }

        if ("orbit".equals(modeLineAnimation)) {
            Paint orbitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            orbitPaint.setColor(accentColor);
            orbitPaint.setAlpha(Math.round(210.0f * borderOpacity));
            float orbitX = panel.left + 4.0f * unit
                    + animationPhase * Math.max(0.0f, panel.width() - 8.0f * unit);
            float orbitY = panel.centerY()
                    + (float) Math.sin(animationPhase * Math.PI * 2.0)
                    * Math.max(0.0f, panel.height() * 0.18f);
            canvas.drawCircle(orbitX, orbitY, 2.0f * unit, orbitPaint);
        } else if ("ripple".equals(modeLineAnimation)) {
            Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripplePaint.setStyle(Paint.Style.STROKE);
            ripplePaint.setStrokeWidth(1.1f * unit);
            ripplePaint.setColor(accentColor);
            ripplePaint.setAlpha(Math.round((175.0f * (1.0f - animationWave))
                    * borderOpacity));
            float maximumRadius = Math.min(panel.width(), panel.height()) * 0.43f;
            float rippleRadius = Math.max(0.0f, maximumRadius * animationWave);
            canvas.drawCircle(panel.centerX(), panel.centerY(), rippleRadius, ripplePaint);
        }
        canvas.clipRect(panel);

        final float globeCenterX = panel.right - 12.0f * unit;
        final float globeRadius = 5.3f * unit;
        SoulKeysModeLine.Component language =
                display.component(SoulKeysModeLine.ComponentId.LANGUAGE);
        float languageWidth = language == null || language.value.isEmpty()
                ? 0.0f : 18.0f * unit * scale;
        float languageRight = globeCenterX - globeRadius - 6.0f * unit;
        float contentRight = languageWidth > 0.0f
                ? languageRight - languageWidth - 6.0f * unit
                : panel.right - 47.3f * unit;
        float contentLeft = panel.left + 9.0f * unit;
        String suggestionValue = display.componentText(
                SoulKeysModeLine.ComponentId.SUGGESTIONS);
        float suggestionRight = contentRight;
        float suggestionLeft = contentLeft + Math.max(0.0f,
                contentRight - contentLeft) * 0.54f;
        if (suggestionValue != null && !suggestionValue.isEmpty()) {
            contentRight = Math.min(contentRight, suggestionLeft - 3.0f * unit);
        }
        float available = Math.max(0.0f, contentRight - contentLeft);
        float gap = Math.max(0.0f, Math.min(14.0f,
                modeLinePrefs.getInt("soulkeys_mode_line_gap", 7))) * unit * scale;

        java.util.ArrayList<SoulKeysModeLine.Component> components =
                new java.util.ArrayList<SoulKeysModeLine.Component>();
        for (SoulKeysModeLine.Component component : display.components()) {
            if (component.id != SoulKeysModeLine.ComponentId.LANGUAGE
                    && component.id != SoulKeysModeLine.ComponentId.SUGGESTIONS
                    && component.value != null && !component.value.isEmpty()) {
                components.add(component);
            }
        }

        float required = 0.0f;
        for (SoulKeysModeLine.Component component : components) {
            Paint paint = soulKeysModeLinePaint(
                    component, unit, scale, accentColor, hintColor, theme);
            float componentWidth = soulKeysModeLineNaturalWidth(
                    component, paint, unit, scale);
            boolean clickable = SoulKeysModeLineActions.actionFor(
                    tapActions, component.id) != SoulKeysModeLineActions.Action.NONE;
            if (clickable && !soulKeysModeLineBasePill(component.id)) {
                componentWidth += 12.0f * unit * scale;
            }
            required += componentWidth;
        }
        if (components.size() > 1) required += gap * (components.size() - 1);

        // Preserve user order; drop the lowest-priority visible item when space is short.
        while (required > available && !components.isEmpty()) {
            int removeIndex = 0;
            int lowestPriority = components.get(0).priority;
            for (int i = 1; i < components.size(); i++) {
                int priority = components.get(i).priority;
                if (priority < lowestPriority) {
                    lowestPriority = priority;
                    removeIndex = i;
                }
            }
            components.remove(removeIndex);
            required = 0.0f;
            for (SoulKeysModeLine.Component component : components) {
                Paint paint = soulKeysModeLinePaint(
                        component, unit, scale, accentColor, hintColor, theme);
                float componentWidth = soulKeysModeLineNaturalWidth(
                        component, paint, unit, scale);
                boolean clickable = SoulKeysModeLineActions.actionFor(
                        tapActions, component.id) != SoulKeysModeLineActions.Action.NONE;
                if (clickable && !soulKeysModeLineBasePill(component.id)) {
                    componentWidth += 12.0f * unit * scale;
                }
                required += componentWidth;
            }
            if (components.size() > 1) required += gap * (components.size() - 1);
        }

        float freeSpace = Math.max(0.0f, available - required);
        float alignmentOffset = display.alignment == 1 ? freeSpace * 0.5f
                : (display.alignment == 2 ? freeSpace : 0.0f);
        float cursorX = contentLeft + alignmentOffset;
        for (SoulKeysModeLine.Component component : components) {
            Paint paint = soulKeysModeLinePaint(
                    component, unit, scale, accentColor, hintColor, theme);
            boolean basePill = soulKeysModeLineBasePill(component.id);
            boolean clickable = SoulKeysModeLineActions.actionFor(
                    tapActions, component.id) != SoulKeysModeLineActions.Action.NONE;
            boolean pill = basePill || clickable;
            float naturalWidth = soulKeysModeLineNaturalWidth(
                    component, paint, unit, scale);
            if (clickable && !basePill) naturalWidth += 12.0f * unit * scale;
            float remaining = Math.max(0.0f, contentRight - cursorX);
            if (remaining < 8.0f * unit) break;
            float width = Math.min(naturalWidth, remaining);
            float textPadding = pill ? 9.0f * unit * scale : 0.0f;
            String fitted = fitSoulKeysModeLineText(
                    component.value, paint, Math.max(0.0f, width - textPadding));
            if (fitted.isEmpty()) {
                cursorX += width + gap;
                continue;
            }
            float textBaseline = centerY - (paint.ascent() + paint.descent()) * 0.5f;
            if (pill) {
                RectF pillBounds = new RectF(cursorX, centerY - 8.0f * unit * scale,
                        cursorX + width, centerY + 8.0f * unit * scale);
                Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                int alpha = clickable ? 82
                        : (component.id == SoulKeysModeLine.ComponentId.MODE ? 30 : 55);
                pillPaint.setColor(Color.argb(alpha, Color.red(accentColor),
                        Color.green(accentColor), Color.blue(accentColor)));
                canvas.drawRoundRect(pillBounds, 5.0f * unit, 5.0f * unit, pillPaint);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(fitted, pillBounds.centerX(), textBaseline, paint);
            } else {
                paint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(fitted, cursorX, textBaseline, paint);
            }
            if (clickable) {
                hitTargets.add(new SoulKeysModeLine.HitTarget(
                        component.id, key.x + paddingLeft + cursorX,
                        key.x + paddingLeft + cursorX + width));
            }
            cursorX += width + gap;
        }
        key.soulKeysModeLineHitTargets =
                java.util.Collections.unmodifiableList(hitTargets);

        if (suggestionValue != null && !suggestionValue.isEmpty()
                && suggestionRight > suggestionLeft + 18.0f * unit) {
            String[] suggestionItems = suggestionValue.split("\\s+·\\s+");
            int suggestionCount = Math.min(3, suggestionItems.length);
            float suggestionGap = 2.0f * unit;
            while (suggestionCount > 1
                    && (suggestionRight - suggestionLeft
                    - suggestionGap * (suggestionCount - 1)) / suggestionCount
                    < 18.0f * unit) {
                suggestionCount--;
            }
            float suggestionWidth = (suggestionRight - suggestionLeft
                    - suggestionGap * (suggestionCount - 1)) / suggestionCount;
            Paint suggestionTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            suggestionTextPaint.setColor(hintColor);
            suggestionTextPaint.setTypeface(Typeface.create(
                    "monospace", Typeface.BOLD));
            suggestionTextPaint.setTextSize(6.5f * unit * scale);
            suggestionTextPaint.setTextAlign(Paint.Align.CENTER);
            float suggestionTextSize = 6.5f * unit * scale;
            for (int i = 0; i < suggestionCount; i++) {
                suggestionTextPaint.setTextSize(suggestionTextSize);
                float left = suggestionLeft + i * (suggestionWidth + suggestionGap);
                RectF chip = new RectF(left, centerY - 8.0f * unit * scale,
                        left + suggestionWidth, centerY + 8.0f * unit * scale);
                Paint chipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                chipPaint.setColor(Color.argb(42, Color.red(accentColor),
                        Color.green(accentColor), Color.blue(accentColor)));
                canvas.drawRoundRect(chip, 4.0f * unit, 4.0f * unit, chipPaint);
                String fitted = fitSoulKeysModeLineText(
                        suggestionItems[i].trim(), suggestionTextPaint,
                        Math.max(0.0f, suggestionWidth - 4.0f * unit));
                if (!fitted.isEmpty()) {
                    float suggestionBaseline = centerY
                            - (suggestionTextPaint.ascent() + suggestionTextPaint.descent()) * 0.5f;
                    canvas.drawText(fitted, chip.centerX(), suggestionBaseline,
                            suggestionTextPaint);
                }
            }
        }

        if (languageWidth > 0.0f) {
            Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            languagePaint.setColor(hintColor);
            languagePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            languagePaint.setTextAlign(Paint.Align.RIGHT);
            languagePaint.setTextSize(6.8f * unit * scale);
            String fittedLanguage = fitSoulKeysModeLineText(
                    language.value, languagePaint, languageWidth);
            if (!fittedLanguage.isEmpty()) {
                float languageBaseline = centerY
                        - (languagePaint.ascent() + languagePaint.descent()) * 0.5f;
                canvas.drawText(fittedLanguage, languageRight, languageBaseline, languagePaint);
            }
        }

        // The globe is a fixed action, independent of the optional language label.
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
        canvas.restore();
    }

    private void drawSoulKeysModeLineComponent(
            Canvas canvas, Key key, int paddingLeft, int paddingTop,
            int accentColor, int hintColor, float density, String theme) {
        boolean first = true;
        boolean last = true;
        if (mKeyboard != null) {
            for (Key candidate : mKeyboard.getKeys()) {
                if (candidate == key || candidate.soulKeysModeLineComponentId == null
                        || candidate.width <= 0 || candidate.height <= 0
                        || candidate.y != key.y) continue;
                if (candidate.x < key.x) first = false;
                if (candidate.x > key.x) last = false;
            }
        }
        SoulKeysModeLineKeyRenderer.draw(this, canvas, key, paddingLeft, paddingTop,
                accentColor, hintColor, density, theme, first, last);
    }

'''
    source = source.replace(draw_anchor, helper + draw_anchor)
    color_anchor = "            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);"
    if source.count(color_anchor) != 1:
        fail("Could not locate the renderer key-label setup for the mode-line branch")
    branch = r'''
            if (key.soulKeysModeLineComponentId != null) {
                if (key.width > 0 && key.height > 0) {
                    drawSoulKeysModeLineComponent(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                            soulAccentColor, soulHintColor, soulDensity, soulTheme);
                }
                continue;
            }'''
    source = source.replace(color_anchor, color_anchor + "\n" + branch)
    path.write_text(source, encoding="utf-8")
