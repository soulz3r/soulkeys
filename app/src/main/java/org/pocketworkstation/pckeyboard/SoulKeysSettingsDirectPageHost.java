package org.pocketworkstation.pckeyboard;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Hosts the complex Appearance editors outside the generic cached-page frame. */
final class SoulKeysSettingsDirectPageHost {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsDirectPageHost(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void restorePageContainer() {
        if (host.directAppearanceEditorRoot != null) {
            if (host.directAppearanceEditorRoot.getParent() == host.settingsScrollView) {
                host.settingsScrollView.removeView(host.directAppearanceEditorRoot);
            }
            host.directAppearanceEditorRoot = null;
        }
        if (host.settingsPageContainer != null
                && host.settingsPageContainer.getParent() != host.settingsScrollView) {
            if (host.settingsPageContainer.getParent() instanceof ViewGroup) {
                ((ViewGroup) host.settingsPageContainer.getParent())
                        .removeView(host.settingsPageContainer);
            }
            host.settingsScrollView.removeAllViews();
            host.settingsScrollView.addView(host.settingsPageContainer,
                    new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT,
                            ScrollView.LayoutParams.WRAP_CONTENT));
        }
    }

    void show(String page, LinearLayout root, int restoreScrollY) {
        host.settingsPageContainer.setVisibility(View.GONE);
        if (host.settingsPageContainer.getParent() == host.settingsScrollView) {
            host.settingsScrollView.removeView(host.settingsPageContainer);
        }
        host.settingsScrollView.removeAllViews();
        host.settingsScrollView.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        host.directAppearanceEditorRoot = root;
        root.setVisibility(View.VISIBLE);
        root.setAlpha(1.0f);
        root.setTranslationY(0.0f);
        host.settingsScrollView.setVisibility(View.VISIBLE);
        host.settingsScrollView.requestLayout();
        host.settingsScrollView.scrollTo(0, Math.max(0, restoreScrollY));
        host.settingsRoot.requestApplyInsets();
        host.appearanceLayoutAudit.auditAppearanceEditorLayout(page, root);
    }
}
