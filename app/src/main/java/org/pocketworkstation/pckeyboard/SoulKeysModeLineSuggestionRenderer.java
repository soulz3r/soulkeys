package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** Shared live-keyboard and Settings-preview renderer for the three suggestion buttons. */
final class SoulKeysModeLineSuggestionRenderer {
    private static final class Scratch {
        final RectF button = new RectF();
        final RectF underline = new RectF();
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    private static final ThreadLocal<Scratch> SCRATCH = new ThreadLocal<Scratch>() {
        @Override protected Scratch initialValue() { return new Scratch(); }
    };

    private SoulKeysModeLineSuggestionRenderer() {
    }

    static void draw(Canvas canvas, RectF bounds, String encoded,
            SharedPreferences preferences, int[] palette, float unit, float scale,
            String typeface, int textColor, boolean bold, int pressedMask,
            int acceptedIndex, float acceptProgress, boolean commandMode) {
        if (canvas == null || bounds == null || preferences == null || palette == null
                || palette.length < 6 || bounds.width() <= 0.0f || bounds.height() <= 0.0f) return;
        String[] values = SoulKeysModeLineSuggestionSlots.decode(encoded);
        SoulKeysModeLine.ComponentId component = SoulKeysModeLine.ComponentId.SUGGESTIONS;
        String shape = preferences.getString(
                SoulKeysModeLinePresets.componentKey(component, "shape"), "key");
        String fillMode = preferences.getString(
                SoulKeysModeLinePresets.componentKey(component, "fill"), "raised");
        int gapDp = clamp(preferences.getInt(
                SoulKeysModeLinePresets.componentKey(component, "gap"), 1), 0, 8);
        int radiusDp = clamp(preferences.getInt(
                SoulKeysModeLinePresets.componentKey(component, "radius"), 4), 0, 14);
        int borderDp = clamp(preferences.getInt(
                SoulKeysModeLinePresets.componentKey(component, "border"), 1), 0, 3);
        String borderMode = preferences.getString(
                SoulKeysModeLinePresets.componentKey(component, "borderColor"), "muted");
        int opacity = clamp(preferences.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 100), 20, 100);
        int inactiveOpacity = clamp(preferences.getInt(
                SoulKeysModeLinePresets.componentKey(component, "inactiveOpacity"), 18), 0, 100);
        int fillColor = fillColor(fillMode, preferences, component, palette);
        int borderColor = componentColor(borderMode, preferences, component, palette);
        int effectiveTextColor = textColor;
        if ("custom".equals(preferences.getString(
                SoulKeysModeLinePresets.componentKey(component, "color"), "auto"))) {
            try {
                effectiveTextColor = Color.parseColor(preferences.getString(
                        SoulKeysModeLinePresets.componentKey(component, "textColor"), "#E1E6EE"));
            } catch (IllegalArgumentException ignored) {
                effectiveTextColor = textColor;
            }
        }
        float gap = gapDp * unit;
        float buttonWidth = SoulKeysModeLineSuggestionSlots.slotWidth(
                bounds.width(), gap);
        if (buttonWidth <= 0.0f) return;
        float buttonHeight = bounds.height();
        float radius = Math.min(radiusDp * unit, buttonHeight * 0.5f);
        if ("pill".equals(shape)) radius = buttonHeight * 0.5f;
        else if ("flat".equals(shape)) radius = 0.0f;
        float textSize = Math.max(5.0f, 7.0f * unit * scale);
        Scratch scratch = SCRATCH.get();
        Paint fill = scratch.fill;
        Paint border = scratch.border;
        Paint label = scratch.label;
        for (int i = 0; i < SoulKeysModeLineSuggestionSlots.SLOT_COUNT; i++) {
            boolean populated = SoulKeysModeLineSuggestionSlots.isPopulated(values, i);
            float left = SoulKeysModeLineSuggestionSlots.slotLeft(
                    bounds.left, bounds.width(), gap, i);
            RectF button = scratch.button;
            boolean slotPressed = (pressedMask & (1 << i)) != 0;
            boolean slotAccepted = acceptedIndex == i;
            float progress = Math.max(0.0f, Math.min(1.0f, acceptProgress));
            float acceptPulse = slotAccepted ? 1.0f - progress : 0.0f;
            float pressInset = slotPressed ? Math.max(0.5f, unit * 0.7f)
                    : (acceptPulse * unit * 0.8f);
            float acceptOpacity = slotAccepted ? 0.84f + progress * 0.16f : 1.0f;
            button.set(left + pressInset, bounds.top + 0.5f * unit + pressInset * 0.35f,
                    left + buttonWidth - pressInset,
                    bounds.bottom - 0.5f * unit - pressInset * 0.35f);
            boolean primary = i == SoulKeysModeLineSuggestionSlots.MAIN_INDEX;
            boolean underline = "underline".equals(shape);
            boolean outlineOnly = "outline".equals(shape) || "transparent".equals(fillMode);
            if (underline) {
                fill.reset();
                fill.setAntiAlias(true);
                fill.setColor(slotPressed ? palette[2] : borderColor);
                fill.setAlpha(Math.round(
                        (populated ? 220 : 220 * inactiveOpacity / 100)
                                * opacity / 100.0f * acceptOpacity));
                RectF line = scratch.underline;
                float lineHeight = primary ? Math.max(1.4f, unit * 1.5f)
                        : Math.max(1.0f, unit * 1.2f);
                float lineInset = primary ? 2.0f * unit : 3.0f * unit;
                line.set(left + lineInset, button.bottom - lineHeight,
                        left + buttonWidth - lineInset, button.bottom);
                if (line.width() > 0.0f) {
                    canvas.drawRoundRect(line, lineHeight * 0.5f, lineHeight * 0.5f, fill);
                }
            }
            if (!underline && !outlineOnly) {
                fill.reset();
                fill.setAntiAlias(true);
                fill.setColor(slotPressed ? palette[2] : fillColor);
                fill.setAlpha(Math.round(
                        (populated ? 255 : 255 * inactiveOpacity / 100)
                                * opacity / 100.0f * acceptOpacity));
                if (radius <= 0.0f) canvas.drawRect(button, fill);
                else canvas.drawRoundRect(button, radius, radius, fill);
            }
            int effectiveBorder = underline ? 0
                    : ("outline".equals(shape) || commandMode
                            ? Math.max(1, borderDp) : borderDp);
            if (effectiveBorder > 0 || "outline".equals(shape)) {
                border.reset();
                border.setAntiAlias(true);
                border.setStyle(Paint.Style.STROKE);
                border.setColor(commandMode ? palette[5] : borderColor);
                border.setStrokeWidth(Math.max(0.7f * unit, effectiveBorder * unit));
                border.setAlpha(Math.round(
                        (populated ? 190 : 190 * inactiveOpacity / 100)
                                * opacity / 100.0f * acceptOpacity));
                if (radius <= 0.0f) canvas.drawRect(button, border);
                else canvas.drawRoundRect(button, radius, radius, border);
            }
            label.reset();
            label.setAntiAlias(true);
            label.setColor(effectiveTextColor);
            label.setAlpha(Math.round(255.0f * acceptOpacity));
            label.setTextSize(textSize * (primary ? 1.06f : 1.0f));
            label.setTextAlign(Paint.Align.CENTER);
            int weight = bold || primary ? Typeface.BOLD : Typeface.NORMAL;
            label.setTypeface("mono".equals(typeface)
                    ? Typeface.create("monospace", weight)
                    : ("condensed".equals(typeface)
                            ? Typeface.create("sans-serif-condensed", weight)
                            : Typeface.create("sans-serif-medium", weight)));
            String buttonValue = values[i];
            String fitted = fit(buttonValue, label,
                    Math.max(0.0f, button.width() - 3.0f * unit));
            if (!fitted.isEmpty()) {
                float baseline = button.centerY()
                        - (label.ascent() + label.descent()) * 0.5f;
                canvas.drawText(fitted, button.centerX(), baseline, label);
                if (primary && !underline) {
                    fill.reset();
                    fill.setAntiAlias(true);
                    fill.setColor(palette[5]);
                    fill.setAlpha(165 * opacity / 100);
                    float markerWidth = Math.min(button.width() - 4.0f * unit,
                            Math.max(8.0f * unit, label.measureText(fitted) + 4.0f * unit));
                    RectF marker = scratch.underline;
                    marker.set(button.centerX() - markerWidth * 0.5f,
                            button.bottom - Math.max(1.0f, unit),
                            button.centerX() + markerWidth * 0.5f, button.bottom);
                    if (marker.width() > 0.0f) {
                        canvas.drawRoundRect(marker, unit * 0.5f, unit * 0.5f, fill);
                    }
                }
            }
        }
    }

