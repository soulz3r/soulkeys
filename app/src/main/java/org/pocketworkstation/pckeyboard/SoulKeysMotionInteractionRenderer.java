package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

/** Settings previews use the exact motion catalog evaluated by the live keyboard. */
final class SoulKeysMotionInteractionRenderer extends SoulKeysMotionDrawingBase {
    SoulKeysMotionInteractionRenderer(SoulKeysSettingsActivity host) {
        super(host);
    }

    void drawPress(Canvas canvas, String theme, float width, float height,
            String style, float progress) {
        setFrame(style, progress);
        drawPressFrame(canvas, theme, width, height);
    }

    void drawPopup(Canvas canvas, String theme, float width, float height,
            String style, float progress) {
        setFrame(style, progress);
        drawPopupFrame(canvas, theme, width, height);
    }

    void drawPressFrame(Canvas canvas, String theme, float width, float height) {
        int deck = SoulKeysTheme.keyboardBackground(theme);
        int key = SoulKeysTheme.background(theme);
        int pressed = SoulKeysTheme.pressedBackground(theme);
        int accent = SoulKeysTheme.accent(theme);
        int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        long downDuration = SoulKeysInteractionMotion.pressDurationMillis(style, true);
        long holdDuration = 170L;
        long upDuration = SoulKeysInteractionMotion.pressDurationMillis(style, false);
        long totalDuration = Math.max(1L, downDuration + holdDuration + upDuration);
        long elapsed = Math.round(clamp(progress) * totalDuration);
        float press;
        if (elapsed < downDuration) {
            press = downDuration == 0L ? 1.0f : elapsed / (float) downDuration;
        } else if (elapsed < downDuration + holdDuration) {
            press = 1.0f;
        } else {
            float release = upDuration == 0L ? 1.0f
                    : (elapsed - downDuration - holdDuration) / (float) upDuration;
            press = 1.0f - clamp(release);
        }
        SoulKeysInteractionMotion.Frame frame =
                SoulKeysInteractionMotion.evaluatePress(style, press,
                        SoulKeysInteractionMotion.reusableFrame());
        float intensity = Math.max(50, Math.min(150,
                host.settingsPreferences().getInt("soulkeys_press_intensity", 100))) / 100.0f;
        float centerX = width * 0.5f;
        float centerY = height * 0.62f;
        float keyWidth = Math.min(host.dp(104), width * 0.30f);
        float keyHeight = height * 0.37f;
        int surface = blend(key, pressed, press);
        if (frame.colorMix > 0.001f) {
            surface = blend(surface, accent, frame.colorMix * intensity);
        }
        float scaleX = 1.0f + (frame.scaleX - 1.0f) * intensity;
        float scaleY = 1.0f + (frame.scaleY - 1.0f) * intensity;
        keycap(canvas, centerX + frame.translateX * host.dp(1) * intensity,
                centerY + frame.translateY * host.dp(1) * intensity,
                keyWidth, keyHeight, surface, host.dp(12),
                Math.max(0.04f, scaleX), Math.max(0.04f, scaleY),
                frame.rotation * intensity);

        if (frame.glow > 0.001f || frame.ripple > 0.001f) {
            int passes = frame.glow > 0.62f ? 3 : 1;
            for (int i = 0; i < passes; i++) {
                float spread = (frame.glow * 2.4f + frame.ripple * 3.2f
                        + i * 1.25f) * intensity;
                float outset = host.dp(1.0f + spread);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(host.dp(Math.max(0.5f, 1.5f - i * 0.28f)));
                paint.setColor(accent);
                paint.setAlpha(Math.max(0, Math.min(190, Math.round(150.0f
                        * Math.max(frame.glow, frame.ripple * 0.65f)
                        * intensity * (1.0f - i * 0.22f)))));
                canvas.drawRoundRect(centerX - keyWidth * 0.5f - outset,
                        centerY - keyHeight * 0.5f - outset,
                        centerX + keyWidth * 0.5f + outset,
                        centerY + keyHeight * 0.5f + outset,
                        host.dp(14) + outset, host.dp(14) + outset, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
        label(canvas, "S", centerX, centerY + host.dp(7), host.dp(27),
                foreground, 1.0f, 1.0f, 1.0f);
        caption(canvas, "KEY DOWN  /  KEY UP", host.dp(8), host.dp(14), accent);
        caption(canvas, style.toUpperCase(java.util.Locale.ROOT),
                host.dp(8), height - host.dp(7), deck);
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
                host.settingsPreferences().getInt("soulkeys_preview_entry_duration",
                        (int) SoulKeysInteractionMotion.popupEntryDurationMillis(entryStyle))));
        long holdDuration = 180L;
        long exitDuration = Math.max(60L, Math.min(400L,
                host.settingsPreferences().getInt("soulkeys_preview_exit_duration",
                        (int) SoulKeysInteractionMotion.popupExitDurationMillis(exitStyle))));
        long totalDuration = Math.max(1L, entryDuration + holdDuration + exitDuration);
        long elapsed = Math.round(clamp(progress) * totalDuration);
        boolean exiting = elapsed >= entryDuration + holdDuration;
        float phase = exiting
                ? clamp((elapsed - entryDuration - holdDuration) / (float) exitDuration)
                : clamp(Math.min(elapsed, entryDuration) / (float) entryDuration);
        String activeStyle = exiting ? exitStyle : entryStyle;
        phase = SoulKeysInteractionMotion.applyEasing(
                host.settingsPreferences().getString("soulkeys_preview_easing", "system"), phase);
        SoulKeysInteractionMotion.Frame frame = exiting
                ? SoulKeysInteractionMotion.evaluatePopupExit(activeStyle, phase,
                        SoulKeysInteractionMotion.reusableFrame())
                : SoulKeysInteractionMotion.evaluatePopupEntry(activeStyle, phase,
                        SoulKeysInteractionMotion.reusableFrame());

        float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                host.settingsPreferences().getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
        float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                host.settingsPreferences().getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
        String direction = host.settingsPreferences().getString(exiting
                ? "soulkeys_preview_exit_direction"
                : "soulkeys_preview_entry_direction", exiting ? "down" : "up");
        float remaining = exiting ? phase : 1.0f - phase;
        float directional = host.dp(14) * movementIntensity * remaining;
        float offsetX = frame.translateX * host.dp(1) * movementIntensity;
        float offsetY = frame.translateY * host.dp(1) * movementIntensity;
        if ("up".equals(direction)) offsetY += (exiting ? -1.0f : 1.0f) * directional;
        else if ("down".equals(direction)) offsetY += (exiting ? 1.0f : -1.0f) * directional;
        else if ("left".equals(direction)) offsetX += (exiting ? -1.0f : 1.0f) * directional;
        else if ("right".equals(direction)) offsetX += (exiting ? 1.0f : -1.0f) * directional;

        android.content.SharedPreferences prefs = host.settingsPreferences();
        String backgroundMode = prefs.getString("soulkeys_preview_background", "none");
        String backgroundColor = prefs.getString("soulkeys_preview_background_color", "surface");
        int surfaceColor = "accent".equals(backgroundColor) ? accent
                : ("key".equals(backgroundColor)
                        ? SoulKeysTheme.pressedBackground(theme) : SoulKeysTheme.background(theme));
        if ("custom".equals(backgroundColor)) {
            try {
                surfaceColor = Color.parseColor(prefs.getString(
                        "soulkeys_preview_background_custom_color", "#202C24"));
            } catch (IllegalArgumentException ignored) { }
        }
        int opacity = Math.max(20, Math.min(100,
                prefs.getInt("soulkeys_preview_opacity", 100)));
        if ("translucent".equals(backgroundMode)) opacity = Math.min(opacity, 65);
        int textColor = accent;
        String textMode = prefs.getString("soulkeys_preview_text_color", "accent");
        if ("key".equals(textMode)) {
            textColor = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        } else if ("custom".equals(textMode)) {
            try {
                textColor = Color.parseColor(prefs.getString(
                        "soulkeys_preview_custom_text_color", "#B8E49B"));
            } catch (IllegalArgumentException ignored) { }
        }

        int configuredPopupWidth = Math.max(0, Math.min(96,
                prefs.getInt("soulkeys_preview_width", 0)));
        float popupPadding = host.dp(Math.max(0, Math.min(16,
                prefs.getInt("soulkeys_preview_padding", 5))));
        float autoPopupWidth = Math.max(host.dp(44),
                Math.min(host.dp(96), host.dp(34) + popupPadding * 2.0f));
        float popupWidth = configuredPopupWidth > 0
                ? host.dp(configuredPopupWidth) : autoPopupWidth;
        float popupHeight = host.dp(Math.max(32, Math.min(72,
                prefs.getInt("soulkeys_preview_height", 44))));
        float centerX = width * 0.5f + offsetX;
        float centerY = host.dp(22) + popupHeight * 0.5f + offsetY;
        float scaleX = 1.0f + (frame.scaleX - 1.0f) * scaleIntensity;
        float scaleY = 1.0f + (frame.scaleY - 1.0f) * scaleIntensity;
        float radius = host.dp(Math.max(0, Math.min(24,
                prefs.getInt("soulkeys_preview_radius", 8))));
        String shape = prefs.getString("soulkeys_preview_shape", "rounded");
        if ("pill".equals(shape)) radius = popupHeight * 0.5f;
        else if ("square".equals(shape)) radius = 0.0f;
        else if ("keycap".equals(shape)) radius = host.dp(5);
        int shadow = Math.max(0, Math.min(12,
                prefs.getInt("soulkeys_preview_shadow", 0)));
        int border = Math.max(0, Math.min(3,
                prefs.getInt("soulkeys_preview_border_width", 0)));

        canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(frame.rotation * scaleIntensity);
        canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY));
        float left = -popupWidth * 0.5f;
        float top = -popupHeight * 0.5f;
        float right = popupWidth * 0.5f;
        float bottom = popupHeight * 0.5f;

