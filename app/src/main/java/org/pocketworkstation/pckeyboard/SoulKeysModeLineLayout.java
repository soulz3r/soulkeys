package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pure Left / Center / Right layout policy for independently tappable keys. */
public final class SoulKeysModeLineLayout {
    public static final class Entry {
        public final SoulKeysModeLine.ComponentId componentId;
        public final SoulKeysModeLineSections.Region region;
        public final int x;
        public final int width;
        public final int gap;

        private Entry(SoulKeysModeLine.ComponentId componentId,
                SoulKeysModeLineSections.Region region, int x, int width, int gap) {
            this.componentId = componentId;
            this.region = region;
            this.x = x;
            this.width = width;
            this.gap = gap;
        }
    }

    public static final class Result {
        public final int rowWidth;
        public final int startX;
        public final int gap;
        public final int leftWidth;
        public final int centerWidth;
        public final int rightWidth;
        private final List<Entry> entries;

        private Result(int rowWidth, int startX, int gap,
                int leftWidth, int centerWidth, int rightWidth, List<Entry> entries) {
            this.rowWidth = rowWidth;
            this.startX = startX;
            this.gap = gap;
            this.leftWidth = leftWidth;
            this.centerWidth = centerWidth;
            this.rightWidth = rightWidth;
            this.entries = Collections.unmodifiableList(new ArrayList<Entry>(entries));
        }

        public List<Entry> entries() {
            return entries;
        }

        public Entry find(SoulKeysModeLine.ComponentId id) {
            if (id == null) return null;
            for (Entry entry : entries) {
                if (entry.componentId == id) return entry;
            }
            return null;
        }
    }

    private static final class Section {
        final SoulKeysModeLineSections.Region region;
        final ArrayList<SoulKeysModeLine.ComponentId> ids =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        int[] widths;
        int width;

        Section(SoulKeysModeLineSections.Region region) {
            this.region = region;
        }
    }

    private SoulKeysModeLineLayout() {
    }

    /**
     * Anchors Left and Right to the row edges. When suggestions are present, the
     * Center becomes one panel filling the exact lane between those anchored groups.
     * The panel renderer and touch handler divide that single key into three buttons.
     */
    public static Result arrange(
            SoulKeysModeLine.Display display,
            SoulKeysModeLineConfig config,
            int viewportWidthPx,
            float density,
            int widthPercent,
            int gapDp) {
        return arrange(display, config, viewportWidthPx, density,
                widthPercent, gapDp, gapDp, 0);
    }

