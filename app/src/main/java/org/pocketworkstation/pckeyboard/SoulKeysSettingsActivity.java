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
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** SoulKeys settings hub with focused appearance, motion, sound and feedback screens. */
public final class SoulKeysSettingsActivity extends Activity {
     static final String TAG = "SoulKeysSettings";
     static final String PAGE_EXTRA = "soulkeys.settings.page";
     static final String PAGE_HOME = "home";
     static final String PAGE_KEYBOARD = "keyboard";
     static final String PAGE_KEYBOARD_LAYOUT = "keyboard_layout";
     static final String PAGE_KEYBOARD_ENGINE = "keyboard_engine";
     static final String PAGE_KEYBOARD_MODE_LINE = "keyboard_mode_line";
     static final String PAGE_KEYBOARD_MODE_LINE_PRESETS = "keyboard_mode_line_presets";
     static final String PAGE_KEYBOARD_MODE_LINE_LAYOUT = "keyboard_mode_line_layout";
     static final String PAGE_KEYBOARD_MODE_LINE_COMPONENTS = "keyboard_mode_line_components";
     static final String PAGE_KEYBOARD_MODE_LINE_STYLE = "keyboard_mode_line_style";
     static final String PAGE_KEYBOARD_MODE_LINE_MOTION = "keyboard_mode_line_motion";
     static final String PAGE_KEYBOARD_BINDINGS = "keyboard_bindings";
     static final String PAGE_KEYBOARD_SIZE = "keyboard_size";
     static final String PAGE_KEYBOARD_REPEAT = "keyboard_repeat";
     static final String PAGE_KEYBOARD_TEST = "keyboard_test";
     static final String PAGE_KEYBOARD_GUIDES = "keyboard_guides";
     static final String PAGE_PROFILES = "profiles";
     static final String PAGE_PRODUCTIVITY = "productivity";
     static final String PAGE_PRODUCTIVITY_SNIPPETS = "productivity_snippets";
     static final String PAGE_PRODUCTIVITY_MACROS = "productivity_macros";
     static final String PAGE_PRODUCTIVITY_CLIPBOARD = "productivity_clipboard";
     static final String PAGE_SYSTEM = "system";
     static final String PAGE_ACCESSIBILITY = "accessibility";
     static final String PAGE_SEARCH = "search";
    static final String PAGE_READLINE = "readline_guide";
    static final String PAGE_EMACS = "emacs_guide";
     static final String PAGE_VIM = "vim_guide";
    static final String PAGE_EMACS_CHAPTER_PREFIX = "emacs_chapter:";
    static final String PAGE_READLINE_CHAPTER_PREFIX = "readline_chapter:";
    static final String PAGE_EMACS_LESSON_PREFIX = "emacs_lesson:";
    static final String PAGE_READLINE_LESSON_PREFIX = "readline_lesson:";
     static boolean isModeLinePage(String page) {
        return PAGE_KEYBOARD_MODE_LINE.equals(page)
                || PAGE_KEYBOARD_MODE_LINE_PRESETS.equals(page)
                || PAGE_KEYBOARD_MODE_LINE_LAYOUT.equals(page)
                || PAGE_KEYBOARD_MODE_LINE_COMPONENTS.equals(page)
                || PAGE_KEYBOARD_MODE_LINE_STYLE.equals(page)
                || PAGE_KEYBOARD_MODE_LINE_MOTION.equals(page);
    }

     static final int REQUEST_EXPORT_SETTINGS = 7301;
     static final int REQUEST_IMPORT_SETTINGS = 7302;
     static final String PAGE_APPEARANCE = "appearance";
     static final String PAGE_APPEARANCE_COLORS = "appearance_colors";
     static final String PAGE_APPEARANCE_KEYS = "appearance_keys";
     static final String PAGE_APPEARANCE_CLASSES = "appearance_classes";
     static final String PAGE_APPEARANCE_CLASS_STYLES = "appearance_class_styles";
     static final String PAGE_APPEARANCE_INDIVIDUAL = "appearance_individual";
     static final String PAGE_APPEARANCE_LABELS = "appearance_labels";
     static final String PAGE_APPEARANCE_HINTS = "appearance_hints";
     static final String PAGE_APPEARANCE_PALETTES = "appearance_palettes";
     static final String PAGE_APPEARANCE_PRESETS = "appearance_presets";
     static final String PAGE_APPEARANCE_GEOMETRY = "appearance_geometry";
     static final String PAGE_APPEARANCE_FILL = "appearance_fill";
     static final String PAGE_MOTION = "motion";
     static final String PAGE_MOTION_GLOBAL = "motion_global";
     static final String PAGE_SYSTEM_BACKUP = "system_backup";
     static final String PAGE_SYSTEM_DIAGNOSTICS = "system_diagnostics";
     static final String PAGE_SYSTEM_PRIVACY = "system_privacy";
     static final String PAGE_SYSTEM_ABOUT = "system_about";
     static final String PAGE_SYSTEM_RESET = "system_reset";
     static final String PAGE_ACCESSIBILITY_LEGIBILITY = "accessibility_legibility";
     static final String PAGE_ACCESSIBILITY_MOTION = "accessibility_motion";
     static final String PAGE_SOUND = "sound";
     static final String PAGE_FEEDBACK = "feedback";
     static final String PAGE_SOUND_OUTPUT = "sound_output";
     static final String PAGE_SOUND_EVENTS = "sound_events";
     static final String PAGE_SOUND_PACKS = "sound_packs";
     static final String PAGE_FEEDBACK_HAPTICS = "feedback_haptics";
     static final String PAGE_FEEDBACK_PREVIEW = "feedback_preview";
     static final String PAGE_FEEDBACK_APPEARANCE = "feedback_appearance";
     static final String PAGE_FEEDBACK_POSITION = "feedback_position";
     static final String PAGE_FEEDBACK_BEHAVIOR = "feedback_behavior";
     static final String PAGE_MOTION_SHIFT = "motion_shift";
     static final String PAGE_MOTION_FN = "motion_fn";
     static final String PAGE_MOTION_PRESS = "motion_press";
     static final String PAGE_MOTION_POPUP = "motion_popup";

