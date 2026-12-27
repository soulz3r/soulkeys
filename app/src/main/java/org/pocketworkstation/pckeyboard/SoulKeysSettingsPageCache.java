package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;
import android.view.View;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;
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

        Entry(String page, View root, long preferenceRevision,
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
        if ("soulkeys_reduce_motion".equals(key)) {
            host.updateSettingsPageTransition();
        }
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
    }

    boolean activate(String page, int restoreScrollY) {
        Entry target = pages.get(page);
        if (target == null) return false;
        if (target.preferenceRevision != settingsPreferenceRevision) {
            removePage(page);
            return false;
        }

        Entry previous = active;
        deactivate();
        host.currentPage = page;
        host.motionPreview = target.motionPreview;
        host.homeSignalView = target.homeSignalView;
        host.themePreviewView = target.themePreviewView;
        host.setSettingsToolbarVisible(!SoulKeysSettingsActivity.PAGE_HOME.equals(page));
        updateBackgrounds();
        active = target;
        show(target, previous, restoreScrollY);
        if (host.motionPreview != null) host.motionPreview.resume();
        trim(page);
        return true;
    }

    void install(String page, View root, int restoreScrollY) {
        Entry previous = active;
        Entry entry = new Entry(page, root, settingsPreferenceRevision,
                host.motionPreview, host.homeSignalView, host.themePreviewView);
        pages.put(page, entry);
        active = entry;
        show(entry, previous, restoreScrollY);
        if (host.motionPreview != null) host.motionPreview.resume();
        trim(page);
    }

    private void updateBackgrounds() {
        host.settingsToolbar.setBackgroundColor(host.pageBackground());
        host.settingsScrollView.setBackgroundColor(host.pageBackground());
        host.settingsPageContainer.setBackgroundColor(host.pageBackground());
        host.settingsRoot.setBackgroundColor(host.pageBackground());
    }

    private void show(Entry entry, Entry previous, int restoreScrollY) {
        View pageRoot = entry.root;
        if (pageRoot.getParent() == null) {
            host.settingsPageContainer.addView(pageRoot, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        }
        pageRoot.animate().cancel();
        pageRoot.setVisibility(View.VISIBLE);
        host.settingsPageContainer.bringChildToFront(pageRoot);

        boolean animate = previous != null && previous != entry
                && !host.isFinishing() && host.settingsAnimationsEnabled();
        if (animate) {
            pageRoot.setAlpha(0.0f);
            pageRoot.setTranslationY(host.dp(8));
            pageRoot.animate().alpha(1.0f).translationY(0.0f)
                    .setDuration(225L).setInterpolator(new DecelerateInterpolator())
                    .start();

            View previousRoot = previous.root;
            if (previousRoot != pageRoot && previousRoot.getParent() == host.settingsPageContainer) {
                previousRoot.animate().cancel();
                previousRoot.animate().alpha(0.0f).translationY(-host.dp(5))
                        .setDuration(145L).setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            if (active != previous) {
                                previousRoot.setVisibility(View.GONE);
                                previousRoot.setAlpha(1.0f);
                                previousRoot.setTranslationY(0.0f);
                                if (!pages.containsValue(previous)
                                        && previousRoot.getParent() == host.settingsPageContainer) {
                                    host.settingsPageContainer.removeView(previousRoot);
                                }
                            }
                        }).start();
            }
        } else {
            pageRoot.setAlpha(1.0f);
            pageRoot.setTranslationY(0.0f);
            if (previous != null && previous != entry
                    && previous.root.getParent() == host.settingsPageContainer) {
                previous.root.animate().cancel();
                previous.root.setVisibility(View.GONE);
                previous.root.setAlpha(1.0f);
                previous.root.setTranslationY(0.0f);
                if (!pages.containsValue(previous)) {
                    host.settingsPageContainer.removeView(previous.root);
                }
            }
        }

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
        if (removed != null && removed.root.getParent() == host.settingsPageContainer) {
            removed.root.animate().cancel();
            host.settingsPageContainer.removeView(removed.root);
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
        for (Entry entry : pages.values()) {
            entry.root.animate().cancel();
        }
        pages.clear();
        active = null;
    }
}