    /** Adds independent spacing and edge inset controls for the right panel. */
    public static Result arrange(
            SoulKeysModeLine.Display display,
            SoulKeysModeLineConfig config,
            int viewportWidthPx,
            float density,
            int widthPercent,
            int gapDp,
            int rightGapDp,
            int rightInsetDp) {
        if (display == null || config == null || viewportWidthPx <= 0 || density <= 0.0f) {
            return empty();
        }

        int rowWidth = clamp(Math.round(viewportWidthPx
                * clamp(widthPercent, 60, 100) / 100.0f), 1, viewportWidthPx);
        int gap = Math.max(0, Math.round(clamp(gapDp, 0, 14) * density));
        int rightGap = Math.max(0, Math.round(clamp(rightGapDp, 0, 14) * density));
        int rightInset = Math.max(0, Math.round(clamp(rightInsetDp, 0, 24) * density));
        rightInset = Math.min(rightInset, Math.max(0, rowWidth - 1));
        Section left = collect(display, config, SoulKeysModeLineSections.Region.LEFT);
        Section center = collect(display, config, SoulKeysModeLineSections.Region.CENTER);
        Section right = collect(display, config, SoulKeysModeLineSections.Region.RIGHT);

        if (containsSuggestions(center)) {
            int suggestionMinimum = Math.max(0, Math.round(96.0f * density));
            int sideLimit = Math.max(0,
                    (rowWidth - rightInset - suggestionMinimum - 2 * gap) / 2);
            trimSideToBudget(left, sideLimit, density, gap, false);
            trimSideToBudget(right, sideLimit, density, rightGap, true);
        }
        int leftMinimum = minimumWidth(left.ids, density, gap);
        int rightMinimum = minimumWidth(right.ids, density, rightGap);
        int centerBudgetForAnchors;
        if (containsSuggestions(center)) {
            int leftCenterGap = left.ids.isEmpty() ? 0 : gap;
            int rightCenterGap = right.ids.isEmpty() ? 0 : gap;
            centerBudgetForAnchors = Math.max(0, rowWidth - rightInset
                    - leftMinimum - rightMinimum - leftCenterGap - rightCenterGap);
        } else {
            centerBudgetForAnchors = Math.max(0,
                    rowWidth - rightInset
                            - 2 * (Math.max(leftMinimum, rightMinimum) + gap));
        }
        trimCenterToBudget(center, centerBudgetForAnchors, density, gap);

        boolean fillSuggestionPanel = false;
        int suggestionPanelOffset = 0;
        if (center.ids.isEmpty()) {
            fitPair(left, right, rowWidth - rightInset, density, gap, rightGap);
        } else {
            int centerMinimum = minimumWidth(center.ids, density, gap);
            // Reserve the three-button strip at its minimum width first.
            // Optional center labels must never consume the space needed to keep it visible.
            int centerTarget = centerMinimum;
            int sideLimit = Math.max(0,
                    (rowWidth - rightInset - centerTarget - 2 * gap) / 2);
            int leftBudget = Math.min(
                    preferredWidth(left.ids, density, gap), sideLimit);
            int rightBudget = Math.min(
                    preferredWidth(right.ids, density, rightGap), sideLimit);
            // The outer groups keep their natural widths and stay pinned to
            // their respective edges. The Center gets everything between them.
            allocate(left, leftBudget, density, gap);
            allocate(right, rightBudget, density, rightGap);
            int leftCenterGap = left.ids.isEmpty() ? 0 : gap;
            int centerRightGap = right.ids.isEmpty() ? 0 : gap;
            int centerLaneStart = left.width + leftCenterGap;
            int centerLaneWidth = Math.max(0, rowWidth - rightInset
                    - left.width - right.width - leftCenterGap - centerRightGap);
            trimCenterToBudget(center, centerLaneWidth, density, gap);
            fillSuggestionPanel = containsSuggestions(center);
            int centerAllocatedWidth = fillSuggestionPanel
                    ? centerLaneWidth
                    : Math.min(centerLaneWidth,
                            preferredWidth(center.ids, density, gap));
            allocate(center, centerAllocatedWidth, density, gap, fillSuggestionPanel);
            suggestionPanelOffset = centerLaneStart;
            if (center.ids.isEmpty()) {
                fitPair(left, right, rowWidth - rightInset, density, gap, rightGap);
            }
        }

        int startX = (viewportWidthPx - rowWidth) / 2;
        ArrayList<Entry> entries = new ArrayList<Entry>();
        append(entries, left, startX, gap);
        int centerX = startX + (rowWidth - rightInset - center.width) / 2;
        if (fillSuggestionPanel) {
            centerX = startX + suggestionPanelOffset;
        } else if (!center.ids.isEmpty()) {
            int sideInset = Math.max(left.width, right.width);
            if (sideInset > 0) sideInset += gap;
            if (config.alignment() == SoulKeysModeLineConfig.ALIGN_LEFT) {
                centerX = startX + sideInset;
            } else if (config.alignment() == SoulKeysModeLineConfig.ALIGN_RIGHT) {
                centerX = startX + rowWidth - rightInset - sideInset - center.width;
            }
        }
        append(entries, center, centerX, gap);
        append(entries, right,
                startX + rowWidth - right.width - rightInset, rightGap);

        return new Result(rowWidth, startX, gap,
                left.width, center.width, right.width, entries);
    }

    private static Result empty() {
        return new Result(0, 0, 0, 0, 0, 0, Collections.<Entry>emptyList());
    }

