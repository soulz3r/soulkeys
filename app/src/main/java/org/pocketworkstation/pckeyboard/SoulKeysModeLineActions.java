package org.pocketworkstation.pckeyboard;

import java.util.EnumMap;
import java.util.Map;

/** Stable per-component tap actions for the customizable seventh-row mode line. */
public final class SoulKeysModeLineActions {
    public static final String STORAGE_KEY = "soulkeys_mode_line_actions";

    public enum Action {
        NONE("none", "No action"),
        OPEN_HOME("open_home", "Open SoulKeys home"),
        SWITCH_EDITOR_ENGINE("switch_engine", "Switch editing engine (Standard / Terminal)"),
        OPEN_KEYBOARD_SETTINGS("open_keyboard_settings", "Open keyboard settings"),
        OPEN_LAYOUT_SETTINGS("open_layout_settings", "Open layout settings"),
        OPEN_ENGINE_SETTINGS("open_engine_settings", "Open editing behaviour settings"),
        OPEN_MODE_LINE_SETTINGS("open_mode_line_settings", "Open mode-line settings"),
        OPEN_APPEARANCE_SETTINGS("open_appearance_settings", "Open appearance settings"),
        TOGGLE_LAYOUT("toggle_layout", "Switch keyboard layout (Standard / Terminal)"),
        OPEN_KEYBOARD_PICKER("open_keyboard_picker", "Open Android keyboard picker");

        public final String id;
        public final String label;

        Action(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public static Action fromStorage(String value) {
            if (value == null) return null;
            for (Action action : values()) {
                if (action.id.equals(value.trim())) return action;
            }
            return null;
        }
    }

    private SoulKeysModeLineActions() {
    }

    /** Components with tap/hold semantics must never expose a competing generic tap action. */
    public static boolean usesLayoutGesture(SoulKeysModeLine.ComponentId component) {
        return component == SoulKeysModeLine.ComponentId.MODE
                || component == SoulKeysModeLine.ComponentId.ENGINE
                || component == SoulKeysModeLine.ComponentId.LAYOUT;
    }

    /** Globe, completion chips and fixed layout gestures own dedicated handlers. */
    public static boolean supportsTapAction(SoulKeysModeLine.ComponentId component) {
        return component != null
                && !usesLayoutGesture(component)
                && component != SoulKeysModeLine.ComponentId.LANGUAGE
                && component != SoulKeysModeLine.ComponentId.SUGGESTIONS;
    }

    public static Action defaultFor(SoulKeysModeLine.ComponentId component) {
        if (component == null) return Action.NONE;
        switch (component) {
        case BRAND:
            return Action.OPEN_HOME;
        case MODE:
        case ENGINE:
        case LAYOUT:
            return Action.NONE;
        case STATUS:
        case SELECTION:
        case SEARCH:
        case PREFIX:
            return Action.OPEN_ENGINE_SETTINGS;
        case DETAIL:
        case CUSTOM:
            return Action.OPEN_MODE_LINE_SETTINGS;
        case POSITION:
        case MODIFIERS:
            return Action.OPEN_KEYBOARD_SETTINGS;
        default:
            return Action.NONE;
        }
    }

    private static EnumMap<SoulKeysModeLine.ComponentId, Action> parse(String encoded) {
        EnumMap<SoulKeysModeLine.ComponentId, Action> result =
                new EnumMap<SoulKeysModeLine.ComponentId, Action>(
                        SoulKeysModeLine.ComponentId.class);
        if (encoded == null || encoded.trim().isEmpty()) return result;
        String[] entries = encoded.split(",");
        for (String entry : entries) {
            if (entry == null) continue;
            int separator = entry.indexOf('=');
            if (separator <= 0 || separator >= entry.length() - 1) continue;
            SoulKeysModeLine.ComponentId component = component(entry.substring(0, separator));
            Action action = Action.fromStorage(entry.substring(separator + 1));
            if (supportsTapAction(component) && action != null) {
                result.put(component, action);
            }
        }
        return result;
    }

    private static SoulKeysModeLine.ComponentId component(String value) {
        if (value == null) return null;
        String key = value.trim();
        for (SoulKeysModeLine.ComponentId component : SoulKeysModeLine.ComponentId.values()) {
            if (component.key.equals(key)) return component;
        }
        return null;
    }

    private static String encode(Map<SoulKeysModeLine.ComponentId, Action> values) {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId component : SoulKeysModeLine.ComponentId.values()) {
            Action action = values.get(component);
            if (!supportsTapAction(component) || action == null
                    || action == defaultFor(component)) {
                continue;
            }
            if (result.length() > 0) result.append(',');
            result.append(component.key).append('=').append(action.id);
        }
        return result.toString();
    }

    /** Drops malformed, unknown, duplicate and reserved-component entries. */
    public static String normalizeStorage(String encoded) {
        return encode(parse(encoded));
    }

    /** Resolves all defaults and overrides once for a render or input dispatch pass. */
    public static Action[] resolve(String encoded) {
        SoulKeysModeLine.ComponentId[] components =
                SoulKeysModeLine.ComponentId.values();
        Action[] result = new Action[components.length];
        for (SoulKeysModeLine.ComponentId component : components) {
            result[component.ordinal()] = defaultFor(component);
        }
        EnumMap<SoulKeysModeLine.ComponentId, Action> overrides = parse(encoded);
        for (Map.Entry<SoulKeysModeLine.ComponentId, Action> entry : overrides.entrySet()) {
            result[entry.getKey().ordinal()] = entry.getValue();
        }
        return result;
    }

    /** Resolves an action from a precomputed component table without allocating. */
    public static Action actionFor(
            Action[] resolved, SoulKeysModeLine.ComponentId component) {
        if (!supportsTapAction(component)) return Action.NONE;
        if (resolved == null || component.ordinal() >= resolved.length
                || resolved[component.ordinal()] == null) {
            return defaultFor(component);
        }
        return resolved[component.ordinal()];
    }

    /** Returns the explicit override, or the component's built-in action. */
    public static Action actionFor(
            String encoded, SoulKeysModeLine.ComponentId component) {
        return actionFor(resolve(encoded), component);
    }

    /** Stores an override. Selecting the built-in default removes the override. */
    public static String withAction(
            String encoded, SoulKeysModeLine.ComponentId component, Action action) {
        if (!supportsTapAction(component) || action == null) {
            return normalizeStorage(encoded);
        }
        EnumMap<SoulKeysModeLine.ComponentId, Action> values = parse(encoded);
        if (action == defaultFor(component)) values.remove(component);
        else values.put(component, action);
        return encode(values);
    }
}
