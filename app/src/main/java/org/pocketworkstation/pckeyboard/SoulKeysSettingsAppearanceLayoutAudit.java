package org.pocketworkstation.pckeyboard;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Verifies that focused key-appearance editors attach visible controls and previews. */
final class SoulKeysSettingsAppearanceLayoutAudit {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsAppearanceLayoutAudit(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    boolean isAppearanceEditorPage(String page) {
        return SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES.equals(page)
                || SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL.equals(page);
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

    void auditAppearanceEditorLayout(final String page, final LinearLayout root) {
        final String expectedTitle =
                SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES.equals(page)
                        ? "Key classes" : "Individual keys";
        final ViewTreeObserver observer = root.getViewTreeObserver();
        observer.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                ViewTreeObserver currentObserver = root.getViewTreeObserver();
                if (currentObserver.isAlive()) {
                    currentObserver.removeOnGlobalLayoutListener(this);
                }
                if (!page.equals(host.currentPage)
                        || root.getParent() != host.settingsScrollView
                        || host.directAppearanceEditorRoot != root) {
                    return;
                }

                int[] metrics = new int[9];
                collectAppearanceEditorLayout(root, expectedTitle, metrics);
                boolean visible = root.getWidth() > 0 && root.getHeight() > 0
                        && host.settingsScrollView != null
                        && host.settingsScrollView.getHeight() > 0
                        && metrics[0] >= 8 && metrics[1] >= 6
                        && metrics[2] == 1 && metrics[3] == 1
                        && metrics[4] > 0 && metrics[5] > 0
                        && metrics[6] == 1 && metrics[7] > 0 && metrics[8] > 0;
                if (visible) {
                    Log.i(SoulKeysSettingsActivity.TAG, "Appearance editor layout OK page=" + page
                            + " root=" + root.getWidth() + "x" + root.getHeight()
                            + " text=" + metrics[0] + " controls=" + metrics[1]
                            + " keyboardPreview=" + metrics[4] + "x" + metrics[5]
                            + " keypressPreview=" + metrics[7] + "x" + metrics[8]);
                    return;
                }

                String diagnostic = "root=" + root.getWidth() + "x" + root.getHeight()
                        + ", viewport=" + (host.settingsScrollView == null ? "missing"
                                : host.settingsScrollView.getWidth() + "x"
                                        + host.settingsScrollView.getHeight())
                        + ", text=" + metrics[0] + ", controls=" + metrics[1]
                        + ", themePreview=" + metrics[2]
                        + ", keyboardPreview=" + metrics[4] + "x" + metrics[5]
                        + ", keypressPreview=" + metrics[6] + " (" + metrics[7] + "x"
                                        + metrics[8] + ")"
                        + ", titleFound=" + (metrics[3] == 1);
                Log.e(SoulKeysSettingsActivity.TAG,
                        "Appearance editor layout incomplete page=" + page + " " + diagnostic);

                if (host.motionPreview != null) {
                    host.motionPreview.stop();
                    host.motionPreview = null;
                }
                host.themePreviewView = null;
                root.removeAllViews();
                host.addPageHeader(root, "Appearance editor needs attention",
                        "SoulKeys detected that this editor did not attach its complete visible controls and keyboard preview.");
                LinearLayout details = host.section(root, "RENDER DIAGNOSTIC",
                        "This screen is intentionally showing the failure instead of leaving an empty page.");
                details.addView(host.text("Destination: " + page, 12, host.textColor()));
                details.addView(host.text(diagnostic, 12, host.mutedColor()));
                details.addView(host.action("Retry editor", true,
                        view -> host.renderPage(page)), new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
                root.setVisibility(View.VISIBLE);
                root.setAlpha(1.0f);
                root.setTranslationY(0.0f);
                if (host.settingsPageContainer != null) {
                    host.settingsPageContainer.requestLayout();
                }
                if (host.settingsScrollView != null) {
                    host.settingsScrollView.requestLayout();
                    host.settingsScrollView.scrollTo(0, 0);
                }
            }
        });
    }
}
