package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import java.util.Locale;

/** Draws one mode-line component as one independent keyboard keycap. */
final class SoulKeysModeLineKeyRenderer {
    private SoulKeysModeLineKeyRenderer() {
    }

    static void draw(View host, Canvas canvas, Keyboard.Key key,
            int paddingLeft, int paddingTop, int themeAccent, int themeHint,
            float density, String theme) {
        if (host == null || key == null || key.soulKeysModeLineComponentId == null
                || key.soulKeysModeLineDisplay == null
                || key.width <= 0 || key.height <= 0) return;

        Context context = host.getContext();
        SharedPreferences prefs = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        SoulKeysModeLinePresets.Preset preset = SoulKeysModeLinePresets.find(
                prefs.getString(SoulKeysModeLinePresets.PRESET_KEY, "phosphor"));
        String paletteId = prefs.getString(SoulKeysModeLinePresets.PALETTE_KEY,
                preset == null ? "phosphor" : preset.palette);
        String shape = prefs.getString(SoulKeysModeLinePresets.SHAPE_KEY,
                preset == null ? "bevel" : preset.shape);
        String typeface = prefs.getString(SoulKeysModeLinePresets.TYPEFACE_KEY,
                preset == null ? "sans" : preset.typeface);
        String surface = prefs.getString(SoulKeysModeLinePresets.SURFACE_KEY,
                preset == null ? "metal" : preset.surface);
        String animation = prefs.getBoolean("soulkeys_reduce_motion", false)
                ? "none" : prefs.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "glow");
        int motionSpeed = clamp(prefs.getInt(
                SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100), 50, 150);
        int opacity = clamp(prefs.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 92), 20, 100);
        int borderWidth = clamp(prefs.getInt(SoulKeysModeLinePresets.BORDER_KEY, 1), 0, 3);
        int radius = clamp(prefs.getInt(SoulKeysModeLinePresets.RADIUS_KEY, 8), 0, 16);
        float unit = Math.max(1.0f, density);
        float scale = clamp(prefs.getInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100),
                75, 140) / 100.0f;
        int[] palette = palette(paletteId, theme, themeAccent, themeHint);
        int fill = palette[0];
        int raised = palette[1];
        int pressed = palette[2];
        int textColor = palette[3];
        int muted = palette[4];
        int accent = palette[5];
        String accentOverride = prefs.getString("soulkeys_mode_line_accent", "theme");
        if (!"theme".equals(accentOverride)) {
            try {
                accent = Color.parseColor(accentOverride);
            } catch (IllegalArgumentException ignored) {
                // Keep the preset accent if imported data is malformed.
            }
        }

        long duration = Math.max(320L, Math.min(1600L, 90000L / motionSpeed));
        float phase = (android.os.SystemClock.uptimeMillis() % duration) / (float) duration;
        float wave = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
        float inset = Math.max(1.0f, 1.7f * unit);
        RectF bounds = new RectF(inset, inset,
                Math.max(inset + 1.0f, key.width - inset),
                Math.max(inset + 1.0f, key.height - inset));
        float corner = radius * unit;
        if ("square".equals(shape)) corner = 1.0f * unit;
        else if ("pill".equals(shape) || "capsule".equals(shape)) {
            corner = bounds.height() * 0.5f;
        } else if ("cut".equals(shape)) {
            corner = Math.min(5.0f * unit, bounds.height() * 0.22f);
        } else if ("segmented".equals(shape)) {
            corner = 2.0f * unit;
        } else if ("underline".equals(shape)) {
            corner = 2.0f * unit;
        } else if ("rail".equals(shape)) {
            corner = Math.min(4.0f * unit, bounds.height() * 0.18f);
        }

        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);

        if (key.pressed) {
            bounds.offset(0.0f, 0.6f * unit);
        }

        Paint surfacePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int baseSurface = key.pressed ? pressed : ("flat".equals(surface) ? fill : raised);
        surfacePaint.setColor(baseSurface);
        if ("outline".equals(surface) || "line".equals(surface)) {
            surfacePaint.setAlpha(0);
        } else if ("glass".equals(surface)) {
            surfacePaint.setAlpha(Math.round(opacity * 1.45f));
        } else if ("metal".equals(surface)) {
            surfacePaint.setAlpha(opacity * 255 / 100);
        } else {
            surfacePaint.setAlpha(opacity * 255 / 100);
        }
        if ("underline".equals(shape) || "line".equals(surface)) {
            RectF underline = new RectF(bounds.left, bounds.bottom - Math.max(2.0f, unit),
                    bounds.right, bounds.bottom);
            surfacePaint.setColor(key.pressed ? accent : raised);
            canvas.drawRoundRect(underline, unit, unit, surfacePaint);
        } else if ("cut".equals(shape)) {
            drawCut(canvas, bounds, surfacePaint, 4.0f * unit);
        } else {
            canvas.drawRoundRect(bounds, corner, corner, surfacePaint);
        }

        Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(0.7f * unit, borderWidth * 0.75f * unit));
        edge.setColor(accent);
        int edgeAlpha = opacity;
        if ("glow".equals(animation)) {
            edgeAlpha = Math.round((68.0f + 185.0f * wave) * opacity / 100.0f);
            edge.setShadowLayer((1.0f + 3.5f * wave) * unit, 0.0f, 0.0f, accent);
        } else if ("pulse".equals(animation) || "breathe".equals(animation)) {
            edgeAlpha = Math.round((45.0f + 195.0f * wave) * opacity / 100.0f);
            edge.setStrokeWidth((0.7f + 1.1f * wave) * unit);
        } else if ("soft".equals(animation)) {
            edgeAlpha = Math.round((50.0f + 100.0f * wave) * opacity / 100.0f);
        }
        if (key.pressed) edgeAlpha = Math.min(255, edgeAlpha + 50);
        edge.setAlpha(edgeAlpha);
        if (borderWidth > 0 || "outline".equals(surface)) {
            if ("cut".equals(shape)) {
                drawCut(canvas, bounds, edge, 4.0f * unit);
            } else {
                canvas.drawRoundRect(bounds, corner, corner, edge);
            }
        }
        edge.clearShadowLayer();

        if ("bevel".equals(shape) || "metal".equals(surface)) {
            Paint highlight = new Paint(Paint.ANTI_ALIAS_FLAG);
            highlight.setColor(Color.WHITE);
            highlight.setAlpha(30);
            canvas.drawLine(bounds.left + corner * 0.7f, bounds.top + 1.0f * unit,
                    bounds.right - corner * 0.7f, bounds.top + 1.0f * unit, highlight);
            Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
            shade.setColor(Color.BLACK);
            shade.setAlpha(35);
            canvas.drawLine(bounds.left + corner * 0.7f, bounds.bottom - unit,
                    bounds.right - corner * 0.7f, bounds.bottom - unit, shade);
        }

        if ("scan".equals(animation) && key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.BRAND) {
            Paint scan = new Paint(Paint.ANTI_ALIAS_FLAG);
            scan.setColor(accent);
            scan.setAlpha(125);
            float scanX = bounds.left + phase * bounds.width();
            canvas.drawRoundRect(new RectF(scanX - unit, bounds.top,
                    scanX + unit, bounds.bottom), unit, unit, scan);
        } else if ("orbit".equals(animation)
                && key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.BRAND) {
            Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
            orbit.setColor(accent);
            orbit.setAlpha(210);
            float orbitX = bounds.left + phase * bounds.width();
            canvas.drawCircle(orbitX, bounds.centerY(), Math.max(1.0f, unit * 1.5f), orbit);
        } else if ("ripple".equals(animation)
                && key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.BRAND) {
            Paint ripple = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripple.setColor(accent);
            ripple.setStyle(Paint.Style.STROKE);
            ripple.setStrokeWidth(unit);
            ripple.setAlpha(Math.round(170.0f * (1.0f - wave)));
            canvas.drawCircle(bounds.centerX(), bounds.centerY(),
                    Math.min(bounds.width(), bounds.height()) * 0.45f * wave, ripple);
        }
        if (!"none".equals(animation)
                && key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.BRAND) {
            host.postInvalidateOnAnimation();
        }

        SoulKeysModeLine.Component component =
                key.soulKeysModeLineDisplay.component(key.soulKeysModeLineComponentId);
        String value = component == null ? "" : component.value;
        if (key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.LANGUAGE) {
            drawGlobe(canvas, bounds, accent, unit);
            Paint languagePaint = textPaint(typeface, muted, 7.2f * unit * scale);
            languagePaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(value.isEmpty() ? "EN" : fit(value, languagePaint,
                    bounds.width() * 0.52f), bounds.centerX() + bounds.width() * 0.22f,
                    bounds.centerY() - (languagePaint.ascent() + languagePaint.descent()) * 0.5f,
                    languagePaint);
        } else if (key.soulKeysModeLineComponentId == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            drawSuggestions(canvas, bounds, value, textColor, accent, muted, unit, scale, typeface);
        } else {
            drawComponentValue(canvas, bounds, key.soulKeysModeLineComponentId,
                    value, textColor, muted, accent, unit, scale, typeface);
        }

        if (key.pressed && ("pulse".equals(animation) || "glow".equals(animation))) {
            Paint pressedEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
            pressedEdge.setColor(accent);
            pressedEdge.setStyle(Paint.Style.STROKE);
            pressedEdge.setStrokeWidth(1.4f * unit);
            pressedEdge.setAlpha(210);
            canvas.drawRoundRect(bounds, corner, corner, pressedEdge);
        }
        canvas.restore();
    }

    private static void drawComponentValue(Canvas canvas, RectF bounds,
            SoulKeysModeLine.ComponentId id, String value,
            int textColor, int muted, int accent, float unit, float scale, String typeface) {
        if (value == null || value.trim().isEmpty()) return;
        float labelSize = (id == SoulKeysModeLine.ComponentId.BRAND ? 11.0f
                : (id == SoulKeysModeLine.ComponentId.MODE ? 9.6f : 8.2f)) * unit * scale;
        int color = id == SoulKeysModeLine.ComponentId.MODE
                || id == SoulKeysModeLine.ComponentId.BRAND
                || id == SoulKeysModeLine.ComponentId.PREFIX
                || id == SoulKeysModeLine.ComponentId.MODIFIERS
                || id == SoulKeysModeLine.ComponentId.SELECTION
                || id == SoulKeysModeLine.ComponentId.SEARCH ? accent : textColor;
        Paint paint = textPaint(typeface,
                id == SoulKeysModeLine.ComponentId.POSITION ? muted : color, labelSize);
        paint.setTextAlign(Paint.Align.CENTER);
        String fitted = fit(value, paint, Math.max(0.0f, bounds.width() - 6.0f * unit));
        if (fitted.isEmpty()) return;
        float baseline = bounds.centerY() - (paint.ascent() + paint.descent()) * 0.5f;
        if (id == SoulKeysModeLine.ComponentId.MODE
                || id == SoulKeysModeLine.ComponentId.ENGINE
                || id == SoulKeysModeLine.ComponentId.LAYOUT
                || id == SoulKeysModeLine.ComponentId.SELECTION
                || id == SoulKeysModeLine.ComponentId.SEARCH
                || id == SoulKeysModeLine.ComponentId.PREFIX
                || id == SoulKeysModeLine.ComponentId.MODIFIERS) {
            Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
            marker.setColor(accent);
            marker.setAlpha(90);
            float markerWidth = Math.min(bounds.width() - 3.0f * unit,
                    Math.max(8.0f * unit, paint.measureText(fitted) + 8.0f * unit));
            RectF selected = new RectF(bounds.centerX() - markerWidth * 0.5f,
                    bounds.bottom - 3.2f * unit, bounds.centerX() + markerWidth * 0.5f,
                    bounds.bottom - 1.4f * unit);
            canvas.drawRoundRect(selected, unit, unit, marker);
        }
        canvas.drawText(fitted, bounds.centerX(), baseline, paint);
    }

    private static void drawSuggestions(Canvas canvas, RectF bounds, String encoded,
            int textColor, int accent, int muted, float unit, float scale, String typeface) {
        if (encoded == null || encoded.trim().isEmpty()) {
            Paint label = textPaint(typeface, muted, 7.0f * unit * scale);
            label.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("HINTS", bounds.centerX(),
                    bounds.centerY() - (label.ascent() + label.descent()) * 0.5f, label);
            return;
        }
        String[] parts = encoded.split("\\s+·\\s+");
        int count = Math.min(3, parts.length);
        float gap = 1.5f * unit;
        float width = (bounds.width() - gap * (count - 1)) / count;
        Paint label = textPaint(typeface, textColor, 6.6f * unit * scale);
        label.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < count; i++) {
            float left = bounds.left + i * (width + gap);
            RectF chip = new RectF(left, bounds.top + 3.0f * unit,
                    left + width, bounds.bottom - 3.0f * unit);
            Paint chipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            chipPaint.setColor(accent);
            chipPaint.setAlpha(55);
            canvas.drawRoundRect(chip, 3.0f * unit, 3.0f * unit, chipPaint);
            String fitted = fit(parts[i].trim(), label, Math.max(0.0f, width - 2.0f * unit));
            if (!fitted.isEmpty()) {
                canvas.drawText(fitted, chip.centerX(),
                        chip.centerY() - (label.ascent() + label.descent()) * 0.5f, label);
            }
        }
    }

    private static Paint textPaint(String typeface, int color, float size) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setTextSize(size);
        Typeface face = "mono".equals(typeface)
                ? Typeface.create("monospace", Typeface.BOLD)
                : ("condensed".equals(typeface)
                        ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                        : Typeface.create("sans-serif-medium", Typeface.BOLD));
        paint.setTypeface(face);
        return paint;
    }

    private static void drawGlobe(Canvas canvas, RectF bounds, int accent, float unit) {
        float centerX = bounds.centerX() - bounds.width() * 0.19f;
        float centerY = bounds.centerY();
        float radius = Math.min(bounds.height() * 0.24f, bounds.width() * 0.18f);
        Paint globe = new Paint(Paint.ANTI_ALIAS_FLAG);
        globe.setColor(accent);
        globe.setStyle(Paint.Style.STROKE);
        globe.setStrokeWidth(Math.max(1.0f, unit));
        canvas.drawCircle(centerX, centerY, radius, globe);
        canvas.drawOval(new RectF(centerX - radius * 0.44f, centerY - radius,
                centerX + radius * 0.44f, centerY + radius), globe);
        canvas.drawLine(centerX - radius * 0.9f, centerY,
                centerX + radius * 0.9f, centerY, globe);
    }

    private static void drawCut(Canvas canvas, RectF rect, Paint paint, float cut) {
        Path path = new Path();
        path.moveTo(rect.left + cut, rect.top);
        path.lineTo(rect.right - cut, rect.top);
        path.lineTo(rect.right, rect.top + cut);
        path.lineTo(rect.right, rect.bottom - cut);
        path.lineTo(rect.right - cut, rect.bottom);
        path.lineTo(rect.left + cut, rect.bottom);
        path.lineTo(rect.left, rect.bottom - cut);
        path.lineTo(rect.left, rect.top + cut);
        path.close();
        canvas.drawPath(path, paint);
    }

    private static String fit(String value, Paint paint, float maxWidth) {
        if (value == null || value.isEmpty() || maxWidth <= 0.0f) return "";
        if (paint.measureText(value) <= maxWidth) return value;
        int end = value.length();
        while (end > 0) {
            end = value.offsetByCodePoints(0, value.codePointCount(0, end) - 1);
            String candidate = value.substring(0, end) + "…";
            if (paint.measureText(candidate) <= maxWidth) return candidate;
        }
        return "";
    }

    private static int[] palette(String id, String theme, int themeAccent, int themeHint) {
        int background = Color.rgb(22, 26, 34);
        int raised = Color.rgb(34, 41, 52);
        int pressed = Color.rgb(48, 58, 72);
        int text = Color.rgb(225, 230, 238);
        int muted = Color.rgb(140, 151, 168);
        int accent = themeAccent;
        if ("graphite".equals(id)) {
            background = Color.rgb(18, 20, 25);
            raised = Color.rgb(34, 37, 44);
            pressed = Color.rgb(54, 60, 70);
            text = Color.rgb(224, 228, 235);
            muted = Color.rgb(137, 145, 158);
            accent = Color.rgb(168, 181, 201);
        } else if ("amber".equals(id) || "copper".equals(id)) {
            background = Color.rgb(26, 21, 15);
            raised = Color.rgb(54, 39, 24);
            pressed = Color.rgb(82, 57, 30);
            text = Color.rgb(255, 223, 173);
            muted = Color.rgb(183, 147, 101);
            accent = "copper".equals(id) ? Color.rgb(222, 136, 77) : Color.rgb(255, 190, 94);
        } else if ("violet".equals(id)) {
            background = Color.rgb(24, 19, 38);
            raised = Color.rgb(43, 32, 64);
            pressed = Color.rgb(65, 46, 91);
            text = Color.rgb(237, 226, 255);
            muted = Color.rgb(172, 154, 204);
            accent = Color.rgb(194, 151, 255);
        } else if ("ocean".equals(id) || "arctic".equals(id)) {
            background = Color.rgb(13, 24, 34);
            raised = Color.rgb(23, 43, 59);
            pressed = Color.rgb(34, 61, 80);
            text = Color.rgb(220, 239, 249);
            muted = Color.rgb(133, 170, 190);
            accent = "arctic".equals(id) ? Color.rgb(144, 223, 255) : Color.rgb(88, 203, 233);
        } else if ("steel".equals(id) || "paper".equals(id)) {
            background = "paper".equals(id) ? Color.rgb(223, 229, 235) : Color.rgb(27, 34, 42);
            raised = "paper".equals(id) ? Color.rgb(249, 251, 253) : Color.rgb(46, 57, 69);
            pressed = "paper".equals(id) ? Color.rgb(205, 218, 229) : Color.rgb(64, 78, 94);
            text = "paper".equals(id) ? Color.rgb(39, 53, 66) : Color.rgb(225, 234, 243);
            muted = "paper".equals(id) ? Color.rgb(99, 113, 127) : Color.rgb(139, 157, 174);
            accent = "paper".equals(id) ? Color.rgb(53, 113, 160) : Color.rgb(132, 173, 209);
        } else if ("rose".equals(id) || "sunset".equals(id)) {
            background = Color.rgb(36, 21, 30);
            raised = Color.rgb(59, 33, 47);
            pressed = Color.rgb(85, 45, 64);
            text = Color.rgb(255, 225, 236);
            muted = Color.rgb(194, 151, 168);
            accent = "sunset".equals(id) ? Color.rgb(255, 145, 107) : Color.rgb(255, 160, 193);
        } else if ("mint".equals(id) || "lime".equals(id) || "phosphor".equals(id)) {
            background = Color.rgb(15, 28, 21);
            raised = Color.rgb(28, 48, 36);
            pressed = Color.rgb(44, 70, 48);
            text = Color.rgb(220, 244, 225);
            muted = Color.rgb(137, 174, 147);
            accent = "lime".equals(id) ? Color.rgb(191, 242, 96)
                    : ("phosphor".equals(id) ? Color.rgb(177, 231, 144) : Color.rgb(135, 222, 170));
        } else if ("matrix".equals(id)) {
            background = Color.rgb(5, 20, 10);
            raised = Color.rgb(8, 45, 20);
            pressed = Color.rgb(9, 68, 27);
            text = Color.rgb(191, 255, 204);
            muted = Color.rgb(82, 176, 111);
            accent = Color.rgb(64, 255, 116);
        } else if ("synthwave".equals(id)) {
            background = Color.rgb(29, 16, 48);
            raised = Color.rgb(54, 25, 79);
            pressed = Color.rgb(78, 35, 109);
            text = Color.rgb(246, 228, 255);
            muted = Color.rgb(192, 153, 219);
            accent = Color.rgb(255, 91, 194);
        }
        if (id == null || "theme".equals(id)) {
            background = SoulKeysTheme.background(theme);
            raised = SoulKeysTheme.functionBackground(theme);
            pressed = SoulKeysTheme.pressedBackground(theme);
            text = SoulKeysTheme.text(theme, Color.WHITE);
            muted = SoulKeysTheme.hint(theme, themeHint);
            accent = themeAccent;
        }
        return new int[]{background, raised, pressed, text, muted, accent};
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