    private static int fillColor(String mode, SharedPreferences preferences,
            SoulKeysModeLine.ComponentId component, int[] palette) {
        if ("accent".equals(mode)) return palette[5];
        if ("surface".equals(mode)) return palette[0];
        if ("custom".equals(mode)) {
            try {
                return Color.parseColor(preferences.getString(
                        SoulKeysModeLinePresets.componentKey(component, "fillColor"), "#344152"));
            } catch (IllegalArgumentException ignored) {
                return palette[1];
            }
        }
        return palette[1];
    }

    private static int componentColor(String mode, SharedPreferences preferences,
            SoulKeysModeLine.ComponentId component, int[] palette) {
        if ("accent".equals(mode)) return palette[5];
        if ("text".equals(mode)) return palette[3];
        if ("custom".equals(mode)) {
            try {
                return Color.parseColor(preferences.getString(
                        SoulKeysModeLinePresets.componentKey(component, "borderColorValue"), "#8A97A8"));
            } catch (IllegalArgumentException ignored) {
                return palette[4];
            }
        }
        return palette[4];
    }

    private static String fit(String value, Paint paint, float maximumWidth) {
        if (value == null || value.isEmpty() || maximumWidth <= 0.0f) return "";
        float original = paint.getTextSize();
        float minimum = Math.max(5.0f, original * 0.65f);
        for (int attempt = 0; attempt <= 4; attempt++) {
            paint.setTextSize(Math.max(minimum, original * (1.0f - attempt * 0.08f)));
            if (paint.measureText(value) <= maximumWidth) return value;
        }
        paint.setTextSize(minimum);
        if (paint.measureText("…") > maximumWidth) return "";
        int count = value.codePointCount(0, value.length());
        while (count >= 0) {
            String candidate = value.substring(0, value.offsetByCodePoints(0, count)) + "…";
            if (paint.measureText(candidate) <= maximumWidth) return candidate;
            if (count == 0) break;
            count--;
        }
        return "";
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