    static final int FALLBACK_TEXT = Color.rgb(198, 202, 216);
     static final int FALLBACK_MUTED = Color.rgb(119, 125, 153);

     SharedPreferences prefs;
     final SoulKeysGuidePages guidePages = new SoulKeysGuidePages(this);
    final SoulKeysSettingsUiComponents settingsUiComponents = new SoulKeysSettingsUiComponents(this);
    final SoulKeysSettingsControls settingsControls = new SoulKeysSettingsControls(this);
    final SoulKeysSettingsNavigation settingsNavigation = new SoulKeysSettingsNavigation(this);
     final SoulKeysSettingsAppearancePages settingsAppearance = new SoulKeysSettingsAppearancePages(this);
     final SoulKeysSettingsKeyStylePages settingsKeyStylePages = new SoulKeysSettingsKeyStylePages(this);
     final SoulKeysSettingsMotionSoundPages settingsMotionSound = new SoulKeysSettingsMotionSoundPages(this);
     final SoulKeysSettingsFeedbackPages settingsFeedback = new SoulKeysSettingsFeedbackPages(this);
     final SoulKeysSettingsHomePages settingsHome = new SoulKeysSettingsHomePages(this);
     final SoulKeysSettingsKeyboardProfilePages settingsKeyboardProfile = new SoulKeysSettingsKeyboardProfilePages(this);
      final SoulKeysSettingsKeybindingActions settingsKeybindingActions = new SoulKeysSettingsKeybindingActions(this);
     final SoulKeysSettingsProductivityPages settingsProductivity = new SoulKeysSettingsProductivityPages(this);
     final SoulKeysSettingsSystemPages settingsSystem = new SoulKeysSettingsSystemPages(this);
     SoulKeysSoundManager previewSounds;
     SoulKeysMotionDemoView motionPreview;
     SoulKeysControlDeckView homeSignalView;
     SoulKeysThemePreviewView themePreviewView;
     String currentPage = PAGE_HOME;
     ScrollView settingsScrollView;
     LinearLayout settingsRoot;
     LinearLayout settingsToolbar;
     FrameLayout settingsPageContainer;
     FrameLayout settingsPreviewContainer;
     View pendingPagePreview;
     final SoulKeysSettingsLayout settingsLayout = new SoulKeysSettingsLayout(this);
     final SoulKeysSettingsPageCache settingsPageCache =
            new SoulKeysSettingsPageCache(this);
     Button settingsBackButton;
     final ArrayList<String> pageHistory = new ArrayList<String>();
     final android.graphics.Rect homeSignalVisibleRect = new android.graphics.Rect();
     final HashMap<String, Integer> pageScrollPositions =
            new HashMap<String, Integer>();
     final HashMap<String, Integer> previewIntegerOverrides =
            new HashMap<String, Integer>();
     String appearanceFilter = "All";
     String soundFilter = "Mechanical";
     String motionDemoKind = "soulkeys_press_animation";
     boolean keyboardEnabled;
     boolean keyboardSelected;

    SharedPreferences settingsPreferences() {
        return prefs;
    }

    int previewIntegerSetting(String key, int fallback) {
        Integer preview = previewIntegerOverrides.get(key);
        return preview != null ? preview : prefs.getInt(key, fallback);
    }

    int previewTypedIntegerSetting(String key) {
        Integer preview = previewIntegerOverrides.get(key);
        return preview != null ? SoulKeysPreviewSettings.normalizeInt(key, preview)
                : SoulKeysPreviewSettings.integer(prefs, key);
    }

    ArrayList<String[]> guideShortcutSteps(String shortcut) {
        return guidePages.guideShortcutSteps(shortcut);
    }

    String currentTheme() {
        return prefs.getString("soulkeys_theme", "phosphor");
    }

    String installedVersion() {
        return settingsSystem.installedVersion();
    }

    boolean isAppearancePage(String page) {
        return settingsAppearance.isAppearancePage(page);
    }

    void addAppearancePreview(LinearLayout root) {
        settingsAppearance.addAppearancePreview(root);
    }

    int pageBackground() {
        return settingsUiComponents.pageBackground();
    }

    int panelColor() {
        return settingsUiComponents.panelColor();
    }

    int accentColor() {
        return settingsUiComponents.accentColor();
    }

    int textColor() {
        return settingsUiComponents.textColor();
    }

