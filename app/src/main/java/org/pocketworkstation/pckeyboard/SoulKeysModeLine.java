package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Live editor state and immutable display snapshots for the seventh row. */
public final class SoulKeysModeLine {
    /** Stable component identities. The priority field remains only for old callers. */
    public enum ComponentId {
        BRAND("brand", 100),
        MODE("mode", 95),
        STATUS("status", 100),
        DETAIL("detail", 65),
        PREFIX("prefix", 70),
        MODIFIERS("modifiers", 60),
        SEARCH("search", 75),
        SELECTION("selection", 55),
        SUGGESTIONS("suggestions", 45),
        POSITION("position", 30),
        LANGUAGE("language", 110),
        CUSTOM_TEXT("custom", 10);

        public final String key;
        /** @deprecated Layout no longer drops components by priority. */
        @Deprecated public final int priority;

        ComponentId(String key, int priority) {
            this.key = key;
            this.priority = priority;
        }
    }

    /** Immutable, renderer-ready component value. */
    public static final class Component {
        public final ComponentId id;
        public final String value;
        /** @deprecated Layout no longer drops components by priority. */
        @Deprecated public final int priority;

        private Component(ComponentId id, String value) {
            this.id = id;
            this.value = value == null ? "" : value;
            this.priority = id.priority;
        }
    }

    /** Snapshot with independent, ordered left, center and right component regions. */
    public static final class Display {
        public final String label;
        public final String hint;
        public final String detail;
        public final String position;
        public final String suggestions;
        public final int density;
        public final int alignment;
        public final boolean separators;

        private final List<Component> allComponents;
        private final List<Component> components;
        private final List<Component> left;
        private final List<Component> center;
        private final List<Component> right;

        public Display(String label, String hint, String detail,
                String position, String suggestions) {
            this(label, hint, detail, position, suggestions,
                    defaultComponents(label, hint, detail, position, suggestions),
                    null, null, null, null, DEFAULT_DENSITY, false);
        }

        private Display(String label, String hint, String detail,
                String position, String suggestions, List<Component> allComponents,
                List<Component> components, List<Component> left,
                List<Component> center, List<Component> right,
                int density, boolean separators) {
            this.label = safe(label);
            this.hint = safe(hint);
            this.detail = safe(detail);
            this.position = safe(position);
            this.suggestions = safe(suggestions);
            this.allComponents = immutable(allComponents);
            this.components = components == null ? this.allComponents : immutable(components);
            this.left = left == null ? Collections.<Component>emptyList() : immutable(left);
            this.center = center == null ? Collections.<Component>emptyList() : immutable(center);
            this.right = right == null ? Collections.<Component>emptyList() : immutable(right);
            this.density = Math.max(0, Math.min(2, density));
            this.alignment = SoulKeysModeLineConfig.DEFAULT_ALIGNMENT;
            this.separators = separators;
        }

        private static List<Component> immutable(List<Component> value) {
            return Collections.unmodifiableList(new ArrayList<Component>(value));
        }

        private static List<Component> defaultComponents(
                String label, String hint, String detail,
                String position, String suggestions) {
            ArrayList<Component> result = new ArrayList<Component>();
            result.add(new Component(ComponentId.BRAND, "SK"));
            result.add(new Component(ComponentId.MODE, label));
            String status = "READY".equalsIgnoreCase(safe(hint)) ? "" : hint;
            result.add(new Component(ComponentId.STATUS, status));
            result.add(new Component(ComponentId.DETAIL, detail));
            result.add(new Component(ComponentId.PREFIX, ""));
            result.add(new Component(ComponentId.MODIFIERS, ""));
            result.add(new Component(ComponentId.SEARCH, ""));
            result.add(new Component(ComponentId.SELECTION, ""));
            result.add(new Component(ComponentId.SUGGESTIONS, suggestions));
            result.add(new Component(ComponentId.POSITION, position));
            result.add(new Component(ComponentId.LANGUAGE, ""));
            result.add(new Component(ComponentId.CUSTOM_TEXT, ""));
            return result;
        }

        /** Flattened visible components in their configured section order. */
        public List<Component> components() {
            return components;
        }

        public List<Component> leftComponents() { return left; }
        public List<Component> centerComponents() { return center; }
        public List<Component> rightComponents() { return right; }

        public Component component(ComponentId id) {
            if (id == null) return null;
            for (Component component : allComponents) {
                if (component.id == id) return component;
            }
            return null;
        }

        public String componentText(ComponentId id) {
            Component component = component(id);
            return component == null ? "" : component.value;
        }

