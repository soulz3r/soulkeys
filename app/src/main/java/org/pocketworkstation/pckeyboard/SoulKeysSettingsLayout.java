package org.pocketworkstation.pckeyboard;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class SoulKeysSettingsLayout {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsLayout(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void createSettingsLayout() {
        host.settingsRoot = new LinearLayout(host);
        host.settingsRoot.setOrientation(LinearLayout.VERTICAL);
        host.settingsRoot.setBackgroundColor(host.pageBackground());

        host.settingsToolbar = new LinearLayout(host);
        host.settingsToolbar.setGravity(Gravity.CENTER_VERTICAL);
        host.settingsToolbar.setMinimumHeight(host.dp(56));
        host.settingsToolbar.setBackgroundColor(host.pageBackground());

        host.settingsBackButton = new Button(host);
        host.settingsBackButton.setText("‹");
        host.settingsBackButton.setTextSize(host.sp(27));
        host.settingsBackButton.setAllCaps(false);
        host.settingsBackButton.setMinHeight(host.dp(48));
        host.settingsBackButton.setMinimumHeight(host.dp(48));
        host.settingsBackButton.setContentDescription("Navigate back");
        host.styleSettingsButton(host.settingsBackButton, false, 14);
        host.settingsBackButton.setOnClickListener(view -> host.navigateBack());
        host.settingsToolbar.addView(host.settingsBackButton,
                new LinearLayout.LayoutParams(host.dp(48), host.dp(48)));

        TextView brand = host.text("soulkeys", 16, host.accentColor());
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        brandParams.leftMargin = host.dp(10);
        host.settingsToolbar.addView(brand, brandParams);

        TextView tag = host.text("SETTINGS", 10, host.mutedColor());
        tag.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        host.settingsToolbar.addView(tag);
        host.settingsRoot.addView(host.settingsToolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        host.settingsPreviewContainer = new FrameLayout(host);
        host.settingsPreviewContainer.setBackgroundColor(host.pageBackground());
        host.settingsPreviewContainer.setClipChildren(false);
        host.settingsPreviewContainer.setClipToPadding(false);
        host.settingsPreviewContainer.setVisibility(View.GONE);
        host.settingsRoot.addView(host.settingsPreviewContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        host.settingsScrollView = new ScrollView(host);
        host.settingsScrollView.setFillViewport(true);
        host.settingsScrollView.setClipToPadding(false);
        host.settingsScrollView.setVerticalScrollBarEnabled(false);
        host.settingsScrollView.setBackgroundColor(host.pageBackground());
        host.settingsPageContainer = new FrameLayout(host);
        host.settingsPageContainer.setBackgroundColor(host.pageBackground());
        host.settingsScrollView.addView(host.settingsPageContainer, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        host.settingsScrollView.setOnScrollChangeListener((View view, int scrollX, int scrollY,
                int oldScrollX, int oldScrollY) -> host.updateHomeSignalAnimation());
        host.settingsRoot.addView(host.settingsScrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));
        host.settingsRoot.setOnApplyWindowInsetsListener((view, insets) -> {
            int[] bars = SoulKeysWindow.systemBarInsets(insets);
            host.settingsToolbar.setPadding(host.dp(16) + bars[0], bars[1],
                    host.dp(16) + bars[2], host.dp(4));
            host.settingsPreviewContainer.setPadding(host.dp(16) + bars[0], 0,
                    host.dp(16) + bars[2], 0);
            int topInset = SoulKeysSettingsActivity.PAGE_HOME.equals(host.currentPage) ? bars[1] : 0;
            host.settingsScrollView.setPadding(host.dp(16) + bars[0], host.dp(12) + topInset,
                    host.dp(16) + bars[2], host.dp(18) + bars[3]);
            return insets;
        });
        host.settingsToolbar.setVisibility(View.GONE);
        host.settingsRoot.setFocusableInTouchMode(true);
        host.setContentView(host.settingsRoot);
    }
}
