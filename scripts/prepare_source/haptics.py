"""Haptic source integration."""

from .common import *


def prepare_haptics(java_dir: Path) -> None:
    """Apply configurable duration and amplitude to initial keypress haptics."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    source = ime.read_text(encoding="utf-8")
    vibrator_import = "import android.os.Vibrator;\n"
    if source.count(vibrator_import) != 1:
        fail("Could not locate the LatinIME Vibrator import")
    source = source.replace(
        vibrator_import,
        vibrator_import + "import android.os.VibrationEffect;\n",
    )
    old = """    private void vibrate() {
        if (!mVibrateOn) {
            return;
        }
        vibrate(mVibrateLen);
    }"""
    new = """    private void vibrate() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (!prefs.getBoolean("vibrate_on", mVibrateOn)) return;
        int duration = Math.max(8, Math.min(50,
                prefs.getInt("soulkeys_haptic_duration", 18)));
        int strength = Math.max(10, Math.min(100,
                prefs.getInt("soulkeys_haptic_strength", 65)));
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            int amplitude = Math.max(1, Math.min(255, Math.round(strength * 2.55f)));
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude));
            } else {
                vibrator.vibrate(duration);
            }
            return;
        }
        vibrate(duration);
    }"""
    if source.count(old) != 1:
        fail("Could not locate the LatinIME haptic feedback method")
    source = source.replace(old, new)
    ime.write_text(source, encoding="utf-8")
