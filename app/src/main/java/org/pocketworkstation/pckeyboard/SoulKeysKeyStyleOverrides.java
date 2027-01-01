package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/** Versioned class-level and individual-key appearance overrides. */
public final class SoulKeysKeyStyleOverrides {
    public static final String CLASS_STYLES_KEY = "soulkeys_key_class_styles";
    public static final String KEY_OVERRIDES_KEY = "soulkeys_key_overrides";
    public static final String[] CLASSES = {
        "letter", "symbol", "modifier", "space", "action", "utility"
    };

    private static final int SCHEMA_VERSION = 1;
    private static final int MAX_ENCODED_LENGTH = 32768;
    private static final Object RENDERING_CACHE_LOCK = new Object();
    private static final Map<SharedPreferences, Snapshot> RENDERING_SNAPSHOTS =
            new WeakHashMap<SharedPreferences, Snapshot>();
    private static final Map<SharedPreferences,
            SharedPreferences.OnSharedPreferenceChangeListener> RENDERING_LISTENERS =
            new WeakHashMap<SharedPreferences,
                    SharedPreferences.OnSharedPreferenceChangeListener>();
    private static final String[] STRING_FIELDS = {
        "fill", "fillColor", "shape", "borderColor", "borderCustomColor",
        "labelColor", "labelCustomColor", "labelWeight", "alignment", "font",
        "pressAnimation", "pressColor", "pressCustomColor"
    };
    private static final String[] INTEGER_FIELDS = {
        "radius", "borderWidth", "shadow", "labelScale", "fillOpacity",
        "labelOpacity", "paddingX", "paddingY", "pressIntensity", "pressSpeed"
    };

    private SoulKeysKeyStyleOverrides() { }

    public static final class Style {
        public String keyClass;
        public String fillMode;
        public int fillColor;
        public int fillOpacity;
        public String shape;
        public int radius;
        public int borderWidth;
        public int borderColor;
        public int shadow;
        public int labelScale;
        public int labelColor;
        public String labelWeight;
        public String alignment;
        public String font;
        public int labelOpacity;
        public int paddingX;
        public int paddingY;
        public String pressAnimation;
        public int pressIntensity;
        public int pressSpeed;
        public int pressColor;

        private Style(String keyClass, String fillMode, int fillColor, int fillOpacity, String shape,
                int radius, int borderWidth, int borderColor, int shadow,
                int labelScale, int labelColor, String labelWeight, String alignment,
                String font, int labelOpacity, int paddingX, int paddingY,
                String pressAnimation, int pressIntensity, int pressSpeed, int pressColor) {
            set(keyClass, fillMode, fillColor, fillOpacity, shape, radius, borderWidth, borderColor,
                    shadow, labelScale, labelColor, labelWeight, alignment, font,
                    labelOpacity, paddingX, paddingY, pressAnimation, pressIntensity,
                    pressSpeed, pressColor);
        }

        private Style set(String keyClass, String fillMode, int fillColor, int fillOpacity, String shape,
                int radius, int borderWidth, int borderColor, int shadow,
                int labelScale, int labelColor, String labelWeight, String alignment,
                String font, int labelOpacity, int paddingX, int paddingY,
                String pressAnimation, int pressIntensity, int pressSpeed, int pressColor) {
            this.keyClass = keyClass;
            this.fillMode = fillMode;
            this.fillColor = fillColor;
            this.fillOpacity = fillOpacity;
            this.shape = shape;
            this.radius = radius;
            this.borderWidth = borderWidth;
            this.borderColor = borderColor;
            this.shadow = shadow;
            this.labelScale = labelScale;
            this.labelColor = labelColor;
            this.labelWeight = labelWeight;
            this.alignment = alignment;
            this.font = font;
            this.labelOpacity = labelOpacity;
            this.paddingX = paddingX;
            this.paddingY = paddingY;
            this.pressAnimation = pressAnimation;
            this.pressIntensity = pressIntensity;
            this.pressSpeed = pressSpeed;
            this.pressColor = pressColor;
            return this;
        }
    }

