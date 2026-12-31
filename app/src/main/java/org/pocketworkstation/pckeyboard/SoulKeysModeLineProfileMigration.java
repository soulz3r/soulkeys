package org.pocketworkstation.pckeyboard;

/** Pure compatibility migration for saved mode-line profile defaults. */
final class SoulKeysModeLineProfileMigration {
    static final class Result {
        final String visible;
        final String rightPositionFormat;
        final String rightLanguageStyle;
        final int sectionVersion;

        Result(String visible, String rightPositionFormat,
                String rightLanguageStyle, int sectionVersion) {
            this.visible = visible;
            this.rightPositionFormat = rightPositionFormat;
            this.rightLanguageStyle = rightLanguageStyle;
            this.sectionVersion = sectionVersion;
        }
    }

    private SoulKeysModeLineProfileMigration() {
    }

    static Result migrate(String visible,
            boolean hasPositionFormat, String storedPositionFormat,
            boolean hasLanguageStyle, String storedLanguageStyle,
            int storedVersion, int currentVersion) {
        String nextVisible = visible == null ? "" : visible;
        String positionFormat = hasPositionFormat && storedPositionFormat != null
                ? storedPositionFormat : "column-only";
        String languageStyle = hasLanguageStyle && storedLanguageStyle != null
                ? storedLanguageStyle : "globe-code";
        int nextVersion = storedVersion;
        if (storedVersion < currentVersion) {
            // The position component was introduced in profile schema 5. Later
            // cursor-format migrations must not rewrite a user's visibility choices.
            if (storedVersion < SoulKeysModeLineConfig.POSITION_COMPONENT_CONFIG_VERSION
                    && !(("," + nextVisible + ",").contains(",position,"))) {
                nextVisible = nextVisible.isEmpty()
                        ? "position" : nextVisible + ",position";
            }
            nextVersion = currentVersion;
        }
        return new Result(nextVisible, positionFormat, languageStyle, nextVersion);
    }
}
