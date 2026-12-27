package org.pocketworkstation.pckeyboard;

/** Pure validation for integer preference values imported from JSON backups. */
public final class SoulKeysBackupIntegerValidator {
    private SoulKeysBackupIntegerValidator() {
    }

    public static boolean isValid(Number value) {
        if (value == null) return false;
        double numeric = value.doubleValue();
        return !Double.isNaN(numeric)
                && !Double.isInfinite(numeric)
                && numeric >= Integer.MIN_VALUE
                && numeric <= Integer.MAX_VALUE
                && Math.rint(numeric) == numeric;
    }
}
