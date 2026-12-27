package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** Renders key-press and popup interaction previews. */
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

        long downDuration = pressDownDuration(style);
        long holdDuration = 180L;
        long upDuration = pressUpDuration(style);
        long totalDuration = Math.max(1L, downDuration + holdDuration + upDuration);
        long elapsed = Math.round(progress * totalDuration);
        boolean releasing = elapsed >= downDuration + holdDuration;
        float press = 0.0f;

        if (elapsed < downDuration && downDuration > 0L) {
            float stage = clamp((float) elapsed / (float) downDuration);
            if ("spring".equals(style)) {
                float eased = accelerateDecelerate(stage);
                if (eased < 1.0f / 3.0f) {
                    press = eased * 3.0f;
                } else if (eased < 2.0f / 3.0f) {
                    press = 1.0f - 0.09f * (eased - 1.0f / 3.0f) * 3.0f;
                } else {
                    press = 0.91f + 0.09f * (eased - 2.0f / 3.0f) * 3.0f;
                }
            } else if ("pulse".equals(style)) {
                float eased = decelerate(stage, 1.9f);
                press = eased < 0.5f ? eased * 2.0f
                        : 1.0f - 0.42f * (eased - 0.5f) * 2.0f;
            } else if ("impact".equals(style)) {
                press = decelerate(stage, 2.8f);
            } else if ("bounce".equals(style)) {
                press = bounceOut(stage);
            } else {
                press = decelerate(stage, 1.9f);
            }
        } else if (elapsed < downDuration + holdDuration) {
            press = "pulse".equals(style) ? 0.58f : 1.0f;
        } else if (upDuration > 0L) {
            float stage = clamp((float) (elapsed - downDuration - holdDuration)
                    / (float) upDuration);
            if ("spring".equals(style)) {
                float eased = accelerateDecelerate(stage);
                if (eased < 0.5f) {
                    press = 0.08f * eased * 2.0f;
                } else {
                    press = 0.08f * (1.0f - (eased - 0.5f) * 2.0f);
                }
            } else if ("pulse".equals(style)) {
                press = 0.58f * (1.0f - decelerate(stage, 2.1f));
            } else {
                press = 1.0f - decelerate(stage, 2.1f);
            }
        }
        press = clamp(press);

        float centerX = width * 0.5f;
        float centerY = height * 0.62f;
        float keyWidth = Math.min(host.dp(104), width * 0.30f);
        float keyHeight = height * 0.37f;
        float scaleX = 1.0f;
        float scaleY = 1.0f;
        float rotation = 0.0f;
        float intensity = Math.max(50, Math.min(150,
                host.settingsPreferences().getInt("soulkeys_press_intensity", 100))) / 100.0f;
        float strength = ("off".equals(style) ? 0.0f
                : ("impact".equals(style) ? 0.075f
                : ("bounce".equals(style) ? 0.085f
                : ("glow".equals(style) ? 0.025f
                : ("pulse".equals(style) ? 0.06f
                : ("squish".equals(style) ? 0.09f
                : ("tilt".equals(style) ? 0.035f
                : ("soft".equals(style) ? 0.032f : 0.055f)))))))) * intensity;
        scaleX = 1.0f - press * strength;
        scaleY = scaleX;
        if ("squish".equals(style)) {
            scaleX = 1.0f + 0.025f * press * intensity;
            scaleY = 1.0f - 0.09f * press * intensity;
        } else if ("tilt".equals(style)) {
            scaleX = 1.0f - 0.02f * press * intensity;
            scaleY = scaleX;
            rotation = -1.35f * press * intensity;
        }
        keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                blend(key, pressed, press), host.dp(12), scaleX, scaleY, rotation);

        if ("glow".equals(style) || "pulse".equals(style)
                || "impact".equals(style)) {
            int rings = "glow".equals(style) ? 3 : 1;
            for (int i = 0; i < rings; i++) {
                float spread = "glow".equals(style)
                        ? (0.8f + i * 1.7f) * intensity
                        : ("pulse".equals(style)
                                ? (1.0f - press) * 2.5f * intensity : 0.0f);
                float outset = host.dp(1.0f + spread);
                float alphaFactor = "glow".equals(style)
                        ? (76.0f - i * 18.0f) / 255.0f
                        : ("impact".equals(style) ? 82.0f / 255.0f
                                : 132.0f / 255.0f);
                float stroke = "glow".equals(style) ? 1.5f - i * 0.3f
                        : ("impact".equals(style) ? 1.1f : 1.35f);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(host.dp(stroke));
                paint.setColor(accent);
                paint.setAlpha(Math.max(0, Math.min(255,
                        Math.round(255.0f * press * alphaFactor))));
                canvas.drawRoundRect(centerX - keyWidth * 0.5f - outset,
                        centerY - keyHeight * 0.5f - outset,
                        centerX + keyWidth * 0.5f + outset,
                        centerY + keyHeight * 0.5f + outset,
                        host.dp(14) + outset, host.dp(14) + outset, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
        label(canvas, "S", centerX, centerY + host.dp(7), host.dp(27), foreground,
                1.0f, 1.0f, 1.0f);
        caption(canvas, "KEY DOWN  /  KEY UP", host.dp(8), host.dp(14), accent);
        caption(canvas, style.toUpperCase(), host.dp(8), height - host.dp(7), deck);
    }

    void drawPopupFrame(Canvas canvas, String theme, float width, float height) {
        int deck = SoulKeysTheme.keyboardBackground(theme);
        int key = SoulKeysTheme.background(theme);
        int accent = SoulKeysTheme.accent(theme);
        int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        String exitStyle = host.settingsPreferences().getString("soulkeys_preview_exit_animation", "fade");
        long entryDuration = Math.max(60L, Math.min(400L,
                host.settingsPreferences().getInt("soulkeys_preview_entry_duration",
                        (int) popupEntryDuration(style))));
        long holdDuration = 180L;
        long exitDuration = Math.max(60L, Math.min(400L,
                host.settingsPreferences().getInt("soulkeys_preview_exit_duration",
                        (int) popupExitDuration(exitStyle))));
        long totalDuration = Math.max(1L, entryDuration + holdDuration + exitDuration);
        long elapsed = Math.round(progress * totalDuration);
        boolean exiting = elapsed >= entryDuration + holdDuration;
        float p = entryDuration == 0L ? 1.0f
                : clamp(Math.min(elapsed, entryDuration) / (float) entryDuration);
        float exitProgress = exiting && exitDuration > 0L
                ? clamp((float) (elapsed - entryDuration - holdDuration)
                        / (float) exitDuration)
                : (exiting ? 1.0f : 0.0f);
        float exitEased = accelerateDecelerate(exitProgress);
        String activeStyle = exiting ? exitStyle : style;
        float scale = 1.0f;
        float alpha = 1.0f;
        float offsetX = 0.0f;
        float offsetY = 0.0f;

        if ("bounce".equals(activeStyle)) {
            if (exiting) {
                scale = 1.0f - 0.22f * exitEased;
                alpha = 1.0f - exitEased;
            } else {
                float eased = bounceOut(p);
                scale = 0.70f + 0.30f * eased;
                alpha = 0.84f + 0.16f * eased;
                offsetY = host.dp(7) * (1.0f - eased);
            }
        } else if ("elastic".equals(activeStyle)) {
            if (exiting) {
                scale = 1.0f - 0.22f * exitEased;
                alpha = 1.0f - exitEased;
            } else {
                float eased = overshootOut(p, 1.65f);
                scale = 0.58f + 0.42f * eased;
                alpha = 0.78f + 0.22f * eased;
                offsetY = host.dp(5) * (1.0f - eased);
            }
        } else if ("soft".equals(activeStyle)) {
            if (exiting) {
                scale = 1.0f - 0.04f * exitEased;
                alpha = 1.0f - exitEased;
            } else {
                float eased = decelerate(p, 1.8f);
                scale = 0.96f + 0.04f * eased;
                alpha = 0.90f + 0.10f * eased;
                offsetY = host.dp(2) * (1.0f - eased);
            }
        } else if ("fade".equals(activeStyle)) {
            alpha = exiting ? 1.0f - exitEased : decelerate(p, 1.8f);
        } else if ("slide".equals(activeStyle)) {
            if (exiting) {
                alpha = 1.0f - exitEased;
                offsetY = host.dp(12) * exitEased;
            } else {
                alpha = 1.0f;
                offsetY = host.dp(14) * (1.0f - decelerate(p, 1.8f));
            }
        } else if ("off".equals(activeStyle) && exiting) {
            alpha = 0.0f;
        }

        float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                host.settingsPreferences().getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
        float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                host.settingsPreferences().getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
        String direction = host.settingsPreferences().getString(exiting
                ? "soulkeys_preview_exit_direction"
                : "soulkeys_preview_entry_direction", exiting ? "down" : "up");
        float directionalDistance = host.dp(14) * movementIntensity;
        float directionalProgress = exiting ? exitProgress : (1.0f - p);
        if ("up".equals(direction)) offsetY += (exiting ? -1.0f : 1.0f)
                * directionalDistance * directionalProgress;
        else if ("down".equals(direction)) offsetY += (exiting ? 1.0f : -1.0f)
                * directionalDistance * directionalProgress;
        else if ("left".equals(direction)) offsetX += (exiting ? -1.0f : 1.0f)
                * directionalDistance * directionalProgress;
        else if ("right".equals(direction)) offsetX += (exiting ? 1.0f : -1.0f)
                * directionalDistance * directionalProgress;
        scale = 1.0f + (scale - 1.0f) * scaleIntensity;

        float centerX = width * 0.5f;
        float popupWidth = Math.min(host.dp(66), width * 0.25f);
        float popupHeight = host.dp(48);
        float top = host.dp(22) + offsetY;
        canvas.save();
        canvas.translate(centerX + offsetX, top + popupHeight * 0.5f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
        canvas.drawRoundRect(-popupWidth * 0.5f, -popupHeight * 0.5f,
                popupWidth * 0.5f, popupHeight * 0.5f,
                host.dp(11), host.dp(11), paint);
        paint.setAlpha(255);
        label(canvas, "A", 0.0f, host.dp(8), host.dp(27), deck, alpha, 1.0f, 1.0f);
        canvas.restore();

        float keyWidth = Math.min(host.dp(98), width * 0.28f);
        float keyHeight = height * 0.32f;
        float centerY = height * 0.73f;
        keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                key, host.dp(11), 1.0f, 1.0f, 0.0f);
        label(canvas, "a", centerX, centerY + host.dp(6), host.dp(21),
                foreground, 1.0f, 1.0f, 1.0f);
        caption(canvas, exiting ? "CHARACTER PREVIEW  /  EXIT"
                : "CHARACTER PREVIEW  /  ENTRY", host.dp(8), host.dp(14), accent);
        caption(canvas, activeStyle.toUpperCase(), host.dp(8), height - host.dp(7), deck);
    }
}
