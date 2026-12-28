package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Immutable user configuration for the built-in seventh-row components. */
public final class SoulKeysModeLineConfig {
    public static final String ORDER_KEY = "soulkeys_mode_line_order";
    public static final String VISIBILITY_KEY = "soulkeys_mode_line_visible";
    public static final String DENSITY_KEY = "soulkeys_mode_line_density";
    public static final String ALIGNMENT_KEY = "soulkeys_mode_line_alignment";
    public static final String PROFILE_MAP_KEY = "soulkeys_mode_line_profile_map";
    public static final String DEFAULT_ORDER =
            "engine,layout,detail,selection,search,prefix,modifiers,suggestions,position,custom,brand,mode,status,language";
    public static final String DEFAULT_VISIBLE =
            "engine,layout,detail,selection,search,prefix,modifiers,position,suggestions";
    public static final int DEFAULT_DENSITY = 1;
    public static final int DEFAULT_ALIGNMENT = 0;

    private static final SoulKeysModeLine.ComponentId[] COMPONENTS = {
        SoulKeysModeLine.ComponentId.BRAND,
        SoulKeysModeLine.ComponentId.MODE,
        SoulKeysModeLine.ComponentId.STATUS,
        SoulKeysModeLine.ComponentId.ENGINE,
        SoulKeysModeLine.ComponentId.LAYOUT,
        SoulKeysModeLine.ComponentId.DETAIL,
        SoulKeysModeLine.ComponentId.SUGGESTIONS,
        SoulKeysModeLine.ComponentId.POSITION,
        SoulKeysModeLine.ComponentId.SELECTION,
        SoulKeysModeLine.ComponentId.SEARCH,
        SoulKeysModeLine.ComponentId.PREFIX,
        SoulKeysModeLine.ComponentId.MODIFIERS,
        SoulKeysModeLine.ComponentId.CUSTOM,
        SoulKeysModeLine.ComponentId.LANGUAGE
    };

    private final List<SoulKeysModeLine.ComponentId> order;
    private final Set<SoulKeysModeLine.ComponentId> visible;
    private final int density;
    private final int alignment;

    private SoulKeysModeLineConfig(
            List<SoulKeysModeLine.ComponentId> order,
            Set<SoulKeysModeLine.ComponentId> visible, int density, int alignment) {
        this.order = Collections.unmodifiableList(
                new ArrayList<SoulKeysModeLine.ComponentId>(order));
        this.visible = Collections.unmodifiableSet(
                new HashSet<SoulKeysModeLine.ComponentId>(visible));
        this.density = clamp(density, 0, 2);
        this.alignment = clamp(alignment, 0, 2);
    }

    public static SoulKeysModeLineConfig defaults() {
        return fromStorage(DEFAULT_ORDER, DEFAULT_VISIBLE, DEFAULT_DENSITY, DEFAULT_ALIGNMENT);
    }

    public static SoulKeysModeLineConfig fromStorage(
            String encodedOrder, String encodedVisibility, int density) {
        return fromStorage(encodedOrder, encodedVisibility, density, DEFAULT_ALIGNMENT);
    }

    public static SoulKeysModeLineConfig fromStorage(
            String encodedOrder, String encodedVisibility, int density, int alignment) {
        ArrayList<SoulKeysModeLine.ComponentId> order =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        if (encodedOrder != null) {
            for (String item : encodedOrder.split(",")) {
                SoulKeysModeLine.ComponentId id = component(item);
                if (id != null && !order.contains(id)) order.add(id);
            }
        }
        for (SoulKeysModeLine.ComponentId id : COMPONENTS) {
            if (id != SoulKeysModeLine.ComponentId.LANGUAGE && !order.contains(id)) {
                order.add(id);
            }
        }
        order.remove(SoulKeysModeLine.ComponentId.LANGUAGE);
        order.add(SoulKeysModeLine.ComponentId.LANGUAGE);

        HashSet<SoulKeysModeLine.ComponentId> visible =
                new HashSet<SoulKeysModeLine.ComponentId>();
        if (encodedVisibility == null) {
            Collections.addAll(visible, COMPONENTS);
        } else {
            for (String item : encodedVisibility.split(",")) {
                SoulKeysModeLine.ComponentId id = component(item);
                if (id != null) visible.add(id);
            }
        }
        return new SoulKeysModeLineConfig(order, visible, density, alignment);
    }

    private static SoulKeysModeLine.ComponentId component(String value) {
        if (value == null) return null;
        String key = value.trim();
        for (SoulKeysModeLine.ComponentId id : COMPONENTS) {
            if (id.key.equals(key)) return id;
        }
        return null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public List<SoulKeysModeLine.ComponentId> order() {
        return order;
    }

    public boolean isVisible(SoulKeysModeLine.ComponentId id) {
        return id != null && visible.contains(id);
    }

    public int density() {
        return density;
    }

    public int alignment() {
        return alignment;
    }

    public SoulKeysModeLineConfig withAlignment(int value) {
        int next = clamp(value, 0, 2);
        return alignment == next ? this
                : new SoulKeysModeLineConfig(order, visible, density, next);
    }

    public SoulKeysModeLineConfig withVisibility(
            SoulKeysModeLine.ComponentId id, boolean enabled) {
        if (id == null || visible.contains(id) == enabled) return this;
        HashSet<SoulKeysModeLine.ComponentId> updated =
                new HashSet<SoulKeysModeLine.ComponentId>(visible);
        if (enabled) updated.add(id);
        else updated.remove(id);
        return new SoulKeysModeLineConfig(order, updated, density, alignment);
    }

    /** Move one display component while keeping the globe action pinned last. */
    public SoulKeysModeLineConfig move(SoulKeysModeLine.ComponentId id, int direction) {
        if (id == null || id == SoulKeysModeLine.ComponentId.LANGUAGE || direction == 0) {
            return this;
        }
        int from = order.indexOf(id);
        if (from < 0) return this;
        int to = clamp(from + (direction < 0 ? -1 : 1), 0, order.size() - 2);
        if (from == to) return this;
        ArrayList<SoulKeysModeLine.ComponentId> updated =
                new ArrayList<SoulKeysModeLine.ComponentId>(order);
        updated.remove(from);
        updated.add(to, id);
        return new SoulKeysModeLineConfig(updated, visible, density, alignment);
    }

    public SoulKeysModeLineConfig withDensity(int value) {
        int next = clamp(value, 0, 2);
        return density == next ? this : new SoulKeysModeLineConfig(order, visible, next, alignment);
    }

    public String orderStorage() {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : order) {
            if (result.length() > 0) result.append(',');
            result.append(id.key);
        }
        return result.toString();
    }

    public String visibilityStorage() {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : order) {
            if (visible.contains(id)) {
                if (result.length() > 0) result.append(',');
                result.append(id.key);
            }
        }
        return result.toString();
    }
}
