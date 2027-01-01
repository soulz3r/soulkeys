package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable Left / Center / Right placement for mode-line components.
 *
 * Component visibility and appearance are intentionally stored elsewhere. A section
 * contains every component that may be enabled, including currently hidden components.
 */
public final class SoulKeysModeLineSections {
    public enum Region {
        LEFT, CENTER, RIGHT
    }

    private static final SoulKeysModeLine.ComponentId[] LEFT_DEFAULTS = {
        SoulKeysModeLine.ComponentId.MODE,
        SoulKeysModeLine.ComponentId.STATUS,
        SoulKeysModeLine.ComponentId.ENGINE,
        SoulKeysModeLine.ComponentId.DETAIL,
        SoulKeysModeLine.ComponentId.MODIFIERS,
        SoulKeysModeLine.ComponentId.CUSTOM,
        SoulKeysModeLine.ComponentId.BRAND
    };

    private static final SoulKeysModeLine.ComponentId[] CENTER_DEFAULTS = {
        SoulKeysModeLine.ComponentId.PREFIX,
        SoulKeysModeLine.ComponentId.SEARCH,
        SoulKeysModeLine.ComponentId.SELECTION
    };

    private static final SoulKeysModeLine.ComponentId[] RIGHT_DEFAULTS = {
        SoulKeysModeLine.ComponentId.POSITION,
        SoulKeysModeLine.ComponentId.LANGUAGE
    };

    private final List<SoulKeysModeLine.ComponentId> left;
    private final List<SoulKeysModeLine.ComponentId> center;
    private final List<SoulKeysModeLine.ComponentId> right;

    private SoulKeysModeLineSections(
            List<SoulKeysModeLine.ComponentId> left,
            List<SoulKeysModeLine.ComponentId> center,
            List<SoulKeysModeLine.ComponentId> right) {
        ArrayList<SoulKeysModeLine.ComponentId> normalizedLeft =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> normalizedCenter =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> normalizedRight =
                new ArrayList<SoulKeysModeLine.ComponentId>();

        appendUnique(normalizedLeft, left, false, null, null);
        appendUnique(normalizedCenter, center, false, normalizedLeft, null);
        appendUnique(normalizedRight, right, true, normalizedLeft, normalizedCenter);

        for (SoulKeysModeLine.ComponentId id : allComponents()) {
            if (id == SoulKeysModeLine.ComponentId.LAYOUT
                    || contains(normalizedLeft, id) || contains(normalizedCenter, id)
                    || contains(normalizedRight, id)) {
                continue;
            }
            Region region = defaultRegion(id);
            if (region == Region.LEFT) normalizedLeft.add(id);
            else if (region == Region.CENTER) normalizedCenter.add(id);
            else normalizedRight.add(id);
        }

        normalizedRight.remove(SoulKeysModeLine.ComponentId.LANGUAGE);
        normalizedRight.add(SoulKeysModeLine.ComponentId.LANGUAGE);
        this.left = immutable(normalizedLeft);
        this.center = immutable(normalizedCenter);
        this.right = immutable(normalizedRight);
    }

    public static SoulKeysModeLineSections defaults() {
        return new SoulKeysModeLineSections(
                asList(LEFT_DEFAULTS), asList(CENTER_DEFAULTS), asList(RIGHT_DEFAULTS));
    }

    /**
     * Reads the new three-key representation. Unknown IDs and duplicates are ignored;
     * omitted IDs are restored to their semantic default region.
     */
    public static SoulKeysModeLineSections fromStorage(
            String left, String center, String right) {
        return new SoulKeysModeLineSections(
                parse(left), parse(center), parse(right));
    }

    /**
     * Converts the old single ordered list into semantic regions. Relative order is
     * preserved within each region; Prefix, Search and Selection move to Center,
     * while Position and Language move to Right.
     */
    public static SoulKeysModeLineSections migrateLegacyOrder(String encodedOrder) {
        ArrayList<SoulKeysModeLine.ComponentId> left =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> center =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        ArrayList<SoulKeysModeLine.ComponentId> right =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        for (SoulKeysModeLine.ComponentId id : parse(encodedOrder)) {
            Region region = defaultRegion(id);
            if (region == Region.LEFT) left.add(id);
            else if (region == Region.CENTER) center.add(id);
            else right.add(id);
        }
        return new SoulKeysModeLineSections(left, center, right);
    }

    public List<SoulKeysModeLine.ComponentId> left() {
        return left;
    }

    public List<SoulKeysModeLine.ComponentId> center() {
        return center;
    }

    public List<SoulKeysModeLine.ComponentId> right() {
        return right;
    }

    public Region regionOf(SoulKeysModeLine.ComponentId id) {
        if (id == null) return null;
        if (left.contains(id)) return Region.LEFT;
        if (center.contains(id)) return Region.CENTER;
        if (right.contains(id)) return Region.RIGHT;
        return null;
    }

    public List<SoulKeysModeLine.ComponentId> in(Region region) {
        if (region == null) return Collections.emptyList();
        switch (region) {
        case LEFT: return left;
        case CENTER: return center;
        case RIGHT: return right;
        default: return Collections.emptyList();
        }
    }

