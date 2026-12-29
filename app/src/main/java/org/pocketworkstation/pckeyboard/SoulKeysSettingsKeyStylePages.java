package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Class-level and individual-key style editors, kept separate from the main appearance pages. */
final class SoulKeysSettingsKeyStylePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsKeyStylePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void applyAppearancePreset(String preset) {
        SharedPreferences.Editor editor = host.prefs.edit();
        if ("minimal".equals(preset)) {
            editor.putString("soulkeys_theme", "mono")
                    .putString("soulkeys_key_shape", "square")
                    .putInt("soulkeys_key_radius", 4)
                    .putInt("soulkeys_key_gap", 2)
                    .putInt("soulkeys_key_shadow", 0)
                    .putInt("soulkeys_key_border_width", 0)
                    .putString("soulkeys_key_font", "system")
                    .putString("soulkeys_key_label_weight", "regular")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_weight", "regular")
                    .putString("soulkeys_hint_color", "muted");
        } else if ("soft".equals(preset)) {
            editor.putString("soulkeys_theme", "catppuccin-mocha")
                    .putString("soulkeys_key_shape", "rounded")
                    .putInt("soulkeys_key_radius", 14)
                    .putInt("soulkeys_key_gap", 3)
                    .putInt("soulkeys_key_shadow", 3)
                    .putInt("soulkeys_key_border_width", 0)
                    .putString("soulkeys_key_font", "sans")
                    .putString("soulkeys_key_label_weight", "medium")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_weight", "regular")
                    .putString("soulkeys_hint_color", "muted");
        } else {
            editor.putString("soulkeys_theme", "phosphor-high-contrast")
                    .putString("soulkeys_key_shape", "square")
                    .putInt("soulkeys_key_radius", 6)
                    .putInt("soulkeys_key_gap", 1)
                    .putInt("soulkeys_key_shadow", 0)
                    .putInt("soulkeys_key_border_width", 1)
                    .putString("soulkeys_key_font", "monospace")
                    .putString("soulkeys_key_label_weight", "bold")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_font", "monospace")
                    .putString("soulkeys_hint_weight", "medium")
                    .putString("soulkeys_hint_color", "accent");
        }
        editor.apply();
        host.renderPage(new SoulKeysSettingsAppearancePages(host).isAppearancePage(host.currentPage) ? host.currentPage : SoulKeysSettingsActivity.PAGE_APPEARANCE);
    }

    void promptKeyLabelColor() {
        promptCustomColor("Custom key-label color", "soulkeys_key_label_custom_color",
                "soulkeys_key_label_color", "#C6CAD8", SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS);
    }

    void promptHintColor() {
        promptCustomColor("Custom hint color", "soulkeys_hint_custom_color",
                "soulkeys_hint_color", "#777D99", SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS);
    }

    void promptCustomColor(String title, String storageKey, String modeKey,
            String fallback, String page) {
        EditText value = new EditText(host);
        value.setSingleLine(true);
        value.setHint(fallback);
        value.setText(SoulKeysPreferences.getString(host.prefs, storageKey, fallback));
        value.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        new AlertDialog.Builder(host)
                .setTitle(title)
                .setMessage("Enter a six- or eight-digit hexadecimal color, for example " + fallback + ".")
                .setView(value)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    String color = value.getText().toString().trim();
                    try {
                        Color.parseColor(color);
                        if (!color.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
                            throw new IllegalArgumentException("Invalid hexadecimal color.");
                        }
                        host.prefs.edit().putString(storageKey,
                                color.toUpperCase(java.util.Locale.ROOT))
                                .putString(modeKey, "custom").apply();
                        host.renderPage(page);
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(host, "Use #RRGGBB or #AARRGGBB.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private String selectedClass() {
        String storedClass = SoulKeysPreferences.getString(
                host.prefs, "soulkeys_key_class_editor_target", "letter");
        String selected = SoulKeysKeyStyleOverrides.CLASSES[classIndex(storedClass)]
                .equals(storedClass) ? storedClass : "letter";
        if (!selected.equals(storedClass)) {
            host.prefs.edit().putString("soulkeys_key_class_editor_target", selected).apply();
        }
        return selected;
    }

    private void addClassSelector(LinearLayout root, String selected, String returnPage) {
        LinearLayout classes = host.section(root, "KEY CLASS",
                "Select the physical key type whose shared defaults you want to edit.");
        String[] ids = SoulKeysKeyStyleOverrides.CLASSES;
        String[] names = {"Letters", "Symbols", "Modifiers", "Space", "Actions", "Utility"};
        LinearLayout row = null;
        for (int i = 0; i < ids.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = host.dp(8);
                classes.addView(row, rowParams);
            }
            final String id = ids[i];
            boolean active = id.equals(selected);
            Button button = host.action(names[i] + (active ? "  ✓" : ""), active, view -> {
                if (!id.equals(selected)) {
                    host.prefs.edit().remove("soulkeys_key_override_target").apply();
                }
                host.prefs.edit().putString("soulkeys_key_class_editor_target", id).apply();
                host.renderPage(returnPage);
            });
            host.styleSettingsButton(button, active, 12);
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    0, host.dp(48), 1.0f);
            buttonParams.leftMargin = host.dp(4);
            buttonParams.rightMargin = host.dp(4);
            row.addView(button, buttonParams);
        }
    }

    private void addKeyStylePreview(LinearLayout root, String keyClass, String keyLabel) {
        LinearLayout preview = host.section(root, "LIVE KEYPRESS PREVIEW",
                "This resolves the same class and individual-key style used by the keyboard. Tap the preview to replay the effect.");
        host.motionPreview = new SoulKeysMotionDemoView(host);
        preview.addView(host.motionPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(156)));
        host.motionPreview.playKeyStyle(keyClass, keyLabel);
        Button replay = host.action("Replay keypress  ↻", true,
                view -> host.motionPreview.playKeyStyle(keyClass, keyLabel));
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48));
        replayParams.topMargin = host.dp(8);
        preview.addView(replay, replayParams);
    }

    void buildKeyClassEditor(LinearLayout root) {
        host.addPageHeader(root, "Key classes",
                "Set shared appearance and press behavior for letters, symbols, modifiers, space, actions and utility keys.");
        host.addAppearancePreview(root);
        String selected = selectedClass();
        addClassSelector(root, selected, SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES);

        String[] names = {"Letters", "Symbols", "Modifiers", "Space", "Actions", "Utility"};
        LinearLayout classStyle = host.section(root,
                names[classIndex(selected)] + " CLASS STYLE",
                "Changes apply to every physical key in this class unless an individual key overrides them.");
        addOverrideChoices(classStyle, selected, null, "fill",
                new String[] {"theme", "accent", "function", "custom"},
                new String[] {"Theme", "Accent", "Function", "Custom"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill"));
        addOverrideChoices(classStyle, selected, null, "shape",
                new String[] {"rounded", "square", "pill"},
                new String[] {"Rounded", "Square", "Pill"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_shape"));
        addOverrideChoices(classStyle, selected, null, "borderColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"}, "theme");
        addOverrideChoices(classStyle, selected, null, "labelColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_color"));
        addOverrideChoices(classStyle, selected, null, "labelWeight",
                new String[] {"regular", "medium", "bold"},
                new String[] {"Regular", "Medium", "Bold"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_weight"));
        addOverrideChoices(classStyle, selected, null, "alignment",
                new String[] {"left", "center", "right"},
                new String[] {"Left", "Center", "Right"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_alignment"));
        addOverrideChoices(classStyle, selected, null, "font",
                new String[] {"system", "sans", "serif", "monospace"},
                new String[] {"System", "Sans", "Serif", "Mono"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_font"));

        addOverrideSlider(classStyle, selected, null, "fillOpacity", 0, 100,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_fill_opacity"), "%");
        addOverrideSlider(classStyle, selected, null, "radius", 0, 24,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_radius"), " dp");
        addOverrideSlider(classStyle, selected, null, "borderWidth", 0, 4,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_border_width"), " dp");
        addOverrideSlider(classStyle, selected, null, "shadow", 0, 12,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_shadow"), " dp");
        addOverrideSlider(classStyle, selected, null, "labelScale", 60, 150,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_scale"), "%");
        addOverrideSlider(classStyle, selected, null, "labelOpacity", 0, 100,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_opacity"), "%");
        addOverrideSlider(classStyle, selected, null, "paddingX", 0, 12, 0, " dp");
        addOverrideSlider(classStyle, selected, null, "paddingY", 0, 12, 0, " dp");
        addOverrideColor(classStyle, selected, null, "fillColor", "Custom key background",
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill_custom_color"));
        addOverrideColor(classStyle, selected, null, "borderCustomColor",
                "Custom border color", "#6B776E");
        addOverrideColor(classStyle, selected, null, "labelCustomColor", "Custom label color",
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_custom_color"));
        classStyle.addView(host.action("Reset class overrides", false, view -> {
            SoulKeysKeyStyleOverrides.clearClassOverride(host.prefs, selected);
            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        addPressAnimationControls(classStyle, selected, null, selected);
        addKeyStylePreview(root, selected, null);
    }

    void buildIndividualKeyEditor(LinearLayout root) {
        host.addPageHeader(root, "Individual keys",
                "Override one physical key without changing the rest of its class. Unset values continue to inherit from the selected key class.");
        host.addAppearancePreview(root);
        String selected = selectedClass();
        addClassSelector(root, selected, SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);

        LinearLayout individual = host.section(root, "INDIVIDUAL KEY OVERRIDE",
                "Choose a key from the quick list or enter its visible label. For icon-only or duplicate-label keys, use code:<primary key code>.");
        String storedKeyLabel = SoulKeysPreferences.getString(
                host.prefs, "soulkeys_key_override_target", null);
        String candidateKeyLabel = storedKeyLabel == null || storedKeyLabel.trim().isEmpty()
                ? SoulKeysKeyIdentity.sampleLabelForClass(selected) : storedKeyLabel.trim();
        final String keyLabel = SoulKeysKeyIdentity.fromLabel(candidateKeyLabel).equals("key:unknown")
                ? SoulKeysKeyIdentity.sampleLabelForClass(selected) : candidateKeyLabel;
        String resolvedKeyClass = SoulKeysKeyIdentity.classForLabel(keyLabel);
        final String inheritedKeyClass = resolvedKeyClass == null ? selected : resolvedKeyClass;

        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint("Visible key label or code:29");
        input.setText(keyLabel);
        input.setTextColor(host.textColor());
        input.setHintTextColor(host.mutedColor());
        input.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(8));
        input.setBackground(host.surface(host.panelColor(), 12));
        individual.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));

        LinearLayout quickKeys = null;
        String[] commonKeys = {"code:113", "code:97", "@", "code:49", "code:10",
                "code:32", "Tab", "code:-1"};
        String[] commonKeyLabels = {"Q", "A", "@", "1", "Enter", "Space", "Tab", "Shift"};
        for (int i = 0; i < commonKeys.length; i++) {
            if (i % 3 == 0) {
                quickKeys = new LinearLayout(host);
                quickKeys.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams quickRowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                quickRowParams.topMargin = host.dp(6);
                individual.addView(quickKeys, quickRowParams);
            }
            final String commonKey = commonKeys[i];
            String commonKeyLabel = commonKeyLabels[i];
            boolean activeKey = SoulKeysKeyIdentity.fromLabel(commonKey)
                    .equals(SoulKeysKeyIdentity.fromLabel(keyLabel));
            Button quickKey = host.action(commonKeyLabel.toUpperCase(java.util.Locale.ROOT),
                    activeKey, view -> {
                        host.prefs.edit().putString("soulkeys_key_override_target", commonKey).apply();
                        host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
                    });
            host.styleSettingsButton(quickKey, activeKey, 12);
            LinearLayout.LayoutParams quickKeyParams = new LinearLayout.LayoutParams(
                    0, host.dp(42), 1.0f);
            quickKeyParams.leftMargin = host.dp(3);
            quickKeyParams.rightMargin = host.dp(3);
            quickKeys.addView(quickKey, quickKeyParams);
        }

        individual.addView(host.action("Load individual key settings", true, view -> {
            String label = input.getText().toString().trim();
            if (SoulKeysKeyIdentity.fromLabel(label).equals("key:unknown")) {
                Toast.makeText(host, "Enter a key label or a valid code:<number> value.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            host.prefs.edit().putString("soulkeys_key_override_target", label).apply();
            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));

        if (!keyLabel.isEmpty()) {
            LinearLayout keyStyle = host.section(root,
                    "KEY: " + keyLabel.toUpperCase(java.util.Locale.ROOT),
                    "Unset properties inherit from this key's physical class: " + inheritedKeyClass + ".");
            addOverrideChoices(keyStyle, null, keyLabel, "fill",
                    new String[] {"theme", "accent", "function", "custom"},
                    new String[] {"Theme", "Accent", "Function", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "fill",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill")));
            addOverrideChoices(keyStyle, null, keyLabel, "shape",
                    new String[] {"rounded", "square", "pill"},
                    new String[] {"Rounded", "Square", "Pill"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "shape",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_shape")));
            addOverrideChoices(keyStyle, null, keyLabel, "borderColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "borderColor", "theme"));
            addOverrideChoices(keyStyle, null, keyLabel, "labelColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_color")));
            addOverrideChoices(keyStyle, null, keyLabel, "labelWeight",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelWeight",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_weight")));
            addOverrideChoices(keyStyle, null, keyLabel, "alignment",
                    new String[] {"left", "center", "right"},
                    new String[] {"Left", "Center", "Right"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "alignment", "center"));
            addOverrideChoices(keyStyle, null, keyLabel, "font",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Mono"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "font",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_font")));
            addOverrideSlider(keyStyle, null, keyLabel, "fillOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "fillOpacity",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_fill_opacity")), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "radius", 0, 24,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "radius",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_radius")), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "borderWidth", 0, 4,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "borderWidth",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_border_width")), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "shadow", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "shadow",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_shadow")), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "labelScale", 60, 150,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "labelScale",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_scale")), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "labelOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "labelOpacity",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_opacity")), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "paddingX", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "paddingX", 0), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "paddingY", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "paddingY", 0), " dp");
            addOverrideColor(keyStyle, null, keyLabel, "fillColor", "Custom key background",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "fillColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill_custom_color")));
            addOverrideColor(keyStyle, null, keyLabel, "borderCustomColor", "Custom border color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "borderCustomColor", "#6B776E"));
            addOverrideColor(keyStyle, null, keyLabel, "labelCustomColor", "Custom label color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelCustomColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_custom_color")));
            addPressAnimationControls(keyStyle, null, keyLabel, inheritedKeyClass);
            keyStyle.addView(host.action("Remove this individual override", false, view -> {
                SoulKeysKeyStyleOverrides.clearKeyOverride(host.prefs, keyLabel);
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        }
        addKeyStylePreview(root, inheritedKeyClass, keyLabel);
    }

    private void addPressAnimationControls(LinearLayout parent, String keyClass,
            String keyLabel, String inheritedClass) {
        String globalStyle = SoulKeysPreferences.getString(host.prefs, "soulkeys_press_animation", "spring");
        String styleFallback = keyClass != null ? globalStyle
                : SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedClass,
                        "pressAnimation", globalStyle);
        String colorFallback = keyClass != null ? "accent"
                : SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedClass,
                        "pressColor", "accent");
        int intensityFallback = keyClass != null
                ? SoulKeysPreferences.getInt(host.prefs, "soulkeys_press_intensity", 100)
                : SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedClass,
                        "pressIntensity", SoulKeysPreferences.getInt(host.prefs, "soulkeys_press_intensity", 100));
        int speedFallback = keyClass != null
                ? SoulKeysPreferences.getInt(host.prefs, "soulkeys_press_speed", 100)
                : SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedClass,
                        "pressSpeed", SoulKeysPreferences.getInt(host.prefs, "soulkeys_press_speed", 100));

        String[] styles = SoulKeysInteractionMotion.pressStyles();
        String[] values = new String[styles.length + 1];
        String[] labels = new String[styles.length + 1];
        values[0] = "off";
        labels[0] = "Off";
        for (int i = 0; i < styles.length; i++) {
            values[i + 1] = styles[i];
            StringBuilder label = new StringBuilder();
            for (String part : styles[i].split("-")) {
                if (label.length() > 0) label.append(' ');
                label.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) label.append(part.substring(1));
            }
            labels[i + 1] = label.toString();
        }

        String description = keyClass == null
                ? "This key inherits from its physical class: " + inheritedClass
                        + ". It can override the class animation, speed, intensity and effect color."
                : "This class defines the default animation, speed, intensity and effect color for its keys.";
        LinearLayout section = host.section(parent, "KEYPRESS BEHAVIOUR", description);
        addOverrideChoices(section, keyClass, keyLabel, "pressAnimation",
                values, labels, styleFallback);
        addOverrideSlider(section, keyClass, keyLabel, "pressIntensity",
                0, 200, intensityFallback, "%");
        addOverrideSlider(section, keyClass, keyLabel, "pressSpeed",
                50, 200, speedFallback, "%");
        addOverrideChoices(section, keyClass, keyLabel, "pressColor",
                new String[] {"accent", "muted", "custom"},
                new String[] {"Accent", "Muted", "Custom"}, colorFallback);
        String customColorFallback = keyClass != null ? "#B8E49B"
                : SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedClass,
                        "pressCustomColor", "#B8E49B");
        addOverrideColor(section, keyClass, keyLabel, "pressCustomColor",
                "Custom keypress effect color", customColorFallback);
    }

    private int classIndex(String id) {
        String[] classes = SoulKeysKeyStyleOverrides.CLASSES;
        for (int i = 0; i < classes.length; i++) if (classes[i].equals(id)) return i;
        return 0;
    }

    private void addOverrideChoices(LinearLayout parent, String keyClass, String keyLabel,
            String field, String[] values, String[] labels, String fallback) {
        String heading = field.replaceAll("([A-Z])", " $1");
        parent.addView(host.text(heading, 13, host.textColor()));
        LinearLayout row = null;
        for (int i = 0; i < values.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rp.topMargin = host.dp(6);
                parent.addView(row, rp);
            }
            final String value = values[i];
            String current = keyClass != null
                    ? SoulKeysKeyStyleOverrides.classString(host.prefs, keyClass, field, fallback)
                    : SoulKeysKeyStyleOverrides.keyString(host.prefs, keyLabel, field, fallback);
            boolean selected = value.equals(current);
            Button choice = host.action(labels[i] + (selected ? "  ✓" : ""), selected, view -> {
                if (keyClass != null) SoulKeysKeyStyleOverrides.setClassValue(
                        host.prefs, keyClass, field, value);
                else SoulKeysKeyStyleOverrides.setKeyValue(host.prefs, keyLabel, field, value);
                host.renderPage(keyClass != null
                        ? SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES
                        : SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
            });
            host.styleSettingsButton(choice, selected, 12);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, host.dp(48), 1.0f);
            bp.leftMargin = host.dp(4);
            bp.rightMargin = host.dp(4);
            row.addView(choice, bp);
        }
        if (values.length % 2 == 1 && row != null) {
            row.addView(new View(host), new LinearLayout.LayoutParams(0, host.dp(48), 1.0f));
        }
    }

    private void addOverrideSlider(LinearLayout parent, String keyClass, String keyLabel,
            String field, int min, int max, int fallback, String suffix) {
        int initial = keyClass != null
                ? SoulKeysKeyStyleOverrides.classInteger(host.prefs, keyClass, field, fallback)
                : SoulKeysKeyStyleOverrides.keyInteger(host.prefs, keyLabel, field, fallback);
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = host.text(field, 13, host.textColor());
        row.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView value = host.text(initial + suffix, 12, host.accentColor());
        row.addView(value);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = host.dp(8);
        parent.addView(row, rp);
        SeekBar slider = new SeekBar(host);
        slider.setMax(max - min);
        slider.setProgress(Math.max(min, Math.min(max, initial)) - min);
        slider.setMinimumHeight(host.dp(44));
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText((progress + min) + suffix);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                int selected = bar.getProgress() + min;
                if (keyClass != null) SoulKeysKeyStyleOverrides.setClassValue(
                        host.prefs, keyClass, field, Integer.valueOf(selected));
                else SoulKeysKeyStyleOverrides.setKeyValue(
                        host.prefs, keyLabel, field, Integer.valueOf(selected));
                host.renderPage(keyClass != null
                        ? SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES
                        : SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
            }
        });
        parent.addView(slider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
    }

    private void addOverrideColor(LinearLayout parent, String keyClass, String keyLabel,
            String field, String title, String fallback) {
        parent.addView(host.action(title, false, view -> {
            EditText input = new EditText(host);
            input.setSingleLine(true);
            input.setTextSize(14);
            String initialValue = keyClass != null
                    ? SoulKeysKeyStyleOverrides.classString(host.prefs, keyClass, field, fallback)
                    : SoulKeysKeyStyleOverrides.keyString(host.prefs, keyLabel, field, fallback);
            input.setText(initialValue);
            input.setHint("#RRGGBB");
            new AlertDialog.Builder(host)
                    .setTitle(title)
                    .setMessage("Enter a six- or eight-digit hexadecimal color.")
                    .setView(input)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Apply", (dialog, which) -> {
                        String color = input.getText().toString().trim();
                        try {
                            Color.parseColor(color);
                            if (!color.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
                                throw new IllegalArgumentException("Invalid hexadecimal color.");
                            }
                            String modeField = "fillColor".equals(field) ? "fill"
                                    : ("borderCustomColor".equals(field) ? "borderColor"
                                            : ("labelCustomColor".equals(field) ? "labelColor"
                                                    : ("pressCustomColor".equals(field) ? "pressColor" : null)));
                            if (keyClass != null) {
                                SoulKeysKeyStyleOverrides.setClassValue(
                                        host.prefs, keyClass, field, color);
                                if (modeField != null) SoulKeysKeyStyleOverrides.setClassValue(
                                        host.prefs, keyClass, modeField, "custom");
                            } else {
                                SoulKeysKeyStyleOverrides.setKeyValue(host.prefs, keyLabel, field, color);
                                if (modeField != null) SoulKeysKeyStyleOverrides.setKeyValue(
                                        host.prefs, keyLabel, modeField, "custom");
                            }
                            host.renderPage(keyClass != null
                        ? SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES
                        : SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
                        } catch (IllegalArgumentException ignored) {
                            Toast.makeText(host, "Use a valid hex color such as #AABBCC.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }).show();
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
    }

}
