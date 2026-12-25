#!/usr/bin/env python3
"""Inject the SoulKeys sound engine into the disposable upstream build tree."""

from __future__ import annotations

from pathlib import Path


def fail(message: str) -> None:
    raise SystemExit(f"[ERROR] {message}")


def replace_once(source: str, old: str, new: str, message: str) -> str:
    count = source.count(old)
    if count != 1:
        fail(f"{message}: expected one anchor, found {count}")
    return source.replace(old, new)


def prepare_sound(java_dir: Path) -> None:
    """Connect the app-owned SoundPool manager to the real IME key lifecycle."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    if not ime.is_file():
        fail(f"Cannot install sound manager: missing {ime}")

    text = ime.read_text(encoding="utf-8")

    field_anchor = "    private AudioManager mAudioManager;"
    field_replacement = field_anchor + """
    // SoulKeys owns its low-latency, selectable sound-pack playback.
    private SoulKeysSoundManager mSoulKeysSoundManager;
"""
    text = replace_once(text, field_anchor, field_replacement,
                        "Could not add the SoulKeys sound manager field")

    create_anchor = """        super.onCreate();
        sInstance = this;"""
    create_replacement = """        super.onCreate();
        mSoulKeysSoundManager = new SoulKeysSoundManager(getApplicationContext());
        sInstance = this;"""
    text = replace_once(text, create_anchor, create_replacement,
                        "Could not initialize the SoulKeys sound manager")

    destroy_anchor = """    public void onDestroy() {
        if (mUserDictionary != null) {"""
    destroy_replacement = """    public void onDestroy() {
        if (mSoulKeysSoundManager != null) {
            mSoulKeysSoundManager.release();
            mSoulKeysSoundManager = null;
        }
        if (mUserDictionary != null) {"""
    text = replace_once(text, destroy_anchor, destroy_replacement,
                        "Could not release the SoulKeys sound manager")

    load_anchor = '        mSoundOn = sp.getBoolean(PREF_SOUND_ON, false);'
    load_replacement = load_anchor + """
        if (mSoulKeysSoundManager != null) {
            mSoulKeysSoundManager.configure(sp);
        }"""
    text = replace_once(text, load_anchor, load_replacement,
                        "Could not configure sound settings during IME startup")

    pref_anchor = """        // Apply globally handled shared prefs
        sKeyboardSettings.sharedPreferenceChanged(sharedPreferences, key);"""
    pref_replacement = """        // Keep sound configuration cached outside the per-key press path.
        if (mSoulKeysSoundManager != null) {
            mSoulKeysSoundManager.configure(sharedPreferences);
        }
        if ("sound_on".equals(key)) {
            mSoundOn = sharedPreferences.getBoolean("sound_on", false);
        }

        // Apply globally handled shared prefs
        sKeyboardSettings.sharedPreferenceChanged(sharedPreferences, key);"""
    text = replace_once(text, pref_anchor, pref_replacement,
                        "Could not refresh sound settings after preference changes")

    click_anchor = """    private void playKeyClick(int primaryCode) {
        // if mAudioManager is null, we don't have the ringer state yet
        // mAudioManager will be set by updateRingerMode
        if (mAudioManager == null) {
            if (mKeyboardSwitcher.getInputView() != null) {
                updateRingerMode();
            }
        }
        if (mSoundOn && !mSilentMode) {
            // FIXME: Volume and enable should come from UI settings
            // FIXME: These should be triggered after auto-repeat logic
            int sound = AudioManager.FX_KEYPRESS_STANDARD;
            switch (primaryCode) {
            case Keyboard.KEYCODE_DELETE:
                sound = AudioManager.FX_KEYPRESS_DELETE;
                break;
            case ASCII_ENTER:
                sound = AudioManager.FX_KEYPRESS_RETURN;
                break;
            case ASCII_SPACE:
                sound = AudioManager.FX_KEYPRESS_SPACEBAR;
                break;
            }
            mAudioManager.playSoundEffect(sound, getKeyClickVolume());
        }
    }"""
    click_replacement = """    private void playKeyClick(int primaryCode) {
        // Keep Android's ringer-mode policy, but delegate the actual sound to
        // SoulKeys. The manager uses preloaded SoundPool samples and never
        // performs file I/O or preference reads on this per-press path.
        if (mAudioManager == null && mKeyboardSwitcher.getInputView() != null) {
            updateRingerMode();
        }
        if (mSoundOn && !mSilentMode && mSoulKeysSoundManager != null) {
            mSoulKeysSoundManager.play(primaryCode);
        }
    }"""
    text = replace_once(text, click_anchor, click_replacement,
                        "Could not replace the upstream system key-click implementation")

    press_old = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }"""
    press_new = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
        }"""
    text = replace_once(text, press_old, press_new,
                        "Could not move key sounds out of the touch-down callback")

    on_key_anchor = """        mLastKeyTime = when;
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    on_key_replacement = """        mLastKeyTime = when;
        // Sound follows actual key dispatch, including each auto-repeat tick.
        // The sliding-input guard avoids clicks while the pointer glides.
        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            playKeyClick(primaryCode);
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    text = replace_once(text, on_key_anchor, on_key_replacement,
                        "Could not play key sounds for each repeat dispatch")


    # Preserve click timing on the initial key-down. Repeats are separate
    # dispatches in PointerTracker, so report those without re-running onPress
    # (which also drives modifier/chording state and haptics).
    base_view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    base_text = base_view.read_text(encoding="utf-8")
    listener_anchor = "        void onRelease(int primaryCode);"
    listener_replacement = """        /** Called for each key repeat after the initial press. */
        void onKeyRepeat(int primaryCode);

""" + listener_anchor
    base_text = replace_once(base_text, listener_anchor, listener_replacement,
                             "Could not extend the keyboard repeat callback")

    mini_press_anchor = """            public void onPress(int primaryCode) {
                mKeyboardActionListener.onPress(primaryCode);
            }"""
    mini_press_replacement = """            public void onKeyRepeat(int primaryCode) {
                mKeyboardActionListener.onKeyRepeat(primaryCode);
            }

""" + mini_press_anchor
    base_text = replace_once(base_text, mini_press_anchor, mini_press_replacement,
                             "Could not forward the repeat callback from mini-keyboard")
    base_view.write_text(base_text, encoding="utf-8")

    pointer = java_dir / "org/pocketworkstation/pckeyboard/PointerTracker.java"
    pointer_text = pointer.read_text(encoding="utf-8")
    down_repeat_anchor = """            if (mKeys[keyIndex].repeatable) {
                repeatKey(keyIndex);
                mHandler.startKeyRepeatTimer(mDelayBeforeKeyRepeatStart, keyIndex, this);"""
    down_repeat_replacement = """            if (mKeys[keyIndex].repeatable) {
                // The first dispatch is covered by onPress; only timer ticks
                // after this initial character are repeat sounds.
                repeatKey(keyIndex, false);
                mHandler.startKeyRepeatTimer(mDelayBeforeKeyRepeatStart, keyIndex, this);"""
    pointer_text = replace_once(pointer_text, down_repeat_anchor, down_repeat_replacement,
                                "Could not distinguish the initial repeatable-key dispatch")

    repeat_method_anchor = """    public void repeatKey(int keyIndex) {
        Key key = getKey(keyIndex);
        if (key != null) {
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    repeat_method_replacement = """    public void repeatKey(int keyIndex) {
        repeatKey(keyIndex, true);
    }

    private void repeatKey(int keyIndex, boolean repeated) {
        Key key = getKey(keyIndex);
        if (key != null) {
            if (repeated && mListener != null && key.codes != null) {
                mListener.onKeyRepeat(key.getPrimaryCode());
            }
            // While key is repeating, because there is no need to handle multi-tap key, we can
            // pass -1 as eventTime argument.
            detectAndSendKey(keyIndex, key.x, key.y, -1);
        }
    }"""
    pointer_text = replace_once(pointer_text, repeat_method_anchor, repeat_method_replacement,
                                "Could not add the repeat-specific keyboard callback")
    pointer.write_text(pointer_text, encoding="utf-8")

    on_release_anchor = "    public void onRelease(int primaryCode) {"
    repeat_callback = """    public void onKeyRepeat(int primaryCode) {
        // Preserve the original key-down click, and add one click per timer tick.
        // Sliding input is intentionally silent, just like the initial press.
        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            playKeyClick(primaryCode);
        }
    }

"""
    text = replace_once(text, on_release_anchor, repeat_callback + on_release_anchor,
                        "Could not add the LatinIME repeat-sound callback")

    ime.write_text(text, encoding="utf-8")