    private static Section collect(SoulKeysModeLine.Display display,
            SoulKeysModeLineConfig config, SoulKeysModeLineSections.Region region) {
        Section section = new Section(region);
        boolean suggestionPanelActive = region == SoulKeysModeLineSections.Region.CENTER
                && config.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                && hasValue(display, SoulKeysModeLine.ComponentId.SUGGESTIONS);
        for (SoulKeysModeLine.ComponentId id : config.sections().in(region)) {
            if (suggestionPanelActive && id != SoulKeysModeLine.ComponentId.SUGGESTIONS) {
                continue;
            }
            if (id == SoulKeysModeLine.ComponentId.LANGUAGE
                    || (config.isVisible(id) && hasValue(display, id))) {
                section.ids.add(id);
            }
        }
        return section;
    }

    private static boolean hasValue(
            SoulKeysModeLine.Display display, SoulKeysModeLine.ComponentId id) {
        SoulKeysModeLine.Component component = display.component(id);
        if (component == null || component.value == null) return false;
        if (id == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            return SoulKeysModeLineSuggestionSlots.hasAny(component.value);
        }
        return !component.value.trim().isEmpty();
    }

    private static void fitPair(Section left, Section right,
            int available, float density, int leftGap, int rightGap) {
        int sectionGap = !left.ids.isEmpty() && !right.ids.isEmpty()
                ? Math.max(0, leftGap) : 0;
        int contentAvailable = Math.max(0, available - sectionGap);
        while (minimumWidth(left.ids, density, leftGap)
                + minimumWidth(right.ids, density, rightGap) > contentAvailable) {
            int leftMinimum = minimumWidth(left.ids, density, leftGap);
            int rightMinimum = minimumWidth(right.ids, density, rightGap);
            if (leftMinimum >= rightMinimum && !left.ids.isEmpty()) {
                left.ids.remove(left.ids.size() - 1);
            } else if (right.ids.size() > 1) {
                int remove = right.ids.size() - 1;
                if (right.ids.get(remove) == SoulKeysModeLine.ComponentId.LANGUAGE) remove--;
                if (remove >= 0) right.ids.remove(remove);
                else break;
            } else if (!left.ids.isEmpty()) {
                left.ids.remove(left.ids.size() - 1);
            } else {
                break;
            }
        }
        int minLeft = minimumWidth(left.ids, density, leftGap);
        int minRight = minimumWidth(right.ids, density, rightGap);
        int extra = Math.max(0, contentAvailable - minLeft - minRight);
        int leftWeight = Math.max(0,
                preferredWidth(left.ids, density, leftGap) - minLeft);
        int rightWeight = Math.max(0,
                preferredWidth(right.ids, density, rightGap) - minRight);
        int weight = leftWeight + rightWeight;
        int leftBudget = minLeft + (weight == 0 ? 0 : extra * leftWeight / weight);
        int rightBudget = contentAvailable - leftBudget;
        allocate(left, leftBudget, density, leftGap);
        allocate(right, rightBudget, density, rightGap);
    }

    private static boolean containsSuggestions(Section section) {
        return section != null
                && section.ids.contains(SoulKeysModeLine.ComponentId.SUGGESTIONS);
    }

    private static void trimSideToBudget(Section section, int budget,
            float density, int gap, boolean preserveLanguage) {
        while (!section.ids.isEmpty()
                && minimumWidth(section.ids, density, gap) > budget) {
            int remove = section.ids.size() - 1;
            if (preserveLanguage
                    && section.ids.get(remove) == SoulKeysModeLine.ComponentId.LANGUAGE) {
                remove--;
            }
            if (remove < 0) break;
            section.ids.remove(remove);
        }
    }

    /** Keeps the three-button strip ahead of optional center labels under width pressure. */
    private static void trimCenterToBudget(
            Section section, int budget, float density, int gap) {
        while (!section.ids.isEmpty()
                && minimumWidth(section.ids, density, gap) > budget) {
            int remove = -1;
            for (int i = section.ids.size() - 1; i >= 0; i--) {
                if (section.ids.get(i) != SoulKeysModeLine.ComponentId.SUGGESTIONS) {
                    remove = i;
                    break;
                }
            }
            if (remove < 0) {
                section.ids.remove(SoulKeysModeLine.ComponentId.SUGGESTIONS);
                break;
            }
            section.ids.remove(remove);
        }
    }

