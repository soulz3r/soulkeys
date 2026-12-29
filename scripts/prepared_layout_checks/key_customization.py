"""End-to-end checks for visible key-class and individual-key customization."""

from .common import *


appearance_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearancePages.java"
).read_text(encoding="utf-8")
key_style_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStylePages.java"
).read_text(encoding="utf-8")
key_style_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java"
).read_text(encoding="utf-8")
key_identity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentity.java"
).read_text(encoding="utf-8")
key_press_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
).read_text(encoding="utf-8")
activity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")

if "host.pinPagePreview(previewCard)" not in appearance_pages_source:
    sys.exit("Appearance settings must pin the responsive preview above scrolling controls.")
if "addAppearancePreview(root)" in key_style_pages_source or "pinPagePreview(" in key_style_pages_source:
    sys.exit("Key customization controls must not be displaced by the pinned full-keyboard preview.")

for marker in (
        'SoulKeysPreferences.getString(host.prefs, "soulkeys_key_override_target", null)',
        "SoulKeysKeyIdentity.sampleLabelForClass(selected)",
        '.remove("soulkeys_key_override_target").apply()',
        'commonKeys = {"code:113", "code:97", "@", "code:49", "code:10", "code:32", "Tab", "code:-1"}',
        'commonKeyLabels = {"Q", "A", "@", "1", "Enter", "Space", "Tab", "Shift"}',
        '"KEY CLASS"',
        '"INDIVIDUAL KEY OVERRIDE"',
        '"Load individual key settings"',
        '"LIVE KEYPRESS PREVIEW"',
        "String resolvedKeyClass = SoulKeysKeyIdentity.classForLabel(keyLabel)",
        "final String inheritedKeyClass = resolvedKeyClass == null ? selected : resolvedKeyClass",
        "classString(host.prefs, inheritedKeyClass",
        "addPressAnimationControls(keyStyle, null, keyLabel, inheritedKeyClass)",
        "host.motionPreview.playKeyStyle(inheritedKeyClass, keyLabel)"):
    if marker not in key_style_pages_source:
        sys.exit("Key customization controls are not immediately discoverable: " + marker)

if not (key_style_pages_source.find('"KEY CLASS"')
        < key_style_pages_source.find('"INDIVIDUAL KEY OVERRIDE"')
        < key_style_pages_source.find('"LIVE KEYPRESS PREVIEW"')):
    sys.exit("Key-class, individual-key and live-preview sections must render in a stable order.")

for marker in (
        "SoulKeysKeyIdentity.classForLabel(keyLabel)",
        "keyOverrides.optJSONObject(codeId)",
        "keyOverrides.optJSONObject(keyId(key))",
        "keyOverrides.optJSONObject(keyId(key.shiftLabel.toString()))",
        "isActionLabel(label) || code == 10 || code == 13",
        '"⌫".equals(label)', '"↵".equals(label)', '"⏎".equals(label)'):
    if marker not in key_style_source:
        sys.exit("Individual-key override resolution is missing code/label inheritance: " + marker)

for marker in (
        "public static String classForLabel(String label)",
        "public static String sampleLabelForClass(String keyClass)",
        'if ("modifier".equals(keyClass)) return "code:-1";',
        'if ("action".equals(keyClass)) return "code:10";',
        'if ("space".equals(keyClass)) return "code:32";'):
    if marker not in key_identity_source:
        sys.exit("Individual-key class inference or sample selection is incomplete: " + marker)

for marker in (
        "PAGE_APPEARANCE_CLASSES.equals(requestedPage)",
        "PAGE_APPEARANCE_CLASSES.equals(page)",
        "buildAppearanceDetail(root, page);"):
    if marker not in activity_source:
        sys.exit("Key customization Settings navigation is missing: " + marker)
if "new SoulKeysSettingsKeyStylePages(host).buildKeyClassEditor(root);" not in appearance_pages_source:
    sys.exit("Appearance page does not render the key-class customization editor.")

for marker in (
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_gap")',
        'bounds.set(left + globalGap, top + globalGap',
        "bounds.inset(horizontalPadding, verticalPadding)",
        "Math.min(host.dp(keyStyle.radius)",
        'if (code == 10 || code == 13) return "↵";',
        'if (code == 32) return "Space";',
        'if (code == -1) return "⇧";'):
    if marker not in key_press_preview_source:
        sys.exit("Keypress preview is missing physical key geometry or code-label mapping: " + marker)
