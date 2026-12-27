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
        return SoulKeysSettingsActivity.PAGE_KEYBOARD.equals(page) || host.isAppearancePage(page)
                || SoulKeysSettingsActivity.PAGE_MOTION.equals(page) || SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page) || SoulKeysSettingsActivity.PAGE_SOUND.equals(page)
                || SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(page) || SoulKeysSettingsActivity.PAGE_PROFILES.equals(page)
                || SoulKeysSettingsActivity.PAGE_PRODUCTIVITY.equals(page) || SoulKeysSettingsActivity.PAGE_SYSTEM.equals(page)
                || SoulKeysSettingsActivity.PAGE_ACCESSIBILITY.equals(page) || SoulKeysSettingsActivity.PAGE_READLINE.equals(page)
                || SoulKeysSettingsActivity.PAGE_EMACS.equals(page) || SoulKeysSettingsActivity.PAGE_VIM.equals(page);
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
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)) return "Appearance";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS.equals(page)) return "Colors & palettes";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS.equals(page)) return "Keycap geometry";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS.equals(page)) return "Key typography";
        if (SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS.equals(page)) return "Shift & alternate hints";
        if (SoulKeysSettingsActivity.PAGE_MOTION.equals(page)) return "Motion lab";
        if (SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)) return "Shift transition";
        if (SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)) return "Fn transition";
        if (SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)) return "Keypress response";
        if (SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) return "Character preview";
        if (SoulKeysSettingsActivity.PAGE_SOUND.equals(page)) return "Sound library";
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(page)) return "Touch response";
        if (SoulKeysSettingsActivity.PAGE_PROFILES.equals(page)) return "Profiles";
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY.equals(page)) return "Productivity";
        if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY.equals(page)) return "Accessibility";
        if (SoulKeysSettingsActivity.PAGE_READLINE.equals(page)) return "Readline guide";
        if (SoulKeysSettingsActivity.PAGE_EMACS.equals(page)) return "Emacs guide";
        if (SoulKeysSettingsActivity.PAGE_VIM.equals(page)) return "Vim guide";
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
        if (SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)
                || SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) {
            return SoulKeysSettingsActivity.PAGE_MOTION;
        }
        if (host.isAppearancePage(page)
                && !SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)) {
            return SoulKeysSettingsActivity.PAGE_APPEARANCE;
        }
        return SoulKeysSettingsActivity.PAGE_HOME.equals(page)
                ? null : SoulKeysSettingsActivity.PAGE_HOME;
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
