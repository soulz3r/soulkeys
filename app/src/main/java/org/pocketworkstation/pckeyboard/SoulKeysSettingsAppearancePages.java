package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.HorizontalScrollView;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Appearance settings page construction and interactions. */
final class SoulKeysSettingsAppearancePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsAppearancePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    boolean isAppearancePage(String page) {
        return SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS.equals(page);
    }

    void addAppearancePreview(LinearLayout root) {
        LinearLayout previewCard = host.section(root, "LIVE KEYBOARD LAYOUT",
                "Uses the active Standard or Terminal seven-row keyboard layout and applies current key appearance settings.");
        host.themePreviewView = new SoulKeysThemePreviewView(host);
        host.themePreviewView.setContentDescription(
                "Live preview rendered from the selected seven-row Standard or Terminal keyboard layout, using current palette, keycap geometry and label styling.");
        previewCard.addView(host.themePreviewView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(158)));
        host.pinPagePreview(previewCard);
    }

    String paletteGroup(String id) {
        if (id.startsWith("phosphor")) return "Phosphor";
        if (id.startsWith("catppuccin")) return "Catppuccin";
        if (id.startsWith("dracula")) return "Dracula";
        if (id.startsWith("tokyo")) return "Tokyo Night";
        return "More";
    }

    void addPaletteGrid(LinearLayout parent) {
        String[][] palettes = {
            {"phosphor","Phosphor"},{"phosphor-dim","Phosphor Dim"},
            {"phosphor-amber","Phosphor Amber"},{"phosphor-ice","Phosphor Ice"},
            {"phosphor-violet","Phosphor Violet"},{"phosphor-rose","Phosphor Rose"},
            {"phosphor-cyan","Phosphor Cyan"},{"phosphor-mint","Phosphor Mint"},
            {"phosphor-red","Phosphor Red"},{"phosphor-high-contrast","Phosphor High Contrast"},
            {"catppuccin-latte","Latte"},{"catppuccin-frappe","Frappé"},
            {"catppuccin-macchiato","Macchiato"},{"catppuccin-mocha","Mocha"},
            {"dracula","Dracula"},{"dracula-soft","Dracula Soft"},
            {"dracula-alucard","Dracula Alucard"},{"tokyo-night","Tokyo Night"},
            {"tokyo-storm","Tokyo Storm"},{"tokyo-moon","Tokyo Moon"},
            {"tokyo-day","Tokyo Day"},{"everforest-dark","Everforest Dark"},
            {"everforest-medium","Everforest Medium"},{"everforest-light","Everforest Light"},
            {"gruvbox-dark","Gruvbox Dark"},{"gruvbox-light","Gruvbox Light"},
            {"nord","Nord"},{"rose-pine","Rosé Pine"},{"rose-pine-moon","Rosé Pine Moon"},
            {"kanagawa-wave","Kanagawa Wave"},{"kanagawa-dragon","Kanagawa Dragon"},
            {"kanagawa-lotus","Kanagawa Lotus"},{"one-dark","One Dark"},
            {"solarized-dark","Solarized Dark"},{"solarized-light","Solarized Light"},
            {"monokai-pro","Monokai Pro"},{"github-dark","GitHub Dark"},
            {"github-light","GitHub Light"},{"ayu-dark","Ayu Dark"},
            {"ayu-mirage","Ayu Mirage"},{"ayu-light","Ayu Light"},
            {"material-ocean","Material Ocean"},{"amber","Terminal Amber"},
            {"mono","Monochrome"}
        };

        LinearLayout row = null;
        int column = 0;
        ArrayList<Button> paletteButtons = new ArrayList<Button>();
        ArrayList<String> paletteIds = new ArrayList<String>();
        ArrayList<String> paletteLabels = new ArrayList<String>();
        for (String[] palette : palettes) {
            String id = palette[0];
            if (!"All".equals(host.appearanceFilter)
                    && !paletteGroup(id).equals(host.appearanceFilter)) continue;

            if (row == null || column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = host.dp(8);
                parent.addView(row, rowParams);
            }

            boolean selected = id.equals(host.currentTheme());
            Button tile = new Button(host);
            tile.setAllCaps(false);
            tile.setTextSize(host.sp(12));
            tile.setGravity(Gravity.CENTER);
            tile.setMaxLines(3);
            tile.setHorizontallyScrolling(false);
            tile.setIncludeFontPadding(true);
            tile.setMinHeight(host.dp(56));
            tile.setMinimumHeight(host.dp(56));
            tile.setPadding(host.dp(5), host.dp(6), host.dp(5), host.dp(6));
            tile.setText(palette[1] + (selected ? "\n✓ Selected" : ""));
            host.styleSettingsButton(tile,
                    SoulKeysTheme.background(id), SoulKeysTheme.pressedBackground(id),
                    SoulKeysTheme.text(id, SoulKeysSettingsActivity.FALLBACK_TEXT),
                    selected ? SoulKeysTheme.accent(id) : SoulKeysTheme.functionBackground(id),
                    13);
            tile.setContentDescription(palette[1] + (selected ? ", selected" : ""));
            tile.setSelected(selected);
            paletteButtons.add(tile);
            paletteIds.add(id);
            paletteLabels.add(palette[1]);
            tile.setOnClickListener(view -> {
                host.prefs.edit().putString("soulkeys_theme", id).apply();
                for (int index = 0; index < paletteButtons.size(); index++) {
                    boolean active = id.equals(paletteIds.get(index));
                    Button choice = paletteButtons.get(index);
                    String choiceLabel = paletteLabels.get(index);
                    choice.setText(choiceLabel + (active ? "\n✓ Selected" : ""));
                    choice.setContentDescription(choiceLabel + (active ? ", selected" : ""));
                    choice.setSelected(active);
                    host.styleSettingsButton(choice,
                            SoulKeysTheme.background(paletteIds.get(index)),
                            SoulKeysTheme.pressedBackground(paletteIds.get(index)),
                            SoulKeysTheme.text(paletteIds.get(index),
                                    SoulKeysSettingsActivity.FALLBACK_TEXT),
                            active ? SoulKeysTheme.accent(paletteIds.get(index))
                                    : SoulKeysTheme.functionBackground(paletteIds.get(index)),
                            13);
                }
                if (host.themePreviewView != null) host.themePreviewView.invalidate();
            });

            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            tileParams.leftMargin = host.dp(4);
            tileParams.rightMargin = host.dp(4);
            row.addView(tile, tileParams);
            column = (column + 1) % 2;
        }
        if (row != null && column == 1) {
            View spacer = new View(host);
            row.addView(spacer, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        }
    }

    void showCustomPaletteDialog(String returnPage) {
        String[] labels = {"Key and deck base", "Function key", "Pressed key",
                "Foreground", "Hint text", "Accent", "Cursor"};
        int[] defaults = {
            SoulKeysTheme.background("phosphor"),
            SoulKeysTheme.functionBackground("phosphor"),
            SoulKeysTheme.pressedBackground("phosphor"),
            SoulKeysTheme.text("phosphor", SoulKeysSettingsActivity.FALLBACK_TEXT),
            SoulKeysTheme.hint("phosphor", SoulKeysSettingsActivity.FALLBACK_MUTED),
            SoulKeysTheme.accent("phosphor"),
            SoulKeysTheme.cursor("phosphor", SoulKeysSettingsActivity.FALLBACK_TEXT)
        };
        LinearLayout form = host.column();
        form.setPadding(host.dp(4), host.dp(6), host.dp(4), host.dp(2));
        EditText[] fields = new EditText[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView title = host.text(labels[i], 12, host.mutedColor());
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            titleParams.topMargin = host.dp(i == 0 ? 0 : 8);
            form.addView(title, titleParams);
            EditText field = new EditText(host);
            field.setSingleLine(true);
            field.setHint("#RRGGBB");
            field.setText(String.format(java.util.Locale.ROOT, "#%06X", defaults[i] & 0xffffff));
            field.setTextColor(host.textColor());
            field.setHintTextColor(host.mutedColor());
            form.addView(field, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            fields[i] = field;
        }
        new AlertDialog.Builder(host)
                .setTitle("Custom keyboard palette")
                .setMessage("Enter seven hexadecimal colors. The palette is stored locally in your settings.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply palette", (dialog, which) -> {
                    StringBuilder encoded = new StringBuilder("custom:");
                    try {
                        for (int i = 0; i < fields.length; i++) {
                            int color = Color.parseColor(fields[i].getText().toString().trim());
                            if (i > 0) encoded.append(',');
                            encoded.append(String.format(java.util.Locale.ROOT,
                                    "#%06X", color & 0xffffff));
                        }
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(host, "Use valid #RRGGBB colors for every field.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!SoulKeysTheme.isValid(encoded.toString())) {
                        Toast.makeText(host, "The custom palette is invalid.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    host.prefs.edit().putString("soulkeys_theme", encoded.toString()).apply();
                    host.renderPage(returnPage);
                }).show();
    }

    void buildAppearance(LinearLayout root) {
        host.addPageHeader(root, "Appearance",
                "A visual workspace for the keyboard. Preview changes, then open a focused panel to tune each part.");
        addAppearancePreview(root);

        LinearLayout active = host.section(root, "ACTIVE APPEARANCE",
                "The selected palette and visual settings are applied immediately.");
        active.addView(host.text("PALETTE  ·  " + host.currentThemeLabel(), 13, host.accentColor()));
        active.addView(host.text("KEYCAPS  ·  "
                + host.prefs.getString("soulkeys_key_shape", "rounded") + "  /  "
                + host.prefs.getInt("soulkeys_key_radius", 10) + " dp radius  /  "
                + host.prefs.getInt("soulkeys_key_gap", 2) + " gap", 12, host.mutedColor()));
        active.addView(host.text("TYPE  ·  "
                + host.prefs.getString("soulkeys_key_font", "system") + "  /  "
                + host.prefs.getString("soulkeys_key_label_weight", "medium"), 12, host.mutedColor()));

        host.addPageCard(root, "◉", "Colors & palettes",
                "Browse the palette library, make a custom palette or apply a complete preset.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS, host.currentThemeLabel());
        host.addPageCard(root, "▦", "Keycap geometry",
                "Shape, fill, spacing, borders, function-key contrast and shadow.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS,
                host.prefs.getString("soulkeys_key_shape", "rounded") + "  ·  "
                        + host.prefs.getInt("soulkeys_key_radius", 10) + " dp");
        host.addPageCard(root, "▦", "Key classes & individual keys",
                "Customize letters, symbols, modifiers, space, actions and utility keys separately, with individual key overrides.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES, "6 CLASSES  ·  PER-KEY OVERRIDES");
        host.addPageCard(root, "Aa", "Key typography",
                "Typeface, size, weight, alignment, color and label placement.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS,
                host.prefs.getString("soulkeys_key_font", "system") + "  ·  "
                        + host.prefs.getInt("soulkeys_key_label_scale", 100) + "%");
        host.addPageCard(root, "˙", "Shift & alternate hints",
                "Tune the small corner legends independently from primary key labels.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS,
                host.prefs.getString("soulkeys_hint_font", "system") + "  ·  "
                        + host.prefs.getInt("soulkeys_hint_scale", 100) + "%");
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_APPEARANCE);
    }

    void buildAppearanceDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS.equals(page)) {
            host.addPageHeader(root, "Colors & palettes",
                    "Choose a built-in palette or open the preset and custom palette workshop.");
            addAppearancePreview(root);
            host.addPageCard(root, "◉", "Palette library",
                    "Browse and apply all built-in color palettes.",
                    SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES, host.currentThemeLabel());
            host.addPageCard(root, "✦", "Presets & custom palette",
                    "Apply a complete visual preset or edit your own seven-color palette.",
                    SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS, "CUSTOMIZE");
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES.equals(page)) {
            host.addPageHeader(root, "Palette library",
                    "Browse all 44 built-in palettes. Selection is applied immediately.");
            addAppearancePreview(root);
            LinearLayout themes = host.section(root, "COLOR PALETTES",
                    "Filter the library by its visual family.");
            LinearLayout paletteGrid = host.column();
            host.addFilterChips(themes,
                    new String[] {"All", "Phosphor", "Catppuccin", "Dracula", "Tokyo Night", "More"},
                    host.appearanceFilter, value -> {
                        host.appearanceFilter = value;
                        paletteGrid.removeAllViews();
                        addPaletteGrid(paletteGrid);
                    });
            themes.addView(paletteGrid, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            addPaletteGrid(paletteGrid);
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS.equals(page)) {
            host.addPageHeader(root, "Presets & custom palette",
                    "Apply a complete visual starting point, then fine-tune individual settings.");
            addAppearancePreview(root);
            LinearLayout presets = host.section(root, "QUICK APPEARANCE PRESETS",
                    "Presets update the palette and related keycap settings together.");
            presets.addView(host.action("Minimal", false, view -> applyAppearancePreset("minimal")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
            presets.addView(host.action("Soft", false, view -> applyAppearancePreset("soft")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
            presets.addView(host.action("Terminal contrast", false,
                    view -> applyAppearancePreset("terminal")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42)));
            addKeyAppearancePresetGrid(root);
            addCompletePresetGrid(root);
            LinearLayout custom = host.section(root, "CUSTOM PALETTE",
                    "Create a local seven-color palette for the keyboard deck, keycaps and labels.");
            custom.addView(host.action("Edit custom palette", true,
                    view -> showCustomPaletteDialog(SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
            custom.addView(host.action("Return to Phosphor", false, view -> {
                host.prefs.edit().putString("soulkeys_theme", "phosphor").apply();
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES.equals(page)) {
            buildKeyClassEditor(root);
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS.equals(page)) {
            host.addPageHeader(root, "Keycap styling",
                    "Separate key shape and spacing from the way key surfaces are filled.");
            addAppearancePreview(root);
            host.addPageCard(root, "▦", "Geometry",
                    "Corner radius, separation, outline and shadow.",
                    SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY,
                    host.prefs.getString("soulkeys_key_shape", "rounded"));
            host.addPageCard(root, "◧", "Fill & contrast",
                    "Keycap fill, custom color and function-key emphasis.",
                    SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL,
                    host.prefs.getString("soulkeys_key_fill", "theme"));
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY.equals(page)) {
            host.addPageHeader(root, "Keycap geometry",
                    "Spacing and radius affect appearance only. The underlying hit areas remain unchanged.");
            addAppearancePreview(root);
            LinearLayout geometry = host.section(root, "KEYCAP GEOMETRY",
                    "Adjust the visible keycap shape without shrinking the touch target.");
            host.addSlider(geometry, "Corner radius", "soulkeys_key_radius", 4, 16, 10, " dp");
            host.addSlider(geometry, "Key separation", "soulkeys_key_gap", 0, 6, 2, " dp");
            host.addSlider(geometry, "Key outline width", "soulkeys_key_border_width", 0, 3, 0, " dp");
            host.addOptionTiles(geometry, "soulkeys_key_shape", "rounded",
                    new String[] {"rounded", "square", "pill"},
                    new String[] {"Rounded", "Square", "Pill"});
            host.addSlider(geometry, "Key shadow depth", "soulkeys_key_shadow", 0, 8, 0, " dp");
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL.equals(page)) {
            host.addPageHeader(root, "Keycap fill & contrast",
                    "Choose the surface treatment for primary and function keys.");
            addAppearancePreview(root);
            LinearLayout fill = host.section(root, "KEYCAP FILL",
                    "Choose a theme-derived fill or use a custom surface color.");
            host.addOptionTiles(fill, "soulkeys_key_fill", "theme",
                    new String[] {"theme", "accent", "function", "custom"},
                    new String[] {"Theme", "Accent", "Function", "Custom"});
            fill.addView(host.action("Set custom keycap fill", false,
                    view -> promptCustomColor("Custom keycap fill",
                            "soulkeys_key_fill_custom_color", "soulkeys_key_fill",
                            "#202C24", SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            host.addSlider(fill, "Function key emphasis", "soulkeys_function_key_tint",
                    0, 100, 100, "%");
            host.addSlider(fill, "Keycap fill opacity", "soulkeys_key_fill_opacity",
                    0, 100, 100, "%");
        } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS.equals(page)) {
            host.addPageHeader(root, "Key typography",
                    "Tune primary key legends independently from the smaller corner hints.");
            addAppearancePreview(root);
            LinearLayout typography = host.section(root, "PRIMARY KEY LABELS",
                    "Choose the typeface used for key legends. System preserves platform symbol fallback.");
            host.addToggle(typography, "Show primary key labels",
                    "Hide the main character legend on every key.", "soulkeys_key_labels_visible", true);
            host.addOptionTiles(typography, "soulkeys_key_font", "system",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Monospace"});
            host.addSlider(typography, "Primary label size", "soulkeys_key_label_scale",
                    80, 120, 100, "%");
            host.addOptionTiles(typography, "soulkeys_key_label_weight", "medium",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"});
            host.addOptionTiles(typography, "soulkeys_key_label_color", "theme",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"});
            typography.addView(host.action("Set custom key-label color", false,
                    view -> promptKeyLabelColor()),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            host.addOptionTiles(typography, "soulkeys_key_label_alignment", "center",
                    new String[] {"left", "center", "right"},
                    new String[] {"Left", "Center", "Right"});
            host.addSlider(typography, "Label opacity", "soulkeys_key_label_opacity",
                    10, 100, 100, "%");
            host.addSlider(typography, "Vertical label position", "soulkeys_key_label_offset_y",
                    -10, 10, 0, " dp");
        } else {
            host.addPageHeader(root, "Shift & alternate hints",
                    "Control the small secondary legends shown in key corners.");
            addAppearancePreview(root);
            LinearLayout hints = host.section(root, "SECONDARY LEGENDS",
                    "Small shift and alternate characters can use their own type, weight, color and alignment.");
            host.addToggle(hints, "Show secondary legends",
                    "Hide the small alternate and corner legends.", "soulkeys_hint_visible", true);
            host.addOptionTiles(hints, "soulkeys_hint_font", "system",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Monospace"});
            host.addOptionTiles(hints, "soulkeys_hint_weight", "regular",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"});
            host.addOptionTiles(hints, "soulkeys_hint_color", "theme",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"});
            hints.addView(host.action("Set custom hint color", false,
                    view -> promptHintColor()),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            host.addOptionTiles(hints, "soulkeys_hint_alignment", "right",
                    new String[] {"left", "right"},
                    new String[] {"Left", "Right"});
            host.addSlider(hints, "Hint size", "soulkeys_hint_scale", 60, 140, 100, "%");
            host.addSlider(hints, "Hint opacity", "soulkeys_hint_opacity", 10, 100, 75, "%");
            host.addSlider(hints, "Horizontal position", "soulkeys_hint_offset_x",
                    -12, 12, 0, " dp");
            host.addSlider(hints, "Vertical position", "soulkeys_hint_offset_y",
                    -12, 12, 0, " dp");
        }
        host.addResetButton(root, page);
    }

    private void addKeyAppearancePresetGrid(LinearLayout root) {
        LinearLayout section = host.section(root, "KEY APPEARANCE PRESETS",
                "These change global key styling only. Class and individual-key overrides remain intact.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysVisualPresets.KeyAppearance preset : SoulKeysVisualPresets.keyAppearances()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                section.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Button button = host.action(preset.label, false, view -> {
                SoulKeysVisualPresetApplier.applyKeyAppearance(host.prefs, preset);
                if (host.themePreviewView != null) host.themePreviewView.invalidate();
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, host.dp(46), 1.0f);
            params.leftMargin = host.dp(4);
            params.rightMargin = host.dp(4);
            params.topMargin = host.dp(6);
            row.addView(button, params);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null) {
            row.addView(new View(host), new LinearLayout.LayoutParams(
                    0, host.dp(46), 1.0f));
        }
    }

    private void addCompletePresetGrid(LinearLayout root) {
        LinearLayout section = host.section(root, "COMPLETE KEYBOARD PRESETS",
                "Apply a coordinated key appearance, keypress response, popup surface and popup motion set.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysVisualPresets.Complete preset : SoulKeysVisualPresets.complete()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                section.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Button button = host.action(preset.label, true, view -> {
                SoulKeysVisualPresetApplier.applyComplete(host.prefs, preset);
                if (host.themePreviewView != null) host.themePreviewView.invalidate();
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, host.dp(46), 1.0f);
            params.leftMargin = host.dp(4);
            params.rightMargin = host.dp(4);
            params.topMargin = host.dp(6);
            row.addView(button, params);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null) {
            row.addView(new View(host), new LinearLayout.LayoutParams(
                    0, host.dp(46), 1.0f));
        }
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
        host.renderPage(isAppearancePage(host.currentPage) ? host.currentPage : SoulKeysSettingsActivity.PAGE_APPEARANCE);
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
        value.setText(host.prefs.getString(storageKey, fallback));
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

    private void buildKeyClassEditor(LinearLayout root) {
        host.addPageHeader(root, "Key classes & individual keys",
                "Class styles are shared defaults. An individual key override takes priority over its class.");
        addAppearancePreview(root);

        String selected = host.prefs.getString("soulkeys_key_class_editor_target", "letter");
        LinearLayout classes = host.section(root, "KEY CLASS", "Select the type of key to customize.");
        String[] ids = SoulKeysKeyStyleOverrides.CLASSES;
        String[] names = {"Letters", "Symbols", "Modifiers", "Space", "Actions", "Utility"};
        LinearLayout row = null;
        for (int i = 0; i < ids.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rp.topMargin = host.dp(8);
                classes.addView(row, rp);
            }
            final String id = ids[i];
            boolean active = id.equals(selected);
            Button button = host.action(names[i] + (active ? "  ✓" : ""), active, view -> {
                host.prefs.edit().putString("soulkeys_key_class_editor_target", id).apply();
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
            });
            host.styleSettingsButton(button, active, 12);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, host.dp(48), 1.0f);
            bp.leftMargin = host.dp(4);
            bp.rightMargin = host.dp(4);
            row.addView(button, bp);
        }

        LinearLayout classStyle = host.section(root,
                names[classIndex(selected)] + " CLASS STYLE",
                "Changes are drawn by both the live keyboard and its Settings preview.");
        addOverrideChoices(classStyle, selected, null, "fill",
                new String[] {"theme", "accent", "function", "custom"},
                new String[] {"Theme", "Accent", "Function", "Custom"},
                host.prefs.getString("soulkeys_key_fill", "theme"));
        addOverrideChoices(classStyle, selected, null, "shape",
                new String[] {"rounded", "square", "pill"},
                new String[] {"Rounded", "Square", "Pill"},
                host.prefs.getString("soulkeys_key_shape", "rounded"));
        addOverrideChoices(classStyle, selected, null, "borderColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"}, "theme");
        addOverrideChoices(classStyle, selected, null, "labelColor",
                new String[] {"theme", "accent", "muted", "custom"},
                new String[] {"Theme", "Accent", "Muted", "Custom"},
                host.prefs.getString("soulkeys_key_label_color", "theme"));
        addOverrideChoices(classStyle, selected, null, "labelWeight",
                new String[] {"regular", "medium", "bold"},
                new String[] {"Regular", "Medium", "Bold"},
                host.prefs.getString("soulkeys_key_label_weight", "medium"));
        addOverrideChoices(classStyle, selected, null, "alignment",
                new String[] {"left", "center", "right"},
                new String[] {"Left", "Center", "Right"},
                host.prefs.getString("soulkeys_key_label_alignment", "center"));
        addOverrideChoices(classStyle, selected, null, "font",
                new String[] {"system", "sans", "serif", "monospace"},
                new String[] {"System", "Sans", "Serif", "Mono"},
                host.prefs.getString("soulkeys_key_font", "system"));

        addOverrideSlider(classStyle, selected, null, "fillOpacity", 0, 100,
                host.prefs.getInt("soulkeys_key_fill_opacity", 100), "%");
        addOverrideSlider(classStyle, selected, null, "radius", 0, 24,
                host.prefs.getInt("soulkeys_key_radius", 10), " dp");
        addOverrideSlider(classStyle, selected, null, "borderWidth", 0, 4,
                host.prefs.getInt("soulkeys_key_border_width", 0), " dp");
        addOverrideSlider(classStyle, selected, null, "shadow", 0, 12,
                host.prefs.getInt("soulkeys_key_shadow", 0), " dp");
        addOverrideSlider(classStyle, selected, null, "labelScale", 60, 150,
                host.prefs.getInt("soulkeys_key_label_scale", 100), "%");
        addOverrideSlider(classStyle, selected, null, "labelOpacity", 0, 100,
                host.prefs.getInt("soulkeys_key_label_opacity", 100), "%");
        addOverrideSlider(classStyle, selected, null, "paddingX", 0, 12, 0, " dp");
        addOverrideSlider(classStyle, selected, null, "paddingY", 0, 12, 0, " dp");
        addOverrideColor(classStyle, selected, null, "fillColor", "Custom key background",
                host.prefs.getString("soulkeys_key_fill_custom_color", "#202C24"));
        addOverrideColor(classStyle, selected, null, "borderCustomColor", "Custom border color", "#6B776E");
        addOverrideColor(classStyle, selected, null, "labelCustomColor", "Custom label color",
                host.prefs.getString("soulkeys_key_label_custom_color", "#C6CAD8"));
        classStyle.addView(host.action("Reset class overrides", false, view -> {
            SoulKeysKeyStyleOverrides.clearClassOverride(host.prefs, selected);
            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));

        LinearLayout individual = host.section(root, "INDIVIDUAL KEY OVERRIDE",
                "Enter a visible key label such as q, Enter, Space or Tab. For icon-only keys use code:<primary key code>. Individual values take priority over class styles.");
        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint("Visible key label");
        input.setText(host.prefs.getString("soulkeys_key_override_target", ""));
        input.setTextColor(host.textColor());
        input.setHintTextColor(host.mutedColor());
        input.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(8));
        input.setBackground(host.surface(host.panelColor(), 12));
        individual.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        individual.addView(host.action("Load individual key", true, view -> {
            String label = input.getText().toString().trim();
            if (label.isEmpty()) {
                Toast.makeText(host, "Enter a visible key label first.", Toast.LENGTH_SHORT).show();
                return;
            }
            host.prefs.edit().putString("soulkeys_key_override_target", label).apply();
            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));

        String keyLabel = host.prefs.getString("soulkeys_key_override_target", "").trim();
        if (!keyLabel.isEmpty()) {
            LinearLayout keyStyle = host.section(root,
                    "KEY: " + keyLabel.toUpperCase(java.util.Locale.ROOT),
                    "Unset properties inherit from the selected key class.");
            addOverrideChoices(keyStyle, null, keyLabel, "fill",
                    new String[] {"theme", "accent", "function", "custom"},
                    new String[] {"Theme", "Accent", "Function", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "fill",
                            host.prefs.getString("soulkeys_key_fill", "theme")));
            addOverrideChoices(keyStyle, null, keyLabel, "shape",
                    new String[] {"rounded", "square", "pill"},
                    new String[] {"Rounded", "Square", "Pill"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "shape",
                            host.prefs.getString("soulkeys_key_shape", "rounded")));
            addOverrideChoices(keyStyle, null, keyLabel, "borderColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "borderColor", "theme"));
            addOverrideChoices(keyStyle, null, keyLabel, "labelColor",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "labelColor",
                            host.prefs.getString("soulkeys_key_label_color", "theme")));
            addOverrideChoices(keyStyle, null, keyLabel, "labelWeight",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "labelWeight",
                            host.prefs.getString("soulkeys_key_label_weight", "medium")));
            addOverrideChoices(keyStyle, null, keyLabel, "alignment",
                    new String[] {"left", "center", "right"},
                    new String[] {"Left", "Center", "Right"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "alignment", "center"));
            addOverrideChoices(keyStyle, null, keyLabel, "font",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Mono"},
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "font",
                            host.prefs.getString("soulkeys_key_font", "system")));
            addOverrideSlider(keyStyle, null, keyLabel, "fillOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "fillOpacity",
                            host.prefs.getInt("soulkeys_key_fill_opacity", 100)), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "radius", 0, 24,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "radius",
                            host.prefs.getInt("soulkeys_key_radius", 10)), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "borderWidth", 0, 4,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "borderWidth",
                            host.prefs.getInt("soulkeys_key_border_width", 0)), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "shadow", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "shadow",
                            host.prefs.getInt("soulkeys_key_shadow", 0)), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "labelScale", 60, 150,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "labelScale",
                            host.prefs.getInt("soulkeys_key_label_scale", 100)), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "labelOpacity", 0, 100,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "labelOpacity",
                            host.prefs.getInt("soulkeys_key_label_opacity", 100)), "%");
            addOverrideSlider(keyStyle, null, keyLabel, "paddingX", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "paddingX", 0), " dp");
            addOverrideSlider(keyStyle, null, keyLabel, "paddingY", 0, 12,
                    SoulKeysKeyStyleOverrides.classInteger(host.prefs, selected, "paddingY", 0), " dp");
            addOverrideColor(keyStyle, null, keyLabel, "fillColor", "Custom key background",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "fillColor",
                            host.prefs.getString("soulkeys_key_fill_custom_color", "#202C24")));
            addOverrideColor(keyStyle, null, keyLabel, "borderCustomColor", "Custom border color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "borderCustomColor", "#6B776E"));
            addOverrideColor(keyStyle, null, keyLabel, "labelCustomColor", "Custom label color",
                    SoulKeysKeyStyleOverrides.classString(host.prefs, selected, "labelCustomColor",
                            host.prefs.getString("soulkeys_key_label_custom_color", "#C6CAD8")));
            keyStyle.addView(host.action("Remove this individual override", false, view -> {
                SoulKeysKeyStyleOverrides.clearKeyOverride(host.prefs, keyLabel);
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        }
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
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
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
                host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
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
                            if (keyClass != null) SoulKeysKeyStyleOverrides.setClassValue(
                                    host.prefs, keyClass, field, color);
                            else SoulKeysKeyStyleOverrides.setKeyValue(host.prefs, keyLabel, field, color);
                            host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES);
                        } catch (IllegalArgumentException ignored) {
                            Toast.makeText(host, "Use a valid hex color such as #AABBCC.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }).show();
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
    }

}
