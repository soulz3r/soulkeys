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

/** System settings page construction and interactions. */
final class SoulKeysSettingsSystemPages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsSystemPages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    String installedVersion() {
        try {
            android.content.pm.PackageInfo info =
                    host.getPackageManager().getPackageInfo(host.getPackageName(), 0);
            return info.versionName == null || info.versionName.trim().isEmpty()
                    ? "unknown" : info.versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException error) {
            Log.w(SoulKeysSettingsActivity.TAG, "Could not read the installed package version", error);
            return "unknown";
        }
    }

    void buildAccessibility(LinearLayout root) {
        host.addPageHeader(root, "Accessibility",
                "Tune readability and motion sensitivity independently.");
        host.addPageCard(root, "Aa", "Key legibility & contrast",
                "Adjust key-label size and open high-contrast palette choices.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY,
                host.prefs.getInt("soulkeys_key_label_scale", 100) + "%");
        host.addPageCard(root, "◌", "Motion sensitivity",
                "Reduce decorative movement while preserving essential key-state feedback.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_MOTION,
                host.prefs.getBoolean("soulkeys_reduce_motion", false) ? "REDUCED" : "NORMAL");
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_ACCESSIBILITY);
    }

    void buildAccessibilityDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY.equals(page)) {
            host.addPageHeader(root, "Key legibility & contrast",
                    "Adjust primary key-label size and choose a palette with stronger separation.");
            LinearLayout labels = host.section(root, "KEY LEGIBILITY",
                    "The scale applies to primary key legends, not the enlarged character preview.");
            host.addSlider(labels, "Key label scale", "soulkeys_key_label_scale",
                    80, 120, 100, "%");
            LinearLayout contrast = host.section(root, "CONTRAST",
                    "For stronger separation, choose Phosphor High Contrast or another high-contrast palette.");
            contrast.addView(host.action("Open appearance palettes", false,
                    view -> host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
        } else {
            host.addPageHeader(root, "Motion sensitivity",
                    "Reduce decorative movement without removing essential key-state feedback.");
            LinearLayout motion = host.section(root, "MOTION SENSITIVITY",
                    "This preference applies to the keyboard's motion systems globally.");
            host.addToggle(motion, "Reduce motion",
                    "Use near-instant transitions across keyboard animation systems.",
                    "soulkeys_reduce_motion", false);
        }
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_ACCESSIBILITY);
    }

    void buildSystem(LinearLayout root) {
        host.addPageHeader(root, "System",
                "Manage backups, diagnostics, privacy information and application details.");
        host.addPageCard(root, "⇧", "Backup & restore",
                "Export and restore preferences and locally saved data.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP, "JSON");
        host.addPageCard(root, "ⓘ", "Diagnostics",
                "Inspect device, app and keyboard status. Copy a local report.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS, "LOCAL");
        host.addPageCard(root, "◈", "Privacy & data",
                "Understand local storage and what is included in backups.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY, "ON DEVICE");
        host.addPageCard(root, "ℹ", "About SoulKeys",
                "Version, licenses, repository and architecture notes.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT, installedVersion());
        host.addPageCard(root, "⚙", "Accessibility",
                "Key legibility, contrast and reduced-motion controls.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY, "2 PANELS");
        host.addPageCard(root, "↺", "Reset",
                "Reset active settings without deleting saved local libraries.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_RESET, "ADVANCED");
    }

    void buildSystemDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP.equals(page)) {
            host.addPageHeader(root, "Backup & restore",
                    "Export your preferences and saved local data to a JSON file.");
            LinearLayout backup = host.section(root, "BACKUP & RESTORE",
                    "Backups are unencrypted JSON files. Keep them somewhere private.");
            backup.addView(host.text(
                    "Privacy warning: backups may contain saved text snippets, macros, clipboard entries, custom key bindings and profiles. Store the file securely and share it only when you intend to disclose that data.",
                    12, host.mutedColor()));
            backup.addView(host.action("Export settings backup", true,
                    view -> host.launchSettingsExport()),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
            Button importButton = host.action("Import settings backup", false,
                    view -> host.launchSettingsImport());
            LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
            importParams.topMargin = host.dp(8);
            backup.addView(importButton, importParams);
        } else if (SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS.equals(page)) {
            host.addPageHeader(root, "Diagnostics",
                    "Useful local information for bug reports. No diagnostic data is uploaded.");
            LinearLayout diagnostics = host.section(root, "DEVICE & APPLICATION",
                    "Refresh the keyboard status before copying the report.");
            host.refreshKeyboardStatus();
            String model = Build.MANUFACTURER + " " + Build.MODEL;
            diagnostics.addView(host.text("Version  ·  " + installedVersion(), 13, host.textColor()));
            diagnostics.addView(host.text("Android  ·  " + Build.VERSION.RELEASE
                    + "  /  API " + Build.VERSION.SDK_INT, 13, host.mutedColor()));
            diagnostics.addView(host.text("Device  ·  " + model, 13, host.mutedColor()));
            diagnostics.addView(host.text("Package  ·  " + host.getPackageName(), 12, host.mutedColor()));
            diagnostics.addView(host.text("Keyboard  ·  "
                    + (host.keyboardSelected ? "Selected" : (host.keyboardEnabled ? "Enabled" : "Not enabled")),
                    13, host.accentColor()));
            diagnostics.addView(host.text("Profiles  ·  " + SoulKeysProfileStore.list(host.prefs).size(),
                    13, host.mutedColor()));
            Button copyDiagnostics = host.action("Copy diagnostics", false, view -> {
                String report = "SoulKeys " + installedVersion() + "\n"
                        + "Android: " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT + "\n"
                        + "Device: " + model + "\n"
                        + "Package: " + host.getPackageName() + "\n"
                        + "Keyboard: " + (host.keyboardSelected ? "Selected"
                                : (host.keyboardEnabled ? "Enabled" : "Not enabled")) + "\n"
                        + "Layout: " + SoulKeysPreferences.getKeyboardLayout(host.prefs).storageValue() + "\n"
                        + "Editor: " + SoulKeysPreferences.getEditorEngine(host.prefs).storageValue() + "\n"
                        + "Theme: " + host.currentTheme() + "\n"
                        + "Profiles: " + SoulKeysProfileStore.list(host.prefs).size();
                host.copyText("SoulKeys diagnostics", report);
            });
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            buttonParams.topMargin = host.dp(8);
            diagnostics.addView(copyDiagnostics, buttonParams);
        } else if (SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY.equals(page)) {
            host.addPageHeader(root, "Privacy & data",
                    "SoulKeys is designed to keep keyboard activity on the device.");
            LinearLayout privacy = host.section(root, "LOCAL-FIRST BEHAVIOUR",
                    "SoulKeys does not require an account or send typing data to a server. Clipboard entries are saved only when you explicitly tap Save.");
            privacy.addView(host.text("Saved snippets, macros, clipboard entries, profiles and custom bindings remain in local application storage.",
                    12, host.mutedColor()));
            LinearLayout backup = host.section(root, "BACKUP CONTENT",
                    "Exported backups are unencrypted JSON and may contain saved text. Treat them like private documents.");
            backup.addView(host.action("Review backup options", false,
                    view -> host.renderPage(SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
        } else if (SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT.equals(page)) {
            host.addPageHeader(root, "About SoulKeys",
                    "Application details, open-source licenses and project links.");
            LinearLayout about = host.section(root, "ABOUT SOULKEYS",
                    "A local-first Android keyboard for everyday typing, terminal work and deliberate input.");
            about.addView(host.text("Version  ·  " + installedVersion(), 13, host.textColor()));
            about.addView(host.text("Application  ·  " + host.getPackageName(), 12, host.mutedColor()));
            about.addView(host.text("App source  ·  MIT", 12, host.mutedColor()));
            about.addView(host.text("Hacker's Keyboard engine  ·  Apache-2.0", 12, host.mutedColor()));
            about.addView(host.text("Monkeytype WAV recordings  ·  GPL-3.0", 12, host.mutedColor()));
            about.addView(host.action("Project repository  ↗", false,
                    view -> host.openExternal("https://github.com/soulz3r/soulkeys")),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            Button roadmap = host.action("Roadmap and architecture  ↗", false,
                    view -> host.openExternal("https://github.com/soulz3r/soulkeys/blob/0.0.8/ROADMAP.md"));
            LinearLayout.LayoutParams roadmapParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            roadmapParams.topMargin = host.dp(7);
            about.addView(roadmap, roadmapParams);
        } else {
            host.addPageHeader(root, "Reset SoulKeys",
                    "Reset active settings without deleting saved profiles, snippets or manually saved clipboard entries.");
            LinearLayout reset = host.section(root, "RESET",
                    "This affects preferences, not saved text libraries or profile records.");
            reset.addView(host.action("Reset all SoulKeys settings", false,
                    view -> resetAllSoulKeysSettings()),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
        }
    }

    void buildSearch(LinearLayout root) {
        host.addPageHeader(root, "Search settings", "Find a setting by name or behavior.");
        EditText query = new EditText(host);
        query.setSingleLine(true);
        query.setHint("Search keyboard, motion, theme, sound…");
        query.setTextColor(host.textColor());
        query.setHintTextColor(host.mutedColor());
        query.setPadding(host.dp(14), host.dp(10), host.dp(14), host.dp(10));
        query.setBackground(host.surface(host.panelColor(), 14));
        root.addView(query, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(52)));

        LinearLayout results = host.column();
        LinearLayout.LayoutParams resultsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resultsParams.topMargin = host.dp(12);
        root.addView(results, resultsParams);
        String[][] entries = {
            {"K", "Keyboard", "Layout, editing engine, mode line, key bindings, input test and physical behaviour.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD, "layout qwerty terminal editor height repeat keybinding"},
            {"K", "Keyboard layout", "Choose Terminal or Standard QWERTY.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT, "layout qwerty terminal standard keys"},
            {"K", "Editing engine", "Choose Standard, Readline, Emacs or Vim.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE, "editing engine readline emacs vim modal"},
            {"K", "Mode line", "Choose the seventh row or compact Spacebar layout.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE, "mode line seventh row spacebar compact"},
            {"K", "Key bindings", "Review and customize Emacs shortcuts.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_BINDINGS, "key bindings shortcuts emacs custom"},
            {"K", "Keyboard size", "Set portrait and landscape keyboard heights.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE, "height portrait landscape size"},
            {"K", "Key repeat", "Tune repeat delay and repeat interval.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT, "repeat delay interval hold"},
            {"K", "Input test", "Try the active layout and editor profile.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST, "test input type editor"},
            {"K", "Learning guides", "Read the Readline, Emacs and Vim guides.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD_GUIDES, "guide tutorial commands vim readline emacs"},
            {"A", "Appearance", "Open the visual workspace for the keyboard.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE, "theme color keycap typography"},
            {"A", "Colors & palettes", "Open palette and preset controls.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS, "colors palette theme preset custom"},
            {"A", "Palette library", "Browse and apply built-in palettes.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES, "palette phosphor catppuccin dracula tokyo"},
            {"A", "Presets & custom palette", "Apply visual presets or edit your own palette.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS, "preset minimal soft terminal custom color"},
            {"A", "Keycap styling", "Choose geometry or fill and contrast.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS, "keycap geometry fill contrast"},
            {"A", "Keycap geometry", "Set key radius, spacing, outline and shadow.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY, "radius spacing gap border shadow shape"},
            {"A", "Keycap fill & contrast", "Set key surface fill and function-key emphasis.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL, "fill accent custom tint contrast"},
            {"A", "Key typography", "Adjust primary key label type, size and placement.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS, "font typography labels weight size alignment opacity"},
            {"A", "Shift & alternate hints", "Style secondary key legends separately.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS, "shift alternate hints secondary font"},
            {"M", "Motion lab", "Open all keyboard animation settings.",
                SoulKeysSettingsActivity.PAGE_MOTION, "animation motion shift keypress popup global speed timing fn"},
            {"M", "Global motion", "Set overall animation speed and reduced motion.",
                SoulKeysSettingsActivity.PAGE_MOTION_GLOBAL, "animation speed reduce motion sensitivity"},
            {"M", "Shift transition", "Tune the Shift key transition.",
                SoulKeysSettingsActivity.PAGE_MOTION_SHIFT, "shift transition case morph"},
            {"M", "Fn transition", "Tune the Fn layer transition.",
                SoulKeysSettingsActivity.PAGE_MOTION_FN, "fn layer transition"},
            {"M", "Keypress response", "Tune key-down and key-up animation.",
                SoulKeysSettingsActivity.PAGE_MOTION_PRESS, "keypress press release spring"},
            {"M", "Character preview motion", "Tune preview entry, exit, scale and movement.",
                SoulKeysSettingsActivity.PAGE_MOTION_POPUP, "character preview popup bounce animation"},
            {"S", "Sound library", "Open sound output, event and pack controls.",
                SoulKeysSettingsActivity.PAGE_SOUND, "sound audio volume pack click typewriter mechanical"},
            {"S", "Sound output", "Master sound switch and output level.",
                SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT, "mute volume output"},
            {"S", "Key sound events", "Choose which key types play a sound.",
                SoulKeysSettingsActivity.PAGE_SOUND_EVENTS, "sound characters space delete enter modifiers function"},
            {"S", "Sound packs", "Preview and select local sound packs.",
                SoulKeysSettingsActivity.PAGE_SOUND_PACKS, "sound pack akko mechanical synthesized classic"},
            {"T", "Touch response", "Open haptic and character-preview settings.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK, "haptic vibration character preview"},
            {"T", "Haptic feedback", "Set vibration strength and duration.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS, "haptic vibration strength duration"},
            {"T", "Character preview", "Enable the enlarged character and set its size.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW, "character preview size visibility"},
            {"T", "Preview appearance", "Style preview typography, colors, shape and shadow.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE, "preview font color background shape border opacity shadow"},
            {"T", "Preview position & size", "Set preview position, size and offsets.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION, "preview position width height offset"},
            {"T", "Preview behaviour", "Set special-key previews and hide timing.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_BEHAVIOR, "preview special keys hold maximum duration hide delay"},
            {"P", "Profiles", "Save, apply, overwrite or delete local configurations.",
                SoulKeysSettingsActivity.PAGE_PROFILES, "profile save switch configuration"},
            {"W", "Productivity", "Open snippets, text macros and saved clipboard text.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY, "snippet macro clipboard template"},
            {"W", "Snippets", "Create, edit and copy short reusable text.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS, "snippet reusable text"},
            {"W", "Text macros", "Store and copy longer text templates.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS, "macro template command fragment"},
            {"W", "Clipboard shelf", "Save clipboard content explicitly and manage entries.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_CLIPBOARD, "clipboard copy saved local"},
            {"D", "System", "Open backup, diagnostics, privacy, about and reset.",
                SoulKeysSettingsActivity.PAGE_SYSTEM, "diagnostics privacy export import backup restore reset"},
            {"D", "Backup & restore", "Export or import preferences and local data.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP, "backup export restore import json"},
            {"D", "Diagnostics", "Inspect and copy local device and keyboard status.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS, "diagnostics device version android keyboard report"},
            {"D", "Privacy & data", "Understand local storage and backup contents.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY, "privacy data local storage"},
            {"D", "About SoulKeys", "Version, license and project information.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT, "about version license repository"},
            {"D", "Reset", "Reset settings without deleting saved libraries.",
                SoulKeysSettingsActivity.PAGE_SYSTEM_RESET, "reset defaults"},
            {"A11Y", "Accessibility", "Open readability and motion-sensitivity controls.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY, "accessibility reduced motion legibility"},
            {"A11Y", "Key legibility & contrast", "Adjust key-label size and high-contrast palette.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY, "accessibility legibility contrast labels"},
            {"A11Y", "Motion sensitivity", "Reduce decorative animation.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_MOTION, "accessibility motion reduce animation"},
            {"R", "Readline guide", "Readline bindings, whitespace word deletion and line editing.",
                SoulKeysSettingsActivity.PAGE_READLINE, "readline ctrl meta keybindings unix-word-rubout word deletion line editing"},
            {"E", "Emacs guide", "Built-in Emacs binding reference, explanations and practice editor.",
                SoulKeysSettingsActivity.PAGE_EMACS, "emacs ctrl meta keybindings commands regions kill ring search tutorial guide"},
            {"V", "Vim guide", "Supported Vim modes, motions, operators and practice lessons.",
                SoulKeysSettingsActivity.PAGE_VIM, "vim modal normal insert visual operator motion text objects tutorial guide"}
        };
        Runnable[] update = new Runnable[] {() -> { }};        Runnable[] update = new Runnable[] {() -> { }};
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                results.removeAllViews();
                String term = s.toString().trim().toLowerCase(java.util.Locale.ROOT);
                int found = 0;
                for (String[] entry : entries) {
                    String searchable = (entry[1] + " " + entry[2] + " " + entry[4])
                            .toLowerCase(java.util.Locale.ROOT);
                    if (term.isEmpty() || searchable.contains(term)) {
                        host.addPageCard(results, entry[0], entry[1], entry[2],
                                entry[3], "OPEN  /  SETTINGS");
                        found++;
                    }
                }
                if (found == 0) results.addView(host.text("No matching settings found.",
                        13, host.mutedColor()));
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        query.setText("");
    }

    void resetAllSoulKeysSettings() {
        new AlertDialog.Builder(host)
                .setTitle("Reset SoulKeys settings?")
                .setMessage("All appearance, keyboard, motion and feedback preferences will return to defaults. Saved profiles, snippets, macros and the clipboard shelf will be kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", (dialog, which) -> {
                    String[] keys = {
                        SoulKeysPreferences.KEYBOARD_LAYOUT,
                        SoulKeysPreferences.EDITOR_ENGINE,
                        SoulKeysPreferences.LEGACY_EDITOR_MODE,
                        "settings_height_portrait", "settings_height_landscape",
                        "soulkeys_theme", "soulkeys_key_radius", "soulkeys_key_gap",
                        "soulkeys_key_font", "soulkeys_key_label_scale",
                        "soulkeys_key_border_width", "soulkeys_function_key_tint",
                        "soulkeys_shift_animation", "soulkeys_fn_animation",
                        "soulkeys_press_animation", "soulkeys_press_scale",
                        "soulkeys_press_intensity",
                        "soulkeys_popup_animation", "soulkeys_motion_speed", "soulkeys_reduce_motion",
                        "soulkeys_shift_speed", "soulkeys_fn_speed",
                        "soulkeys_press_speed", "soulkeys_popup_speed",
                        "soulkeys_sound_pack", "soulkeys_sound_volume", "sound_on",
                        "soulkeys_active_profile", "soulkeys_pinned_pages", "vibrate_on", "soulkeys_haptic_strength", "soulkeys_haptic_duration",
                        "soulkeys_preview_enabled", "soulkeys_preview_size",
                        "soulkeys_preview_duration"
                    };
                    SharedPreferences.Editor editor = host.prefs.edit();
                    for (String key : keys) editor.remove(key);
                    SoulKeysPreviewSettings.reset(editor);
                    SoulKeysKeyboardSettings.reset(editor);
                    editor.apply();
                    SoulKeysPreferences.migrate(host.prefs);
                    SoulKeysPreviewSettings.sanitizePreferences(host.prefs);
                    SoulKeysKeyboardSettings.sanitizePreferences(host.prefs);
                    host.renderPage(SoulKeysSettingsActivity.PAGE_SYSTEM);
                }).show();
    }
}
