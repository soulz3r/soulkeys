#!/usr/bin/env python3
"""Apply SoulKeys motion behavior to the pinned Hacker's Keyboard renderer."""

from __future__ import annotations

import re
from pathlib import Path


def fail(message: str) -> None:
    raise SystemExit("[ERROR] " + message)


def replace_once(source: str, old: str, new: str, description: str) -> str:
    count = source.count(old)
    if count != 1:
        fail(f"Expected one {description}, found {count}")
    return source.replace(old, new)


def prepare_keyboard_key(java_dir: Path) -> None:
    path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    source = path.read_text(encoding="utf-8")

    pattern = re.compile(
        r"        public String getCaseLabel\(\) \{\n.*?\n        \}",
        re.DOTALL,
    )
    replacement = """        public String getCaseLabel() {
            if (isDistinctUppercase && keyboard.isShiftCaps()) {
                return capsLabel.toString();
            }
            boolean isShifted = keyboard.isShifted(isSimpleUppercase);
            if (isShifted && shiftLabel != null) {
                return shiftLabel.toString();
            } else {
                return label != null ? label.toString() : null;
            }
        }

        public String getCaseLabelForShiftState(int shiftState) {
            boolean caps = shiftState == SHIFT_CAPS || shiftState == SHIFT_CAPS_LOCKED;
            boolean shifted = isSimpleUppercase ? shiftState != SHIFT_OFF
                    : shiftState == SHIFT_ON || shiftState == SHIFT_LOCKED;
            if (isDistinctUppercase && caps && capsLabel != null) {
                return capsLabel.toString();
            }
            if (shifted && shiftLabel != null) {
                return shiftLabel.toString();
            }
            return label != null ? label.toString() : null;
        }

        public boolean isShiftedForState(int shiftState) {
            return isSimpleUppercase ? shiftState != SHIFT_OFF
                    : shiftState == SHIFT_ON || shiftState == SHIFT_LOCKED;
        }

        public boolean hasSimpleShiftLabel() {
            return isSimpleUppercase;
        }

        public String getShiftHintLabel() {
            return !isSimpleUppercase && shiftLabel != null
                    ? shiftLabel.toString() : null;
        }"""
    source, count = pattern.subn(replacement, source, count=1)
    if count != 1:
        fail("Could not extend Keyboard.Key shift-label accessors")
    path.write_text(source, encoding="utf-8")


