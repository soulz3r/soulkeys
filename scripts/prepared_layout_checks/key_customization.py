"""End-to-end checks for visible key-class and individual-key customization."""

from .common import *


appearance_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearancePages.java"
).read_text(encoding="utf-8")
key_style_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStylePages.java"
).read_text(encoding="utf-8")
key_style_controls_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStyleControls.java"
).read_text(encoding="utf-8")
key_style_pages_source += "\\n" + key_style_controls_source
key_style_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java"
).read_text(encoding="utf-8")
key_identity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentity.java"
).read_text(encoding="utf-8")
key_press_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyPressPreviewRenderer.java"
).read_text(encoding="utf-8")
keyboard_preview_model_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardPreviewModel.java"
).read_text(encoding="utf-8")
activity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")
override_test_source = (
    base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentityTest.java"
).read_text(encoding="utf-8")

if ("previewCard.addView(host.themePreviewView" not in appearance_pages_source
        or "host.pinPagePreview(previewCard)" in appearance_pages_source):
    sys.exit("Appearance keyboard preview must be visible inside the page's scrolling content.")
if ("addAppearancePreviewSafely(root)" not in key_style_pages_source
        or "host.addAppearancePreview(root)" not in key_style_pages_source
        or "pinPagePreview(" in key_style_pages_source):
    sys.exit("Both key-customization editors must include their live keyboard preview inline.")

for marker in (
        "String storedKeyLabel = SoulKeysPreferences.getString(",
        '"soulkeys_key_override_target", null)',
        "SoulKeysKeyIdentity.sampleLabelForClass(selected)",
        '.remove("soulkeys_key_override_target").apply()',
        "String[] commonKeys = {",
        '"code:113", "code:97", "@", "code:49", "code:10",',
        '"code:32", "Tab", "code:-1"};',

        'commonKeyLabels = {"Q", "A", "@", "1", "Enter", "Space", "Tab", "Shift"}',
        '"KEY CLASS"',
        '"INDIVIDUAL KEY OVERRIDE"',
        '"Load individual key settings"',
        '"LIVE KEYPRESS PREVIEW"',
        "String resolvedKeyClass = SoulKeysKeyIdentity.classForLabel(keyLabel)",
        "final String inheritedKeyClass = resolvedKeyClass == null ? selected : resolvedKeyClass",
        "classString(host.prefs, inheritedKeyClass",
        "addPressAnimationControls(keyStyle, null, keyLabel, inheritedKeyClass)",
        "addKeyStylePreview(root, inheritedKeyClass, keyLabel)",
        "host.motionPreview.playKeyStyle(keyClass, keyLabel)"):
    if marker not in key_style_pages_source:
        sys.exit("Key customization controls are not immediately discoverable: " + marker)

class_builder_start = key_style_pages_source.find(
    "private void buildKeyClassEditorContent(LinearLayout root)")
individual_builder_start = key_style_pages_source.find(
    "private void buildIndividualKeyEditorContent(LinearLayout root)")
individual_builder_end = key_style_pages_source.find(
    "private int classIndex(", individual_builder_start)
class_builder_source = key_style_pages_source[class_builder_start:individual_builder_start]
individual_builder_source = key_style_pages_source[individual_builder_start:individual_builder_end]
if (class_builder_start < 0 or individual_builder_start <= class_builder_start
        or "addClassSelector(root, selected," not in class_builder_source
        or class_builder_source.find("addKeyStylePreview(root, selected, null)")
                <= class_builder_source.find("addClassSelector(root, selected,")):
    sys.exit("Key-class selector must be added before its live keyboard and keypress previews.")
if (individual_builder_end < 0
        or "addClassSelector(root, selected," not in individual_builder_source
        or individual_builder_source.find('"INDIVIDUAL KEY OVERRIDE"')
                < individual_builder_source.find("addClassSelector(root, selected,")
        or individual_builder_source.find("addKeyStylePreview(root, inheritedKeyClass, keyLabel)")
                < individual_builder_source.find('"INDIVIDUAL KEY OVERRIDE"')):
    sys.exit("Individual-key selector and override controls must render before their live previews.")

for marker in (
        "SoulKeysKeyIdentity.classForLabel(keyLabel)",
        "SoulKeysKeyIdentity.labelForCode(primaryCode.intValue())",
        "mergeOverrideValues(keyValues, keyOverrides.optJSONObject(keyId(printableLabel)))",
        "SoulKeysKeyIdentity.fromCode(primaryCode.intValue())",
        "keyOverrides.optJSONObject(keyId(key.shiftLabel.toString()))",
        "keyOverrides.optJSONObject(keyId(key))",
        "keyOverrides.optJSONObject(codeId)",
        "private void mergeOverrideValues(JSONObject destination, JSONObject source)",
        "if (isActionLabel(label)) return \"action\";",
        '"⌫".equals(label)', '"↵".equals(label)', '"⏎".equals(label)'):
    if marker not in key_style_source:
        sys.exit("Individual-key override resolution is missing code/label inheritance: " + marker)

shift_override_index = key_style_source.find(
    "keyOverrides.optJSONObject(keyId(key.shiftLabel.toString()))")
