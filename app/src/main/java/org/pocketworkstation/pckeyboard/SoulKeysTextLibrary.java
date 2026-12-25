package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Explicitly user-managed local snippets, text macros and clipboard shelf entries. */
public final class SoulKeysTextLibrary {
    public static final String SNIPPETS = "snippets";
    public static final String MACROS = "macros";
    public static final String CLIPS = "clips";

    public static final class Entry {
        public final String id;
        public final String name;
        public final String text;

        Entry(String id, String name, String text) {
            this.id = id;
            this.name = name;
            this.text = text;
        }
    }

    private SoulKeysTextLibrary() {
    }

    private static String preferenceKey(String kind) {
        if (MACROS.equals(kind)) return "soulkeys_text_macros";
        if (CLIPS.equals(kind)) return "soulkeys_clipboard_shelf";
        return "soulkeys_text_snippets";
    }

    public static List<Entry> list(SharedPreferences preferences, String kind) {
        ArrayList<Entry> entries = new ArrayList<Entry>();
        if (preferences == null) return entries;
        try {
            JSONArray values = new JSONArray(
                    preferences.getString(preferenceKey(kind), "[]"));
            for (int i = 0; i < values.length(); i++) {
                JSONObject value = values.optJSONObject(i);
                if (value == null) continue;
                String id = value.optString("id", "");
                String name = value.optString("name", "");
                String text = value.optString("text", "");
                if (!id.isEmpty() && !name.isEmpty() && !text.isEmpty()) {
                    entries.add(new Entry(id, name, text));
                }
            }
        } catch (JSONException | ClassCastException ignored) {
            // Treat a corrupt local list as empty.
        }
        return entries;
    }

    public static void save(SharedPreferences preferences, String kind,
            String id, String name, String text) {
        if (preferences == null || name == null || name.trim().isEmpty()
                || text == null || text.trim().isEmpty()) return;
        ArrayList<Entry> entries =
                new ArrayList<Entry>(list(preferences, kind));
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).id.equals(id)) entries.remove(i);
        }
        entries.add(0, new Entry(id, name.trim(), text));
        while (entries.size() > 30) entries.remove(entries.size() - 1);
        write(preferences, kind, entries);
    }

    public static void delete(SharedPreferences preferences, String kind, String id) {
        ArrayList<Entry> entries =
                new ArrayList<Entry>(list(preferences, kind));
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).id.equals(id)) entries.remove(i);
        }
        write(preferences, kind, entries);
    }

    private static void write(SharedPreferences preferences, String kind, List<Entry> entries) {
        JSONArray array = new JSONArray();
        for (Entry entry : entries) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", entry.id);
                object.put("name", entry.name);
                object.put("text", entry.text);
                array.put(object);
            } catch (JSONException ignored) {
                // Continue serializing the remaining entries.
            }
        }
        preferences.edit().putString(preferenceKey(kind), array.toString()).apply();
    }
}
