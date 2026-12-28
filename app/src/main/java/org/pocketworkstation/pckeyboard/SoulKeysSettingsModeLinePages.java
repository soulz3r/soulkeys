package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Settings for the independently ordered left, center and right mode-line regions. */
final class SoulKeysSettingsModeLinePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsModeLinePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void build(LinearLayout root) {
        SoulKeysModeLineConfig config = currentModeLineConfig();
        addPresets(root);
        addLayoutPreview(root, config);
        addRegion(root, config, SoulKeysModeLineConfig.Region.LEFT, "LEFT");
        addRegion(root, config, SoulKeysModeLineConfig.Region.CENTER, "CENTER");
        addRegion(root, config, SoulKeysModeLineConfig.Region.RIGHT, "RIGHT");
        addDensity(root, config);
        addDisplayOptions(root, config);
        addCustomText(root, config);
        Button reset = host.action("Reset mode-line defaults", false,
                view -> saveModeLineConfig(SoulKeysModeLineConfig.defaults()));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        resetParams.topMargin = host.dp(10);
        root.addView(reset, resetParams);
    }

    private void addPresets(LinearLayout root) {
        LinearLayout section = host.section(root, "PRESETS",
                "Start with a practical layout, then customize each section below. All presets use the same renderer.");
        String[] ids = SoulKeysModeLineConfig.presetIds();
        String[] labels = {
            "Soul Minimal", "Neovim Classic", "Lualine",
            "Terminal", "Developer", "Bare"
        };
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int column = 0; column < 3; column++) {
                final int index = rowIndex * 3 + column;
                Button preset = host.action(labels[index], false,
                        view -> saveModeLineConfig(SoulKeysModeLineConfig.preset(ids[index])));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        0, host.dp(40), 1.0f);
                if (column > 0) params.leftMargin = host.dp(4);
                row.addView(preset, params);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
            if (rowIndex > 0) rowParams.topMargin = host.dp(5);
            section.addView(row, rowParams);
        }
    }

    private SoulKeysModeLineConfig currentModeLineConfig() {
        if (host.prefs.contains(SoulKeysModeLineConfig.LEFT_KEY)
                || host.prefs.contains(SoulKeysModeLineConfig.CENTER_KEY)
                || host.prefs.contains(SoulKeysModeLineConfig.RIGHT_KEY)) {
            return SoulKeysModeLineConfig.fromSections(
                    host.prefs.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    host.prefs.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    host.prefs.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    host.prefs.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                            SoulKeysModeLineConfig.DEFAULT_VISIBLE),
                    host.prefs.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                            SoulKeysModeLineConfig.DEFAULT_DENSITY),
                    host.prefs.getBoolean(SoulKeysModeLineConfig.SEPARATORS_KEY, false),
                    host.prefs.getString(SoulKeysModeLineConfig.CUSTOM_TEXT_KEY, ""),
                    host.prefs.getString(SoulKeysModeLineConfig.ACTIONS_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ACTIONS));
        }
        return SoulKeysModeLineConfig.fromStorage(
                host.prefs.getString(SoulKeysModeLineConfig.ORDER_KEY, null),
                host.prefs.getString(SoulKeysModeLineConfig.VISIBILITY_KEY, null),
                host.prefs.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_DENSITY),
                host.prefs.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
    }

    private void saveModeLineConfig(SoulKeysModeLineConfig config) {
        host.prefs.edit()
                .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putString(SoulKeysModeLineConfig.ACTIONS_KEY, config.actionsStorage())
                .putString(SoulKeysModeLineConfig.CUSTOM_TEXT_KEY, config.customText())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT)
                .putBoolean(SoulKeysModeLineConfig.SEPARATORS_KEY, config.separators())
                .putInt(SoulKeysModeLineConfig.LAYOUT_VERSION_KEY,
                        SoulKeysModeLineConfig.CURRENT_LAYOUT_VERSION)
                .apply();
        String profileId = SoulKeysProfileStore.activeId(host.prefs);
        if (profileId != null) {
            SoulKeysProfileStore.captureModeLineProfile(host.prefs, profileId);
        }
        host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
    }

    private void addLayoutPreview(LinearLayout root, SoulKeysModeLineConfig config) {
        LinearLayout preview = host.section(root, "STATUSLINE LAYOUT",
                "Three independent regions. Empty regions stay empty; components never jump to another region to make room.");
        LinearLayout strip = new LinearLayout(host);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(host.dp(8), 0, host.dp(8), 0);
        addPreviewRegion(strip, config.left(), config, 0, 1.0f);
        addPreviewRegion(strip, config.center(), config, 1, 1.0f);
        addPreviewRegion(strip, config.right(), config, 2, 1.0f);
        preview.addView(strip, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
    }

    private void addPreviewRegion(LinearLayout row,
            java.util.List<SoulKeysModeLine.ComponentId> ids,
            SoulKeysModeLineConfig config, int region, float weight) {
        StringBuilder text = new StringBuilder();
        for (SoulKeysModeLine.ComponentId id : ids) {
            if (!config.isVisible(id) || id == SoulKeysModeLine.ComponentId.PREFIX
                    || id == SoulKeysModeLine.ComponentId.SUGGESTIONS
                    || id == SoulKeysModeLine.ComponentId.SEARCH
                    || id == SoulKeysModeLine.ComponentId.MODIFIERS
                    || id == SoulKeysModeLine.ComponentId.SELECTION) continue;
            if (text.length() > 0) text.append("  ");
            text.append(previewLabel(id));
        }
        TextView label = host.text(text.toString(), 9, host.mutedColor());
        label.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        label.setGravity(region == 1 ? Gravity.CENTER : (region == 2
                ? Gravity.RIGHT | Gravity.CENTER_VERTICAL : Gravity.LEFT | Gravity.CENTER_VERTICAL));
        row.addView(label, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, weight));
    }

    private String previewLabel(SoulKeysModeLine.ComponentId id) {
        if (id == SoulKeysModeLine.ComponentId.LANGUAGE) return "◎";
        if (id == SoulKeysModeLine.ComponentId.CUSTOM_TEXT) return "TXT";
        switch (id) {
        case MODE: return "MODE";
        case STATUS: return "STATUS";
        case PREFIX: return "PREFIX";
        case MODIFIERS: return "MOD";
        case SEARCH: return "SEARCH";
        case SELECTION: return "SEL";
        case SUGGESTIONS: return "HINTS";
        case POSITION: return "Ln:Col";
        case DETAIL: return "DETAIL";
        case BRAND: return "BRAND";
        default: return id.key;
        }
    }

    private void addRegion(LinearLayout root, SoulKeysModeLineConfig config,
            SoulKeysModeLineConfig.Region region, String title) {
        java.util.List<SoulKeysModeLine.ComponentId> ids = items(config, region);
        LinearLayout section = host.section(root, title,
                region == SoulKeysModeLine.Region.LEFT
                        ? "Anchor components to the left edge."
                        : (region == SoulKeysModeLine.Region.CENTER
                                ? "This region is centered independently of left and right content."
                                : "Anchor components to the right edge."));
        if (ids.isEmpty()) {
            section.addView(host.text("No components assigned.", 12, host.mutedColor()));
            return;
        }
        for (int index = 0; index < ids.size(); index++) {
            SoulKeysModeLine.ComponentId id = ids.get(index);
            final SoulKeysModeLine.ComponentId componentId = id;
            final int componentIndex = index;
            LinearLayout item = new LinearLayout(host);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(host.dp(4), host.dp(2), 0, host.dp(3));

            Switch visible = new Switch(host);
            visible.setText(componentLabel(id));
            visible.setTextColor(host.textColor());
            visible.setTextSize(13);
            visible.setChecked(config.isVisible(id));
            visible.setOnCheckedChangeListener((button, checked) ->
                    saveModeLineConfig(currentModeLineConfig()
                            .withVisibility(componentId, checked)));
            item.addView(visible, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));

            TextView tapSummary = host.text(
                    "Tap action: " + actionLabel(config.action(id)), 11, host.mutedColor());
            LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            summaryParams.leftMargin = host.dp(3);
            summaryParams.bottomMargin = host.dp(3);
            item.addView(tapSummary, summaryParams);

            LinearLayout controls = new LinearLayout(host);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            controls.setGravity(Gravity.CENTER_VERTICAL);

            Button up = host.action("↑", false, view ->
                    saveModeLineConfig(currentModeLineConfig().move(componentId, -1)));
            up.setEnabled(componentIndex > 0);
            LinearLayout.LayoutParams upParams = new LinearLayout.LayoutParams(
                    0, host.dp(40), 1.0f);
            controls.addView(up, upParams);

            Button down = host.action("↓", false, view ->
                    saveModeLineConfig(currentModeLineConfig().move(componentId, 1)));
            down.setEnabled(componentIndex + 1 < ids.size());
            LinearLayout.LayoutParams downParams = new LinearLayout.LayoutParams(
                    0, host.dp(40), 1.0f);
            downParams.leftMargin = host.dp(4);
            controls.addView(down, downParams);

            Button move = host.action("Move", false, view ->
                    showRegionPicker(componentId));
            LinearLayout.LayoutParams moveParams = new LinearLayout.LayoutParams(
                    0, host.dp(40), 1.0f);
            moveParams.leftMargin = host.dp(4);
            controls.addView(move, moveParams);

            Button action = host.action("Tap", false,
                    view -> showActionPicker(componentId));
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    0, host.dp(40), 1.0f);
            actionParams.leftMargin = host.dp(4);
            controls.addView(action, actionParams);

            LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
            item.addView(controls, controlsParams);

            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            itemParams.topMargin = host.dp(3);
            section.addView(item, itemParams);
        }
    }

    private java.util.List<SoulKeysModeLine.ComponentId> items(
            SoulKeysModeLineConfig config, SoulKeysModeLineConfig.Region region) {
        if (region == SoulKeysModeLineConfig.Region.LEFT) return config.left();
        if (region == SoulKeysModeLineConfig.Region.CENTER) return config.center();
        return config.right();
    }

    private String componentLabel(SoulKeysModeLine.ComponentId id) {
        switch (id) {
        case BRAND: return "Legacy mark";
        case MODE: return "Editing mode";
        case STATUS: return "Live status";
        case DETAIL: return "Context detail";
        case PREFIX: return "Pending prefix";
        case MODIFIERS: return "Held modifiers";
        case SEARCH: return "Search query";
        case SELECTION: return "Selection state";
        case SUGGESTIONS: return "Key suggestions";
        case POSITION: return "Cursor position";
        case LANGUAGE: return "Language / globe";
        case CUSTOM_TEXT: return "Custom text";
        default: return id.key;
        }
    }

    private void showRegionPicker(SoulKeysModeLine.ComponentId id) {
        String[] labels = {"Left", "Center", "Right"};
        new AlertDialog.Builder(host)
                .setTitle("Move " + componentLabel(id))
                .setItems(labels, (dialog, which) -> {
                    SoulKeysModeLineConfig.Region region =
                            which == 0 ? SoulKeysModeLineConfig.Region.LEFT
                                    : (which == 1 ? SoulKeysModeLineConfig.Region.CENTER
                                            : SoulKeysModeLineConfig.Region.RIGHT);
                    saveModeLineConfig(currentModeLineConfig().moveTo(id, region));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showActionPicker(SoulKeysModeLine.ComponentId id) {
        String[] actions = SoulKeysModeLineConfig.actionIds();
        String[] labels = new String[actions.length];
        int selected = 0;
        SoulKeysModeLineConfig config = currentModeLineConfig();
        for (int i = 0; i < actions.length; i++) {
            labels[i] = actionLabel(actions[i]);
            if (actions[i].equals(config.action(id))) selected = i;
        }
        new AlertDialog.Builder(host)
                .setTitle("Tap action · " + componentLabel(id))
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    saveModeLineConfig(currentModeLineConfig().withAction(id, actions[which]));
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String actionLabel(String action) {
        if ("open_settings".equals(action)) return "SoulKeys settings";
        if ("open_mode_line_settings".equals(action)) return "Mode-line settings";
        if ("open_engine_settings".equals(action)) return "Engine";
        if ("show_bindings".equals(action)) return "Bindings";
        if ("start_search".equals(action)) return "Search";
        if ("toggle_selection".equals(action)) return "Mark";
        if ("goto_line".equals(action)) return "Go line";
        if ("clear_modifiers".equals(action)) return "Clear mods";
        if ("cycle_language".equals(action)) return "Next lang";
        return "No action";
    }

    private void addDensity(LinearLayout root, SoulKeysModeLineConfig config) {
        LinearLayout density = host.section(root, "TEXT DENSITY",
                "Controls text size and spacing without changing section alignment.");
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
    }

    private void addDisplayOptions(LinearLayout root, SoulKeysModeLineConfig config) {
        LinearLayout section = host.section(root, "DISPLAY",
                "The default is plain text. Separators are optional and disabled by default.");
        Switch separators = new Switch(host);
        separators.setText("Show subtle separators");
        separators.setTextColor(host.textColor());
        separators.setTextSize(13);
        separators.setChecked(config.separators());
        separators.setOnCheckedChangeListener((button, checked) ->
                saveModeLineConfig(currentModeLineConfig().withSeparators(checked)));
        section.addView(separators, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
    }

    private void addCustomText(LinearLayout root, SoulKeysModeLineConfig config) {
        LinearLayout section = host.section(root, "CUSTOM TEXT",
                "Add a short static label to the custom component. It is limited to 32 characters.");
        TextView value = host.text(config.customText().isEmpty()
                ? "No custom text" : config.customText(), 13, host.mutedColor());
        section.addView(value);
        Button edit = host.action("Edit custom text", false, view -> showCustomTextEditor());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        params.topMargin = host.dp(6);
        section.addView(edit, params);
    }

    private void showCustomTextEditor() {
        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new android.text.InputFilter[] {
                new android.text.InputFilter.LengthFilter(32)
        });
        input.setText(currentModeLineConfig().customText());
        new AlertDialog.Builder(host)
                .setTitle("Custom mode-line text")
                .setView(input)
                .setPositiveButton(android.R.string.ok, (dialog, which) ->
                        saveModeLineConfig(currentModeLineConfig()
                                .withCustomText(input.getText().toString())))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
