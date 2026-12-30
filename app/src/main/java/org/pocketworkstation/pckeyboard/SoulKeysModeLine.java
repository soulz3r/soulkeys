package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Live, renderer-independent editor status and key-hint model. */
public final class SoulKeysModeLine {
    /** Stable identities for the seventh-row components. */
    public enum ComponentId {
        BRAND("brand"), MODE("mode"), STATUS("status"),
        ENGINE("engine"), LAYOUT("layout"), DETAIL("detail"), SUGGESTIONS("suggestions"),
        POSITION("position"), SELECTION("selection"), SEARCH("search"),
        PREFIX("prefix"), MODIFIERS("modifiers"),
        CUSTOM("custom"), LANGUAGE("language");

        public final String key;
        ComponentId(String key) {
            this.key = key;
        }
    }

    /** Immutable renderer-ready value for one independent mode-line component. */
    public static final class Component {
        public final ComponentId id;
        public final String value;
        private Component(ComponentId id, String value) {
            this.id = id;
            this.value = value == null ? "" : value;
        }
    }

    /** Immutable snapshot. Legacy fields remain read-only aliases for guide compatibility. */
    public static final class Display {
        public final String label;
        public final String hint;
        public final String detail;
        public final String position;
        public final String suggestions;
        private final List<Component> components;
        public final int density;
        public final int alignment;

        public Display(String label, String hint, String detail,
                String position, String suggestions) {
            this(label, hint, detail, position, suggestions,
                    defaultComponents(label, hint, detail, position, suggestions),
                    SoulKeysModeLineConfig.DEFAULT_DENSITY,
                    SoulKeysModeLineConfig.DEFAULT_ALIGNMENT);
        }

        private Display(String label, String hint, String detail,
                String position, String suggestions, List<Component> components,
                int density, int alignment) {
            this.label = safe(label);
            this.hint = safe(hint);
            this.detail = safe(detail);
            this.position = safe(position);
            this.suggestions = suggestions == null ? "" : suggestions;
            this.components = Collections.unmodifiableList(
                    new ArrayList<Component>(components));
            this.density = Math.max(0, Math.min(2, density));
            this.alignment = Math.max(0, Math.min(2, alignment));
        }

        private static List<Component> defaultComponents(
                String label, String hint, String detail,
                String position, String suggestions) {
            ArrayList<Component> result = new ArrayList<Component>();
            result.add(new Component(ComponentId.BRAND, ">_"));
            result.add(new Component(ComponentId.MODE, label));
            result.add(new Component(ComponentId.STATUS, hint));
            result.add(new Component(ComponentId.ENGINE, ""));
            result.add(new Component(ComponentId.LAYOUT, ""));
            result.add(new Component(ComponentId.DETAIL, detail));
            result.add(new Component(ComponentId.SUGGESTIONS, suggestions));
            result.add(new Component(ComponentId.POSITION, position));
            result.add(new Component(ComponentId.SELECTION, ""));
            result.add(new Component(ComponentId.SEARCH, ""));
            result.add(new Component(ComponentId.PREFIX, ""));
            result.add(new Component(ComponentId.MODIFIERS, ""));
            result.add(new Component(ComponentId.CUSTOM, ""));
            result.add(new Component(ComponentId.LANGUAGE, ""));
            return result;
        }

        /** Components are returned in the stable default visual order. */
        public List<Component> components() {
            return components;
        }

        public Component component(ComponentId id) {
            if (id == null) return null;
            for (Component component : components) {
                if (component.id == id) return component;
            }
            return null;
        }

        public String componentText(ComponentId id) {
            Component component = component(id);
            return component == null ? "" : component.value;
        }

        /** Applies the configured order, visibility set and density. */
        public Display withConfiguration(SoulKeysModeLineConfig config) {
            if (config == null) return this;
            ArrayList<Component> configured = new ArrayList<Component>();
            for (SoulKeysModeLineSections.Region region
                    : SoulKeysModeLineSections.Region.values()) {
                for (ComponentId id : config.sections().in(region)) {
                    if (id != ComponentId.LANGUAGE && !config.isVisible(id)) continue;
                    Component current = component(id);
                    if (current != null) configured.add(current);
                }
            }
            return new Display(label, hint, detail, position, suggestions,
                    configured, config.density(), config.alignment());
        }

        /** Returns a new snapshot with one component value replaced. */
        public Display with(ComponentId id, String value) {
            if (id == null) return this;
            ArrayList<Component> updated = new ArrayList<Component>(components.size());
            boolean replaced = false;
            for (Component component : components) {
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
            case MODE:
                nextLabel = safe(value);
                break;
            case STATUS:
                nextHint = safe(value);
                break;
            case DETAIL:
                nextDetail = safe(value);
                break;
            case POSITION:
                nextPosition = safe(value);
                break;
            case SUGGESTIONS:
                nextSuggestions = value == null ? "" : value;
                break;
            case BRAND:
            case ENGINE:
            case LAYOUT:
            case SELECTION:
            case SEARCH:
            case PREFIX:
            case MODIFIERS:
            case CUSTOM:
            case LANGUAGE:
            default:
                break;
            }
            return new Display(nextLabel, nextHint, nextDetail,
                    nextPosition, nextSuggestions, updated, density, alignment);
        }
    }
    private SoulKeysModeLine() {
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld) {
        return describe(editorMode, terminalOwned, restricted, pendingPrefix,
                searching, searchBackward, searchQuery, markSet, controlHeld,
                altHeld, "", "");
    }