    public static final class Snapshot {
        private final JSONObject classStyles;
        private final JSONObject keyOverrides;
        private final String theme;
        private final Style defaults;
        private final WeakHashMap<Keyboard.Key, CachedKeyStyle> resolvedKeyStyles =
                new WeakHashMap<Keyboard.Key, CachedKeyStyle>();
        private final String defaultLabelColorMode;
        private final String defaultCustomLabelColor;

        private Snapshot(SharedPreferences preferences, JSONObject classStyles,
                JSONObject keyOverrides, String theme) {
            this.classStyles = classStyles;
            this.keyOverrides = keyOverrides;
            this.theme = theme;
            int baseFill = SoulKeysTheme.background(theme);
            String fillMode = preferencesString(preferences, "soulkeys_key_fill", "theme");
            int fillColor = color(preferencesString(preferences, "soulkeys_key_fill_custom_color",
                    "#202C24"), baseFill);
            int fillOpacity = clamp(preferencesInt(preferences, "soulkeys_key_fill_opacity", 100), 0, 100);
            String shape = preferencesString(preferences, "soulkeys_key_shape", "rounded");
            int radius = clamp(preferencesInt(preferences, "soulkeys_key_radius", 10), 0, 24);
            int borderWidth = clamp(preferencesInt(preferences, "soulkeys_key_border_width", 0), 0, 4);
            int borderColor = SoulKeysTheme.functionBackground(theme);
            int shadow = clamp(preferencesInt(preferences, "soulkeys_key_shadow", 0), 0, 12);
            int labelScale = clamp(preferencesInt(preferences, "soulkeys_key_label_scale", 100), 60, 150);
            defaultLabelColorMode = preferencesString(preferences, "soulkeys_key_label_color", "theme");
            defaultCustomLabelColor = preferencesString(
                    preferences, "soulkeys_key_label_custom_color", "#C6CAD8");
            int labelColor = resolveLabelColor(
                    defaultLabelColorMode, defaultCustomLabelColor);
            String labelWeight = preferencesString(preferences, "soulkeys_key_label_weight", "medium");
            String alignment = preferencesString(preferences, "soulkeys_key_label_alignment", "center");
            String font = preferencesString(preferences, "soulkeys_key_font", "system");
            int labelOpacity = clamp(preferencesInt(preferences, "soulkeys_key_label_opacity", 100), 0, 100);
            String pressAnimation = preferencesString(preferences, "soulkeys_press_animation", "spring");
            int pressIntensity = clamp(preferencesInt(preferences, "soulkeys_press_intensity", 100), 0, 200);
            int pressSpeed = clamp(preferencesInt(preferences, "soulkeys_press_speed", 100), 50, 200);
            int pressColor = SoulKeysTheme.accent(theme);
            defaults = new Style("", fillMode, fillColor, fillOpacity, shape, radius, borderWidth,
                    borderColor, shadow, labelScale, labelColor, labelWeight,
                    alignment, font, labelOpacity, 0, 0, pressAnimation, pressIntensity,
                    pressSpeed, pressColor);
        }

        public synchronized Style resolve(Keyboard.Key key) {
            if (key == null) return resolveValues(classify(null), null);
            CachedKeyStyle cached = resolvedKeyStyles.get(key);
            if (cached != null && cached.matches(key)) return cached.style;

            String role = classify(key);
            JSONObject keyValues = new JSONObject();
            if (key.shiftLabel != null && !key.shiftLabel.toString().trim().isEmpty()) {
                mergeOverrideValues(keyValues,
                        keyOverrides.optJSONObject(keyId(key.shiftLabel.toString())));
            }
            mergeOverrideValues(keyValues, keyOverrides.optJSONObject(keyId(key)));
            String codeId = keyCodeId(key);
            if (codeId != null) {
                mergeOverrideValues(keyValues, keyOverrides.optJSONObject(codeId));
            }
            Style resolved = resolveValues(role, keyValues.length() == 0 ? null : keyValues);
            resolvedKeyStyles.put(key, new CachedKeyStyle(key, resolved));
            return resolved;
        }