        /** Builds the three independent visual regions from the user's configuration. */
        public Display withConfiguration(SoulKeysModeLineConfig config) {
            if (config == null) return this;
            ArrayList<Component> leftValues = configuredValues(config.left(), config);
            ArrayList<Component> centerValues = configuredValues(config.center(), config);
            ArrayList<Component> rightValues = configuredValues(config.right(), config);
            ArrayList<Component> visibleValues = new ArrayList<Component>();
            visibleValues.addAll(leftValues);
            visibleValues.addAll(centerValues);
            visibleValues.addAll(rightValues);
            ArrayList<Component> configuredAll = new ArrayList<Component>(allComponents);
            boolean customFound = false;
            for (int i = 0; i < configuredAll.size(); i++) {
                if (configuredAll.get(i).id == ComponentId.CUSTOM_TEXT) {
                    configuredAll.set(i, new Component(
                            ComponentId.CUSTOM_TEXT, config.customText()));
                    customFound = true;
                    break;
                }
            }
            if (!customFound) {
                configuredAll.add(new Component(ComponentId.CUSTOM_TEXT, config.customText()));
            }
            return new Display(label, hint, detail, position, suggestions,
                    configuredAll, visibleValues, leftValues, centerValues, rightValues,
                    config.density(), config.separators());
        }

        private ArrayList<Component> configuredValues(
                List<ComponentId> order, SoulKeysModeLineConfig config) {
            ArrayList<Component> result = new ArrayList<Component>();
            for (ComponentId id : order) {
                if (!config.isVisible(id)) continue;
                if (id == ComponentId.CUSTOM_TEXT) {
                    result.add(new Component(id, config.customText()));
                    continue;
                }
                Component value = component(id);
                if (value != null && (id == ComponentId.LANGUAGE
                        || id == ComponentId.STATUS || !value.value.isEmpty())) {
                    result.add(value);
                }
            }
            return result;
        }

        /** Copy-on-write value update, including legacy display aliases. */
        public Display with(ComponentId id, String value) {
            if (id == null) return this;
            ArrayList<Component> updated = new ArrayList<Component>(allComponents.size());
            boolean replaced = false;
            for (Component component : allComponents) {
                if (component.id == id) {
                    updated.add(new Component(id, value));
                    replaced = true;
                } else {
                    updated.add(component);
                }
            }
            if (!replaced) updated.add(new Component(id, value));

            String nextLabel = label;
            String nextHint = hint;
            String nextDetail = detail;
            String nextPosition = position;
            String nextSuggestions = suggestions;
            switch (id) {
            case MODE: nextLabel = safe(value); break;
            case STATUS: nextHint = safe(value); break;
            case DETAIL: nextDetail = safe(value); break;
            case POSITION: nextPosition = safe(value); break;
            case SUGGESTIONS: nextSuggestions = safe(value); break;
            default: break;
            }
            return new Display(nextLabel, nextHint, nextDetail, nextPosition,
                    nextSuggestions, updated, null, null, null, null, density, separators);
        }
    }

    /** Measured bounds for the three independently anchored mode-line sections. */
    public static final class SectionLayout {
        public final float leftWidth;
        public final float centerLeft;
        public final float centerWidth;
        public final float rightWidth;

        private SectionLayout(float leftWidth, float centerLeft,
                float centerWidth, float rightWidth) {
            this.leftWidth = leftWidth;
            this.centerLeft = centerLeft;
            this.centerWidth = centerWidth;
            this.rightWidth = rightWidth;
        }
    }

    /**
     * Calculates non-overlapping section lanes while keeping Center on the
     * midpoint of the complete content area, never in the leftover side lane.
     */
    public static SectionLayout layoutSections(
            float contentLeft, float contentRight,
            float leftNatural, float centerNatural, float rightNatural,
            float sectionGap) {
        float width = Math.max(0.0f, contentRight - contentLeft);
        float leftRequested = finiteNonNegative(leftNatural);
        float centerRequested = finiteNonNegative(centerNatural);
        float rightRequested = finiteNonNegative(rightNatural);
        float gap = finiteNonNegative(sectionGap);
        float midpoint = contentLeft + width * 0.5f;

        if (centerRequested > 0.0f) {
            float centerWidth = Math.min(width, centerRequested);
            float sideLimit = Math.max(0.0f, (width - centerWidth) * 0.5f - gap);
            return new SectionLayout(
                    Math.min(leftRequested, sideLimit),
                    midpoint - centerWidth * 0.5f,
                    centerWidth,
                    Math.min(rightRequested, sideLimit));
        }

        float leftWidth;
        float rightWidth;
        if (leftRequested > 0.0f && rightRequested > 0.0f) {
            float sideLimit = Math.max(0.0f, (width - gap) * 0.5f);
            leftWidth = Math.min(leftRequested, sideLimit);
            rightWidth = Math.min(rightRequested, sideLimit);
        } else {
            leftWidth = Math.min(leftRequested, width);
            rightWidth = Math.min(rightRequested, width);
        }
        return new SectionLayout(leftWidth, midpoint, 0.0f, rightWidth);
    }

    private static float finiteNonNegative(float value) {
        return Float.isNaN(value) || Float.isInfinite(value)
                ? 0.0f : Math.max(0.0f, value);
    }

    private static final int DEFAULT_DENSITY = SoulKeysModeLineConfig.DEFAULT_DENSITY;