    int mutedColor() {
        return settingsUiComponents.mutedColor();
    }

    int dp(float value) {
        return settingsUiComponents.dp(value);
    }

    float sp(float value) {
        return settingsUiComponents.sp(value);
    }

    GradientDrawable surface(int color, int radius) {
        return settingsUiComponents.surface(color, radius);
    }

    GradientDrawable outlinedButtonSurface(
            int fillColor, int radius, int strokeColor) {
        return settingsUiComponents.outlinedButtonSurface(fillColor, radius, strokeColor);
    }

    android.graphics.drawable.StateListDrawable buttonBackground(
            int normalColor, int pressedColor, int radius, int strokeColor) {
        return settingsUiComponents.buttonBackground(normalColor, pressedColor, radius, strokeColor);
    }

    int mixButtonColor(int from, int to, float amount) {
        return settingsUiComponents.mixButtonColor(from, to, amount);
    }

    void styleSettingsButton(Button button, boolean highlighted, int radius) {
        settingsUiComponents.styleSettingsButton(button, highlighted, radius);
    }

    void styleSettingsButton(Button button, int normal, int pressed,
            int foreground, int outline, int radius) {
        settingsUiComponents.styleSettingsButton(button, normal, pressed, foreground, outline, radius);
    }

    TextView text(String value, int size, int color) {
        return settingsUiComponents.text(value, size, color);
    }

    LinearLayout column() {
        return settingsUiComponents.column();
    }

    LinearLayout section(LinearLayout parent, String heading, String description) {
        return settingsUiComponents.section(parent, heading, description);
    }

    Button action(String label, boolean primary, View.OnClickListener listener) {
        return settingsUiComponents.action(label, primary, listener);
    }


    void addPageCard(LinearLayout parent, String icon, String title,
            String detail, String page, String summary) {
        settingsUiComponents.addPageCard(parent, icon, title, detail, page, summary);
    }

    void openPage(String page) {
        settingsNavigation.openPage(page);
    }

    void pinPagePreview(View preview) {
        if (preview == null) return;
        if (preview.getParent() instanceof ViewGroup) {
            ((ViewGroup) preview.getParent()).removeView(preview);
        }
        pendingPagePreview = preview;
    }

    View takePendingPagePreview() {
        View preview = pendingPagePreview;
        pendingPagePreview = null;
        return preview;
    }

