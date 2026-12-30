package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Authoritative catalog of Vim motion sequences understood by the parser.
 *
 * Navigation actions such as n/N, mark jumps and search-word commands remain
 * separate because Vim does not treat every cursor-changing command as a
 * motion in operator-pending grammar.
 */
public final class SoulKeysVimMotionRegistry {
    public enum Provider { DOCUMENT, VIEWPORT, SEARCH_SELECTION, EDITOR_SEMANTIC }

    public enum Group {
        HORIZONTAL, VERTICAL, WORD, LINE, PARAGRAPH, SENTENCE,
        SECTION, DELIMITER, SEARCH, STRUCTURAL
    }

    public enum RangeSemantics {
        CHARACTERWISE_EXCLUSIVE,
        CHARACTERWISE_INCLUSIVE,
        LINEWISE,
        SEARCH_SELECTION,
        DYNAMIC
    }

    public static final class Spec {
        public final String sequence;
        public final Provider provider;
        public final Group group;
        public final RangeSemantics rangeSemantics;
        public final boolean acceptsCount;
        public final boolean supportsOperator;
        public final boolean supportsVisual;

        private Spec(String sequence, Provider provider, Group group,
                RangeSemantics rangeSemantics, boolean acceptsCount,
                boolean supportsOperator, boolean supportsVisual) {
            this.sequence = sequence;
            this.provider = provider;
            this.group = group;
            this.rangeSemantics = rangeSemantics;
            this.acceptsCount = acceptsCount;
            this.supportsOperator = supportsOperator;
            this.supportsVisual = supportsVisual;
        }
    }

    private static final Map<String, Spec> BY_SEQUENCE;
    private static final List<Spec> ALL;
    private static final Set<String> SEQUENCES;

    static {
        LinkedHashMap<String, Spec> entries = new LinkedHashMap<String, Spec>();
        add(entries, Group.HORIZONTAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "h", "l", "|", "go");
        add(entries, Group.HORIZONTAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, false, "0", "^");
        add(entries, Group.VERTICAL, RangeSemantics.LINEWISE,
                Provider.DOCUMENT, true, "j", "k", "+", "-", "_");
        add(entries, Group.VERTICAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.VIEWPORT, true, "gj", "gk", "g0", "gm");
        add(entries, Group.VERTICAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.VIEWPORT, false, "g^");
        add(entries, Group.LINE, RangeSemantics.CHARACTERWISE_INCLUSIVE,
                Provider.VIEWPORT, true, "g$");
        add(entries, Group.VERTICAL, RangeSemantics.LINEWISE,
                Provider.VIEWPORT, true, "H", "M", "L");
        add(entries, Group.LINE, RangeSemantics.CHARACTERWISE_INCLUSIVE,
                Provider.DOCUMENT, true, "$", "g_", "e", "E", "ge", "gE", "f", "t", "%");
        add(entries, Group.HORIZONTAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "F", "T", ";", ",");
        add(entries, Group.WORD, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "w", "W", "b", "B");
        add(entries, Group.LINE, RangeSemantics.LINEWISE,
                Provider.DOCUMENT, true, "gg", "G");
        add(entries, Group.LINE, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "gM");
        add(entries, Group.PARAGRAPH, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "{", "}");
        add(entries, Group.SENTENCE, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "(", ")");
        add(entries, Group.SECTION, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "[[", "]]", "][", "[]");
        add(entries, Group.DELIMITER, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.DOCUMENT, true, "[(", "[{", "])", "]}");
        add(entries, Group.STRUCTURAL, RangeSemantics.CHARACTERWISE_EXCLUSIVE,
                Provider.EDITOR_SEMANTIC, true, "[m", "[M", "]m", "]M");
        add(entries, Group.SEARCH, RangeSemantics.SEARCH_SELECTION,
                Provider.SEARCH_SELECTION, true, "gn", "gN");

        BY_SEQUENCE = Collections.unmodifiableMap(entries);
        ArrayList<Spec> all = new ArrayList<Spec>(entries.values());
        ALL = Collections.unmodifiableList(all);
        SEQUENCES = Collections.unmodifiableSet(
                new LinkedHashSet<String>(entries.keySet()));
    }

    private SoulKeysVimMotionRegistry() {
    }

    private static void add(Map<String, Spec> entries, Group group,
            RangeSemantics rangeSemantics, Provider provider, boolean count,
            String... sequences) {
        for (String sequence : sequences) {
            if (entries.containsKey(sequence)) {
                throw new IllegalStateException("Duplicate Vim motion: " + sequence);
            }
            entries.put(sequence, new Spec(sequence, provider, group,
                    rangeSemantics, count, true, true));
        }
    }

    public static Spec get(String sequence) {
        return sequence == null ? null : BY_SEQUENCE.get(sequence);
    }

    public static List<Spec> all() {
        return ALL;
    }

    public static Set<String> sequences() {
        return SEQUENCES;
    }

    public static boolean isMotion(String sequence) {
        return BY_SEQUENCE.containsKey(sequence);
    }

    public static boolean requiresViewport(String sequence) {
        Spec spec = get(sequence);
        return spec != null && spec.provider == Provider.VIEWPORT;
    }

    public static boolean requiresSearchSelection(String sequence) {
        Spec spec = get(sequence);
        return spec != null && spec.provider == Provider.SEARCH_SELECTION;
    }

    public static boolean requiresSemanticProvider(String sequence) {
        Spec spec = get(sequence);
        return spec != null && spec.provider == Provider.EDITOR_SEMANTIC;
    }
}