    private SoulKeysModeLine() { }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld) {
        return describe(editorMode, terminalOwned, restricted, pendingPrefix,
                searching, searchBackward, searchQuery, markSet, controlHeld, altHeld, "", "");
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld,
            String cursorPosition, String availableBindings) {
        String engine = editorMode == null ? "default"
                : editorMode.trim().toLowerCase(java.util.Locale.ROOT);
        String mode = "standard";
        if ("readline".equals(engine)) mode = "readline";
        else if ("emacs".equals(engine)) mode = "emacs";
        else if ("vim".equals(engine)) mode = "vim";
        String status = "";
        String detail = "";
        if (restricted) {
            status = "PRIVATE";
            detail = "PROTECTED";
        } else if (terminalOwned) {
            status = "HOST";
            detail = "TERMINAL";
        } else if (searching) {
            status = searchBackward ? "REVERSE" : "SEARCH";
            detail = compact(searchQuery, 12);
        } else if (pendingPrefix != null && !pendingPrefix.isEmpty()) {
            status = "PREFIX";
        } else if (controlHeld && altHeld) {
            status = "CTRL+ALT";
        } else if (controlHeld) {
            status = "CTRL";
        } else if (altHeld) {
            status = "ALT";
        } else if (markSet) {
            status = "MARK";
        }

        String label = "STD";
        if ("readline".equals(mode)) label = "RL";
        else if ("emacs".equals(mode)) label = "EM";
        else if ("vim".equals(mode)) label = "VIM";
        Display display = new Display(label, status, detail,
                restricted || terminalOwned ? "" : cursorPosition,
                restricted || terminalOwned || searching ? "" : availableBindings);
        display = display.with(ComponentId.PREFIX,
                restricted || terminalOwned ? "" : safe(pendingPrefix).toUpperCase(java.util.Locale.ROOT));
        display = display.with(ComponentId.SEARCH,
                restricted || terminalOwned || !searching ? "" : compact(searchQuery, 18));
        display = display.with(ComponentId.MODIFIERS,
                restricted || terminalOwned ? ""
                        : (controlHeld && altHeld ? "CTRL+ALT"
                                : (controlHeld ? "CTRL" : (altHeld ? "ALT" : ""))));
        display = display.with(ComponentId.SELECTION,
                restricted || terminalOwned || !markSet ? "" : "MARK");
        return display;
    }

    /** Compact line/column position calculated from a complete permitted editor snapshot. */
    public static String cursorPosition(CharSequence text, int cursor) {
        if (text == null || cursor < 0 || cursor > text.length()) return "";
        int line = 1;
        int column = 1;
        int offset = 0;
        while (offset < cursor) {
            int codePoint = Character.codePointAt(text, offset);
            int width = Character.charCount(codePoint);
            if (offset + width > cursor) break;
            if (codePoint == '\n') {
                line++;
                column = 1;
            } else if (codePoint == '\r') {
                // CR is part of CRLF and does not add a visible column.
            } else if (codePoint == '\t') {
                int zeroBased = column - 1;
                column = ((zeroBased / 8) + 1) * 8 + 1;
            } else {
                column += displayWidth(codePoint);
            }
            offset += width;
        }
        return "Ln " + line + " · Col " + column;
    }

    private static int displayWidth(int codePoint) {
        int type = Character.getType(codePoint);
        if (type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || Character.isISOControl(codePoint)
                || codePoint == 0x200D
                || (codePoint >= 0xFE00 && codePoint <= 0xFE0F)
                || (codePoint >= 0xE0100 && codePoint <= 0xE01EF)) return 0;
        if (codePoint >= 0x1100 && (
                codePoint <= 0x115F
                || codePoint == 0x2329 || codePoint == 0x232A
                || (codePoint >= 0x2E80 && codePoint <= 0xA4CF && codePoint != 0x303F)
                || (codePoint >= 0xAC00 && codePoint <= 0xD7A3)
                || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                || (codePoint >= 0xFE10 && codePoint <= 0xFE19)
                || (codePoint >= 0xFE30 && codePoint <= 0xFE6F)
                || (codePoint >= 0xFF00 && codePoint <= 0xFF60)
                || (codePoint >= 0xFFE0 && codePoint <= 0xFFE6)
                || (codePoint >= 0x1F300 && codePoint <= 0x1FAFF)
                || (codePoint >= 0x20000 && codePoint <= 0x3FFFD))) return 2;
        return 1;
    }

    public static Display vim(String modalState, String pendingSequence) {
        String state = modalState == null ? "NORMAL"
                : modalState.trim().toUpperCase(java.util.Locale.ROOT);
        if (!("NORMAL".equals(state) || "INSERT".equals(state) || "VISUAL".equals(state)
                || "OPERATOR".equals(state) || "REPLACE".equals(state)
                || "COMMAND".equals(state))) {
            state = "NOT READY";
        }
        String detail = pendingSequence == null || pendingSequence.isEmpty()
                ? "" : compact(pendingSequence, 6);
        Display display = new Display("VIM", state, detail, "", "");
        return display.with(ComponentId.PREFIX, detail);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static String compact(String value, int maxCodePoints) {
        if (value == null || value.isEmpty()) return "";
        int count = value.codePointCount(0, value.length());
        if (count <= maxCodePoints) return value;
        int end = value.offsetByCodePoints(0, maxCodePoints);
        return value.substring(0, end) + "…";
    }
}
