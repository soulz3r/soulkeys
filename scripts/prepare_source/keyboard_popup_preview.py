"""Printable-key popup preview appearance, timing and placement."""

from .common import *


def prepare_keyboard_popup_preview(base_text: str) -> str:
    preview_time_anchor = "    protected int mPopupPreviewDisplayedY;"
    if base_text.count(preview_time_anchor) != 1:
        fail("Could not locate the preview timestamp field anchor")
    base_text = base_text.replace(
        preview_time_anchor,
        preview_time_anchor + "\n"
        "    private long mSoulKeysPreviewShownAt;",
    )

    dismiss_preview_anchor = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), delay);
            }
        }"""
    dismiss_preview_replacement = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                long elapsed = SystemClock.uptimeMillis() - mSoulKeysPreviewShownAt;
                SharedPreferences previewPrefs =
                        PreferenceManager.getDefaultSharedPreferences(getContext());
                long minimumVisible = Math.max(120L, Math.min(360L,
                        previewPrefs.getInt("soulkeys_preview_duration", 180)));
                long remaining = Math.max(0L, minimumVisible - elapsed);
                long hideDelay = Math.max(0L, Math.min(300L,
                        previewPrefs.getInt("soulkeys_preview_hide_delay", 0)));
                long maximumVisible = Math.max(200L, Math.min(2000L,
                        previewPrefs.getInt("soulkeys_preview_max_duration", 900)));
                boolean holdVisibleWhilePressed =
                        previewPrefs.getBoolean("soulkeys_preview_hold_visible", true);
                long maximumRemaining = holdVisibleWhilePressed
                        ? maximumVisible : Math.max(0L, maximumVisible - elapsed);
                removeMessages(MSG_DISMISS_PREVIEW);
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW),
                        Math.min(Math.max(delay + hideDelay, remaining), maximumRemaining));
            }
        }

        public void scheduleMaximumPreviewDismiss(long delay) {
            removeMessages(MSG_DISMISS_PREVIEW);
            sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), Math.max(0L, delay));
        }"""
    if base_text.count(dismiss_preview_anchor) != 1:
        fail("Could not locate the preview dismissal timer")
    base_text = base_text.replace(dismiss_preview_anchor, dismiss_preview_replacement)

    preview_typeface_anchor = "mPreviewText.setTypeface(mKeyTextStyle);"
    if base_text.count(preview_typeface_anchor) != 1:
        fail("Could not locate the preview typeface assignment")
    base_text = base_text.replace(
        preview_typeface_anchor,
        'mPreviewText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));\n'
        '        mPreviewText.setTextSize(Math.max(20, Math.min(34, soulPreviewPrefs.getInt("soulkeys_preview_size", 26))));',
    )
    # The pinned upstream showKey() method lives in LatinKeyboardBaseView.
    # Hide all non-printable previews before any label/icon rendering.
    preview_key_anchor = """        if (key == null)
            return;
        //Log.i(TAG, "showKey() for " + this);"""
    preview_key_replacement = """        if (key == null)
            return;
        SharedPreferences soulPreviewPrefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        if (!soulPreviewPrefs.getBoolean("soulkeys_preview_enabled", true)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        // Optional short text labels can be previewed; modifier and icon keys stay excluded.
        boolean allowSpecialPreview =
                soulPreviewPrefs.getBoolean("soulkeys_preview_special_keys", false);
        boolean validPreviewLabel = key.label != null && key.label.length() > 0
                && key.label.length() <= (allowSpecialPreview ? 8 : 1)
                && !key.label.toString().trim().isEmpty();
        boolean invalidPreviewCharacter = false;
        if (validPreviewLabel) {
            for (int i = 0; i < key.label.length(); i++) {
                if (Character.isISOControl(key.label.charAt(i))) invalidPreviewCharacter = true;
            }
        }
        if (key.modifier || key.icon != null || key.codes == null
                || key.codes.length == 0 || (!allowSpecialPreview && key.codes[0] <= 0)
                || !validPreviewLabel || invalidPreviewCharacter
                || (!allowSpecialPreview && key.label.length() != 1)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        if (!mPreviewPopup.isShowing()) {
            mSoulKeysPreviewShownAt = SystemClock.uptimeMillis();
        }
        //Log.i(TAG, "showKey() for " + this);"""
    if base_text.count(preview_key_anchor) != 1:
        fail("Could not locate the upstream showKey preview method in LatinKeyboardBaseView")
    base_text = base_text.replace(preview_key_anchor, preview_key_replacement)
    preview_style_anchor = "        mPreviewText.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),"
    if base_text.count(preview_style_anchor) != 1:
        fail("Could not locate the preview measurement point")
    preview_style = """        int fixedPreviewWidth = Math.max(0, Math.min(96,
                soulPreviewPrefs.getInt("soulkeys_preview_width", 0)));
        if (fixedPreviewWidth > 0) {
            int exactPreviewWidth = Math.round(fixedPreviewWidth * getResources().getDisplayMetrics().density);
            mPreviewText.setMinWidth(exactPreviewWidth);
            mPreviewText.setMaxWidth(exactPreviewWidth);
        } else {
            mPreviewText.setMinWidth(0);
            mPreviewText.setMaxWidth(Integer.MAX_VALUE);
        }
        String soulPreviewFont = soulPreviewPrefs.getString("soulkeys_preview_font", "system");
        String soulPreviewFamily = "monospace".equals(soulPreviewFont) ? "monospace"
                : ("serif".equals(soulPreviewFont) ? "serif" : "sans-serif");
        String soulPreviewWeight = soulPreviewPrefs.getString("soulkeys_preview_weight", "medium");
        int soulPreviewTypefaceStyle = "regular".equals(soulPreviewWeight)
                ? Typeface.NORMAL : Typeface.BOLD;
        mPreviewText.setTypeface(Typeface.create(soulPreviewFamily, soulPreviewTypefaceStyle));
        int soulPreviewTextSize = Math.max(20, Math.min(34,
                soulPreviewPrefs.getInt("soulkeys_preview_size", 26)));
        if (key.label.length() > 1) {
            soulPreviewTextSize = Math.max(12,
                    soulPreviewTextSize - (key.label.length() - 1) * 2);
        }
        mPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, soulPreviewTextSize);
        String soulPreviewTextColor = soulPreviewPrefs.getString("soulkeys_preview_text_color", "accent");
        String soulPreviewTheme = soulPreviewPrefs.getString("soulkeys_theme", "phosphor");
        int soulPreviewForeground = "key".equals(soulPreviewTextColor)
                ? SoulKeysTheme.text(soulPreviewTheme, mKeyTextColor)
                : SoulKeysTheme.accent(soulPreviewTheme);
        if ("custom".equals(soulPreviewTextColor)) {
            try {
                soulPreviewForeground = Color.parseColor(
                        soulPreviewPrefs.getString("soulkeys_preview_custom_text_color", "#B8E49B"));
            } catch (IllegalArgumentException ignored) { }
        }
        int soulPreviewOpacity = Math.max(20, Math.min(100,
                soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
        soulPreviewForeground = Color.argb(Math.round(soulPreviewOpacity * 2.55f),
                Color.red(soulPreviewForeground), Color.green(soulPreviewForeground),
                Color.blue(soulPreviewForeground));
        mPreviewText.setTextColor(soulPreviewForeground);
        float soulPreviewDensity = getResources().getDisplayMetrics().density;
        int soulPreviewPadding = Math.max(0, Math.min(16,
                soulPreviewPrefs.getInt("soulkeys_preview_padding", 5)));
        int soulPreviewPaddingPx = Math.round(soulPreviewPadding * soulPreviewDensity);
        mPreviewText.setPadding(soulPreviewPaddingPx, soulPreviewPaddingPx,
                soulPreviewPaddingPx, soulPreviewPaddingPx);
        String soulPreviewBackground = soulPreviewPrefs.getString("soulkeys_preview_background", "none");
        int soulPreviewShadow = Math.max(0, Math.min(12,
                soulPreviewPrefs.getInt("soulkeys_preview_shadow", 0)));
        if ("none".equals(soulPreviewBackground)) {
            if (soulPreviewShadow > 0) {
                android.graphics.drawable.GradientDrawable transparentSurface =
                        new android.graphics.drawable.GradientDrawable();
                transparentSurface.setColor(Color.TRANSPARENT);
                mPreviewText.setBackgroundDrawable(transparentSurface);
            } else {
                mPreviewText.setBackgroundDrawable(null);
            }
        } else {
            String soulPreviewBackgroundColor = soulPreviewPrefs.getString(
                    "soulkeys_preview_background_color", "surface");
            int soulPreviewFill = "accent".equals(soulPreviewBackgroundColor)
                    ? SoulKeysTheme.accent(soulPreviewTheme)
                    : ("key".equals(soulPreviewBackgroundColor)
                        ? SoulKeysTheme.pressedBackground(soulPreviewTheme)
                        : SoulKeysTheme.background(soulPreviewTheme));
            if ("custom".equals(soulPreviewBackgroundColor)) {
                try {
                    soulPreviewFill = Color.parseColor(soulPreviewPrefs.getString(
                            "soulkeys_preview_background_custom_color", "#202C24"));
                } catch (IllegalArgumentException ignored) { }
            }
            int soulPreviewBackgroundOpacity = Math.max(20, Math.min(100,
                    soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
            if ("translucent".equals(soulPreviewBackground)) {
                soulPreviewBackgroundOpacity = Math.min(soulPreviewBackgroundOpacity, 65);
            }
            soulPreviewFill = Color.argb(Math.round(soulPreviewBackgroundOpacity * 2.55f),
                    Color.red(soulPreviewFill), Color.green(soulPreviewFill),
                    Color.blue(soulPreviewFill));
            android.graphics.drawable.GradientDrawable soulPreviewSurface =
                    new android.graphics.drawable.GradientDrawable();
            soulPreviewSurface.setColor(soulPreviewFill);
            String soulPreviewShape = soulPreviewPrefs.getString("soulkeys_preview_shape", "rounded");
            float soulPreviewRadius = Math.max(0, Math.min(24,
                    soulPreviewPrefs.getInt("soulkeys_preview_radius", 8))) * soulPreviewDensity;
            if ("pill".equals(soulPreviewShape)) soulPreviewRadius = 36 * soulPreviewDensity;
            else if ("square".equals(soulPreviewShape)) soulPreviewRadius = 0;
            else if ("keycap".equals(soulPreviewShape)) soulPreviewRadius = 5 * soulPreviewDensity;
            soulPreviewSurface.setCornerRadius(soulPreviewRadius);
            int soulPreviewBorder = Math.max(0, Math.min(3,
                    soulPreviewPrefs.getInt("soulkeys_preview_border_width", 0)));
            if (soulPreviewBorder > 0) {
                soulPreviewSurface.setStroke(Math.max(1,
                        Math.round(soulPreviewBorder * soulPreviewDensity)),
                        SoulKeysPreviewSettings.borderColor(soulPreviewPrefs, soulPreviewTheme));
            }
            mPreviewText.setBackgroundDrawable(soulPreviewSurface);
        }
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mPreviewText.setElevation(soulPreviewShadow * soulPreviewDensity);
        }
        """ + preview_style_anchor
    base_text = base_text.replace(preview_style_anchor, preview_style)

    old_background = """        // Set the preview background state.
        // Retrieve and cache the popup keyboard if any.
        boolean hasPopup = (getLongPressKeyboard(key) != null);
        // Set background manually, the StateListDrawable doesn't work.
        mPreviewText.setBackgroundDrawable(getResources().getDrawable(hasPopup ? R.drawable.keyboard_key_feedback_more_background : R.drawable.keyboard_key_feedback_background));"""
    new_background = """        // The appearance is already supplied by the independent SoulKeys preview preferences."""
    if base_text.count(old_background) != 1:
        fail("LatinKeyboardBaseView preview-background anchor changed upstream")
    base_text = base_text.replace(old_background, new_background)

    popup_dimensions_anchor = """        int popupWidth = Math.max(mPreviewText.getMeasuredWidth(), key.width
                + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        final int popupHeight = mPreviewHeight;"""
    popup_dimensions_replacement = """        int popupWidth = fixedPreviewWidth > 0
                ? Math.round(fixedPreviewWidth * soulPreviewDensity)
                : Math.max(mPreviewText.getMeasuredWidth(), key.width
                        + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        final int popupHeight = Math.round(Math.max(32, Math.min(72,
                soulPreviewPrefs.getInt("soulkeys_preview_height", 44)))
                * soulPreviewDensity);"""
    if base_text.count(popup_dimensions_anchor) != 1:
        fail("Could not locate popup width and height calculation")
    base_text = base_text.replace(popup_dimensions_anchor, popup_dimensions_replacement)

    popup_position_anchor = """        int popupPreviewX = key.x - (popupWidth - key.width) / 2;
        int popupPreviewY = key.y - popupHeight + mPreviewOffset;"""
    popup_position_replacement = """        int popupPreviewX;
        int popupPreviewY;
        if ("centered".equals(soulPreviewPrefs.getString("soulkeys_preview_position", "above_key"))) {
            popupPreviewX = (getWidth() - popupWidth) / 2;
            popupPreviewY = -popupHeight + mPreviewOffset;
        } else {
            popupPreviewX = key.x - (popupWidth - key.width) / 2;
            popupPreviewY = key.y - popupHeight + mPreviewOffset;
        }"""
    if base_text.count(popup_position_anchor) != 1:
        fail("Could not locate popup position calculation")
    base_text = base_text.replace(popup_position_anchor, popup_position_replacement)

    popup_offset_anchor = """        popupPreviewX += mOffsetInWindow[0];
        popupPreviewY += mOffsetInWindow[1];"""
    popup_offset_replacement = """        popupPreviewX += mOffsetInWindow[0]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_x", 0))) * soulPreviewDensity);
        popupPreviewY += mOffsetInWindow[1]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_y", 0))) * soulPreviewDensity);
        int displayWidth = getResources().getDisplayMetrics().widthPixels;
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, displayWidth - popupWidth)));"""
    if base_text.count(popup_offset_anchor) != 1:
        fail("Could not locate popup window offset calculation")
    base_text = base_text.replace(popup_offset_anchor, popup_offset_replacement)

    popup_fallback_anchor = """        if (popupPreviewY + mWindowY < 0) {
            // If the key you're pressing is on the left side of the keyboard, show the popup on
            // the right, offset by enough to see at least one key to the left/right.
            if (key.x + key.width <= getWidth() / 2) {
                popupPreviewX += (int) (key.width * 2.5);
            } else {
                popupPreviewX -= (int) (key.width * 2.5);
            }
            popupPreviewY += popupHeight;
        }

        if (mPreviewPopup.isShowing()) {"""
    if base_text.count(popup_fallback_anchor) != 1:
        fail("Could not locate popup fallback for final screen-edge clamping")
    popup_fallback_replacement = popup_fallback_anchor.replace(
        "        if (mPreviewPopup.isShowing()) {",
        """        // Clamp after fallback placement so the final popup never crosses screen edges.
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, getWidth() - popupWidth)));
        int displayHeight = getResources().getDisplayMetrics().heightPixels;
        popupPreviewY = Math.max(-mWindowY, Math.min(popupPreviewY,
                displayHeight - popupHeight - mWindowY));

        if (mPreviewPopup.isShowing()) {""",
    )
    base_text = base_text.replace(popup_fallback_anchor, popup_fallback_replacement)

    # Animate the preview glyph itself so every popup motion style behaves consistently.
    # The motion helpers own popup entry, label handoff and delayed exit animation.
    return base_text
