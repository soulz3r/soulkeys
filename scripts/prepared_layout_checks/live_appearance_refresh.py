"""Live keyboard appearance preference refresh checks."""

from .common import *


for marker in (
    "mSoulAppearancePreferences.registerOnSharedPreferenceChangeListener(",
    "mSoulAppearancePreferences.unregisterOnSharedPreferenceChangeListener(",
    'key.startsWith("soulkeys_key_")',
    'key.startsWith("soulkeys_hint_")',
    'key.startsWith("soulkeys_press_")',
    "invalidateAllKeys();",
):
    if marker not in view_source:
        sys.exit("Live keyboard does not refresh saved appearance settings: " + marker)
appearance_attach_start = view_source.find("protected void onAttachedToWindow()")
appearance_register_call = view_source.find(
    "registerOnSharedPreferenceChangeListener", appearance_attach_start)
appearance_register = view_source.find(
    "mSoulAppearancePreferenceListener", appearance_register_call)
appearance_detach_start = view_source.find("public void onDetachedFromWindow()")
appearance_unregister_call = view_source.find(
    "unregisterOnSharedPreferenceChangeListener", appearance_detach_start)
appearance_unregister = view_source.find(
    "mSoulAppearancePreferenceListener", appearance_unregister_call)
appearance_detach_super = view_source.find(
    "super.onDetachedFromWindow();", appearance_detach_start)
if not (0 <= appearance_attach_start < appearance_register
        and appearance_detach_start < appearance_unregister < appearance_detach_super):
    sys.exit("Appearance preference listener must be registered and released with the keyboard view lifecycle.")
if "post(() -> {\n                if (isAttachedToWindow()) invalidateAllKeys();\n            });" not in view_source:
    sys.exit("Appearance preference changes must invalidate the full key buffer on the view queue.")
