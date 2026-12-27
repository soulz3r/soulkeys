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
            {"K", "Keyboard", "Layout, editing engine, repeat and portrait or landscape height.",
                SoulKeysSettingsActivity.PAGE_KEYBOARD, "layout qwerty terminal editor height repeat"},
            {"A", "Appearance", "Palettes, key radius, spacing, borders and label scale.",
                SoulKeysSettingsActivity.PAGE_APPEARANCE, "theme color palette radius gap border font label"},
            {"M", "Motion lab", "Shift, keypress, popup and global motion speed.",
                SoulKeysSettingsActivity.PAGE_MOTION, "animation motion shift keypress popup global speed timing"},
            {"S", "Sound library", "Sound packs, sample previews, output level and mute.",
                SoulKeysSettingsActivity.PAGE_SOUND, "sound audio volume pack click typewriter mechanical"},
            {"T", "Touch response", "Haptics, vibration and full character-preview tuning.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK, "haptic vibration character preview size font color position background radius padding opacity special keys duration"},
            {"P", "Profiles", "Save, apply, overwrite or delete local configurations.",
                SoulKeysSettingsActivity.PAGE_PROFILES, "profile save switch configuration"},
            {"W", "Productivity", "Snippets, text macros and manually saved clipboard entries.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY, "snippet macro clipboard template"},
            {"D", "System", "Diagnostics, privacy, backup, restore and reset.",
                SoulKeysSettingsActivity.PAGE_SYSTEM, "diagnostics privacy export import backup restore reset"},
            {"A11Y", "Accessibility", "Reduced motion and key-label legibility.",
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY, "accessibility reduced motion legibility"},
            {"R", "Readline guide", "Readline bindings, whitespace word deletion and line editing.",
                SoulKeysSettingsActivity.PAGE_READLINE, "readline ctrl meta keybindings unix-word-rubout word deletion line editing"},
            {"E", "Emacs guide", "Built-in Emacs binding reference, explanations and practice editor.",
                SoulKeysSettingsActivity.PAGE_EMACS, "emacs ctrl meta keybindings commands regions kill ring search tutorial guide"},
            {"V", "Vim guide", "Planned Vim modes, motions, operators and practice lessons.",
                SoulKeysSettingsActivity.PAGE_VIM, "vim modal normal insert visual operator motion text objects tutorial guide"}
        };
        Runnable[] update = new Runnable[] {() -> { }};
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
