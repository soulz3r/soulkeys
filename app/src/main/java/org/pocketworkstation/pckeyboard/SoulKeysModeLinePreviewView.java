package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Live, compact preview of the persisted mode-line layout and geometry. */
final class SoulKeysModeLinePreviewView extends View {
    private final SharedPreferences preferences;

    SoulKeysModeLinePreviewView(Context context, SharedPreferences preferences) {
        super(context);
        this.preferences = preferences;
        setContentDescription("Live preview of the keyboard mode line");
        setMinimumHeight(Math.round(56.0f * getResources().getDisplayMetrics().density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (preferences == null) return;
        float density = getResources().getDisplayMetrics().density;
        float width = getWidth();
        float height = getHeight();
        String theme = preferences.getString("soulkeys_theme", "phosphor");
        String accentOverride = preferences.getString("soulkeys_mode_line_accent", "theme");
        int accentColor = SoulKeysTheme.accent(theme);
        if (!"theme".equals(accentOverride)) {
            try {
                accentColor = Color.parseColor(accentOverride);
            } catch (IllegalArgumentException ignored) {
                // Keep the theme accent if stored color data is invalid.
            }
        }
        canvas.drawColor(SoulKeysTheme.keyboardBackground(theme));

        float widthRatio = clamp(preferences.getInt(
                SoulKeysModeLinePresets.WIDTH_KEY, 100), 60, 100) / 100.0f;
        float panelWidth = Math.max(0.0f, (width - 8.0f * density) * widthRatio);
        float panelHeight = Math.min(height - 8.0f * density,
                clamp(preferences.getInt(SoulKeysModeLinePresets.HEIGHT_KEY, 32),
                        16, 42) * density);
        float left = (width - panelWidth) * 0.5f;
        float top = (height - panelHeight) * 0.5f;
        RectF panel = new RectF(left, top, left + panelWidth, top + panelHeight);
        float radius = clamp(preferences.getInt(
                SoulKeysModeLinePresets.RADIUS_KEY, 8), 0, 16) * density;
        int opacity = clamp(preferences.getInt(
                SoulKeysModeLinePresets.OPACITY_KEY, 92), 20, 100);
        String panelStyle = preferences.getString(
                SoulKeysModeLinePresets.STYLE_KEY, "glass");
        int borderWidth = clamp(preferences.getInt(
                SoulKeysModeLinePresets.BORDER_KEY, 1), 0, 3);

        Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG);
        surface.setColor(SoulKeysTheme.functionBackground(theme));
        surface.setAlpha("outline".equals(panelStyle) ? 0
                : ("solid".equals(panelStyle) ? 255 : opacity * 255 / 100));
        canvas.drawRoundRect(panel, radius, radius, surface);

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(borderWidth * density);
        if (borderWidth == 0) border.setAlpha(0);
        border.setColor(accentColor);
        String animation = preferences.getBoolean("soulkeys_reduce_motion", false)
                ? "none" : preferences.getString(
                        SoulKeysModeLinePresets.ANIMATION_KEY, "glow");
        int motionSpeed = clamp(preferences.getInt(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100), 50, 150);
        long animationDuration = Math.max(320L, Math.min(1440L, 72000L / motionSpeed));
        float phase = (android.os.SystemClock.uptimeMillis() % animationDuration)
                / (float) animationDuration;
        float wave = 0.5f + 0.5f
                * (float) Math.sin(phase * Math.PI * 2.0);
        float borderOpacity = opacity / 100.0f;
        if (!"none".equals(animation)) postInvalidateOnAnimation();
        border.setAlpha("none".equals(animation) ? opacity
                : Math.round((45.0f + 190.0f * wave) * borderOpacity));
        if ("pulse".equals(animation) || "breathe".equals(animation)) {
            border.setStrokeWidth((0.6f + 1.2f * wave) * density);
        }
        if (borderWidth == 0) border.setAlpha(0);
        canvas.drawRoundRect(panel, radius, radius, border);
        if ("scan".equals(animation)) {
            Paint scan = new Paint(Paint.ANTI_ALIAS_FLAG);
            scan.setColor(accentColor);
            scan.setAlpha(Math.round(190.0f * borderOpacity));
            float x = panel.left + phase * panel.width();
            canvas.drawRoundRect(new RectF(x - density, panel.top,
                    x + density, panel.top + 2.0f * density),
                    density, density, scan);
        }

        if ("orbit".equals(animation)) {
            Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
            orbit.setColor(accentColor);
            orbit.setAlpha(Math.round(210.0f * borderOpacity));
            float x = panel.left + 4.0f * density
                    + phase * Math.max(0.0f, panel.width() - 8.0f * density);
            float y = panel.centerY()
                    + (float) Math.sin(phase * Math.PI * 2.0) * panel.height() * 0.18f;
            canvas.drawCircle(x, y, 2.0f * density, orbit);
        } else if ("ripple".equals(animation)) {
            Paint ripple = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripple.setStyle(Paint.Style.STROKE);
            ripple.setStrokeWidth(1.1f * density);
            ripple.setColor(accentColor);
            ripple.setAlpha(Math.round(175.0f * (1.0f - wave) * borderOpacity));
            float rippleRadius = Math.min(panel.width(), panel.height()) * 0.43f * wave;
            canvas.drawCircle(panel.centerX(), panel.centerY(), rippleRadius, ripple);
        }

        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "R", "", "TEXT", "Ln 12 · Col 4",
                "C-x C-f  ·  C-x u")
                .with(SoulKeysModeLine.ComponentId.ENGINE, "READLINE")
                .with(SoulKeysModeLine.ComponentId.LAYOUT, "TERMINAL")
                .with(SoulKeysModeLine.ComponentId.SELECTION, "MARK")
                .with(SoulKeysModeLine.ComponentId.SEARCH, "SEARCH")
                .with(SoulKeysModeLine.ComponentId.PREFIX, "C-x")
                .with(SoulKeysModeLine.ComponentId.MODIFIERS, "CTRL")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .with(SoulKeysModeLine.ComponentId.CUSTOM,
                        preferences.getString(SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, ""));
        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.fromStorage(
                preferences.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                preferences.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE),
                preferences.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_DENSITY),
                preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        display = display.withConfiguration(config);

