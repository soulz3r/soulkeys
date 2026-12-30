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

/** Shared settings navigation construction and behavior. */
final class SoulKeysSettingsNavigation {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsNavigation(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void openPage(String page) {
        host.renderPage(page);
    }

    boolean isPinnablePage(String page) {
        return SoulKeysSettingsActivity.PAGE_KEYBOARD.equals(page)
                || SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT.equals(page)
                || SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE.equals(page)
                || SoulKeysSettingsActivity.isModeLinePage(page)
                || SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE.equals(page)
                || SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT.equals(page)
                || host.isAppearancePage(page)
                || SoulKeysSettingsActivity.PAGE_MOTION.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_GLOBAL.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)
                || SoulKeysSettingsActivity.PAGE_SOUND.equals(page)
                || SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT.equals(page)
                || SoulKeysSettingsActivity.PAGE_SOUND_EVENTS.equals(page)
                || SoulKeysSettingsActivity.PAGE_SOUND_PACKS.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK_BEHAVIOR.equals(page)
                || SoulKeysSettingsActivity.PAGE_PROFILES.equals(page)
                || SoulKeysSettingsActivity.PAGE_PRODUCTIVITY.equals(page)
                || SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS.equals(page)
                || SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS.equals(page)
                || SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_CLIPBOARD.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT.equals(page)
                || SoulKeysSettingsActivity.PAGE_SYSTEM_RESET.equals(page)
                || SoulKeysSettingsActivity.PAGE_ACCESSIBILITY.equals(page)
                || SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY.equals(page)
                || SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_MOTION.equals(page)
                || SoulKeysSettingsActivity.PAGE_READLINE.equals(page);
    }
    List<String> pinnedPages() {
        ArrayList<String> result = new ArrayList<String>();
        String stored = host.prefs.getString("soulkeys_pinned_pages", "");
        if (stored == null || stored.trim().isEmpty()) return result;
        for (String page : stored.split(",")) {
            if (isPinnablePage(page) && !result.contains(page)) result.add(page);
        }
        return result;
    }

    boolean isPinnedPage(String page) {
        return pinnedPages().contains(page);
    }