        private static final class CachedKeyStyle {
            final CharSequence label;
            final CharSequence text;
            final CharSequence shiftLabel;
            final int primaryCode;
            final boolean modifier;
            final boolean sticky;
            final Style style;

            CachedKeyStyle(Keyboard.Key key, Style style) {
                label = key.label;
                text = key.text;
                shiftLabel = key.shiftLabel;
                primaryCode = key.codes == null || key.codes.length == 0 ? 0 : key.codes[0];
                modifier = key.modifier;
                sticky = key.sticky;
                this.style = style;
            }

            boolean matches(Keyboard.Key key) {
                int nextCode = key.codes == null || key.codes.length == 0 ? 0 : key.codes[0];
                return TextUtils.equals(label, key.label)
                        && TextUtils.equals(text, key.text)
                        && TextUtils.equals(shiftLabel, key.shiftLabel)
                        && primaryCode == nextCode
                        && modifier == key.modifier
                        && sticky == key.sticky;
            }
        }

        private void mergeOverrideValues(JSONObject destination, JSONObject source) {
            if (destination == null || source == null) return;
            Iterator<String> fields = source.keys();
            while (fields.hasNext()) {
                String field = fields.next();
                try { destination.put(field, source.opt(field)); }
                catch (JSONException ignored) { }
            }
        }

        public Style resolve(String keyClass, String keyLabel) {
            String role = SoulKeysKeyIdentity.classForLabel(keyLabel);
            if (role == null) role = contains(CLASSES, keyClass) ? keyClass : "letter";
            JSONObject keyValues = new JSONObject();
            String printableLabel = keyLabel == null ? null : keyLabel.trim();
            Integer primaryCode = null;
            if (printableLabel != null && printableLabel.startsWith("code:")) {
                try {
                    primaryCode = Integer.valueOf(printableLabel.substring(5).trim());
                    printableLabel = SoulKeysKeyIdentity.labelForCode(primaryCode.intValue());
                } catch (NumberFormatException ignored) {
                    printableLabel = null;
                }
            }
            if (printableLabel != null && !printableLabel.isEmpty()) {
                mergeOverrideValues(keyValues, keyOverrides.optJSONObject(keyId(printableLabel)));
            }
            if (primaryCode != null) {
                mergeOverrideValues(keyValues,
                        keyOverrides.optJSONObject(SoulKeysKeyIdentity.fromCode(primaryCode.intValue())));
            } else if (keyLabel != null && keyLabel.startsWith("code:")) {
                mergeOverrideValues(keyValues, keyOverrides.optJSONObject(keyId(keyLabel.trim())));
            }
            return resolveValues(role, keyValues.length() == 0 ? null : keyValues);
        }

