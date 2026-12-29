package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.util.Log;

/**
 * Renders a preview from the same parsed keyboard XML model used by the IME.
 * The view intentionally does not maintain a second hard-coded QWERTY layout.
 */
final class SoulKeysThemePreviewView extends View {
    private final SoulKeysSettingsActivity host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SoulKeysKeyboardPreviewModel keyboardModel;
    private Keyboard keyboard;
    private float keyLabelBaseSizePx = 18.0f;
    private RuntimeException previewFailure;

    SoulKeysThemePreviewView(SoulKeysSettingsActivity host) {
        super(host);
        this.host = host;
        this.keyboardModel = new SoulKeysKeyboardPreviewModel(host);
        setWillNotDraw(false);
    }

    private void ensureKeyboard() {
        keyboard = keyboardModel.keyboard();
        keyLabelBaseSizePx = keyboardModel.keyTextSizePx();
        keyboardModel.configureModeLinePreview(host.settingsPreferences());
    }

    private void drawModeLinePreview(Canvas canvas, String theme) {
        if (keyboard == null || keyboard.getKeys() == null) return;
        java.util.ArrayList<Keyboard.Key> visible = new java.util.ArrayList<>();
        int panelLeft = Integer.MAX_VALUE;
        int panelTop = Integer.MAX_VALUE;
        int panelRight = Integer.MIN_VALUE;
        int panelBottom = Integer.MIN_VALUE;
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.soulKeysModeLineComponentId == null
                    || key.soulKeysModeLineDisplay == null
                    || key.width <= 0 || key.height <= 0) continue;
            visible.add(key);
            panelLeft = Math.min(panelLeft, key.x);
            panelTop = Math.min(panelTop, key.y);
            panelRight = Math.max(panelRight, key.x + key.width);
            panelBottom = Math.max(panelBottom, key.y + key.height);
        }
        if (visible.isEmpty()) return;
        int lastDrawnIndex = visible.size() - 1;
        float density = getResources().getDisplayMetrics().density;
        int accent = SoulKeysTheme.accent(theme);
        int hint = SoulKeysTheme.hint(theme, host.mutedColor());
        for (int i = 0; i < visible.size(); i++) {
            Keyboard.Key key = visible.get(i);
            SoulKeysModeLineKeyRenderer.draw(this, canvas, key, 0, 0,
                    accent, hint, density, theme,
                    key.x == panelLeft, key.x + key.width == panelRight,
                    i == lastDrawnIndex,
                    panelLeft - key.x, panelTop - key.y,
                    panelRight - key.x, panelBottom - key.y);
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
                : ("serif".equals(font) ? "serif" : "sans-serif");
        if ("medium".equals(weight) && "system".equals(font)) {
            return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        int style = "regular".equals(weight) ? Typeface.NORMAL : Typeface.BOLD;
        return Typeface.create(family, style);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (previewFailure != null) {
            drawPreviewFailure(canvas);
            return;
        }
        try {
            drawPreview(canvas);
        } catch (RuntimeException error) {
            previewFailure = error;
            setContentDescription("Keyboard preview unavailable: "
                    + error.getClass().getSimpleName());
            Log.e("SoulKeysThemePreview", "Unable to render keyboard appearance preview", error);
            drawPreviewFailure(canvas);
        }
    }

    private void drawPreview(Canvas canvas) {
        ensureKeyboard();
        if (keyboard == null || keyboard.getKeys() == null || keyboard.getKeys().isEmpty()) {
            throw new IllegalStateException("Keyboard preview model returned no keys.");
        }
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
        int accent = SoulKeysTheme.accent(theme);
        int functionTint = Math.max(0, Math.min(100,
                previewInt("soulkeys_function_key_tint", 100)));
        int gap = Math.max(0, Math.min(6,
                previewInt("soulkeys_key_gap", 2)));
        int labelOffsetY = Math.max(-10, Math.min(10,
                previewInt("soulkeys_key_label_offset_y", 0)));
        float globalLabelScale = SoulKeysKeycapGeometry.globalLabelScale(
                previewInt("soulkeys_key_label_scale", 100));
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
        drawModeLinePreview(canvas, theme);

        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.width <= 0 || key.height <= 0
                    || key.soulKeysModeLineComponentId != null) continue;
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
                paint.setColor(Color.argb(72, 0, 0, 0));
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
                        * SoulKeysKeycapGeometry.labelScale(
                                previewInt("soulkeys_key_label_scale", 100), keyStyle.labelScale);
                paint.setTextSize(labelSize);
                paint.setFakeBoldText(key.isCursor);
                android.graphics.Rect labelHeightBounds = new android.graphics.Rect();
                paint.getTextBounds("H", 0, 1, labelHeightBounds);
                float measuredLabelHeight = Math.max(1.0f, labelHeightBounds.height());
                float fit = SoulKeysKeycapGeometry.textScale(bounds.width(), bounds.height(),
                        paint.measureText(text), measuredLabelHeight);
                paint.setTextSize(Math.max(1.0f, labelSize * fit));
                paint.getTextBounds("H", 0, 1, labelHeightBounds);
                float labelHeight = Math.max(1.0f, labelHeightBounds.height());
                paint.setTextAlign("left".equals(keyStyle.alignment) ? Paint.Align.LEFT
                        : ("right".equals(keyStyle.alignment) ? Paint.Align.RIGHT : Paint.Align.CENTER));
                int primaryColor = key.isCursor
                        ? SoulKeysTheme.cursor(theme, keyStyle.labelColor) : keyStyle.labelColor;
                paint.setColor(SoulKeysTheme.withOpacity(primaryColor, keyStyle.labelOpacity));
                paint.setAlpha(255);
                float baseline = key.y + key.height * 0.5f
                        + labelHeight * SoulKeysKeycapGeometry.LABEL_VERTICAL_ADJUSTMENT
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
                paint.setFakeBoldText(false);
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
                        textSize * 0.6f * globalLabelScale * hintScale));
                paint.setColor(SoulKeysTheme.withOpacity(hintColor, hintOpacity));
                paint.setAlpha(255);
                Paint.FontMetrics hintMetrics = paint.getFontMetrics();
                float hintBaseX = "left".equals(hintAlignment)
                        ? bounds.left + host.dp(10 + hintOffsetX) / Math.max(0.5f, scale)
                        : bounds.right - host.dp(10 + hintOffsetX) / Math.max(0.5f, scale);
                android.graphics.Rect hintBounds = new android.graphics.Rect();
                paint.getTextBounds("H", 0, 1, hintBounds);
                float hintLabelHeight = Math.max(1.0f, hintBounds.height());
                float hintTop = bounds.top
                        + host.dp(hintOffsetY) / Math.max(0.5f, scale);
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

    private void drawPreviewFailure(Canvas canvas) {
        int background = Color.BLACK;
        try {
            background = SoulKeysTheme.keyboardBackground(host.currentTheme());
        } catch (RuntimeException ignored) { }
        canvas.drawColor(background);
        paint.reset();
        paint.setAntiAlias(true);
        paint.setColor(host.textColor());
        paint.setTextSize(host.sp(13));
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        canvas.drawText("Keyboard preview unavailable", host.dp(14), host.dp(28), paint);
        paint.setColor(host.mutedColor());
        paint.setTextSize(host.sp(11));
        String detail = previewFailure == null ? "Unknown preview error"
                : previewFailure.getClass().getSimpleName() + ": "
                        + String.valueOf(previewFailure.getMessage());
        if (detail.length() > 76) detail = detail.substring(0, 73) + "...";
        canvas.drawText(detail, host.dp(14), host.dp(48), paint);
        canvas.drawText("The editor controls remain available below.",
                host.dp(14), host.dp(68), paint);
    }
}
