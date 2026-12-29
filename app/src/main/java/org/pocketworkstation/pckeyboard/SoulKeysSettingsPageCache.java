package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.FrameLayout;

import java.util.LinkedHashMap;

/** Owns cached Settings page views and their lifecycle. */
final class SoulKeysSettingsPageCache {
    private static final int MAX_CACHED_SETTINGS_PAGES = 6;

    private static final class Entry {
        final String page;
        final View root;
        final long preferenceRevision;
        final SoulKeysMotionDemoView motionPreview;
        final SoulKeysControlDeckView homeSignalView;
        final SoulKeysThemePreviewView themePreviewView;
        final View pinnedPreview;

        Entry(String page, View root, long preferenceRevision,
                SoulKeysMotionDemoView motionPreview,
                SoulKeysControlDeckView homeSignalView,
                SoulKeysThemePreviewView themePreviewView,
                View pinnedPreview) {
            this.page = page;
            this.root = root;
            this.preferenceRevision = preferenceRevision;
            this.motionPreview = motionPreview;
            this.homeSignalView = homeSignalView;
            this.themePreviewView = themePreviewView;
            this.pinnedPreview = pinnedPreview;
        }
    }

    private final SoulKeysSettingsActivity host;
    private final LinkedHashMap<String, Entry> pages =
            new LinkedHashMap<String, Entry>(8, 0.75f, true);
    private Entry active;
    private long settingsPreferenceRevision;

    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener;

    SoulKeysSettingsPageCache(SoulKeysSettingsActivity host) {
        this.host = host;
        this.preferenceListener = (preferences, key) -> onPreferenceChanged(key);
    }

    private void onPreferenceChanged(String key) {
        if (key != null && key.startsWith("soulkeys_guide_practice_v1_")) return;
        settingsPreferenceRevision++;
    }

    void register(SharedPreferences preferences) {
        if (preferences != null) preferences.registerOnSharedPreferenceChangeListener(preferenceListener);
    }

    void unregister(SharedPreferences preferences) {
        if (preferences != null) preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener);
    }

    void deactivate() {
        if (host.motionPreview != null) {
            host.motionPreview.stop();
            host.motionPreview = null;
        }
        if (host.homeSignalView != null) {
            host.homeSignalView.setActive(false);
            host.homeSignalView = null;
        }
        host.themePreviewView = null;
        host.showPinnedPagePreview(null);
    }

    boolean activate(String page, int restoreScrollY) {
        Entry target = pages.get(page);
        if (target == null) return false;
        if (target.preferenceRevision != settingsPreferenceRevision) {
            removePage(page);
            return false;
        }

        deactivate();
        host.currentPage = page;
        host.motionPreview = target.motionPreview;
        host.homeSignalView = target.homeSignalView;
        host.themePreviewView = target.themePreviewView;
        host.setSettingsToolbarVisible(!SoulKeysSettingsActivity.PAGE_HOME.equals(page));
        updateBackgrounds();
        active = target;
        show(target, restoreScrollY);
        if (host.motionPreview != null) host.motionPreview.resume();
        trim(page);
        return true;
    }

    void install(String page, View root, int restoreScrollY) {
        Entry entry = new Entry(page, root, settingsPreferenceRevision,
                host.motionPreview, host.homeSignalView, host.themePreviewView,
                host.takePendingPagePreview());
        Entry replaced = pages.put(page, entry);
        if (replaced != null && replaced.root != root) {
            removeRoot(replaced.root);
        }
        active = entry;
        show(entry, restoreScrollY);
        if (host.motionPreview != null) host.motionPreview.resume();
        trim(page);
    }

    private void updateBackgrounds() {
        host.settingsToolbar.setBackgroundColor(host.pageBackground());
        host.settingsPreviewContainer.setBackgroundColor(host.pageBackground());
        host.settingsScrollView.setBackgroundColor(host.pageBackground());
        host.settingsPageContainer.setBackgroundColor(host.pageBackground());
        host.settingsRoot.setBackgroundColor(host.pageBackground());
    }

    private void show(Entry entry, int restoreScrollY) {
        for (Entry cached : pages.values()) {
            if (cached != entry) {
                cached.root.setAlpha(1.0f);
                cached.root.setTranslationY(0.0f);
                cached.root.setVisibility(View.GONE);
            }
        }

        View pageRoot = entry.root;
        if (pageRoot.getParent() != host.settingsPageContainer) {
            if (pageRoot.getParent() instanceof ViewGroup) {
                ((ViewGroup) pageRoot.getParent()).removeView(pageRoot);
            }
            host.settingsPageContainer.addView(pageRoot, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        }
        host.settingsScrollView.setVisibility(View.VISIBLE);
        host.settingsPageContainer.setVisibility(View.VISIBLE);
        pageRoot.setAlpha(1.0f);
        pageRoot.setTranslationY(0.0f);
        pageRoot.setVisibility(View.VISIBLE);
        host.settingsPageContainer.bringChildToFront(pageRoot);
        host.showPinnedPagePreview(entry.pinnedPreview);
        host.settingsPageContainer.requestLayout();
        host.settingsScrollView.requestLayout();

        host.settingsScrollView.scrollTo(0, Math.max(0, restoreScrollY));
        host.settingsRoot.requestApplyInsets();
        restoreScroll(entry, restoreScrollY);
    }

    private void restoreScroll(final Entry entry, final int scrollY) {
        entry.root.post(() -> {
            int count = host.settingsPageContainer.getChildCount();
            if (active == entry && count > 0
                    && entry.root.getVisibility() == View.VISIBLE
                    && host.settingsPageContainer.getChildAt(count - 1) == entry.root) {
                host.settingsScrollView.scrollTo(0, Math.max(0, scrollY));
                host.pageScrollPositions.put(entry.page, host.settingsScrollView.getScrollY());
                host.updateHomeSignalAnimation();
            }
        });
    }

    private void removePage(String page) {
        Entry removed = pages.remove(page);
        if (removed != null) {
            removeRoot(removed.root);
            if (active == removed) active = null;
        }
    }

    private void removeRoot(View root) {
        if (root.getParent() == host.settingsPageContainer) {
            host.settingsPageContainer.removeView(root);
        }
    }

    private void trim(String keepPage) {
        while (pages.size() > MAX_CACHED_SETTINGS_PAGES) {
            String oldest = null;
            for (String page : pages.keySet()) {
                if (!page.equals(keepPage)) {
                    oldest = page;
                    break;
                }
            }
            if (oldest == null) return;
            removePage(oldest);
        }
    }

    void clear() {
        deactivate();
        pages.clear();
        active = null;
    }
}
