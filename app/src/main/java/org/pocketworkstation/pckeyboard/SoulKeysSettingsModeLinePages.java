package org.pocketworkstation.pckeyboard;

import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Settings controls for the configurable seventh-row mode line. */
final class SoulKeysSettingsModeLinePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsModeLinePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void build(LinearLayout root) {
        addModeLineConfiguration(root);
    }

    private SoulKeysModeLineConfig currentModeLineConfig() {
        return SoulKeysModeLineConfig.fromStorage(
                host.prefs.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                host.prefs.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE),
                host.prefs.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_DENSITY),
                host.prefs.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
    }

    private void saveModeLineConfig(SoulKeysModeLineConfig config) {
        host.prefs.edit()
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, config.alignment())
                .apply();
        String profileId = SoulKeysProfileStore.activeId(host.prefs);
        if (profileId != null) {
            SoulKeysProfileStore.captureModeLineProfile(host.prefs, profileId);
        }
        host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
    }

    private String modeLineComponentLabel(SoulKeysModeLine.ComponentId id) {
        switch (id) {
        case BRAND: return "Terminal mark";
        case MODE: return "Editing mode";
        case STATUS: return "Live status";
        case DETAIL: return "Context detail";
        case SUGGESTIONS: return "Command suggestions";
        case POSITION: return "Cursor position";
        case LANGUAGE: return "Language label";
        default: return id.key;
        }
    }

    private void addModeLineConfiguration(LinearLayout root) {
        SoulKeysModeLineConfig config = currentModeLineConfig();
        LinearLayout components = host.section(root, "COMPONENTS",
                "Toggle each display component and move it to change the visual order. The globe action is always anchored at the right edge.");
        int index = 0;
        for (SoulKeysModeLine.ComponentId id : config.order()) {
            final SoulKeysModeLine.ComponentId componentId = id;
            final int componentIndex = index++;
            LinearLayout row = new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(host.dp(8), host.dp(2), host.dp(4), host.dp(2));
            Switch visible = new Switch(host);
            visible.setText(modeLineComponentLabel(id));
            visible.setTextColor(host.textColor());
            visible.setTextSize(14);
            visible.setChecked(config.isVisible(id));
            visible.setOnCheckedChangeListener((button, checked) ->
                    saveModeLineConfig(currentModeLineConfig()
                            .withVisibility(componentId, checked)));
            row.addView(visible, new LinearLayout.LayoutParams(
                    0, host.dp(48), 1.0f));
            if (id == SoulKeysModeLine.ComponentId.LANGUAGE) {
                TextView pinned = host.text("GLOBE PINNED", 9, host.mutedColor());
                pinned.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                row.addView(pinned, new LinearLayout.LayoutParams(
                        host.dp(84), host.dp(40)));
            } else {
                Button up = host.action("↑", false, view ->
                        saveModeLineConfig(currentModeLineConfig().move(componentId, -1)));
                up.setEnabled(componentIndex > 0);
                row.addView(up, new LinearLayout.LayoutParams(host.dp(38), host.dp(38)));
                Button down = host.action("↓", false, view ->
                        saveModeLineConfig(currentModeLineConfig().move(componentId, 1)));
                down.setEnabled(componentIndex < config.order().size() - 2);
                LinearLayout.LayoutParams downParams = new LinearLayout.LayoutParams(
                        host.dp(38), host.dp(38));
                downParams.leftMargin = host.dp(4);
                row.addView(down, downParams);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = host.dp(4);
            components.addView(row, rowParams);
        }

        LinearLayout density = host.section(root, "ROW DENSITY",
                "Compact makes room for more context. Spacious uses larger text and gaps.");
        LinearLayout choices = new LinearLayout(host);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"Compact", "Balanced", "Spacious"};
        for (int value = 0; value < labels.length; value++) {
            final int selectedDensity = value;
            Button choice = host.action(labels[value], config.density() == value,
                    view -> saveModeLineConfig(currentModeLineConfig()
                            .withDensity(selectedDensity)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, host.dp(42), 1.0f);
            if (value > 0) params.leftMargin = host.dp(5);
            choices.addView(choice, params);
        }
        density.addView(choices, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));

        LinearLayout alignment = host.section(root, "ROW ALIGNMENT",
                "Position the visible components within the available row space.");
        LinearLayout alignmentChoices = new LinearLayout(host);
        alignmentChoices.setOrientation(LinearLayout.HORIZONTAL);
        String[] alignments = {"Left", "Center", "Right"};
        for (int value = 0; value < alignments.length; value++) {
            final int selectedAlignment = value;
            Button choice = host.action(alignments[value], config.alignment() == value,
                    view -> saveModeLineConfig(currentModeLineConfig()
                            .withAlignment(selectedAlignment)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, host.dp(42), 1.0f);
            if (value > 0) params.leftMargin = host.dp(5);
            alignmentChoices.addView(choice, params);
        }
        alignment.addView(alignmentChoices, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));

        Button reset = host.action("Reset mode-line defaults", false,
                view -> saveModeLineConfig(SoulKeysModeLineConfig.defaults()));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        resetParams.topMargin = host.dp(10);
        root.addView(reset, resetParams);
    }
}
