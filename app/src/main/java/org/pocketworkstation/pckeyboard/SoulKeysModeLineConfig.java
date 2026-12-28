package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Immutable, section-based configuration for the seventh-row status line. */
public final class SoulKeysModeLineConfig {
    public static final String ORDER_KEY = "soulkeys_mode_line_order";
    public static final String VISIBILITY_KEY = "soulkeys_mode_line_visible";
    public static final String DENSITY_KEY = "soulkeys_mode_line_density";
    public static final String ALIGNMENT_KEY = "soulkeys_mode_line_alignment";
    public static final String PROFILE_MAP_KEY = "soulkeys_mode_line_profile_map";
    public static final String LEFT_KEY = "soulkeys_mode_line_left";
    public static final String CENTER_KEY = "soulkeys_mode_line_center";
    public static final String RIGHT_KEY = "soulkeys_mode_line_right";
    public static final String SEPARATORS_KEY = "soulkeys_mode_line_separators";
    public static final String CUSTOM_TEXT_KEY = "soulkeys_mode_line_custom_text";
    public static final String ACTIONS_KEY = "soulkeys_mode_line_actions";
    public static final String LAYOUT_VERSION_KEY = "soulkeys_mode_line_layout_version";

    public static final String DEFAULT_LEFT = "mode";
    public static final String DEFAULT_CENTER = "prefix";
    public static final String DEFAULT_RIGHT = "language";
    public static final String DEFAULT_VISIBLE = "mode,prefix,language";

    private static final String LEGACY_DEFAULT_LEFT =
            "mode,status,modifiers,search,selection,detail,brand,custom";
    private static final String LEGACY_DEFAULT_CENTER = "prefix,suggestions";
    private static final String LEGACY_DEFAULT_RIGHT = "position,language";
    private static final String LEGACY_DEFAULT_VISIBLE =
            "mode,status,prefix,position,language";
    public static final String DEFAULT_ORDER =
            "mode,status,modifiers,search,selection,detail,brand,custom,prefix,suggestions,position,language";
    public static final String DEFAULT_ACTIONS =
            "mode:open_engine_settings,status:open_mode_line_settings,prefix:show_bindings,"
            + "modifiers:clear_modifiers,search:start_search,selection:toggle_selection,"
            + "suggestions:show_bindings,position:goto_line,language:open_settings,"
            + "custom:open_mode_line_settings,detail:show_bindings,brand:open_mode_line_settings";
    public static final int DEFAULT_DENSITY = 1;
    /** Kept for old backups and profiles. Sections replace the former global alignment. */
    public static final int DEFAULT_ALIGNMENT = 0;
    public static final int CURRENT_LAYOUT_VERSION = 3;

    public enum Region {
        LEFT("Left"), CENTER("Center"), RIGHT("Right");

        public final String label;

        Region(String label) {
            this.label = label;
        }
    }

    private static final SoulKeysModeLine.ComponentId[] COMPONENTS = {
        SoulKeysModeLine.ComponentId.MODE,
        SoulKeysModeLine.ComponentId.STATUS,
        SoulKeysModeLine.ComponentId.MODIFIERS,
        SoulKeysModeLine.ComponentId.SEARCH,
        SoulKeysModeLine.ComponentId.SELECTION,
        SoulKeysModeLine.ComponentId.DETAIL,
        SoulKeysModeLine.ComponentId.BRAND,
        SoulKeysModeLine.ComponentId.CUSTOM_TEXT,
        SoulKeysModeLine.ComponentId.PREFIX,
        SoulKeysModeLine.ComponentId.SUGGESTIONS,
        SoulKeysModeLine.ComponentId.POSITION,
        SoulKeysModeLine.ComponentId.LANGUAGE
    };

    private static final String[] ACTIONS = {
        "open_settings",
        "open_mode_line_settings",
        "open_engine_settings",
        "show_bindings",
        "start_search",
        "toggle_selection",
        "goto_line",
        "clear_modifiers",
        "cycle_language"
    };

    private final List<SoulKeysModeLine.ComponentId> left;
    private final List<SoulKeysModeLine.ComponentId> center;
    private final List<SoulKeysModeLine.ComponentId> right;
    private final Set<SoulKeysModeLine.ComponentId> visible;
    private final Map<SoulKeysModeLine.ComponentId, String> actions;
    private final int density;
    private final boolean separators;
    private final String customText;

