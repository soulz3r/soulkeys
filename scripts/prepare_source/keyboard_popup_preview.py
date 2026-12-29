"""Printable-key popup preview appearance, timing and placement."""

from .common import *


def prepare_keyboard_popup_preview(base_text: str) -> str:
    preview_time_anchor = "    protected int mPopupPreviewDisplayedY;"
    if base_text.count(preview_time_anchor) != 1:
        fail("Could not locate the preview timestamp field anchor")
    base_text = base_text.replace(
        preview_time_anchor,
        preview_time_anchor + "\n"
        "    private long mSoulKeysPreviewShownAt;\n"
        "    private long mSoulKeysPreviewDismissRequestedAt;",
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
                long minimumVisible = SoulKeysPreviewSettings.integer(
                        previewPrefs, "soulkeys_preview_duration");
                long remaining = Math.max(0L, minimumVisible - elapsed);
                long hideDelay = SoulKeysPreviewSettings.integer(
                        previewPrefs, "soulkeys_preview_hide_delay");
                long maximumVisible = SoulKeysPreviewSettings.integer(
                        previewPrefs, "soulkeys_preview_max_duration");
                boolean holdVisibleWhilePressed = SoulKeysPreviewSettings.bool(
                        previewPrefs, "soulkeys_preview_hold_visible");
                mSoulKeysPreviewDismissRequestedAt = SystemClock.uptimeMillis();
                long maximumRemaining = holdVisibleWhilePressed
                        ? maximumVisible : Math.max(0L, maximumVisible - elapsed);
                String exitStyle = SoulKeysPreviewSettings.string(
                        previewPrefs, "soulkeys_preview_exit_animation");
                long exitDuration = "off".equals(exitStyle)
                        || SoulKeysPreferences.getBoolean(previewPrefs, "soulkeys_reduce_motion", false)
                        ? 0L : soulMotionDuration("soulkeys_popup_speed",
                                SoulKeysPreviewSettings.integer(
                                        previewPrefs, "soulkeys_preview_exit_duration"));
                long maximumWait = SoulKeysPopupTiming.dismissStartDelay(
                        maximumRemaining, exitDuration);
                removeMessages(MSG_DISMISS_PREVIEW);
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW),
                        Math.min(Math.max(delay + hideDelay, remaining), maximumWait));
            }
        }

        public void scheduleMaximumPreviewDismiss(long delay) {
            removeMessages(MSG_DISMISS_PREVIEW);
            sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), Math.max(0L, delay));
        }"""
    if base_text.count(dismiss_preview_anchor) != 1:
        fail("Could not locate the preview dismissal timer")
    base_text = base_text.replace(dismiss_preview_anchor, dismiss_preview_replacement)

    # The pinned upstream showKey() method lives in LatinKeyboardBaseView.
    # Hide all non-printable previews before any label/icon rendering.
    preview_key_anchor = """        if (key == null)
            return;
        //Log.i(TAG, "showKey() for " + this);"""
    preview_key_replacement = """        if (key == null)
            return;
        SharedPreferences soulPreviewPrefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        if (!SoulKeysPreviewSettings.bool(soulPreviewPrefs, "soulkeys_preview_enabled")) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        // Optional short text labels can be previewed; modifier and icon keys stay excluded.
        boolean allowSpecialPreview =
                SoulKeysPreviewSettings.bool(soulPreviewPrefs, "soulkeys_preview_special_keys");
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
        boolean soulPreviewWasShowing = mPreviewPopup.isShowing();
        if (!soulPreviewWasShowing) {
            mSoulKeysPreviewShownAt = SystemClock.uptimeMillis();
            mSoulKeysPreviewDismissRequestedAt = 0L;
        }
        //Log.i(TAG, "showKey() for " + this);"""
    if base_text.count(preview_key_anchor) != 1:
        fail("Could not locate the upstream showKey preview method in LatinKeyboardBaseView")
    base_text = base_text.replace(preview_key_anchor, preview_key_replacement)
    preview_style_anchor = "        mPreviewText.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),"
    if base_text.count(preview_style_anchor) != 1:
        fail("Could not locate the preview measurement point")
    preview_style = """        int fixedPreviewWidth = Math.max(0, Math.min(96,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_width")));
        int configuredPreviewHeight = Math.max(32, Math.min(72,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_height")));
        String soulPreviewFont = SoulKeysPreviewSettings.string(soulPreviewPrefs, "soulkeys_preview_font");
        String soulPreviewFamily = "monospace".equals(soulPreviewFont) ? "monospace"
                : ("serif".equals(soulPreviewFont) ? "serif" : "sans-serif");
        String soulPreviewWeight = SoulKeysPreviewSettings.string(soulPreviewPrefs, "soulkeys_preview_weight");
        int soulPreviewTypefaceStyle = "regular".equals(soulPreviewWeight)
                ? Typeface.NORMAL : Typeface.BOLD;
        mPreviewText.setTypeface(Typeface.create(soulPreviewFamily, soulPreviewTypefaceStyle));
        int soulPreviewTextSize = Math.max(20, Math.min(34,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_size")));
        mPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, soulPreviewTextSize);
        mPreviewText.setSingleLine(true);
        mPreviewText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mPreviewText.setMinWidth(0);
        mPreviewText.setMaxWidth(Integer.MAX_VALUE);
        mPreviewText.setMinHeight(0);
        mPreviewText.setMaxHeight(Integer.MAX_VALUE);
        String soulPreviewTextColor = soulPreviewPrefs.getString(
                "soulkeys_preview_text_color", "accent");
        String soulPreviewTheme = "phosphor";
        try {
            String configuredSoulTheme = soulPreviewPrefs.getString("soulkeys_theme", "phosphor");
            if (SoulKeysTheme.isValid(configuredSoulTheme)) soulPreviewTheme = configuredSoulTheme;
        } catch (RuntimeException ignored) { }
        int soulPreviewOpacity = Math.max(20, Math.min(100,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_opacity")));
        int soulPreviewForeground = "key".equals(soulPreviewTextColor)
                ? SoulKeysTheme.text(soulPreviewTheme, mKeyTextColor)
                : SoulKeysTheme.accent(soulPreviewTheme);
        if ("custom".equals(soulPreviewTextColor)) {
            try {
                soulPreviewForeground = Color.parseColor(SoulKeysPreviewSettings.string(
                        soulPreviewPrefs, "soulkeys_preview_custom_text_color"));
            } catch (IllegalArgumentException ignored) { }
        }
        soulPreviewForeground = SoulKeysTheme.withOpacity(
                soulPreviewForeground, soulPreviewOpacity);
        mPreviewText.setTextColor(soulPreviewForeground);
        float soulPreviewDensity = getResources().getDisplayMetrics().density;
        int soulPreviewPadding = Math.max(0, Math.min(16,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_padding")));
        int soulPreviewPaddingPx = Math.round(soulPreviewPadding * soulPreviewDensity);
        mPreviewText.setPadding(soulPreviewPaddingPx, soulPreviewPaddingPx,
                soulPreviewPaddingPx, soulPreviewPaddingPx);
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
    popup_dimensions_replacement = """        int displayWidth = getResources().getDisplayMetrics().widthPixels;
        int displayHeight = getResources().getDisplayMetrics().heightPixels;
        android.graphics.Rect soulVisibleFrame = new android.graphics.Rect();
        getWindowVisibleDisplayFrame(soulVisibleFrame);
        if (soulVisibleFrame.width() <= 0 || soulVisibleFrame.height() <= 0) {
            soulVisibleFrame.set(0, 0, displayWidth, displayHeight);
        }
        android.graphics.Paint.FontMetrics soulPreviewMetrics =
                mPreviewText.getPaint().getFontMetrics();
        int soulPreviewMeasuredTextWidth = Math.max(0, Math.round(
                mPreviewText.getPaint().measureText(mPreviewText.getText().toString())));
        int soulPreviewMeasuredTextHeight = Math.max(1, Math.round(
                soulPreviewMetrics.descent - soulPreviewMetrics.ascent));
        SoulKeysPopupGeometry.Size soulPopupSize = SoulKeysPopupGeometry.resolveSize(
                fixedPreviewWidth, configuredPreviewHeight, soulPreviewPadding,
                soulPreviewDensity, soulPreviewMeasuredTextWidth, soulPreviewMeasuredTextHeight,
                soulVisibleFrame.width(), soulVisibleFrame.height());
        int popupWidth = soulPopupSize.widthPx;
        final int popupHeight = soulPopupSize.heightPx;
        mPreviewText.setPadding(soulPopupSize.paddingXPx, soulPopupSize.paddingYPx,
                soulPopupSize.paddingXPx, soulPopupSize.paddingYPx);
        if (soulPopupSize.textScale < 0.999f) {
            mPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    Math.max(1.0f, mPreviewText.getTextSize() * soulPopupSize.textScale));
        }
        mPreviewText.setWidth(popupWidth);
        mPreviewText.setHeight(popupHeight);
        android.view.ViewGroup.LayoutParams soulPreviewLayoutParams =
                mPreviewText.getLayoutParams();
        if (soulPreviewLayoutParams != null) {
            soulPreviewLayoutParams.width = popupWidth;
            soulPreviewLayoutParams.height = popupHeight;
            mPreviewText.setLayoutParams(soulPreviewLayoutParams);
        }

        String soulPreviewBackground = SoulKeysPreviewSettings.string(
                soulPreviewPrefs, "soulkeys_preview_background");
        int soulPreviewBorder = Math.max(0, Math.min(3,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_border_width")));
        int soulPreviewShadow = Math.max(0, Math.min(12,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_shadow")));
        boolean soulPreviewHasSurface = !"none".equals(soulPreviewBackground);
        if (soulPreviewHasSurface || soulPreviewBorder > 0 || soulPreviewShadow > 0) {
            int soulPreviewFill = Color.TRANSPARENT;
            if (soulPreviewHasSurface) {
                String soulPreviewBackgroundColor = SoulKeysPreviewSettings.string(
                        soulPreviewPrefs, "soulkeys_preview_background_color");
                soulPreviewFill = "accent".equals(soulPreviewBackgroundColor)
                        ? SoulKeysTheme.accent(soulPreviewTheme)
                        : ("key".equals(soulPreviewBackgroundColor)
                                ? SoulKeysTheme.pressedBackground(soulPreviewTheme)
                                : SoulKeysTheme.background(soulPreviewTheme));
                if ("custom".equals(soulPreviewBackgroundColor)) {
                    try {
                        soulPreviewFill = Color.parseColor(SoulKeysPreviewSettings.string(
                                soulPreviewPrefs, "soulkeys_preview_background_custom_color"));
                    } catch (IllegalArgumentException ignored) { }
                }
                int soulPreviewBackgroundOpacity = soulPreviewOpacity;
                if ("translucent".equals(soulPreviewBackground)) {
                    soulPreviewBackgroundOpacity = Math.min(soulPreviewBackgroundOpacity, 65);
                }
                soulPreviewFill = SoulKeysTheme.withOpacity(
                        soulPreviewFill, soulPreviewBackgroundOpacity);
            }
            android.graphics.drawable.GradientDrawable soulPreviewSurface =
                    new android.graphics.drawable.GradientDrawable();
            soulPreviewSurface.setColor(soulPreviewFill);
            String soulPreviewShape = SoulKeysPreviewSettings.string(
                    soulPreviewPrefs, "soulkeys_preview_shape");
            float soulPreviewRadius = Math.max(0, Math.min(24,
                    SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_radius"))) * soulPreviewDensity;
            if ("pill".equals(soulPreviewShape)) {
                soulPreviewRadius = popupHeight * 0.5f;
            } else if ("square".equals(soulPreviewShape)) {
                soulPreviewRadius = 0.0f;
            } else if ("keycap".equals(soulPreviewShape)) {
                soulPreviewRadius = 5.0f * soulPreviewDensity;
            }
            soulPreviewRadius = Math.min(soulPreviewRadius,
                    Math.min(popupWidth, popupHeight) * 0.5f);
            soulPreviewSurface.setCornerRadius(soulPreviewRadius);
            if (soulPreviewBorder > 0) {
                int soulPreviewBorderColor = SoulKeysPreviewSettings.borderColor(
                        soulPreviewPrefs, soulPreviewTheme);
                soulPreviewBorderColor = SoulKeysTheme.withOpacity(
                        soulPreviewBorderColor, soulPreviewOpacity);
                soulPreviewSurface.setStroke(Math.max(1,
                        Math.round(soulPreviewBorder * soulPreviewDensity)),
                        soulPreviewBorderColor);
            }
            mPreviewText.setBackgroundDrawable(soulPreviewSurface);
        } else {
            mPreviewText.setBackgroundDrawable(null);
        }
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mPreviewText.setElevation(soulPreviewShadow * soulPreviewDensity);
        }
        """ 
    if base_text.count(popup_dimensions_anchor) != 1:
        fail("Could not locate popup width and height calculation")
    base_text = base_text.replace(popup_dimensions_anchor, popup_dimensions_replacement)

    popup_position_anchor = """        int popupPreviewX = key.x - (popupWidth - key.width) / 2;
        int popupPreviewY = key.y - popupHeight + mPreviewOffset;"""
    popup_position_replacement = """        int popupPreviewX;
        int popupPreviewY;"""
    if base_text.count(popup_position_anchor) != 1:
        fail("Could not locate popup position calculation")
    base_text = base_text.replace(popup_position_anchor, popup_position_replacement)

    popup_location_anchor = """        mHandler.cancelDismissPreview();
        if (mOffsetInWindow == null) {
            mOffsetInWindow = new int[2];
            getLocationInWindow(mOffsetInWindow);
            mOffsetInWindow[0] += mPopupPreviewOffsetX; // Offset may be zero
            mOffsetInWindow[1] += mPopupPreviewOffsetY; // Offset may be zero
            int[] windowLocation = new int[2];
            getLocationOnScreen(windowLocation);
            mWindowY = windowLocation[1];
        }
        // The appearance is already supplied by the independent SoulKeys preview preferences.
        popupPreviewX += mOffsetInWindow[0];
        popupPreviewY += mOffsetInWindow[1];"""
    popup_location_replacement = """        mHandler.cancelDismissPreview();
        // Re-read the keyboard's current window position for every popup. A cached location
        // becomes stale after orientation changes, window moves and popup-offset updates.
        if (mOffsetInWindow == null) mOffsetInWindow = new int[2];
        int[] soulViewWindowLocation = new int[2];
        getLocationInWindow(soulViewWindowLocation);
        mOffsetInWindow[0] = soulViewWindowLocation[0] + mPopupPreviewOffsetX;
        mOffsetInWindow[1] = soulViewWindowLocation[1] + mPopupPreviewOffsetY;
        int[] soulWindowLocation = new int[2];
        getLocationOnScreen(soulWindowLocation);
        int soulWindowOriginScreenX = soulWindowLocation[0] - soulViewWindowLocation[0];
        int soulWindowOriginScreenY = soulWindowLocation[1] - soulViewWindowLocation[1];
        mWindowY = soulWindowLocation[1];
        int soulPreviewOffsetX = Math.round(Math.max(-48, Math.min(48,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_offset_x"))) * soulPreviewDensity);
        int soulPreviewOffsetY = Math.round(Math.max(-48, Math.min(48,
                SoulKeysPreviewSettings.integer(soulPreviewPrefs, "soulkeys_preview_offset_y"))) * soulPreviewDensity);
        SoulKeysPopupGeometry.Position soulPopupPosition =
                SoulKeysPopupGeometry.resolvePosition(
                        key.x, key.y, key.width, getWidth(), popupWidth, popupHeight,
                        mPreviewOffset, soulPreviewOffsetX, soulPreviewOffsetY,
                        mOffsetInWindow[0], mOffsetInWindow[1],
                        soulWindowOriginScreenX, soulWindowOriginScreenY,
                        soulVisibleFrame.left, soulVisibleFrame.top,
                        soulVisibleFrame.right, soulVisibleFrame.bottom,
                        "centered".equals(soulPreviewPrefs.getString(
                                "soulkeys_preview_position", "above_key")));
        popupPreviewX = soulPopupPosition.xInWindowPx;
        popupPreviewY = soulPopupPosition.yInWindowPx;"""
    if base_text.count(popup_location_anchor) != 1:
        fail("Could not locate the preview parent-window coordinate block")
    base_text = base_text.replace(popup_location_anchor, popup_location_replacement)

    popup_fallback_anchor = """        if (popupPreviewY + mWindowY < 0) {
            // If the key you're pressing is on the left side of the keyboard, show the popup on
            // the right, offset by enough to see at least one key to the left/right.
            if (key.x + key.width <= getWidth() / 2) {
                popupPreviewX += (int) (key.width * 2.5);
            } else {
                popupPreviewX -= (int) (key.width * 2.5);
            }
            popupPreviewY += popupHeight;
        }"""
    if base_text.count(popup_fallback_anchor) != 1:
        fail("Could not locate the legacy popup fallback block")
    popup_fallback_replacement = """        // SoulKeysPopupGeometry has applied the visible-frame fallback and bounds.
        if (!soulPreviewWasShowing
                && !SoulKeysPreviewSettings.bool(
                        soulPreviewPrefs, "soulkeys_preview_hold_visible")) {
            long maximumVisible = SoulKeysPreviewSettings.integer(
                    soulPreviewPrefs, "soulkeys_preview_max_duration");
            String exitStyle = SoulKeysPreviewSettings.string(
                    soulPreviewPrefs, "soulkeys_preview_exit_animation");
            long exitDuration = "off".equals(exitStyle)
                    || SoulKeysPreferences.getBoolean(soulPreviewPrefs, "soulkeys_reduce_motion", false)
                    ? 0L : soulMotionDuration("soulkeys_popup_speed",
                            SoulKeysPreviewSettings.integer(
                                    soulPreviewPrefs, "soulkeys_preview_exit_duration"));
            mHandler.scheduleMaximumPreviewDismiss(
                    SoulKeysPopupTiming.dismissStartDelay(maximumVisible, exitDuration));
        }"""
    base_text = base_text.replace(popup_fallback_anchor, popup_fallback_replacement)
    
    # Animate the preview glyph itself so every popup motion style behaves consistently.
    # The motion helpers own popup entry, label handoff and delayed exit animation.
    return base_text
