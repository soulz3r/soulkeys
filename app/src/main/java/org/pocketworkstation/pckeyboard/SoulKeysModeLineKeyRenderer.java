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
    private static final class RenderScratch {
        final RectF segment = new RectF();
        final RectF componentBorder = new RectF();
        final RectF fullRow = new RectF();
        final RectF bounds = new RectF();
        final RectF selected = new RectF();
        final RectF scan = new RectF();
        final RectF globeOval = new RectF();
        final float[] cornerRadii = new float[8];
        final int[] palette = new int[6];
        final Path path = new Path();
        final Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint divider = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint activeEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint scanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint ripple = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sectionDivider = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint globe = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    private static final ThreadLocal<RenderScratch> SCRATCH =
            new ThreadLocal<RenderScratch>() {
                @Override protected RenderScratch initialValue() {
                    return new RenderScratch();
                }
            };

    private SoulKeysModeLineKeyRenderer() {
    }

    private static RenderScratch scratch() {
        return SCRATCH.get();
    }

    private static Paint resetPaint(Paint paint) {
        paint.reset();
        paint.setAntiAlias(true);
        return paint;
    }

    static void draw(View host, Canvas canvas, Keyboard.Key key,
            int paddingLeft, int paddingTop, int themeAccent, int themeHint,
            float density, String theme, boolean isFirst, boolean isLast,
            boolean lastDrawn, float panelLeft, float panelTop,
            float panelRight, float panelBottom) {
        if (host == null || key == null || key.soulKeysModeLineComponentId == null
                || key.soulKeysModeLineDisplay == null
                || key.width <= 0 || key.height <= 0) return;

        RenderScratch scratch = scratch();
        Context context = host.getContext();
        SharedPreferences prefs = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        SoulKeysModeLinePresets.Preset preset = SoulKeysModeLinePresets.find(
                prefs.getString(SoulKeysModeLinePresets.PRESET_KEY, "neovim"));
        String paletteId = prefs.getString(SoulKeysModeLinePresets.PALETTE_KEY,
                preset == null ? "theme" : preset.palette);
        String shape = prefs.getString(SoulKeysModeLinePresets.SHAPE_KEY,
                preset == null ? "square" : preset.shape);
        String typeface = prefs.getString(SoulKeysModeLinePresets.TYPEFACE_KEY,
                preset == null ? "mono" : preset.typeface);
        String surface = prefs.getString(SoulKeysModeLinePresets.SURFACE_KEY,
                preset == null ? "line" : preset.surface);
        String animation = prefs.getBoolean("soulkeys_reduce_motion", false)
                ? "none" : prefs.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "none");
        int motionSpeed = clamp(prefs.getInt(
                SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100), 50, 150);
        int opacity = clamp(prefs.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 100), 20, 100);
        int borderWidth = clamp(prefs.getInt(SoulKeysModeLinePresets.BORDER_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH), 0, 3);
        String borderScope = prefs.getString(
                SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE);
        int borderOpacity = clamp(prefs.getInt(
                SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY), 10, 100);
        int borderInset = clamp(prefs.getInt(
                SoulKeysModeLinePresets.BORDER_INSET_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_INSET), 0, 8);
        int borderRadius = clamp(prefs.getInt(
                SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS), 0, 16);
        String borderColorMode = prefs.getString(
                SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR);
        int radius = clamp(prefs.getInt(SoulKeysModeLinePresets.RADIUS_KEY, 0), 0, 16);
        float unit = Math.max(1.0f, density);
        float scale = clamp(prefs.getInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100),
                75, 140) / 100.0f;
        int[] palette = scratch.palette;
        palette(paletteId, theme, themeAccent, themeHint, palette);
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
        int borderColor = componentColor(borderColorMode, accent, muted, textColor, accent);

        long duration = Math.max(320L, Math.min(1600L, 90000L / motionSpeed));
        float phase = (android.os.SystemClock.uptimeMillis() % duration) / (float) duration;
        float wave = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
        RectF segment = scratch.segment;
        segment.set(0.0f, 0.0f, key.width, key.height);
        boolean plainStatusline = "square".equals(shape)
                && ("flat".equals(surface) || "line".equals(surface))
                && "none".equals(animation);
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

        Path panelShape = segmentPath(segment, corner, isFirst, isLast,
                shape, scratch.path, scratch.cornerRadii);
        Paint surfacePaint = resetPaint(scratch.surface);
        surfacePaint.setColor(SoulKeysTheme.keyboardBackground(theme));
        surfacePaint.setAlpha(255);
        canvas.drawPath(panelShape, surfacePaint);

        Paint rim = resetPaint(scratch.rim);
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
        if ("components".equals(borderScope) && borderWidth > 0) {
            rim.setColor(borderColor);
            rim.setAlpha(borderOpacity * 255 / 100);
            float borderStroke = Math.max(0.7f * unit, borderWidth * unit);
            rim.setStrokeWidth(borderStroke);
            RectF componentBorder = scratch.componentBorder;
            componentBorder.set(segment);
            componentBorder.inset(borderStroke * 0.5f + borderInset * unit,
                    borderStroke * 0.5f + borderInset * unit);
            if (componentBorder.width() > 0.0f && componentBorder.height() > 0.0f) {
                Path outline = segmentPath(componentBorder,
                        Math.max(0.0f, borderRadius * unit - borderInset * unit),
                        true, true, shape, scratch.path, scratch.cornerRadii);
                canvas.drawPath(outline, rim);
            }
        } else if ("row".equals(borderScope) && borderWidth > 0 && lastDrawn) {
            RectF fullRow = scratch.fullRow;
            fullRow.set(panelLeft, panelTop, panelRight, panelBottom);
            float borderStroke = Math.max(0.7f * unit, borderWidth * unit);
            float inset = borderStroke * 0.5f + borderInset * unit;
            fullRow.inset(inset, inset);
            rim.setColor(borderColor);
            rim.setAlpha(borderOpacity * 255 / 100);
            rim.setStrokeWidth(borderStroke);
            if (fullRow.width() > 0.0f && fullRow.height() > 0.0f) {
                Path outline = segmentPath(fullRow,
                        Math.max(0.0f, borderRadius * unit - borderInset * unit),
                        true, true, shape, scratch.path, scratch.cornerRadii);
                canvas.drawPath(outline, rim);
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
                Paint divider = resetPaint(scratch.divider);
                divider.setColor(accent);
                divider.setAlpha(66);
                divider.setStrokeWidth(Math.max(0.7f, 0.8f * unit));
                canvas.drawLine(0.0f, 5.0f * unit, 0.0f,
                        Math.max(5.0f * unit, key.height - 5.0f * unit), divider);
            }
        }

        if (key.pressed) {
            Paint activeEdge = resetPaint(scratch.activeEdge);
            activeEdge.setColor(accent);
            activeEdge.setAlpha(210);
            activeEdge.setStrokeWidth(Math.max(1.0f, 1.2f * unit));
            canvas.drawLine(4.0f * unit, key.height - 1.8f * unit,
                    Math.max(4.0f * unit, key.width - 4.0f * unit),
                    key.height - 1.8f * unit, activeEdge);
        }

        if (!"none".equals(animation) && isFirst) {
            host.postInvalidateOnAnimation();
        }
        if ("scan".equals(animation)) {
            float sweepX = phase * Math.max(host.getWidth(), key.width)
                    - (key.x + paddingLeft);
            if (sweepX >= 0.0f && sweepX <= key.width) {
                Paint scan = resetPaint(scratch.scanPaint);
                scan.setColor(accent);
                scan.setAlpha(130);
                scratch.scan.set(sweepX - unit, 1.0f * unit,
                        sweepX + unit, key.height - 1.0f * unit);
                canvas.drawRoundRect(scratch.scan, unit, unit, scan);
            }
        } else if ("orbit".equals(animation)) {
            float orbitX = phase * Math.max(host.getWidth(), key.width)
                    - (key.x + paddingLeft);
            if (orbitX >= -2.0f * unit && orbitX <= key.width + 2.0f * unit) {
                Paint orbit = resetPaint(scratch.orbit);
                orbit.setColor(accent);
                orbit.setAlpha(210);
                canvas.drawCircle(orbitX, segment.centerY(), Math.max(1.0f, unit * 1.5f), orbit);
            }
        } else if ("ripple".equals(animation) && isFirst) {
            Paint ripple = resetPaint(scratch.ripple);
            ripple.setColor(accent);
            ripple.setStyle(Paint.Style.STROKE);
            ripple.setStrokeWidth(unit);
            ripple.setAlpha(Math.round(130.0f * (1.0f - wave)));
            canvas.drawCircle(segment.centerX(), segment.centerY(),
                    Math.min(segment.width(), segment.height()) * 0.36f * wave, ripple);
        }
        if (prefs.getBoolean(SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY, false)
                && isFirstVisibleRight(prefs, key.soulKeysModeLineDisplay,
                        key.soulKeysModeLineComponentId)) {
            Paint sectionDivider = resetPaint(scratch.sectionDivider);
            sectionDivider.setColor(muted);
            sectionDivider.setAlpha(180);
            sectionDivider.setStrokeWidth(Math.max(0.7f * unit, 1.0f));
            float dividerX = -3.0f * unit;
            canvas.drawLine(dividerX, 4.0f * unit,
                    dividerX, key.height - 4.0f * unit, sectionDivider);
        }

        SoulKeysModeLine.ComponentId componentId = key.soulKeysModeLineComponentId;
        String labelOverride = prefs.getString(
                SoulKeysModeLinePresets.componentKey(componentId, "label"), "").trim();
        SoulKeysModeLine.Component component =
                key.soulKeysModeLineDisplay.component(componentId);
        String value = component == null ? "" : component.value;
        if (!labelOverride.isEmpty()
                && componentId != SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            value = labelOverride;
        }
        if (componentId == SoulKeysModeLine.ComponentId.POSITION
                && labelOverride.isEmpty()) {
            value = SoulKeysModeLine.formatCursorPosition(value, prefs.getString(
                    SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY, "line-column"));
        }
        int componentScale = clamp(prefs.getInt(
                SoulKeysModeLinePresets.componentKey(componentId, "scale"), 100), 75, 140);
        int componentPadding = clamp(prefs.getInt(
                SoulKeysModeLinePresets.componentKey(componentId, "padding"), 0), 0, 12);
        String componentColorMode = prefs.getString(
                SoulKeysModeLinePresets.componentKey(componentId, "color"), "auto");
        boolean componentBold = !"medium".equals(prefs.getString(
                SoulKeysModeLinePresets.componentKey(componentId, "weight"), "bold"));
        float componentTextScale = scale * componentScale / 100.0f;
        RectF bounds = scratch.bounds;
        bounds.set((5.0f + componentPadding) * unit, 2.0f * unit,
                Math.max((5.0f + componentPadding) * unit,
                        key.width - (5.0f + componentPadding) * unit),
                Math.max(2.0f * unit, key.height - 2.0f * unit));
        int automaticColor = componentId == SoulKeysModeLine.ComponentId.MODE
                || componentId == SoulKeysModeLine.ComponentId.BRAND
                || componentId == SoulKeysModeLine.ComponentId.PREFIX
                || componentId == SoulKeysModeLine.ComponentId.MODIFIERS
                || componentId == SoulKeysModeLine.ComponentId.SELECTION
                || componentId == SoulKeysModeLine.ComponentId.SEARCH ? accent
                : (componentId == SoulKeysModeLine.ComponentId.POSITION ? muted : textColor);
        int componentTextColor = componentColor(
                componentColorMode, accent, muted, textColor, automaticColor);
        if (componentId == SoulKeysModeLine.ComponentId.LANGUAGE) {
            String languageStyle = prefs.getString(
                    SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY, "globe-code");
            int globeScale = clamp(prefs.getInt(
                    SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY, 100), 70, 140);
            boolean globeOnly = "globe".equals(languageStyle);
            boolean codeBeforeGlobe = "code-globe".equals(languageStyle);
            if (!"code".equals(languageStyle)) {
                float globeOffset = globeOnly ? 0.0f
                        : bounds.width() * (codeBeforeGlobe ? 0.19f : -0.19f) / unit;
                drawGlobe(canvas, bounds, accent, unit, globeScale / 100.0f, globeOffset);
            }
            if (!globeOnly) {
                Paint languagePaint = textPaint(typeface, componentTextColor,
                        7.2f * unit * componentTextScale, componentBold);
                languagePaint.setTextAlign(Paint.Align.CENTER);
                float codeWidth = bounds.width()
                        * (("globe-code".equals(languageStyle)
                                || codeBeforeGlobe) ? 0.52f : 0.88f);
                float codeX = bounds.centerX() + bounds.width()
                        * ("globe-code".equals(languageStyle) ? 0.22f
                                : (codeBeforeGlobe ? -0.22f : 0.0f));
                canvas.drawText(value.isEmpty() ? "EN" : fit(value, languagePaint, codeWidth),
                        codeX, bounds.centerY()
                                - (languagePaint.ascent() + languagePaint.descent()) * 0.5f,
                        languagePaint);
            }
        } else if (componentId == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            SoulKeysModeLineSuggestionRenderer.draw(canvas, bounds, value,
                    prefs, palette, unit, componentTextScale, typeface,
                    componentTextColor, componentBold,
                    key.soulKeysModeLinePressedSuggestionMask,
                    key.soulKeysModeLineAcceptedSuggestionIndex,
                    key.soulKeysModeLineSuggestionAcceptProgress,
                    key.soulKeysModeLineDisplay != null
                            && "CMD".equals(key.soulKeysModeLineDisplay.componentText(
                                    SoulKeysModeLine.ComponentId.STATUS)));
        } else {
            drawComponentValue(canvas, bounds, componentId, value,
                    textColor, muted, accent, unit, componentTextScale,
                    typeface, plainStatusline, componentTextColor, componentBold);
        }
        canvas.restore();
    }

    private static Path segmentPath(RectF bounds, float radius,
            boolean first, boolean last, String shape, Path path, float[] radii) {
        path.reset();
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
        radii[0] = first ? r : 0.0f;
        radii[1] = first ? r : 0.0f;
        radii[2] = last ? r : 0.0f;
        radii[3] = last ? r : 0.0f;
        radii[4] = last ? r : 0.0f;
        radii[5] = last ? r : 0.0f;
        radii[6] = first ? r : 0.0f;
        radii[7] = first ? r : 0.0f;
        path.addRoundRect(bounds, radii, Path.Direction.CW);
        return path;
    }

    private static void drawComponentValue(Canvas canvas, RectF bounds,
            SoulKeysModeLine.ComponentId id, String value,
            int textColor, int muted, int accent, float unit, float scale, String typeface,
            boolean plainStatusline, int componentTextColor, boolean componentBold) {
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
        Paint paint = textPaint(typeface, componentTextColor, labelSize, componentBold);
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
            Paint marker = resetPaint(scratch().marker);
            marker.setColor(accent);
            marker.setAlpha(90);
            float markerWidth = Math.max(0.0f, Math.min(
                    bounds.width() - 3.0f * unit,
                    Math.max(8.0f * unit, paint.measureText(fitted) + 8.0f * unit)));
            if (markerWidth > 0.0f && bounds.height() > 3.2f * unit) {
                RectF selected = scratch().selected;
                selected.set(bounds.centerX() - markerWidth * 0.5f,
                        bounds.bottom - 3.2f * unit,
                        bounds.centerX() + markerWidth * 0.5f,
                        bounds.bottom - 1.4f * unit);
                canvas.drawRoundRect(selected, unit, unit, marker);
            }
        }
        canvas.drawText(fitted, bounds.centerX(), baseline, paint);
    }

    private static void drawSuggestions(Canvas canvas, RectF bounds, String encoded,
            int textColor, int accent, int muted, float unit, float scale, String typeface,
            boolean plainStatusline, int componentTextColor, boolean componentBold) {
        if (encoded == null || encoded.trim().isEmpty()) return;
        String[] parts = encoded.split("\\s+·\\s+");
        int count = Math.min(3, parts.length);
        float gap = 1.5f * unit;
        float width = (bounds.width() - gap * (count - 1)) / count;
        float baseTextSize = 7.0f * unit * scale;
        Paint label = textPaint(typeface, componentTextColor, baseTextSize, componentBold);
        label.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < count; i++) {
            float left = bounds.left + i * (width + gap);
            String fitted = fit(parts[i].trim(), label,
                    Math.max(0.0f, width - 2.0f * unit));
            if (!fitted.isEmpty()) {
                float baseline = bounds.centerY()
                        - (label.ascent() + label.descent()) * 0.5f;
                canvas.drawText(fitted, left + width * 0.5f, baseline, label);
            }
        }
    }

    private static Paint textPaint(String typeface, int color, float size) {
        return textPaint(typeface, color, size, true);
    }

    private static Paint textPaint(
            String typeface, int color, float size, boolean bold) {
        Paint paint = resetPaint(scratch().text);
        paint.setColor(color);
        paint.setTextSize(size);
        int weight = bold ? Typeface.BOLD : Typeface.NORMAL;
        Typeface face = "mono".equals(typeface)
                ? Typeface.create("monospace", weight)
                : ("condensed".equals(typeface)
                        ? Typeface.create("sans-serif-condensed", weight)
                        : Typeface.create("sans-serif-medium", weight));
        paint.setTypeface(face);
        return paint;
    }

    private static void drawGlobe(
            Canvas canvas, RectF bounds, int accent, float unit,
            float scale, float horizontalOffsetDp) {
        float centerY = bounds.centerY();
        float radius = Math.min(bounds.height() * 0.24f, bounds.width() * 0.18f) * scale;
        float centerX = bounds.centerX() + horizontalOffsetDp * unit;
        RenderScratch scratch = scratch();
        Paint globe = resetPaint(scratch.globe);
        globe.setColor(accent);
        globe.setStyle(Paint.Style.STROKE);
        globe.setStrokeWidth(Math.max(1.0f, unit));
        canvas.drawCircle(centerX, centerY, radius, globe);
        scratch.globeOval.set(centerX - radius * 0.44f, centerY - radius,
                centerX + radius * 0.44f, centerY + radius);
        canvas.drawOval(scratch.globeOval, globe);
        canvas.drawLine(centerX - radius * 0.9f, centerY,
                centerX + radius * 0.9f, centerY, globe);
    }

    private static int componentColor(
            String mode, int accent, int muted, int text, int automatic) {
        if ("accent".equals(mode)) return accent;
        if ("muted".equals(mode)) return muted;
        if ("text".equals(mode)) return text;
        return automatic;
    }

    private static boolean isFirstVisibleRight(
            SharedPreferences prefs, SoulKeysModeLine.Display display,
            SoulKeysModeLine.ComponentId current) {
        int version = prefs.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0);
        String visibility = prefs.getString(
                SoulKeysModeLineConfig.VISIBILITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = prefs.getInt(
                SoulKeysModeLineConfig.DENSITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_DENSITY);
        int alignment = prefs.getInt(
                SoulKeysModeLineConfig.ALIGNMENT_KEY,
                SoulKeysModeLineConfig.DEFAULT_ALIGNMENT);
        SoulKeysModeLineConfig config;
        boolean hasSections = version >= SoulKeysModeLineConfig.SECTION_CONFIG_VERSION
                && prefs.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && prefs.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && prefs.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        if (hasSections) {
            config = SoulKeysModeLineConfig.fromSectionStorage(
                    prefs.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    prefs.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    prefs.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    visibility, density, alignment);
        } else {
            config = SoulKeysModeLineConfig.fromStorage(
                    prefs.getString(SoulKeysModeLineConfig.ORDER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ORDER),
                    visibility, density, alignment);
        }
        for (SoulKeysModeLine.ComponentId candidate : config.sections().right()) {
            SoulKeysModeLine.Component value = display.component(candidate);
            boolean visible = candidate == SoulKeysModeLine.ComponentId.LANGUAGE
                    || (config.isVisible(candidate) && value != null
                            && value.value != null && !value.value.trim().isEmpty());
            if (visible) return candidate == current;
        }
        return false;
    }

    private static void drawCut(Canvas canvas, RectF rect, Paint paint, float cut) {
        Path path = scratch().path;
        path.reset();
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

    private static void palette(
            String id, String theme, int themeAccent, int themeHint, int[] result) {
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
        result[0] = background;
        result[1] = raised;
        result[2] = pressed;
        result[3] = text;
        result[4] = muted;
        result[5] = accent;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
