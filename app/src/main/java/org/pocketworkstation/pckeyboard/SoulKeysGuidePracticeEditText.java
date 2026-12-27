package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.HorizontalScrollView;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

    final class SoulKeysGuidePracticeEditText extends EditText {
        private final SoulKeysGuidePractice.Trace trace;
        private boolean inputConnectionOperation;
        private boolean suppressSelectionTracking;
        private int initialSelectionStart;
        private int initialSelectionEnd;
        private boolean firstFocusTouch;
        private boolean firstPracticeTouch = true;

        SoulKeysGuidePracticeEditText(android.content.Context context,
                SoulKeysGuidePractice.Trace trace) {
            super(context);
            this.trace = trace;
        }

        void resetPracticeState(SoulKeysGuidePractice.EditorState state) {
            initialSelectionStart = state.selectionStart;
            initialSelectionEnd = state.selectionEnd;
            firstPracticeTouch = true;
            firstFocusTouch = false;
            suppressSelectionTracking = true;
            setText(state.text);
            setSelection(state.selectionStart, state.selectionEnd);
            trace.reset();
            suppressSelectionTracking = false;
        }

        void restorePracticeState(String text, int selectionStart, int selectionEnd,
                String traceSnapshot) {
            String value = text == null ? "" : text;
            int start = Math.max(0, Math.min(value.length(), selectionStart));
            int end = Math.max(0, Math.min(value.length(), selectionEnd));
            initialSelectionStart = start;
            initialSelectionEnd = end;
            firstPracticeTouch = false;
            firstFocusTouch = false;
            suppressSelectionTracking = true;
            setText(value);
            setSelection(start, end);
            trace.restore(traceSnapshot);
            suppressSelectionTracking = false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event != null && event.getAction() == MotionEvent.ACTION_DOWN
                    && firstPracticeTouch) {
                firstFocusTouch = true;
                suppressSelectionTracking = true;
            }
            boolean handled = super.onTouchEvent(event);
            if (firstFocusTouch && event != null
                    && (event.getAction() == MotionEvent.ACTION_UP
                            || event.getAction() == MotionEvent.ACTION_CANCEL)) {
                setSelection(initialSelectionStart, initialSelectionEnd);
                trace.reset();
                suppressSelectionTracking = false;
                firstFocusTouch = false;
                firstPracticeTouch = false;
            }
            return handled;
        }

        @Override
        protected void onSelectionChanged(int selStart, int selEnd) {
            super.onSelectionChanged(selStart, selEnd);
            // EditText can dispatch virtual callbacks from its superclass constructor,
            // before this subclass receives and stores its trace instance.
            if (trace != null && !suppressSelectionTracking && !inputConnectionOperation) {
                trace.recordExternalSelectionChange();
                notifyPracticeChanged();
            }
        }

        @Override
        protected void onTextChanged(CharSequence text, int start, int lengthBefore,
                int lengthAfter) {
            super.onTextChanged(text, start, lengthBefore, lengthAfter);
            if (!suppressSelectionTracking) notifyPracticeChanged();
        }

        private Runnable practiceChangeListener;

        void setPracticeChangeListener(Runnable listener) {
            practiceChangeListener = listener;
        }

        private void notifyPracticeChanged() {
            if (practiceChangeListener != null) practiceChangeListener.run();
        }

        @Override
        public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
            InputConnection target = super.onCreateInputConnection(outAttrs);
            if (target == null) return null;
            outAttrs.privateImeOptions = "com.soulz3r.soulkeys.GUIDE_PRACTICE";
            return new InputConnectionWrapper(target, false) {
                @Override
                public boolean setSelection(int start, int end) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.setSelection(start, end);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordSelection();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean commitText(CharSequence text, int newCursorPosition) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.commitText(text, newCursorPosition);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean setComposingText(CharSequence text, int newCursorPosition) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.setComposingText(text, newCursorPosition);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean deleteSurroundingText(int beforeLength, int afterLength) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.deleteSurroundingText(beforeLength, afterLength);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean deleteSurroundingTextInCodePoints(
                        int beforeLength, int afterLength) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.deleteSurroundingTextInCodePoints(
                                beforeLength, afterLength);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean sendKeyEvent(KeyEvent event) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.sendKeyEvent(event);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted && event != null && event.getAction() == KeyEvent.ACTION_DOWN) {
                        trace.recordKeyEvent();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean performPrivateCommand(
                        String action, android.os.Bundle data) {
                    if ("com.soulz3r.soulkeys.GUIDE_PRACTICE_COMMAND".equals(action)
                            && data != null) {
                        trace.recordCommand(data.getString("command"));
                        notifyPracticeChanged();
                        return true;
                    }
                    return super.performPrivateCommand(action, data);
                }

                @Override
                public boolean performContextMenuAction(int id) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.performContextMenuAction(id);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }
            };
        }
    }
