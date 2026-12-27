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
                "Improve readability and reduce visual strain.");
        LinearLayout labels = host.section(root, "KEY LEGIBILITY",
                "Adjust key labels independently from the enlarged character preview.");
        host.addSlider(labels, "Key label scale", "soulkeys_key_label_scale",
                80, 120, 100, "%");
        LinearLayout contrast = host.section(root, "CONTRAST",
                "For stronger separation, choose Phosphor High Contrast or another high-contrast palette in Appearance.");
        contrast.addView(host.action("Open appearance palettes", false,
                view -> host.renderPage(SoulKeysSettingsActivity.PAGE_APPEARANCE)),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
        LinearLayout motion = host.section(root, "MOTION SENSITIVITY",
                "Reduce decorative movement while preserving essential key-state feedback.");
        host.addToggle(motion, "Reduce motion",
                "Use near-instant transitions across keyboard animation systems.",
                "soulkeys_reduce_motion", false);
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_ACCESSIBILITY);
    }

    void buildSystem(LinearLayout root) {
        host.addPageHeader(root, "System",
                "Backup, restore, inspect and reset SoulKeys configuration.");
        LinearLayout backup = host.section(root, "BACKUP & RESTORE",
                "Export your SoulKeys preferences and saved local data to a JSON file.");
        backup.addView(host.text(
                "Privacy warning: backups are unencrypted JSON and may contain your saved text snippets, macros, clipboard entries, custom key bindings and profiles. Store the file securely and share it only when you intend to disclose that data.",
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

        LinearLayout diagnostics = host.section(root, "DIAGNOSTICS",
                "Useful local information for bug reports. No diagnostic data is uploaded.");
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
        LinearLayout.LayoutParams diagnosticsButtonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
        diagnosticsButtonParams.topMargin = host.dp(8);
        diagnostics.addView(copyDiagnostics, diagnosticsButtonParams);

        LinearLayout privacy = host.section(root, "PRIVACY",
                "SoulKeys does not require an account or send typing data to a server. Clipboard entries are saved only when you explicitly tap Save.");
        privacy.addView(host.text("Read the project privacy and licensing notes in the repository.",
                12, host.mutedColor()));

        LinearLayout accessibility = host.section(root, "ACCESSIBILITY",
                "Key legibility, contrast and reduced-motion preferences.");
        accessibility.addView(host.action("Open accessibility settings", false,
                view -> host.renderPage(SoulKeysSettingsActivity.PAGE_ACCESSIBILITY)),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));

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

        LinearLayout reset = host.section(root, "RESET",
                "Reset active settings without deleting saved profiles, snippets or manually saved clipboard entries.");
        reset.addView(host.action("Reset all SoulKeys settings", false,
                view -> resetAllSoulKeysSettings()),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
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
        host.settingsUiComponents.enableSmoothLayoutChanges(results);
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
