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

if "host.pinPagePreview(previewCard)" not in appearance_pages_source:
    sys.exit("Appearance settings must pin the responsive preview above scrolling controls.")
if "addAppearancePreview(root)" in key_style_pages_source or "pinPagePreview(" in key_style_pages_source:
    sys.exit("Key customization controls must not be displaced by the pinned full-keyboard preview.")

for marker in (
        'getString("soulkeys_key_override_target", null)',
        "SoulKeysKeyIdentity.sampleLabelForClass(selected)",
        "public static String sampleLabelForClass(String keyClass)",
        'commonKeys = {"q", "a", "code:10", "code:32", "Tab", "code:-1"}',
        'commonKeyLabels = {"Q", "A", "Enter", "Space", "Tab", "Shift"}',
        'if ("modifier".equals(keyClass)) return "code:-1";',
        'if ("action".equals(keyClass)) return "code:10";',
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
        "isActionLabel(label) || code == 10 || code == 13"):
    if marker not in key_style_source:
        sys.exit("Individual-key override resolution is missing code/label inheritance: " + marker)

if "public static String classForLabel(String label)" not in key_identity_source:
    sys.exit("Individual-key class inheritance needs a pure key-label classifier.")

for marker in (
        "horizontalPadding = Math.min(host.dp(keyStyle.paddingX)",
        "verticalPadding = Math.min(host.dp(keyStyle.paddingY)",
        "bounds.set(left + horizontalPadding, top + verticalPadding",
        "host.dp(keyStyle.shadow * 0.35f)",
        'if (code == 10 || code == 13) return "↵";',
        'if (code == -1) return "⇧";'):
    if marker not in key_press_preview_source:
        sys.exit("Keypress preview is missing physical key geometry or code-label mapping: " + marker)