        float unit = Math.max(1.0f, density);
        float centerY = panel.centerY();
        float contentLeft = panel.left + 9.0f * unit;
        SoulKeysModeLine.Component language =
                display.component(SoulKeysModeLine.ComponentId.LANGUAGE);
        float contentRight = panel.right - (language == null ? 7.0f : 45.0f) * unit;
        SoulKeysModeLine.Component suggestions =
                display.component(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        float suggestionLeft = contentLeft
                + Math.max(0.0f, contentRight - contentLeft) * 0.54f;
        if (suggestions != null && !suggestions.value.isEmpty()) {
            contentRight = suggestionLeft - 3.0f * unit;
        }

        float densityScale = config.density() == 0 ? 0.88f
                : (config.density() == 2 ? 1.14f : 1.0f);
        float textScale = clamp(preferences.getInt(
                SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100), 75, 140) / 100.0f;
        float scale = densityScale * textScale;
        float gap = clamp(preferences.getInt(
                SoulKeysModeLinePresets.GAP_KEY, 7), 0, 14) * unit * scale;
        float cursor = contentLeft;
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(8.0f * unit * scale);
        text.setColor(SoulKeysTheme.hint(theme, Color.WHITE));

        for (SoulKeysModeLine.Component component : display.components()) {
            if (component.id == SoulKeysModeLine.ComponentId.LANGUAGE
                    || component.id == SoulKeysModeLine.ComponentId.SUGGESTIONS
                    || component.value.isEmpty()) continue;
            if (cursor >= contentRight) break;
            boolean chip = component.id == SoulKeysModeLine.ComponentId.ENGINE
                    || component.id == SoulKeysModeLine.ComponentId.SELECTION
                    || component.id == SoulKeysModeLine.ComponentId.SEARCH
                    || component.id == SoulKeysModeLine.ComponentId.PREFIX
                    || component.id == SoulKeysModeLine.ComponentId.MODIFIERS;
            text.setTextSize((component.id == SoulKeysModeLine.ComponentId.MODE
                    ? 10.0f : (chip ? 7.2f : 8.0f)) * unit * scale);
            text.setColor(component.id == SoulKeysModeLine.ComponentId.MODE || chip
                    ? accentColor
                    : SoulKeysTheme.hint(theme, Color.WHITE));
            float chipPadding = chip ? 8.0f * unit * scale : 0.0f;
            String value = fit(component.value, text,
                    Math.max(0.0f, contentRight - cursor - chipPadding));
            if (value.isEmpty()) continue;
            float textWidth = text.measureText(value);
            if (chip) {
                RectF chipBounds = new RectF(cursor, centerY - 8.0f * unit * scale,
                        cursor + textWidth + chipPadding,
                        centerY + 8.0f * unit * scale);
                Paint chipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                chipPaint.setColor(accentColor);
                chipPaint.setAlpha(42);
                canvas.drawRoundRect(chipBounds, 4.0f * unit, 4.0f * unit, chipPaint);
                text.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(value, chipBounds.centerX(),
                        centerY - (text.ascent() + text.descent()) * 0.5f, text);
                text.setTextAlign(Paint.Align.LEFT);
            } else {
                canvas.drawText(value, cursor,
                        centerY - (text.ascent() + text.descent()) * 0.5f, text);
            }
            cursor += textWidth + chipPadding + gap;
        }

        if (suggestions != null && !suggestions.value.isEmpty()
                && contentRight < panel.right) {
            String[] values = suggestions.value.split("  ·  ");
            int count = Math.min(3, values.length);
            float end = language != null ? panel.right - 48.0f * unit
                    : panel.right - 7.0f * unit;
            float chipGap = 2.0f * unit;
            float chipWidth = (end - suggestionLeft
                    - chipGap * (count - 1)) / count;
            if (chipWidth > 8.0f * unit) {
            Paint chip = new Paint(Paint.ANTI_ALIAS_FLAG);
            chip.setColor(accentColor);
            chip.setAlpha(48);
            Paint chipText = new Paint(Paint.ANTI_ALIAS_FLAG);
            chipText.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            chipText.setTextSize(6.5f * unit * scale);
            chipText.setColor(SoulKeysTheme.hint(theme, Color.WHITE));
            chipText.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < count; i++) {
                float x = suggestionLeft + i * (chipWidth + chipGap);
                RectF bounds = new RectF(x, centerY - 8.0f * unit * scale,
                        x + chipWidth, centerY + 8.0f * unit * scale);
                canvas.drawRoundRect(bounds, 4.0f * unit, 4.0f * unit, chip);
                String value = fit(values[i].trim(), chipText,
                        Math.max(0.0f, chipWidth - 4.0f * unit));
                if (!value.isEmpty()) {
                    canvas.drawText(value, bounds.centerX(),
                            centerY - (chipText.ascent() + chipText.descent()) * 0.5f,
                            chipText);
                }
            }
            }
        }

