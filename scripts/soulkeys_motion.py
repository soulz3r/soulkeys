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
    new_shift_method = """    public boolean setShiftState(int shiftState) {
        if (mKeyboard != null) {
            int previousShiftState = mKeyboard.getShiftState();
            if (mKeyboard.setShiftState(shiftState)) {
                SharedPreferences prefs =
                        PreferenceManager.getDefaultSharedPreferences(getContext());
                boolean fnTransitionOwnsLabels =
                        (mSoulLayerPending && !"off".equals(
                                prefs.getString("soulkeys_fn_animation", "morph")))
                        || mSoulLayerAnimator != null;
                if (fnTransitionOwnsLabels) {
                    // The Fn handoff already animates the displayed labels. Do
                    // not run a second Shift transition over the same glyphs.
                    cancelSoulShiftAnimation();
                } else {
                    startSoulShiftAnimation(previousShiftState, shiftState);
                }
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
                && !"cascade".equals(style) && !"slide".equals(style)
                && !"ripple".equals(style) && !"zoom".equals(style)) {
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
        animator.setDuration(soulMotionDuration("soulkeys_shift_speed", "cascade".equals(style) ? 410L
                : ("flip".equals(style) ? 270L : 330L)));
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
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
        if (("cascade".equals(mSoulShiftStyle) || "ripple".equals(mSoulShiftStyle))
                && mKeyboard != null) {
            float width = Math.max(1.0f, mKeyboard.getMinWidth());
            float height = Math.max(1.0f, mKeyboard.getHeight());
            float x = (key.x + key.width * 0.5f) / width;
            float y = (key.y + key.height * 0.5f) / height;
            float delay;
            if ("ripple".equals(mSoulShiftStyle)) {
                float dx = x - 0.5f;
                float dy = y - 0.5f;
                delay = 0.25f * Math.min(1.0f,
                        (float) Math.sqrt(dx * dx + dy * dy) / 0.7072f);
            } else {
                delay = 0.24f * (0.7f * x + 0.3f * y);
            }
            progress = Math.max(0.0f, Math.min(1.0f,
                    (progress - delay) / (1.0f - delay)));
        }
        return progress;
    }

    private long soulMotionDuration(String speedPreference, long duration) {
        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        if (prefs.getBoolean("soulkeys_reduce_motion", false)) return 1L;
        int globalSpeed = Math.max(50, Math.min(150,
                prefs.getInt("soulkeys_motion_speed", 100)));
        int localSpeed = Math.max(50, Math.min(150,
                prefs.getInt(speedPreference, 100)));
        int speed = Math.max(25, Math.min(225, globalSpeed * localSpeed / 100));
        return Math.max(1L, duration * 100L / speed);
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
        Paint.Align oldAlign = paint.getTextAlign();
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(color);
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
        paint.setTextSize(Math.max(1.0f, textSize));
        canvas.save();
        canvas.translate(centerX, baseline);
        canvas.scale(1.0f, Math.max(0.06f, scaleY));
        canvas.drawText(value, 0.0f, 0.0f, paint);
        canvas.restore();
        paint.setColor(oldColor);
        paint.setAlpha(oldAlpha);
        paint.setTextSize(oldSize);
        paint.setTextAlign(oldAlign);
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

        if ("slide".equals(mSoulShiftStyle)) {
            float distance = 12.0f * getResources().getDisplayMetrics().density;
            drawSoulMotionText(canvas, oldLabel, paint,
                    centerX - distance * progress, baseline,
                    labelSize, 1.0f - progress, paint.getColor(), 1.0f);
            drawSoulMotionText(canvas, newLabel, paint,
                    centerX + distance * (1.0f - progress), baseline,
                    labelSize, progress, paint.getColor(), 1.0f);
            return true;
        }
        if ("ripple".equals(mSoulShiftStyle)) {
            drawSoulMotionText(canvas, oldLabel, paint, centerX, baseline,
                    labelSize, 1.0f - progress, paint.getColor(),
                    1.0f - 0.18f * progress);
            drawSoulMotionText(canvas, newLabel, paint, centerX, baseline,
                    labelSize, progress, paint.getColor(),
                    0.82f + 0.18f * progress);
            return true;
        }
        if ("zoom".equals(mSoulShiftStyle)) {
            float phase = progress < 0.5f ? progress * 2.0f : (progress - 0.5f) * 2.0f;
            String value = progress < 0.5f ? oldLabel : newLabel;
            float alpha = progress < 0.5f ? 1.0f - phase : phase;
            float scale = progress < 0.5f ? 1.0f - phase * 0.85f : 0.15f + phase * 0.85f;
            drawSoulMotionText(canvas, value, paint, centerX, baseline,
                    labelSize, alpha, paint.getColor(), scale);
            return true;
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
            paintHint.setTextSize(hintSize);
            int hintHeight = getLabelHeight(paintHint, hintSize);
            float hintRight = key.width - padding.right
                    - Math.round(10.0f * getResources().getDisplayMetrics().density);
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
                drawSoulMotionText(canvas, shiftHint, paintHint, x, y,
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
                drawSoulMotionText(canvas, shiftHint, paintHint, x, y,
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

    private void cancelSoulShiftAnimation() {
        ValueAnimator active = mSoulShiftAnimator;
        mSoulShiftAnimator = null;
        if (active != null) active.cancel();
        mSoulShiftProgress = 1.0f;
    }

    private void cancelSoulLayerAnimation() {
        ValueAnimator active = mSoulLayerAnimator;
        mSoulLayerAnimator = null;
        if (active != null) active.cancel();
        mSoulLayerProgress = 1.0f;
        mSoulLayerSources.clear();
        mSoulLayerFromKeys = null;
        mSoulLayerFromKeyboard = null;
        mSoulLayerPending = false;
    }

    private void cancelSoulPressAnimations() {
        for (ValueAnimator animator : new ArrayList<ValueAnimator>(
                mSoulPressAnimators.values())) {
            animator.cancel();
        }
        mSoulPressAnimators.clear();
        mSoulPressProgress.clear();
        mSoulPressTargets.clear();
    }

    private void prepareSoulKeyboardTransition(Keyboard nextKeyboard) {
        cancelSoulShiftAnimation();
        cancelSoulLayerAnimation();
        cancelSoulPressAnimations();

        if (mKeyboard != null && mKeys != null && nextKeyboard != mKeyboard && isShown()) {
            mSoulLayerFromKeyboard = mKeyboard;
            mSoulLayerFromKeys = mKeys.clone();
            mSoulLayerPending = true;
        }
    }

    private void startSoulLayerTransitionIfNeeded() {
        if (!mSoulLayerPending) return;
        mSoulLayerPending = false;

        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_fn_animation", "morph");
        if (!"morph".equals(style) && !"cascade".equals(style)
                && !"crossfade".equals(style) && !"slide".equals(style)
                && !"flip".equals(style) && !"ripple".equals(style)
                && !"zoom".equals(style) && !"dissolve".equals(style)) {
            style = "morph";
        }
        if ("off".equals(prefs.getString("soulkeys_fn_animation", "morph"))
                || mSoulLayerFromKeyboard == null || mSoulLayerFromKeys == null
                || mKeys == null || mSoulLayerFromKeys.length == 0 || mKeys.length == 0) {
            cancelSoulLayerAnimation();
            return;
        }

        mSoulLayerStyle = style;
        mSoulLayerSources.clear();
        float oldWidth = Math.max(1.0f, mSoulLayerFromKeyboard.getMinWidth());
        float oldHeight = Math.max(1.0f, mSoulLayerFromKeyboard.getHeight());
        float newWidth = Math.max(1.0f, mKeyboard.getMinWidth());
        float newHeight = Math.max(1.0f, mKeyboard.getHeight());

        // Match normalized key centers rather than array indexes: Fn and normal
        // layers can have different row and key counts.
        for (Key current : mKeys) {
            Key best = null;
            float bestDistance = Float.MAX_VALUE;
            float currentX = (current.x + current.width * 0.5f) / newWidth;
            float currentY = (current.y + current.height * 0.5f) / newHeight;
            for (Key previous : mSoulLayerFromKeys) {
                float oldX = (previous.x + previous.width * 0.5f) / oldWidth;
                float oldY = (previous.y + previous.height * 0.5f) / oldHeight;
                float dx = currentX - oldX;
                float dy = currentY - oldY;
                float distance = dx * dx * 1.15f + dy * dy;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = previous;
                }
            }
            if (best != null && bestDistance <= 0.045f) {
                mSoulLayerSources.put(current, best);
            }
        }

        if (mSoulLayerSources.isEmpty()) {
            cancelSoulLayerAnimation();
            return;
        }

        mSoulLayerProgress = 0.0f;
        final ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration(soulMotionDuration("soulkeys_fn_speed", "morph".equals(style) ? 360L
                : ("cascade".equals(style) ? 420L
                        : ("flip".equals(style) ? 270L : 300L))));
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(value -> {
            mSoulLayerProgress = (Float) value.getAnimatedValue();
            invalidateAllKeys();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (mSoulLayerAnimator == animator) {
                    mSoulLayerAnimator = null;
                    mSoulLayerProgress = 1.0f;
                    mSoulLayerSources.clear();
                    mSoulLayerFromKeys = null;
                    mSoulLayerFromKeyboard = null;
                    invalidateAllKeys();
                }
            }
        });
        mSoulLayerAnimator = animator;
        animator.start();
    }

    private float getSoulLayerFrameProgress(Key key) {
        if (mSoulLayerAnimator == null || mSoulLayerProgress >= 1.0f) return 1.0f;
        float progress = mSoulLayerProgress;
        if (mKeyboard == null) return progress;

        float width = Math.max(1.0f, mKeyboard.getMinWidth());
        float height = Math.max(1.0f, mKeyboard.getHeight());
        float x = (key.x + key.width * 0.5f) / width;
        float y = (key.y + key.height * 0.5f) / height;
        float delay = 0.0f;
        if ("cascade".equals(mSoulLayerStyle)) {
            // A clear upper-left to lower-right wave, not the same motion as Ripple.
            delay = 0.28f * (0.7f * x + 0.3f * y);
        } else if ("ripple".equals(mSoulLayerStyle)) {
            // Ripple starts in the middle and reaches distant keys last.
            float dx = x - 0.5f;
            float dy = y - 0.5f;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            delay = 0.30f * Math.min(1.0f, distance / 0.7072f);
        } else if ("morph".equals(mSoulLayerStyle)) {
            // Keep a subtle left-to-right handoff without turning Morph into Cascade.
            delay = 0.08f * x;
        }
        return Math.max(0.0f, Math.min(1.0f,
                (progress - delay) / (1.0f - delay)));
    }

    private void drawSoulMorphText(Canvas canvas, String value, Paint paint,
            float centerX, float baseline, float textSize, float alpha,
            int color, float scaleX, float scaleY) {
        if (value == null || value.length() == 0) return;
        int oldColor = paint.getColor();
        int oldAlpha = paint.getAlpha();
        float oldSize = paint.getTextSize();
        Paint.Align oldAlign = paint.getTextAlign();
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(color);
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
        paint.setTextSize(Math.max(1.0f, textSize));
        canvas.save();
        canvas.translate(centerX, baseline);
        canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY));
        canvas.drawText(value, 0.0f, 0.0f, paint);
        canvas.restore();
        paint.setColor(oldColor);
        paint.setAlpha(oldAlpha);
        paint.setTextSize(oldSize);
        paint.setTextAlign(oldAlign);
    }

    private boolean drawSoulLayerLabel(Canvas canvas, Key key, String newLabel,
            int centerX, float baseline, int labelSize, Paint paint) {
        if (mSoulLayerAnimator == null || newLabel == null || key.isDeadKey()
                || key.isCursor) return false;
        Key oldKey = mSoulLayerSources.get(key);
        if (oldKey == null) return false;
        String oldLabel = oldKey.getCaseLabel();
        if (oldLabel == null || oldLabel.equals(newLabel)) return false;

        float progress = getSoulLayerFrameProgress(key);
        if (progress >= 1.0f) return false;
        float lift = Math.max(2.0f, 5.0f * getResources().getDisplayMetrics().density);

        if ("morph".equals(mSoulLayerStyle)) {
            float split = 0.43f;
            if (progress < split) {
                float phase = Math.min(1.0f, progress / split);
                float eased = (float) Math.sin(phase * Math.PI * 0.5);
                drawSoulMorphText(canvas, oldLabel, paint, centerX,
                        baseline - lift * eased, labelSize,
                        1.0f - eased, paint.getColor(),
                        1.0f - 0.92f * eased, 1.0f + 0.05f * eased);
            } else {
                float phase = Math.min(1.0f, (progress - split) / (1.0f - split));
                float eased = 1.0f - (float) Math.pow(1.0f - phase, 3.0);
                drawSoulMorphText(canvas, newLabel, paint, centerX,
                        baseline + lift * (1.0f - eased), labelSize,
                        eased, paint.getColor(),
                        0.08f + 0.92f * eased, 0.88f + 0.12f * eased);
            }
            return true;
        }

        if ("slide".equals(mSoulLayerStyle)) {
            float distance = 12.0f * getResources().getDisplayMetrics().density;
            drawSoulMorphText(canvas, oldLabel, paint,
                    centerX - distance * progress, baseline,
                    labelSize, 1.0f - progress, paint.getColor(), 1.0f, 1.0f);
            drawSoulMorphText(canvas, newLabel, paint,
                    centerX + distance * (1.0f - progress), baseline,
                    labelSize, progress, paint.getColor(), 1.0f, 1.0f);
            return true;
        }
        if ("ripple".equals(mSoulLayerStyle)) {
            drawSoulMorphText(canvas, oldLabel, paint, centerX, baseline,
                    labelSize, 1.0f - progress, paint.getColor(),
                    1.0f - 0.18f * progress, 1.0f - 0.18f * progress);
            drawSoulMorphText(canvas, newLabel, paint, centerX, baseline,
                    labelSize, progress, paint.getColor(),
                    0.82f + 0.18f * progress, 0.82f + 0.18f * progress);
            return true;
        }
        if ("zoom".equals(mSoulLayerStyle)) {
            float phase = progress < 0.5f ? progress * 2.0f : (progress - 0.5f) * 2.0f;
            String value = progress < 0.5f ? oldLabel : newLabel;
            float alpha = progress < 0.5f ? 1.0f - phase : phase;
            float scale = progress < 0.5f ? 1.0f - phase * 0.9f : 0.1f + phase * 0.9f;
            drawSoulMorphText(canvas, value, paint, centerX, baseline,
                    labelSize, alpha, paint.getColor(), scale, scale);
            return true;
        }
        if ("dissolve".equals(mSoulLayerStyle)) {
            drawSoulMotionText(canvas, oldLabel, paint, centerX, baseline,
                    labelSize, 1.0f - progress, paint.getColor(), 1.0f);
            drawSoulMotionText(canvas, newLabel, paint, centerX, baseline,
                    labelSize, progress, paint.getColor(), 1.0f);
            return true;
        }
        if ("flip".equals(mSoulLayerStyle)) {
            if (progress < 0.5f) {
                float phase = progress * 2.0f;
                drawSoulMotionText(canvas, oldLabel, paint, centerX, baseline,
                        labelSize, 1.0f - phase, paint.getColor(), 1.0f - phase);
            } else {
                float phase = (progress - 0.5f) * 2.0f;
                drawSoulMotionText(canvas, newLabel, paint, centerX, baseline,
                        labelSize, phase, paint.getColor(), phase);
            }
            return true;
        }

        if ("crossfade".equals(mSoulLayerStyle)) {
            drawSoulMotionText(canvas, oldLabel, paint, centerX,
                    baseline - 1.5f * progress, labelSize,
                    1.0f - progress, paint.getColor(), 1.0f);
            drawSoulMotionText(canvas, newLabel, paint, centerX,
                    baseline + 1.5f * (1.0f - progress), labelSize,
                    progress, paint.getColor(), 1.0f);
        } else {
            drawSoulMotionText(canvas, oldLabel, paint, centerX,
                    baseline - lift * progress, labelSize,
                    1.0f - progress, paint.getColor(), 1.0f - progress * 0.08f);
            drawSoulMotionText(canvas, newLabel, paint, centerX,
                    baseline + lift * (1.0f - progress), labelSize,
                    progress, paint.getColor(), 0.92f + progress * 0.08f);
        }
        return true;
    }

    private void animateSoulPreviewEntry(String label) {
        animateSoulPreview(label, true);
    }

    private void animateSoulPreviewSwap(String label) {
        animateSoulPreview(label, false);
    }

    private void animateSoulPreview(String label, boolean entering) {
        if (mPreviewText == null || label == null) return;
        if (!entering && label.equals(mSoulPreviewLabel)) return;
        mSoulPreviewLabel = label;

        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_preview_entry_animation",
                prefs.getString("soulkeys_popup_animation", "bounce"));
        mPreviewText.animate().setListener(null);
        mPreviewText.animate().cancel();
        if ("off".equals(style)) {
            mPreviewText.setAlpha(1.0f);
            mPreviewText.setScaleX(1.0f);
            mPreviewText.setScaleY(1.0f);
            mPreviewText.setTranslationX(0.0f);
            mPreviewText.setTranslationY(0.0f);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float startAlpha = 0.72f;
        float startScale = 0.78f;
        float movement = 6.0f * density;
        long duration = 210L;
        if ("soft".equals(style)) {
            startAlpha = 0.90f;
            startScale = 0.96f;
            movement = 2.0f * density;
            duration = 145L;
        } else if ("fade".equals(style)) {
            startAlpha = 0.0f;
            startScale = 1.0f;
            movement = 0.0f;
            duration = 155L;
        } else if ("slide".equals(style)) {
            startAlpha = 1.0f;
            startScale = 1.0f;
            movement = 14.0f * density;
            duration = 175L;
        } else if ("elastic".equals(style)) {
            startAlpha = 0.78f;
            startScale = 0.58f;
            movement = 5.0f * density;
            duration = 300L;
        } else if ("bounce".equals(style)) {
            startAlpha = 0.84f;
            startScale = 0.70f;
            movement = 7.0f * density;
            duration = 330L;
        }

        duration = Math.max(60L, Math.min(400L,
                prefs.getInt("soulkeys_preview_entry_duration", (int) duration)));
        float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                prefs.getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
        float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                prefs.getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
        startScale = 1.0f + (startScale - 1.0f) * scaleIntensity;
        movement *= movementIntensity;

        String direction = prefs.getString("soulkeys_preview_entry_direction", "up");
        float startX = 0.0f;
        float startY = 0.0f;
        if ("up".equals(direction)) startY = movement;
        else if ("down".equals(direction)) startY = -movement;
        else if ("left".equals(direction)) startX = movement;
        else if ("right".equals(direction)) startX = -movement;

        if (entering) {
            mPreviewText.setAlpha(startAlpha);
            mPreviewText.setScaleX(startScale);
            mPreviewText.setScaleY(startScale);
            mPreviewText.setTranslationX(startX);
            mPreviewText.setTranslationY(startY);
        }

        android.view.ViewPropertyAnimator animation = mPreviewText.animate()
                .alpha(1.0f).scaleX(1.0f).scaleY(1.0f)
                .translationX(0.0f).translationY(0.0f)
                .setDuration(soulMotionDuration("soulkeys_popup_speed", duration));
        if ("soft".equals(style) || "fade".equals(style) || "slide".equals(style)) {
            animation.setInterpolator(new DecelerateInterpolator(1.8f));
        } else if ("bounce".equals(style)) {
            animation.setInterpolator(new BounceInterpolator());
        } else {
            animation.setInterpolator(new OvershootInterpolator(
                    "elastic".equals(style) ? 1.65f : 1.28f));
        }
        String easing = prefs.getString("soulkeys_preview_easing", "system");
        if ("linear".equals(easing)) {
            animation.setInterpolator(new android.view.animation.LinearInterpolator());
        } else if ("decelerate".equals(easing)) {
            animation.setInterpolator(new DecelerateInterpolator(1.8f));
        } else if ("accelerate".equals(easing)) {
            animation.setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f));
        } else if ("bounce".equals(easing)) {
            animation.setInterpolator(new BounceInterpolator());
        } else if ("overshoot".equals(easing)) {
            animation.setInterpolator(new OvershootInterpolator(1.4f));
        }
        animation.start();
    }

    private void dismissSoulPreview() {
        if (mPreviewPopup == null || !mPreviewPopup.isShowing() || mPreviewText == null) {
            resetSoulPreviewAnimation();
            if (mPreviewPopup != null && mPreviewPopup.isShowing()) mPreviewPopup.dismiss();
            return;
        }
        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_preview_exit_animation", "fade");
        mPreviewText.animate().setListener(null);
        mPreviewText.animate().cancel();
        if ("off".equals(style)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                prefs.getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
        float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                prefs.getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
        long exitDuration = Math.max(60L, Math.min(400L,
                prefs.getInt("soulkeys_preview_exit_duration",
                        "soft".equals(style) ? 105 : 145)));
        android.view.ViewPropertyAnimator animation = mPreviewText.animate()
                .alpha(0.0f).setDuration(soulMotionDuration("soulkeys_popup_speed", exitDuration))
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator animator) {
                        resetSoulPreviewAnimation();
                        if (mPreviewPopup != null && mPreviewPopup.isShowing()) {
                            mPreviewPopup.dismiss();
                        }
                    }
                });
        String direction = prefs.getString("soulkeys_preview_exit_direction", "down");
        float distance = ("slide".equals(style) ? 14.0f
                : ("soft".equals(style) ? 2.0f : 6.0f)) * density * movementIntensity;
        float targetX = 0.0f;
        float targetY = 0.0f;
        if ("up".equals(direction)) targetY = -distance;
        else if ("down".equals(direction)) targetY = distance;
        else if ("left".equals(direction)) targetX = -distance;
        else if ("right".equals(direction)) targetX = distance;
        animation.translationX(targetX).translationY(targetY);

        float targetScale = "soft".equals(style) ? 0.96f
                : (("elastic".equals(style) || "bounce".equals(style)) ? 0.78f : 1.0f);
        targetScale = 1.0f + (targetScale - 1.0f) * scaleIntensity;
        animation.scaleX(targetScale).scaleY(targetScale);

        String easing = prefs.getString("soulkeys_preview_easing", "system");
        if ("linear".equals(easing)) {
            animation.setInterpolator(new android.view.animation.LinearInterpolator());
        } else if ("decelerate".equals(easing)) {
            animation.setInterpolator(new DecelerateInterpolator(1.8f));
        } else if ("accelerate".equals(easing)) {
            animation.setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f));
        } else if ("bounce".equals(easing)) {
            animation.setInterpolator(new BounceInterpolator());
        } else if ("overshoot".equals(easing)) {
            animation.setInterpolator(new OvershootInterpolator(1.4f));
        }
        animation.start();
    }

    private void configureSoulPopupAnimation() {
        if (mPreviewPopup == null) return;
        // Animate the preview glyph itself so every selected style affects popup entry.
        // A PopupWindow style animation can only express a small subset of these effects.
        mPreviewPopup.setAnimationStyle(0);
    }

    private void resetSoulPreviewAnimation() {
        if (mPreviewText == null) return;
        android.view.ViewPropertyAnimator animation = mPreviewText.animate();
        animation.setListener(null);
        animation.cancel();
        mSoulPreviewLabel = null;
        mPreviewText.setAlpha(1.0f);
        mPreviewText.setScaleX(1.0f);
        mPreviewText.setScaleY(1.0f);
        mPreviewText.setTranslationX(0.0f);
        mPreviewText.setTranslationY(0.0f);
    }

    private float getSoulPressProgress(Key key) {
        Float value = mSoulPressProgress.get(key);
        return value != null ? value : 0.0f;
    }

    private void animateSoulPressIfNeeded(final Key key) {
        boolean pressed = key.pressed;
        Boolean previousTarget = mSoulPressTargets.get(key);
        if (previousTarget != null && previousTarget == pressed) return;
        if (previousTarget == null && !pressed) {
            mSoulPressProgress.put(key, 0.0f);
            mSoulPressTargets.put(key, false);
            return;
        }

        SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String style = prefs.getString("soulkeys_press_animation",
                prefs.getBoolean("soulkeys_press_scale", true) ? "spring" : "off");
        if ("off".equals(style)) {
            ValueAnimator active = mSoulPressAnimators.remove(key);
            if (active != null) active.cancel();
            mSoulPressProgress.put(key, 0.0f);
            mSoulPressTargets.put(key, pressed);
            return;
        }
        if (!"soft".equals(style) && !"impact".equals(style) && !"bounce".equals(style)
                && !"glow".equals(style) && !"pulse".equals(style)
                && !"tilt".equals(style) && !"squish".equals(style)) style = "spring";
        mSoulPressTargets.put(key, pressed);

        ValueAnimator previous = mSoulPressAnimators.remove(key);
        if (previous != null) previous.cancel();

        float start = getSoulPressProgress(key);
        final float settledProgress = pressed
                ? ("pulse".equals(style) ? 0.58f : 1.0f) : 0.0f;
        ValueAnimator animator;
        if ("spring".equals(style) && pressed) {
            animator = ValueAnimator.ofFloat(start, 1.0f, 0.91f, 1.0f);
        } else if ("spring".equals(style)) {
            animator = ValueAnimator.ofFloat(start, 0.0f, 0.08f, 0.0f);
        } else if ("pulse".equals(style) && pressed) {
            animator = ValueAnimator.ofFloat(start, 1.0f, settledProgress);
        } else {
            animator = ValueAnimator.ofFloat(start, settledProgress);
        }
        if ("spring".equals(style)) {
            animator.setDuration(soulMotionDuration("soulkeys_press_speed", pressed ? 245L : 215L));
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
        } else {
            animator.setDuration(soulMotionDuration("soulkeys_press_speed", pressed
                    ? ("impact".equals(style) ? 68L : ("soft".equals(style) ? 112L
                            : ("pulse".equals(style) ? 235L : 96L)))
                    : ("impact".equals(style) ? 150L : ("soft".equals(style) ? 150L
                            : ("bounce".equals(style) ? 205L : 185L)))));
            if (pressed && "bounce".equals(style)) {
                animator.setInterpolator(new BounceInterpolator());
            } else if (pressed) {
                animator.setInterpolator(new DecelerateInterpolator(
                        "impact".equals(style) ? 2.8f : 1.9f));
            } else {
                animator.setInterpolator(new DecelerateInterpolator(2.1f));
            }
        }
        final ValueAnimator trackedAnimator = animator;
        animator.addUpdateListener(value -> {
            mSoulPressProgress.put(key, (Float) value.getAnimatedValue());
            if (mKeyboard != null) invalidateKey(key);
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (mSoulPressAnimators.get(key) == trackedAnimator) {
                    mSoulPressAnimators.remove(key);
                    mSoulPressProgress.put(key, settledProgress);
                    if (mKeyboard != null) invalidateKey(key);
                }
            }
        });
        mSoulPressAnimators.put(key, animator);
        animator.start();
    }

    private void cancelSoulMotionAnimations() {
        cancelSoulShiftAnimation();
        cancelSoulLayerAnimation();
        cancelSoulPressAnimations();
        resetSoulPreviewAnimation();
    }
"""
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

    detach_anchor = """    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();"""
    source = replace_once(source, detach_anchor,
                          """    public void onDetachedFromWindow() {
        cancelSoulMotionAnimations();
        super.onDetachedFromWindow();""",
                          "view detach animation cleanup")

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
        long elapsed = android.os.SystemClock.uptimeMillis() - mSoulKeysPreviewShownAt;
        long maximumVisible = Math.max(200L, Math.min(2000L,
                previewPrefs.getInt("soulkeys_preview_max_duration", 900)));
        if (!previewPrefs.getBoolean("soulkeys_preview_hold_visible", true)) {
            mHandler.scheduleMaximumPreviewDismiss(Math.max(0L, maximumVisible - elapsed));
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
