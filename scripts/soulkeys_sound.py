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

    # Sound is tied to key dispatch, not onPress. PointerTracker calls onKey
    # once for the initial character and once per auto-repeat tick; onPress is
    # intentionally retained only for one-shot haptic and modifier handling.
    on_key_start_anchor = "    public void onKey(int primaryCode, int[] keyCodes, int x, int y) {"
    on_key_end_anchor = "    public void onRelease(int primaryCode) {"
    start = text.find(on_key_start_anchor)
    end = text.find(on_key_end_anchor, start + len(on_key_start_anchor))
    if start < 0 or end < 0:
        fail("Could not locate LatinIME.onKey method for sound dispatch")
    on_key_text = text[start:end]
    on_key_anchor = "        mLastKeyTime = when;"
    on_key_replacement = """        mLastKeyTime = when;
        // Sound follows the actual key dispatch, including every auto-repeat.
        // The sliding-input guard avoids clicks while the pointer glides.
        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            playKeyClick(primaryCode);
        }"""
    on_key_text = replace_once(on_key_text, on_key_anchor, on_key_replacement,
                               "Could not play key sounds for each repeat dispatch")
    # Preserve the entire source tail, including onRelease() and all methods
    # that follow it. Using text[end] here would append one character only
    # and silently truncate LatinIME.java.
    text = text[:start] + on_key_text + text[end:]
    if on_key_end_anchor not in text or "static int getHeight(" not in text:
        fail("Key-sound injection truncated the LatinIME source after onKey")
    ime.write_text(text, encoding="utf-8")
