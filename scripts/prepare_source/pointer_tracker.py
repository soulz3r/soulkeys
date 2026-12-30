"""Pointer tracker repeat timing and cancellation integration."""

from .common import *


def prepare_pointer_tracker(java_dir: Path) -> None:
    tracker = java_dir / "org/pocketworkstation/pckeyboard/PointerTracker.java"
    tracker_text = tracker.read_text(encoding="utf-8")
    tracker_import = "import android.content.res.Resources;\n"
    if tracker_text.count(tracker_import) != 1:
        fail("Could not locate PointerTracker resource imports")
    tracker_text = tracker_text.replace(
        tracker_import,
        "import android.content.Context;\n"
        "import android.content.SharedPreferences;\n"
        "import android.preference.PreferenceManager;\n"
        + tracker_import,
    )
    tracker_signature = "Resources res, boolean slideKeyHack)"
    if tracker_text.count(tracker_signature) != 1:
        fail("Could not locate PointerTracker constructor signature")
    tracker_text = tracker_text.replace(
        tracker_signature,
        "Resources res, boolean slideKeyHack, Context context)",
    )
    tracker_delay = "mDelayBeforeKeyRepeatStart = res.getInteger(R.integer.config_delay_before_key_repeat_start);"
    if tracker_text.count(tracker_delay) != 1:
        fail("Could not locate the initial repeat delay assignment")
    tracker_text = tracker_text.replace(
        tracker_delay,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mDelayBeforeKeyRepeatStart = Math.max(200, Math.min(800,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_start_delay\",\n"
        "                        res.getInteger(R.integer.config_delay_before_key_repeat_start))));",
    )

    tracker_class_anchor = "public class PointerTracker {"
    if tracker_text.count(tracker_class_anchor) != 1:
        fail("Could not locate PointerTracker class for normalized repeat callbacks")
    tracker_text = tracker_text.replace(
        tracker_class_anchor,
        tracker_class_anchor + """
    public interface OnRepeatKeyListener {
        void onKeyRepeat(int primaryCode);
        void onKeyPressPosition(int pointerId, int primaryCode, int x, int y);
        void onKeyReleaseSnapshot(int pointerId, int primaryCode);
        void onKeyReleasePosition(int pointerId, int primaryCode);
    }
""",
    )

    repeat_key_anchor = """    public void repeatKey(int keyIndex) {
        Key key = getKey(keyIndex);
        if (key != null) {
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    repeat_key_replacement = """    public void repeatKey(int keyIndex) {
        Key key = getKey(keyIndex);
        if (key != null) {
            if (mIsRepeatableKey && mListener instanceof OnRepeatKeyListener) {
                ((OnRepeatKeyListener) mListener).onKeyRepeat(key.getPrimaryCode());
            }
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    if tracker_text.count(repeat_key_anchor) != 1:
        fail("Could not locate PointerTracker repeat dispatch")
    tracker_text = tracker_text.replace(repeat_key_anchor, repeat_key_replacement)
    down_anchor = """        showKeyPreviewAndUpdateKey(keyIndex);
    }"""
    down_replacement = """        showKeyPreviewAndUpdateKey(keyIndex);
        if (mListener instanceof OnRepeatKeyListener) {
            int primaryCode = isValidKeyIndex(keyIndex) && mKeys[keyIndex].codes != null
                    ? mKeys[keyIndex].getPrimaryCode() : -1;
            ((OnRepeatKeyListener) mListener).onKeyPressPosition(
                    mPointerId, primaryCode, x, y);
        }
    }"""
    if tracker_text.count(down_anchor) != 1:
        fail("Could not locate PointerTracker down-position callback")
    tracker_text = tracker_text.replace(down_anchor, down_replacement)

    move_anchor = """        showKeyPreviewAndUpdateKey(keyState.getKeyIndex());
    }"""
    move_replacement = """        showKeyPreviewAndUpdateKey(keyState.getKeyIndex());
        if (mListener instanceof OnRepeatKeyListener) {
            int activeKeyIndex = keyState.getKeyIndex();
            int primaryCode = isValidKeyIndex(activeKeyIndex)
                    && mKeys[activeKeyIndex].codes != null
                    ? mKeys[activeKeyIndex].getPrimaryCode() : -1;
            ((OnRepeatKeyListener) mListener).onKeyPressPosition(
                    mPointerId, primaryCode, x, y);
        }
    }"""
    if tracker_text.count(move_anchor) != 1:
        fail("Could not locate PointerTracker move-position callback")
    tracker_text = tracker_text.replace(move_anchor, move_replacement)

    up_anchor = """        if (!mIsRepeatableKey) {
            detectAndSendKey(keyIndex, x, y, eventTime);
        }

        if (isValidKeyIndex(keyIndex))"""
    up_replacement = """        if (!mIsRepeatableKey && mListener instanceof OnRepeatKeyListener) {
            int primaryCode = isValidKeyIndex(keyIndex) && mKeys[keyIndex].codes != null
                    ? mKeys[keyIndex].getPrimaryCode() : -1;
            ((OnRepeatKeyListener) mListener).onKeyReleaseSnapshot(
                    mPointerId, primaryCode);
        }
        if (!mIsRepeatableKey) {
            detectAndSendKey(keyIndex, x, y, eventTime);
        }
        if (mListener instanceof OnRepeatKeyListener) {
            ((OnRepeatKeyListener) mListener).onKeyReleasePosition(
                    mPointerId,
                    isValidKeyIndex(keyIndex) && mKeys[keyIndex].codes != null
                            ? mKeys[keyIndex].getPrimaryCode() : -1);
        }

        if (isValidKeyIndex(keyIndex))"""
    up_replacement = """        if (!mIsRepeatableKey) {
            detectAndSendKey(keyIndex, x, y, eventTime);
        }
        if (mListener instanceof OnRepeatKeyListener) {
            ((OnRepeatKeyListener) mListener).onKeyReleasePosition(
                    mPointerId,
                    isValidKeyIndex(keyIndex) && mKeys[keyIndex].codes != null
                            ? mKeys[keyIndex].getPrimaryCode() : -1);
        }

        if (isValidKeyIndex(keyIndex))"""
    if tracker_text.count(up_anchor) != 1:
        fail("Could not locate PointerTracker release-position callback")
    tracker_text = tracker_text.replace(up_anchor, up_replacement)

    cancel_anchor = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
    }"""
    cancel_replacement = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
        if (mListener instanceof OnRepeatKeyListener) {
            ((OnRepeatKeyListener) mListener).onKeyReleasePosition(mPointerId, -1);
        }
        if (mListener != null) mListener.onCancel();
    }"""
    if tracker_text.count(cancel_anchor) != 1:
        fail("Could not locate PointerTracker cancellation callback")
    tracker_text = tracker_text.replace(cancel_anchor, cancel_replacement)
    tracker.write_text(tracker_text, encoding="utf-8")
