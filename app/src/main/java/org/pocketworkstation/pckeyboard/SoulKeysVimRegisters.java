package org.pocketworkstation.pckeyboard;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Session-scoped Vim registers with characterwise/linewise values. */
public final class SoulKeysVimRegisters {
    public enum Kind { CHARACTERWISE, LINEWISE, BLOCKWISE }

    public static final class Value {
        public final String text;
        public final Kind kind;
        public final int width;

        private Value(String text, Kind kind) {
            this(text, kind, 0);
        }

        private Value(String text, Kind kind, int width) {
            this.text = text == null ? "" : text;
            this.kind = kind == null ? Kind.CHARACTERWISE : kind;
            this.width = Math.max(0, width);
        }
    }

    private final Map<String, Value> named = new HashMap<String, Value>();
    private Value unnamed = empty();
    private Value yankZero = empty();
    private Value smallDelete = empty();
    private final Value[] numberedDeletes = new Value[10];

    public SoulKeysVimRegisters() {
        for (int i = 0; i < numberedDeletes.length; i++) numberedDeletes[i] = empty();
    }

    public synchronized Value get(String name) {
        if (name == null || name.length() == 0 || "\"".equals(name)) return unnamed;
        if (name.length() != 1) return empty();
        char key = name.charAt(0);
        if (key >= 'A' && key <= 'Z') key = Character.toLowerCase(key);
        if (key >= 'a' && key <= 'z') {
            Value value = named.get(String.valueOf(key));
            return value == null ? empty() : value;
        }
        if (key == '0') return yankZero;
        if (key >= '1' && key <= '9') return numberedDeletes[key - '0'];
        if (key == '-') return smallDelete;
        if (key == '_') return empty();
        return empty();
    }

    public synchronized void yank(String text, Kind kind, String selectedRegister) {
        Value value = new Value(text, kind);
        if ("_".equals(selectedRegister)) return;
        yankZero = value;
        writeSelected(selectedRegister, value);
        unnamed = value;
    }

    public synchronized void yankBlock(String text, int width, String selectedRegister) {
        Value value = new Value(text, Kind.BLOCKWISE, width);
        if ("_".equals(selectedRegister)) return;
        yankZero = value;
        writeSelected(selectedRegister, value);
        unnamed = value;
    }

    public synchronized void deleteBlock(String text, int width, String selectedRegister) {
        Value value = new Value(text, Kind.BLOCKWISE, width);
        if ("_".equals(selectedRegister)) return;
        writeSelected(selectedRegister, value);
        unnamed = value;
    }

    public synchronized void delete(String text, Kind kind, String selectedRegister) {
        Value value = new Value(text, kind);
        if ("_".equals(selectedRegister)) return;
        if (kind == Kind.LINEWISE) {
            for (int i = 9; i >= 2; i--) numberedDeletes[i] = numberedDeletes[i - 1];
            numberedDeletes[1] = value;
        } else {
            smallDelete = value;
        }
        writeSelected(selectedRegister, value);
        unnamed = value;
    }

    public synchronized void clear() {
        named.clear();
        unnamed = empty();
        yankZero = empty();
        smallDelete = empty();
        for (int i = 0; i < numberedDeletes.length; i++) numberedDeletes[i] = empty();
    }

    public synchronized Map<String, Value> namedSnapshot() {
        return Collections.unmodifiableMap(new HashMap<String, Value>(named));
    }

    private void writeSelected(String selected, Value value) {
        if (selected == null || selected.length() != 1 || "\"".equals(selected)) return;
        char key = selected.charAt(0);
        if (key == '_') return;
        if (key >= 'A' && key <= 'Z') {
            String name = String.valueOf(Character.toLowerCase(key));
            Value previous = named.get(name);
            String text = previous == null ? value.text : previous.text + value.text;
            Kind kind = previous == null ? value.kind
                    : (previous.kind == Kind.BLOCKWISE || value.kind == Kind.BLOCKWISE
                        ? Kind.BLOCKWISE
                        : (previous.kind == Kind.LINEWISE || value.kind == Kind.LINEWISE
                            ? Kind.LINEWISE : Kind.CHARACTERWISE));
            named.put(name, new Value(text, kind,
                    Math.max(previous == null ? 0 : previous.width, value.width)));
            return;
        }
        if (key >= 'a' && key <= 'z') {
            named.put(String.valueOf(key), value);
        }
    }

    private static Value empty() {
        return new Value("", Kind.CHARACTERWISE);
    }
}
