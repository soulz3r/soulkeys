package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.content.res.Configuration;

/**
 * Renders a preview from the same parsed keyboard XML model used by the IME.
 * The view intentionally does not maintain a second hard-coded QWERTY layout.
 */
final class SoulKeysThemePreviewView extends View {
    private final SoulKeysSettingsActivity host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Keyboard keyboard;
    private int keyboardResource;
    private int displayWidthPixels;
    private int keyboardHeightPercent;

    SoulKeysThemePreviewView(SoulKeysSettingsActivity host) {
        super(host);
        this.host = host;
        setWillNotDraw(false);
    }

    private int selectedKeyboardResource() {
        return SoulKeysPreferences.getKeyboardLayout(host.settingsPreferences())
                == SoulKeysModes.KeyboardLayout.STANDARD
                ? R.xml.soulkeys_standard_seventh : R.xml.kbd_compact_seventh;
    }

    private int selectedKeyboardHeightPercent() {
        String key = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE
                ? "settings_height_landscape" : "settings_height_portrait";
        String raw = host.settingsPreferences().getString(key, "30");
        try {
            return Math.max(20, Math.min(45,
                    Integer.parseInt(raw.replace("%", "").trim())));
        } catch (RuntimeException ignored) {
            return 30;
        }
    }

    private void ensureKeyboard() {
        int resource = selectedKeyboardResource();
        int displayWidth = getResources().getDisplayMetrics().widthPixels;
        int heightPercent = selectedKeyboardHeightPercent();
        if (keyboard == null || keyboardResource != resource
                || displayWidthPixels != displayWidth
                || keyboardHeightPercent != heightPercent) {
            keyboard = new LatinKeyboard(host, resource, 0, heightPercent);
            keyboardResource = resource;
            displayWidthPixels = displayWidth;
            keyboardHeightPercent = heightPercent;
        }
    }

    private int previewInt(String key, int fallback) {
        return host.previewIntegerSetting(key, fallback);
    }

