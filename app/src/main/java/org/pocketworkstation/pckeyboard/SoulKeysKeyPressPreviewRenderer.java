package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** Interactive Settings preview using the same resolved key style and press evaluator as the IME. */
final class SoulKeysKeyPressPreviewRenderer {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysKeyboardPreviewModel keyboardModel;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint effect = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final RectF outlineBounds = new RectF();
    private final RectF pulseBounds = new RectF();

    SoulKeysKeyPressPreviewRenderer(SoulKeysSettingsActivity host) {
        this.host = host;
        this.keyboardModel = new SoulKeysKeyboardPreviewModel(host);
        border.setStyle(Paint.Style.STROKE);
        effect.setStyle(Paint.Style.STROKE);
    }

    void draw(Canvas canvas, String theme, float width, float height,
            float progress, SoulKeysKeyStyleOverrides.Style keyStyle,
            String keyClass, String keyLabel) {
        if (keyStyle == null) return;
        android.content.SharedPreferences prefs = host.settingsPreferences();
        String animation = keyStyle.pressAnimation;
        long down = SoulKeysInteractionMotion.pressDurationMillis(animation, true);
        long hold = 180L;
        long up = SoulKeysInteractionMotion.pressDurationMillis(animation, false);
        long total = Math.max(1L, down + hold + up);
        long elapsed = Math.round(clamp(progress) * total);
        float press;
        if (elapsed < down) {
            press = down == 0L ? 1.0f : elapsed / (float) down;
        } else if (elapsed < down + hold) {
            press = 1.0f;
        } else {
            float release = up == 0L ? 1.0f
                    : (elapsed - down - hold) / (float) up;
            press = 1.0f - clamp(release);
        }

        boolean enabled = SoulKeysInteractionMotion.isAnimationEnabled(animation,
                SoulKeysPreferences.getBoolean(prefs, "soulkeys_reduce_motion", false));
        SoulKeysInteractionMotion.Frame frame = enabled
                ? SoulKeysInteractionMotion.evaluatePress(animation, press,
                        SoulKeysInteractionMotion.reusableFrame()) : null;
        if (!enabled) press = progress < 0.82f ? 1.0f : 0.0f;
        float intensity = clamp(keyStyle.pressIntensity / 100.0f, 0.0f, 2.0f);
        float centerX = width * 0.5f;
        float centerY = height * 0.49f;
        String previewClass = keyClass == null ? keyStyle.keyClass : keyClass;
        Keyboard.Key physicalKey = keyboardModel.representativeKey(previewClass, keyLabel);
        float fallbackKeyWidth = host.dp("space".equals(previewClass) ? 156.0f
                : ("modifier".equals(previewClass) || "action".equals(previewClass)
                        || "utility".equals(previewClass) ? 56.0f : 46.0f));
        float fallbackKeyHeight = host.dp(46);
        float physicalKeyWidth = physicalKey == null ? fallbackKeyWidth : physicalKey.width;
        float physicalKeyHeight = physicalKey == null ? fallbackKeyHeight : physicalKey.height;
        float availableWidth = Math.max(1.0f, width - host.dp(20));
        float availableHeight = Math.max(1.0f, height - host.dp(34));
        float fitScale = SoulKeysKeycapGeometry.fitScale(
                physicalKeyWidth, physicalKeyHeight, availableWidth, availableHeight);
        if (fitScale <= 0.0f) fitScale = 1.0f;
        float keyWidth = physicalKeyWidth * fitScale;
        float keyHeight = physicalKeyHeight * fitScale;
        float scaleX = frame == null ? 1.0f : 1.0f + (frame.scaleX - 1.0f) * intensity;
        float scaleY = frame == null ? 1.0f : 1.0f + (frame.scaleY - 1.0f) * intensity;
        float translateX = frame == null ? 0.0f : frame.translateX * host.dp(1) * intensity;
        float translateY = frame == null ? 0.0f : frame.translateY * host.dp(1) * intensity;
        float rotation = frame == null ? 0.0f : frame.rotation * intensity;

        int baseColor = SoulKeysTheme.background(theme);
        if ("accent".equals(keyStyle.fillMode)) baseColor = SoulKeysTheme.accent(theme);
        else if ("function".equals(keyStyle.fillMode)) {
            baseColor = SoulKeysTheme.functionBackground(theme);
        } else if ("custom".equals(keyStyle.fillMode)) baseColor = keyStyle.fillColor;
        boolean functionKey = SoulKeysKeyIdentity.isFunctionClass(keyClass);
        if (functionKey && !"function".equals(keyStyle.fillMode)) {
            int functionTint = SoulKeysKeyboardSettings.integer(prefs, "soulkeys_function_key_tint");
            baseColor = blend(baseColor, SoulKeysTheme.functionBackground(theme),
                    functionTint / 100.0f);
        }
        int pressedColor = SoulKeysTheme.pressedBackground(theme);
        int surface = blend(baseColor, pressedColor, press);
        if (frame != null && frame.colorMix > 0.001f) {
            surface = blend(surface, keyStyle.pressColor, frame.colorMix * intensity);
        }

        float density = host.getResources().getDisplayMetrics().density;

        canvas.save();
        canvas.translate(centerX + translateX, centerY + translateY);
        canvas.rotate(rotation);
        canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY));
        float left = -keyWidth * 0.5f;
        canvas.clipRect(left, -keyHeight * 0.5f,
                keyWidth * 0.5f, keyHeight * 0.5f);
        float top = -keyHeight * 0.5f;
        float right = keyWidth * 0.5f;
        float bottom = keyHeight * 0.5f;
        float globalGap = host.dp(Math.max(0, Math.min(6,
                SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_gap"))) * 0.5f);
        bounds.set(left + globalGap, top + globalGap,
                right - globalGap, bottom - globalGap);
        float horizontalPadding = SoulKeysKeycapGeometry.contentInset(
                bounds.width(), keyStyle.paddingX, density);
        float verticalPadding = SoulKeysKeycapGeometry.contentInset(
                bounds.height(), keyStyle.paddingY, density);
        bounds.inset(horizontalPadding, verticalPadding);
        float radius = SoulKeysKeycapGeometry.radius(bounds.width(), bounds.height(),
                keyStyle.radius, keyStyle.shape, density);

        if (keyStyle.shadow > 0) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb(70, 0, 0, 0));
            float depth = host.dp(keyStyle.shadow * 0.35f);
            canvas.drawRoundRect(bounds.left, bounds.top + depth,
                    bounds.right, bounds.bottom + depth, radius, radius, fill);
        }
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(SoulKeysTheme.withOpacity(surface, keyStyle.fillOpacity));
        fill.setAlpha(255);
        canvas.drawRoundRect(bounds, radius, radius, fill);

        if (keyStyle.borderWidth > 0) {
            border.setColor(keyStyle.borderColor);
            border.setStrokeWidth(host.dp(keyStyle.borderWidth));
            outlineBounds.set(bounds);
            float inset = host.dp(keyStyle.borderWidth) * 0.5f;
            outlineBounds.inset(inset, inset);
            canvas.drawRoundRect(outlineBounds, Math.max(0.0f, radius - inset),
                    Math.max(0.0f, radius - inset), border);
        }

        if (frame != null && (frame.glow > 0.001f || frame.ripple > 0.001f)) {
            int passes = frame.glow > 0.62f ? 3 : 1;
            effect.setColor(keyStyle.pressColor);
            for (int i = 0; i < passes; i++) {
                pulseBounds.set(bounds);
                float spread = (frame.glow * 2.4f + frame.ripple * 3.2f
                        + i * 1.25f) * intensity * density;
                pulseBounds.inset(-density - spread, -density - spread);
                int effectOpacity = Math.max(0, Math.min(75, Math.round(150.0f
                        * Math.max(frame.glow, frame.ripple * 0.65f)
                        * intensity * (1.0f - i * 0.22f)) * 100 / 255));
                effect.setColor(SoulKeysTheme.withOpacity(
                        keyStyle.pressColor, effectOpacity));
                effect.setAlpha(255);
                effect.setStrokeWidth(density * Math.max(0.5f, 1.5f - i * 0.28f));
                canvas.drawRoundRect(pulseBounds, radius + density + spread,
                        radius + density + spread, effect);
            }
        }

        String labelText = previewLabel(keyClass, keyLabel);
        String family = "monospace".equals(keyStyle.font) ? "monospace"
                : ("serif".equals(keyStyle.font) ? "serif"
                        : ("sans".equals(keyStyle.font) ? "sans-serif" : "sans-serif-medium"));
        int weight = "bold".equals(keyStyle.labelWeight) ? Typeface.BOLD
                : ("regular".equals(keyStyle.labelWeight) ? Typeface.NORMAL : Typeface.BOLD);
        label.setTypeface(Typeface.create(family, weight));
        float requestedTextSize = host.sp(18) * keyStyle.labelScale / 100.0f;
        label.setTextSize(requestedTextSize);
        Paint.FontMetrics labelMetrics = label.getFontMetrics();
        float fit = SoulKeysKeycapGeometry.textScale(bounds.width(), bounds.height(),
                label.measureText(labelText), labelMetrics.descent - labelMetrics.ascent);
        label.setTextSize(Math.max(1.0f, requestedTextSize * fit));
        label.setColor(SoulKeysTheme.withOpacity(keyStyle.labelColor,
                SoulKeysKeyboardSettings.bool(prefs, "soulkeys_key_labels_visible")
                        ? keyStyle.labelOpacity : 0));
        label.setAlpha(255);
        Paint.FontMetrics fittedMetrics = label.getFontMetrics();
        float labelBaseline = -(fittedMetrics.ascent + fittedMetrics.descent) * 0.5f
                + host.dp(SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_label_offset_y"));
        if ("left".equals(keyStyle.alignment)) {
            label.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(labelText, bounds.left + host.dp(3), labelBaseline, label);
        } else if ("right".equals(keyStyle.alignment)) {
            label.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(labelText, bounds.right - host.dp(3), labelBaseline, label);
        } else {
            label.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(labelText, 0.0f, labelBaseline, label);
        }
        canvas.restore();

        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        label.setTextSize(host.sp(10));
        label.setAlpha(210);
        label.setColor(SoulKeysTheme.accent(theme));
        String title = (keyClass == null ? "KEY" : keyClass.toUpperCase(java.util.Locale.ROOT))
                + "  /  " + animation.toUpperCase(java.util.Locale.ROOT);
        canvas.drawText(title, width * 0.5f, height - host.dp(8), label);
    }

    private static String previewLabel(String keyClass, String keyLabel) {
        if (keyLabel != null && !keyLabel.trim().isEmpty()) {
            String value = keyLabel.trim();
            if (value.startsWith("code:")) {
                try {
                    int code = Integer.parseInt(value.substring(5).trim());
                    if (code == 10 || code == 13) return "↵";
                    if (code == 32) return "Space";
                    if (code == -1) return "⇧";
                    if (code > 0 && Character.isValidCodePoint(code)
                            && !Character.isISOControl(code)) {
                        return new String(Character.toChars(code));
                    }
                } catch (NumberFormatException ignored) { }
                return "KEY";
            }
            return value.length() > 8 ? value.substring(0, 8) : value;
        }
        if ("space".equals(keyClass)) return "Space";
        if ("action".equals(keyClass)) return "↵";
        if ("modifier".equals(keyClass)) return "Ctrl";
        if ("utility".equals(keyClass)) return "Tab";
        if ("symbol".equals(keyClass)) return "#";
        return "Q";
    }

    private static float clamp(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0.0f;
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }

    private static int blend(int from, int to, float amount) {
        float p = clamp(amount, 0.0f, 1.0f);
        int alpha = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * p);
        int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p);
        int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p);
        int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p);
        return Color.argb(alpha, red, green, blue);
    }
}
