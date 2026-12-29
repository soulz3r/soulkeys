package org.pocketworkstation.pckeyboard;

import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** Horizontally scrollable filter choices used by settings subpages. */
final class SoulKeysSettingsFilterChips {
    private SoulKeysSettingsFilterChips() { }

    static void add(SoulKeysSettingsActivity host, LinearLayout parent, String[] values,
            String selected, SoulKeysSettingsActivity.FilterAction action) {
        HorizontalScrollView scroll = new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(host);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String value : values) {
            Button chip = new Button(host);
            boolean active = value.equals(selected);
            chip.setText(value);
            chip.setAllCaps(false);
            chip.setTextSize(host.sp(12));
            chip.setMaxLines(1);
            chip.setHorizontallyScrolling(false);
            chip.setMinHeight(host.dp(48));
            chip.setMinimumHeight(host.dp(48));
            chip.setPadding(host.dp(14), 0, host.dp(14), 0);
            host.styleSettingsButton(chip, active, 20);
            chip.setOnClickListener(view -> action.choose(value));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, host.dp(48));
            params.rightMargin = host.dp(6);
            chips.addView(chip, params);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(52));
        scrollParams.topMargin = host.dp(8);
        parent.addView(scroll, scrollParams);
    }
}