    /** Moves a component to another region, appending it to that region's end. */
    public SoulKeysModeLineSections moveTo(
            SoulKeysModeLine.ComponentId id, Region destination) {
        if (id == null || destination == null
                || (id == SoulKeysModeLine.ComponentId.LANGUAGE
                        && destination != Region.RIGHT)) {
            return this;
        }
        Region current = regionOf(id);
        if (current == destination) return this;
        ArrayList<SoulKeysModeLine.ComponentId> nextLeft = new ArrayList<>(left);
        ArrayList<SoulKeysModeLine.ComponentId> nextCenter = new ArrayList<>(center);
        ArrayList<SoulKeysModeLine.ComponentId> nextRight = new ArrayList<>(right);
        nextLeft.remove(id);
        nextCenter.remove(id);
        nextRight.remove(id);
        if (destination == Region.LEFT) nextLeft.add(id);
        else if (destination == Region.CENTER) nextCenter.add(id);
        else nextRight.add(id);
        return new SoulKeysModeLineSections(nextLeft, nextCenter, nextRight);
    }

    /** Reorders a component inside its current region only. */
    public SoulKeysModeLineSections move(
            SoulKeysModeLine.ComponentId id, int direction) {
        Region region = regionOf(id);
        if (region == null || direction == 0
                || id == SoulKeysModeLine.ComponentId.LANGUAGE) {
            return this;
        }
        ArrayList<SoulKeysModeLine.ComponentId> updated =
                new ArrayList<SoulKeysModeLine.ComponentId>(in(region));
        int from = updated.indexOf(id);
        int to = Math.max(0, Math.min(updated.size() - 1,
                from + (direction < 0 ? -1 : 1)));
        if (from == to) return this;
        updated.remove(from);
        updated.add(to, id);
        if (region == Region.LEFT) {
            return new SoulKeysModeLineSections(updated, center, right);
        }
        if (region == Region.CENTER) {
            return new SoulKeysModeLineSections(left, updated, right);
        }
        return new SoulKeysModeLineSections(left, center, updated);
    }

    public String leftStorage() {
        return encode(left);
    }

    public String centerStorage() {
        return encode(center);
    }

    public String rightStorage() {
        return encode(right);
    }

    private static Region defaultRegion(SoulKeysModeLine.ComponentId id) {
        switch (id) {
        case PREFIX:
        case SEARCH:
        case SELECTION:
        case SUGGESTIONS:
            return Region.CENTER;
        case POSITION:
        case LANGUAGE:
            return Region.RIGHT;
        default:
            return Region.LEFT;
        }
    }

    private static SoulKeysModeLine.ComponentId[] allComponents() {
        return new SoulKeysModeLine.ComponentId[] {
            SoulKeysModeLine.ComponentId.BRAND,
            SoulKeysModeLine.ComponentId.MODE,
            SoulKeysModeLine.ComponentId.STATUS,
            SoulKeysModeLine.ComponentId.ENGINE,
            SoulKeysModeLine.ComponentId.LAYOUT,
            SoulKeysModeLine.ComponentId.DETAIL,
            SoulKeysModeLine.ComponentId.POSITION,
            SoulKeysModeLine.ComponentId.SELECTION,
            SoulKeysModeLine.ComponentId.SEARCH,
            SoulKeysModeLine.ComponentId.PREFIX,
            SoulKeysModeLine.ComponentId.MODIFIERS,
            SoulKeysModeLine.ComponentId.CUSTOM,
            SoulKeysModeLine.ComponentId.LANGUAGE
        };
    }

    private static List<SoulKeysModeLine.ComponentId> parse(String encoded) {
        ArrayList<SoulKeysModeLine.ComponentId> result =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        if (encoded == null || encoded.trim().isEmpty()) return result;
        String[] entries = encoded.split(",");
        for (String entry : entries) {
            if (entry == null) continue;
            String key = entry.trim();
            for (SoulKeysModeLine.ComponentId id : allComponents()) {
                if (id.key.equals(key) && !result.contains(id)) {
                    result.add(id);
                    break;
                }
            }
        }
        return result;
    }

    private static boolean contains(
            List<SoulKeysModeLine.ComponentId> values,
            SoulKeysModeLine.ComponentId id) {
        return values != null && values.contains(id);
    }

    private static void appendUnique(
            List<SoulKeysModeLine.ComponentId> target,
            List<SoulKeysModeLine.ComponentId> source,
            boolean allowLanguage,
            List<SoulKeysModeLine.ComponentId> priorOne,
            List<SoulKeysModeLine.ComponentId> priorTwo) {
        if (source == null) return;
        for (SoulKeysModeLine.ComponentId id : source) {
            if (id == null || id == SoulKeysModeLine.ComponentId.LAYOUT
                    || target.contains(id)
                    || (priorOne != null && priorOne.contains(id))
                    || (priorTwo != null && priorTwo.contains(id))
                    || (!allowLanguage && id == SoulKeysModeLine.ComponentId.LANGUAGE)) {
                continue;
            }
            target.add(id);
        }
    }

    private static List<SoulKeysModeLine.ComponentId> immutable(
            List<SoulKeysModeLine.ComponentId> values) {
        return Collections.unmodifiableList(
                new ArrayList<SoulKeysModeLine.ComponentId>(values));
    }

    private static List<SoulKeysModeLine.ComponentId> asList(
            SoulKeysModeLine.ComponentId[] values) {
        ArrayList<SoulKeysModeLine.ComponentId> result =
                new ArrayList<SoulKeysModeLine.ComponentId>(values.length);
        Collections.addAll(result, values);
        return result;
    }

    private static String encode(List<SoulKeysModeLine.ComponentId> values) {
        StringBuilder result = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : values) {
            if (result.length() > 0) result.append(',');
            result.append(id.key);
        }
        return result.toString();
    }
}
