package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.animation.LayoutTransition;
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
import java.util.LinkedHashMap;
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
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** SoulKeys settings hub with focused appearance, motion, sound and feedback screens. */
public final class SoulKeysSettingsActivity extends Activity {
    private static final int MAX_CACHED_SETTINGS_PAGES = 6;

    private static final class SettingsPageEntry {
        final String page;
        final View root;
        final long preferenceRevision;
        final SoulKeysMotionDemoView motionPreview;
        final SoulKeysControlDeckView homeSignalView;
        final SoulKeysThemePreviewView themePreviewView;

        SettingsPageEntry(String page, View root, long preferenceRevision,
                SoulKeysMotionDemoView motionPreview,
                SoulKeysControlDeckView homeSignalView,
                SoulKeysThemePreviewView themePreviewView) {
            this.page = page;
            this.root = root;
            this.preferenceRevision = preferenceRevision;
            this.motionPreview = motionPreview;
            this.homeSignalView = homeSignalView;
            this.themePreviewView = themePreviewView;
        }
    }
     static final String TAG = "SoulKeysSettings";
     static final String PAGE_EXTRA = "soulkeys.settings.page";
     static final String PAGE_HOME = "home";
     static final String PAGE_KEYBOARD = "keyboard";
     static final String PAGE_PROFILES = "profiles";
     static final String PAGE_PRODUCTIVITY = "productivity";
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
     static final int REQUEST_EXPORT_SETTINGS = 7301;
     static final int REQUEST_IMPORT_SETTINGS = 7302;
     static final String PAGE_APPEARANCE = "appearance";
     static final String PAGE_APPEARANCE_COLORS = "appearance_colors";
     static final String PAGE_APPEARANCE_KEYS = "appearance_keys";
     static final String PAGE_APPEARANCE_LABELS = "appearance_labels";
     static final String PAGE_APPEARANCE_HINTS = "appearance_hints";
     static final String PAGE_MOTION = "motion";
     static final String PAGE_SOUND = "sound";
     static final String PAGE_FEEDBACK = "feedback";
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
     final SoulKeysSettingsMotionSoundPages settingsMotionSound = new SoulKeysSettingsMotionSoundPages(this);
     final SoulKeysSettingsFeedbackPages settingsFeedback = new SoulKeysSettingsFeedbackPages(this);
     final SoulKeysSettingsHomePages settingsHome = new SoulKeysSettingsHomePages(this);
     final SoulKeysSettingsKeyboardProfilePages settingsKeyboardProfile = new SoulKeysSettingsKeyboardProfilePages(this);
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
     LayoutTransition settingsPageTransition;
     SettingsPageEntry activeSettingsPageEntry;
     final LinkedHashMap<String, SettingsPageEntry> settingsPageCache =
            new LinkedHashMap<String, SettingsPageEntry>(8, 0.75f, true);
     long settingsPreferenceRevision;
     final SharedPreferences.OnSharedPreferenceChangeListener settingsPreferenceChangeListener =
            (preferences, key) -> {
                settingsPreferenceRevision++;
                if ("soulkeys_reduce_motion".equals(key)) {
                    updateSettingsLayoutTransition();
                }
            };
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
        String mode = SoulKeysPreferences.getLegacyEditorMode(prefs);
        if ("readline".equals(mode)) return "READLINE";
        if ("emacs".equals(mode)) return "EMACS";
        if ("vim".equals(mode)) return "VIM  /  NOT ACTIVE";
        return "STANDARD";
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
        settingsAppearance.applyAppearancePreset(preset);
    }

    void buildMotion(LinearLayout root) {
        settingsMotionSound.buildMotion(root);
    }

    void buildMotionDetail(LinearLayout root, String page) {
        settingsMotionSound.buildMotionDetail(root, page);
    }


    void buildSound(LinearLayout root) {
        settingsMotionSound.buildSound(root);
    }


    void testHapticFeedback() {
        settingsFeedback.testHapticFeedback();
    }

    void buildFeedback(LinearLayout root) {
        settingsFeedback.buildFeedback(root);
    }

    void stylePreviewDemo(TextView demo) {
        settingsFeedback.stylePreviewDemo(demo);
    }

    void promptKeyLabelColor() {
        settingsAppearance.promptKeyLabelColor();
    }

    void promptHintColor() {
        settingsAppearance.promptHintColor();
    }

    void promptCustomColor(String title, String storageKey, String modeKey,
            String fallback, String page) {
        settingsAppearance.promptCustomColor(title, storageKey, modeKey, fallback, page);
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

    void buildSystem(LinearLayout root) {
        settingsSystem.buildSystem(root);
    }



    void buildSearch(LinearLayout root) {
        settingsSystem.buildSearch(root);
    }

    private void createSettingsLayout() {
        settingsRoot = new LinearLayout(this);
        settingsRoot.setOrientation(LinearLayout.VERTICAL);
        settingsRoot.setBackgroundColor(pageBackground());

        settingsToolbar = new LinearLayout(this);
        settingsToolbar.setGravity(Gravity.CENTER_VERTICAL);
        settingsToolbar.setMinimumHeight(dp(56));
        settingsToolbar.setBackgroundColor(pageBackground());

        settingsBackButton = new Button(this);
        settingsBackButton.setText("‹");
        settingsBackButton.setTextSize(27);
        settingsBackButton.setAllCaps(false);
        settingsBackButton.setMinHeight(dp(48));
        settingsBackButton.setMinimumHeight(dp(48));
        settingsBackButton.setContentDescription("Navigate back");
        styleSettingsButton(settingsBackButton, false, 14);
        settingsBackButton.setOnClickListener(view -> navigateBack());
        settingsToolbar.addView(settingsBackButton,
                new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView brand = text("soulkeys", 16, accentColor());
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        brandParams.leftMargin = dp(10);
        settingsToolbar.addView(brand, brandParams);

        TextView tag = text("SETTINGS", 10, mutedColor());
        tag.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        settingsToolbar.addView(tag);
        settingsRoot.addView(settingsToolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        settingsScrollView = new ScrollView(this);
        settingsScrollView.setFillViewport(true);
        settingsScrollView.setClipToPadding(false);
        settingsScrollView.setVerticalScrollBarEnabled(false);
        settingsScrollView.setBackgroundColor(pageBackground());
        settingsPageContainer = new FrameLayout(this);
        settingsPageContainer.setBackgroundColor(pageBackground());
        settingsPageTransition = createSettingsLayoutTransition();
        settingsPageContainer.setLayoutTransition(settingsPageTransition);
        settingsScrollView.addView(settingsPageContainer, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        settingsScrollView.setOnScrollChangeListener((View view, int scrollX, int scrollY,
                int oldScrollX, int oldScrollY) -> updateHomeSignalAnimation());
        settingsRoot.addView(settingsScrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));
        settingsRoot.setOnApplyWindowInsetsListener((view, insets) -> {
            int[] bars = SoulKeysWindow.systemBarInsets(insets);
            settingsToolbar.setPadding(dp(16) + bars[0], bars[1],
                    dp(16) + bars[2], dp(4));
            int topInset = PAGE_HOME.equals(currentPage) ? bars[1] : 0;
            settingsScrollView.setPadding(dp(16) + bars[0], dp(12) + topInset,
                    dp(16) + bars[2], dp(18) + bars[3]);
            return insets;
        });
        settingsToolbar.setVisibility(View.GONE);
        settingsRoot.setFocusableInTouchMode(true);
        setContentView(settingsRoot);
    }

    boolean settingsAnimationsEnabled() {
        return prefs == null || !prefs.getBoolean("soulkeys_reduce_motion", false);
    }

    private LayoutTransition createSettingsLayoutTransition() {
        LayoutTransition transition = new LayoutTransition();
        configureSettingsLayoutTransition(transition);
        return transition;
    }

    private void configureSettingsLayoutTransition(LayoutTransition transition) {
        boolean enabled = settingsAnimationsEnabled();
        int appearing = enabled ? 190 : 0;
        int disappearing = enabled ? 150 : 0;
        int resizing = enabled ? 230 : 0;
        transition.setDuration(LayoutTransition.APPEARING, appearing);
        transition.setDuration(LayoutTransition.DISAPPEARING, disappearing);
        transition.setDuration(LayoutTransition.CHANGE_APPEARING, resizing);
        transition.setDuration(LayoutTransition.CHANGE_DISAPPEARING, resizing);
        transition.setDuration(LayoutTransition.CHANGING, resizing);
        DecelerateInterpolator easing = new DecelerateInterpolator();
        transition.setInterpolator(LayoutTransition.APPEARING, easing);
        transition.setInterpolator(LayoutTransition.DISAPPEARING, easing);
        transition.setInterpolator(LayoutTransition.CHANGE_APPEARING, easing);
        transition.setInterpolator(LayoutTransition.CHANGE_DISAPPEARING, easing);
        transition.setInterpolator(LayoutTransition.CHANGING, easing);
    }

    private void updateSettingsLayoutTransition() {
        if (settingsPageTransition != null) {
            configureSettingsLayoutTransition(settingsPageTransition);
        }
    }

    private void setSettingsToolbarVisible(boolean visible) {
        settingsToolbar.animate().cancel();
        if (!settingsAnimationsEnabled()) {
            settingsToolbar.setVisibility(visible ? View.VISIBLE : View.GONE);
            settingsToolbar.setAlpha(1.0f);
            settingsToolbar.setTranslationY(0.0f);
            return;
        }
        if (visible) {
            if (settingsToolbar.getVisibility() != View.VISIBLE) {
                settingsToolbar.setVisibility(View.VISIBLE);
                settingsToolbar.setAlpha(0.0f);
                settingsToolbar.setTranslationY(-dp(7));
            }
            settingsToolbar.animate().alpha(1.0f).translationY(0.0f)
                    .setDuration(210L).setInterpolator(new DecelerateInterpolator())
                    .start();
        } else if (settingsToolbar.getVisibility() == View.VISIBLE) {
            settingsToolbar.animate().alpha(0.0f).translationY(-dp(7))
                    .setDuration(160L).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        if (PAGE_HOME.equals(currentPage)) {
                            settingsToolbar.setVisibility(View.GONE);
                            settingsToolbar.setTranslationY(0.0f);
                            settingsToolbar.setAlpha(1.0f);
                        }
                    }).start();
        }
    }

    private void updateHomeSignalAnimation() {
        if (homeSignalView == null) return;
        boolean visible = homeSignalView.isShown()
                && homeSignalView.getGlobalVisibleRect(homeSignalVisibleRect);
        homeSignalView.setActive(visible);
    }

    private void deactivateActiveSettingsPage() {
        if (motionPreview != null) {
            motionPreview.stop();
            motionPreview = null;
        }
        if (homeSignalView != null) {
            homeSignalView.setActive(false);
            homeSignalView = null;
        }
        themePreviewView = null;
    }

    private void removeCachedSettingsPage(String page) {
        SettingsPageEntry removed = settingsPageCache.remove(page);
        if (removed != null && removed.root.getParent() == settingsPageContainer) {
            removed.root.animate().cancel();
            settingsPageContainer.removeView(removed.root);
        }
    }

    private void trimSettingsPageCache(String keepPage) {
        while (settingsPageCache.size() > MAX_CACHED_SETTINGS_PAGES) {
            String oldestPage = null;
            for (String cachedPage : settingsPageCache.keySet()) {
                if (!cachedPage.equals(keepPage)) {
                    oldestPage = cachedPage;
                    break;
                }
            }
            if (oldestPage == null) return;
            removeCachedSettingsPage(oldestPage);
        }
    }

    private void restoreSettingsScroll(final SettingsPageEntry entry, final int scrollY) {
        entry.root.post(() -> {
            int childCount = settingsPageContainer.getChildCount();
            if (activeSettingsPageEntry == entry && childCount > 0
                    && entry.root.getVisibility() == View.VISIBLE
                    && settingsPageContainer.getChildAt(childCount - 1) == entry.root) {
                settingsScrollView.scrollTo(0, Math.max(0, scrollY));
                pageScrollPositions.put(entry.page, settingsScrollView.getScrollY());
                updateHomeSignalAnimation();
            }
        });
    }

    private void showSettingsPage(SettingsPageEntry entry,
            SettingsPageEntry previousEntry, int restoreScrollY) {
        View pageRoot = entry.root;
        if (pageRoot.getParent() == null) {
            settingsPageContainer.addView(pageRoot, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        }
        pageRoot.animate().cancel();
        pageRoot.setVisibility(View.VISIBLE);
        settingsPageContainer.bringChildToFront(pageRoot);

        boolean animate = previousEntry != null && previousEntry != entry
                && !isFinishing() && settingsAnimationsEnabled();
        if (animate) {
            pageRoot.setAlpha(0.0f);
            pageRoot.setTranslationY(dp(8));
            pageRoot.animate().alpha(1.0f).translationY(0.0f)
                    .setDuration(225L).setInterpolator(new DecelerateInterpolator())
                    .start();

            View previousRoot = previousEntry.root;
            if (previousRoot != pageRoot && previousRoot.getParent() == settingsPageContainer) {
                previousRoot.animate().cancel();
                previousRoot.animate().alpha(0.0f).translationY(-dp(5))
                        .setDuration(145L).setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            if (activeSettingsPageEntry != previousEntry) {
                                previousRoot.setVisibility(View.GONE);
                                previousRoot.setAlpha(1.0f);
                                previousRoot.setTranslationY(0.0f);
                                if (!settingsPageCache.containsValue(previousEntry)
                                        && previousRoot.getParent() == settingsPageContainer) {
                                    settingsPageContainer.removeView(previousRoot);
                                }
                            }
                        }).start();
            }
        } else {
            pageRoot.setAlpha(1.0f);
            pageRoot.setTranslationY(0.0f);
            if (previousEntry != null && previousEntry != entry
                    && previousEntry.root.getParent() == settingsPageContainer) {
                previousEntry.root.animate().cancel();
                previousEntry.root.setVisibility(View.GONE);
                previousEntry.root.setAlpha(1.0f);
                previousEntry.root.setTranslationY(0.0f);
                if (!settingsPageCache.containsValue(previousEntry)) {
                    settingsPageContainer.removeView(previousEntry.root);
                }
            }
        }

        settingsRoot.setBackgroundColor(pageBackground());
        settingsRoot.requestApplyInsets();
        restoreSettingsScroll(entry, restoreScrollY);
    }

    private boolean activateCachedSettingsPage(String page,
            SettingsPageEntry entry, int restoreScrollY) {
        if (entry == null || entry.preferenceRevision != settingsPreferenceRevision) {
            return false;
        }
        SettingsPageEntry previousEntry = activeSettingsPageEntry;
        deactivateActiveSettingsPage();
        if (PAGE_SOUND.equals(page) && !PAGE_SOUND.equals(currentPage)) {
            soundFilter = soundCategoryForPack(
                    prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        }
        currentPage = page;
        motionPreview = entry.motionPreview;
        homeSignalView = entry.homeSignalView;
        themePreviewView = entry.themePreviewView;
        if (PAGE_SOUND.equals(page) && previewSounds == null) {
            previewSounds = new SoulKeysSoundManager(this);
            previewSounds.configure(prefs);
        }
        setSettingsToolbarVisible(!PAGE_HOME.equals(page));
        settingsToolbar.setBackgroundColor(pageBackground());
        settingsScrollView.setBackgroundColor(pageBackground());
        settingsPageContainer.setBackgroundColor(pageBackground());
        activeSettingsPageEntry = entry;
        showSettingsPage(entry, previousEntry, restoreScrollY);
        if (motionPreview != null) motionPreview.resume();
        trimSettingsPageCache(page);
        return true;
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

    private void renderPage(String requestedPage, boolean recordHistory) {
        boolean knownPage = PAGE_HOME.equals(requestedPage) || PAGE_KEYBOARD.equals(requestedPage)
                || PAGE_APPEARANCE.equals(requestedPage)
                || PAGE_APPEARANCE_COLORS.equals(requestedPage)
                || PAGE_APPEARANCE_KEYS.equals(requestedPage)
                || PAGE_APPEARANCE_LABELS.equals(requestedPage)
                || PAGE_APPEARANCE_HINTS.equals(requestedPage)
                || PAGE_MOTION.equals(requestedPage)
                || PAGE_MOTION_SHIFT.equals(requestedPage) || PAGE_MOTION_FN.equals(requestedPage)
                || PAGE_MOTION_PRESS.equals(requestedPage) || PAGE_MOTION_POPUP.equals(requestedPage)
                || PAGE_SOUND.equals(requestedPage) || PAGE_FEEDBACK.equals(requestedPage)
                || PAGE_PROFILES.equals(requestedPage) || PAGE_PRODUCTIVITY.equals(requestedPage)
                || PAGE_SYSTEM.equals(requestedPage) || PAGE_ACCESSIBILITY.equals(requestedPage)
                || PAGE_SEARCH.equals(requestedPage) || PAGE_READLINE.equals(requestedPage)
                || PAGE_EMACS.equals(requestedPage) || PAGE_VIM.equals(requestedPage)
                || guidePages.isGuideSubPage(requestedPage);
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
        final int restoreScrollY = samePage ? currentScrollY
                : (pageScrollPositions.containsKey(page) ? pageScrollPositions.get(page) : 0);
        if (!samePage) {
            SettingsPageEntry cachedEntry = settingsPageCache.get(page);
            if (cachedEntry != null) {
                if (activateCachedSettingsPage(page, cachedEntry, restoreScrollY)) return;
                removeCachedSettingsPage(page);
            }
        }
        SettingsPageEntry previousEntry = activeSettingsPageEntry;
        deactivateActiveSettingsPage();

        boolean enteringSound = PAGE_SOUND.equals(page) && !PAGE_SOUND.equals(currentPage);
        if (enteringSound) {
            soundFilter = soundCategoryForPack(
                    prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        }
        if (PAGE_SOUND.equals(page) && previewSounds == null) {
            previewSounds = new SoulKeysSoundManager(this);
            previewSounds.configure(prefs);
        }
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

        if (PAGE_READLINE.equals(page)) {
            guidePages.buildReadlineGuide(root);
        } else if (PAGE_EMACS.equals(page)) {
            guidePages.buildEmacsGuide(root);
        } else if (guidePages.isEmacsChapterPage(page)) {
            guidePages.buildGuideChapter(root, true, page.substring(PAGE_EMACS_CHAPTER_PREFIX.length()));
        } else if (guidePages.isReadlineChapterPage(page)) {
            guidePages.buildGuideChapter(root, false, page.substring(PAGE_READLINE_CHAPTER_PREFIX.length()));
        } else if (guidePages.isEmacsLessonPage(page)) {
            guidePages.buildGuideLesson(root, true, guidePages.guideLessonCategory(page), guidePages.guideLessonCommand(page));
        } else if (guidePages.isReadlineLessonPage(page)) {
            guidePages.buildGuideLesson(root, false, guidePages.guideLessonCategory(page), guidePages.guideLessonCommand(page));
        } else if (PAGE_VIM.equals(page)) {
            guidePages.buildVimGuide(root);
        } else if (PAGE_KEYBOARD.equals(page)) {
            buildKeyboard(root);
        } else if (PAGE_APPEARANCE.equals(page)) {
            buildAppearance(root);
        } else if (PAGE_APPEARANCE_COLORS.equals(page)
                || PAGE_APPEARANCE_KEYS.equals(page)
                || PAGE_APPEARANCE_LABELS.equals(page)
                || PAGE_APPEARANCE_HINTS.equals(page)) {
            buildAppearanceDetail(root, page);
        } else if (PAGE_MOTION.equals(page)) {
            buildMotion(root);
        } else if (PAGE_MOTION_SHIFT.equals(page) || PAGE_MOTION_FN.equals(page)
                || PAGE_MOTION_PRESS.equals(page) || PAGE_MOTION_POPUP.equals(page)) {
            buildMotionDetail(root, page);
        } else if (PAGE_SOUND.equals(page)) {
            buildSound(root);
        } else if (PAGE_FEEDBACK.equals(page)) {
            buildFeedback(root);
        } else if (PAGE_PROFILES.equals(page)) {
            buildProfiles(root);
        } else if (PAGE_PRODUCTIVITY.equals(page)) {
            buildProductivity(root);
        } else if (PAGE_SYSTEM.equals(page)) {
            buildSystem(root);
        } else if (PAGE_ACCESSIBILITY.equals(page)) {
            buildAccessibility(root);
        } else if (PAGE_SEARCH.equals(page)) {
            buildSearch(root);
        } else {
            currentPage = PAGE_HOME;
            buildHome(root);
        }

        SettingsPageEntry entry = new SettingsPageEntry(page, root,
                settingsPreferenceRevision, motionPreview, homeSignalView, themePreviewView);
        settingsPageCache.put(page, entry);
        activeSettingsPageEntry = entry;
        showSettingsPage(entry, previousEntry, restoreScrollY);
        if (motionPreview != null) motionPreview.resume();
        trimSettingsPageCache(page);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(prefs);
        SoulKeysPreviewSettings.sanitizePreferences(prefs);
        SoulKeysKeyboardSettings.sanitizePreferences(prefs);
        prefs.registerOnSharedPreferenceChangeListener(settingsPreferenceChangeListener);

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
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(settingsPreferenceChangeListener);
        }
        settingsPageCache.clear();
        activeSettingsPageEntry = null;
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
