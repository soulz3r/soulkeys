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
    private float keyLabelBaseSizePx = 18.0f;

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
            java.util.List<Keyboard.Key> keys = keyboard.getKeys();
            int validKeys = 0;
            int[] widths = new int[keys == null ? 0 : keys.size()];
            int[] heights = new int[widths.length];
            if (keys != null) {
                for (Keyboard.Key key : keys) {
                    if (key == null || key.width <= 0 || key.height <= 0) continue;
                    widths[validKeys] = key.width;
                    heights[validKeys] = key.height;
                    validKeys++;
                }
            }
            if (validKeys > 0) {
                java.util.Arrays.sort(widths, 0, validKeys);
                java.util.Arrays.sort(heights, 0, validKeys);
                keyLabelBaseSizePx = Math.max(1.0f,
                        Math.min(widths[validKeys / 2], heights[validKeys / 2]) * 0.6f);
            } else {
                keyLabelBaseSizePx = host.dp(18.0f);
            }
        }
    }

    private int previewInt(String key, int fallback) {
        return host.previewIntegerSetting(key, fallback);
    }

    private int blend(int from, int to, float amount) {
        float p = Math.max(0.0f, Math.min(1.0f, amount));
        return Color.argb(
                Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * p),
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p));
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
        int functionTint = Math.max(0, Math.min(100,
                previewInt("soulkeys_function_key_tint", 100)));
        int gap = Math.max(0, Math.min(6,
                previewInt("soulkeys_key_gap", 2)));
        int labelOffsetY = Math.max(-10, Math.min(10,
                previewInt("soulkeys_key_label_offset_y", 0)));
        boolean primaryLabelsVisible = SoulKeysKeyboardSettings.bool(
                host.settingsPreferences(), "soulkeys_key_labels_visible");
        boolean secondaryHintsVisible = SoulKeysKeyboardSettings.bool(
                host.settingsPreferences(), "soulkeys_hint_visible");
        int hintOpacity = Math.max(10, Math.min(100,
                previewInt("soulkeys_hint_opacity", 75)));
        float hintScale = Math.max(0.60f, Math.min(1.40f,
                previewInt("soulkeys_hint_scale", 100) / 100.0f));
        int hintOffsetX = Math.max(-12, Math.min(12,
                previewInt("soulkeys_hint_offset_x", 0)));
        int hintOffsetY = Math.max(-12, Math.min(12,
                previewInt("soulkeys_hint_offset_y", 0)));
        String hintFont = SoulKeysKeyboardSettings.string(
                host.settingsPreferences(), "soulkeys_hint_font");
        String hintWeight = SoulKeysKeyboardSettings.string(
                host.settingsPreferences(), "soulkeys_hint_weight");
        String hintColorMode = SoulKeysKeyboardSettings.string(
                host.settingsPreferences(), "soulkeys_hint_color");
        String hintAlignment = SoulKeysKeyboardSettings.string(
                host.settingsPreferences(), "soulkeys_hint_alignment");
        int hintColor = SoulKeysTheme.hint(theme, host.mutedColor());
        if ("accent".equals(hintColorMode)) hintColor = SoulKeysTheme.accent(theme);
        else if ("custom".equals(hintColorMode)) {
            try {
                hintColor = Color.parseColor(SoulKeysKeyboardSettings.string(
                        host.settingsPreferences(), "soulkeys_hint_custom_color"));
            } catch (RuntimeException ignored) { }
        }
        int hintMode = 1;
        try {
            hintMode = Math.max(0, Math.min(2, Integer.parseInt(
                    host.settingsPreferences().getString("pref_hint_mode", "1"))));
        } catch (RuntimeException ignored) { }
        float keyInset = host.dp(gap * 0.5f);
        float textSize = keyLabelBaseSizePx;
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
            boolean function = SoulKeysKeyIdentity.isFunctionClass(keyStyle.keyClass);
            int surface = base;
            if ("accent".equals(keyStyle.fillMode)) surface = accent;
            else if ("function".equals(keyStyle.fillMode)) surface = functionColor;
            else if ("custom".equals(keyStyle.fillMode)) surface = keyStyle.fillColor;
            if (function && !"function".equals(keyStyle.fillMode)) {
                surface = blend(surface, functionColor, functionTint);
            }
            float horizontalPadding = SoulKeysKeycapGeometry.contentInset(
                    bounds.width(), keyStyle.paddingX, getResources().getDisplayMetrics().density);
            float verticalPadding = SoulKeysKeycapGeometry.contentInset(
                    bounds.height(), keyStyle.paddingY, getResources().getDisplayMetrics().density);
            bounds.inset(horizontalPadding, verticalPadding);
            if (bounds.width() <= 1.0f || bounds.height() <= 1.0f) continue;
            float keyRadius = SoulKeysKeycapGeometry.radius(bounds.width(), bounds.height(),
                    keyStyle.radius, keyStyle.shape, getResources().getDisplayMetrics().density);

            if (keyStyle.shadow > 0) {
                canvas.save();
                canvas.clipRect(key.x, key.y, key.x + key.width, key.y + key.height);
                RectF shadowBounds = new RectF(bounds);
                float shadowOffset = host.dp(keyStyle.shadow * 0.35f) / Math.max(0.5f, scale);
                shadowBounds.offset(0.0f, shadowOffset);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(68, 0, 0, 0));
                canvas.drawRoundRect(shadowBounds, keyRadius, keyRadius, paint);
                canvas.restore();
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SoulKeysTheme.withOpacity(surface, keyStyle.fillOpacity));
            paint.setAlpha(255);
            canvas.drawRoundRect(bounds, keyRadius, keyRadius, paint);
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

            CharSequence labelValue = key.label != null ? key.label : key.text;
            if (primaryLabelsVisible && key.icon == null
                    && labelValue != null && labelValue.length() > 0) {
                String text = labelValue.toString();
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(keyTypeface(keyStyle.font, keyStyle.labelWeight));
                boolean compactLegend = text.length() > 1
                        && (key.codes == null || key.codes.length < 2);
                float labelSize = textSize * (compactLegend ? 0.75f : 1.0f)
                        * keyStyle.labelScale / 100.0f;
                paint.setTextSize(labelSize);
                Paint.FontMetrics metrics = paint.getFontMetrics();
                float fit = SoulKeysKeycapGeometry.textScale(bounds.width(), bounds.height(),
                        paint.measureText(text), metrics.descent - metrics.ascent);
                paint.setTextSize(Math.max(1.0f, labelSize * fit));
                paint.setTextAlign("left".equals(keyStyle.alignment) ? Paint.Align.LEFT
                        : ("right".equals(keyStyle.alignment) ? Paint.Align.RIGHT : Paint.Align.CENTER));
                int primaryColor = key.isCursor
                        ? SoulKeysTheme.cursor(theme, keyStyle.labelColor) : keyStyle.labelColor;
                paint.setColor(SoulKeysTheme.withOpacity(primaryColor, keyStyle.labelOpacity));
                paint.setAlpha(255);
                metrics = paint.getFontMetrics();
                float baseline = key.y + key.height * 0.5f
                        - (metrics.ascent + metrics.descent) * 0.5f
                        + host.dp(labelOffsetY) / Math.max(0.5f, scale);
                float labelX = "left".equals(keyStyle.alignment)
                        ? bounds.left + host.dp(3) / Math.max(0.5f, scale)
                        : ("right".equals(keyStyle.alignment)
                                ? bounds.right - host.dp(3) / Math.max(0.5f, scale)
                                : key.x + key.width * 0.5f);
                canvas.save();
                canvas.clipRect(bounds);
                canvas.drawText(text, labelX, baseline, paint);
                canvas.restore();
                paint.setAlpha(255);
            }

            String hint = hintMode >= 1 ? key.getHintLabel(true, hintMode >= 2) : "";
            String alternate = hintMode >= 1 ? key.getAltHintLabel(true, hintMode >= 2) : "";
            if (secondaryHintsVisible && (!hint.isEmpty() || !alternate.isEmpty())) {
                paint.setStyle(Paint.Style.FILL);
                String hintFamily = "monospace".equals(hintFont) ? "monospace"
                        : ("serif".equals(hintFont) ? "serif" : "sans-serif");
                int hintStyle = "bold".equals(hintWeight) ? Typeface.BOLD
                        : ("regular".equals(hintWeight) ? Typeface.NORMAL : Typeface.BOLD);
                Typeface hintTypeface = Typeface.create(hintFamily, hintStyle);
                if ("medium".equals(hintWeight) && "system".equals(hintFont)) {
                    hintTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
                }
                paint.setTypeface(hintTypeface);
                paint.setTextAlign("left".equals(hintAlignment)
                        ? Paint.Align.LEFT : Paint.Align.RIGHT);
                paint.setTextSize(Math.max(host.dp(4),
                        textSize * 0.6f * hintScale));
                paint.setColor(SoulKeysTheme.withOpacity(hintColor, hintOpacity));
                paint.setAlpha(255);
                Paint.FontMetrics hintMetrics = paint.getFontMetrics();
                float hintBaseX = "left".equals(hintAlignment)
                        ? bounds.left + host.dp(10 + hintOffsetX) / Math.max(0.5f, scale)
                        : bounds.right - host.dp(10 + hintOffsetX) / Math.max(0.5f, scale);
                android.graphics.Rect hintBounds = new android.graphics.Rect();
                paint.getTextBounds("A", 0, 1, hintBounds);
                float hintLabelHeight = Math.max(1.0f, hintBounds.height());
                float hintTop = bounds.top
                        + host.dp(2 + hintOffsetY) / Math.max(0.5f, scale);
                float firstBaseline = hintTop + hintLabelHeight * 1.2f;
                canvas.save();
                canvas.clipRect(bounds);
                if (!hint.isEmpty()) canvas.drawText(hint, hintBaseX, firstBaseline, paint);
                if (!alternate.isEmpty()) {
                    float secondBaseline = hintTop
                            + hintLabelHeight * (hint.isEmpty() ? 1.2f : 2.6f);
                    canvas.drawText(alternate, hintBaseX, secondBaseline, paint);
                }
                canvas.restore();
                paint.setAlpha(255);
            }
        }

        canvas.restore();
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }
}
