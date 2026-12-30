package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Shared controls for class-level and individual-key appearance editors. */
final class SoulKeysSettingsKeyStyleControls {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsKeyStyleControls(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void addPressAnimationControls(LinearLayout parent, String keyClass,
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

    void addOverrideChoices(LinearLayout parent, String keyClass, String keyLabel,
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

    void addOverrideSlider(LinearLayout parent, String keyClass, String keyLabel,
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

    void addOverrideColor(LinearLayout parent, String keyClass, String keyLabel,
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