        private Style resolveValues(String role, JSONObject keyValues) {
            JSONObject classValues = classStyles.optJSONObject(role);
            String fillMode = defaults.fillMode;
            int fillColor = defaults.fillColor;
            int fillOpacity = defaults.fillOpacity;
            String shape = defaults.shape;
            int radius = defaults.radius;
            int borderWidth = defaults.borderWidth;
            int borderColor = defaults.borderColor;
            int shadow = defaults.shadow;
            int labelScale = defaults.labelScale;
            int labelColor = defaults.labelColor;
            String borderMode = "theme";
            String customBorder = "#6B776E";
            String labelColorMode = defaultLabelColorMode;
            String customLabel = defaultCustomLabelColor;
            String labelWeight = defaults.labelWeight;
            String alignment = defaults.alignment;
            String font = defaults.font;
            int labelOpacity = defaults.labelOpacity;
            int paddingX = 0;
            int paddingY = 0;
            String pressAnimation = defaults.pressAnimation;
            int pressIntensity = defaults.pressIntensity;
            int pressSpeed = defaults.pressSpeed;
            String pressColorMode = "accent";
            String pressCustomColor = "#B8E49B";
            int pressColor = defaults.pressColor;

            for (int layerIndex = 0; layerIndex < 2; layerIndex++) {
                JSONObject layer = layerIndex == 0 ? classValues : keyValues;
                if (layer == null) continue;
                fillMode = string(layer, "fill", fillMode,
                        "theme", "accent", "function", "custom");
                fillColor = color(layer.optString("fillColor", ""), fillColor);
                fillOpacity = integer(layer, "fillOpacity", fillOpacity, 0, 100);
                shape = string(layer, "shape", shape, "rounded", "square", "pill");
                radius = integer(layer, "radius", radius, 0, 24);
                borderWidth = integer(layer, "borderWidth", borderWidth, 0, 4);
                borderMode = string(layer, "borderColor", borderMode,
                        "theme", "accent", "muted", "custom");
                customBorder = string(layer, "borderCustomColor", customBorder);
                borderColor = resolveColor(borderMode, customBorder, theme,
                        SoulKeysTheme.functionBackground(theme));
                shadow = integer(layer, "shadow", shadow, 0, 12);
                labelScale = integer(layer, "labelScale", labelScale, 60, 150);
                labelColorMode = string(layer, "labelColor",
                        labelColorMode, "theme", "accent", "muted", "custom");
                customLabel = string(layer, "labelCustomColor", customLabel);
                labelColor = resolveLabelColor(labelColorMode, customLabel);
                labelWeight = string(layer, "labelWeight", labelWeight,
                        "regular", "medium", "bold");
                alignment = string(layer, "alignment", alignment, "left", "center", "right");
                font = string(layer, "font", font, "system", "sans", "serif", "monospace");
                labelOpacity = integer(layer, "labelOpacity", labelOpacity, 0, 100);
                paddingX = integer(layer, "paddingX", paddingX, 0, 12);
                paddingY = integer(layer, "paddingY", paddingY, 0, 12);
                String candidatePressAnimation = layer.optString("pressAnimation", pressAnimation);
                if ("off".equals(candidatePressAnimation)
                        || SoulKeysInteractionMotion.isPressStyle(candidatePressAnimation)) {
                    pressAnimation = candidatePressAnimation;
                }
                pressIntensity = integer(layer, "pressIntensity", pressIntensity, 0, 200);
                pressSpeed = integer(layer, "pressSpeed", pressSpeed, 50, 200);
                pressColorMode = string(layer, "pressColor", pressColorMode,
                        "accent", "muted", "custom");
                pressCustomColor = string(layer, "pressCustomColor", pressCustomColor);
            }
            pressColor = resolveColor(pressColorMode, pressCustomColor, theme,
                    SoulKeysTheme.accent(theme));
            return new Style(role, fillMode, fillColor, fillOpacity, shape, radius, borderWidth,
                    borderColor, shadow, labelScale, labelColor, labelWeight,
                    alignment, font, labelOpacity, paddingX, paddingY,
                    pressAnimation, pressIntensity, pressSpeed, pressColor);
        }