    private static int minimumWidth(List<SoulKeysModeLine.ComponentId> ids,
            float density, int gap) {
        if (ids.isEmpty()) return 0;
        int total = Math.max(0, ids.size() - 1) * gap;
        for (SoulKeysModeLine.ComponentId id : ids) {
            total += Math.max(1, Math.round(minimumWidthDp(id) * density));
        }
        return total;
    }

    private static int preferredWidth(List<SoulKeysModeLine.ComponentId> ids,
            float density, int gap) {
        if (ids.isEmpty()) return 0;
        float total = Math.max(0, ids.size() - 1) * gap;
        for (SoulKeysModeLine.ComponentId id : ids) {
            total += Math.max(minimumWidthDp(id), preferredWidthDp(id)) * density;
        }
        return Math.round(total);
    }

    private static void allocate(Section section, int budget, float density, int gap) {
        allocate(section, budget, density, gap, false);
    }

    /** Allows the suggestion panel, and only that panel, to consume the full lane. */
    private static void allocate(Section section, int budget,
            float density, int gap, boolean fillAvailable) {
        int count = section.ids.size();
        section.widths = new int[count];
        section.width = 0;
        if (count == 0) return;
        int minimumTotal = minimumWidth(section.ids, density, gap);
        int available = fillAvailable
                ? Math.max(minimumTotal, budget)
                : Math.max(minimumTotal,
                        Math.min(budget, preferredWidth(section.ids, density, gap)));
        int extra = Math.max(0, available - minimumTotal);
        int weightTotal = 0;
        int[] minimums = new int[count];
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            SoulKeysModeLine.ComponentId id = section.ids.get(i);
            minimums[i] = Math.max(1, Math.round(minimumWidthDp(id) * density));
            weights[i] = Math.max(1, Math.round(
                    Math.max(1, preferredWidthDp(id) - minimumWidthDp(id)) * density));
            weightTotal += weights[i];
        }
        int assigned = 0;
        for (int i = 0; i < count; i++) {
            int share = weightTotal == 0 ? 0
                    : (int) ((long) extra * weights[i] / weightTotal);
            section.widths[i] = minimums[i] + share;
            assigned += share;
        }
        for (int i = 0; assigned < extra && i < count; i++, assigned++) {
            section.widths[i]++;
        }
        for (int width : section.widths) section.width += width;
        section.width += Math.max(0, count - 1) * gap;
    }

    private static void append(List<Entry> target, Section section, int start, int gap) {
        int x = start;
        for (int i = 0; i < section.ids.size(); i++) {
            int width = section.widths == null ? 0 : section.widths[i];
            target.add(new Entry(section.ids.get(i), section.region, x, width,
                    i + 1 < section.ids.size() ? gap : 0));
            x += width + (i + 1 < section.ids.size() ? gap : 0);
        }
    }

    public static int minimumWidthDp(SoulKeysModeLine.ComponentId id) {
        if (id == null) return 48;
        switch (id) {
        case BRAND: return 24;
        case LANGUAGE: return 44;
        case MODE: return 40;
        case STATUS: return 40;
        case ENGINE:
        case DETAIL:
        case CUSTOM: return 48;
        case LAYOUT:
        case MODIFIERS: return 44;
        case SELECTION:
        case SEARCH:
        case PREFIX: return 40;
        case POSITION: return 52;
        case SUGGESTIONS: return 96;
        default: return 40;
        }
    }

    public static int preferredWidthDp(SoulKeysModeLine.ComponentId id) {
        if (id == null) return 48;
        switch (id) {
        case BRAND: return 30;
        case LANGUAGE: return 44;
        case MODE: return 54;
        case STATUS: return 68;
        case ENGINE:
        case CUSTOM: return 72;
        case SUGGESTIONS: return 168;
        case LAYOUT:
        case DETAIL:
        case POSITION: return 66;
        case SELECTION:
        case SEARCH:
        case PREFIX:
        case MODIFIERS: return 58;
        default: return 48;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
