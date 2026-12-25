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
        "import android.view.animation.DecelerateInterpolator;\n"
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
    private final HashMap<Key, Float> mSoulPressProgress = new HashMap<Key, Float>();
    private final HashMap<Key, Boolean> mSoulPressTargets = new HashMap<Key, Boolean>();
    private final HashMap<Key, ValueAnimator> mSoulPressAnimators =
            new HashMap<Key, ValueAnimator>();
"""
    source = replace_once(source, field_anchor, fields, "keyboard view motion fields")

    set_keyboard_anchor = "    public void setKeyboard(Keyboard keyboard) {\n"
    source = replace_once(
        source, set_keyboard_anchor,
        set_keyboard_anchor + "        cancelSoulMotionAnimations();\n",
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
    new_shift_method = """    public boolean setShiftState(int shiftState) {
        if (mKeyboard != null) {
            int previousShiftState = mKeyboard.getShiftState();
            if (mKeyboard.setShiftState(shiftState)) {
                startSoulShiftAnimation(previousShiftState, shiftState);
                invalidateAllKeys();
                return true;
            }
        }
        return false;
    }

    private void startSoulShiftAnimation(int fromState, int toState) {
        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_shift_animation", "morph");
        if (!"morph".equals(style) && !"flip".equals(style)
                && !"cascade".equals(style)) {
            style = "morph";
        }

        if (mSoulShiftAnimator != null) {
            ValueAnimator previous = mSoulShiftAnimator;
            mSoulShiftAnimator = null;
            previous.cancel();
        }
        mSoulShiftFromState = fromState;
        mSoulShiftToState = toState;
        mSoulShiftStyle = style;
        mSoulShiftProgress = 1.0f;

        if ("off".equals(prefs.getString("soulkeys_shift_animation", "morph"))
                || fromState == toState) {
            invalidateAllKeys();
            return;
        }

        mSoulShiftProgress = 0.0f;
        final ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration("cascade".equals(style) ? 340L
                : ("flip".equals(style) ? 210L : 260L));
        animator.setInterpolator(new DecelerateInterpolator(1.5f));
        animator.addUpdateListener(value -> {
            mSoulShiftProgress = (Float) value.getAnimatedValue();
            invalidateAllKeys();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (mSoulShiftAnimator == animator) {
                    mSoulShiftProgress = 1.0f;
                    mSoulShiftAnimator = null;
                    invalidateAllKeys();
                }
            }
        });
        mSoulShiftAnimator = animator;
        animator.start();
    }

    private float getSoulShiftFrameProgress(Key key) {
        if (mSoulShiftAnimator == null || mSoulShiftProgress >= 1.0f) {
            return 1.0f;
        }
        float progress = mSoulShiftProgress;
        if ("cascade".equals(mSoulShiftStyle) && mKeyboard != null) {
            float x = mKeyboard.getMinWidth() > 0
                    ? key.x / (float) mKeyboard.getMinWidth() : 0.0f;
            float y = mKeyboard.getHeight() > 0
                    ? key.y / (float) mKeyboard.getHeight() : 0.0f;
            float delay = 0.24f * (0.7f * x + 0.3f * y);
            progress = Math.max(0.0f, Math.min(1.0f,
                    (progress - delay) / (1.0f - delay)));
        }
        return progress;
    }

    private static int blendSoulMotionColor(int from, int to, float amount) {
        float p = Math.max(0.0f, Math.min(1.0f, amount));
        int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p);
        int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p);
        int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p);
        return Color.rgb(red, green, blue);
    }

    private void drawSoulMotionText(Canvas canvas, String value, Paint paint,
            float centerX, float baseline, float textSize, float alpha,
            int color, float scaleY) {
        if (value == null || value.length() == 0) return;
        int oldColor = paint.getColor();
        int oldAlpha = paint.getAlpha();
        float oldSize = paint.getTextSize();
        paint.setColor(color);
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
        paint.setTextSize(Math.max(1.0f, textSize));
        float halfWidth = paint.measureText(value) * 0.5f;
        canvas.save();
        canvas.translate(centerX, baseline);
        canvas.scale(1.0f, Math.max(0.06f, scaleY));
        canvas.drawText(value, -halfWidth, 0.0f, paint);
        canvas.restore();
        paint.setColor(oldColor);
        paint.setAlpha(oldAlpha);
        paint.setTextSize(oldSize);
    }

    private boolean drawSoulShiftLabel(Canvas canvas, Key key, String newLabel,
            int centerX, float baseline, int labelSize, Paint paint,
            Paint paintHint, Rect padding) {
        if (mSoulShiftAnimator == null || key.isDeadKey() || key.isCursor) {
            return false;
        }
        float progress = getSoulShiftFrameProgress(key);
        if (progress >= 1.0f) return false;

        String oldLabel = key.getCaseLabelForShiftState(mSoulShiftFromState);
        if (oldLabel == null || newLabel == null || oldLabel.equals(newLabel)) {
            return false;
        }

        if ("flip".equals(mSoulShiftStyle)) {
            if (progress < 0.5f) {
                float phase = progress * 2.0f;
                drawSoulMotionText(canvas, oldLabel, paint, centerX,
                        baseline, labelSize, 1.0f - phase,
                        paint.getColor(), 1.0f - phase);
            } else {
                float phase = (progress - 0.5f) * 2.0f;
                drawSoulMotionText(canvas, newLabel, paint, centerX,
                        baseline, labelSize, phase, paint.getColor(), phase);
            }
            return true;
        }

        String shiftHint = key.getShiftHintLabel();
        boolean targetShifted = key.isShiftedForState(mSoulShiftToState);
        boolean hintMovesToCenter = targetShifted
                && shiftHint != null && shiftHint.equals(newLabel);
        boolean hintMovesToCorner = !targetShifted
                && shiftHint != null && shiftHint.equals(oldLabel);

        if (hintMovesToCenter || hintMovesToCorner) {
            int hintSize = Math.max(1, (int) (mKeyTextSize * 0.6f * mLabelScale));
            int hintHeight = getLabelHeight(paintHint, hintSize);
            float hintRight = key.width - padding.right;
            float hintCenter = hintRight - paintHint.measureText(shiftHint) * 0.5f;
            float hintBaseline = padding.top + hintHeight * 1.2f;

            if (hintMovesToCenter) {
                drawSoulMotionText(canvas, oldLabel, paint, centerX,
                        baseline + progress * 2.0f, labelSize,
                        1.0f - progress, paint.getColor(),
                        1.0f - progress * 0.12f);
                float x = hintCenter + (centerX - hintCenter) * progress;
                float y = hintBaseline + (baseline - hintBaseline) * progress;
                float size = hintSize + (labelSize - hintSize) * progress;
                int color = blendSoulMotionColor(paintHint.getColor(),
                        paint.getColor(), progress);
                drawSoulMotionText(canvas, shiftHint, paint, x, y,
                        size, 1.0f, color, 0.82f + progress * 0.18f);
            } else {
                drawSoulMotionText(canvas, newLabel, paint, centerX,
                        baseline + (1.0f - progress) * 2.0f, labelSize,
                        progress, paint.getColor(), 0.84f + progress * 0.16f);
                float x = centerX + (hintCenter - centerX) * progress;
                float y = baseline + (hintBaseline - baseline) * progress;
                float size = labelSize + (hintSize - labelSize) * progress;
                int color = blendSoulMotionColor(paint.getColor(),
                        paintHint.getColor(), progress);
                drawSoulMotionText(canvas, shiftHint, paint, x, y,
                        size, 1.0f, color, 1.0f - progress * 0.12f);
            }
            return true;
        }

        drawSoulMotionText(canvas, oldLabel, paint, centerX,
                baseline + progress * 2.0f, labelSize,
                1.0f - progress, paint.getColor(), 1.0f - progress * 0.12f);
        drawSoulMotionText(canvas, newLabel, paint, centerX,
                baseline + (1.0f - progress) * 2.0f, labelSize,
                progress, paint.getColor(), 0.84f + progress * 0.16f);
        return true;
    }

    private float getSoulPressProgress(Key key) {
        Float value = mSoulPressProgress.get(key);
        return value != null ? value : (key.pressed ? 1.0f : 0.0f);
    }

    private void animateSoulPressIfNeeded(final Key key) {
        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_press_animation",
                prefs.getBoolean("soulkeys_press_scale", true) ? "spring" : "off");
        if ("off".equals(style)) {
            ValueAnimator active = mSoulPressAnimators.remove(key);
            if (active != null) active.cancel();
            mSoulPressProgress.put(key, 0.0f);
            mSoulPressTargets.put(key, key.pressed);
            return;
        }
        if (!"soft".equals(style)) style = "spring";

        boolean pressed = key.pressed;
        Boolean previousTarget = mSoulPressTargets.get(key);
        if (previousTarget != null && previousTarget == pressed) return;
        mSoulPressTargets.put(key, pressed);

        ValueAnimator previous = mSoulPressAnimators.remove(key);
        if (previous != null) previous.cancel();

        float start = getSoulPressProgress(key);
        ValueAnimator animator = ValueAnimator.ofFloat(start, pressed ? 1.0f : 0.0f);
        animator.setDuration(pressed ? ("soft".equals(style) ? 105L : 85L)
                : ("soft".equals(style) ? 145L : 230L));
        animator.setInterpolator(pressed ? new DecelerateInterpolator(2.0f)
                : ("soft".equals(style) ? new DecelerateInterpolator(1.8f)
                        : new OvershootInterpolator(1.35f)));
        final ValueAnimator trackedAnimator = animator;
        animator.addUpdateListener(value -> {
            mSoulPressProgress.put(key, (Float) value.getAnimatedValue());
            if (mKeyboard != null) invalidateKey(key);
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (mSoulPressAnimators.get(key) == trackedAnimator) {
                    mSoulPressAnimators.remove(key);
                    mSoulPressProgress.put(key, pressed ? 1.0f : 0.0f);
                    if (mKeyboard != null) invalidateKey(key);
                }
            }
        });
        mSoulPressAnimators.put(key, animator);
        animator.start();
    }

    private void cancelSoulMotionAnimations() {
        if (mSoulShiftAnimator != null) {
            ValueAnimator active = mSoulShiftAnimator;
            mSoulShiftAnimator = null;
            active.cancel();
        }
        mSoulShiftProgress = 1.0f;
        for (ValueAnimator animator : new ArrayList<ValueAnimator>(
                mSoulPressAnimators.values())) {
            animator.cancel();
        }
        mSoulPressAnimators.clear();
        mSoulPressProgress.clear();
        mSoulPressTargets.clear();
    }