        private int resolveLabelColor(String mode, String custom) {
            return resolveColor(mode, custom, theme,
                    SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT));
        }
    }

    public static Snapshot snapshot(SharedPreferences preferences) {
        String theme = "phosphor";
        try {
            if (preferences != null) theme = preferences.getString("soulkeys_theme", theme);
        } catch (RuntimeException ignored) { }
        return new Snapshot(preferences,
                readObject(preferences, CLASS_STYLES_KEY),
                readObject(preferences, KEY_OVERRIDES_KEY), theme);
    }

    /**
     * Returns a reusable rendering snapshot. Its weak-keyed cache is invalidated
     * only when a key appearance or theme preference changes.
     */
    public static Snapshot renderingSnapshot(final SharedPreferences preferences) {
        if (preferences == null) return snapshot(null);
        synchronized (RENDERING_CACHE_LOCK) {
            Snapshot cached = RENDERING_SNAPSHOTS.get(preferences);
            if (cached != null) return cached;

            if (!RENDERING_LISTENERS.containsKey(preferences)) {
                SharedPreferences.OnSharedPreferenceChangeListener listener =
                        new SharedPreferences.OnSharedPreferenceChangeListener() {
                    @Override
                    public void onSharedPreferenceChanged(
                            SharedPreferences changedPreferences, String key) {
                        if (!isRenderingPreference(key)) return;
                        synchronized (RENDERING_CACHE_LOCK) {
                            RENDERING_SNAPSHOTS.remove(changedPreferences);
                        }
                    }
                };
                preferences.registerOnSharedPreferenceChangeListener(listener);
                RENDERING_LISTENERS.put(preferences, listener);
            }

            Snapshot created = snapshot(preferences);
            RENDERING_SNAPSHOTS.put(preferences, created);
            return created;
        }
    }

    private static boolean isRenderingPreference(String key) {
        return key != null && ("soulkeys_theme".equals(key)
                || key.startsWith("soulkeys_key_")
                || key.startsWith("soulkeys_press_"));
    }

    private static String preferencesString(
            SharedPreferences preferences, String key, String fallback) {
        try {
            return preferences == null ? fallback : preferences.getString(key, fallback);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int preferencesInt(
            SharedPreferences preferences, String key, int fallback) {
        try {
            return preferences == null ? fallback : preferences.getInt(key, fallback);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    public static String classify(Keyboard.Key key) {
        String label = labelFor(key).trim().toLowerCase(Locale.ROOT);
        int code = key == null || key.codes == null || key.codes.length == 0
                ? 0 : key.codes[0];
        if (code <= 0 || code == 9 || code == 10 || code == 13 || code == 32) {
            return SoulKeysKeyIdentity.classForPrimaryCode(code);
        }
        if ("space".equals(label)) return "space";
        if (isActionLabel(label)) return "action";
        if (isUtilityLabel(label)) return "utility";
        if (key != null && (key.modifier || key.sticky
                || code == Keyboard.KEYCODE_SHIFT)) return "modifier";
        String role = SoulKeysKeyIdentity.classForPrimaryCode(code);
        return role == null ? "utility" : role;
    }

    public static String keyId(String label) {
        return SoulKeysKeyIdentity.fromLabel(label);
    }

    public static String keyCodeId(Keyboard.Key key) {
        if (key == null || key.codes == null || key.codes.length == 0) return null;
        return SoulKeysKeyIdentity.fromCode(key.codes[0]);
    }

    public static String keyId(Keyboard.Key key) {
        String label = labelFor(key);
        if (label != null && !label.trim().isEmpty()) return keyId(label);
        String codeId = keyCodeId(key);
        return codeId == null ? "key:unknown" : codeId;
    }

    public static void setClassValue(SharedPreferences preferences,
            String keyClass, String field, Object value) {
        setValue(preferences, CLASS_STYLES_KEY, keyClass, field, value, true);
    }

    public static void setKeyValue(SharedPreferences preferences,
            String keyLabel, String field, Object value) {
        setValue(preferences, KEY_OVERRIDES_KEY, keyId(keyLabel), field, value, false);
    }

    public static String classString(SharedPreferences preferences,
            String keyClass, String field, String fallback) {
        JSONObject style = readObject(preferences, CLASS_STYLES_KEY).optJSONObject(keyClass);
        return style == null ? fallback : style.optString(field, fallback);
    }

    public static int classInteger(SharedPreferences preferences,
            String keyClass, String field, int fallback) {
        JSONObject style = readObject(preferences, CLASS_STYLES_KEY).optJSONObject(keyClass);
        Object value = style == null ? null : style.opt(field);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    public static String keyString(SharedPreferences preferences,
            String keyLabel, String field, String fallback) {
        JSONObject style = readObject(preferences, KEY_OVERRIDES_KEY)
                .optJSONObject(keyId(keyLabel));
        return style == null ? fallback : style.optString(field, fallback);
    }

    public static int keyInteger(SharedPreferences preferences,
            String keyLabel, String field, int fallback) {
        JSONObject style = readObject(preferences, KEY_OVERRIDES_KEY)
                .optJSONObject(keyId(keyLabel));
        Object value = style == null ? null : style.opt(field);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    public static void clearClassOverride(SharedPreferences preferences, String keyClass) {
        if (preferences == null || !contains(CLASSES, keyClass)) return;
        JSONObject root = readObject(preferences, CLASS_STYLES_KEY);
        root.remove(keyClass);
        preferences.edit().putString(CLASS_STYLES_KEY, root.toString()).apply();
    }

    public static void clearKeyOverride(SharedPreferences preferences, String keyLabel) {
        if (preferences == null) return;
        JSONObject root = readObject(preferences, KEY_OVERRIDES_KEY);
        root.remove(keyId(keyLabel));
        preferences.edit().putString(KEY_OVERRIDES_KEY, root.toString()).apply();
    }

    public static String normalizeJson(String key, String encoded) {
        if (encoded == null || encoded.length() > MAX_ENCODED_LENGTH) return "{}";
        try {
            JSONObject input = new JSONObject(encoded);
            JSONObject output = new JSONObject();
            output.put("version", SCHEMA_VERSION);
            Iterator<String> keys = input.keys();
            while (keys.hasNext()) {
                String id = keys.next();
                if ("version".equals(id)) continue;
                if (CLASS_STYLES_KEY.equals(key) && !contains(CLASSES, id)) continue;
                if (KEY_OVERRIDES_KEY.equals(key)
                        && (!id.startsWith("key:") || id.length() > 32)) continue;
                JSONObject source = input.optJSONObject(id);
                if (source == null) continue;
                JSONObject clean = sanitizeStyle(source);
                if (clean.length() > 0) output.put(id, clean);
            }
            return output.toString();
        } catch (JSONException ignored) {
            return "{}";
        }
    }

    private static void setValue(SharedPreferences preferences, String storageKey,
            String target, String field, Object value, boolean classTarget) {
        if (preferences == null || target == null || field == null
                || !contains(STRING_FIELDS, field) && !contains(INTEGER_FIELDS, field)) return;
        if (classTarget && !contains(CLASSES, target)) return;
        JSONObject root = readObject(preferences, storageKey);
        JSONObject style = root.optJSONObject(target);
        if (style == null) style = new JSONObject();
        Object normalized = sanitizeValue(field, value);
        if (normalized == null) return;
        try {
            style.put(field, normalized);
            root.put(target, style);
            preferences.edit().putString(storageKey,
                    normalizeJson(storageKey, root.toString())).apply();
        } catch (JSONException ignored) { }
    }

    private static JSONObject readObject(SharedPreferences preferences, String key) {
        try {
            String encoded = preferences == null ? "{}" : preferences.getString(key, "{}");
            return new JSONObject(normalizeJson(key, encoded));
        } catch (JSONException | RuntimeException ignored) {
            return new JSONObject();
        }
    }

    private static JSONObject sanitizeStyle(JSONObject source) {
        JSONObject clean = new JSONObject();
        for (String field : STRING_FIELDS) {
            if (!source.has(field)) continue;
            Object value = sanitizeValue(field, source.opt(field));
            if (value != null) try { clean.put(field, value); }
            catch (JSONException ignored) { }
        }
        for (String field : INTEGER_FIELDS) {
            if (!source.has(field)) continue;
            Object value = sanitizeValue(field, source.opt(field));
            if (value != null) try { clean.put(field, value); }
            catch (JSONException ignored) { }
        }
        return clean;
    }

    private static Object sanitizeValue(String field, Object raw) {
        if (contains(STRING_FIELDS, field)) {
            if (!(raw instanceof String)) return null;
            String value = (String) raw;
            if ("fill".equals(field)) return choose(value, "theme", "theme", "accent", "function", "custom");
            if ("shape".equals(field)) return choose(value, "rounded", "rounded", "square", "pill");
            if ("borderColor".equals(field)) return choose(value, "theme", "theme", "accent", "muted", "custom");
            if ("labelColor".equals(field)) return choose(value, "theme", "theme", "accent", "muted", "custom");
            if ("labelWeight".equals(field)) return choose(value, "medium", "regular", "medium", "bold");
            if ("alignment".equals(field)) return choose(value, "center", "left", "center", "right");
            if ("font".equals(field)) return choose(value, "system", "system", "sans", "serif", "monospace");
            if ("pressAnimation".equals(field)) {
                return "off".equals(value) || SoulKeysInteractionMotion.isPressStyle(value)
                        ? value : null;
            }
            if ("pressColor".equals(field)) return choose(value, "accent", "accent", "muted", "custom");
            if ("fillColor".equals(field) || "borderCustomColor".equals(field)
                    || "labelCustomColor".equals(field) || "pressCustomColor".equals(field)) {
                return validColor(value) ? value.toUpperCase(Locale.ROOT) : null;
            }
            return null;
        }
        if (!(raw instanceof Number)) return null;
        int value = ((Number) raw).intValue();
        if ("radius".equals(field)) return clamp(value, 0, 24);
        if ("borderWidth".equals(field)) return clamp(value, 0, 4);
        if ("shadow".equals(field)) return clamp(value, 0, 12);
        if ("labelScale".equals(field)) return clamp(value, 60, 150);
        if ("fillOpacity".equals(field)) return clamp(value, 0, 100);
        if ("labelOpacity".equals(field)) return clamp(value, 0, 100);
        if ("paddingX".equals(field) || "paddingY".equals(field)) return clamp(value, 0, 12);
        if ("pressIntensity".equals(field)) return clamp(value, 0, 200);
        if ("pressSpeed".equals(field)) return clamp(value, 50, 200);
        return null;
    }

    private static String labelFor(Keyboard.Key key) {
        if (key == null) return "";
        CharSequence value = key.label != null ? key.label : key.text;
        return value == null ? "" : value.toString();
    }

    private static boolean isActionLabel(String label) {
        return "enter".equals(label) || "return".equals(label) || "done".equals(label)
                || "go".equals(label) || "send".equals(label) || "search".equals(label)
                || "delete".equals(label) || "backspace".equals(label)
                || "⌫".equals(label) || "↵".equals(label) || "⏎".equals(label);
    }

    private static boolean isUtilityLabel(String label) {
        return "esc".equals(label) || "escape".equals(label) || "tab".equals(label)
                || "ctrl".equals(label) || "control".equals(label) || "alt".equals(label)
                || "fn".equals(label) || "globe".equals(label) || "settings".equals(label)
                || "←".equals(label) || "→".equals(label) || "↑".equals(label)
                || "↓".equals(label);
    }

    private static int resolveColor(String mode, String custom, String theme, int fallback) {
        if ("accent".equals(mode)) return SoulKeysTheme.accent(theme);
        if ("muted".equals(mode)) return SoulKeysTheme.hint(theme, fallback);
        if ("custom".equals(mode)) return color(custom, fallback);
        return fallback;
    }

    private static int color(String value, int fallback) {
        try { return Color.parseColor(value); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static String string(JSONObject object, String key, String fallback, String... allowed) {
        String value = object.optString(key, fallback);
        if (allowed == null || allowed.length == 0) return value;
        for (String candidate : allowed) if (candidate.equals(value)) return candidate;
        return fallback;
    }

    private static int integer(JSONObject object, String key, int fallback, int min, int max) {
        Object raw = object.opt(key);
        return raw instanceof Number ? clamp(((Number) raw).intValue(), min, max) : fallback;
    }

    private static String choose(String value, String fallback, String... allowed) {
        for (String candidate : allowed) if (candidate.equals(value)) return candidate;
        return fallback;
    }

    private static boolean validColor(String value) {
        return value != null && value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?");
    }

    private static boolean contains(String[] values, String sought) {
        for (String value : values) if (value.equals(sought)) return true;
        return false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