        if (language != null) {
            Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            languagePaint.setColor(SoulKeysTheme.hint(theme, Color.WHITE));
            languagePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            languagePaint.setTextSize(7.0f * unit * scale);
            languagePaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(language.value, panel.right - 19.0f * unit,
                    centerY - (languagePaint.ascent() + languagePaint.descent()) * 0.5f,
                    languagePaint);
        }

        if (language != null) {
            Paint globe = new Paint(Paint.ANTI_ALIAS_FLAG);
            globe.setStyle(Paint.Style.STROKE);
            globe.setStrokeWidth(Math.max(1.0f, unit));
            globe.setColor(accentColor);
            float globeX = panel.right - 11.0f * unit;
            canvas.drawCircle(globeX, centerY, 5.0f * unit, globe);
            canvas.drawOval(new RectF(globeX - 2.2f * unit, centerY - 5.0f * unit,
                    globeX + 2.2f * unit, centerY + 5.0f * unit), globe);
            canvas.drawLine(globeX - 4.2f * unit, centerY,
                    globeX + 4.2f * unit, centerY, globe);
        }
    }

    private static String fit(String value, Paint paint, float width) {
        if (value == null || value.isEmpty() || width <= 0.0f) return "";
        if (paint.measureText(value) <= width) return value;
        int end = value.length();
        while (end > 1) {
            end = value.offsetByCodePoints(0, value.codePointCount(0, end) - 1);
            String candidate = value.substring(0, end) + "…";
            if (paint.measureText(candidate) <= width) return candidate;
        }
        return "";
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
