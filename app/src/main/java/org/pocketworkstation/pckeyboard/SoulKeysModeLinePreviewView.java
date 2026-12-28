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

/** Preview of one connected mode-line panel with individually divided controls. */
final class SoulKeysModeLinePreviewView extends View {
    private final SharedPreferences preferences;
    private final SoulKeysModeLinePresets.Preset previewPreset;

    SoulKeysModeLinePreviewView(Context context, SharedPreferences preferences) {
        this(context, preferences, null);
    }

    SoulKeysModeLinePreviewView(Context context, SharedPreferences preferences,
            SoulKeysModeLinePresets.Preset preset) {
        super(context);
        this.preferences = preferences;
        this.previewPreset = preset;
        setContentDescription(preset == null
                ? "Live preview of individual mode-line keys"
                : preset.name + " preset preview: " + preset.description);
        setMinimumHeight(Math.round(64.0f * getResources().getDisplayMetrics().density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (preferences == null || getWidth() <= 0 || getHeight() <= 0) return;
        float density = getResources().getDisplayMetrics().density;
        String theme = preferences.getString("soulkeys_theme", "phosphor");
        String presetId = previewPreset == null
                ? preferences.getString(SoulKeysModeLinePresets.PRESET_KEY, "neovim")
                : previewPreset.id;
        SoulKeysModeLinePresets.Preset selected = previewPreset == null
                ? SoulKeysModeLinePresets.find(presetId) : previewPreset;
        String paletteId = selected == null
                ? preferences.getString(SoulKeysModeLinePresets.PALETTE_KEY, "theme")
                : selected.palette;
        String shape = selected == null
                ? preferences.getString(SoulKeysModeLinePresets.SHAPE_KEY, "square")
                : selected.shape;
        String typeface = selected == null
                ? preferences.getString(SoulKeysModeLinePresets.TYPEFACE_KEY, "mono")
                : selected.typeface;
        String surface = selected == null
                ? preferences.getString(SoulKeysModeLinePresets.SURFACE_KEY, "line")
                : selected.surface;
        String animation = selected == null
                ? preferences.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "none")
                : selected.animation;
        int widthPercent = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.WIDTH_KEY, 100)
                : selected.width;
        int heightPercent = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY, 100)
                : selected.rowHeightScale;
        int gapDp = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.GAP_KEY, 0)
                : selected.gap;
        int radiusDp = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.RADIUS_KEY, 0)
                : selected.radius;
        int opacity = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 100)
                : selected.opacity;
        int borderWidth = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.BORDER_KEY, 1)
                : (selected.minimal ? 0 : 1);
        boolean reducedMotion = preferences.getBoolean("soulkeys_reduce_motion", false);
        if (reducedMotion) animation = "none";

        int[] colors = palette(paletteId, theme);
        boolean plainStatusline = "square".equals(shape)
                && ("flat".equals(surface) || "line".equals(surface))
                && "none".equals(animation);
        float unit = Math.max(1.0f, density);
        int keyboardBackground = SoulKeysTheme.keyboardBackground(theme);
        canvas.drawColor(keyboardBackground);
        RectF deck = new RectF(3.0f * unit, 3.0f * unit,
                getWidth() - 3.0f * unit, getHeight() - 3.0f * unit);
        Paint deckPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        deckPaint.setColor(keyboardBackground);
        deckPaint.setAlpha(255);
        float deckRadius = 0.0f;
        canvas.drawRoundRect(deck, deckRadius, deckRadius, deckPaint);

        int textScale = selected == null
                ? preferences.getInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100) : 100;
        boolean sampleContext = previewPreset != null && selected != null
                && !"neovim".equals(selected.id);
        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "⌘", sampleContext ? "ACTIVE" : "", sampleContext ? "TEXT" : "",
                "Ln 12 · Col 4", sampleContext ? "C-x f  ·  C-x u" : "")
                .with(SoulKeysModeLine.ComponentId.ENGINE, sampleContext ? "READLINE" : "")
                .with(SoulKeysModeLine.ComponentId.LAYOUT, sampleContext ? "TERMINAL" : "")
                .with(SoulKeysModeLine.ComponentId.SELECTION, sampleContext ? "MARK" : "")
                .with(SoulKeysModeLine.ComponentId.SEARCH, sampleContext ? "SEARCH" : "")
                .with(SoulKeysModeLine.ComponentId.PREFIX, sampleContext ? "C-x" : "")
                .with(SoulKeysModeLine.ComponentId.MODIFIERS, sampleContext ? "CTRL" : "")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .with(SoulKeysModeLine.ComponentId.CUSTOM,
                        preferences.getString(SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, ""));
        String visible = selected == null
                ? preferences.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE)
                : selected.visible;
        int densityMode = selected == null
                ? preferences.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_DENSITY)
                : selected.density;
        SoulKeysModeLineConfig config;
        boolean hasSections = selected == null
                && preferences.getInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0)
                        >= SoulKeysModeLineConfig.CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        if (hasSections) {
            config = SoulKeysModeLineConfig.fromSectionStorage(
                    preferences.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    preferences.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    preferences.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    visible, densityMode,
                    preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        } else {
            String order = selected == null
                    ? preferences.getString(SoulKeysModeLineConfig.ORDER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ORDER)
                    : selected.order;
            int alignment = selected == null
                    ? preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ALIGNMENT)
                    : selected.alignment;
            config = SoulKeysModeLineConfig.fromStorage(
                    order, visible, densityMode, alignment);
        }
        display = display.withConfiguration(config);

        SoulKeysModeLineLayout.Result layout = SoulKeysModeLineLayout.arrange(
                display, config, Math.max(1, Math.round(deck.width() - 8.0f * unit)),
                density, widthPercent, 0);
        int rowBase = Math.max(20, Math.round(30.0f * unit));
        float rowHeight = Math.min(deck.height() - 4.0f * unit,
                rowBase * Math.max(100, Math.min(180, heightPercent)) / 100.0f);
        float rowTop = deck.centerY() - rowHeight * 0.5f;
        float leftOffset = deck.left + 4.0f * unit;
        float phase = (android.os.SystemClock.uptimeMillis() % 1200L) / 1200.0f;
        if (!"none".equals(animation)) postInvalidateOnAnimation();
        int index = 0;
        for (SoulKeysModeLineLayout.Entry entry : layout.entries()) {
            SoulKeysModeLine.Component component = display.component(entry.componentId);
            if (component == null) continue;
            float keyLeft = leftOffset + layout.startX + entry.x;
            float keyWidth = entry.width;
            float keyGap = entry.gap;
            float top = rowTop;
            float bottom = rowTop + rowHeight;
            RectF key = new RectF(keyLeft, top, keyLeft + keyWidth, bottom);
            if (index > 0) {
                if (plainStatusline) {
                    Paint divider = new Paint(Paint.ANTI_ALIAS_FLAG);
                    divider.setColor(colors[4]);
                    divider.setTextSize(8.0f * unit);
                    divider.setTypeface(Typeface.MONOSPACE);
                    divider.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("|", key.left + 2.8f * unit,
                            key.centerY() - (divider.ascent() + divider.descent()) * 0.5f,
                            divider);
                } else {
                    Paint divider = new Paint(Paint.ANTI_ALIAS_FLAG);
                    divider.setColor(colors[5]);
                    divider.setAlpha(74);
                    divider.setStrokeWidth(Math.max(0.7f, 0.8f * unit));
                    canvas.drawLine(key.left, key.top + 5.0f * unit,
                            key.left, key.bottom - 5.0f * unit, divider);
                }
            }
            boolean highlighted = !plainStatusline && (component.id == SoulKeysModeLine.ComponentId.MODE
                    || component.id == SoulKeysModeLine.ComponentId.ENGINE
                    || component.id == SoulKeysModeLine.ComponentId.LAYOUT
                    || component.id == SoulKeysModeLine.ComponentId.SELECTION
                    || component.id == SoulKeysModeLine.ComponentId.SEARCH
                    || component.id == SoulKeysModeLine.ComponentId.PREFIX
                    || component.id == SoulKeysModeLine.ComponentId.MODIFIERS);
            if (highlighted) {
                Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
                marker.setColor(colors[5]);
                marker.setAlpha(190);
                marker.setStrokeWidth(Math.max(1.0f, unit));
                canvas.drawLine(key.left + 5.0f * unit, key.bottom - 2.0f * unit,
                        Math.max(key.left + 5.0f * unit, key.right - 5.0f * unit),
                        key.bottom - 2.0f * unit, marker);
            }

            String sample = previewValue(component.id, component.value);
            float size = (component.id == SoulKeysModeLine.ComponentId.BRAND ? 10.0f
                    : (component.id == SoulKeysModeLine.ComponentId.MODE ? 9.2f
                    : (component.id == SoulKeysModeLine.ComponentId.POSITION ? 7.4f : 8.0f)))
                    * unit * textScale / 100.0f;
            Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setColor((component.id == SoulKeysModeLine.ComponentId.MODE
                    || component.id == SoulKeysModeLine.ComponentId.BRAND
                    || component.id == SoulKeysModeLine.ComponentId.PREFIX
                    || component.id == SoulKeysModeLine.ComponentId.SELECTION
                    || component.id == SoulKeysModeLine.ComponentId.SEARCH)
                    ? colors[5] : colors[3]);
            text.setTypeface("mono".equals(typeface)
                    ? Typeface.create("monospace", Typeface.BOLD)
                    : ("condensed".equals(typeface)
                            ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                            : Typeface.create("sans-serif-medium", Typeface.BOLD)));
            text.setTextSize(size);
            text.setTextAlign(Paint.Align.CENTER);
            if (component.id == SoulKeysModeLine.ComponentId.LANGUAGE) {
                drawGlobe(canvas, key, colors[5], unit);
            }
            String fitted = fit(sample, text, Math.max(0.0f, key.width() - 4.0f * unit));
            if (!fitted.isEmpty()) {
                canvas.drawText(fitted, key.centerX() + (component.id
                        == SoulKeysModeLine.ComponentId.LANGUAGE ? 4.0f * unit : 0.0f),
                        key.centerY() - (text.ascent() + text.descent()) * 0.5f, text);
            }
            if ("scan".equals(animation) && index == 0) {
                Paint scan = new Paint(Paint.ANTI_ALIAS_FLAG);
                scan.setColor(colors[5]);
                scan.setAlpha(100);
                float scanX = key.left + phase * key.width();
                canvas.drawRect(scanX - unit, key.top, scanX + unit, key.bottom, scan);
            }
            if ("orbit".equals(animation) && index == 0) {
                Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
                orbit.setColor(colors[5]);
                canvas.drawCircle(key.left + phase * key.width(), key.centerY(),
                        1.5f * unit, orbit);
            }
            index++;
        }
    }

    private static String previewValue(
            SoulKeysModeLine.ComponentId id, String value) {
        if (value == null) return "";
        switch (id) {
        case BRAND: return ">_";
        case MODE: return "⌘";
        case STATUS: return "ACTIVE";
        case ENGINE: return "READLINE";
        case LAYOUT: return "TERM";
        case DETAIL: return "TEXT";
        case SUGGESTIONS: return "C-x f";
        case POSITION: return "Ln 12";
        case SELECTION: return "MARK";
        case SEARCH: return "SEARCH";
        case PREFIX: return "C-x";
        case MODIFIERS: return "CTRL";
        case LANGUAGE: return "EN";
        case CUSTOM: return value.isEmpty() ? "" : value;
        default: return value;
        }
    }

    private static float radius(String shape, RectF bounds, float configured) {
        if ("square".equals(shape)) return unitOne(bounds);
        if ("pill".equals(shape) || "capsule".equals(shape)) return bounds.height() * 0.5f;
        if ("cut".equals(shape)) return Math.min(4.0f, bounds.height() * 0.2f);
        if ("segmented".equals(shape)) return 2.0f;
        if ("rail".equals(shape)) return Math.min(4.0f, bounds.height() * 0.18f);
        return Math.min(configured, bounds.height() * 0.32f);
    }

    private static float unitOne(RectF bounds) {
        return Math.min(2.0f, bounds.height() * 0.08f);
    }

    private static void drawGlobe(Canvas canvas, RectF key, int accent, float unit) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(accent);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(0.8f, unit * 0.8f));
        float x = key.centerX() - key.width() * 0.24f;
        canvas.drawCircle(x, key.centerY(), key.height() * 0.19f, paint);
        canvas.drawOval(new RectF(x - key.height() * 0.08f,
                key.centerY() - key.height() * 0.19f,
                x + key.height() * 0.08f, key.centerY() + key.height() * 0.19f), paint);
        canvas.drawLine(x - key.height() * 0.17f, key.centerY(),
                x + key.height() * 0.17f, key.centerY(), paint);
    }

    private static void drawCut(Canvas canvas, RectF bounds, Paint paint, float cut) {
        Path path = new Path();
        path.moveTo(bounds.left + cut, bounds.top);
        path.lineTo(bounds.right - cut, bounds.top);
        path.lineTo(bounds.right, bounds.top + cut);
        path.lineTo(bounds.right, bounds.bottom - cut);
        path.lineTo(bounds.right - cut, bounds.bottom);
        path.lineTo(bounds.left + cut, bounds.bottom);
        path.lineTo(bounds.left, bounds.bottom - cut);
        path.lineTo(bounds.left, bounds.top + cut);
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
            String fitted = ellipsize(value, paint, maxWidth);
            if (!fitted.isEmpty()) return fitted;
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

    private static int[] palette(String id, String theme) {
        if ("phosphor".equals(id)) return new int[] {
            Color.rgb(32, 42, 33), Color.rgb(52, 75, 50), Color.rgb(52, 75, 50),
            Color.rgb(154, 203, 120), Color.rgb(88, 115, 74), Color.rgb(214, 164, 93)
        };
        if ("paper".equals(id)) return new int[] {
            Color.rgb(228, 233, 237), Color.rgb(250, 252, 254), Color.rgb(205, 218, 229),
            Color.rgb(39, 53, 66), Color.rgb(100, 115, 130), Color.rgb(53, 113, 160)
        };
        if ("amber".equals(id) || "copper".equals(id)) return new int[] {
            Color.rgb(23, 18, 12), Color.rgb(49, 36, 23), Color.rgb(76, 53, 31),
            Color.rgb(255, 225, 179), Color.rgb(187, 151, 104),
            "copper".equals(id) ? Color.rgb(221, 133, 75) : Color.rgb(255, 189, 91)
        };
        if ("violet".equals(id)) return new int[] {
            Color.rgb(22, 17, 34), Color.rgb(44, 32, 64), Color.rgb(66, 47, 92),
            Color.rgb(237, 226, 255), Color.rgb(171, 151, 205), Color.rgb(195, 153, 255)
        };
        if ("ocean".equals(id) || "arctic".equals(id)) return new int[] {
            Color.rgb(12, 23, 33), Color.rgb(24, 44, 60), Color.rgb(34, 63, 82),
            Color.rgb(220, 240, 250), Color.rgb(133, 172, 193),
            "arctic".equals(id) ? Color.rgb(145, 223, 255) : Color.rgb(83, 198, 232)
        };
        if ("steel".equals(id)) return new int[] {
            Color.rgb(23, 30, 38), Color.rgb(43, 55, 68), Color.rgb(62, 76, 92),
            Color.rgb(225, 234, 243), Color.rgb(139, 157, 174), Color.rgb(132, 173, 209)
        };
        if ("rose".equals(id) || "sunset".equals(id)) return new int[] {
            Color.rgb(35, 20, 29), Color.rgb(59, 33, 47), Color.rgb(85, 45, 64),
            Color.rgb(255, 225, 236), Color.rgb(195, 150, 169),
            "sunset".equals(id) ? Color.rgb(255, 145, 107) : Color.rgb(255, 159, 192)
        };
        if ("mint".equals(id) || "lime".equals(id)) return new int[] {
            Color.rgb(14, 28, 20), Color.rgb(29, 49, 36), Color.rgb(44, 70, 48),
            Color.rgb(219, 244, 225), Color.rgb(137, 174, 147),
            "lime".equals(id) ? Color.rgb(191, 241, 95)
                    : ("phosphor".equals(id) ? Color.rgb(177, 231, 144) : Color.rgb(135, 222, 170))
        };
        if ("matrix".equals(id)) return new int[] {
            Color.rgb(4, 18, 9), Color.rgb(8, 43, 18), Color.rgb(9, 67, 26),
            Color.rgb(190, 255, 204), Color.rgb(84, 176, 111), Color.rgb(63, 255, 115)
        };
        if ("synthwave".equals(id)) return new int[] {
            Color.rgb(29, 16, 48), Color.rgb(55, 25, 80), Color.rgb(81, 35, 110),
            Color.rgb(247, 230, 255), Color.rgb(191, 153, 219), Color.rgb(255, 91, 195)
        };
        if ("graphite".equals(id)) return new int[] {
            Color.rgb(17, 20, 26), Color.rgb(34, 38, 46), Color.rgb(54, 60, 70),
            Color.rgb(225, 229, 236), Color.rgb(138, 146, 160), Color.rgb(172, 186, 205)
        };
        return new int[] {
            SoulKeysTheme.keyboardBackground(theme), SoulKeysTheme.functionBackground(theme),
            SoulKeysTheme.pressedBackground(theme), SoulKeysTheme.text(theme, Color.WHITE),
            SoulKeysTheme.hint(theme, Color.LTGRAY), SoulKeysTheme.accent(theme)
        };
    }
}
