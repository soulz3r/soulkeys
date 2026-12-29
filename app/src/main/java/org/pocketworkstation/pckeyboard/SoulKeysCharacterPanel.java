package org.pocketworkstation.pckeyboard;

/** Curated character choices exposed from the Standard symbol keyboard. */
public final class SoulKeysCharacterPanel {
    private static final String[] LABELS = {
        "©  Copyright", "®  Registered", "™  Trademark", "°  Degree",
        "•  Bullet", "…  Ellipsis", "—  Em dash", "–  En dash",
        "→  Right arrow", "←  Left arrow", "↑  Up arrow", "↓  Down arrow",
        "✓  Check", "×  Multiply", "÷  Divide", "±  Plus/minus",
        "≠  Not equal", "≤  Less than or equal", "≥  Greater than or equal",
        "≈  Approximately", "∞  Infinity", "µ  Micro", "π  Pi",
        "λ  Lambda", "Ω  Omega", "Σ  Sigma", "Δ  Delta",
        "α  Alpha", "β  Beta", "γ  Gamma", "θ  Theta",
        "√  Square root", "∑  Summation", "∫  Integral",
        "€  Euro", "£  Pound", "¥  Yen", "₹  Rupee",
        "¢  Cent", "§  Section", "¶  Paragraph"
    };

    private static final String[] CHARACTERS = {
        "©", "®", "™", "°", "•", "…", "—", "–",
        "→", "←", "↑", "↓", "✓", "×", "÷", "±",
        "≠", "≤", "≥", "≈", "∞", "µ", "π", "λ",
        "Ω", "Σ", "Δ", "α", "β", "γ", "θ",
        "√", "∑", "∫", "€", "£", "¥", "₹", "¢", "§", "¶"
    };

    private SoulKeysCharacterPanel() {
    }

    public static int size() {
        return CHARACTERS.length;
    }

    public static String[] labels() {
        return LABELS.clone();
    }

    public static String characterAt(int index) {
        return index < 0 || index >= CHARACTERS.length ? "" : CHARACTERS[index];
    }
}
