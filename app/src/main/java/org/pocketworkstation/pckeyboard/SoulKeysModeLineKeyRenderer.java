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

/** Draws one independently tappable segment inside a continuous mode-line panel. */
final class SoulKeysModeLineKeyRenderer {
    private SoulKeysModeLineKeyRenderer() {
    }

    static void draw(View host, Canvas canvas, Keyboard.Key key,
            int paddingLeft, int paddingTop, int themeAccent, int themeHint,
            float density, String theme, boolean isFirst, boolean isLast) {
        if (host == null || key == null || key.soulKeysModeLineComponentId == null
                || key.soulKeysModeLineDisplay == null
                || key.width <= 0 || key.height <= 0) return;

        Context context = host.getContext();
        SharedPreferences prefs = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        SoulKeysModeLinePresets.Preset preset = SoulKeysModeLinePresets.find(
                prefs.getString(SoulKeysModeLinePresets.PRESET_KEY, "neovim"));
        String paletteId = prefs.getString(SoulKeysModeLinePresets.PALETTE_KEY,
                preset == null ? "phosphor" : preset.palette);
        String shape = prefs.getString(SoulKeysModeLinePresets.SHAPE_KEY,
                preset == null ? "square" : preset.shape);
        String typeface = prefs.getString(SoulKeysModeLinePresets.TYPEFACE_KEY,
                preset == null ? "mono" : preset.typeface);
        String surface = prefs.getString(SoulKeysModeLinePresets.SURFACE_KEY,
                preset == null ? "flat" : preset.surface);
        String animation = prefs.getBoolean("soulkeys_reduce_motion", false)
                ? "none" : prefs.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "none");
        int motionSpeed = clamp(prefs.getInt(
                SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100), 50, 150);
        int opacity = clamp(prefs.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 100), 20, 100);
        int borderWidth = clamp(prefs.getInt(SoulKeysModeLinePresets.BORDER_KEY, 0), 0, 3);
        int radius = clamp(prefs.getInt(SoulKeysModeLinePresets.RADIUS_KEY, 0), 0, 16);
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
        RectF segment = new RectF(0.0f, 0.0f, key.width, key.height);
        boolean plainStatusline = "square".equals(shape)
                && "flat".equals(surface) && "none".equals(animation);
        float corner = radius * unit;
        if ("square".equals(shape)) corner = 0.0f;
        else if ("pill".equals(shape) || "capsule".equals(shape)) {
            corner = segment.height() * 0.5f;
        } else if ("cut".equals(shape)) {
            corner = Math.min(5.0f * unit, segment.height() * 0.22f);
        } else if ("segmented".equals(shape) || "underline".equals(shape)) {
            corner = 2.0f * unit;
        } else if ("rail".equals(shape)) {
            corner = Math.min(4.0f * unit, segment.height() * 0.18f);
        }

        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);

        Path panelShape = segmentPath(segment, corner, isFirst, isLast, shape);
        Paint surfacePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        surfacePaint.setColor(key.pressed ? pressed
                : ("flat".equals(surface) ? fill : raised));
        if ("outline".equals(surface) || "line".equals(surface)) {
            surfacePaint.setAlpha(0);
        } else if ("glass".equals(surface)) {
            surfacePaint.setAlpha(Math.min(255, Math.round(opacity * 2.15f)));
        } else {
            surfacePaint.setAlpha(opacity * 255 / 100);
        }
        canvas.drawPath(panelShape, surfacePaint);

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setColor(accent);
        float rimWidth = Math.max(0.7f * unit, borderWidth * 0.75f * unit);
        if ("glow".equals(animation)) {
            rimWidth += 0.25f * unit;
            rim.setShadowLayer((1.0f + 3.0f * wave) * unit, 0.0f, 0.0f, accent);
            rim.setAlpha(Math.round((62.0f + 160.0f * wave) * opacity / 100.0f));
        } else if ("pulse".equals(animation) || "breathe".equals(animation)) {
            rimWidth = (0.7f + 1.0f * wave) * unit;
            rim.setAlpha(Math.round((48.0f + 145.0f * wave) * opacity / 100.0f));
        } else if ("soft".equals(animation)) {
            rim.setAlpha(Math.round((54.0f + 100.0f * wave) * opacity / 100.0f));
        } else {
            rim.setAlpha(opacity * 255 / 100);
        }
        rim.setStrokeWidth(rimWidth);
        if (borderWidth > 0 || "outline".equals(surface)) {
            float inset = rimWidth * 0.5f;
            float leftArc = isFirst ? corner : 0.0f;
            float rightArc = isLast ? corner : 0.0f;
            canvas.drawLine(leftArc, inset, key.width - rightArc, inset, rim);
            canvas.drawLine(leftArc, key.height - inset,
                    key.width - rightArc, key.height - inset, rim);
            if (isFirst) {
                canvas.drawLine(inset, corner, inset, key.height - corner, rim);
            }
            if (isLast) {
                canvas.drawLine(key.width - inset, corner,
                        key.width - inset, key.height - corner, rim);
            }
        }
        rim.clearShadowLayer();

        if (!isFirst) {
            if (plainStatusline) {
                Paint divider = textPaint(typeface, muted, 8.0f * unit * scale);
                divider.setTextAlign(Paint.Align.CENTER);
                float baseline = segment.centerY()
                        - (divider.ascent() + divider.descent()) * 0.5f;
                canvas.drawText("|", 2.8f * unit, baseline, divider);
            } else {
                Paint divider = new Paint(Paint.ANTI_ALIAS_FLAG);
                divider.setColor(accent);
                divider.setAlpha(66);
                divider.setStrokeWidth(Math.max(0.7f, 0.8f * unit));
                canvas.drawLine(0.0f, 5.0f * unit, 0.0f,
                        Math.max(5.0f * unit, key.height - 5.0f * unit), divider);
            }
        }

        if (key.pressed && !plainStatusline) {
            RectF active = new RectF(3.0f * unit, 3.0f * unit,
                    Math.max(3.0f * unit, key.width - 3.0f * unit),
                    Math.max(3.0f * unit, key.height - 3.0f * unit));
            Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            activePaint.setColor(accent);
            activePaint.setAlpha(76);
            float activeRadius = Math.min(6.0f * unit, active.height() * 0.35f);
            canvas.drawRoundRect(active, activeRadius, activeRadius, activePaint);
            Paint activeEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
            activeEdge.setStyle(Paint.Style.STROKE);
            activeEdge.setColor(accent);
            activeEdge.setAlpha(175);
            activeEdge.setStrokeWidth(0.9f * unit);
            canvas.drawRoundRect(active, activeRadius, activeRadius, activeEdge);
        }

        if (!"none".equals(animation) && isFirst) {
            host.postInvalidateOnAnimation();
        }
        if ("scan".equals(animation)) {
            float sweepX = phase * Math.max(host.getWidth(), key.width)
                    - (key.x + paddingLeft);
            if (sweepX >= 0.0f && sweepX <= key.width) {
                Paint scan = new Paint(Paint.ANTI_ALIAS_FLAG);
                scan.setColor(accent);
                scan.setAlpha(130);
                canvas.drawRoundRect(new RectF(sweepX - unit, 1.0f * unit,
                        sweepX + unit, key.height - 1.0f * unit),
                        unit, unit, scan);
            }
        } else if ("orbit".equals(animation)) {
            float orbitX = phase * Math.max(host.getWidth(), key.width)
                    - (key.x + paddingLeft);
            if (orbitX >= -2.0f * unit && orbitX <= key.width + 2.0f * unit) {
                Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
                orbit.setColor(accent);
                orbit.setAlpha(210);
                canvas.drawCircle(orbitX, segment.centerY(), Math.max(1.0f, unit * 1.5f), orbit);
            }
        } else if ("ripple".equals(animation) && isFirst) {
            Paint ripple = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripple.setColor(accent);
            ripple.setStyle(Paint.Style.STROKE);
            ripple.setStrokeWidth(unit);
            ripple.setAlpha(Math.round(130.0f * (1.0f - wave)));
            canvas.drawCircle(segment.centerX(), segment.centerY(),
                    Math.min(segment.width(), segment.height()) * 0.36f * wave, ripple);
        }

        RectF bounds = new RectF(5.0f * unit, 2.0f * unit,
                Math.max(5.0f * unit, key.width - 5.0f * unit),
                Math.max(2.0f * unit, key.height - 2.0f * unit));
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
            drawSuggestions(canvas, bounds, value, textColor, accent, muted, unit, scale, typeface, plainStatusline);
        } else {
            drawComponentValue(canvas, bounds, key.soulKeysModeLineComponentId,
                    value, textColor, muted, accent, unit, scale, typeface, plainStatusline);
        }
        canvas.restore();
    }

    private static Path segmentPath(RectF bounds, float radius,
            boolean first, boolean last, String shape) {
        Path path = new Path();
        if ("cut".equals(shape)) {
            float cut = Math.min(radius, Math.min(bounds.height() * 0.22f,
                    bounds.width() * 0.35f));
            path.moveTo(bounds.left + (first ? cut : 0.0f), bounds.top);
            path.lineTo(bounds.right - (last ? cut : 0.0f), bounds.top);
            if (last) path.lineTo(bounds.right, bounds.top + cut);
            else path.lineTo(bounds.right, bounds.top);
            path.lineTo(bounds.right, bounds.bottom - (last ? cut : 0.0f));
            if (last) path.lineTo(bounds.right - cut, bounds.bottom);
            else path.lineTo(bounds.right, bounds.bottom);
            path.lineTo(bounds.left + (first ? cut : 0.0f), bounds.bottom);
            if (first) path.lineTo(bounds.left, bounds.bottom - cut);
            else path.lineTo(bounds.left, bounds.bottom);
            path.lineTo(bounds.left, bounds.top + (first ? cut : 0.0f));
            if (first) path.lineTo(bounds.left + cut, bounds.top);
            path.close();
            return path;
        }
        float r = Math.min(radius, bounds.height() * 0.5f);
        float[] radii = new float[] {
            first ? r : 0.0f, first ? r : 0.0f,
            last ? r : 0.0f, last ? r : 0.0f,
            last ? r : 0.0f, last ? r : 0.0f,
            first ? r : 0.0f, first ? r : 0.0f
        };
        path.addRoundRect(bounds, radii, Path.Direction.CW);
        return path;
    }

    private static void drawComponentValue(Canvas canvas, RectF bounds,
            SoulKeysModeLine.ComponentId id, String value,
            int textColor, int muted, int accent, float unit, float scale, String typeface,
            boolean plainStatusline) {
        if (value == null || value.trim().isEmpty()) return;
        float rowScale = Math.max(0.90f,
                Math.min(1.20f, bounds.height() / (18.0f * unit)));
        float labelSize = (id == SoulKeysModeLine.ComponentId.BRAND ? 11.0f
                : (id == SoulKeysModeLine.ComponentId.MODE ? 9.8f
                : (id == SoulKeysModeLine.ComponentId.POSITION ? 8.0f : 8.6f)))
                * unit * scale * rowScale;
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
        if (!plainStatusline && (id == SoulKeysModeLine.ComponentId.MODE
                || id == SoulKeysModeLine.ComponentId.ENGINE
                || id == SoulKeysModeLine.ComponentId.LAYOUT
                || id == SoulKeysModeLine.ComponentId.SELECTION
                || id == SoulKeysModeLine.ComponentId.SEARCH
                || id == SoulKeysModeLine.ComponentId.PREFIX
                || id == SoulKeysModeLine.ComponentId.MODIFIERS)) {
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
            int textColor, int accent, int muted, float unit, float scale, String typeface,
            boolean plainStatusline) {
        if (encoded == null || encoded.trim().isEmpty()) return;
        String[] parts = encoded.split("\\s+·\\s+");
        int count = Math.min(3, parts.length);
        if (plainStatusline) {
            float cellWidth = bounds.width() / count;
            float baseTextSize = 7.0f * unit * scale;
            Paint label = textPaint(typeface, textColor, baseTextSize);
            label.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < count; i++) {
                label.setTextSize(baseTextSize);
                String fitted = fit(parts[i].trim(), label,
                        Math.max(0.0f, cellWidth - 3.0f * unit));
                if (!fitted.isEmpty()) {
                    float baseline = bounds.centerY()
                            - (label.ascent() + label.descent()) * 0.5f;
                    canvas.drawText(fitted, bounds.left + cellWidth * (i + 0.5f),
                            baseline, label);
                }
            }
            return;
        }
        float gap = 1.5f * unit;
        float width = (bounds.width() - gap * (count - 1)) / count;
        float baseTextSize = 6.6f * unit * scale;
        Paint label = textPaint(typeface, textColor, baseTextSize);
        label.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < count; i++) {
            label.setTextSize(baseTextSize);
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
        float originalSize = paint.getTextSize();
        float minimumSize = Math.max(5.0f, originalSize * 0.68f);
        for (int attempt = 0; attempt <= 4; attempt++) {
            float candidateSize = Math.max(minimumSize,
                    originalSize * (1.0f - attempt * 0.08f));
            paint.setTextSize(candidateSize);
            if (paint.measureText(value) <= maxWidth) return value;
        }
        paint.setTextSize(minimumSize);
        return ellipsize(value, paint, maxWidth);
    }

    private static String ellipsize(String value, Paint paint, float maxWidth) {
        if (paint.measureText("…") > maxWidth) return "";
        int count = value.codePointCount(0, value.length());
        while (count >= 0) {
            int end = value.offsetByCodePoints(0, count);
            String candidate = value.substring(0, end) + "…";
            if (paint.measureText(candidate) <= maxWidth) return candidate;
            if (count == 0) break;
            count--;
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
        } else if ("phosphor".equals(id)) {
            background = Color.rgb(32, 42, 33);
            raised = Color.rgb(52, 75, 50);
            pressed = Color.rgb(52, 75, 50);
            text = Color.rgb(154, 203, 120);
            muted = Color.rgb(88, 115, 74);
            accent = Color.rgb(214, 164, 93);
        } else if ("mint".equals(id) || "lime".equals(id)) {
            background = Color.rgb(15, 28, 21);
            raised = Color.rgb(28, 48, 36);
            pressed = Color.rgb(44, 70, 48);
            text = Color.rgb(220, 244, 225);
            muted = Color.rgb(137, 174, 147);
            accent = "lime".equals(id) ? Color.rgb(191, 242, 96) : Color.rgb(135, 222, 170);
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
