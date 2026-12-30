package org.pocketworkstation.pckeyboard;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

/** Verifies editor controls while treating keyboard and keypress previews as optional. */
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
                String normalized = value.toString().toLowerCase(java.util.Locale.ROOT);
                if (normalized.contains("preview unavailable")) metrics[9] = 1;
            }
        }
        if (view instanceof Button || view instanceof EditText || view instanceof SeekBar
                || view instanceof CompoundButton || view instanceof Spinner) {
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
        auditAppearanceEditorLayout(page, root, 0);
    }

    private void auditAppearanceEditorLayout(
            final String page, final LinearLayout root, final int layoutPass) {
        final String expectedTitle =
                SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES.equals(page)
                        ? "Key classes" : "Individual keys";
        root.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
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

                int[] metrics = new int[10];
                collectAppearanceEditorLayout(root, expectedTitle, metrics);
                boolean controlsBuilt = metrics[1] > 0 && metrics[3] == 1;
                boolean themePreviewAvailable = metrics[2] == 1
                        && metrics[4] > 0 && metrics[5] > 0;
                boolean keypressPreviewAvailable = metrics[6] == 1
                        && metrics[7] > 0 && metrics[8] > 0;

                if (controlsBuilt && layoutPass == 0
                        && (!themePreviewAvailable || !keypressPreviewAvailable)) {
                    // A delayed second pass distinguishes a missing preview from
                    // a view that has not received its final measured bounds yet.
                    root.post(() -> {
                        root.requestLayout();
                        auditAppearanceEditorLayout(page, root, 1);
                    });
                    return;
                }

                String diagnostic = "root=" + root.getWidth() + "x" + root.getHeight()
                        + ", viewport=" + (host.settingsScrollView == null ? "missing"
                                : host.settingsScrollView.getWidth() + "x"
                                        + host.settingsScrollView.getHeight())
                        + ", text=" + metrics[0] + ", controls=" + metrics[1]
                        + ", themePreview=" + metrics[2] + " (" + metrics[4] + "x"
                                        + metrics[5] + ")"
                        + ", keypressPreview=" + metrics[6] + " (" + metrics[7] + "x"
                                        + metrics[8] + ")"
                        + ", titleFound=" + (metrics[3] == 1);

                if (controlsBuilt) {
                    Log.i(SoulKeysSettingsActivity.TAG,
                            "Appearance editor controls OK page=" + page + " " + diagnostic);
                    if ((!themePreviewAvailable || !keypressPreviewAvailable)
                            && metrics[9] == 0) {
                        StringBuilder unavailable = new StringBuilder();
                        if (!themePreviewAvailable) unavailable.append("Keyboard layout preview");
                        if (!keypressPreviewAvailable) {
                            if (unavailable.length() > 0) unavailable.append(" and ");
                            unavailable.append("keypress preview");
                        }
                        unavailable.append(" is unavailable. The editor controls remain usable.");
                        Log.w(SoulKeysSettingsActivity.TAG,
                                "Appearance editor preview unavailable page=" + page
                                        + " " + diagnostic);
                        addAuditBanner(root, page, "Preview unavailable",
                                unavailable.toString(), diagnostic);
                    } else if (!themePreviewAvailable || !keypressPreviewAvailable) {
                        Log.w(SoulKeysSettingsActivity.TAG,
                                "Appearance editor preview unavailable page=" + page
                                        + " " + diagnostic);
                    }
                    return;
                }

                Log.e(SoulKeysSettingsActivity.TAG,
                        "Appearance editor layout incomplete page=" + page + " " + diagnostic);
                addAuditBanner(root, page, "Appearance editor needs attention",
                        "The editor must attach its title and controls. Existing page content "
                                + "was kept; Retry rebuilds through the normal Settings route.",
                        diagnostic);
            }
        });
    }

    private void addAuditBanner(LinearLayout root, final String page,
            String heading, String message, String diagnostic) {
        LinearLayout banner = host.section(root, heading, message);
        banner.addView(host.text(diagnostic, 12, host.mutedColor()));
        banner.addView(host.action("Retry editor", true,
                view -> host.renderPage(page)), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
        root.addView(banner, 0);
        root.requestLayout();
    }
}