    public static Display describe(
            String editorMode, boolean terminalOwned, boolean restricted,
            String pendingPrefix, boolean searching, boolean searchBackward,
            String searchQuery, boolean markSet, boolean controlHeld, boolean altHeld,
            String cursorPosition, String availableBindings) {
        String engine = editorMode == null ? "default" : editorMode.trim().toLowerCase();
        if ("emacs".equals(engine) || "vim".equals(engine)) engine = "readline";
        String position = safe(cursorPosition);
        String suggestions = safe(availableBindings);
        if ("vim".equals(engine)) {
            Display vim = vim("NORMAL", pendingPrefix);
            return new Display(vim.label, vim.hint, vim.detail, position, "");
        }
        if ("readline".equals(engine)) {
            if (restricted) return new Display("⌘", "PRIVATE", "PROTECTED", "", "");
            if (terminalOwned) return new Display("⌘", "HOST", "TERMINAL", "", "");
            if (searching) return new Display("⌘",
                    searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 12),
                    position, "");
            if (pendingPrefix != null && !pendingPrefix.isEmpty())
                return new Display("⌘", pendingPrefix.toUpperCase(), "",
                        "", suggestions);
            if (controlHeld) return new Display("⌘", "CTRL", "HELD", position, "");
            if (altHeld) return new Display("⌘", "ALT", "HELD", position, "");
            return new Display("⌘", "", "", position, "");
        }
        if ("emacs".equals(engine)) {
            if (restricted) return new Display("E", "PRIVATE", "PROTECTED", "", "");
            if (terminalOwned) return new Display("E", "HOST", "TERMINAL", "", "");
            if (searching) return new Display("E",
                    searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 12),
                    position, "");
            if (pendingPrefix != null && !pendingPrefix.isEmpty())
                return new Display("E", pendingPrefix.toUpperCase(), "",
                        "", suggestions);
            if (controlHeld) return new Display("E", "CTRL", "HELD", position, "");
            if (altHeld) return new Display("E", "ALT", "HELD", position, "");
            if (markSet) return new Display("E", "MARK", "SET", position, "");
            return new Display("E", "", "", position, "");
        }
        if (restricted) return new Display("S", "PRIVATE", "PROTECTED", "", "");
        if (terminalOwned) return new Display("S", "HOST", "TERMINAL", "", "");
        if (searching) return new Display("S",
                searchBackward ? "REVERSE" : "SEARCH", compact(searchQuery, 12),
                position, "");
        if (pendingPrefix != null && !pendingPrefix.isEmpty()) {
            return new Display("S", pendingPrefix.toUpperCase(), "", position, suggestions);
        }
        if (controlHeld) return new Display("S", "CTRL", "HELD", position, "");
        if (altHeld) return new Display("S", "ALT", "HELD", position, "");
        if (markSet) return new Display("S", "MARK", "SET", position, "");
        return new Display("S", "", "", position, suggestions);
    }

    /** Compact line/column position calculated only from a complete, permitted editor snapshot. */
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

    /** Applies the selected compact position format to a complete cursor snapshot. */
    public static String formatCursorPosition(String value, String format) {
        if (value == null || value.trim().isEmpty()) return "";
        int lineStart = value.indexOf("Ln ");
        int columnStart = value.indexOf("Col ");
        int separator = value.indexOf(" · ");
        if (lineStart < 0 || columnStart < 0 || separator < 0) return value;
        String line = value.substring(lineStart + 3, separator).trim();
        String column = value.substring(columnStart + 4).trim();
        if ("compact".equals(format)) return line + ":" + column;
        if ("line-only".equals(format)) return "Ln " + line;
        if ("column-only".equals(format)) return "Col " + column;
        if ("short".equals(format)) return "L" + line + ":C" + column;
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
                || (codePoint >= 0xE0100 && codePoint <= 0xE01EF)) {
            return 0;
        }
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
                || (codePoint >= 0x20000 && codePoint <= 0x3FFFD))) {
            return 2;
        }
        return 1;
    }

    /** Shared renderer entry point for Vim's modal states when that engine is enabled. */
    public static Display vim(String modalState, String pendingSequence) {
        String state = modalState == null ? "NORMAL" : modalState.trim().toUpperCase();
        if ("NORMAL".equals(state) || "INSERT".equals(state) || "VISUAL".equals(state)
                || "OPERATOR".equals(state) || "REPLACE".equals(state)
                || "COMMAND".equals(state)) {
            if (pendingSequence != null && !pendingSequence.isEmpty())
                return new Display("V", "NEXT", compact(pendingSequence, 6), "", "");
            return new Display("V", state, "", "", "");
        }
        return new Display("V", "NOT READY", "", "", "");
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
