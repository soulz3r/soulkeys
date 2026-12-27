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

/** KeyboardProfile settings page construction and interactions. */
final class SoulKeysSettingsKeyboardProfilePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsKeyboardProfilePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void addTextHeightSlider(LinearLayout parent, String title, String key) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = host.text(title, 14, host.textColor());
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        int initial;
        try {
            initial = Integer.parseInt(host.prefs.getString(key, "30").replace("%", "").trim());
        } catch (RuntimeException ignored) {
            initial = 30;
        }
        initial = Math.max(20, Math.min(45, initial));
        TextView value = host.text(initial + "%", 14, host.accentColor());
        row.addView(value);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = host.dp(12);
        parent.addView(row, rowParams);

        SeekBar slider = new SeekBar(host);
        slider.setMax(25);
        slider.setProgress(initial - 20);
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText((progress + 20) + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                host.prefs.edit().putString(key, Integer.toString(bar.getProgress() + 20)).apply();
            }
        });
        parent.addView(slider);
    }

    Button modeChoice(String label, boolean selected, View.OnClickListener listener) {
        Button choice = host.action(label + (selected ? "  ✓" : ""), selected, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48));
        params.topMargin = host.dp(7);
        return choice;
    }

    void buildKeyboard(LinearLayout root) {
        host.addPageHeader(root, "Keyboard",
                "Tune the layout, supported editing behaviour and physical controls.");
        host.addPageCard(root, "▦", "Layout",
                "Terminal or Standard QWERTY key arrangement.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT,
                SoulKeysPreferences.getKeyboardLayout(host.prefs).storageValue());
        host.addPageCard(root, "⌘", "Editing behaviour",
                "Choose Standard or Readline text editing.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE,
                host.currentEditorLabel());
        host.addPageCard(root, "▤", "Mode line",
                "A dedicated seventh row for editor state and language controls.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE, "7TH ROW");
        host.addPageCard(root, "↕", "Keyboard size",
                "Set independent portrait and landscape keyboard heights.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE, "PORTRAIT / LANDSCAPE");
        host.addPageCard(root, "⟳", "Key repeat",
                "Adjust the initial delay and repeat interval.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT,
                host.prefs.getInt("soulkeys_repeat_start_delay", 400) + " ms");
        host.addPageCard(root, "⌁", "Input test",
                "Try the active layout and editing engine in a local field.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST, "LOCAL");
        host.addPageCard(root, "▣", "Learning guides",
                "Learn the supported Readline commands.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_GUIDES, "1 GUIDE");
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD);
    }

    void buildKeyboardDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT.equals(page)) {
            host.addPageHeader(root, "Keyboard layout",
                    "Choose the physical key arrangement independently from the editing engine.");
            LinearLayout layout = host.section(root, "KEYBOARD LAYOUT",
                    "The selected layout controls the arrangement of the keys.");
            SoulKeysModes.KeyboardLayout selectedLayout =
                    SoulKeysPreferences.getKeyboardLayout(host.prefs);
            layout.addView(modeChoice("Terminal layout",
                    selectedLayout == SoulKeysModes.KeyboardLayout.TERMINAL, view -> {
                        SoulKeysPreferences.setKeyboardLayout(
                                host.prefs, SoulKeysModes.KeyboardLayout.TERMINAL);
                        host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT);
                    }));
            layout.addView(modeChoice("Standard QWERTY layout",
                    selectedLayout == SoulKeysModes.KeyboardLayout.STANDARD, view -> {
                        SoulKeysPreferences.setKeyboardLayout(
                                host.prefs, SoulKeysModes.KeyboardLayout.STANDARD);
                        host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT);
                    }));
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE.equals(page)) {
            host.addPageHeader(root, "Editing behaviour",
                    "The editing behaviour changes command handling, not the physical key layout.");
            LinearLayout engine = host.section(root, "EDITING BEHAVIOUR",
                    "Choose one of the currently supported editing modes.");
            String selected = SoulKeysPreferences.getLegacyEditorMode(host.prefs);
            engine.addView(modeChoice("Standard editing", "default".equals(selected), view -> {
                SoulKeysPreferences.setEditorEngine(host.prefs, SoulKeysModes.EditorEngine.STANDARD);
                host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE);
            }));
            engine.addView(modeChoice("Readline editing  ·  default", "readline".equals(selected), view -> {
                SoulKeysPreferences.setEditorEngine(host.prefs, SoulKeysModes.EditorEngine.READLINE);
                host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE);
            }));

        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE.equals(page)) {
            host.addPageHeader(root, "Mode line",
                    "Choose which live editor details appear and how the status row is arranged.");
            host.section(root, "DEDICATED SEVENTH ROW",
                    "The mode line stays separate from typing keys on Terminal, Standard QWERTY and symbol layouts. Space always inserts a normal space.");
            host.section(root, "GLOBE CONTROL",
                    "The globe action remains pinned to the far right. Tap it to cycle enabled input languages, or open the language selector when only one is configured; hold it to open Android's keyboard picker. The language text can be hidden independently.");
            addModeLineConfiguration(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_BINDINGS.equals(page)) {
            host.addPageHeader(root, "Key bindings",
                    "Inspect the active Emacs command map and configure custom shortcuts.");
            addKeybindingEditor(root);
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE.equals(page)) {
            host.addPageHeader(root, "Keyboard size",
                    "Portrait and landscape values are independent and saved separately.");
            LinearLayout size = host.section(root, "KEYBOARD HEIGHT",
                    "Adjust height for each orientation without changing key geometry.");
            addTextHeightSlider(size, "Portrait height", "settings_height_portrait");
            addTextHeightSlider(size, "Landscape height", "settings_height_landscape");
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT.equals(page)) {
            host.addPageHeader(root, "Key repeat",
                    "Tune how long a key must be held before repeating and the cadence afterwards.");
            LinearLayout repeat = host.section(root, "KEY REPEAT",
                    "Printable keys repeat while held. Modifier keys do not repeat, and sounds play only on initial key-down.");
            host.addSlider(repeat, "Initial repeat delay", "soulkeys_repeat_start_delay",
                    200, 800, 400, " ms");
            host.addSlider(repeat, "Repeat interval", "soulkeys_repeat_interval",
                    25, 120, 50, " ms");
            repeat.addView(host.text("Timing changes apply when the keyboard is reopened.",
                    12, host.mutedColor()));
        } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST.equals(page)) {
            host.addPageHeader(root, "Input test",
                    "Try the current layout and editing engine without leaving Settings.");
            LinearLayout testCard = host.section(root, "INPUT TEST",
                    "Use this field to check ordinary typing and the currently selected command profile.");
            EditText test = new EditText(host);
            test.setText("Type here. Try Ctrl+A, Ctrl+E, Alt+B and Alt+F.");
            test.setTextColor(host.textColor());
            test.setHintTextColor(host.mutedColor());
            test.setTextSize(15);
            test.setMinLines(3);
            test.setMaxLines(4);
            test.setGravity(Gravity.TOP | Gravity.START);
            test.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            test.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NONE
                    | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            test.setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12));
            test.setBackground(host.surface(SoulKeysTheme.functionBackground(host.currentTheme()), 14));
            LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            testParams.topMargin = host.dp(10);
            testCard.addView(test, testParams);
        } else {
            host.addPageHeader(root, "Learning guides",
                    "Each guide describes the commands supported by its editing profile.");
            LinearLayout learning = host.section(root, "LEARN THE EDITING MODES",
                    "Choose a guide to inspect its key sequences and practice its commands.");
            learning.addView(host.action("Open Readline guide", true,
                    view -> host.renderPage(SoulKeysSettingsActivity.PAGE_READLINE)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
        }
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_KEYBOARD);
    }


    private SoulKeysModeLineConfig currentModeLineConfig() {
        return SoulKeysModeLineConfig.fromStorage(
                host.prefs.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                host.prefs.getString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE),
                host.prefs.getInt(SoulKeysModeLineConfig.DENSITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_DENSITY));
    }

    private void saveModeLineConfig(SoulKeysModeLineConfig config) {
        host.prefs.edit()
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .apply();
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

        Button reset = host.action("Reset mode-line defaults", false,
                view -> saveModeLineConfig(SoulKeysModeLineConfig.defaults()));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        resetParams.topMargin = host.dp(10);
        root.addView(reset, resetParams);
    }

    void addKeybindingEditor(LinearLayout root) {
        LinearLayout bindings = host.section(root, "EMACS KEYBINDINGS",
                "Custom bindings override the built-in Emacs map and are saved with profiles. Multi-key prefixes are shown in the Emacs guide.");
        TextView presetSummary = host.text(
                "The Emacs guide lists every built-in shortcut, explains each command, and includes practical exercises. Custom bindings are resolved by the same dispatcher.",
                12, host.mutedColor());
        presetSummary.setPadding(host.dp(2), host.dp(4), host.dp(2), host.dp(10));
        bindings.addView(presetSummary);

        java.util.Map<String, String> custom =
                SoulKeysKeymapStore.customBindings(host.prefs);
        if (custom.isEmpty()) {
            TextView empty = host.text("No custom overrides. The selected editing engine uses its built-in bindings.",
                    13, host.mutedColor());
            bindings.addView(empty);
        } else {
            for (java.util.Map.Entry<String, String> entry : custom.entrySet()) {
                LinearLayout row = new LinearLayout(host);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(host.dp(10), host.dp(3), host.dp(5), host.dp(3));
                row.setBackground(host.surface(host.panelColor(), 10));
                TextView mapping = host.text(entry.getKey() + "  →  " + entry.getValue(),
                        13, host.textColor());
                mapping.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
                row.addView(mapping, new LinearLayout.LayoutParams(0, host.dp(42), 1.0f));
                Button remove = host.action("Remove", false, view -> {
                    SoulKeysKeymapStore.removeBinding(host.prefs, entry.getKey());
                    host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_BINDINGS);
                });
                row.addView(remove, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, host.dp(38)));
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = host.dp(6);
                bindings.addView(row, rowParams);
            }
        }

        Button add = host.action("＋  Add or change binding", true,
                view -> promptForKeyBinding());
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
        addParams.topMargin = host.dp(10);
        bindings.addView(add, addParams);
        Button reset = host.action("Reset to Emacs preset", false, view -> {
            SoulKeysKeymapStore.resetToPreset(host.prefs);
            host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD_BINDINGS);
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        resetParams.topMargin = host.dp(6);
        bindings.addView(reset, resetParams);
    }

    void promptForKeyBinding() {
        EditText shortcut = new EditText(host);
        shortcut.setSingleLine(true);
        shortcut.setHint("C-b, M-f, or C-x C-x");
        shortcut.setTextColor(host.textColor());
        shortcut.setHintTextColor(host.mutedColor());
        shortcut.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        LinearLayout form = host.column();
        form.setPadding(host.dp(4), host.dp(6), host.dp(4), host.dp(2));
        form.addView(shortcut);
        new AlertDialog.Builder(host)
                .setTitle("Choose a shortcut")
                .setMessage("Use C- for Ctrl, M- for Alt/Meta, and separate prefix chords with spaces. Up to three chords are supported.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Choose command", (dialog, which) -> {
                    String normalized = SoulKeysKeymap.normalizeShortcut(
                            shortcut.getText().toString());
                    if (normalized == null) {
                        Toast.makeText(host, "Use a shortcut such as C-b or C-x C-x.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String conflict = SoulKeysKeymap.bindingConflict(
                            SoulKeysKeymapStore.customBindings(host.prefs), normalized);
                    if (conflict != null) {
                        Toast.makeText(host, conflict, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String[] commands = SoulKeysKeymap.commands().toArray(new String[0]);
                    new AlertDialog.Builder(host)
                            .setTitle(normalized + "  →")
                            .setItems(commands, (choice, selected) -> {
                                String command = commands[selected];
                                if (!SoulKeysKeymapStore.setBinding(host.prefs, normalized, command)) {
                                    Toast.makeText(host,
                                            "Could not save the binding. Check the shortcut, command and prefix conflicts.",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                host.renderPage(SoulKeysSettingsActivity.PAGE_KEYBOARD);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                })
                .show();
    }

    void promptForProfile() {
        LinearLayout form = host.column();
        form.setPadding(host.dp(4), host.dp(6), host.dp(4), host.dp(2));
        EditText name = new EditText(host);
        name.setSingleLine(true);
        name.setHint("Profile name");
        name.setTextColor(host.textColor());
        name.setHintTextColor(host.mutedColor());
        form.addView(name);
        new AlertDialog.Builder(host)
                .setTitle("Save current configuration")
                .setMessage("Create a local profile with the current keyboard, appearance, motion and feedback settings.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String profileName = name.getText().toString().trim();
                    if (profileName.isEmpty()) {
                        Toast.makeText(host, "Enter a profile name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = SoulKeysProfileStore.createId(profileName, host.prefs);
                    SoulKeysProfile profile = SoulKeysProfileStore.capture(host.prefs, id, profileName);
                    SoulKeysProfileStore.save(host.prefs, profile);
                    SoulKeysProfileStore.apply(host.prefs, profile);
                    host.renderPage(SoulKeysSettingsActivity.PAGE_PROFILES);
                })
                .show();
    }

    void confirmDeleteProfile(SoulKeysProfile profile) {
        new AlertDialog.Builder(host)
                .setTitle("Delete " + profile.getName() + "?")
                .setMessage("This removes the saved profile. Your current keyboard settings will not change.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    SoulKeysProfileStore.delete(host.prefs, profile.getId());
                    host.renderPage(SoulKeysSettingsActivity.PAGE_PROFILES);
                })
                .show();
    }

    void showProfileNameDialog(SoulKeysProfile profile, boolean duplicate) {
        EditText name = new EditText(host);
        name.setSingleLine(true);
        name.setTextColor(host.textColor());
        name.setHintTextColor(host.mutedColor());
        name.setHint("Profile name");
        name.setText(duplicate ? "Copy of " + profile.getName() : profile.getName());
        name.setSelection(name.getText().length());
        new AlertDialog.Builder(host)
                .setTitle(duplicate ? "Duplicate profile" : "Rename profile")
                .setView(name)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(duplicate ? "Duplicate" : "Rename", (dialog, which) -> {
                    String newName = name.getText().toString().trim();
                    if (newName.isEmpty() || newName.length() > 48) {
                        Toast.makeText(host, "Use a profile name between 1 and 48 characters.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = duplicate
                            ? SoulKeysProfileStore.createId(newName, host.prefs)
                            : profile.getId();
                    HashMap<String, String> values =
                            new HashMap<String, String>(profile.toMap());
                    values.put("id", id);
                    values.put("name", newName);
                    SoulKeysProfileStore.save(host.prefs, SoulKeysProfile.fromMap(values));
                    if (duplicate) SoulKeysProfileStore.copyModeLineProfile(
                            host.prefs, profile.getId(), id);
                    host.renderPage(SoulKeysSettingsActivity.PAGE_PROFILES);
                }).show();
    }

    void buildProfiles(LinearLayout root) {
        host.addPageHeader(root, "Profiles",
                "Save complete local configurations and switch between them without rebuilding every setting.");
        LinearLayout create = host.section(root, "YOUR CONFIGURATIONS",
                "A profile captures layout, editing engine, mode-line components, portrait and landscape height, appearance, motion, sound and haptics.");
        Button save = host.action("＋  Save current configuration", true,
                view -> promptForProfile());
        create.addView(save, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));

        List<SoulKeysProfile> profiles = SoulKeysProfileStore.list(host.prefs);
        String active = SoulKeysProfileStore.activeId(host.prefs);
        if (profiles.isEmpty()) {
            LinearLayout empty = host.section(root, "NO SAVED PROFILES",
                    "Create a profile to keep a named snapshot of your current setup.");
            empty.addView(host.text("Profiles stay on this device. Nothing is uploaded.",
                    12, host.mutedColor()));
        }
        for (SoulKeysProfile profile : profiles) {
            LinearLayout card = host.section(root, profile.getName(),
                    profile.getLayout().storageValue().toUpperCase() + "  ·  "
                    + profile.getEditorEngine().storageValue().toUpperCase()
                    + "  ·  " + profile.getTheme()
                    + "  ·  " + profile.getKeyboardHeightPortraitPercent() + "% / "
                    + profile.getKeyboardHeightLandscapePercent() + "%");
            if (profile.getId().equals(active)) {
                TextView badge = host.text("ACTIVE PROFILE", 10, host.accentColor());
                badge.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                card.addView(badge);
            }
            LinearLayout firstActions = new LinearLayout(host);
            firstActions.setOrientation(LinearLayout.HORIZONTAL);
            Button apply = host.action("Use profile", true, view -> {
                SoulKeysProfileStore.apply(host.prefs, profile);
                host.renderPage(SoulKeysSettingsActivity.PAGE_PROFILES);
            });
            firstActions.addView(apply, new LinearLayout.LayoutParams(
                    0, host.dp(44), 1.0f));
            Button rename = host.action("Rename", false,
                    view -> showProfileNameDialog(profile, false));
            LinearLayout.LayoutParams renameParams = new LinearLayout.LayoutParams(
                    0, host.dp(44), 1.0f);
            renameParams.leftMargin = host.dp(6);
            firstActions.addView(rename, renameParams);
            Button duplicate = host.action("Duplicate", false,
                    view -> showProfileNameDialog(profile, true));
            LinearLayout.LayoutParams duplicateParams = new LinearLayout.LayoutParams(
                    0, host.dp(44), 1.0f);
            duplicateParams.leftMargin = host.dp(6);
            firstActions.addView(duplicate, duplicateParams);
            LinearLayout.LayoutParams firstActionsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            firstActionsParams.topMargin = host.dp(10);
            card.addView(firstActions, firstActionsParams);

            LinearLayout secondActions = new LinearLayout(host);
            secondActions.setOrientation(LinearLayout.HORIZONTAL);
            Button update = host.action("Overwrite with current settings", false, view -> {
                new AlertDialog.Builder(host)
                        .setTitle("Overwrite " + profile.getName() + "?")
                        .setMessage("Replace this saved snapshot with the current settings.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Overwrite", (dialog, which) -> {
                            SoulKeysProfile updated = SoulKeysProfileStore.capture(
                                    host.prefs, profile.getId(), profile.getName());
                            SoulKeysProfileStore.captureModeLineProfile(host.prefs, profile.getId());
                            SoulKeysProfileStore.save(host.prefs, updated);
                            SoulKeysProfileStore.apply(host.prefs, updated);
                            host.renderPage(SoulKeysSettingsActivity.PAGE_PROFILES);
                        }).show();
            });
            secondActions.addView(update, new LinearLayout.LayoutParams(
                    0, host.dp(44), 1.0f));
            Button delete = host.action("Delete", false, view -> confirmDeleteProfile(profile));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    0, host.dp(44), 0.55f);
            deleteParams.leftMargin = host.dp(6);
            secondActions.addView(delete, deleteParams);
            LinearLayout.LayoutParams secondActionsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            secondActionsParams.topMargin = host.dp(6);
            card.addView(secondActions, secondActionsParams);
        }
    }
}
