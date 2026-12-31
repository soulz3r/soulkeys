package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** Shared selection and key lookup for Settings previews that render the real keyboard model. */
final class SoulKeysKeyboardPreviewModel {
    private final Context context;
    private LatinKeyboard keyboard;
    private int keyboardResource = -1;
    private int keyboardHeightPercent = -1;
    private int displayWidthPixels = -1;
    private int displayHeightPixels = -1;
    private int displayDensityDpi = -1;
    private int modeLineRowHeightScale = -1;
    private String cachedKeyClass;
    private String cachedKeyLabel;
    private Keyboard.Key cachedKey;
    private float previewKeyWidth;
    private float previewKeyHeight;
    private float previewKeyScale = 1.0f;
    private float keyTextSizePx = 18.0f;

    SoulKeysKeyboardPreviewModel(Context context) {
        this.context = context;
    }

    static int resource(SharedPreferences preferences) {
        return SoulKeysPreferences.getKeyboardLayout(preferences)
                == SoulKeysModes.KeyboardLayout.STANDARD
                ? R.xml.soulkeys_standard_seventh : R.xml.kbd_compact_seventh;
    }

    static int heightPercent(Context context, SharedPreferences preferences) {
        boolean landscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        String portrait = "30";
        String landscapeValue = "30";
        if (preferences != null) {
            try {
                portrait = preferences.getString("settings_height_portrait", "30");
                landscapeValue = preferences.getString("settings_height_landscape", "30");
            } catch (RuntimeException ignored) {
                portrait = "30";
                landscapeValue = "30";
            }
        }
        return SoulKeysKeyboardHeight.forOrientation(
                landscape, portrait, landscapeValue);
    }

    static LatinKeyboard create(Context context, SharedPreferences preferences) {
        return new LatinKeyboard(context, resource(preferences), 0,
                heightPercent(context, preferences));
    }

    private void ensureKeyboard() {
        SharedPreferences preferences = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        int selectedResource = resource(preferences);
        int selectedHeight = heightPercent(context, preferences);
        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int selectedWidth = metrics.widthPixels;
        int selectedDisplayHeight = metrics.heightPixels;
        int selectedDensityDpi = metrics.densityDpi;
        int selectedModeLineHeight = SoulKeysPreferences.getInt(preferences,
                SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
                SoulKeysModeLinePresets.DEFAULT_ROW_HEIGHT_SCALE);
        if (keyboard != null && keyboardResource == selectedResource
                && keyboardHeightPercent == selectedHeight
                && displayWidthPixels == selectedWidth
                && displayHeightPixels == selectedDisplayHeight
                && displayDensityDpi == selectedDensityDpi
                && modeLineRowHeightScale == selectedModeLineHeight) return;
        keyboard = create(context, preferences);
        keyboardResource = selectedResource;
        keyboardHeightPercent = selectedHeight;
        displayWidthPixels = selectedWidth;
        displayHeightPixels = selectedDisplayHeight;
        displayDensityDpi = selectedDensityDpi;
        modeLineRowHeightScale = selectedModeLineHeight;
        cachedKeyClass = null;
        cachedKeyLabel = null;
        cachedKey = null;

        java.util.List<Keyboard.Key> keys = keyboard.getKeys();
        int[] widths = new int[keys == null ? 0 : keys.size()];
        int[] heights = new int[widths.length];
        int count = 0;
        if (keys != null) {
            for (Keyboard.Key key : keys) {
                if (key == null || key.width <= 0 || key.height <= 0) continue;
                widths[count] = key.width;
                heights[count] = key.height;
                count++;
            }
        }
        if (count > 0) {
            java.util.Arrays.sort(widths, 0, count);
            java.util.Arrays.sort(heights, 0, count);
            keyTextSizePx = Math.max(1.0f,
                    Math.min(widths[count / 2], heights[count / 2]) * 0.6f);
        } else {
            keyTextSizePx = context.getResources().getDisplayMetrics().density * 18.0f;
        }
    }

    LatinKeyboard keyboard() {
        ensureKeyboard();
        return keyboard;
    }

    float keyTextSizePx() {
        ensureKeyboard();
        return keyTextSizePx;
    }