    String pageDisplayName(String page) {
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD.equals(page)) return "Keyboard";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT.equals(page)) return "Keyboard layout";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE.equals(page)) return "Editing behaviour";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE.equals(page)) return "Mode line";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS.equals(page)) return "Mode-line presets";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT.equals(page)) return "Section layout";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS.equals(page)) return "Mode-line components";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE.equals(page)) return "Mode-line appearance";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_MOTION.equals(page)) return "Mode-line motion";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE.equals(page)) return "Keyboard size";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT.equals(page)) return "Key repeat";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST.equals(page)) return "Input test";
        if (SoulKeysSettingsActivity.PAGE_KEYBOARD_GUIDES.equals(page)) return "Learning guides";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)) return "Appearance";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS.equals(page)) return "Colors & palettes";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES.equals(page)) return "Palette library";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS.equals(page)) return "Presets & custom palette";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS.equals(page)) return "Keycap styling";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES.equals(page)) return "Key classes & individual keys";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES.equals(page)) return "Key class styles";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL.equals(page)) return "Individual key editor";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY.equals(page)) return "Keycap geometry";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL.equals(page)) return "Keycap fill & contrast";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS.equals(page)) return "Key typography";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS.equals(page)) return "Shift & alternate hints";
        if (SoulKeysSettingsActivity.PAGE_MOTION.equals(page)) return "Motion lab";
        if (SoulKeysSettingsActivity.PAGE_MOTION_GLOBAL.equals(page)) return "Global motion";
        if (SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)) return "Shift transition";
        if (SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)) return "Fn transition";
        if (SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)) return "Keypress response";
        if (SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) return "Character preview";
        if (SoulKeysSettingsActivity.PAGE_SOUND.equals(page)) return "Sound library";
        if (SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT.equals(page)) return "Sound output";
        if (SoulKeysSettingsActivity.PAGE_SOUND_EVENTS.equals(page)) return "Key sound events";
        if (SoulKeysSettingsActivity.PAGE_SOUND_PACKS.equals(page)) return "Sound packs";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(page)) return "Touch response";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS.equals(page)) return "Haptic feedback";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW.equals(page)) return "Character preview";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE.equals(page)) return "Preview appearance";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION.equals(page)) return "Preview position & size";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_BEHAVIOR.equals(page)) return "Preview behaviour";
        if (SoulKeysSettingsActivity.PAGE_PROFILES.equals(page)) return "Profiles";
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY.equals(page)) return "Productivity";
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS.equals(page)) return "Snippets";
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS.equals(page)) return "Text macros";
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_CLIPBOARD.equals(page)) return "Clipboard shelf";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM.equals(page)) return "System";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP.equals(page)) return "Backup & restore";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS.equals(page)) return "Diagnostics";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY.equals(page)) return "Privacy & data";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT.equals(page)) return "About SoulKeys";
        if (SoulKeysSettingsActivity.PAGE_SYSTEM_RESET.equals(page)) return "Reset";
        if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY.equals(page)) return "Accessibility";
        if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY.equals(page)) return "Key legibility & contrast";
        if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_MOTION.equals(page)) return "Motion sensitivity";
        if (SoulKeysSettingsActivity.PAGE_READLINE.equals(page)) return "Readline guide";
        if (host.guidePages.isEmacsChapterPage(page)) return page.substring(SoulKeysSettingsActivity.PAGE_EMACS_CHAPTER_PREFIX.length());
        if (host.guidePages.isReadlineChapterPage(page)) return page.substring(SoulKeysSettingsActivity.PAGE_READLINE_CHAPTER_PREFIX.length());
        if (host.guidePages.isEmacsLessonPage(page)) return host.guidePages.guideLessonCommand(page).replace('-', ' ');
        if (host.guidePages.isReadlineLessonPage(page)) return host.guidePages.guideLessonCommand(page).replace('-', ' ');
        return "System";
    }
    String previousPage(String page, ArrayList<String> history) {
        if (history != null && !history.isEmpty()) {
            return history.remove(history.size() - 1);
        }
        String guideParent = host.guidePages.guideParentPage(page);
        if (guideParent != null) return guideParent;
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_PRESETS,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_LAYOUT,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_COMPONENTS,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_STYLE,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE_MOTION)) {
            return SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_LAYOUT,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_ENGINE,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_SIZE,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_REPEAT,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_TEST,
                SoulKeysSettingsActivity.PAGE_KEYBOARD_GUIDES)) {
            return SoulKeysSettingsActivity.PAGE_KEYBOARD;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_PALETTES,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_PRESETS)) {
            return SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_GEOMETRY,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_FILL)) {
            return SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES,
                SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL)) {
            return SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES;
        }
        if (host.isAppearancePage(page)
                && !SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)) {
            return SoulKeysSettingsActivity.PAGE_APPEARANCE;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_MOTION_GLOBAL,
                SoulKeysSettingsActivity.PAGE_MOTION_SHIFT,
                SoulKeysSettingsActivity.PAGE_MOTION_FN,
                SoulKeysSettingsActivity.PAGE_MOTION_PRESS,
                SoulKeysSettingsActivity.PAGE_MOTION_POPUP)) {
            return SoulKeysSettingsActivity.PAGE_MOTION;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT,
                SoulKeysSettingsActivity.PAGE_SOUND_EVENTS,
                SoulKeysSettingsActivity.PAGE_SOUND_PACKS)) {
            return SoulKeysSettingsActivity.PAGE_SOUND;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS,
                SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW,
                SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE,
                SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION,
                SoulKeysSettingsActivity.PAGE_FEEDBACK_BEHAVIOR)) {
            return SoulKeysSettingsActivity.PAGE_FEEDBACK;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS,
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS,
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_CLIPBOARD)) {
            return SoulKeysSettingsActivity.PAGE_PRODUCTIVITY;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_SYSTEM_BACKUP,
                SoulKeysSettingsActivity.PAGE_SYSTEM_DIAGNOSTICS,
                SoulKeysSettingsActivity.PAGE_SYSTEM_PRIVACY,
                SoulKeysSettingsActivity.PAGE_SYSTEM_ABOUT,
                SoulKeysSettingsActivity.PAGE_SYSTEM_RESET,
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY)) {
            return SoulKeysSettingsActivity.PAGE_SYSTEM;
        }
        if (isOneOf(page,
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_LEGIBILITY,
                SoulKeysSettingsActivity.PAGE_ACCESSIBILITY_MOTION)) {
            return SoulKeysSettingsActivity.PAGE_ACCESSIBILITY;
        }
        return SoulKeysSettingsActivity.PAGE_HOME.equals(page)
                ? null : SoulKeysSettingsActivity.PAGE_HOME;
    }

    private static boolean isOneOf(String value, String... choices) {
        for (String choice : choices) {
            if (choice.equals(value)) return true;
        }
        return false;
    }
    void togglePinnedPage(String page) {
        ArrayList<String> pages = new ArrayList<String>(pinnedPages());
        if (pages.contains(page)) pages.remove(page);
        else if (pages.size() < 8) pages.add(page);
        else {
            Toast.makeText(host, "You can pin up to eight settings shortcuts.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder encoded = new StringBuilder();
        for (String value : pages) {
            if (encoded.length() > 0) encoded.append(',');
            encoded.append(value);
        }
        host.prefs.edit().putString("soulkeys_pinned_pages", encoded.toString()).apply();
    }
}
