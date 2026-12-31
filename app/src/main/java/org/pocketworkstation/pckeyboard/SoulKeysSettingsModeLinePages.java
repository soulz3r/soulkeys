package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Settings editor for mode-line presets, components and geometry. */
final class SoulKeysSettingsModeLinePages {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysKeyboardPreviewModel keyboardPreviewModel;

    SoulKeysSettingsModeLinePages(SoulKeysSettingsActivity host) {
        this.host = host;
        this.keyboardPreviewModel = new SoulKeysKeyboardPreviewModel(host);
    }

    void build(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE.equals(page)) {
            host.addPageHeader(root, "Mode line",
                    "Configure the dedicated seventh row. The far-left Mode glyph switches keyboard layout on tap and opens the editor picker on hold.");
            addLivePreview(root);
            LinearLayout summary = host.section(root, "ACTIVE DESIGN",
                    "The selected preset is the starting point. Every section, component and visual detail remains editable.");
            String selected = host.prefs.getString(SoulKeysModeLinePresets.PRESET_KEY, "neovim");
            summary.addView(host.text(selected.replace('-', ' ').toUpperCase(java.util.Locale.ROOT),
                    13, host.accentColor()));
            host.addPageCard(root, "▤", "Presets",
                    "Browse minimal Neovim-style statuslines and the complete advanced designs.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS, "DESIGN LIBRARY");
            host.addPageCard(root, "⇤", "Section layout",
                    "Arrange Left, Center and Right independently, then reorder or move components.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT, "3 REGIONS");
            host.addPageCard(root, "◈", "Components",
                    "Choose visible elements, configure tap actions and edit your custom label.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS, "VISIBILITY / ACTIONS");
            host.addPageCard(root, "▦", "Appearance & geometry",
                    "Set row width, height, spacing, typography, accent and surface treatment.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE, "SIZE / SURFACE");
            host.addPageCard(root, "◌", "Motion & effects",
                    "Choose optional animation effects and tune their speed.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_MOTION, "ANIMATION");
            host.addPageCard(root, "▤", "Suggestions",
                    "Choose word predictions or editor hints, then customize all three center buttons.",
                    SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS, "3 BUTTONS");
            host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
            return;
        }

        host.addPageHeader(root, modeLinePageTitle(page), modeLinePageDescription(page));
        addLivePreview(root);
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS.equals(page)) {
            addPresets(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT.equals(page)) {
            addModeLineLayout(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS.equals(page)) {
            addModeLineComponents(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE.equals(page)) {
            addGeometry(root);
            addAccentChoices(root);
            addSurfaceStyle(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_MOTION.equals(page)) {
            addMotion(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)) {
            addSuggestionsSettings(root);
        }
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
    }

    private String modeLinePageTitle(String page) {
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS.equals(page)) return "Mode-line presets";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT.equals(page)) return "Section layout";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS.equals(page)) return "Components";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE.equals(page)) return "Appearance & geometry";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)) return "Suggestion buttons";
        return "Motion & effects";
    }

    private String modeLinePageDescription(String page) {
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS.equals(page)) {
            return "Choose a minimal statusline or an advanced design. The live preview stays visible while browsing.";
        }
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT.equals(page)) {
            return "Build the row from three independent regions. The center remains geometrically centered.";
        }
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS.equals(page)) {
            return "Choose visible components. Mode, Editor engine and Keyboard layout keep fixed tap/hold gestures; other supported components can have custom tap actions.";
        }
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE.equals(page)) {
            return "Tune dimensions and visual treatment without changing component placement.";
        }
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)) {
            return "The left button finds completions from your recent accepted words. The middle and right buttons use Hacker's Keyboard dictionary predictions.";
        }
        return "Animation is optional. The minimal default remains still and flat.";
    }

    private void addSuggestionsSettings(LinearLayout root) {
        LinearLayout source = host.section(root, "SUGGESTION SOURCE",
                "Contextual switches between pending editor commands and word candidates. Words uses dictionary/history candidates only. Commands shows pending Emacs/Readline actions only. Contacts are not used; saved word and next-word learning stays off unless enabled.");
        Switch enabled = new Switch(host);
        enabled.setText("Show suggestion buttons");
        enabled.setTextSize(host.sp(14));
        enabled.setTextColor(host.textColor());
        enabled.setChecked(host.prefs.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY, true));
        enabled.setOnCheckedChangeListener((button, checked) -> {
            host.prefs.edit().putBoolean(
                    SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY, checked).apply();
            saveAndRender();
        });
        source.addView(enabled, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
        addModeLineChoices(source, "Candidate source",
                SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY,
                new String[] {"contextual", "words", "commands"},
                new String[] {"Contextual", "Words", "Commands"}, "contextual");
        Switch learn = new Switch(host);
        learn.setText("Learn from typing");
        learn.setTextSize(host.sp(14));
        learn.setTextColor(host.textColor());
        learn.setChecked(host.prefs.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY, false));
        learn.setOnCheckedChangeListener((button, checked) -> {
            host.prefs.edit().putBoolean(
                    SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY, checked).apply();
            saveAndRender();
        });
        source.addView(learn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));

        SoulKeysModeLine.ComponentId component = SoulKeysModeLine.ComponentId.SUGGESTIONS;
        String shapeKey = SoulKeysModeLinePresets.componentKey(component, "shape");
        String fillKey = SoulKeysModeLinePresets.componentKey(component, "fill");
        String radiusKey = SoulKeysModeLinePresets.componentKey(component, "radius");
        String gapKey = SoulKeysModeLinePresets.componentKey(component, "gap");
        String borderKey = SoulKeysModeLinePresets.componentKey(component, "border");
        String scaleKey = SoulKeysModeLinePresets.componentKey(component, "scale");
        String colorKey = SoulKeysModeLinePresets.componentKey(component, "color");
        String weightKey = SoulKeysModeLinePresets.componentKey(component, "weight");
        String paddingKey = SoulKeysModeLinePresets.componentKey(component, "padding");
        String inactiveOpacityKey = SoulKeysModeLinePresets.componentKey(component, "inactiveOpacity");
        LinearLayout appearance = host.section(root, "BUTTON APPEARANCE",
                "These controls affect only the three suggestion buttons, not the rest of the mode line.");
        addModeLineChoices(appearance, "Button shape", shapeKey,
                new String[] {"key", "pill", "flat", "outline", "underline"},
                new String[] {"Key", "Pill", "Flat", "Outline", "Underline"}, "key");
        addModeLineChoices(appearance, "Button surface", fillKey,
                new String[] {"raised", "surface", "accent", "transparent", "custom"},
                new String[] {"Raised", "Keyboard", "Accent", "Transparent", "Custom"}, "raised");
        addModeLineChoices(appearance, "Text color", colorKey,
                new String[] {"auto", "accent", "text", "muted", "custom"},
                new String[] {"Auto", "Accent", "Text", "Muted", "Custom"}, "auto");
        addModeLineChoices(appearance, "Border color",
                SoulKeysModeLinePresets.componentKey(component, "borderColor"),
                new String[] {"accent", "muted", "text", "custom"},
                new String[] {"Accent", "Muted", "Text", "Custom"}, "muted");
        addModeLineChoices(appearance, "Font weight", weightKey,
                new String[] {"bold", "medium"}, new String[] {"Bold", "Medium"}, "bold");
        addComponentStepper(appearance, "Text scale", scaleKey, 75, 140, 5, 100, "%");
        addComponentStepper(appearance, "Horizontal inset", paddingKey, 0, 12, 1, 0, " dp");
        addComponentStepper(appearance, "Button spacing", gapKey, 0, 8, 1, 1, " dp");
        addComponentStepper(appearance, "Button corner radius", radiusKey, 0, 14, 1, 4, " dp");
        addComponentStepper(appearance, "Button border", borderKey, 0, 3, 1, 1, " dp");
        addComponentStepper(appearance, "Inactive slot opacity", inactiveOpacityKey,
                0, 100, 5, 18, "%");

        LinearLayout custom = host.section(root, "CUSTOM BUTTON COLORS",
                "These colors are used only by the matching Custom surface, text color or border color options.");
        String customFillColorKey = SoulKeysModeLinePresets.componentKey(component, "fillColor");
        String customTextColorKey = SoulKeysModeLinePresets.componentKey(component, "textColor");
        String customBorderColorKey = SoulKeysModeLinePresets.componentKey(component, "borderColorValue");
        EditText fillColor = suggestionColorInput(customFillColorKey, "#344152");
        EditText textColor = suggestionColorInput(customTextColorKey, "#E1E6EE");
        EditText borderColor = suggestionColorInput(customBorderColorKey, "#8A97A8");
        addSuggestionColorField(custom, "Button fill", fillColor);
        addSuggestionColorField(custom, "Button text", textColor);
        addSuggestionColorField(custom, "Button border", borderColor);
        Button saveColor = host.action("Save custom button colors", false, view -> {
            String fill = fillColor.getText().toString().trim();
            String textValue = textColor.getText().toString().trim();
            String borderValue = borderColor.getText().toString().trim();
            try {
                android.graphics.Color.parseColor(fill);
                android.graphics.Color.parseColor(textValue);
                android.graphics.Color.parseColor(borderValue);
                host.prefs.edit()
                        .putString(customFillColorKey, fill)
                        .putString(customTextColorKey, textValue)
                        .putString(customBorderColorKey, borderValue)
                        .apply();
                saveAndRender();
            } catch (IllegalArgumentException invalid) {
                if (!isValidColor(fill)) fillColor.setError("Use a valid color such as #344152");
                if (!isValidColor(textValue)) textColor.setError("Use a valid color such as #E1E6EE");
                if (!isValidColor(borderValue)) borderColor.setError("Use a valid color such as #8A97A8");
            }
        });
        custom.addView(saveColor, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
    }
    private EditText suggestionColorInput(String key, String fallback) {
        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(7)});
        input.setTextSize(host.sp(14));
        input.setTextColor(host.textColor());
        input.setHint(fallback);
        input.setText(host.prefs.getString(key, fallback));
        return input;
    }

    private void addSuggestionColorField(LinearLayout root, String label, EditText input) {
        root.addView(host.text(label, 12, host.mutedColor()),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(26)));
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
    }

    private boolean isValidColor(String value) {
        try {
            android.graphics.Color.parseColor(value);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private void addLivePreview(LinearLayout root) {
        LinearLayout previewSection = host.section(root, "LIVE PREVIEW",
                "The current layout updates as you change settings below.");
        SoulKeysModeLinePreviewView preview =
                new SoulKeysModeLinePreviewView(host, host.prefs);
        previewSection.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(64)));
        host.pinPagePreview(previewSection);
    }

    private SoulKeysModeLineConfig currentModeLineConfig() {
        boolean hasSections = host.prefs.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && host.prefs.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && host.prefs.contains(SoulKeysModeLineConfig.RIGHT_KEY)
                && host.prefs.getInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0)
                        >= SoulKeysModeLineConfig.CONFIG_VERSION;
        String visibility = host.prefs.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = host.prefs.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_DENSITY);
        if (hasSections) {
            return SoulKeysModeLineConfig.fromSectionStorage(
                    host.prefs.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    host.prefs.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    host.prefs.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    visibility, density,
                    host.prefs.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        }

        SoulKeysModeLineConfig migrated = SoulKeysModeLineConfig.fromStorage(
                host.prefs.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                visibility, density,
                host.prefs.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        configWrite(migrated).apply();
        return migrated;
    }

    private void saveModeLineConfig(SoulKeysModeLineConfig config) {
        configWrite(config).apply();
        saveAndRender();
    }

    private android.content.SharedPreferences.Editor configWrite(
            SoulKeysModeLineConfig config) {
        return host.prefs.edit()
                .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                .putInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
                        SoulKeysModeLineConfig.CONFIG_VERSION)
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, config.alignment());
    }

    private void applyPreset(SoulKeysModeLinePresets.Preset preset) {
        if (preset == null) return;
        SoulKeysModeLineConfig presetConfig = SoulKeysModeLineConfig.fromStorage(
                preset.order, preset.visible, preset.density, preset.alignment);
        configWrite(presetConfig)
                .putString(SoulKeysModeLinePresets.PRESET_KEY, preset.id)
                .putInt(SoulKeysModeLinePresets.WIDTH_KEY, preset.width)
                .putInt(SoulKeysModeLinePresets.HEIGHT_KEY, preset.height)
                .putInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY, preset.rowHeightScale)
                .putString(SoulKeysModeLinePresets.PALETTE_KEY, preset.palette)
                .putString(SoulKeysModeLinePresets.SHAPE_KEY, preset.shape)
                .putString(SoulKeysModeLinePresets.TYPEFACE_KEY, preset.typeface)
                .putString(SoulKeysModeLinePresets.SURFACE_KEY, preset.surface)
                .putString(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY, "column-only")
                .putInt(SoulKeysModeLinePresets.GAP_KEY, preset.gap)
                .putInt(SoulKeysModeLinePresets.RADIUS_KEY, preset.radius)
                .putInt(SoulKeysModeLinePresets.OPACITY_KEY, preset.opacity)
                .putInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100)
                .putInt(SoulKeysModeLinePresets.BORDER_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH)
                .putString(SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE)
                .putInt(SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY)
                .putInt(SoulKeysModeLinePresets.BORDER_INSET_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_INSET)
                .putString(SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR)
                .putInt(SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS)
                .putString(SoulKeysModeLinePresets.STYLE_KEY, preset.surface)
                .putString("soulkeys_mode_line_accent", "theme")
                .putInt(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100)
                .putString(SoulKeysModeLinePresets.ANIMATION_KEY, preset.animation)
                .apply();
    }

    private void saveAndRender() {
        host.prefs.edit().putString(SoulKeysModeLinePresets.PRESET_KEY, "custom").apply();
        String profileId = SoulKeysProfileStore.activeId(host.prefs);
        if (profileId != null && !profileId.isEmpty()) {
            SoulKeysProfileStore.captureModeLineProfile(host.prefs, profileId);
        }
        host.renderPage(host.currentPage);
    }

    private void addPresets(LinearLayout root) {
        SoulKeysModeLinePresets.Preset[] presets = SoulKeysModeLinePresets.all();
        addPresetGroup(root, presets, true, "MINIMAL STATUSLINES",
                "Quiet, readable layouts inspired by Neovim and lualine.");
        addPresetGroup(root, presets, false, "ADVANCED DESIGNS",
                "Keep the expressive, animated and information-dense layouts here.");
    }

    private void addPresetGroup(LinearLayout root,
            SoulKeysModeLinePresets.Preset[] presets, boolean minimal,
            String heading, String description) {
        int count = 0;
        for (SoulKeysModeLinePresets.Preset preset : presets) {
            if (preset.minimal == minimal) count++;
        }
        if (count == 0) return;
        LinearLayout section = host.section(root, heading, description);
        SoulKeysModeLinePresets.Preset[] group =
                new SoulKeysModeLinePresets.Preset[count];
        int groupIndex = 0;
        for (SoulKeysModeLinePresets.Preset preset : presets) {
            if (preset.minimal == minimal) group[groupIndex++] = preset;
        }
        String selected = host.prefs.getString(SoulKeysModeLinePresets.PRESET_KEY, "neovim");
        for (int i = 0; i < group.length; i += 2) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            for (int j = i; j < Math.min(i + 2, group.length); j++) {
                final SoulKeysModeLinePresets.Preset preset = group[j];
                boolean active = preset.id.equals(selected);
                LinearLayout card = new LinearLayout(host);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(host.dp(7), host.dp(7), host.dp(7), host.dp(8));
                card.setBackgroundColor(active ? 0xff26352d : 0xff1a202a);

                SoulKeysModeLinePreviewView preview =
                        new SoulKeysModeLinePreviewView(
                        host, host.prefs, preset, keyboardPreviewModel);
                LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                card.addView(preview, previewParams);

                TextView title = host.text(preset.name, 14, host.textColor());
                title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                title.setPadding(0, host.dp(6), 0, host.dp(1));
                card.addView(title, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

                TextView descriptionView = host.text(preset.description, 10, host.mutedColor());
                descriptionView.setMaxLines(2);
                descriptionView.setMinHeight(host.dp(30));
                card.addView(descriptionView, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

                String actionLabel = active ? "SELECTED" : "APPLY DESIGN";
                Button choice = host.action(actionLabel, active, view -> {
                    applyPreset(preset);
                    String profileId = SoulKeysProfileStore.activeId(host.prefs);
                    if (profileId != null && !profileId.isEmpty()) {
                        SoulKeysProfileStore.captureModeLineProfile(host.prefs, profileId);
                    }
                    host.renderPage(host.currentPage);
                });
                LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(38));
                buttonParams.topMargin = host.dp(5);
                card.addView(choice, buttonParams);

                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
                cardParams.leftMargin = j == i ? 0 : host.dp(6);
                row.addView(card, cardParams);
            }
            if (group.length - i == 1) {
                View spacer = new View(host);
                row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1.0f));
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = host.dp(7);
            section.addView(row, rowParams);
        }
    }

    private String modeLineComponentLabel(SoulKeysModeLine.ComponentId id) {
        switch (id) {
        case BRAND: return "Brand mark";
        case MODE: return "Mode glyph";
        case STATUS: return "Live state";
        case ENGINE: return "Editor engine";
        case LAYOUT: return "Keyboard layout";
        case SELECTION: return "Selection / mark";
        case SEARCH: return "Search context";
        case PREFIX: return "Pending command";
        case MODIFIERS: return "Held modifiers";
        case DETAIL: return "Context detail";
        case SUGGESTIONS: return "Command hints";
        case POSITION: return "Cursor position";
        case CUSTOM: return "Custom text";
        case LANGUAGE: return "Language / globe";
        default: return id.key;
        }
    }

    private void chooseTapAction(final SoulKeysModeLine.ComponentId component) {
        if (!SoulKeysModeLineActions.supportsTapAction(component)) return;
        final SoulKeysModeLineActions.Action[] actions =
                SoulKeysModeLineActions.Action.values();
        String stored = host.prefs.getString(SoulKeysModeLineActions.STORAGE_KEY, "");
        SoulKeysModeLineActions.Action current =
                SoulKeysModeLineActions.actionFor(stored, component);
        String[] labels = new String[actions.length + 1];
        labels[0] = "Use default · "
                + SoulKeysModeLineActions.defaultFor(component).label;
        int selectedIndex = 0;
        boolean usingDefault = current == SoulKeysModeLineActions.defaultFor(component);
        for (int i = 0; i < actions.length; i++) {
            labels[i + 1] = actions[i].label;
            if (!usingDefault && actions[i] == current) selectedIndex = i + 1;
        }
        new AlertDialog.Builder(host)
                .setTitle("Tap action · " + modeLineComponentLabel(component))
                .setSingleChoiceItems(labels, selectedIndex, (dialog, which) -> {
                    dialog.dismiss();
                    SoulKeysModeLineActions.Action selected = which == 0
                            ? SoulKeysModeLineActions.defaultFor(component)
                            : actions[which - 1];
                    String updated = SoulKeysModeLineActions.withAction(
                            host.prefs.getString(SoulKeysModeLineActions.STORAGE_KEY, ""),
                            component, selected);
                    host.prefs.edit()
                            .putString(SoulKeysModeLineActions.STORAGE_KEY, updated)
                            .apply();
                    saveAndRender();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addRightPanelSettings(LinearLayout root) {
        LinearLayout section = host.section(root, "RIGHT PANEL",
                "The right region stays anchored to the far edge. Tune its own rhythm, inset, cursor readout and language control.");
        addStepper(section, "Gap between right components",
                SoulKeysModeLinePresets.RIGHT_GAP_KEY, 0, 14, 1, 0, " dp");
        addStepper(section, "Right edge inset",
                SoulKeysModeLinePresets.RIGHT_INSET_KEY, 0, 24, 1, 0, " dp");
        addModeLineChoices(section, "Cursor position format",
                SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY,
                new String[] {"line-column", "compact", "short", "line-only", "column-only"},
                new String[] {"Ln · Col", "12:4", "L12:C4", "Line", "Column"},
                "column-only");
        addModeLineChoices(section, "Language control",
                SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY,
                new String[] {"globe-code", "globe", "code", "code-globe"},
                new String[] {"Globe + code", "Globe only", "Code only", "Code + globe"},
                "globe-code");
        addStepper(section, "Globe size",
                SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY, 70, 140, 5, 100, "%");

        Switch divider = new Switch(host);
        divider.setText("Divider before right panel");
        divider.setTextSize(host.sp(14));
        divider.setTextColor(host.textColor());
        divider.setChecked(host.prefs.getBoolean(
                SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY, false));
        divider.setOnCheckedChangeListener((button, checked) -> {
            host.prefs.edit().putBoolean(
                    SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY, checked).apply();
            saveAndRender();
        });
        section.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
    }

    private void addBorderSettings(LinearLayout root) {
        LinearLayout section = host.section(root, "FULL MODE-LINE BORDER",
                "Choose whether one outline wraps the complete left, center and right row, or each key gets its own outline. The row surface remains the keyboard background.");
        addModeLineChoices(section, "Border scope",
                SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                new String[] {"row", "components", "none"},
                new String[] {"Whole row", "Each component", "Off"},
                SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE);
        addStepper(section, "Border width",
                SoulKeysModeLinePresets.BORDER_KEY, 0, 3, 1,
                SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH, " dp");
        addStepper(section, "Border opacity",
                SoulKeysModeLinePresets.BORDER_OPACITY_KEY, 10, 100, 5,
                SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY, "%");
        addStepper(section, "Border inset",
                SoulKeysModeLinePresets.BORDER_INSET_KEY, 0, 8, 1,
                SoulKeysModeLinePresets.DEFAULT_BORDER_INSET, " dp");
        addStepper(section, "Border radius",
                SoulKeysModeLinePresets.BORDER_RADIUS_KEY, 0, 16, 1,
                SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS, " dp");
        addModeLineChoices(section, "Border color",
                SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                new String[] {"accent", "muted", "text"},
                new String[] {"Accent", "Muted", "Text"},
                SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR);
    }

    private void addModeLineChoices(LinearLayout root, String title,
            String key, String[] values, String[] labels, String fallback) {
        LinearLayout group = new LinearLayout(host);
        group.setOrientation(LinearLayout.VERTICAL);
        TextView heading = host.text(title, 12, host.textColor());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        group.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(32)));
        String selected = host.prefs.getString(key, fallback);
        for (int rowIndex = 0; rowIndex < values.length; rowIndex += 3) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = rowIndex; i < Math.min(rowIndex + 3, values.length); i++) {
                final String value = values[i];
                Button choice = host.action(labels[i], value.equals(selected), view -> {
                    host.prefs.edit().putString(key, value).apply();
                    saveAndRender();
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        0, host.dp(40), 1.0f);
                if (i > rowIndex) params.leftMargin = host.dp(4);
                row.addView(choice, params);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
            rowParams.topMargin = host.dp(3);
            group.addView(row, rowParams);
        }
        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        groupParams.topMargin = host.dp(5);
        root.addView(group, groupParams);
    }

    private void showComponentSettings(final SoulKeysModeLine.ComponentId component) {
        final String labelKey = SoulKeysModeLinePresets.componentKey(component, "label");
        final String scaleKey = SoulKeysModeLinePresets.componentKey(component, "scale");
        final String colorKey = SoulKeysModeLinePresets.componentKey(component, "color");
        final String weightKey = SoulKeysModeLinePresets.componentKey(component, "weight");
        final String paddingKey = SoulKeysModeLinePresets.componentKey(component, "padding");
        LinearLayout content = new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(host.dp(12), host.dp(4), host.dp(12), host.dp(4));

        final EditText label = new EditText(host);
        if (component == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
            content.addView(host.text(
                    "Suggestion labels are dynamic candidates and cannot be replaced with static text.",
                    12, host.mutedColor()));
        } else {
            TextView labelTitle = host.text("LABEL OVERRIDE", 10, host.mutedColor());
            labelTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            content.addView(labelTitle, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(28)));
            label.setSingleLine(true);
            label.setFilters(new InputFilter[] {new InputFilter.LengthFilter(24)});
            label.setTextSize(host.sp(14));
            label.setTextColor(host.textColor());
            label.setHint("Automatic live value");
            label.setText(host.prefs.getString(labelKey, ""));
            content.addView(label, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        }

        addComponentStepper(content, "Text size", scaleKey, 75, 140, 5, 100, "%");
        addComponentStepper(content, "Horizontal inset", paddingKey, 0, 12, 1, 0, " dp");
        addModeLineChoices(content, "Text color", colorKey,
                new String[] {"auto", "accent", "text", "muted"},
                new String[] {"Auto", "Accent", "Text", "Muted"}, "auto");
        addModeLineChoices(content, "Font weight", weightKey,
                new String[] {"bold", "medium"},
                new String[] {"Bold", "Medium"}, "bold");

        new AlertDialog.Builder(host)
                .setTitle(modeLineComponentLabel(component))
                .setView(content)
                .setPositiveButton(
                        component == SoulKeysModeLine.ComponentId.SUGGESTIONS
                                ? "Save styling" : "Save label", (dialog, which) -> {
                    host.prefs.edit().putString(labelKey,
                            label.getText().toString().trim()).apply();
                    saveAndRender();
                })
                .setNeutralButton("Reset component", (dialog, which) -> {
                    android.content.SharedPreferences.Editor reset = host.prefs.edit()
                            .remove(labelKey).remove(scaleKey).remove(colorKey)
                            .remove(weightKey).remove(paddingKey);
                    if (component == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
                        for (String setting : new String[] {"shape", "fill", "radius", "gap",
                                "border", "borderColor", "fillColor", "textColor",
                                "borderColorValue", "inactiveOpacity"}) {
                            reset.remove(SoulKeysModeLinePresets.componentKey(component, setting));
                        }
                    }
                    reset.apply();
                    saveAndRender();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void addComponentStepper(LinearLayout root, String label, String key,
            int min, int max, int step, int fallback, String suffix) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = host.text(label, 12, host.textColor());
        row.addView(title, new LinearLayout.LayoutParams(0, host.dp(42), 1.0f));
        TextView value = host.text(
                Math.max(min, Math.min(max, host.prefs.getInt(key, fallback))) + suffix,
                12, host.mutedColor());
        value.setGravity(Gravity.CENTER);
        row.addView(value, new LinearLayout.LayoutParams(host.dp(62), host.dp(42)));
        Button minus = host.action("−", false, view -> {
            int next = Math.max(min, host.prefs.getInt(key, fallback) - step);
            host.prefs.edit().putInt(key, next).apply();
            value.setText(next + suffix);
            saveAndRender();
        });
        Button plus = host.action("+", false, view -> {
            int next = Math.min(max, host.prefs.getInt(key, fallback) + step);
            host.prefs.edit().putInt(key, next).apply();
            value.setText(next + suffix);
            saveAndRender();
        });
        row.addView(minus, new LinearLayout.LayoutParams(host.dp(36), host.dp(36)));
        LinearLayout.LayoutParams plusParams = new LinearLayout.LayoutParams(
                host.dp(36), host.dp(36));
        plusParams.leftMargin = host.dp(4);
        row.addView(plus, plusParams);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        params.topMargin = host.dp(3);
        root.addView(row, params);
    }

    private void addModeLineLayout(LinearLayout root) {
        SoulKeysModeLineConfig config = currentModeLineConfig();
        LinearLayout sections = host.section(root, "LEFT / CENTER / RIGHT",
                "Each region is anchored independently. Reorder items within a region or move them to another one.");
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.LEFT, true, false);
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.CENTER, true, false);
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.RIGHT, true, false);
        addRightPanelSettings(root);
    }

    private void addModeLineComponents(LinearLayout root) {
        SoulKeysModeLineConfig config = currentModeLineConfig();
        LinearLayout sections = host.section(root, "COMPONENT VISIBILITY & ACTIONS",
                "Enable the information you need. Only the far-left Mode glyph switches keyboard layout; other supported components can be assigned custom actions.");
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.LEFT, false, true);
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.CENTER, false, true);
        addModeLineSection(sections, config, SoulKeysModeLineSections.Region.RIGHT, false, true);

        LinearLayout custom = host.section(root, "CUSTOM ELEMENT",
                "Add a short label, place Custom text in any region on the Section layout page, then enable it here.");
        EditText customText = new EditText(host);
        customText.setSingleLine(true);
        customText.setFilters(new InputFilter[] {new InputFilter.LengthFilter(24)});
        customText.setTextSize(host.sp(14));
        customText.setTextColor(host.textColor());
        customText.setHint("e.g. DEV · main");
        customText.setText(host.prefs.getString(
                SoulKeysModeLinePresets.CUSTOM_TEXT_KEY, ""));
        customText.setSelection(customText.length());
        custom.addView(customText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        Button saveCustom = host.action("Save custom text", false, view -> {
            host.prefs.edit().putString(SoulKeysModeLinePresets.CUSTOM_TEXT_KEY,
                    customText.getText().toString().trim()).apply();
            saveAndRender();
        });
        LinearLayout.LayoutParams saveCustomParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        saveCustomParams.topMargin = host.dp(4);
        custom.addView(saveCustom, saveCustomParams);

        LinearLayout density = host.section(root, "CONTENT DENSITY",
                "Controls component typography sizing. It does not change section alignment.");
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

    private void addModeLineSection(LinearLayout root, SoulKeysModeLineConfig config,
            SoulKeysModeLineSections.Region region, boolean showLayout, boolean showComponents) {
        String heading;
        String description;
        switch (region) {
        case LEFT:
            heading = "LEFT";
            description = "The far-left Mode glyph owns the layout gesture. Other persistent state stays anchored to the left edge.";
            break;
        case CENTER:
            heading = "CENTER";
            description = "Temporary context. Align this group left, center or right inside its protected middle lane.";
            break;
        case RIGHT:
        default:
            heading = "RIGHT";
            description = "Cursor position and language control. The globe stays pinned at the end.";
            break;
        }
        LinearLayout section = host.section(root, heading, description);
        java.util.ArrayList<SoulKeysModeLine.ComponentId> ids =
                new java.util.ArrayList<SoulKeysModeLine.ComponentId>(
                        config.sections().in(region));
        ids.remove(SoulKeysModeLine.ComponentId.LAYOUT);
        if (ids.isEmpty()) {
            TextView empty = host.text("Empty section · hidden until you add a component.",
                    12, host.mutedColor());
            section.addView(empty, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(38)));
        }
        for (int index = 0; index < ids.size(); index++) {
            final SoulKeysModeLine.ComponentId component = ids.get(index);
            final int componentIndex = index;
            LinearLayout row = new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(host.dp(8), host.dp(2), host.dp(4), host.dp(2));

            if (showComponents) {
                Switch visible = new Switch(host);
                visible.setText(modeLineComponentLabel(component));
                visible.setTextColor(host.textColor());
                visible.setTextSize(host.sp(14));
                visible.setChecked(config.isVisible(component));
                visible.setEnabled(component != SoulKeysModeLine.ComponentId.LANGUAGE);
                visible.setOnCheckedChangeListener((button, checked) ->
                        saveModeLineConfig(currentModeLineConfig()
                                .withVisibility(component, checked)));
                row.addView(visible, new LinearLayout.LayoutParams(
                        0, host.dp(48), 1.0f));
                Button tune = host.action("Tune", false,
                        view -> showComponentSettings(component));
                LinearLayout.LayoutParams tuneParams = new LinearLayout.LayoutParams(
                        host.dp(58), host.dp(38));
                tuneParams.leftMargin = host.dp(4);
                row.addView(tune, tuneParams);
            } else {
                TextView name = host.text(modeLineComponentLabel(component), 14, host.textColor());
                name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                row.addView(name, new LinearLayout.LayoutParams(
                        0, host.dp(42), 1.0f));
            }

            if (component == SoulKeysModeLine.ComponentId.LANGUAGE && showComponents) {
                TextView pinned = host.text("PINNED", 9, host.mutedColor());
                pinned.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                row.addView(pinned, new LinearLayout.LayoutParams(host.dp(58), host.dp(40)));
            } else if (showLayout && component != SoulKeysModeLine.ComponentId.LANGUAGE) {
                Button up = host.action("↑", false, view -> {
                    SoulKeysModeLineConfig current = currentModeLineConfig();
                    saveModeLineConfig(current.withSections(
                            current.sections().move(component, -1)));
                });
                up.setEnabled(componentIndex > 0);
                row.addView(up, new LinearLayout.LayoutParams(host.dp(38), host.dp(38)));
                Button down = host.action("↓", false, view -> {
                    SoulKeysModeLineConfig current = currentModeLineConfig();
                    saveModeLineConfig(current.withSections(
                            current.sections().move(component, 1)));
                });
                down.setEnabled(componentIndex < ids.size() - 1);
                LinearLayout.LayoutParams downParams = new LinearLayout.LayoutParams(
                        host.dp(38), host.dp(38));
                downParams.leftMargin = host.dp(4);
                row.addView(down, downParams);
            } else if (showLayout) {
                TextView pinned = host.text("PINNED", 9, host.mutedColor());
                pinned.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                row.addView(pinned, new LinearLayout.LayoutParams(host.dp(58), host.dp(40)));
            }

            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = host.dp(4);
            section.addView(row, rowParams);

            if (showLayout && component != SoulKeysModeLine.ComponentId.LANGUAGE) {
                LinearLayout moveRow = new LinearLayout(host);
                moveRow.setGravity(Gravity.CENTER_VERTICAL);
                TextView moveTitle = host.text("SECTION", 9, host.mutedColor());
                moveTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                moveRow.addView(moveTitle, new LinearLayout.LayoutParams(
                        host.dp(48), host.dp(34)));
                String regionLabel = region == SoulKeysModeLineSections.Region.LEFT
                        ? "Left" : (region == SoulKeysModeLineSections.Region.CENTER
                                ? "Center" : "Right");
                Button moveChoice = host.action("Move from " + regionLabel, false,
                        view -> chooseSection(component));
                moveRow.addView(moveChoice, new LinearLayout.LayoutParams(
                        0, host.dp(36), 1.0f));
                LinearLayout.LayoutParams moveParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(38));
                moveParams.leftMargin = host.dp(8);
                moveParams.topMargin = host.dp(1);
                moveParams.bottomMargin = host.dp(4);
                section.addView(moveRow, moveParams);
            }

            if (showComponents && SoulKeysModeLineActions.supportsTapAction(component)) {
                LinearLayout actionRow = new LinearLayout(host);
                actionRow.setGravity(Gravity.CENTER_VERTICAL);
                TextView actionTitle = host.text("TAP", 9, host.mutedColor());
                actionTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                actionRow.addView(actionTitle, new LinearLayout.LayoutParams(
                        host.dp(48), host.dp(34)));
                SoulKeysModeLineActions.Action currentAction =
                        SoulKeysModeLineActions.actionFor(
                                host.prefs.getString(SoulKeysModeLineActions.STORAGE_KEY, ""),
                                component);
                Button actionChoice = host.action(currentAction.label, false,
                        view -> chooseTapAction(component));
                actionRow.addView(actionChoice, new LinearLayout.LayoutParams(
                        0, host.dp(36), 1.0f));
                LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(38));
                actionParams.leftMargin = host.dp(8);
                actionParams.topMargin = host.dp(1);
                actionParams.bottomMargin = host.dp(4);
                section.addView(actionRow, actionParams);
            } else if (showComponents
                    && SoulKeysModeLineActions.usesLayoutGesture(component)) {
                LinearLayout gestureRow = new LinearLayout(host);
                gestureRow.setGravity(Gravity.CENTER_VERTICAL);
                TextView gestureTitle = host.text("GESTURE", 9, host.mutedColor());
                gestureTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                gestureRow.addView(gestureTitle, new LinearLayout.LayoutParams(
                        host.dp(58), host.dp(38)));
                TextView gestureHint = host.text(
                        "Tap: switch layout  ·  Hold: choose editing engine",
                        11, host.mutedColor());
                gestureHint.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
                gestureHint.setMaxLines(2);
                gestureRow.addView(gestureHint, new LinearLayout.LayoutParams(
                        0, host.dp(38), 1.0f));
                LinearLayout.LayoutParams gestureParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
                gestureParams.leftMargin = host.dp(8);
                gestureParams.topMargin = host.dp(1);
                gestureParams.bottomMargin = host.dp(4);
                section.addView(gestureRow, gestureParams);
            }
        }
        if (showLayout && region == SoulKeysModeLineSections.Region.CENTER) {
            addCenterAlignment(section, config);
        }
    }

    private void addCenterAlignment(LinearLayout section,
            SoulKeysModeLineConfig config) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = host.text("ALIGN", 9, host.mutedColor());
        title.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        row.addView(title, new LinearLayout.LayoutParams(host.dp(48), host.dp(38)));
        String[] labels = {"Left", "Center", "Right"};
        for (int i = 0; i < labels.length; i++) {
            final int alignment = i;
            Button choice = host.action(labels[i], config.alignment() == alignment,
                    view -> saveModeLineConfig(
                            currentModeLineConfig().withAlignment(alignment)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, host.dp(40), 1.0f);
            if (i > 0) params.leftMargin = host.dp(4);
            row.addView(choice, params);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        params.topMargin = host.dp(6);
        section.addView(row, params);
    }

    private void chooseSection(final SoulKeysModeLine.ComponentId component) {
        final SoulKeysModeLineSections.Region[] regions =
                SoulKeysModeLineSections.Region.values();
        String[] labels = {"Left", "Center", "Right"};
        SoulKeysModeLineSections.Region current =
                currentModeLineConfig().sections().regionOf(component);
        int selected = current == null ? 0 : current.ordinal();
        new AlertDialog.Builder(host)
                .setTitle("Move " + modeLineComponentLabel(component))
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    dialog.dismiss();
                    SoulKeysModeLineConfig config = currentModeLineConfig();
                    saveModeLineConfig(config.withSections(
                            config.sections().moveTo(component, regions[which])));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addGeometry(LinearLayout root) {
        LinearLayout section = host.section(root, "KEY ROW GEOMETRY",
                "Every component is a real keyboard key. The panel starts at one typing-row high and can grow to 180% without shrinking the typing area.");
        addStepper(section, "Row width", SoulKeysModeLinePresets.WIDTH_KEY, 60, 100, 2, 100, "%");
        addStepper(section, "Key height", SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
                100, 180, 5, SoulKeysModeLinePresets.DEFAULT_ROW_HEIGHT_SCALE, "%");
        addStepper(section, "Component gap", SoulKeysModeLinePresets.GAP_KEY, 0, 14, 1, 7, " dp");
        addStepper(section, "Corner radius", SoulKeysModeLinePresets.RADIUS_KEY, 0, 16, 1, 8, " dp");
        addStepper(section, "Surface opacity", SoulKeysModeLinePresets.OPACITY_KEY, 20, 100, 5, 92, "%");
        addStepper(section, "Text scale", SoulKeysModeLinePresets.TEXT_SCALE_KEY, 75, 140, 5, 100, "%");
        addBorderSettings(root);
    }

    private void addStepper(LinearLayout root, String label, String key,
            int min, int max, int step, int fallback, String suffix) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = host.text(label, 13, host.textColor());
        row.addView(title, new LinearLayout.LayoutParams(0, host.dp(42), 1.0f));
        int value = Math.max(min, Math.min(max, host.prefs.getInt(key, fallback)));
        TextView current = host.text(value + suffix, 12, host.mutedColor());
        current.setGravity(Gravity.CENTER);
        row.addView(current, new LinearLayout.LayoutParams(host.dp(66), host.dp(42)));
        Button minus = host.action("−", false, view -> {
            int next = Math.max(min, host.prefs.getInt(key, fallback) - step);
            host.prefs.edit().putInt(key, next).apply();
            saveAndRender();
        });
        Button plus = host.action("+", false, view -> {
            int next = Math.min(max, host.prefs.getInt(key, fallback) + step);
            host.prefs.edit().putInt(key, next).apply();
            saveAndRender();
        });
        row.addView(minus, new LinearLayout.LayoutParams(host.dp(38), host.dp(38)));
        LinearLayout.LayoutParams plusParams = new LinearLayout.LayoutParams(host.dp(38), host.dp(38));
        plusParams.leftMargin = host.dp(4);
        row.addView(plus, plusParams);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        params.topMargin = host.dp(3);
        root.addView(row, params);
    }

    private void addAccentChoices(LinearLayout root) {
        LinearLayout section = host.section(root, "ACCENT COLOR",
                "Use the keyboard theme accent or choose a dedicated mode-line color.");
        String[] colors = {"theme", "#8BCF9A", "#7DD3FC", "#F6C177", "#C4A7E7", "#E78A9B"};
        String[] labels = {"Theme", "Phosphor", "Cyan", "Amber", "Violet", "Rose"};
        String selected = host.prefs.getString("soulkeys_mode_line_accent", "theme");
        for (int rowIndex = 0; rowIndex < colors.length; rowIndex += 3) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = rowIndex; i < Math.min(rowIndex + 3, colors.length); i++) {
                final String color = colors[i];
                Button choice = host.action(labels[i], color.equalsIgnoreCase(selected), view -> {
                    host.prefs.edit().putString("soulkeys_mode_line_accent", color).apply();
                    saveAndRender();
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        0, host.dp(42), 1.0f);
                if (i > rowIndex) params.leftMargin = host.dp(5);
                row.addView(choice, params);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
            if (rowIndex > 0) rowParams.topMargin = host.dp(5);
            section.addView(row, rowParams);
        }
    }

    private void addSurfaceStyle(LinearLayout root) {
        LinearLayout surface = host.section(root, "SURFACE STYLE",
                "Choose how the mode-line panel separates from the keyboard. The minimal default uses the keyboard surface.");
        LinearLayout styles = new LinearLayout(host);
        styles.setOrientation(LinearLayout.HORIZONTAL);
        String[] styleIds = {"line", "solid", "outline", "glass"};
        String[] styleLabels = {"Flat", "Solid", "Outline", "Glass"};
        String selectedStyle = host.prefs.getString(SoulKeysModeLinePresets.STYLE_KEY, "line");
        for (int i = 0; i < styleIds.length; i++) {
            final String style = styleIds[i];
            Button choice = host.action(styleLabels[i], style.equals(selectedStyle), view -> {
                host.prefs.edit().putString(SoulKeysModeLinePresets.STYLE_KEY, style).apply();
                saveAndRender();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, host.dp(42), 1.0f);
            if (i > 0) params.leftMargin = host.dp(5);
            styles.addView(choice, params);
        }
        surface.addView(styles, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
    }

    private void addMotion(LinearLayout root) {
        LinearLayout section = host.section(root, "LIVE MOTION",
                "Effects animate continuously while the keyboard is visible. Choose Off to stop redraws.");
        addStepper(section, "Animation speed", SoulKeysModeLinePresets.ANIMATION_SPEED_KEY,
                50, 150, 10, 100, "%");
        String[] ids = {"none", "soft", "pulse", "glow", "breathe", "scan", "orbit", "ripple"};
        String[] labels = {"Off", "Soft", "Pulse", "Glow", "Breathe", "Scan", "Orbit", "Ripple"};
        String selected = host.prefs.getString(SoulKeysModeLinePresets.ANIMATION_KEY, "none");
        for (int rowIndex = 0; rowIndex < ids.length; rowIndex += 3) {
            LinearLayout choices = new LinearLayout(host);
            choices.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = rowIndex; i < Math.min(rowIndex + 3, ids.length); i++) {
                final String id = ids[i];
                Button choice = host.action(labels[i], id.equals(selected), view -> {
                    host.prefs.edit().putString(SoulKeysModeLinePresets.ANIMATION_KEY, id).apply();
                    saveAndRender();
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        0, host.dp(42), 1.0f);
                if (i > rowIndex) params.leftMargin = host.dp(5);
                choices.addView(choice, params);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
            if (rowIndex > 0) rowParams.topMargin = host.dp(5);
            section.addView(choices, rowParams);
        }

        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
    }

}