    private int parseColor(String key, int fallback) {
        try {
            return Color.parseColor(host.settingsPreferences().getString(key, ""));
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private int blend(int from, int to, float amount) {
        float p = Math.max(0.0f, Math.min(1.0f, amount));
        return Color.rgb(
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p));
    }

    private boolean isFunctionKey(Keyboard.Key key) {
        if (key.modifier || key.sticky || key.repeatable) return true;
        if (key.codes == null || key.codes.length == 0) return false;
        return key.codes[0] < 0;
    }

    private float radiusFor(String shape, float width, float height, float configured) {
        if ("square".equals(shape)) return 0.0f;
        if ("pill".equals(shape)) return Math.min(width, height) * 0.5f;
        return configured;
    }

    private Typeface keyTypeface(String font, String weight) {
        String family = "monospace".equals(font) ? "monospace"
                : ("serif".equals(font) ? "serif"
                        : ("sans".equals(font) ? "sans-serif" : "sans-serif"));
        int style = "bold".equals(weight) ? Typeface.BOLD : Typeface.NORMAL;
        if ("medium".equals(weight) && "system".equals(font)) {
            return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        return Typeface.create(family, style);
    }

    private int keySurface(String theme, Keyboard.Key key, boolean function,
            int base, int functionColor, int customFill, String fillMode, int functionTint) {
        if ("accent".equals(fillMode)) return SoulKeysTheme.accent(theme);
        if ("function".equals(fillMode)) return functionColor;
        if ("custom".equals(fillMode)) return customFill;
        return function ? blend(base, functionColor, functionTint / 100.0f) : base;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        ensureKeyboard();

        String theme = host.currentTheme();
        float width = getWidth();
        float height = getHeight();
        canvas.drawColor(SoulKeysTheme.keyboardBackground(theme));

        if (keyboard == null || keyboard.getKeys() == null || keyboard.getKeys().isEmpty()) {
            return;
        }

        float modelWidth = Math.max(1.0f, keyboard.getMinWidth());
        float modelHeight = Math.max(1.0f, keyboard.getHeight());
        float previewInset = host.dp(3);
        float availableWidth = Math.max(1.0f, width - previewInset * 2.0f);
        float availableHeight = Math.max(1.0f, height - previewInset * 2.0f);
        float scale = Math.min(availableWidth / modelWidth,
                availableHeight / modelHeight);
        float renderedWidth = modelWidth * scale;
        float renderedHeight = modelHeight * scale;
        float originX = (width - renderedWidth) * 0.5f;
        float originY = (height - renderedHeight) * 0.5f;

        SoulKeysKeyStyleOverrides.Snapshot styleSnapshot =
                SoulKeysKeyStyleOverrides.snapshot(host.settingsPreferences());
        int base = SoulKeysTheme.background(theme);
        int functionColor = SoulKeysTheme.functionBackground(theme);
        int pressed = SoulKeysTheme.pressedBackground(theme);
        int accent = SoulKeysTheme.accent(theme);
        String fillMode = host.settingsPreferences().getString("soulkeys_key_fill", "theme");
        int customFill = parseColor("soulkeys_key_fill_custom_color", base);
        int functionTint = Math.max(0, Math.min(100,
                previewInt("soulkeys_function_key_tint", 100)));
        int borderWidth = Math.max(0, Math.min(3,
                previewInt("soulkeys_key_border_width", 0)));
        int radius = Math.max(0, Math.min(24,
                previewInt("soulkeys_key_radius", 10)));
        int gap = Math.max(0, Math.min(8,
                previewInt("soulkeys_key_gap", 2)));
        int shadow = Math.max(0, Math.min(12,
                previewInt("soulkeys_key_shadow", 0)));
        int labelScale = Math.max(60, Math.min(150,
                previewInt("soulkeys_key_label_scale", 100)));
        String shape = host.settingsPreferences().getString("soulkeys_key_shape", "rounded");
        String font = host.settingsPreferences().getString("soulkeys_key_font", "system");
        String weight = host.settingsPreferences().getString("soulkeys_key_label_weight", "medium");
        String labelColorMode = host.settingsPreferences().getString("soulkeys_key_label_color", "theme");
        String alignment = host.settingsPreferences().getString("soulkeys_key_label_alignment", "center");
        int labelColor = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        if ("accent".equals(labelColorMode)) labelColor = accent;
        else if ("muted".equals(labelColorMode)) {
            labelColor = SoulKeysTheme.hint(theme, SoulKeysSettingsActivity.FALLBACK_MUTED);
        } else if ("custom".equals(labelColorMode)) {
            labelColor = parseColor("soulkeys_key_label_custom_color", labelColor);
        }
        int labelOpacity = Math.max(0, Math.min(100,
                previewInt("soulkeys_key_label_opacity", 100)));
        int labelOffsetY = Math.max(-16, Math.min(16,
                previewInt("soulkeys_key_label_offset_y", 0)));
        boolean primaryLabelsVisible = host.settingsPreferences().getBoolean(
                "soulkeys_key_labels_visible", true);
        boolean secondaryHintsVisible = host.settingsPreferences().getBoolean(
                "soulkeys_hint_visible", true);
        int hintOpacity = Math.max(10, Math.min(100,
                previewInt("soulkeys_hint_opacity", 75)));
        float configuredRadius = host.dp(radius);
        float keyInset = host.dp(gap * 0.5f);
        float border = host.dp(borderWidth);
        float modelDensity = getResources().getDisplayMetrics().density;
        float textSize = Math.max(host.dp(5.5f), host.dp(18.0f) * Math.min(scale, 1.0f)
                / Math.max(0.5f, modelDensity));
        RectF bounds = new RectF();

        canvas.save();
        canvas.translate(originX, originY);
        canvas.scale(scale, scale);

        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.width <= 0 || key.height <= 0) continue;
            float left = key.x + keyInset;
            float top = key.y + keyInset;
            float right = key.x + key.width - keyInset;
            float bottom = key.y + key.height - keyInset;
            if (right <= left || bottom <= top) continue;
            bounds.set(left, top, right, bottom);

            SoulKeysKeyStyleOverrides.Style keyStyle = styleSnapshot.resolve(key);
            boolean function = isFunctionKey(key);
            int surface = base;
            if ("accent".equals(keyStyle.fillMode)) surface = accent;
            else if ("function".equals(keyStyle.fillMode)) surface = functionColor;
            else if ("custom".equals(keyStyle.fillMode)) surface = keyStyle.fillColor;
            else if (function) surface = blend(base, functionColor, functionTint);
            if (key.isCursor) surface = pressed;
            float horizontalPadding = host.dp(keyStyle.paddingX);
            float verticalPadding = host.dp(keyStyle.paddingY);
            bounds.inset(horizontalPadding, verticalPadding);
            if (bounds.width() <= 1.0f || bounds.height() <= 1.0f) continue;
            float keyRadius = radiusFor(keyStyle.shape, bounds.width(), bounds.height(),
                    host.dp(keyStyle.radius));

            if (keyStyle.shadow > 0) {
                RectF shadowBounds = new RectF(bounds);
                float shadowOffset = host.dp(keyStyle.shadow * 0.35f) / Math.max(0.5f, scale);
                shadowBounds.offset(0.0f, shadowOffset);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(68, 0, 0, 0));
                canvas.drawRoundRect(shadowBounds, keyRadius, keyRadius, paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(surface);
            paint.setAlpha(Math.round(keyStyle.fillOpacity * 2.55f));
            canvas.drawRoundRect(bounds, keyRadius, keyRadius, paint);
            paint.setAlpha(255);
            if (keyStyle.borderWidth > 0) {
                RectF outline = new RectF(bounds);
                float outlineWidth = host.dp(keyStyle.borderWidth);
                float inset = outlineWidth * 0.5f;
                outline.inset(inset, inset);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(outlineWidth);
                paint.setColor(keyStyle.borderColor);
                canvas.drawRoundRect(outline, Math.max(0.0f, keyRadius - inset),
                        Math.max(0.0f, keyRadius - inset), paint);
            }

            CharSequence labelValue = key.label;
            if (labelValue == null && key.text != null) labelValue = key.text;
            if (primaryLabelsVisible && labelValue != null && labelValue.length() > 0) {
                String label = labelValue.toString();
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(keyTypeface(keyStyle.font, keyStyle.labelWeight));
                paint.setTextAlign("left".equals(keyStyle.alignment) ? Paint.Align.LEFT
                        : ("right".equals(keyStyle.alignment) ? Paint.Align.RIGHT : Paint.Align.CENTER));
                float labelSize = textSize * keyStyle.labelScale / 100.0f
                        * (label.length() > 3 ? 0.76f : 1.0f);
                paint.setTextSize(labelSize);
                paint.setColor(key.isCursor
                        ? SoulKeysTheme.cursor(theme, keyStyle.labelColor) : keyStyle.labelColor);
                paint.setAlpha(Math.round(keyStyle.labelOpacity * 2.55f));
                Paint.FontMetrics metrics = paint.getFontMetrics();
                float baseline = key.y + key.height * 0.5f
                        - (metrics.ascent + metrics.descent) * 0.5f
                        + host.dp(labelOffsetY) / Math.max(0.5f, scale);
                float labelX = "left".equals(keyStyle.alignment)
                        ? left + host.dp(3 + keyStyle.paddingX) / Math.max(0.5f, scale)
                        : ("right".equals(keyStyle.alignment)
                                ? right - host.dp(3 + keyStyle.paddingX) / Math.max(0.5f, scale)
                                : key.x + key.width * 0.5f);
                canvas.save();
                canvas.clipRect(bounds);
                canvas.drawText(label, labelX, baseline, paint);
                canvas.restore();
                paint.setAlpha(255);
            }

            CharSequence hintValue = key.shiftLabel;
            if (secondaryHintsVisible && hintValue != null && hintValue.length() > 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                paint.setTextAlign(Paint.Align.RIGHT);
                paint.setTextSize(Math.max(host.dp(4), textSize * 0.46f));
                paint.setColor(SoulKeysTheme.hint(theme, host.mutedColor()));
                paint.setAlpha(Math.round(hintOpacity * 2.55f));
                canvas.drawText(hintValue.toString(),
                        right - host.dp(2) / Math.max(0.5f, scale),
                        top + host.dp(7) / Math.max(0.5f, scale), paint);
                paint.setAlpha(255);
            }
        }

        canvas.restore();
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }
}