def prepare_keyboard_view(java_dir: Path) -> None:
    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")

    import_anchor = "import android.graphics.Canvas;\n"
    imports = (
        "import android.animation.Animator;\n"
        "import android.animation.AnimatorListenerAdapter;\n"
        "import android.animation.ValueAnimator;\n"
        "import android.view.animation.AccelerateDecelerateInterpolator;\n"
        "import android.view.animation.BounceInterpolator;\n"
        "import android.view.animation.DecelerateInterpolator;\n"
        "import android.view.animation.LinearInterpolator;\n"
        "import android.view.animation.OvershootInterpolator;\n"
    )
    source = replace_once(source, import_anchor, import_anchor + imports,
                          "Canvas import for motion support")

    field_anchor = "    private int mViewWidth;\n"
    fields = """    private int mViewWidth;
    private ValueAnimator mSoulShiftAnimator;
    private float mSoulShiftProgress = 1.0f;
    private int mSoulShiftFromState = Keyboard.SHIFT_OFF;
    private int mSoulShiftToState = Keyboard.SHIFT_OFF;
    private String mSoulShiftStyle = "morph";
    private ValueAnimator mSoulLayerAnimator;
    private float mSoulLayerProgress = 1.0f;
    private String mSoulLayerStyle = "morph";
    private Keyboard mSoulLayerFromKeyboard;
    private Key[] mSoulLayerFromKeys;
    private boolean mSoulLayerPending;
    private final HashMap<Key, Key> mSoulLayerSources = new HashMap<Key, Key>();
    private final HashMap<Key, Float> mSoulPressProgress = new HashMap<Key, Float>();
    private final HashMap<Key, Boolean> mSoulPressTargets = new HashMap<Key, Boolean>();
    private final HashMap<Key, ValueAnimator> mSoulPressAnimators =
            new HashMap<Key, ValueAnimator>();
    private String mSoulPreviewLabel;
    private final SharedPreferences mSoulAppearancePreferences =
            PreferenceManager.getDefaultSharedPreferences(getContext());
    private final SharedPreferences.OnSharedPreferenceChangeListener
            mSoulAppearancePreferenceListener = (preferences, key) -> {
        if (key == null || key.startsWith("soulkeys_key_")
                || key.startsWith("soulkeys_hint_")
                || key.startsWith("soulkeys_press_")
                || "soulkeys_theme".equals(key)
                || "soulkeys_function_key_tint".equals(key)
                || "soulkeys_reduce_motion".equals(key)) {
            post(() -> {
                if (isAttachedToWindow()) invalidateAllKeys();
            });
        }
    };
"""
    source = replace_once(source, field_anchor, fields, "keyboard view motion fields")

    set_keyboard_anchor = "    public void setKeyboard(Keyboard keyboard) {\n"
    source = replace_once(
        source, set_keyboard_anchor,
        set_keyboard_anchor + "        prepareSoulKeyboardTransition(keyboard);\n",
        "keyboard replacement hook",
    )

    old_shift_method = """    public boolean setShiftState(int shiftState) {
        //Log.i(TAG, "setShifted " + shiftState);
        if (mKeyboard != null) {
            if (mKeyboard.setShiftState(shiftState)) {
                // The whole keyboard probably needs to be redrawn
                invalidateAllKeys();
                return true;
            }
        }
        return false;
    }"""
    new_shift_method = "".join(
        (Path(__file__).resolve().parent / "soulkeys_motion_templates" / filename)
        .read_text(encoding="utf-8")
        for filename in (
            "shift_animation.javafrag",
            "layer_transition.javafrag",
            "preview_and_press.javafrag",
        )
    )
    source = replace_once(source, old_shift_method, new_shift_method,
                          "shift-state redraw method")

    invalidate_anchor = """    public void invalidateKey(Key key) {
        if (key == null)
            return;
"""
    source = replace_once(
        source, invalidate_anchor,
        invalidate_anchor + "        animateSoulPressIfNeeded(key);\n",
        "key invalidation hook",
    )

    label_anchor = "            String label = key.getCaseLabel();\n"
    label_setup = """            String label = key.getCaseLabel();
            String soulShiftOldLabel = mSoulShiftAnimator != null
                    ? key.getCaseLabelForShiftState(mSoulShiftFromState) : null;
            String soulShiftHint = mSoulShiftAnimator != null
                    ? key.getShiftHintLabel() : null;
            boolean soulShiftHintMoves = false;
            if (mSoulShiftAnimator != null && !"flip".equals(mSoulShiftStyle)
                    && getSoulShiftFrameProgress(key) < 1.0f && soulShiftHint != null) {
                soulShiftHintMoves =
                        (key.isShiftedForState(mSoulShiftToState)
                                && soulShiftHint.equals(label))
                        || (!key.isShiftedForState(mSoulShiftToState)
                                && soulShiftHint.equals(soulShiftOldLabel));
            }
"""
    source = replace_once(source, label_anchor, label_setup,
                          "key-label transition setup")

    hint_anchor = """                if (!hint.equals("") && !(key.isShifted() && key.shiftLabel != null && hint.charAt(0) == key.shiftLabel.charAt(0))) {"""
    hint_replacement = """                if (!hint.equals("") && !soulShiftHintMoves
                        && !(key.isShifted() && key.shiftLabel != null
                                && hint.charAt(0) == key.shiftLabel.charAt(0))) {"""
    source = replace_once(source, hint_anchor, hint_replacement,
                          "shift-hint drawing condition")

    main_label_anchor = """                if (key.isDeadKey()) {
                    drawDeadKeyLabel(canvas, label, centerX, baseline, paint);
                } else {
                    canvas.drawText(label, centerX, baseline, paint);
                }"""
    main_label_replacement = """                boolean soulShiftLabelDrawn = drawSoulShiftLabel(canvas, key,
                        label, centerX, baseline, labelSize, paint, paintHint, padding)
                        || drawSoulLayerLabel(canvas, key, label,
                                centerX, baseline, labelSize, paint);
                if (!soulShiftLabelDrawn) {
                    if (key.isDeadKey()) {
                        drawDeadKeyLabel(canvas, label, centerX, baseline, paint);
                    } else {
                        canvas.drawText(label, centerX, baseline, paint);
                    }
                }"""
    source = replace_once(source, main_label_anchor, main_label_replacement,
                          "main key-label drawing block")

    on_buffer_anchor = """        if (/*mBuffer == null ||*/ mKeyboardChanged) {
            mKeyboard.setKeyboardWidth(mViewWidth);"""
    source = replace_once(source, on_buffer_anchor,
                          on_buffer_anchor + "\n            startSoulLayerTransitionIfNeeded();",
                          "layer transition after keyboard geometry update")

    handler_anchor = """                case MSG_DISMISS_PREVIEW:
                    mPreviewPopup.dismiss();
                    break;"""
    source = replace_once(source, handler_anchor,
                          """                case MSG_DISMISS_PREVIEW:
                    dismissSoulPreview();
                    break;""",
                          "preview animation dismissal cleanup")

    attach_anchor = """    @Override
    public void onDetachedFromWindow() {"""
    attach_hook = """    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mSoulAppearancePreferences.registerOnSharedPreferenceChangeListener(
                mSoulAppearancePreferenceListener);
        invalidateAllKeys();
    }

"""
    source = replace_once(source, attach_anchor, attach_hook + attach_anchor,
                          "appearance preference listener attach hook")

    detach_anchor = """    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();"""
    source = replace_once(source, detach_anchor,
                          """    public void onDetachedFromWindow() {
        mSoulAppearancePreferences.unregisterOnSharedPreferenceChangeListener(
                mSoulAppearancePreferenceListener);
        cancelSoulMotionAnimations();
        super.onDetachedFromWindow();""",
                          "view detach animation and preference-listener cleanup")

    preview_anchor = """        //Log.i(TAG, "showKey() for " + this);"""
    source = replace_once(source, preview_anchor,
                          """        final boolean soulPreviewWasShowing = mPreviewPopup.isShowing();
        final String soulPreviewLabel = key.getCaseLabel();
        configureSoulPopupAnimation();
        //Log.i(TAG, "showKey() for " + this);""",
                          "live popup preference and preview label")

    preview_text_anchor = "mPreviewText.setText(key.getCaseLabel());"
    source = replace_once(source, preview_text_anchor,
                          "mPreviewText.setText(soulPreviewLabel);",
                          "preview label reuse")

    preview_end_anchor = """        mPreviewText.setVisibility(VISIBLE);
    }"""
    source = replace_once(source, preview_end_anchor,
                          """        mPreviewText.setVisibility(VISIBLE);
        if (soulPreviewWasShowing) {
            animateSoulPreviewSwap(soulPreviewLabel);
        } else {
            animateSoulPreviewEntry(soulPreviewLabel);
        }
        SharedPreferences previewPrefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        long elapsed = Math.max(0L,
                android.os.SystemClock.uptimeMillis() - mSoulKeysPreviewShownAt);
        if (!SoulKeysPreviewSettings.bool(
                previewPrefs, "soulkeys_preview_hold_visible")) {
            long maximumRemaining = Math.max(0L,
                    SoulKeysPreviewSettings.integer(
                            previewPrefs, "soulkeys_preview_max_duration") - elapsed);
            String exitStyle = SoulKeysPreviewSettings.string(
                    previewPrefs, "soulkeys_preview_exit_animation");
            long exitDuration = "off".equals(exitStyle)
                    || SoulKeysPreferences.getBoolean(
                            previewPrefs, "soulkeys_reduce_motion", false)
                    ? 0L : soulMotionDuration("soulkeys_popup_speed",
                            SoulKeysPreviewSettings.integer(
                                    previewPrefs, "soulkeys_preview_exit_duration"));
            mHandler.scheduleMaximumPreviewDismiss(
                    SoulKeysPopupTiming.dismissStartDelay(maximumRemaining, exitDuration));
        }
    }""",
                          "preview content handoff animation")

    hidden_preview_anchor = """            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;"""
    source = source.replace(hidden_preview_anchor,
                            """            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;""")

    path.write_text(source, encoding="utf-8")


def prepare_motion(java_dir: Path) -> None:
    prepare_keyboard_key(java_dir)
    prepare_keyboard_view(java_dir)