    private SoulKeysModeLineConfig(
            List<SoulKeysModeLine.ComponentId> left,
            List<SoulKeysModeLine.ComponentId> center,
            List<SoulKeysModeLine.ComponentId> right,
            Set<SoulKeysModeLine.ComponentId> visible,
            Map<SoulKeysModeLine.ComponentId, String> actions,
            int density, boolean separators, String customText) {
        this.left = immutableList(left);
        this.center = immutableList(center);
        this.right = immutableList(right);
        this.visible = Collections.unmodifiableSet(
                new HashSet<SoulKeysModeLine.ComponentId>(visible));
        this.actions = Collections.unmodifiableMap(
                new HashMap<SoulKeysModeLine.ComponentId, String>(actions));
        this.density = clamp(density, 0, 2);
        this.separators = separators;
        this.customText = normalizeCustomText(customText);
    }

    private static List<SoulKeysModeLine.ComponentId> immutableList(
            List<SoulKeysModeLine.ComponentId> value) {
        return Collections.unmodifiableList(
                new ArrayList<SoulKeysModeLine.ComponentId>(value));
    }

    public static SoulKeysModeLineConfig defaults() {
        return fromSections(DEFAULT_LEFT, DEFAULT_CENTER, DEFAULT_RIGHT, DEFAULT_VISIBLE,
                DEFAULT_DENSITY, false, "", DEFAULT_ACTIONS);
    }

    public static SoulKeysModeLineConfig fromSections(
            String encodedLeft, String encodedCenter, String encodedRight,
            String encodedVisibility, int density, boolean separators,
            String customText, String encodedActions) {
        ArrayList<SoulKeysModeLine.ComponentId> left = parseIds(encodedLeft);
        ArrayList<SoulKeysModeLine.ComponentId> center = parseIds(encodedCenter);
        ArrayList<SoulKeysModeLine.ComponentId> right = parseIds(encodedRight);
        HashSet<SoulKeysModeLine.ComponentId> assigned =
                new HashSet<SoulKeysModeLine.ComponentId>();
        removeDuplicates(left, assigned);
        removeDuplicates(center, assigned);
        removeDuplicates(right, assigned);
        for (SoulKeysModeLine.ComponentId id : COMPONENTS) {
            if (!assigned.contains(id)) {
                insertMissingComponent(id, left, center, right);
            }
        }

        HashSet<SoulKeysModeLine.ComponentId> visible =
                new HashSet<SoulKeysModeLine.ComponentId>();
        if (encodedVisibility == null) {
            visible.addAll(parseIdsSet(DEFAULT_VISIBLE));
        } else {
            visible.addAll(parseIdsSet(encodedVisibility));
        }

        boolean legacyStockLayout = LEGACY_DEFAULT_LEFT.equals(encodedLeft)
                && LEGACY_DEFAULT_CENTER.equals(encodedCenter)
                && LEGACY_DEFAULT_RIGHT.equals(encodedRight)
                && LEGACY_DEFAULT_VISIBLE.equals(encodedVisibility);
        if (legacyStockLayout) {
            visible.clear();
            visible.addAll(parseIdsSet(DEFAULT_VISIBLE));
        }
        return new SoulKeysModeLineConfig(left, center, right, visible,
                parseActions(encodedActions), density, separators, customText);
    }

    /** Legacy reader used by older settings backups and profile snapshots. */
    public static SoulKeysModeLineConfig fromStorage(
            String encodedOrder, String encodedVisibility, int density) {
        return fromStorage(encodedOrder, encodedVisibility, density, DEFAULT_ALIGNMENT);
    }

