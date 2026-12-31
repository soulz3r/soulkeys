package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Local, validated persistence for named SoulKeys configuration snapshots. */
public final class SoulKeysProfileStore {
    private static final String PROFILES_KEY = "soulkeys_saved_profiles";
    private static final String ACTIVE_KEY = "soulkeys_active_profile";

    private SoulKeysProfileStore() {
    }

    public static List<SoulKeysProfile> list(SharedPreferences preferences) {
        ArrayList<SoulKeysProfile> profiles = new ArrayList<SoulKeysProfile>();
        if (preferences == null) return profiles;
        String encoded;
        try {
            encoded = preferences.getString(PROFILES_KEY, "[]");
        } catch (ClassCastException error) {
            return profiles;
        }
        try {
            JSONArray array = new JSONArray(encoded);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                HashMap<String, String> values = new HashMap<String, String>();
                Iterator<String> keys = object.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    Object value = object.opt(key);
                    if (value != null && value != JSONObject.NULL) {
                        values.put(key, String.valueOf(value));
                    }
                }
                try {
                    profiles.add(SoulKeysProfile.fromMap(values));
                } catch (RuntimeException ignored) {
                    // Skip corrupt snapshots without making other profiles unavailable.
                }
            }
        } catch (JSONException ignored) {
            // A malformed collection is treated as an empty local profile list.
        }
        return profiles;
    }

    public static String activeId(SharedPreferences preferences) {
        if (preferences == null) return "";
        try {
            return preferences.getString(ACTIVE_KEY, "");
        } catch (ClassCastException error) {
            return "";
        }
    }

    public static String createId(String name, SharedPreferences preferences) {
        StringBuilder slug = new StringBuilder();
        String source = name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
        boolean separator = false;
        for (int i = 0; i < source.length(); i++) {
            char ch = source.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                slug.append(ch);
                separator = false;
            } else if (!separator && slug.length() > 0) {
                slug.append('-');
                separator = true;
            }
        }
        while (slug.length() > 0 && slug.charAt(slug.length() - 1) == '-') {
            slug.deleteCharAt(slug.length() - 1);
        }
        if (slug.length() == 0) slug.append("profile");
        String base = slug.toString();
        String candidate = base;
        int suffix = 2;
        while (containsId(list(preferences), candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private static boolean containsId(List<SoulKeysProfile> profiles, String id) {
        for (SoulKeysProfile profile : profiles) {
            if (profile.getId().equals(id)) return true;
        }
        return false;
    }

    private static int readHeight(SharedPreferences preferences, String key) {
        try {
            String value = preferences.getString(key, "30").replace("%", "").trim();
            return Integer.parseInt(value);
        } catch (RuntimeException ignored) {
            return 30;
        }
    }

    public static SoulKeysProfile capture(
            SharedPreferences preferences, String id, String name) {
        SoulKeysModes.KeyboardLayout layout =
                SoulKeysPreferences.getKeyboardLayout(preferences);
        SoulKeysModes.EditorEngine engine =
                SoulKeysPreferences.getEditorEngine(preferences);
        return new SoulKeysProfile(
                id, name, layout, engine,
                readHeight(preferences, "settings_height_portrait"),
                readHeight(preferences, "settings_height_landscape"),
                preferences.getString("soulkeys_theme", "phosphor"),
                preferences.getInt("soulkeys_key_radius", 10),
                preferences.getInt("soulkeys_key_gap", 2),
                preferences.getString("soulkeys_shift_animation", "morph"),
                preferences.getString("soulkeys_fn_animation", "morph"),
                preferences.getString("soulkeys_press_animation", "spring"),
                preferences.getString("soulkeys_popup_animation", "bounce"),
                preferences.getString("soulkeys_sound_pack", "akko-lavenders"),
                preferences.getInt("soulkeys_sound_volume", 65),
                preferences.getBoolean("sound_on", false),
                preferences.getBoolean("vibrate_on", false),
                preferences.getBoolean("soulkeys_preview_enabled", true),
                preferences.getInt("soulkeys_key_label_scale", 100),
                preferences.getInt("soulkeys_key_border_width", 0),
                preferences.getInt("soulkeys_function_key_tint", 100),
                preferences.getInt("soulkeys_motion_speed", 100),
                preferences.getBoolean("soulkeys_reduce_motion", false),
                preferences.getInt("soulkeys_haptic_strength", 65),
                preferences.getInt("soulkeys_haptic_duration", 18),
                preferences.getInt("soulkeys_preview_size", 26),
                preferences.getInt("soulkeys_preview_duration", 180),
                preferences.getString("soulkeys_key_font", "system"),
                preferences.getInt("soulkeys_shift_speed", 100),
                preferences.getInt("soulkeys_fn_speed", 100),
                preferences.getInt("soulkeys_press_speed", 100),
                preferences.getInt("soulkeys_popup_speed", 100),
                preferences.getInt("soulkeys_press_intensity", 100));
    }


    private static JSONObject modeLineProfiles(SharedPreferences preferences) {
        try {
            return new JSONObject(preferences.getString(
                    SoulKeysModeLineConfig.PROFILE_MAP_KEY, "{}"));
        } catch (Exception ignored) {
            return new JSONObject();
        }
    }

    private static JSONObject currentModeLineProfile(SharedPreferences preferences)
            throws JSONException {
        String presetId = preferences.getString(
                SoulKeysModeLinePresets.PRESET_KEY, "neovim");
        SoulKeysModeLinePresets.Preset presetDefaults =
                SoulKeysModeLinePresets.find(presetId);
        if (presetDefaults == null) {
            presetDefaults = SoulKeysModeLinePresets.find("neovim");
        }
        String visible = preferences.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = preferences.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_DENSITY);
        boolean hasSections = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0)
                >= SoulKeysModeLineConfig.SECTION_CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        SoulKeysModeLineConfig config = hasSections
                ? SoulKeysModeLineConfig.fromSectionStorage(
                        preferences.getString(SoulKeysModeLineConfig.LEFT_KEY,
                                SoulKeysModeLineConfig.DEFAULT_LEFT),
                        preferences.getString(SoulKeysModeLineConfig.CENTER_KEY,
                                SoulKeysModeLineConfig.DEFAULT_CENTER),
                        preferences.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                                SoulKeysModeLineConfig.DEFAULT_RIGHT),
                        visible, density,
                        preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                                SoulKeysModeLineConfig.DEFAULT_ALIGNMENT))
                : SoulKeysModeLineConfig.fromStorage(
                        preferences.getString(SoulKeysModeLineConfig.ORDER_KEY,
                                SoulKeysModeLineConfig.DEFAULT_ORDER),
                        visible, density,
                        preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                                SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        JSONObject value = new JSONObject();
        value.put("sectionVersion", SoulKeysModeLineConfig.CONFIG_VERSION);
        value.put("left", config.leftStorage());
        value.put("center", config.centerStorage());
        value.put("right", config.rightStorage());
        value.put("order", config.orderStorage());
        value.put("visible", config.visibilityStorage());
        value.put("density", config.density());
        value.put("alignment", config.alignment());
        value.put("preset", presetId);
        value.put("width", preferences.getInt(
                SoulKeysModeLinePresets.WIDTH_KEY, presetDefaults.width));
        value.put("height", preferences.getInt(
                SoulKeysModeLinePresets.HEIGHT_KEY, presetDefaults.height));
        value.put("rowHeightScale", preferences.getInt(
                SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
                presetDefaults.rowHeightScale));
        value.put("palette", preferences.getString(
                SoulKeysModeLinePresets.PALETTE_KEY, presetDefaults.palette));
        value.put("shape", preferences.getString(
                SoulKeysModeLinePresets.SHAPE_KEY, presetDefaults.shape));
        value.put("typeface", preferences.getString(
                SoulKeysModeLinePresets.TYPEFACE_KEY, presetDefaults.typeface));
        value.put("surface", preferences.getString(
                SoulKeysModeLinePresets.SURFACE_KEY, presetDefaults.surface));
        value.put("gap", preferences.getInt(
                SoulKeysModeLinePresets.GAP_KEY, presetDefaults.gap));
        value.put("radius", preferences.getInt(
                SoulKeysModeLinePresets.RADIUS_KEY, presetDefaults.radius));
        value.put("opacity", preferences.getInt(
                SoulKeysModeLinePresets.OPACITY_KEY, presetDefaults.opacity));
        value.put("textScale", preferences.getInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100));
        value.put("border", preferences.getInt(SoulKeysModeLinePresets.BORDER_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH));
        value.put("borderScope", preferences.getString(
                SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE));
        value.put("borderOpacity", preferences.getInt(
                SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY));
        value.put("borderInset", preferences.getInt(
                SoulKeysModeLinePresets.BORDER_INSET_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_INSET));
        value.put("borderRadius", preferences.getInt(
                SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS));
        value.put("borderColor", preferences.getString(
                SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR));
        value.put("rightGap", preferences.getInt(SoulKeysModeLinePresets.RIGHT_GAP_KEY, 0));
        value.put("rightInset", preferences.getInt(SoulKeysModeLinePresets.RIGHT_INSET_KEY, 0));
        value.put("rightPositionFormat", preferences.getString(
                SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY, "column-only"));
        value.put("rightLanguageStyle", preferences.getString(
                SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY, "globe-code"));
        value.put("rightGlobeScale", preferences.getInt(
                SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY, 100));
        value.put("rightDivider", preferences.getBoolean(
                SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY, false));
        value.put("style", preferences.getString(SoulKeysModeLinePresets.STYLE_KEY, "glass"));
        value.put("accent", preferences.getString("soulkeys_mode_line_accent", "theme"));
        value.put("animationSpeed", preferences.getInt(
                SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100));
        value.put("animation", preferences.getString(SoulKeysModeLinePresets.ANIMATION_KEY, presetDefaults.animation));
        value.put("customText", preferences.getString(
                SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, ""));
        value.put("suggestionsEnabled", preferences.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY, true));
        value.put("suggestionsSource", preferences.getString(
                SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY, "contextual"));
        value.put("suggestionsLearn", preferences.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY, false));
        JSONObject componentSettings = new JSONObject();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (!entry.getKey().startsWith("soulkeys_mode_line_component_")) continue;
            Object setting = entry.getValue();
            if (setting instanceof String || setting instanceof Integer
                    || setting instanceof Boolean) {
                componentSettings.put(entry.getKey(), setting);
            }
        }
        value.put("componentSettings", componentSettings);
        value.put("actions", SoulKeysModeLineActions.normalizeStorage(
                preferences.getString(SoulKeysModeLineActions.STORAGE_KEY, "")));
        return value;
    }

    private static void writeModeLineProfiles(
            SharedPreferences preferences, JSONObject profiles) {
        preferences.edit().putString(
                SoulKeysModeLineConfig.PROFILE_MAP_KEY, profiles.toString()).apply();
    }

    private static void captureModeLineProfileIfMissing(
            SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        JSONObject profiles = modeLineProfiles(preferences);
        if (profiles.has(id)) return;
        try {
            profiles.put(id, currentModeLineProfile(preferences));
            writeModeLineProfiles(preferences, profiles);
        } catch (JSONException ignored) { }
    }

    public static void captureModeLineProfile(SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        JSONObject profiles = modeLineProfiles(preferences);
        try {
            profiles.put(id, currentModeLineProfile(preferences));
            writeModeLineProfiles(preferences, profiles);
        } catch (JSONException ignored) { }
    }

    public static void copyModeLineProfile(
            SharedPreferences preferences, String sourceId, String targetId) {
        if (preferences == null || sourceId == null || targetId == null) return;
        JSONObject profiles = modeLineProfiles(preferences);
        JSONObject source = profiles.optJSONObject(sourceId);
        try {
            profiles.put(targetId, source == null
                    ? currentModeLineProfile(preferences)
                    : new JSONObject(source.toString()));
            writeModeLineProfiles(preferences, profiles);
        } catch (JSONException ignored) { }
    }

    private static void applyModeLineProfile(SharedPreferences preferences, String id) {
        if (preferences == null) return;
        JSONObject profiles = modeLineProfiles(preferences);
        JSONObject value = profiles.optJSONObject(id);
        String order = value == null ? SoulKeysModeLineConfig.DEFAULT_ORDER
                : value.optString("order", SoulKeysModeLineConfig.DEFAULT_ORDER);
        String visible = value == null ? SoulKeysModeLineConfig.DEFAULT_VISIBLE
                : value.optString("visible", SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = value == null ? SoulKeysModeLineConfig.DEFAULT_DENSITY
                : value.optInt("density", SoulKeysModeLineConfig.DEFAULT_DENSITY);
        int alignment = value == null ? SoulKeysModeLineConfig.DEFAULT_ALIGNMENT
                : value.optInt("alignment", SoulKeysModeLineConfig.DEFAULT_ALIGNMENT);
        String preset = value == null ? "neovim" : value.optString("preset", "neovim");
        SoulKeysModeLinePresets.Preset presetDefaults =
                SoulKeysModeLinePresets.find(preset);
        if (presetDefaults == null) {
            presetDefaults = SoulKeysModeLinePresets.find("neovim");
        }
        int width = value == null ? presetDefaults.width
                : value.optInt("width", presetDefaults.width);
        int height = value == null ? presetDefaults.height
                : value.optInt("height", presetDefaults.height);
        int rowHeightScale = value == null
                ? presetDefaults.rowHeightScale
                : value.optInt("rowHeightScale", presetDefaults.rowHeightScale);
        String palette = value == null ? presetDefaults.palette
                : value.optString("palette", presetDefaults.palette);
        String shape = value == null ? presetDefaults.shape
                : value.optString("shape", presetDefaults.shape);
        String typeface = value == null ? presetDefaults.typeface
                : value.optString("typeface", presetDefaults.typeface);
        String surface = value == null ? presetDefaults.surface
                : value.optString("surface", presetDefaults.surface);
        int gap = value == null ? presetDefaults.gap : value.optInt("gap", presetDefaults.gap);
        int radius = value == null ? presetDefaults.radius : value.optInt("radius", presetDefaults.radius);
        int opacity = value == null ? presetDefaults.opacity : value.optInt("opacity", presetDefaults.opacity);
        int textScale = value == null ? 100 : value.optInt("textScale", 100);
        int border = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH
                : value.optInt("border", SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH);
        String borderScope = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE
                : value.optString("borderScope", "none");
        int borderOpacity = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY
                : value.optInt("borderOpacity", SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY);
        int borderInset = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_INSET
                : value.optInt("borderInset", SoulKeysModeLinePresets.DEFAULT_BORDER_INSET);
        int borderRadius = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS
                : value.optInt("borderRadius", SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS);
        String borderColor = value == null ? SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR
                : value.optString("borderColor", SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR);
        if (value != null && !value.has("borderScope")) {
            if (!"custom".equals(preset)) {
                border = SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH;
                borderScope = SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE;
                borderOpacity = SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY;
                borderInset = SoulKeysModeLinePresets.DEFAULT_BORDER_INSET;
                borderRadius = SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS;
                borderColor = SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR;
            } else {
                border = 0;
                borderScope = "none";
            }
        }
        if (!"row".equals(borderScope) && !"components".equals(borderScope)
                && !"none".equals(borderScope)) {
            borderScope = SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE;
        }
        if (!"accent".equals(borderColor) && !"muted".equals(borderColor)
                && !"text".equals(borderColor)) {
            borderColor = SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR;
        }
        if (value != null && !"custom".equals(preset)
                && "none".equals(borderScope) && border == 0) {
            border = SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH;
            borderScope = SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE;
            borderOpacity = SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY;
            borderInset = SoulKeysModeLinePresets.DEFAULT_BORDER_INSET;
            borderRadius = SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS;
            borderColor = SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR;
        }
        int rightGap = value == null ? 0 : value.optInt("rightGap", 0);
        int rightInset = value == null ? 0 : value.optInt("rightInset", 0);
        int storedSectionVersion = value == null ? SoulKeysModeLineConfig.CONFIG_VERSION
                : value.optInt("sectionVersion", 0);
        SoulKeysModeLineProfileMigration.Result migration =
                SoulKeysModeLineProfileMigration.migrate(
                        visible,
                        value != null && value.has("rightPositionFormat")
                                && !value.isNull("rightPositionFormat"),
                        value == null ? null : value.optString("rightPositionFormat", null),
                        value != null && value.has("rightLanguageStyle")
                                && !value.isNull("rightLanguageStyle"),
                        value == null ? null : value.optString("rightLanguageStyle", null),
                        storedSectionVersion, SoulKeysModeLineConfig.CONFIG_VERSION);
        visible = migration.visible;
        String rightPositionFormat = migration.rightPositionFormat;
        String rightLanguageStyle = migration.rightLanguageStyle;
        if (value != null && migration.sectionVersion != storedSectionVersion) {
            try {
                value.put("visible", visible);
                value.put("rightPositionFormat", rightPositionFormat);
                value.put("rightLanguageStyle", rightLanguageStyle);
                value.put("sectionVersion", migration.sectionVersion);
                profiles.put(id, value);
                writeModeLineProfiles(preferences, profiles);
            } catch (JSONException ignored) { }
        }
        if (!"line-column".equals(rightPositionFormat)
                && !"compact".equals(rightPositionFormat)
                && !"short".equals(rightPositionFormat)
                && !"line-only".equals(rightPositionFormat)
                && !"column-only".equals(rightPositionFormat)) {
            rightPositionFormat = "column-only";
        }
        if (!"code-globe".equals(rightLanguageStyle)
                && !"globe-code".equals(rightLanguageStyle)
                && !"globe".equals(rightLanguageStyle)
                && !"code".equals(rightLanguageStyle)) rightLanguageStyle = "globe-code";
        int rightGlobeScale = value == null ? 100 : value.optInt("rightGlobeScale", 100);
        boolean rightDivider = value != null && value.optBoolean("rightDivider", false);
        JSONObject componentSettings = value == null ? null
                : value.optJSONObject("componentSettings");
        String style = value == null ? "flat" : value.optString("style", "flat");
        String accent = value == null ? "theme" : value.optString("accent", "theme");
        if (!"theme".equals(accent) && !accent.matches("#[0-9A-Fa-f]{6}")) accent = "theme";
        int animationSpeed = value == null ? 100 : value.optInt("animationSpeed", 100);
        if (!"flat".equals(style) && !"glass".equals(style)
                && !"solid".equals(style) && !"outline".equals(style)) {
            style = "flat";
        }
        String animation = value == null ? presetDefaults.animation
                : value.optString("animation", presetDefaults.animation);
        String customText = value == null ? ""
                : value.optString("customText", "");
        boolean suggestionsEnabled = value == null
                || value.optBoolean("suggestionsEnabled", true);
        boolean suggestionsLearn = value != null
                && value.optBoolean("suggestionsLearn", false);
        String suggestionsSource = value == null ? "contextual"
                : value.optString("suggestionsSource", "contextual");
        if (!"contextual".equals(suggestionsSource)
                && !"words".equals(suggestionsSource)
                && !"commands".equals(suggestionsSource)) suggestionsSource = "contextual";
        String actions = value == null ? ""
                : value.optString("actions", "");
        boolean legacyDefaultPreset = "neovim".equals(preset)
                || "phosphor".equals(preset);
        boolean legacyDefaultVisibility = "mode,status,position".equals(visible)
                || "brand,mode,status,detail,suggestions,position,language".equals(visible)
                || "mode,status,prefix,search,selection,suggestions,position,language"
                        .equals(visible);
        if (legacyDefaultPreset && legacyDefaultVisibility) {
            visible = SoulKeysModeLineConfig.DEFAULT_VISIBLE;
        }
        String left = value == null ? null : value.optString("left", null);
        String center = value == null ? null : value.optString("center", null);
        String right = value == null ? null : value.optString("right", null);
        boolean hasSections = value != null
                && value.optInt("sectionVersion", 0)
                        >= SoulKeysModeLineConfig.SECTION_CONFIG_VERSION
                && left != null && center != null && right != null;
        boolean legacyDefaultSections = hasSections
                && legacyDefaultPreset && legacyDefaultVisibility
                && "mode,status,engine,layout,detail,selection,modifiers,custom,brand".equals(left)
                && "prefix,search,suggestions".equals(center)
                && SoulKeysModeLineConfig.DEFAULT_RIGHT.equals(right);
        if (legacyDefaultSections) {
            left = SoulKeysModeLineConfig.DEFAULT_LEFT;
            center = SoulKeysModeLineConfig.DEFAULT_CENTER;
            right = SoulKeysModeLineConfig.DEFAULT_RIGHT;
            order = SoulKeysModeLineConfig.DEFAULT_ORDER;
            visible = SoulKeysModeLineConfig.DEFAULT_VISIBLE;
        } else if (legacyDefaultPreset && legacyDefaultVisibility
                && "mode,status,engine,layout,detail,selection,search,prefix,modifiers,suggestions,position,custom,brand,language"
                        .equals(order)) {
            order = SoulKeysModeLineConfig.DEFAULT_ORDER;
            visible = SoulKeysModeLineConfig.DEFAULT_VISIBLE;
        }
        SoulKeysModeLineConfig config = hasSections
                ? SoulKeysModeLineConfig.fromSectionStorage(
                        left, center, right, visible, density, alignment)
                : SoulKeysModeLineConfig.fromStorage(order, visible, density, alignment);
        SharedPreferences.Editor editor = preferences.edit()
                .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                .putInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
                        SoulKeysModeLineConfig.CONFIG_VERSION)
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, config.alignment())
                .putString(SoulKeysModeLinePresets.PRESET_KEY, preset)
                .putInt(SoulKeysModeLinePresets.WIDTH_KEY, Math.max(60, Math.min(100, width)))
                .putInt(SoulKeysModeLinePresets.HEIGHT_KEY, Math.max(16, Math.min(42, height)))
                .putInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
                        Math.max(100, Math.min(180, rowHeightScale)))
                .putString(SoulKeysModeLinePresets.PALETTE_KEY, palette)
                .putString(SoulKeysModeLinePresets.SHAPE_KEY, shape)
                .putString(SoulKeysModeLinePresets.TYPEFACE_KEY, typeface)
                .putString(SoulKeysModeLinePresets.SURFACE_KEY, surface)
                .putInt(SoulKeysModeLinePresets.GAP_KEY, Math.max(0, Math.min(14, gap)))
                .putInt(SoulKeysModeLinePresets.RADIUS_KEY, Math.max(0, Math.min(16, radius)))
                .putInt(SoulKeysModeLinePresets.OPACITY_KEY, Math.max(20, Math.min(100, opacity)))
                .putInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, Math.max(75, Math.min(140, textScale)))
                .putInt(SoulKeysModeLinePresets.BORDER_KEY, Math.max(0, Math.min(3, border)))
                .putString(SoulKeysModeLinePresets.STYLE_KEY, style)
                .putString("soulkeys_mode_line_accent", accent)
                .putInt(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY,
                        Math.max(50, Math.min(150, animationSpeed)))
                .putString(SoulKeysModeLinePresets.ANIMATION_KEY, animation)
                .putString(SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, customText)
                .putInt(SoulKeysModeLinePresets.BORDER_KEY, Math.max(0, Math.min(3, border)))
                .putString(SoulKeysModeLinePresets.BORDER_SCOPE_KEY, borderScope)
                .putInt(SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                        Math.max(10, Math.min(100, borderOpacity)))
                .putInt(SoulKeysModeLinePresets.BORDER_INSET_KEY,
                        Math.max(0, Math.min(8, borderInset)))
                .putInt(SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                        Math.max(0, Math.min(16, borderRadius)))
                .putString(SoulKeysModeLinePresets.BORDER_COLOR_KEY, borderColor)
                .putInt(SoulKeysModeLinePresets.RIGHT_GAP_KEY,
                        Math.max(0, Math.min(14, rightGap)))
                .putInt(SoulKeysModeLinePresets.RIGHT_INSET_KEY,
                        Math.max(0, Math.min(24, rightInset)))
                .putString(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY,
                        rightPositionFormat)
                .putString(SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY,
                        rightLanguageStyle)
                .putInt(SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY,
                        Math.max(70, Math.min(140, rightGlobeScale)))
                .putBoolean(SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY, rightDivider)
                .putString(SoulKeysModeLineActions.STORAGE_KEY,
                        SoulKeysModeLineActions.normalizeStorage(actions))
                .putBoolean(SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY, suggestionsEnabled)
                .putString(SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY, suggestionsSource)
                .putBoolean(SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY, suggestionsLearn);
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith("soulkeys_mode_line_component_")) editor.remove(key);
        }
        if (componentSettings != null) {
            for (SoulKeysModeLine.ComponentId component : SoulKeysModeLine.ComponentId.values()) {
                String prefix = SoulKeysModeLinePresets.componentKey(component, "");
                for (String setting : new String[] {"label", "scale", "padding", "color", "weight", "shape", "fill",
                        "radius", "gap", "border", "borderColor", "fillColor",
                        "textColor", "borderColorValue", "inactiveOpacity"}) {
                    String key = prefix + setting;
                    if (!componentSettings.has(key) || componentSettings.isNull(key)) continue;
                    Object settingValue = componentSettings.opt(key);
                    if ("scale".equals(setting) || "padding".equals(setting)
                            || "radius".equals(setting) || "gap".equals(setting)
                            || "border".equals(setting) || "inactiveOpacity".equals(setting)) {
                        if (settingValue instanceof Number) {
                            int number = ((Number) settingValue).intValue();
                            if ("scale".equals(setting)) number = Math.max(75, Math.min(140, number));
                            else if ("padding".equals(setting)) number = Math.max(0, Math.min(12, number));
                            else if ("radius".equals(setting)) number = Math.max(0, Math.min(14, number));
                            else if ("gap".equals(setting)) number = Math.max(0, Math.min(8, number));
                            else if ("inactiveOpacity".equals(setting)) number = Math.max(0, Math.min(100, number));
                            else number = Math.max(0, Math.min(3, number));
                            editor.putInt(key, number);
                        }
                    } else if (settingValue instanceof String) {
                        editor.putString(key, (String) settingValue);
                    }
                }
            }
        }
        editor.apply();
    }

    private static void deleteModeLineProfile(SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        JSONObject profiles = modeLineProfiles(preferences);
        profiles.remove(id);
        writeModeLineProfiles(preferences, profiles);
    }

    public static void save(SharedPreferences preferences, SoulKeysProfile profile) {
        if (preferences == null || profile == null) return;
        ArrayList<SoulKeysProfile> profiles =
                new ArrayList<SoulKeysProfile>(list(preferences));
        for (int i = profiles.size() - 1; i >= 0; i--) {
            if (profiles.get(i).getId().equals(profile.getId())) profiles.remove(i);
        }
        profiles.add(profile);
        JSONArray array = new JSONArray();
        for (SoulKeysProfile item : profiles) {
            JSONObject object = new JSONObject();
            try {
                for (Map.Entry<String, String> entry : item.toMap().entrySet()) {
                    object.put(entry.getKey(), entry.getValue());
                }
                array.put(object);
            } catch (JSONException ignored) {
                // A validated profile should always serialize, but skip one bad snapshot.
            }
        }
        preferences.edit().putString(PROFILES_KEY, array.toString()).apply();
        captureModeLineProfileIfMissing(preferences, profile.getId());
        SoulKeysPreviewSettings.captureProfile(preferences, profile.getId());
        SoulKeysKeyboardSettings.captureProfile(preferences, profile.getId());
        SoulKeysKeymapStore.captureProfile(preferences, profile.getId());
    }

    public static void delete(SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        ArrayList<SoulKeysProfile> profiles =
                new ArrayList<SoulKeysProfile>(list(preferences));
        for (int i = profiles.size() - 1; i >= 0; i--) {
            if (profiles.get(i).getId().equals(id)) profiles.remove(i);
        }
        JSONArray array = new JSONArray();
        for (SoulKeysProfile item : profiles) {
            JSONObject object = new JSONObject();
            try {
                for (Map.Entry<String, String> entry : item.toMap().entrySet()) {
                    object.put(entry.getKey(), entry.getValue());
                }
                array.put(object);
            } catch (JSONException ignored) {
                // Keep valid entries even if an unexpected serialization error occurs.
            }
        }
        SharedPreferences.Editor editor = preferences.edit()
                .putString(PROFILES_KEY, array.toString());
        if (id.equals(activeId(preferences))) editor.remove(ACTIVE_KEY);
        editor.apply();
        SoulKeysPreviewSettings.deleteProfile(preferences, id);
        SoulKeysKeyboardSettings.deleteProfile(preferences, id);
        SoulKeysKeymapStore.deleteProfile(preferences, id);
        deleteModeLineProfile(preferences, id);
    }

    public static void apply(SharedPreferences preferences, SoulKeysProfile profile) {
        if (preferences == null || profile == null) return;
        preferences.edit()
                .putString(SoulKeysPreferences.KEYBOARD_LAYOUT, profile.getLayout().storageValue())
                .putString(SoulKeysPreferences.EDITOR_ENGINE, profile.getEditorEngine().storageValue())
                .putString(SoulKeysPreferences.LEGACY_EDITOR_MODE,
                        profile.getEditorEngine().legacyPreferenceValue())
                .putString("settings_height_portrait",
                        Integer.toString(profile.getKeyboardHeightPortraitPercent()))
                .putString("settings_height_landscape",
                        Integer.toString(profile.getKeyboardHeightLandscapePercent()))
                .putString("soulkeys_theme", profile.getTheme())
                .putInt("soulkeys_key_radius", profile.getKeyRadius())
                .putInt("soulkeys_key_gap", profile.getKeyGap())
                .putInt("soulkeys_key_label_scale", profile.getKeyLabelScale())
                .putInt("soulkeys_key_border_width", profile.getKeyBorderWidth())
                .putInt("soulkeys_function_key_tint", profile.getFunctionKeyTint())
                .putInt("soulkeys_motion_speed", profile.getMotionSpeed())
                .putBoolean("soulkeys_reduce_motion", profile.isReduceMotion())
                .putInt("soulkeys_haptic_strength", profile.getHapticStrength())
                .putInt("soulkeys_haptic_duration", profile.getHapticDuration())
                .putInt("soulkeys_preview_size", profile.getPreviewSize())
                .putInt("soulkeys_preview_duration", profile.getPreviewDuration())
                .putString("soulkeys_key_font", profile.getKeyFont())
                .putInt("soulkeys_shift_speed", profile.getShiftSpeed())
                .putInt("soulkeys_fn_speed", profile.getFnSpeed())
                .putInt("soulkeys_press_speed", profile.getPressSpeed())
                .putInt("soulkeys_press_intensity", profile.getPressIntensity())
                .putInt("soulkeys_popup_speed", profile.getPopupSpeed())
                .putString("soulkeys_shift_animation", profile.getShiftAnimation())
                .putString("soulkeys_fn_animation", profile.getFnAnimation())
                .putString("soulkeys_press_animation", profile.getPressAnimation())
                .putString("soulkeys_popup_animation", profile.getPreviewAnimation())
                .putString("soulkeys_sound_pack", profile.getSoundPack())
                .putInt("soulkeys_sound_volume", profile.getSoundVolume())
                .putBoolean("sound_on", profile.isSoundEnabled())
                .putBoolean("vibrate_on", profile.isHapticsEnabled())
                .putBoolean("soulkeys_preview_enabled", profile.isPreviewEnabled())
                .putString(ACTIVE_KEY, profile.getId())
                .apply();
        SoulKeysPreviewSettings.applyProfile(preferences, profile.getId());
        SoulKeysKeyboardSettings.applyProfile(preferences, profile.getId());
        SoulKeysKeymapStore.applyProfile(preferences, profile.getId());
        applyModeLineProfile(preferences, profile.getId());
    }
}