    int modeLineKeyHeightPxForScale(int targetScalePercent) {
        ensureKeyboard();
        int fallback = Math.max(1, Math.round(
                context.getResources().getDisplayMetrics().density * 30.0f));
        if (keyboard == null) return SoulKeysModeLineGeometry.contentHeight(
                SoulKeysModeLineGeometry.scaledRowExtent(fallback, targetScalePercent), 0.0f);
        SharedPreferences preferences = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        int currentScale = SoulKeysPreferences.getInt(preferences,
                SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
                SoulKeysModeLinePresets.DEFAULT_ROW_HEIGHT_SCALE);
        int currentExtent = keyboard.getSoulKeysModeLineRowExtent();
        if (currentExtent <= 0) return SoulKeysModeLineGeometry.contentHeight(
                SoulKeysModeLineGeometry.scaledRowExtent(fallback, targetScalePercent), 0.0f);
        int targetExtent = SoulKeysModeLineGeometry.rescaleRowExtent(
                currentExtent, currentScale, targetScalePercent);
        return SoulKeysModeLineGeometry.contentHeight(
                targetExtent, keyboard.getSoulKeysModeLineVerticalPadding());
    }

    void configureModeLinePreview(SharedPreferences preferences) {
        ensureKeyboard();
        if (keyboard == null || preferences == null) return;
        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "⌘", "NORMAL", "", "Ln 12 · Col 4", "")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .with(SoulKeysModeLine.ComponentId.CUSTOM,
                        preferences.getString(SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, ""))
                .withConfiguration(SoulKeysModeLinePreferenceReader.readStoredPreferences(preferences));
        keyboard.applySoulKeysModeLineLayout(display, preferences);
        for (Keyboard.Key key : keyboard.getKeys()) {
            SoulKeysModeLine.ComponentId componentId = key.soulKeysModeLineComponentId;
            if (componentId == null) continue;
            SoulKeysModeLine.Component component = display.component(componentId);
            key.soulKeysModeLineDisplay = display;
            key.label = component == null ? "" : component.value;
        }
    }

    Keyboard.Key representativeKey(String keyClass, String keyLabel) {
        ensureKeyboard();
        if (same(keyClass, cachedKeyClass) && same(keyLabel, cachedKeyLabel)) {
            return cachedKey;
        }
        cachedKeyClass = keyClass;
        cachedKeyLabel = keyLabel;
        cachedKey = findRepresentativeKey(keyboard, keyClass, keyLabel);
        return cachedKey;
    }

    private static Keyboard.Key findRepresentativeKey(Keyboard keyboard,
            String keyClass, String keyLabel) {
        if (keyboard == null || keyboard.getKeys() == null) return null;
        String role = SoulKeysKeyIdentity.classForLabel(keyLabel);
        if (role == null) role = keyClass;
        if (role == null) role = "letter";

        Integer primaryCode = parsePrimaryCode(keyLabel);
        String labelId = keyLabel == null || keyLabel.startsWith("code:")
                ? null : SoulKeysKeyIdentity.fromLabel(keyLabel);
        Keyboard.Key fallback = null;
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.width <= 0 || key.height <= 0
                    || !role.equals(SoulKeysKeyStyleOverrides.classify(key))) continue;
            if (primaryCode != null && key.codes != null && key.codes.length > 0
                    && key.codes[0] == primaryCode.intValue()) return key;
            if (labelId != null) {
                if (key.label != null && labelId.equals(
                        SoulKeysKeyIdentity.fromLabel(key.label.toString()))) return key;
                if (key.shiftLabel != null && labelId.equals(
                        SoulKeysKeyIdentity.fromLabel(key.shiftLabel.toString()))) return key;
            }
            if (fallback == null) fallback = key;
        }
        return fallback;
    }

    void fitKey(String keyClass, String keyLabel, float fallbackWidthPx,
            float fallbackHeightPx, float availableWidthPx, float availableHeightPx) {
        Keyboard.Key key = representativeKey(keyClass, keyLabel);
        float sourceWidth = key == null ? fallbackWidthPx : key.width;
        float sourceHeight = key == null ? fallbackHeightPx : key.height;
        float scale = SoulKeysKeycapGeometry.fitScale(sourceWidth, sourceHeight,
                availableWidthPx, availableHeightPx);
        previewKeyScale = scale;
        previewKeyWidth = sourceWidth * scale;
        previewKeyHeight = sourceHeight * scale;
    }

    float previewKeyWidthPx() { return previewKeyWidth; }
    float previewKeyHeightPx() { return previewKeyHeight; }
    float previewKeyScale() { return previewKeyScale; }

    private static boolean same(String first, String second) {
        return first == null ? second == null : first.equals(second);
    }

    static String previewLabel(String keyClass, String keyLabel) {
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

    private static Integer parsePrimaryCode(String keyLabel) {
        if (keyLabel == null || !keyLabel.startsWith("code:")) return null;
        try { return Integer.valueOf(keyLabel.substring(5).trim()); }
        catch (NumberFormatException ignored) { return null; }
    }
}
