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

/** Home settings page construction and interactions. */
final class SoulKeysSettingsHomePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsHomePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void addKeyboardStatus(LinearLayout root) {
        String defaultIme = null;
        String enabledImes = null;
        try {
            defaultIme = android.provider.Settings.Secure.getString(
                    host.getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
            enabledImes = android.provider.Settings.Secure.getString(
                    host.getContentResolver(), android.provider.Settings.Secure.ENABLED_INPUT_METHODS);
        } catch (SecurityException error) {
            Log.w(SoulKeysSettingsActivity.TAG, "Could not read enabled input-method state", error);
        }
        boolean selected = defaultIme != null && defaultIme.contains(host.getPackageName());
        boolean enabled = enabledImes != null && enabledImes.contains(host.getPackageName());
        String status = selected ? "Selected as your current keyboard"
                : (enabled ? "Enabled, but not selected" : "Not enabled yet");

        LinearLayout card = host.section(root, "Keyboard status", status);
        Button manage = host.action("Manage keyboards", true, view -> {
            try {
                host.startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (android.content.ActivityNotFoundException ignored) {
                host.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48));
        params.topMargin = host.dp(12);
        card.addView(manage, params);
    }

    void addDeckTile(LinearLayout row, String index, String title,
            String detail, String summary, String destination) {
        LinearLayout tile = host.column();
        tile.setPadding(host.dp(14), host.dp(13), host.dp(14), host.dp(13));
        tile.setBackground(host.surface(host.panelColor(), 18));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(title + ". " + detail + ". " + summary);

        TextView code = host.text(index + "  /  MODULE", 9, host.accentColor());
        code.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        tile.addView(code);

        TextView name = host.text(title, 17, host.textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = host.dp(8);
        tile.addView(name, nameParams);

        TextView description = host.text(detail, 11, host.mutedColor());
        description.setMaxLines(2);
        description.setLineSpacing(host.dp(1), 1.0f);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = host.dp(3);
        tile.addView(description, detailParams);

        TextView state = host.text(summary, 10, host.accentColor());
        state.setSingleLine(true);
        state.setEllipsize(android.text.TextUtils.TruncateAt.END);
        state.setTag("summary:" + destination);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stateParams.topMargin = host.dp(8);
        tile.addView(state, stateParams);

        tile.setOnClickListener(view -> host.openPage(destination));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                0, host.dp(128), 1.0f);
        tileParams.rightMargin = host.dp(4);
        tileParams.leftMargin = host.dp(4);
        row.addView(tile, tileParams);
    }

    void refreshKeyboardStatus() {
        String defaultIme = null;
        String enabledImes = null;
        try {
            defaultIme = android.provider.Settings.Secure.getString(
                    host.getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
            enabledImes = android.provider.Settings.Secure.getString(
                    host.getContentResolver(), android.provider.Settings.Secure.ENABLED_INPUT_METHODS);
        } catch (SecurityException error) {
            Log.w(SoulKeysSettingsActivity.TAG, "Could not refresh enabled input-method state", error);
        }
        host.keyboardSelected = defaultIme != null && defaultIme.contains(host.getPackageName());
        host.keyboardEnabled = enabledImes != null && enabledImes.contains(host.getPackageName());
    }

    String keyboardStatusTitle() {
        return host.keyboardSelected ? "ACTIVE  /  CURRENT INPUT"
                : (host.keyboardEnabled ? "READY  /  NOT SELECTED" : "SETUP REQUIRED");
    }

    String keyboardStatusDetail() {
        return host.keyboardSelected ? "SoulKeys is handling your text input."
                : (host.keyboardEnabled ? "Choose SoulKeys from Android's keyboard switcher."
                        : "Enable SoulKeys before using it to type.");
    }

    void addDeckStatus(LinearLayout root) {
        refreshKeyboardStatus();

        LinearLayout card = new LinearLayout(host);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(host.dp(14), host.dp(12), host.dp(12), host.dp(12));
        card.setBackground(host.surface(host.panelColor(), 17));

        TextView indicator = host.text(host.keyboardSelected ? "●" : "○", 19,
                host.keyboardSelected ? host.accentColor() : host.mutedColor());
        indicator.setTag("deck:indicator");
        card.addView(indicator, new LinearLayout.LayoutParams(host.dp(30),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout labels = host.column();
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        labelParams.leftMargin = host.dp(7);
        labelParams.rightMargin = host.dp(8);
        card.addView(labels, labelParams);

        TextView state = host.text(keyboardStatusTitle(), 10,
                host.keyboardSelected ? host.accentColor() : host.textColor());
        state.setTag("deck:status");
        state.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        labels.addView(state);
        TextView explanation = host.text(keyboardStatusDetail(), 11, host.mutedColor());
        explanation.setTag("deck:detail");
        LinearLayout.LayoutParams explanationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        explanationParams.topMargin = host.dp(3);
        labels.addView(explanation, explanationParams);

        Button manage = host.action("Manage", false, view -> {
            try {
                host.startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (android.content.ActivityNotFoundException ignored) {
                host.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            }
        });
        card.addView(manage, new LinearLayout.LayoutParams(host.dp(92), host.dp(44)));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = host.dp(12);
        root.addView(card, cardParams);
    }

    void addQuickToggle(LinearLayout parent, String title,
            String preference, boolean fallback) {
        boolean enabled = host.prefs.getBoolean(preference, fallback);
        Button toggle = host.action(title + "  ·  " + (enabled ? "ON" : "OFF"),
                enabled, view -> {
                    Button control = (Button) view;
                    boolean next = !host.prefs.getBoolean(preference, fallback);
                    host.prefs.edit().putBoolean(preference, next).apply();
                    control.setText(title + "  ·  " + (next ? "ON" : "OFF"));
                    control.setContentDescription(title + (next ? ", on" : ", off"));
                    host.styleSettingsButton(control, next, 13);
                    host.updateHomeSummaries();
                });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, host.dp(44), 1.0f);
        params.leftMargin = host.dp(3);
        params.rightMargin = host.dp(3);
        parent.addView(toggle, params);
    }

    void buildHome(LinearLayout root) {
        LinearLayout hero = host.column();
        hero.setPadding(host.dp(18), host.dp(17), host.dp(18), host.dp(15));
        GradientDrawable heroSurface = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {host.panelColor(), host.pageBackground(), host.panelColor()});
        heroSurface.setCornerRadius(host.dp(23));
        hero.setBackground(heroSurface);

        LinearLayout identity = new LinearLayout(host);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = host.text("SOULKEYS  /  HOME", 10, host.accentColor());
        brand.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        identity.addView(brand, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView version = host.text(host.installedVersion(), 10, host.mutedColor());
        version.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        identity.addView(version);
        hero.addView(identity);

        TextView headline = host.text("Input, with\nintention.", 31, host.textColor());
        headline.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headline.setLineSpacing(host.dp(1), 1.0f);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headlineParams.topMargin = host.dp(14);
        hero.addView(headline, headlineParams);

        TextView subtitle = host.text("A keyboard is an instrument. This is where you tune it.",
                12, host.mutedColor());
        subtitle.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = host.dp(5);
        hero.addView(subtitle, subtitleParams);

        host.homeSignalView = new SoulKeysControlDeckView(host);
        LinearLayout.LayoutParams signalParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(154));
        signalParams.topMargin = host.dp(15);
        hero.addView(host.homeSignalView, signalParams);

        TextView palette = host.text("PALETTE  /  " + currentThemeLabel().toUpperCase()
                + "        ENGINE  /  " + host.currentEditorLabel(), 9, host.accentColor());
        palette.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams paletteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paletteParams.topMargin = host.dp(11);
        hero.addView(palette, paletteParams);

        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        root.addView(hero, heroParams);

        addDeckStatus(root);

        Button search = host.action("⌕   Search settings", false,
                view -> host.renderPage(SoulKeysSettingsActivity.PAGE_SEARCH));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
        searchParams.topMargin = host.dp(16);
        root.addView(search, searchParams);

        TextView modules = host.text("THE INSTRUMENT  /  TEN MODULES", 10, host.mutedColor());
        modules.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams modulesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(28));
        modulesParams.topMargin = host.dp(17);
        root.addView(modules, modulesParams);

        LinearLayout firstRow = new LinearLayout(host);
        firstRow.setOrientation(LinearLayout.HORIZONTAL);
        addDeckTile(firstRow, "01", "Keyboard", "Layout, editing engine and screen height.",
                host.currentEditorLabel(), SoulKeysSettingsActivity.PAGE_KEYBOARD);
        addDeckTile(firstRow, "02", "Appearance", "Palette, shape, borders and label size.",
                currentThemeLabel(), SoulKeysSettingsActivity.PAGE_APPEARANCE);
        root.addView(firstRow);

        LinearLayout secondRow = new LinearLayout(host);
        secondRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams secondRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        secondRowParams.topMargin = host.dp(8);
        addDeckTile(secondRow, "03", "Motion lab", "Four independent animation systems.",
                motionSummary(), SoulKeysSettingsActivity.PAGE_MOTION);
        addDeckTile(secondRow, "04", "Sound library", "Packs, samples and output level.",
                soundSummary(), SoulKeysSettingsActivity.PAGE_SOUND);
        root.addView(secondRow, secondRowParams);

        LinearLayout thirdRow = new LinearLayout(host);
        thirdRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams thirdRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        thirdRowParams.topMargin = host.dp(8);
        addDeckTile(thirdRow, "05", "Touch response", "Haptics and character-preview tuning.",
                feedbackSummary(), SoulKeysSettingsActivity.PAGE_FEEDBACK);
        addDeckTile(thirdRow, "06", "Profiles", "Save and switch named configurations.",
                SoulKeysProfileStore.list(host.prefs).size() + " saved", SoulKeysSettingsActivity.PAGE_PROFILES);
        root.addView(thirdRow, thirdRowParams);

        LinearLayout fourthRow = new LinearLayout(host);
        fourthRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fourthRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fourthRowParams.topMargin = host.dp(8);
        addDeckTile(fourthRow, "07", "Productivity", "Snippets, text macros and clipboard shelf.",
                "LOCAL  /  PRIVATE", SoulKeysSettingsActivity.PAGE_PRODUCTIVITY);
        addDeckTile(fourthRow, "08", "System", "Accessibility, backup and diagnostics.",
                "DEVICE  /  CONFIG", SoulKeysSettingsActivity.PAGE_SYSTEM);
        root.addView(fourthRow, fourthRowParams);

        LinearLayout fifthRow = new LinearLayout(host);
        fifthRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fifthRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fifthRowParams.topMargin = host.dp(8);
        addDeckTile(fifthRow, "09", "Readline guide",
                "Learn supported Readline bindings and practise line editing.",
                "COMMAND REFERENCE", SoulKeysSettingsActivity.PAGE_READLINE);
        addDeckTile(fifthRow, "10", "Input test",
                "Try ordinary typing and supported editing controls.",
                "LOCAL  /  TEST", SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST);
        root.addView(fifthRow, fifthRowParams);

        LinearLayout pinned = host.section(root, "PINNED SETTINGS",
                "Pin any settings page with the star button in its header for quick access here.");
        List<String> savedPins = host.pinnedPages();
        if (savedPins.isEmpty()) {
            pinned.addView(host.text("No pinned settings yet.", 12, host.mutedColor()));
        } else {
            for (String page : savedPins) {
                host.addPageCard(pinned, "★", host.pageDisplayName(page),
                        "Pinned shortcut to this settings page.", page, "PINNED  /  QUICK ACCESS");
            }
        }

        LinearLayout quick = host.section(root, "QUICK CONTROLS",
                "One-tap switches for the settings you change most often.");
        LinearLayout quickFirstRow = new LinearLayout(host);
        quickFirstRow.setOrientation(LinearLayout.HORIZONTAL);
        addQuickToggle(quickFirstRow, "Key sounds", "sound_on", false);
        addQuickToggle(quickFirstRow, "Haptics", "vibrate_on", false);
        quick.addView(quickFirstRow);
        LinearLayout quickSecondRow = new LinearLayout(host);
        quickSecondRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams quickSecondParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        quickSecondParams.topMargin = host.dp(7);
        addQuickToggle(quickSecondRow, "Character preview",
                "soulkeys_preview_enabled", true);
        addQuickToggle(quickSecondRow, "Reduce motion",
                "soulkeys_reduce_motion", false);
        quick.addView(quickSecondRow, quickSecondParams);

        LinearLayout footer = host.column();
        footer.setPadding(host.dp(16), host.dp(15), host.dp(16), host.dp(15));
        footer.setBackground(host.surface(host.panelColor(), 18));
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerParams.topMargin = host.dp(18);
        root.addView(footer, footerParams);

        TextView footerTitle = host.text("FIELD NOTES  /  FEEDBACK", 10, host.accentColor());
        footerTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        footer.addView(footerTitle);
        TextView footerDescription = host.text(
                "Found a fault or have a sharp idea? Send it straight to the project.",
                12, host.mutedColor());
        LinearLayout.LayoutParams footerDescriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerDescriptionParams.topMargin = host.dp(5);
        footer.addView(footerDescription, footerDescriptionParams);

        Button report = host.action("Report a bug  ↗", true, view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues/new?template=bug_report.yml&title=%5BBug%5D%20"));
        LinearLayout.LayoutParams reportParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
        reportParams.topMargin = host.dp(12);
        footer.addView(report, reportParams);

        Button feedback = host.action("Share an idea or feedback  ↗", false, view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues/new?template=feature_request.yml&title=%5BFeedback%5D%20"));
        LinearLayout.LayoutParams feedbackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
        feedbackParams.topMargin = host.dp(7);
        footer.addView(feedback, feedbackParams);

        TextView issueLink = host.text("BROWSE OPEN ISSUES  ↗", 10, host.mutedColor());
        issueLink.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        issueLink.setGravity(Gravity.CENTER);
        issueLink.setPadding(0, host.dp(13), 0, host.dp(2));
        issueLink.setFocusable(true);
        issueLink.setClickable(true);
        issueLink.setOnClickListener(view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues"));
        footer.addView(issueLink);

        TextView signature = host.text("MADE FOR PEOPLE WHO CARE ABOUT INPUT.", 9, host.mutedColor());
        signature.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        signature.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams signatureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(34));
        signatureParams.topMargin = host.dp(12);
        root.addView(signature, signatureParams);
    }

    void openExternal(String address) {
        try {
            host.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
        } catch (android.content.ActivityNotFoundException error) {
            Log.w(SoulKeysSettingsActivity.TAG, "No browser available for " + address, error);
        }
    }

    String currentThemeLabel() {
        return host.currentTheme().startsWith("custom:") ? "Custom palette"
                : host.currentTheme().replace('-', ' ');
    }

    String motionSummary() {
        return host.prefs.getString("soulkeys_press_animation", "spring") + " · "
                + host.prefs.getString("soulkeys_fn_animation", "morph") + " · "
                + host.prefs.getString("soulkeys_shift_animation", "morph") + " · "
                + host.prefs.getString("soulkeys_popup_animation", "bounce");
    }

    String soundSummary() {
        String pack = host.prefs.getString("soulkeys_sound_pack", "akko-lavenders");
        String packLabel = "akko-lavenders".equals(pack) ? "Akko Lavenders" : pack;
        int volume = Math.max(0, Math.min(100, host.prefs.getInt("soulkeys_sound_volume", 65)));
        return (host.prefs.getBoolean("sound_on", false) ? "Enabled" : "Muted")
                + " · " + packLabel + " · " + volume + "%";
    }

    String feedbackSummary() {
        return (host.prefs.getBoolean("vibrate_on", false) ? "Haptics on" : "Haptics off")
                + " · " + (host.prefs.getBoolean("soulkeys_preview_enabled", true)
                        ? "Character preview on" : "Character preview off");
    }

    void updateHomeSummaries() {
        View decor = host.getWindow().getDecorView();
        TextView sound = decor.findViewWithTag("summary:" + SoulKeysSettingsActivity.PAGE_SOUND);
        TextView feedback = decor.findViewWithTag("summary:" + SoulKeysSettingsActivity.PAGE_FEEDBACK);
        if (sound != null) sound.setText(soundSummary());
        if (feedback != null) feedback.setText(feedbackSummary());

        TextView deckStatus = decor.findViewWithTag("deck:status");
        TextView deckDetail = decor.findViewWithTag("deck:detail");
        TextView deckIndicator = decor.findViewWithTag("deck:indicator");
        if (deckStatus != null) {
            deckStatus.setText(keyboardStatusTitle());
            deckStatus.setTextColor(host.keyboardSelected ? host.accentColor() : host.textColor());
        }
        if (deckDetail != null) deckDetail.setText(keyboardStatusDetail());
        if (deckIndicator != null) {
            deckIndicator.setText(host.keyboardSelected ? "●" : "○");
            deckIndicator.setTextColor(host.keyboardSelected ? host.accentColor() : host.mutedColor());
        }
    }
}