    public static SoulKeysModeLineConfig fromStorage(
            String encodedOrder, String encodedVisibility, int density, int alignment) {
        String previousDefault = "brand,mode,status,detail,suggestions,position,language";
        if ((encodedOrder == null || previousDefault.equals(encodedOrder)
                    || DEFAULT_ORDER.equals(encodedOrder))
                && (encodedVisibility == null || previousDefault.equals(encodedVisibility)
                    || LEGACY_DEFAULT_VISIBLE.equals(encodedVisibility)
                    || DEFAULT_VISIBLE.equals(encodedVisibility))) {
            return new SoulKeysModeLineConfig(
                    parseIds(DEFAULT_LEFT), parseIds(DEFAULT_CENTER), parseIds(DEFAULT_RIGHT),
                    parseIdsSet(DEFAULT_VISIBLE), parseActions(DEFAULT_ACTIONS),
                    density, false, "");
        }

        ArrayList<SoulKeysModeLine.ComponentId> left =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> center =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> right =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        if (encodedOrder != null) {
            for (String item : encodedOrder.split(",")) {
                SoulKeysModeLine.ComponentId id = component(item);
                if (id == null) continue;
                List<SoulKeysModeLine.ComponentId> target = legacyRegion(id) == Region.RIGHT
                        ? right : (legacyRegion(id) == Region.CENTER ? center : left);
                if (!target.contains(id)) target.add(id);
            }
        }
        Set<SoulKeysModeLine.ComponentId> visible = encodedVisibility == null
                ? parseIdsSet(DEFAULT_VISIBLE) : parseIdsSet(encodedVisibility);
        // Legacy layouts had no prefix component, so it was never user-disableable.
        // Keep pending chords available after migration without overriding new layouts.
        if (encodedVisibility != null) visible.add(SoulKeysModeLine.ComponentId.PREFIX);
        for (SoulKeysModeLine.ComponentId id : COMPONENTS) {
            if (!left.contains(id) && !center.contains(id) && !right.contains(id)) {
                insertMissingComponent(id, left, center, right);
            }
        }
        return new SoulKeysModeLineConfig(left, center, right, visible,
                parseActions(DEFAULT_ACTIONS), density, false, "");
    }

    private static Region legacyRegion(SoulKeysModeLine.ComponentId id) {
        if (id == SoulKeysModeLine.ComponentId.POSITION
                || id == SoulKeysModeLine.ComponentId.LANGUAGE) return Region.RIGHT;
        if (id == SoulKeysModeLine.ComponentId.SUGGESTIONS
                || id == SoulKeysModeLine.ComponentId.PREFIX) return Region.CENTER;
        return Region.LEFT;
    }

    private static void insertMissingComponent(
            SoulKeysModeLine.ComponentId id,
            List<SoulKeysModeLine.ComponentId> left,
            List<SoulKeysModeLine.ComponentId> center,
            List<SoulKeysModeLine.ComponentId> right) {
        List<SoulKeysModeLine.ComponentId> target =
                listFor(legacyRegion(id), left, center, right);
        int canonicalIndex = componentIndex(id);
        for (int i = 0; i < target.size(); i++) {
            if (componentIndex(target.get(i)) > canonicalIndex) {
                target.add(i, id);
                return;
            }
        }
        target.add(id);
    }

    private static int componentIndex(SoulKeysModeLine.ComponentId id) {
        for (int i = 0; i < COMPONENTS.length; i++) {
            if (COMPONENTS[i] == id) return i;
        }
        return COMPONENTS.length;
    }

    private static void removeDuplicates(
            List<SoulKeysModeLine.ComponentId> values,
            Set<SoulKeysModeLine.ComponentId> assigned) {
        for (int i = 0; i < values.size();) {
            if (!assigned.add(values.get(i))) {
                values.remove(i);
            } else {
                i++;
            }
        }
    }

    private static ArrayList<SoulKeysModeLine.ComponentId> parseIds(String encoded) {
        ArrayList<SoulKeysModeLine.ComponentId> result =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        if (encoded == null || encoded.trim().isEmpty()) return result;
        for (String item : encoded.split(",")) {
            SoulKeysModeLine.ComponentId id = component(item);
            if (id != null && !result.contains(id)) result.add(id);
        }
        return result;
    }

    private static Set<SoulKeysModeLine.ComponentId> parseIdsSet(String encoded) {
        return new HashSet<SoulKeysModeLine.ComponentId>(parseIds(encoded));
    }

    private static SoulKeysModeLine.ComponentId component(String value) {
        if (value == null) return null;
        String key = value.trim();
        for (SoulKeysModeLine.ComponentId id : COMPONENTS) {
            if (id.key.equals(key)) return id;
        }
        return null;
    }