        if (shadow > 0 && !"none".equals(backgroundMode)) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(60, 0, 0, 0));
            float depth = host.dp(shadow * 0.25f);
            canvas.drawRoundRect(left, top + depth, right, bottom + depth,
                    radius, radius, paint);
        }
        if (!"none".equals(backgroundMode)) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(surfaceColor);
            paint.setAlpha(Math.round(opacity * 2.55f * frame.alpha));
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
            if (border > 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(host.dp(border));
                paint.setColor(SoulKeysPreviewSettings.borderColor(
                        host.settingsPreferences(), theme));
                paint.setAlpha(Math.round(255.0f * frame.alpha));
                RectF outline = new RectF(left, top, right, bottom);
                float inset = host.dp(border) * 0.5f;
                outline.inset(inset, inset);
                canvas.drawRoundRect(outline, Math.max(0.0f, radius - inset),
                        Math.max(0.0f, radius - inset), paint);
            }
        }
        String font = prefs.getString("soulkeys_preview_font", "system");
        String family = "monospace".equals(font) ? "monospace"
                : ("serif".equals(font) ? "serif" : "sans-serif");
        String weight = prefs.getString("soulkeys_preview_weight", "medium");
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(android.graphics.Typeface.create(family,
                "regular".equals(weight) ? android.graphics.Typeface.NORMAL
                        : android.graphics.Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        float innerWidth = Math.max(host.dp(8), popupWidth - popupPadding * 2.0f);
        float innerHeight = Math.max(host.dp(8), popupHeight - popupPadding * 2.0f);
        float previewTextSize = host.sp(Math.max(20, Math.min(34,
                prefs.getInt("soulkeys_preview_size", 26))));
        previewTextSize = Math.min(previewTextSize, innerHeight * 0.72f);
        paint.setTextSize(previewTextSize);
        float previewTextWidth = paint.measureText("A");
        if (previewTextWidth > innerWidth * 0.82f) {
            paint.setTextSize(previewTextSize * innerWidth * 0.82f
                    / Math.max(1.0f, previewTextWidth));
        }
        paint.setColor(textColor);
        paint.setAlpha(Math.round(opacity * 2.55f * frame.alpha));
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = -(metrics.ascent + metrics.descent) * 0.5f;
        canvas.drawText("A", 0.0f, baseline, paint);
        paint.setAlpha(255);
        canvas.restore();

        float keyWidth = Math.min(host.dp(98), width * 0.28f);
        float keyHeight = height * 0.32f;
        float keyCenterY = height * 0.73f;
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