    void showPinnedPagePreview(View preview) {
        if (settingsPreviewContainer == null) return;
        settingsPreviewContainer.removeAllViews();
        if (preview == null) {
            settingsPreviewContainer.setVisibility(View.GONE);
            return;
        }
        if (preview.getParent() instanceof ViewGroup) {
            ((ViewGroup) preview.getParent()).removeView(preview);
        }
        settingsPreviewContainer.addView(preview, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        settingsPreviewContainer.setBackgroundColor(pageBackground());
        settingsPreviewContainer.setVisibility(View.VISIBLE);
    }

    void chooseSoundPack(LinearLayout parent, final String value, String label) {
        settingsControls.chooseSoundPack(parent, value, label);
    }

    void addSlider(LinearLayout parent, String title, String key,
            int min, int max, int fallback, String suffix) {
        settingsControls.addSlider(parent, title, key, min, max, fallback, suffix);
    }


    void addToggle(LinearLayout parent, String title, String detail,
            final String key, boolean fallback) {
        settingsControls.addToggle(parent, title, detail, key, fallback);
    }


    void addResetButton(LinearLayout root, String page) {
        settingsControls.addResetButton(root, page);
    }


    boolean isPinnablePage(String page) {
        return settingsNavigation.isPinnablePage(page);
    }

    List<String> pinnedPages() {
        return settingsNavigation.pinnedPages();
    }

    boolean isPinnedPage(String page) {
        return settingsNavigation.isPinnedPage(page);
    }

    String pageDisplayName(String page) {
        return settingsNavigation.pageDisplayName(page);
    }

    void togglePinnedPage(String page) {
        settingsNavigation.togglePinnedPage(page);
    }

    void addPageHeader(LinearLayout root, String title, String subtitle) {
        settingsControls.addPageHeader(root, title, subtitle);
    }


     interface FilterAction {
        void choose(String value);
    }

    void addFilterChips(LinearLayout parent, String[] values,
            String selected, FilterAction action) {
        settingsControls.addFilterChips(parent, values, selected, action);
    }

    String paletteGroup(String id) {
        return settingsAppearance.paletteGroup(id);
    }

    void addPaletteGrid(LinearLayout parent) {
        settingsAppearance.addPaletteGrid(parent);
    }

    void addOptionTiles(LinearLayout parent, String preference,
            String defaultValue, String[] values, String[] labels) {
        settingsUiComponents.addOptionTiles(parent, preference, defaultValue, values, labels);
    }

    String soundCategoryForPack(String pack) {
        return settingsMotionSound.soundCategoryForPack(pack);
    }

    String selectedMotionStyle() {
        return settingsMotionSound.selectedMotionStyle();
    }

    void addKeyboardStatus(LinearLayout root) {
        settingsHome.addKeyboardStatus(root);
    }


    void addDeckTile(LinearLayout row, String index, String title,
            String detail, String summary, String destination) {
        settingsHome.addDeckTile(row, index, title, detail, summary, destination);
    }

    void refreshKeyboardStatus() {
        settingsHome.refreshKeyboardStatus();
    }

    String keyboardStatusTitle() {
        return settingsHome.keyboardStatusTitle();
    }

    String keyboardStatusDetail() {
        return settingsHome.keyboardStatusDetail();
    }

    void addDeckStatus(LinearLayout root) {
        settingsHome.addDeckStatus(root);
    }
    void addQuickToggle(LinearLayout parent, String title,
            String preference, boolean fallback) {
        settingsHome.addQuickToggle(parent, title, preference, fallback);
    }

    void buildHome(LinearLayout root) {
        settingsHome.buildHome(root);
    }

    void openExternal(String address) {
        settingsHome.openExternal(address);
    }

    String currentThemeLabel() {
        return settingsHome.currentThemeLabel();
    }

    String currentEditorLabel() {
        return SoulKeysPreferences.getEditorEngine(prefs)
                == SoulKeysModes.EditorEngine.READLINE ? "TERMINAL" : "STANDARD";
    }

    String motionSummary() {
        return settingsHome.motionSummary();
    }

    String soundSummary() {
        return settingsHome.soundSummary();
    }

    String feedbackSummary() {
        return settingsHome.feedbackSummary();
    }

    void updateHomeSummaries() {
        settingsHome.updateHomeSummaries();
    }


    void showCustomPaletteDialog(String returnPage) {
        settingsAppearance.showCustomPaletteDialog(returnPage);
    }

    void buildAppearance(LinearLayout root) {
        settingsAppearance.buildAppearance(root);
    }

    void buildAppearanceDetail(LinearLayout root, String page) {
        settingsAppearance.buildAppearanceDetail(root, page);
    }


    void applyAppearancePreset(String preset) {
        settingsKeyStylePages.applyAppearancePreset(preset);
    }

    void buildMotion(LinearLayout root) {
        settingsMotionSound.buildMotion(root);
    }

    void buildMotionDetail(LinearLayout root, String page) {
        settingsMotionSound.buildMotionDetail(root, page);
    }

    void buildMotionGlobal(LinearLayout root) {
        settingsMotionSound.buildMotionGlobal(root);
    }


    void buildSound(LinearLayout root) {
        settingsMotionSound.buildSound(root);
    }

    void buildSoundDetail(LinearLayout root, String page) {
        settingsMotionSound.buildSoundDetail(root, page);
    }


    void testHapticFeedback() {
        settingsFeedback.testHapticFeedback();
    }

    void buildFeedback(LinearLayout root) {
        settingsFeedback.buildFeedback(root);
    }

    void buildFeedbackDetail(LinearLayout root, String page) {
        settingsFeedback.buildFeedbackDetail(root, page);
    }

    void stylePreviewDemo(TextView demo) {
        settingsFeedback.stylePreviewDemo(demo);
    }

    void promptKeyLabelColor() {
        settingsKeyStylePages.promptKeyLabelColor();
    }

    void promptHintColor() {
        settingsKeyStylePages.promptHintColor();
    }

    void promptCustomColor(String title, String storageKey, String modeKey,
            String fallback, String page) {
        settingsKeyStylePages.promptCustomColor(title, storageKey, modeKey, fallback, page);
    }

    void promptPreviewTextColor() {
        settingsFeedback.promptPreviewTextColor();
    }



    void addTextHeightSlider(LinearLayout parent, String title, String key) {
        settingsKeyboardProfile.addTextHeightSlider(parent, title, key);
    }

    Button modeChoice(String label, boolean selected, View.OnClickListener listener) {
        return settingsKeyboardProfile.modeChoice(label, selected, listener);
    }

    void buildKeyboard(LinearLayout root) {
        settingsKeyboardProfile.buildKeyboard(root);
    }

    void buildKeyboardDetail(LinearLayout root, String page) {
        settingsKeyboardProfile.buildKeyboardDetail(root, page);
    }

    void addKeybindingEditor(LinearLayout root) {
        settingsKeyboardProfile.addKeybindingEditor(root);
    }

    void promptForKeyBinding() {
        settingsKeyboardProfile.promptForKeyBinding();
    }


    void promptForProfile() {
        settingsKeyboardProfile.promptForProfile();
    }

    void confirmDeleteProfile(SoulKeysProfile profile) {
        settingsKeyboardProfile.confirmDeleteProfile(profile);
    }

    void showProfileNameDialog(SoulKeysProfile profile, boolean duplicate) {
        settingsKeyboardProfile.showProfileNameDialog(profile, duplicate);
    }



    void buildProfiles(LinearLayout root) {
        settingsKeyboardProfile.buildProfiles(root);
    }

    void copyText(String label, String value) {
        settingsProductivity.copyText(label, value);
    }

    void showTextEntryDialog(String kind, String title) {
        settingsProductivity.showTextEntryDialog(kind, title);
    }

    void showTextEntryDialog(String kind, String title,
            SoulKeysTextLibrary.Entry existing) {
        settingsProductivity.showTextEntryDialog(kind, title, existing);
    }

    void addTextLibraryEntries(LinearLayout parent, String kind, String emptyMessage) {
        settingsProductivity.addTextLibraryEntries(parent, kind, emptyMessage);
    }

    void saveClipboardEntry() {
        settingsProductivity.saveClipboardEntry();
    }

    void buildProductivity(LinearLayout root) {
        settingsProductivity.buildProductivity(root);
    }

    void buildProductivityDetail(LinearLayout root, String page) {
        settingsProductivity.buildProductivityDetail(root, page);
    }

    void launchSettingsExport() {
        settingsProductivity.launchSettingsExport();
    }

    void launchSettingsImport() {
        settingsProductivity.launchSettingsImport();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQUEST_EXPORT_SETTINGS) {
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new java.io.IOException("Cannot open destination");
                    output.write(SoulKeysSettingsBackup.exportJson(prefs).getBytes("UTF-8"));
                    output.flush();
                }
                Toast.makeText(this, "Settings backup exported.", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQUEST_IMPORT_SETTINGS) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new java.io.IOException("Cannot open backup");
                    byte[] buffer = new byte[4096];
                    int count;
                    int total = 0;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > 1024 * 1024) {
                            throw new java.io.IOException("Settings backup exceeds the 1 MiB limit");
                        }
                        bytes.write(buffer, 0, count);
                    }
                }
                int imported = SoulKeysSettingsBackup.importJson(
                        prefs, new String(bytes.toByteArray(), "UTF-8"));
                Toast.makeText(this, "Restored " + imported + " settings values.",
                        Toast.LENGTH_LONG).show();
                renderPage(PAGE_SYSTEM);
            }
        } catch (Exception error) {
            Log.w(TAG, "Settings backup operation failed", error);
            Toast.makeText(this, "Settings backup failed: " + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    void resetAllSoulKeysSettings() {
        settingsSystem.resetAllSoulKeysSettings();
    }

    void buildAccessibility(LinearLayout root) {
        settingsSystem.buildAccessibility(root);
    }

    void buildAccessibilityDetail(LinearLayout root, String page) {
        settingsSystem.buildAccessibilityDetail(root, page);
    }

    void buildSystem(LinearLayout root) {
        settingsSystem.buildSystem(root);
    }

    void buildSystemDetail(LinearLayout root, String page) {
        settingsSystem.buildSystemDetail(root, page);
    }



    void buildSearch(LinearLayout root) {
        settingsSystem.buildSearch(root);
    }

    private void createSettingsLayout() {
        settingsLayout.createSettingsLayout();
    }
    void setSettingsToolbarVisible(boolean visible) {
        settingsToolbar.setVisibility(visible ? View.VISIBLE : View.GONE);
        settingsToolbar.setAlpha(1.0f);
        settingsToolbar.setTranslationY(0.0f);
    }

    void updateHomeSignalAnimation() {
        if (homeSignalView == null) return;
        boolean visible = homeSignalView.isShown()
                && homeSignalView.getGlobalVisibleRect(homeSignalVisibleRect);
        homeSignalView.setActive(visible);
    }

    void navigateBack() {
        String previous = settingsNavigation.previousPage(currentPage, pageHistory);
        if (previous == null) {
            super.onBackPressed();
            return;
        }
        renderPage(previous, false);
    }

    void renderPage(String requestedPage) {
        renderPage(requestedPage, true);
    }

    private boolean isAppearanceEditorPage(String page) {
        return PAGE_APPEARANCE_CLASS_STYLES.equals(page)
                || PAGE_APPEARANCE_INDIVIDUAL.equals(page);
    }

    private void collectAppearanceEditorLayout(View view, String expectedTitle,
            int[] metrics) {
        if (view == null || view.getVisibility() != View.VISIBLE || view.getAlpha() <= 0.01f) {
            return;
        }
        if (view instanceof TextView) {
            CharSequence value = ((TextView) view).getText();
            if (value != null && value.length() > 0) {
                metrics[0]++;
                if (expectedTitle.contentEquals(value)) metrics[3] = 1;
            }
        }
        if (view instanceof Button || view instanceof EditText || view instanceof SeekBar) {
            metrics[1]++;
        }
        if (view instanceof SoulKeysThemePreviewView) {
            metrics[2]++;
            metrics[4] = view.getWidth();
            metrics[5] = view.getHeight();
        }
        if (view instanceof SoulKeysMotionDemoView) {
            metrics[6]++;
            metrics[7] = view.getWidth();
            metrics[8] = view.getHeight();
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectAppearanceEditorLayout(group.getChildAt(i), expectedTitle, metrics);
            }
        }
    }

    private void auditAppearanceEditorLayout(final String page, final LinearLayout root) {
        final String expectedTitle = PAGE_APPEARANCE_CLASS_STYLES.equals(page)
                ? "Key classes" : "Individual keys";
        final ViewTreeObserver observer = root.getViewTreeObserver();
        observer.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                ViewTreeObserver currentObserver = root.getViewTreeObserver();
                if (currentObserver.isAlive()) {
                    currentObserver.removeOnGlobalLayoutListener(this);
                }
                if (!page.equals(currentPage) || root.getParent() != settingsPageContainer) {
                    return;
                }

                int[] metrics = new int[9];
                collectAppearanceEditorLayout(root, expectedTitle, metrics);
                boolean visible = root.getWidth() > 0 && root.getHeight() > 0
                        && settingsScrollView != null && settingsScrollView.getHeight() > 0
                        && metrics[0] >= 8 && metrics[1] >= 6
                        && metrics[2] == 1 && metrics[3] == 1
                        && metrics[4] > 0 && metrics[5] > 0
                        && metrics[6] == 1 && metrics[7] > 0 && metrics[8] > 0;
                if (visible) {
                    Log.i(TAG, "Appearance editor layout OK page=" + page
                            + " root=" + root.getWidth() + "x" + root.getHeight()
                            + " text=" + metrics[0] + " controls=" + metrics[1]
                            + " keyboardPreview=" + metrics[4] + "x" + metrics[5]
                            + " keypressPreview=" + metrics[7] + "x" + metrics[8]);
                    return;
                }

                String diagnostic = "root=" + root.getWidth() + "x" + root.getHeight()
                        + ", viewport=" + (settingsScrollView == null ? "missing"
                                : settingsScrollView.getWidth() + "x" + settingsScrollView.getHeight())
                        + ", text=" + metrics[0] + ", controls=" + metrics[1]
                        + ", themePreview=" + metrics[2]
                        + ", keyboardPreview=" + metrics[4] + "x" + metrics[5]
                        + ", keypressPreview=" + metrics[6] + " (" + metrics[7] + "x" + metrics[8] + ")"
                        + ", titleFound=" + (metrics[3] == 1);
                Log.e(TAG, "Appearance editor layout incomplete page=" + page + " " + diagnostic);

                if (motionPreview != null) {
                    motionPreview.stop();
                    motionPreview = null;
                }
                themePreviewView = null;
                root.removeAllViews();
                addPageHeader(root, "Appearance editor needs attention",
                        "SoulKeys detected that this editor did not attach its complete visible controls and keyboard preview.");
                LinearLayout details = section(root, "RENDER DIAGNOSTIC",
                        "This screen is intentionally showing the failure instead of leaving an empty page.");
                details.addView(text("Destination: " + page, 12, textColor()));
                details.addView(text(diagnostic, 12, mutedColor()));
                details.addView(action("Retry editor", true,
                        view -> renderPage(page)), new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
                root.setVisibility(View.VISIBLE);
                root.setAlpha(1.0f);
                root.setTranslationY(0.0f);
                settingsPageContainer.requestLayout();
                settingsScrollView.requestLayout();
                settingsScrollView.scrollTo(0, 0);
            }
        });
    }

    private String normalizeVisiblePage(String page) {
        if (PAGE_EMACS.equals(page) || PAGE_VIM.equals(page)
                || PAGE_KEYBOARD_BINDINGS.equals(page)
                || guidePages.isEmacsChapterPage(page)
                || guidePages.isEmacsLessonPage(page)) {
            return PAGE_KEYBOARD_GUIDES;
        }
        return page;
    }

    private void renderPage(String requestedPage, boolean recordHistory) {
        requestedPage = normalizeVisiblePage(requestedPage);
        boolean knownPage = PAGE_HOME.equals(requestedPage) || PAGE_KEYBOARD.equals(requestedPage)
                || PAGE_KEYBOARD_LAYOUT.equals(requestedPage)
                || PAGE_KEYBOARD_ENGINE.equals(requestedPage)
                || isModeLinePage(requestedPage)
                || PAGE_KEYBOARD_SIZE.equals(requestedPage)
                || PAGE_KEYBOARD_REPEAT.equals(requestedPage)
                || PAGE_KEYBOARD_TEST.equals(requestedPage)
                || PAGE_KEYBOARD_GUIDES.equals(requestedPage)
                || isAppearancePage(requestedPage)
                || PAGE_MOTION.equals(requestedPage)
                || PAGE_MOTION_GLOBAL.equals(requestedPage)
                || PAGE_MOTION_SHIFT.equals(requestedPage) || PAGE_MOTION_FN.equals(requestedPage)
                || PAGE_MOTION_PRESS.equals(requestedPage) || PAGE_MOTION_POPUP.equals(requestedPage)
                || PAGE_SOUND.equals(requestedPage)
                || PAGE_SOUND_OUTPUT.equals(requestedPage)
                || PAGE_SOUND_EVENTS.equals(requestedPage)
                || PAGE_SOUND_PACKS.equals(requestedPage)
                || PAGE_FEEDBACK.equals(requestedPage)
                || PAGE_FEEDBACK_HAPTICS.equals(requestedPage)
                || PAGE_FEEDBACK_PREVIEW.equals(requestedPage)
                || PAGE_FEEDBACK_APPEARANCE.equals(requestedPage)
                || PAGE_FEEDBACK_POSITION.equals(requestedPage)
                || PAGE_FEEDBACK_BEHAVIOR.equals(requestedPage)
                || PAGE_PROFILES.equals(requestedPage) || PAGE_PRODUCTIVITY.equals(requestedPage)
                || PAGE_PRODUCTIVITY_SNIPPETS.equals(requestedPage)
                || PAGE_PRODUCTIVITY_MACROS.equals(requestedPage)
                || PAGE_PRODUCTIVITY_CLIPBOARD.equals(requestedPage)
                || PAGE_SYSTEM.equals(requestedPage)
                || PAGE_SYSTEM_BACKUP.equals(requestedPage)
                || PAGE_SYSTEM_DIAGNOSTICS.equals(requestedPage)
                || PAGE_SYSTEM_PRIVACY.equals(requestedPage)
                || PAGE_SYSTEM_ABOUT.equals(requestedPage)
                || PAGE_SYSTEM_RESET.equals(requestedPage)
                || PAGE_ACCESSIBILITY.equals(requestedPage)
                || PAGE_ACCESSIBILITY_LEGIBILITY.equals(requestedPage)
                || PAGE_ACCESSIBILITY_MOTION.equals(requestedPage)
                || PAGE_SEARCH.equals(requestedPage) || PAGE_READLINE.equals(requestedPage)
                || guidePages.isReadlineChapterPage(requestedPage)
                || guidePages.isReadlineLessonPage(requestedPage);
        final String page = knownPage ? requestedPage : PAGE_HOME;
        final boolean samePage = page.equals(currentPage);
        final int currentScrollY = settingsScrollView != null
                ? settingsScrollView.getScrollY() : 0;
        if (settingsScrollView != null) {
            pageScrollPositions.put(currentPage, currentScrollY);
        }
        if (recordHistory && !samePage && settingsPageContainer != null) {
            if (pageHistory.size() >= 32) pageHistory.remove(0);
            pageHistory.add(currentPage);
        }
        final boolean appearanceEditorPage = isAppearanceEditorPage(page);
        final int restoreScrollY = appearanceEditorPage && !samePage ? 0
                : (samePage ? currentScrollY
                        : (pageScrollPositions.containsKey(page) ? pageScrollPositions.get(page) : 0));
        boolean soundPage = PAGE_SOUND.equals(page) || PAGE_SOUND_OUTPUT.equals(page)
                || PAGE_SOUND_EVENTS.equals(page) || PAGE_SOUND_PACKS.equals(page);
        boolean enteringSound = soundPage && !(PAGE_SOUND.equals(currentPage)
                || PAGE_SOUND_OUTPUT.equals(currentPage) || PAGE_SOUND_EVENTS.equals(currentPage)
                || PAGE_SOUND_PACKS.equals(currentPage));
        if (enteringSound) {
            soundFilter = soundCategoryForPack(
                    prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        }
        if (soundPage && previewSounds == null) {
            previewSounds = new SoulKeysSoundManager(this);
            previewSounds.configure(prefs);
        }
        if (!samePage && !isAppearancePage(page)
                && settingsPageCache.activate(page, restoreScrollY)) return;
        settingsPageCache.deactivate();
        pendingPagePreview = null;
        currentPage = page;
        LinearLayout root = column();
        root.setGravity(Gravity.TOP);
        // Keep one consistent outer gutter; individual sections add no side padding.
        root.setPadding(0, dp(6), 0, dp(20));
        root.setBackgroundColor(pageBackground());

        setSettingsToolbarVisible(!PAGE_HOME.equals(page));
        settingsToolbar.setBackgroundColor(pageBackground());
        settingsScrollView.setBackgroundColor(pageBackground());
        settingsPageContainer.setBackgroundColor(pageBackground());
        settingsPreviewContainer.setBackgroundColor(pageBackground());

        if (PAGE_READLINE.equals(page)) {
            guidePages.buildReadlineGuide(root);
        } else if (guidePages.isReadlineChapterPage(page)) {
            guidePages.buildGuideChapter(root, false, page.substring(PAGE_READLINE_CHAPTER_PREFIX.length()));
        } else if (guidePages.isReadlineLessonPage(page)) {
            guidePages.buildGuideLesson(root, false, guidePages.guideLessonCategory(page), guidePages.guideLessonCommand(page));
        } else if (PAGE_KEYBOARD.equals(page)) {
            buildKeyboard(root);
        } else if (PAGE_KEYBOARD_LAYOUT.equals(page) || PAGE_KEYBOARD_ENGINE.equals(page)
                || isModeLinePage(page)
                || PAGE_KEYBOARD_SIZE.equals(page) || PAGE_KEYBOARD_REPEAT.equals(page)
                || PAGE_KEYBOARD_TEST.equals(page) || PAGE_KEYBOARD_GUIDES.equals(page)) {
            buildKeyboardDetail(root, page);
        } else if (PAGE_APPEARANCE_CLASS_STYLES.equals(page)) {
            Log.i(TAG, "Rendering key-class appearance editor");
            settingsKeyStylePages.buildKeyClassEditor(root);
        } else if (PAGE_APPEARANCE_INDIVIDUAL.equals(page)) {
            Log.i(TAG, "Rendering individual-key appearance editor");
            settingsKeyStylePages.buildIndividualKeyEditor(root);
        } else if (isAppearancePage(page)) {
            if (PAGE_APPEARANCE.equals(page)) buildAppearance(root);
            else buildAppearanceDetail(root, page);
        } else if (PAGE_MOTION.equals(page)) {
            buildMotion(root);
        } else if (PAGE_MOTION_GLOBAL.equals(page)) {
            buildMotionGlobal(root);
        } else if (PAGE_MOTION_SHIFT.equals(page) || PAGE_MOTION_FN.equals(page)
                || PAGE_MOTION_PRESS.equals(page) || PAGE_MOTION_POPUP.equals(page)) {
            buildMotionDetail(root, page);
        } else if (PAGE_SOUND.equals(page)) {
            buildSound(root);
        } else if (PAGE_SOUND_OUTPUT.equals(page) || PAGE_SOUND_EVENTS.equals(page)
                || PAGE_SOUND_PACKS.equals(page)) {
            buildSoundDetail(root, page);
        } else if (PAGE_FEEDBACK.equals(page)) {
            buildFeedback(root);
        } else if (PAGE_FEEDBACK_HAPTICS.equals(page)
                || PAGE_FEEDBACK_PREVIEW.equals(page)
                || PAGE_FEEDBACK_APPEARANCE.equals(page)
                || PAGE_FEEDBACK_POSITION.equals(page)
                || PAGE_FEEDBACK_BEHAVIOR.equals(page)) {
            buildFeedbackDetail(root, page);
        } else if (PAGE_PROFILES.equals(page)) {
            buildProfiles(root);
        } else if (PAGE_PRODUCTIVITY.equals(page)) {
            buildProductivity(root);
        } else if (PAGE_PRODUCTIVITY_SNIPPETS.equals(page)
                || PAGE_PRODUCTIVITY_MACROS.equals(page)
                || PAGE_PRODUCTIVITY_CLIPBOARD.equals(page)) {
            buildProductivityDetail(root, page);
        } else if (PAGE_SYSTEM.equals(page)) {
            buildSystem(root);
        } else if (PAGE_SYSTEM_BACKUP.equals(page)
                || PAGE_SYSTEM_DIAGNOSTICS.equals(page)
                || PAGE_SYSTEM_PRIVACY.equals(page)
                || PAGE_SYSTEM_ABOUT.equals(page)
                || PAGE_SYSTEM_RESET.equals(page)) {
            buildSystemDetail(root, page);
        } else if (PAGE_ACCESSIBILITY.equals(page)) {
            buildAccessibility(root);
        } else if (PAGE_ACCESSIBILITY_LEGIBILITY.equals(page)
                || PAGE_ACCESSIBILITY_MOTION.equals(page)) {
            buildAccessibilityDetail(root, page);
        } else if (PAGE_SEARCH.equals(page)) {
            buildSearch(root);
        } else {
            currentPage = PAGE_HOME;
            buildHome(root);
        }

        settingsPageCache.install(page, root, restoreScrollY);
        if (appearanceEditorPage) auditAppearanceEditorLayout(page, root);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(prefs);
        SoulKeysPreviewSettings.sanitizePreferences(prefs);
        SoulKeysKeyboardSettings.sanitizePreferences(prefs);
        settingsPageCache.register(prefs);

        if (!prefs.contains("soulkeys_press_animation")
                && prefs.contains("soulkeys_press_scale")
                && !prefs.getBoolean("soulkeys_press_scale", true)) {
            prefs.edit().putString("soulkeys_press_animation", "off").apply();
        }
        String page = state != null ? state.getString("soulkeys.settings.current_page")
                : getIntent().getStringExtra(PAGE_EXTRA);
        if (page == null) page = PAGE_HOME;
        if (state != null) {
            Bundle savedScrollPositions = state.getBundle("soulkeys.settings.scroll_positions");
            if (savedScrollPositions != null) {
                for (String savedPage : savedScrollPositions.keySet()) {
                    pageScrollPositions.put(savedPage,
                            Math.max(0, savedScrollPositions.getInt(savedPage, 0)));
                }
            }
            pageScrollPositions.put(page, Math.max(0,
                    state.getInt("soulkeys.settings.scroll_y", 0)));
            ArrayList<String> restoredHistory = state.getStringArrayList("soulkeys.settings.history");
            if (restoredHistory != null) pageHistory.addAll(restoredHistory);
        }
        createSettingsLayout();
        SoulKeysWindow.applyFullscreen(this);
        renderPage(page, false);
        settingsRoot.requestApplyInsets();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("soulkeys.settings.current_page", currentPage);
        if (settingsScrollView != null) {
            int scrollY = settingsScrollView.getScrollY();
            state.putInt("soulkeys.settings.scroll_y", scrollY);
            pageScrollPositions.put(currentPage, scrollY);
        }
        Bundle savedScrollPositions = new Bundle();
        for (String savedPage : pageScrollPositions.keySet()) {
            savedScrollPositions.putInt(savedPage, pageScrollPositions.get(savedPage));
        }
        state.putBundle("soulkeys.settings.scroll_positions", savedScrollPositions);
        state.putStringArrayList("soulkeys.settings.history", new ArrayList<String>(pageHistory));
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshKeyboardStatus();
        if (PAGE_HOME.equals(currentPage)) {
            if (homeSignalView != null) homeSignalView.setActive(true);
            updateHomeSummaries();
        }
        if (motionPreview != null) motionPreview.resume();
    }

    @Override protected void onPause() {
        if (homeSignalView != null) homeSignalView.setActive(false);
        if (motionPreview != null) motionPreview.stop();
        super.onPause();
    }

    @Override public void onBackPressed() {
        navigateBack();
    }

    @Override protected void onDestroy() {
        settingsPageCache.unregister(prefs);
        settingsPageCache.clear();
        if (motionPreview != null) {
            motionPreview.stop();
            motionPreview = null;
        }
        if (previewSounds != null) {
            previewSounds.release();
            previewSounds = null;
        }
        super.onDestroy();
    }














}
