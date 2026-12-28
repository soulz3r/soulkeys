package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pure layout policy for independently-sized mode-line keys. */
public final class SoulKeysModeLineLayout {
    public static final class Entry {
        public final SoulKeysModeLine.ComponentId componentId;
        public final int x;
        public final int width;
        public final int gap;

        private Entry(SoulKeysModeLine.ComponentId componentId, int x, int width, int gap) {
            this.componentId = componentId;
            this.x = x;
            this.width = width;
            this.gap = gap;
        }
    }

    public static final class Result {
        public final int rowWidth;
        public final int startX;
        public final int gap;
        private final List<Entry> entries;

        private Result(int rowWidth, int startX, int gap, List<Entry> entries) {
            this.rowWidth = rowWidth;
            this.startX = startX;
            this.gap = gap;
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

    private SoulKeysModeLineLayout() {
    }

    /** Builds non-overlapping, separately tappable key bounds in configured order. */
    public static Result arrange(
            SoulKeysModeLine.Display display,
            SoulKeysModeLineConfig config,
            int viewportWidthPx,
            float density,
            int widthPercent,
            int gapDp) {
        if (display == null || config == null || viewportWidthPx <= 0 || density <= 0.0f) {
            return new Result(0, 0, 0, Collections.<Entry>emptyList());
        }
        int rowWidth = clamp(Math.round(viewportWidthPx
                * clamp(widthPercent, 60, 100) / 100.0f), 1, viewportWidthPx);
        int gap = Math.max(0, Math.round(clamp(gapDp, 0, 14) * density));
        ArrayList<SoulKeysModeLine.ComponentId> visible =
                new ArrayList<SoulKeysModeLine.ComponentId>();
        for (SoulKeysModeLine.ComponentId id : config.order()) {
            if (id == SoulKeysModeLine.ComponentId.LANGUAGE
                    || (config.isVisible(id) && hasValue(display, id))) {
                visible.add(id);
            }
        }
        if (!visible.contains(SoulKeysModeLine.ComponentId.LANGUAGE)) {
            visible.add(SoulKeysModeLine.ComponentId.LANGUAGE);
        }

        while (visible.size() > 1 && minimumWidth(visible, density, gap) > rowWidth) {
            int removeAt = -1;
            int lowestPriority = Integer.MAX_VALUE;
            for (int i = 0; i < visible.size(); i++) {
                SoulKeysModeLine.ComponentId candidate = visible.get(i);
                if (candidate == SoulKeysModeLine.ComponentId.LANGUAGE) continue;
                if (candidate.priority < lowestPriority) {
                    lowestPriority = candidate.priority;
                    removeAt = i;
                }
            }
            if (removeAt < 0) break;
            visible.remove(removeAt);
        }

        int actualGap = visible.size() > 1 ? gap : 0;
        int keyArea = Math.max(1, rowWidth - actualGap * Math.max(0, visible.size() - 1));
        int[] widths = allocateWidths(visible, keyArea, density);
        int freeSpace = Math.max(0, viewportWidthPx - rowWidth);
        int start = config.alignment() == 1 ? freeSpace / 2
                : (config.alignment() == 2 ? freeSpace : 0);
        ArrayList<Entry> entries = new ArrayList<Entry>(visible.size());
        int x = start;
        for (int i = 0; i < visible.size(); i++) {
            int width = Math.max(1, widths[i]);
            entries.add(new Entry(visible.get(i), x, width, actualGap));
            x += width + actualGap;
        }
        return new Result(rowWidth, start, actualGap, entries);
    }

    private static boolean hasValue(
            SoulKeysModeLine.Display display, SoulKeysModeLine.ComponentId id) {
        SoulKeysModeLine.Component component = display.component(id);
        return component != null && component.value != null
                && !component.value.trim().isEmpty();
    }

    private static int minimumWidth(
            List<SoulKeysModeLine.ComponentId> ids, float density, int gap) {
        int total = Math.max(0, ids.size() - 1) * gap;
        for (SoulKeysModeLine.ComponentId id : ids) {
            total += Math.round(minimumWidthDp(id) * density);
        }
        return total;
    }

    private static int[] allocateWidths(
            List<SoulKeysModeLine.ComponentId> ids, int available, float density) {
        int count = ids.size();
        int[] widths = new int[count];
        if (count == 0) return widths;
        int minimumTotal = 0;
        int weightTotal = 0;
        int[] minimums = new int[count];
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            SoulKeysModeLine.ComponentId id = ids.get(i);
            minimums[i] = Math.max(1, Math.round(minimumWidthDp(id) * density));
            int preferred = Math.max(minimums[i],
                    Math.round(preferredWidthDp(id) * density));
            weights[i] = preferred - minimums[i];
            minimumTotal += minimums[i];
            weightTotal += weights[i];
        }
        int extra = Math.max(0, available - minimumTotal);
        int assignedExtra = 0;
        for (int i = 0; i < count; i++) {
            int share = weightTotal == 0 ? 0 : (int) ((long) extra * weights[i] / weightTotal);
            widths[i] = minimums[i] + share;
            assignedExtra += share;
        }
        int remainder = extra - assignedExtra;
        for (int i = 0; i < count && remainder > 0; i++, remainder--) {
            widths[i]++;
        }
        if (minimumTotal > available) {
            int remaining = available;
            for (int i = 0; i < count; i++) {
                int slotsLeft = count - i;
                widths[i] = Math.max(1, remaining / slotsLeft);
                remaining -= widths[i];
            }
        }
        return widths;
    }

    public static int minimumWidthDp(SoulKeysModeLine.ComponentId id) {
        if (id == null) return 36;
        switch (id) {
        case BRAND:
        case LANGUAGE:
            return 36;
        case MODE:
        case SELECTION:
        case SEARCH:
        case PREFIX:
            return 40;
        case STATUS:
        case LAYOUT:
        case MODIFIERS:
            return 44;
        case ENGINE:
        case DETAIL:
        case CUSTOM:
            return 48;
        case SUGGESTIONS:
        case POSITION:
        default:
            return 52;
        }
    }

    public static int preferredWidthDp(SoulKeysModeLine.ComponentId id) {
        if (id == null) return 48;
        switch (id) {
        case BRAND:
        case LANGUAGE:
            return 42;
        case MODE:
            return 54;
        case STATUS:
        case ENGINE:
        case SUGGESTIONS:
        case CUSTOM:
            return 72;
        case LAYOUT:
        case DETAIL:
        case POSITION:
            return 66;
        case SELECTION:
        case SEARCH:
        case PREFIX:
        case MODIFIERS:
        default:
            return 58;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
