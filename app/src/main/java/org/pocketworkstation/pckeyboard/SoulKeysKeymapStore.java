package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Android preference and profile adapter for the pure SoulKeysKeymap resolver. */
public final class SoulKeysKeymapStore {
    public static final String PREFERENCES_KEY = "soulkeys_custom_keymap";
    public static final String PROFILE_MAP_KEY = "soulkeys_keymap_profiles";
    private static final int MAX_CUSTOM_BINDINGS = 64;

    private SoulKeysKeymapStore() {
    }

    private static String readString(SharedPreferences preferences, String key, String fallback) {
        if (preferences == null) return fallback;
        try {
            return preferences.getString(key, fallback);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static JSONObject readObject(String raw) {
        try {
            return new JSONObject(raw == null ? "{}" : raw);
        } catch (JSONException ignored) {
            return new JSONObject();
        }
    }

    private static Map<String, String> parseBindings(String raw) {
        JSONObject object = readObject(raw);
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        ArrayList<String> keys = new ArrayList<String>();
        Iterator<String> iterator = object.keys();
        while (iterator.hasNext()) keys.add(iterator.next());
        Collections.sort(keys);
        for (String key : keys) {
            if (result.size() >= MAX_CUSTOM_BINDINGS) break;
            String shortcut = SoulKeysKeymap.normalizeShortcut(key);
            String command = SoulKeysKeymap.normalizeCommand(object.optString(key, null));
            if (shortcut == null || command == null || result.containsKey(shortcut)) continue;
            if (SoulKeysKeymap.bindingConflict(result, shortcut) != null) continue;
            result.put(shortcut, command);
        }
        return result;
    }

    private static String encodeBindings(Map<String, String> bindings) {
        JSONObject object = new JSONObject();
        if (bindings != null) {
            for (Map.Entry<String, String> entry : bindings.entrySet()) {
                String key = SoulKeysKeymap.normalizeShortcut(entry.getKey());
                String command = SoulKeysKeymap.normalizeCommand(entry.getValue());
                if (key == null || command == null) continue;
                try {
                    object.put(key, command);
                } catch (JSONException ignored) {
                    // Keep valid entries if one malformed entry cannot be encoded.
                }
            }
        }
        return object.toString();
    }

    public static Map<String, String> customBindings(SharedPreferences preferences) {
        return parseBindings(readString(preferences, PREFERENCES_KEY, "{}"));
    }

    public static Map<String, String> effectiveBindings(
            SharedPreferences preferences, boolean emacsEnabled) {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        if (emacsEnabled) result.putAll(SoulKeysKeymap.defaultBindings());
        result.putAll(customBindings(preferences));
        return result;
    }

    public static String resolve(
            SharedPreferences preferences, boolean emacsEnabled, String shortcut) {
        return SoulKeysKeymap.resolve(emacsEnabled,
                preferences == null ? null : customBindings(preferences), shortcut);
    }

    public static boolean isPrefix(
            SharedPreferences preferences, boolean emacsEnabled, String shortcut) {
        return SoulKeysKeymap.isPrefix(emacsEnabled,
                preferences == null ? null : customBindings(preferences), shortcut);
    }

    public static boolean setBinding(
            SharedPreferences preferences, String shortcut, String command) {
        if (preferences == null || !SoulKeysKeymap.isValidBinding(shortcut, command)) return false;
        Map<String, String> bindings = customBindings(preferences);
        String key = SoulKeysKeymap.normalizeShortcut(shortcut);
        String value = SoulKeysKeymap.normalizeCommand(command);
        if (key == null || value == null) return false;
        if (!bindings.containsKey(key) && bindings.size() >= MAX_CUSTOM_BINDINGS) return false;
        if (SoulKeysKeymap.bindingConflict(bindings, key) != null) return false;
        bindings.put(key, value);
        preferences.edit().putString(PREFERENCES_KEY, encodeBindings(bindings)).apply();
        return true;
    }

    public static void removeBinding(SharedPreferences preferences, String shortcut) {
        if (preferences == null) return;
        String key = SoulKeysKeymap.normalizeShortcut(shortcut);
        if (key == null) return;
        Map<String, String> bindings = customBindings(preferences);
        bindings.remove(key);
        preferences.edit().putString(PREFERENCES_KEY, encodeBindings(bindings)).apply();
    }

    /** Restore the built-in Readline keymap by removing all user overrides. */
    public static void resetToPreset(SharedPreferences preferences) {
        if (preferences != null) preferences.edit().remove(PREFERENCES_KEY).apply();
    }

    /** Backwards-compatible alias for older settings screens and backups. */
    public static void reset(SharedPreferences preferences) {
        resetToPreset(preferences);
    }

    public static void sanitizePreferences(SharedPreferences preferences) {
        if (preferences == null) return;
        preferences.edit().putString(PREFERENCES_KEY,
                encodeBindings(customBindings(preferences))).apply();
    }

    private static JSONObject profileMap(SharedPreferences preferences) {
        return readObject(readString(preferences, PROFILE_MAP_KEY, "{}"));
    }

    public static void captureProfile(SharedPreferences preferences, String profileId) {
        if (preferences == null || profileId == null) return;
        JSONObject profiles = profileMap(preferences);
        JSONObject values = readObject(encodeBindings(customBindings(preferences)));
        try {
            profiles.put(profileId, values);
        } catch (JSONException ignored) {
            return;
        }
        preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }

    public static void copyProfile(SharedPreferences preferences,
            String sourceId, String targetId) {
        if (preferences == null || sourceId == null || targetId == null) return;
        JSONObject profiles = profileMap(preferences);
        JSONObject source = profiles.optJSONObject(sourceId);
        if (source == null) return;
        try {
            profiles.put(targetId, new JSONObject(source.toString()));
        } catch (JSONException ignored) {
            return;
        }
        preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }

    public static void applyProfile(SharedPreferences preferences, String profileId) {
        if (preferences == null || profileId == null) return;
        JSONObject values = profileMap(preferences).optJSONObject(profileId);
        Map<String, String> bindings = new LinkedHashMap<String, String>();
        if (values != null) bindings.putAll(parseBindings(values.toString()));
        preferences.edit().putString(PREFERENCES_KEY, encodeBindings(bindings)).apply();
    }

    public static void deleteProfile(SharedPreferences preferences, String profileId) {
        if (preferences == null || profileId == null) return;
        JSONObject profiles = profileMap(preferences);
        profiles.remove(profileId);
        preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }
}