label_override_index = key_style_source.find(
    "keyOverrides.optJSONObject(keyId(key))")
code_override_index = key_style_source.find("keyOverrides.optJSONObject(codeId)")
if not (0 <= shift_override_index < label_override_index < code_override_index):
    sys.exit("Individual-key overrides must merge shifted label, current label, then primary-code values.")

for marker in (
        "public static String classForLabel(String label)",
        "public static String classForPrimaryCode(int code)",
        "if (code == 10 || code == 13 || code == -5 || code == -112) return \"action\";",
        "if (code == -1 || code == -115 || code == -116 || code == -117) return \"modifier\";",
        "public static String sampleLabelForClass(String keyClass)",
        "public static String labelForCode(int primaryCode)",
        "public static boolean isFunctionClass(String keyClass)",
        'return "modifier".equals(keyClass) || "utility".equals(keyClass);',
        'if ("modifier".equals(keyClass)) return "code:-1";',
        'if ("action".equals(keyClass)) return "code:10";',
        'if ("space".equals(keyClass)) return "code:32";'):
    if marker not in key_identity_source:
        sys.exit("Individual-key class inference or sample selection is incomplete: " + marker)

for marker in (
        "isAppearancePage(requestedPage)",
        "isAppearancePage(page)",
        "buildAppearanceDetail(root, page);"):
    if marker not in activity_source:
        sys.exit("Key customization Settings navigation is missing: " + marker)
if "SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASSES.equals(page)" not in appearance_pages_source:
    sys.exit("Appearance registry is missing the key-class overview destination.")
if ("settingsKeyStylePages.buildKeyClassEditor(root);" not in activity_source
        or "settingsKeyStylePages.buildIndividualKeyEditor(root);" not in activity_source):
    sys.exit("SettingsActivity must route both key-style editors through the direct page host.")
if ("new SoulKeysSettingsKeyStylePages(host).buildKeyClassEditor(root)" in appearance_pages_source
        or "new SoulKeysSettingsKeyStylePages(host).buildIndividualKeyEditor(root)" in appearance_pages_source):
    sys.exit("Appearance overview must not construct duplicate key-style editor pages.")
for marker in (
        "SoulKeysKeyIdentity.classForPrimaryCode(code)",
        "code <= 0 || code == 9 || code == 10 || code == 13 || code == 32",
        "if (key != null && (key.modifier || key.sticky",
        "return role == null ? \"utility\" : role;"):
    if marker not in key_style_source:
        sys.exit("Live key role classifier is missing physical-code handling: " + marker)
for page_name, source in (
        ("key-class editor", key_style_pages_source),
        ("Appearance page", appearance_pages_source)):
    if any(marker in source for marker in (
            'host.prefs.getString("soulkeys_key_',
            'host.prefs.getInt("soulkeys_key_',
            'host.prefs.getBoolean("soulkeys_key_',
            'host.prefs.getString("soulkeys_hint_',
            'host.prefs.getInt("soulkeys_hint_')):
        sys.exit(page_name + " must read key/hint settings through the typed keyboard-settings schema.")
for marker in (
        "SoulKeysPreferences.getString(host.prefs, storageKey, fallback)",
        'SoulKeysKeyboardSettings.string(host.prefs, "soulkeys_key_fill")',
        'SoulKeysKeyboardSettings.integer(host.prefs, "soulkeys_key_radius")',
        'SoulKeysPreferences.getInt(host.prefs, "soulkeys_press_speed", 100)'):
    if marker not in key_style_pages_source:
        sys.exit("Key customization editor is missing a safe settings read: " + marker)

if "SoulKeysKeyIdentity.isFunctionClass(\"modifier\")" not in override_test_source or (
        "SoulKeysKeyIdentity.isFunctionClass(\"letter\")" not in override_test_source):
    sys.exit("Function-key tint must have pure-Java regression coverage for printable vs special keys.")
if "SoulKeysKeyIdentity.isFunctionClass(previewClass)" not in key_press_preview_source:
    sys.exit("Individual keypress preview must use the shared physical function-key classification.")
if ("public static boolean isFunctionClass(String keyClass)" not in key_identity_source
        or "SoulKeysKeyIdentity.isFunctionClass(previewClass)" not in key_press_preview_source):
    sys.exit("Key class inheritance and function-key tint must share one canonical key classifier.")

for marker in (
        'SoulKeysKeyboardSettings.integer(prefs, "soulkeys_key_gap")',
        'bounds.set(left + globalGap, top + globalGap',
        "bounds.inset(horizontalPadding, verticalPadding)",
        "SoulKeysKeycapGeometry.radius(bounds.width(), bounds.height(),"):
    if marker not in key_press_preview_source:
        sys.exit("Keypress preview is missing physical key geometry: " + marker)
for marker in (
        "static String previewLabel(String keyClass, String keyLabel)",
        'if (code == 10 || code == 13) return "↵";',
        'if (code == 32) return "Space";',
        'if (code == -1) return "⇧";'):
    if marker not in keyboard_preview_model_source:
        sys.exit("Keyboard preview model is missing key-code label mapping: " + marker)
