"""LatinKeyboardBaseView imports and keyboard repeat setup."""

from .common import *


def prepare_base_view_setup(base_text: str) -> str:
    base_text = base_view.read_text(encoding="utf-8")
    import_anchor = "import android.graphics.PorterDuff;\n"
    if base_text.count(import_anchor) != 1:
        fail("Could not locate graphics imports for key settings")
    base_text = base_text.replace(
        import_anchor,
        import_anchor + "import android.graphics.Path;\nimport android.graphics.RectF;\n"
        + "import android.content.SharedPreferences;\n"
        + "import android.preference.PreferenceManager;\n",
    )

    repeat_interval_anchor = "mKeyRepeatInterval = res.getInteger(R.integer.config_key_repeat_interval);"
    if base_text.count(repeat_interval_anchor) != 1:
        fail("Could not locate the repeat interval assignment")
    base_text = base_text.replace(
        repeat_interval_anchor,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mKeyRepeatInterval = Math.max(25, Math.min(120,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_interval\",\n"
        "                        res.getInteger(R.integer.config_key_repeat_interval))));",
    )

    tracker_call = "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack());"
    if base_text.count(tracker_call) != 1:
        fail("Could not locate PointerTracker construction")
    base_text = base_text.replace(
        tracker_call,
        "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack(), getContext());",
    )
    return base_text