    private static Map<SoulKeysModeLine.ComponentId, String> parseActions(String encoded) {
        HashMap<SoulKeysModeLine.ComponentId, String> result =
                new HashMap<SoulKeysModeLine.ComponentId, String>();
        if (encoded != null) {
            for (String item : encoded.split(",")) {
                int separator = item.indexOf(':');
                if (separator <= 0 || separator == item.length() - 1) continue;
                SoulKeysModeLine.ComponentId id = component(item.substring(0, separator));
                String action = item.substring(separator + 1).trim();
                if (id != null && isKnownAction(action)) result.put(id, action);
            }
        }
        Map<SoulKeysModeLine.ComponentId, String> defaults = defaultActions();
        for (Map.Entry<SoulKeysModeLine.ComponentId, String> entry : defaults.entrySet()) {
            if (!result.containsKey(entry.getKey())) result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private static Map<SoulKeysModeLine.ComponentId, String> defaultActions() {
        HashMap<SoulKeysModeLine.ComponentId, String> result =
                new HashMap<SoulKeysModeLine.ComponentId, String>();
        for (String item : DEFAULT_ACTIONS.split(",")) {
            int separator = item.indexOf(':');
            if (separator <= 0) continue;
            SoulKeysModeLine.ComponentId id = component(item.substring(0, separator));
            if (id != null) result.put(id, item.substring(separator + 1));
        }
        return result;
    }

    private static boolean isKnownAction(String action) {
        for (String candidate : ACTIONS) {
            if (candidate.equals(action)) return true;
        }
        return false;
    }

    private static String normalizeCustomText(String value) {
        if (value == null) return "";
        String normalized = value.replace('\n', ' ').replace('\r', ' ').trim();
        int codePoints = normalized.codePointCount(0, normalized.length());
        return codePoints > 32
                ? normalized.substring(0, normalized.offsetByCodePoints(0, 32))
                : normalized;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static String[] presetIds() {
        return new String[] {
            "soul-minimal", "neovim-classic", "lualine", "terminal",
            "developer", "bare"
        };
    }

    /** Built-in layouts are data presets rendered by the same section renderer. */
    public static SoulKeysModeLineConfig preset(String id) {
        if ("neovim-classic".equals(id)) {
            return fromSections("mode,status", "prefix", "position,language",
                    "mode,status,prefix,position,language", 1, false, "", DEFAULT_ACTIONS);
        }
        if ("lualine".equals(id)) {
            return fromSections("mode,status", "detail", "position,language",
                    "mode,status,detail,position,language", 1, false, "", DEFAULT_ACTIONS);
        }
        if ("terminal".equals(id)) {
            return fromSections("mode,modifiers,prefix", "search", "position,language",
                    "mode,modifiers,prefix,search,position,language", 1, false, "", DEFAULT_ACTIONS);
        }
        if ("developer".equals(id)) {
            return fromSections("mode,status,modifiers", "suggestions", "position,language",
                    "mode,status,modifiers,suggestions,position,language", 1, false, "", DEFAULT_ACTIONS);
        }
        if ("bare".equals(id)) {
            return fromSections("mode", "", "language", "mode,language",
                    0, false, "", DEFAULT_ACTIONS);
        }
        return defaults();
    }

    public List<SoulKeysModeLine.ComponentId> left() { return left; }
    public List<SoulKeysModeLine.ComponentId> center() { return center; }
    public List<SoulKeysModeLine.ComponentId> right() { return right; }

    public List<SoulKeysModeLine.ComponentId> order() {
        ArrayList<SoulKeysModeLine.ComponentId> result =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        result.addAll(left);
        result.addAll(center);
        result.addAll(right);
        return Collections.unmodifiableList(result);
    }

    public Region region(SoulKeysModeLine.ComponentId id) {
        if (left.contains(id)) return Region.LEFT;
        if (center.contains(id)) return Region.CENTER;
        if (right.contains(id)) return Region.RIGHT;
        return Region.LEFT;
    }

    public boolean isVisible(SoulKeysModeLine.ComponentId id) {
        return id != null && visible.contains(id);
    }

    public int density() { return density; }
    public boolean separators() { return separators; }
    public String customText() { return customText; }
    public int alignment() { return DEFAULT_ALIGNMENT; }

    public String action(SoulKeysModeLine.ComponentId id) {
        String value = actions.get(id);
        return value == null ? "none" : value;
    }

    public static String[] actionIds() { return ACTIONS.clone(); }

    public SoulKeysModeLineConfig withVisibility(
            SoulKeysModeLine.ComponentId id, boolean enabled) {
        if (id == null || visible.contains(id) == enabled) return this;
        HashSet<SoulKeysModeLine.ComponentId> updated =
                new HashSet<SoulKeysModeLine.ComponentId>(visible);
        if (enabled) updated.add(id);
        else updated.remove(id);
        return new SoulKeysModeLineConfig(left, center, right, updated, actions,
                density, separators, customText);
    }

    public SoulKeysModeLineConfig move(SoulKeysModeLine.ComponentId id, int direction) {
        if (id == null || direction == 0) return this;
        Region region = region(id);
        ArrayList<SoulKeysModeLine.ComponentId> updated =
                new ArrayList<SoulKeysModeLine.ComponentId>(items(region));
        int from = updated.indexOf(id);
        if (from < 0) return this;
        int to = clamp(from + (direction < 0 ? -1 : 1), 0, updated.size() - 1);
        if (from == to) return this;
        updated.remove(from);
        updated.add(to, id);
        return replaceRegion(region, updated);
    }

    public SoulKeysModeLineConfig moveTo(
            SoulKeysModeLine.ComponentId id, Region destination) {
        if (id == null || destination == null) return this;
        Region source = region(id);
        if (source == destination) return this;
        ArrayList<SoulKeysModeLine.ComponentId> newLeft =
                new ArrayList<SoulKeysModeLine.ComponentId>(left);
        ArrayList<SoulKeysModeLine.ComponentId> newCenter =
                new ArrayList<SoulKeysModeLine.ComponentId>(center);
        ArrayList<SoulKeysModeLine.ComponentId> newRight =
                new ArrayList<SoulKeysModeLine.ComponentId>(right);
        listFor(source, newLeft, newCenter, newRight).remove(id);
        listFor(destination, newLeft, newCenter, newRight).add(id);
        return new SoulKeysModeLineConfig(newLeft, newCenter, newRight, visible, actions,
                density, separators, customText);
    }

    private static List<SoulKeysModeLine.ComponentId> listFor(
            Region region, List<SoulKeysModeLine.ComponentId> left,
            List<SoulKeysModeLine.ComponentId> center,
            List<SoulKeysModeLine.ComponentId> right) {
        return region == Region.LEFT ? left : (region == Region.CENTER ? center : right);
    }

    private List<SoulKeysModeLine.ComponentId> items(Region region) {
        return region == Region.LEFT ? left : (region == Region.CENTER ? center : right);
    }

    private SoulKeysModeLineConfig replaceRegion(
            Region region, List<SoulKeysModeLine.ComponentId> replacement) {
        return new SoulKeysModeLineConfig(
                region == Region.LEFT ? replacement : left,
                region == Region.CENTER ? replacement : center,
                region == Region.RIGHT ? replacement : right,
                visible, actions, density, separators, customText);
    }

    public SoulKeysModeLineConfig withDensity(int value) {
        int next = clamp(value, 0, 2);
        return density == next ? this : new SoulKeysModeLineConfig(
                left, center, right, visible, actions, next, separators, customText);
    }

    public SoulKeysModeLineConfig withSeparators(boolean value) {
        return separators == value ? this : new SoulKeysModeLineConfig(
                left, center, right, visible, actions, density, value, customText);
    }

    public SoulKeysModeLineConfig withCustomText(String value) {
        String next = normalizeCustomText(value);
        return customText.equals(next) ? this : new SoulKeysModeLineConfig(
                left, center, right, visible, actions, density, separators, next);
    }

    public SoulKeysModeLineConfig withAction(
            SoulKeysModeLine.ComponentId id, String action) {
        if (id == null || !isKnownAction(action)) return this;
        if (action.equals(actions.get(id))) return this;
        HashMap<SoulKeysModeLine.ComponentId, String> updated =
                new HashMap<SoulKeysModeLine.ComponentId, String>(actions);
        updated.put(id, action);
        return new SoulKeysModeLineConfig(
                left, center, right, visible, updated, density, separators, customText);
    }

    /** Legacy API: section layouts do not have a global alignment value. */
    public SoulKeysModeLineConfig withAlignment(int ignored) { return this; }

    public String leftStorage() { return join(left); }
    public String centerStorage() { return join(center); }
    public String rightStorage() { return join(right); }
    public String orderStorage() { return join(order()); }

    public String visibilityStorage() {
        ArrayList<SoulKeysModeLine.ComponentId> ordered =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        for (SoulKeysModeLine.ComponentId id : order()) {
            if (visible.contains(id)) ordered.add(id);
        }
        return join(ordered);
    }

    public String actionsStorage() {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : order()) {
            if (result.length() > 0) result.append(',');
            result.append(id.key).append(':').append(action(id));
        }
        return result.toString();
    }

    private static String join(List<SoulKeysModeLine.ComponentId> values) {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : values) {
            if (result.length() > 0) result.append(',');
            result.append(id.key);
        }
        return result.toString();
    }
}
