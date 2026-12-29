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
import android.util.Log;

/** Class-level and individual-key style editors, kept separate from the main appearance pages. */
final class SoulKeysSettingsKeyStylePages {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysSettingsKeyStyleControls controls;

    SoulKeysSettingsKeyStylePages(SoulKeysSettingsActivity host) {
        this.host = host;
        this.controls = new SoulKeysSettingsKeyStyleControls(host);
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

    private void addAppearancePreviewSafely(LinearLayout root) {
        try {
            host.addAppearancePreview(root);
        } catch (RuntimeException error) {
            Log.e(SoulKeysSettingsActivity.TAG, "Keyboard layout preview failed", error);
            LinearLayout unavailable = host.section(root, "KEYBOARD PREVIEW UNAVAILABLE",
                    "The editor controls remain available without this optional preview.");
            unavailable.addView(host.text(error.getClass().getSimpleName(), 12, host.mutedColor()));
        }
    }

    private void addKeyStylePreview(LinearLayout root, String keyClass, String keyLabel) {
        LinearLayout preview = host.section(root, "LIVE KEYPRESS PREVIEW",
                "This resolves the same class and individual-key style used by the keyboard. Tap the preview to replay the effect.");
        try {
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
        } catch (RuntimeException error) {
            Log.e(SoulKeysSettingsActivity.TAG, "Keypress preview failed", error);
            if (host.motionPreview != null) {
                host.motionPreview.stop();
                if (host.motionPreview.getParent() == preview) {
                    preview.removeView(host.motionPreview);
                }
                host.motionPreview = null;
            }
            preview.addView(host.text("Preview unavailable; editor controls are still usable.",
                    12, host.mutedColor()));
        }
    }

    private void buildSafely(LinearLayout root, String page, Runnable builder) {
        int initialChildren = root.getChildCount();
        try {
            builder.run();
            if (root.getChildCount() == initialChildren) {
                throw new IllegalStateException("The page builder created no content.");
            }
        } catch (RuntimeException error) {
            Log.e(SoulKeysSettingsActivity.TAG, "Failed to build Appearance page " + page, error);
            if (host.motionPreview != null) {
                host.motionPreview.stop();
                host.motionPreview = null;
            }
            host.themePreviewView = null;
            while (root.getChildCount() > initialChildren) {
                root.removeViewAt(initialChildren);
            }
            host.addPageHeader(root, "Appearance editor unavailable",
                    "The editor failed while constructing its controls. The diagnostic is recorded in the application log.");
            LinearLayout diagnostic = host.section(root, "PAGE DIAGNOSTIC",
                    "This is a recoverable Settings-page error, not a keyboard input failure.");
            diagnostic.addView(host.text("Destination: " + page, 12, host.mutedColor()));
            diagnostic.addView(host.text(error.getClass().getSimpleName() + ": "
                    + String.valueOf(error.getMessage()), 12, host.textColor()));
            diagnostic.addView(host.action("Retry editor", true,
                    view -> host.renderPage(page)), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        }
    }

    void buildKeyClassEditor(LinearLayout root) {
        buildSafely(root, SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES,
                () -> buildKeyClassEditorContent(root));
    }

    private void buildKeyClassEditorContent(LinearLayout root) {
        host.addPageHeader(root, "Key classes",
                "Set shared appearance and press behavior for letters, symbols, modifiers, space, actions and utility keys.");
        addAppearancePreviewSafely(root);
        String selected = selectedClass();
        addClassSelector(root, selected, SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES);

        String[] names = {"Letters", "Symbols", "Modifiers", "Space", "Actions", "Utility"};
        LinearLayout classStyle = host.section(root,
                names[classIndex(selected)] + " CLASS STYLE",
                "Changes apply to every physical key in this class unless an individual key overrides them.");
        controls.addOverrideChoices(classStyle, selected, null, "fill",
                new String[] {"theme", "accent", "function", "custom"},
                new String[] {"Theme", "Accent", "Function", "Custom"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill"));
        controls.addOverrideChoices(classStyle, selected, null, "shape",
                new String[] {"rounded", "square", "pill"},
                new String[] {"Rounded", "Square", "Pill"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_shape"));
        controls.addOverrideChoices(classStyle, selected, null, "borderColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"}, "theme");
        controls.addOverrideChoices(classStyle, selected, null, "labelColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_color"));
        controls.addOverrideChoices(classStyle, selected, null, "labelWeight",
                new String[] {"regular", "medium", "bold"},
                new String[] {"Regular", "Medium", "Bold"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_weight"));
        controls.addOverrideChoices(classStyle, selected, null, "alignment",
                new String[] {"left", "center", "right"},
                new String[] {"Left", "Center", "Right"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_alignment"));
        controls.addOverrideChoices(classStyle, selected, null, "font",
                new String[] {"system", "sans", "serif", "monospace"},
                new String[] {"System", "Sans", "Serif", "Mono"},
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_font"));

        controls.addOverrideSlider(classStyle, selected, null, "fillOpacity", 0, 100,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_fill_opacity"), "%");
        controls.addOverrideSlider(classStyle, selected, null, "radius", 0, 24,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_radius"), " dp");
        controls.addOverrideSlider(classStyle, selected, null, "borderWidth", 0, 4,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_border_width"), " dp");
        controls.addOverrideSlider(classStyle, selected, null, "shadow", 0, 12,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_shadow"), " dp");
        controls.addOverrideSlider(classStyle, selected, null, "labelScale", 60, 150,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_scale"), "%");
        controls.addOverrideSlider(classStyle, selected, null, "labelOpacity", 0, 100,
                SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_opacity"), "%");
        controls.addOverrideSlider(classStyle, selected, null, "paddingX", 0, 12, 0, " dp");
        controls.addOverrideSlider(classStyle, selected, null, "paddingY", 0, 12, 0, " dp");
        controls.addOverrideColor(classStyle, selected, null, "fillColor", "Custom key background",
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill_custom_color"));
        controls.addOverrideColor(classStyle, selected, null, "borderCustomColor",
                "Custom border color", "#6B776E");
        controls.addOverrideColor(classStyle, selected, null, "labelCustomColor", "Custom label color",
                SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_custom_color"));
        classStyle.addView(host.action("Reset class overrides", false, view -> {
            SoulKeysKeyStyleOverrides.clearClassOverride(host.prefs, selected);
            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        controls.addPressAnimationControls(classStyle, selected, null, selected);
        addKeyStylePreview(root, selected, null);
    }

    void buildIndividualKeyEditor(LinearLayout root) {
        buildSafely(root, SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL,
                () -> buildIndividualKeyEditorContent(root));
    }

    private void buildIndividualKeyEditorContent(LinearLayout root) {
        host.addPageHeader(root, "Individual keys",
                "Override one physical key without changing the rest of its class. Unset values continue to inherit from the selected key class.");
        addAppearancePreviewSafely(root);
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
            controls.addOverrideChoices(keyStyle, null, keyLabel, "fill",
                    new String[] {"theme", "accent", "function", "custom"},
                    new String[] {"Theme", "Accent", "Function", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "fill",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill")));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "shape",
                    new String[] {"rounded", "square", "pill"},
                    new String[] {"Rounded", "Square", "Pill"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "shape",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_shape")));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "borderColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "borderColor", "theme"));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "labelColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_color")));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "labelWeight",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelWeight",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_weight")));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "alignment",
                    new String[] {"left", "center", "right"},
                    new String[] {"Left", "Center", "Right"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "alignment", "center"));
            controls.addOverrideChoices(keyStyle, null, keyLabel, "font",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Mono"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "font",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_font")));
            controls.addOverrideSlider(keyStyle, null, keyLabel, "fillOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "fillOpacity",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_fill_opacity")), "%");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "radius", 0, 24,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "radius",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_radius")), " dp");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "borderWidth", 0, 4,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "borderWidth",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_border_width")), " dp");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "shadow", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "shadow",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_shadow")), " dp");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "labelScale", 60, 150,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "labelScale",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_scale")), "%");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "labelOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "labelOpacity",
                            SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_label_opacity")), "%");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "paddingX", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "paddingX", 0), " dp");
            controls.addOverrideSlider(keyStyle, null, keyLabel, "paddingY", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, inheritedKeyClass, "paddingY", 0), " dp");
            controls.addOverrideColor(keyStyle, null, keyLabel, "fillColor", "Custom key background",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "fillColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill_custom_color")));
            controls.addOverrideColor(keyStyle, null, keyLabel, "borderCustomColor", "Custom border color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "borderCustomColor", "#6B776E"));
            controls.addOverrideColor(keyStyle, null, keyLabel, "labelCustomColor", "Custom label color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, inheritedKeyClass, "labelCustomColor",
                            SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_label_custom_color")));
            controls.addPressAnimationControls(keyStyle, null, keyLabel, inheritedKeyClass);
            keyStyle.addView(host.action("Remove this individual override", false, view -> {
                SoulKeysKeyStyleOverrides.clearKeyOverride(host.prefs, keyLabel);
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        }
        addKeyStylePreview(root, inheritedKeyClass, keyLabel);
    }



    private int classIndex(String id) {
        String[] classes = SoulKeysKeyStyleOverrides.CLASSES;
        for (int i = 0; i < classes.length; i++) if (classes[i].equals(id)) return i;
        return 0;
    }







}