"""
    source = replace_once(source, field_anchor, fields, "keyboard view motion fields")
    source = replace_once(source, set_keyboard_anchor, set_keyboard_anchor
                          + "        cancelSoulMotionAnimations();\n",
                          "keyboard replacement hook")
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
                        label, centerX, baseline, labelSize, paint, paintHint, padding);
                if (!soulShiftLabelDrawn) {
                    if (key.isDeadKey()) {
                        drawDeadKeyLabel(canvas, label, centerX, baseline, paint);
                    } else {
                        canvas.drawText(label, centerX, baseline, paint);
                    }
                }"""
    source = replace_once(source, main_label_anchor, main_label_replacement,
                          "main key-label drawing block")

    key_scale_anchor = """            if (soulKeyPressed && soulPressScale) {
                canvas.scale(0.97f, 0.97f, key.width * 0.5f, key.height * 0.5f);
            }"""
    key_scale_replacement = """            String soulPressAnimation = soulPrefs.getString("soulkeys_press_animation",
                    soulPrefs.getBoolean("soulkeys_press_scale", true) ? "spring" : "off");
            float soulPressStrength = "soft".equals(soulPressAnimation) ? 0.035f : 0.065f;
            float soulPressProgress = getSoulPressProgress(key);
            if (!"off".equals(soulPressAnimation) && soulPressProgress != 0.0f) {
                float pressScale = 1.0f - soulPressProgress * soulPressStrength;
                canvas.scale(pressScale, pressScale,
                        key.width * 0.5f, key.height * 0.5f);
            }"""
    source = replace_once(source, key_scale_anchor, key_scale_replacement,
                          "pressed-key scale behavior")

    path.write_text(source, encoding="utf-8")


def prepare_motion(java_dir: Path) -> None:
    prepare_keyboard_key(java_dir)
    prepare_keyboard_view(java_dir)
