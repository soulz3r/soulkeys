package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

/** Settings previews use the exact motion catalog evaluated by the live keyboard. */
final class SoulKeysMotionInteractionRenderer extends SoulKeysMotionDrawingBase {
    private final SoulKeysKeyPressPreviewRenderer keyPressPreview;

    private int popupInt(android.content.SharedPreferences prefs, String key) {
        return host.previewIntegerSetting(key, SoulKeysPreviewSettings.integer(prefs, key));
    }

    SoulKeysMotionInteractionRenderer(SoulKeysSettingsActivity host) {
        super(host);
        this.keyPressPreview = new SoulKeysKeyPressPreviewRenderer(host);
    }

    void drawPress(Canvas canvas, String theme, float width, float height,
            String style, float progress, SoulKeysKeyStyleOverrides.Style keyStyle,
            String keyClass, String keyLabel) {
        keyPressPreview.draw(canvas, theme, width, height, progress, keyStyle, keyClass, keyLabel);
    }

    void drawPopup(Canvas canvas, String theme, float width, float height,
            String style, float progress) {
        setFrame(style, progress);
        drawPopupFrame(canvas, theme, width, height);
    }

    void drawPopupFrame(Canvas canvas, String theme, float width, float height) {
        int deck = SoulKeysTheme.keyboardBackground(theme);
        int key = SoulKeysTheme.background(theme);
        int accent = SoulKeysTheme.accent(theme);
        String exitStyle = host.settingsPreferences().getString(
                "soulkeys_preview_exit_animation", "fade");
        String entryStyle = style;
        if ("slide".equals(entryStyle)) entryStyle = "slide-left";
        if ("slide".equals(exitStyle)) exitStyle = "slide-left";
        long entryDuration = Math.max(60L, Math.min(400L,
                SoulKeysPreviewSettings.integer(host.settingsPreferences(), "soulkeys_preview_entry_duration")));
        long holdDuration = 180L;
        long exitDuration = Math.max(60L, Math.min(400L,
                SoulKeysPreviewSettings.integer(host.settingsPreferences(), "soulkeys_preview_exit_duration")));
        long totalDuration = Math.max(1L, entryDuration + holdDuration + exitDuration);
        long elapsed = Math.round(clamp(progress) * totalDuration);
        boolean exiting = elapsed >= entryDuration + holdDuration;
        float phase = exiting
                ? clamp((elapsed - entryDuration - holdDuration) / (float) exitDuration)
                : clamp(Math.min(elapsed, entryDuration) / (float) entryDuration);
        String activeStyle = exiting ? exitStyle : entryStyle;
        phase = SoulKeysInteractionMotion.applyEasing(
                SoulKeysPreviewSettings.string(host.settingsPreferences(), "soulkeys_preview_easing"), phase);
        SoulKeysInteractionMotion.Frame frame = exiting
                ? SoulKeysInteractionMotion.evaluatePopupExit(activeStyle, phase,
                        SoulKeysInteractionMotion.reusableFrame())
                : SoulKeysInteractionMotion.evaluatePopupEntry(activeStyle, phase,
                        SoulKeysInteractionMotion.reusableFrame());

        float movementIntensity = popupInt(host.settingsPreferences(), "soulkeys_preview_movement_intensity") / 100.0f;
        float scaleIntensity = popupInt(host.settingsPreferences(), "soulkeys_preview_scale_intensity") / 100.0f;
        String direction = SoulKeysPreviewSettings.string(host.settingsPreferences(),
                exiting ? "soulkeys_preview_exit_direction" : "soulkeys_preview_entry_direction");
        float remaining = exiting ? phase : 1.0f - phase;
        float directional = host.dp(14) * movementIntensity * remaining;
        float offsetX = frame.translateX * host.dp(1) * movementIntensity;
        float offsetY = frame.translateY * host.dp(1) * movementIntensity;
        if ("up".equals(direction)) offsetY += (exiting ? -1.0f : 1.0f) * directional;
        else if ("down".equals(direction)) offsetY += (exiting ? 1.0f : -1.0f) * directional;
        else if ("left".equals(direction)) offsetX += (exiting ? -1.0f : 1.0f) * directional;
        else if ("right".equals(direction)) offsetX += (exiting ? 1.0f : -1.0f) * directional;

        android.content.SharedPreferences prefs = host.settingsPreferences();
        String backgroundMode = SoulKeysPreviewSettings.string(
                prefs, "soulkeys_preview_background");
        String backgroundColor = SoulKeysPreviewSettings.string(
                prefs, "soulkeys_preview_background_color");
        int surfaceColor = "accent".equals(backgroundColor) ? accent
                : ("key".equals(backgroundColor)
                        ? SoulKeysTheme.pressedBackground(theme) : SoulKeysTheme.background(theme));
        if ("custom".equals(backgroundColor)) {
            try {
                surfaceColor = Color.parseColor(SoulKeysPreviewSettings.string(
                        prefs, "soulkeys_preview_background_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
        int opacity = popupInt(prefs, "soulkeys_preview_opacity");
        int surfaceOpacity = "translucent".equals(backgroundMode)
                ? Math.min(opacity, 65) : opacity;
        int textColor = accent;
        String textMode = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_text_color");
        if ("key".equals(textMode)) {
            textColor = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        } else if ("custom".equals(textMode)) {
            try {
                textColor = Color.parseColor(SoulKeysPreviewSettings.string(
                        prefs, "soulkeys_preview_custom_text_color"));
            } catch (IllegalArgumentException ignored) { }
        }

        int configuredPopupWidth = popupInt(prefs, "soulkeys_preview_width");
        int configuredPopupHeight = popupInt(prefs, "soulkeys_preview_height");
        int configuredPopupPadding = popupInt(prefs, "soulkeys_preview_padding");
        String font = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_font");
        String family = "monospace".equals(font) ? "monospace"
                : ("serif".equals(font) ? "serif" : "sans-serif");
        String weight = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_weight");
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(android.graphics.Typeface.create(family,
                "regular".equals(weight) ? android.graphics.Typeface.NORMAL
                        : android.graphics.Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        float configuredTextSize = host.sp(
                popupInt(prefs, "soulkeys_preview_size"));
        paint.setTextSize(configuredTextSize);
        Paint.FontMetrics configuredMetrics = paint.getFontMetrics();
        SoulKeysPopupGeometry.Size popupSize = SoulKeysPopupGeometry.resolveSize(
                configuredPopupWidth, configuredPopupHeight, configuredPopupPadding,
                host.getResources().getDisplayMetrics().density,
                Math.max(1, Math.round(paint.measureText("a"))),
                Math.max(1, Math.round(configuredMetrics.descent - configuredMetrics.ascent)),
                Math.max(1, Math.round(width)), Math.max(1, Math.round(height)));
        float popupWidth = popupSize.widthPx;
        float popupHeight = popupSize.heightPx;
        float popupPaddingX = popupSize.paddingXPx;
        float popupPaddingY = popupSize.paddingYPx;
        float keyWidth = Math.min(host.dp(98), width * 0.28f);
        float keyHeight = height * 0.32f;
        float keyCenterY = height * 0.73f;
        float keyTop = keyCenterY - keyHeight * 0.5f;
        boolean centeredPopup = "centered".equals(
                SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_position"));
        float popupBaseCenterY = centeredPopup
                ? host.dp(22) + popupHeight * 0.5f
                : keyTop - popupHeight * 0.5f - host.dp(4);
        float popupOffsetX = host.dp(
                popupInt(prefs, "soulkeys_preview_offset_x"));
        float popupOffsetY = host.dp(
                popupInt(prefs, "soulkeys_preview_offset_y"));
        float centerX = SoulKeysPopupGeometry.clampCenter(
                width * 0.5f + popupOffsetX + offsetX, popupWidth, width);
        float centerY = SoulKeysPopupGeometry.clampCenter(
                popupBaseCenterY + popupOffsetY + offsetY, popupHeight, height);
        float scaleX = 1.0f + (frame.scaleX - 1.0f) * scaleIntensity;
        float scaleY = 1.0f + (frame.scaleY - 1.0f) * scaleIntensity;
        String shape = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_shape");
        float radius = host.dp(popupInt(prefs, "soulkeys_preview_radius"));
        if ("pill".equals(shape)) radius = popupHeight * 0.5f;
        else if ("square".equals(shape)) radius = 0.0f;
        else if ("keycap".equals(shape)) radius = host.dp(5);
        radius = Math.min(radius, Math.min(popupWidth, popupHeight) * 0.5f);
        int shadow = popupInt(prefs, "soulkeys_preview_shadow");
        int border = popupInt(prefs, "soulkeys_preview_border_width");

        canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(frame.rotation * scaleIntensity);
        canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY));
        float left = -popupWidth * 0.5f;
        float top = -popupHeight * 0.5f;
        float right = popupWidth * 0.5f;
        float bottom = popupHeight * 0.5f;

        boolean hasSurface = !"none".equals(backgroundMode);
        if (shadow > 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(60, 0, 0, 0));
            float depth = host.dp(shadow * 0.25f);
            canvas.drawRoundRect(left, top + depth, right, bottom + depth,
                    radius, radius, paint);
        }
        if (hasSurface) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SoulKeysTheme.withOpacity(
                    surfaceColor, Math.round(surfaceOpacity * frame.alpha)));
            paint.setAlpha(255);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }
        if (border > 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(border));
            paint.setColor(SoulKeysTheme.withOpacity(
                    SoulKeysPreviewSettings.borderColor(prefs, theme),
                    Math.round(opacity * frame.alpha)));
            paint.setAlpha(255);
            RectF outline = new RectF(left, top, right, bottom);
            float inset = host.dp(border) * 0.5f;
            outline.inset(inset, inset);
            canvas.drawRoundRect(outline, Math.max(0.0f, radius - inset),
                    Math.max(0.0f, radius - inset), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        float innerHeight = Math.max(host.dp(1), popupHeight - popupPaddingY * 2.0f);
        float previewTextSize = configuredTextSize * popupSize.textScale;
        previewTextSize = Math.min(previewTextSize, innerHeight * 0.82f);
        paint.setTextSize(previewTextSize);
        paint.setColor(SoulKeysTheme.withOpacity(
                textColor, Math.round(opacity * frame.alpha)));
        paint.setAlpha(255);
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = -(metrics.ascent + metrics.descent) * 0.5f;
        canvas.drawText("a", 0.0f, baseline, paint);
        paint.setAlpha(255);
        canvas.restore();

        keycap(canvas, width * 0.5f, keyCenterY, keyWidth, keyHeight,
                key, host.dp(11), 1.0f, 1.0f, 0.0f);
        label(canvas, "a", width * 0.5f, keyCenterY + host.dp(6),
                host.dp(21), SoulKeysTheme.text(theme,
                        SoulKeysSettingsActivity.FALLBACK_TEXT), 1.0f, 1.0f, 1.0f);
        caption(canvas, exiting ? "CHARACTER PREVIEW  /  EXIT"
                : "CHARACTER PREVIEW  /  ENTRY", host.dp(8), host.dp(14), accent);
        caption(canvas, activeStyle.toUpperCase(java.util.Locale.ROOT),
                host.dp(8), height - host.dp(7), deck);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }
}
