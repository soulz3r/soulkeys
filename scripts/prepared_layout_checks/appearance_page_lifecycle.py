"""Appearance page lifecycle and content integration checks."""

from .common import *

activity_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")
appearance_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearancePages.java"
).read_text(encoding="utf-8")
cache_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsPageCache.java"
).read_text(encoding="utf-8")

if "host.pinPagePreview(previewCard)" in appearance_source:
    sys.exit("Appearance previews must remain in the page's scrollable content.")
if "if (!samePage && !isAppearancePage(page)" not in activity_source:
    sys.exit("Appearance destinations must be rebuilt rather than reused from stale page roots.")
for marker in (
        "pageRoot.getParent() != host.settingsPageContainer",
        "((ViewGroup) pageRoot.getParent()).removeView(pageRoot)",
        "host.settingsPageContainer.requestLayout()",
        "host.settingsScrollView.requestLayout()"):
    if marker not in cache_source:
        sys.exit("Settings page roots must be attached and measured before display: " + marker)

if "|| isAppearancePage(requestedPage)" not in activity_source:
    sys.exit("The Settings router whitelist must accept every registered Appearance page.")
if "} else if (isAppearancePage(page)) {" not in activity_source:
    sys.exit("All Appearance destinations must dispatch through the same page registry.")
class_route = activity_source.find(
    "} else if (PAGE_APPEARANCE_CLASS_STYLES.equals(page)) {")
individual_route = activity_source.find(
    "} else if (PAGE_APPEARANCE_INDIVIDUAL.equals(page)) {")
appearance_fallback = activity_source.find("} else if (isAppearancePage(page)) {")
if min(class_route, individual_route, appearance_fallback) < 0 or not (
        class_route < appearance_fallback and individual_route < appearance_fallback):
    sys.exit("Key-class and individual-key editors must have first-class direct routes.")
for marker in (
        "settingsKeyStylePages.buildKeyClassEditor(root)",
        "settingsKeyStylePages.buildIndividualKeyEditor(root)",
        'Log.i(TAG, "Rendering key-class appearance editor")',
        'Log.i(TAG, "Rendering individual-key appearance editor")'):
    if marker not in activity_source:
        sys.exit("Direct Appearance editor route is missing its owner or runtime trace: " + marker)

for page_id in (
        "PAGE_APPEARANCE_CLASS_STYLES",
        "PAGE_APPEARANCE_INDIVIDUAL"):
    if page_id not in appearance_source or page_id + ".equals(page)" not in activity_source:
        sys.exit("Appearance overview or direct Activity route is missing the editor destination: "
                 + page_id)

for marker in (
        'else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS.equals(page))',
        '"Appearance page unavailable"',
        '"Destination: " + String.valueOf(page)'):
    if marker not in appearance_source:
        sys.exit("Appearance page dispatch must show a diagnostic for unregistered IDs: " + marker)
key_style_pages_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStylePages.java"
).read_text(encoding="utf-8")
for marker in (
        "buildSafely(root, SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES",
        "buildSafely(root, SoulKeysSettingsActivity.PAGE_APPEARANCE_INDIVIDUAL",
        "private void buildSafely(LinearLayout root, String page, Runnable builder)",
        "PAGE DIAGNOSTIC",
        "host.renderPage(page)",
        "addAppearancePreviewSafely(root)",
        "Preview unavailable; editor controls are still usable.",
        "void buildKeyClassEditorContent(LinearLayout root)",
        "addClassSelector(root, selected, SoulKeysSettingsActivity.PAGE_APPEARANCE_CLASS_STYLES)",
        'controls.addOverrideChoices(classStyle, selected, null, "fill"',
        'controls.addOverrideSlider(classStyle, selected, null, "fillOpacity"',
        "Reset class overrides",
        "controls.addPressAnimationControls(classStyle, selected, null, selected)",
        "void buildIndividualKeyEditorContent(LinearLayout root)",
        'commonKeys = {"code:113", "code:97", "@", "code:49", "code:10"',
        "Load individual key settings",
        'controls.addOverrideChoices(keyStyle, null, keyLabel, "fill"',
        "Remove this individual override",
        "addKeyStylePreview(root, inheritedKeyClass, keyLabel)"):
    if marker not in key_style_pages_source:
        sys.exit("Key appearance editor is missing a required control surface: " + marker)

key_style_controls_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsKeyStyleControls.java"
).read_text(encoding="utf-8")
for marker in (
        "void addOverrideChoices(",
        "void addOverrideSlider(",
        "void addOverrideColor(",
        "void addPressAnimationControls("):
    if marker not in key_style_controls_source:
        sys.exit("Key-style control factory is missing: " + marker)

ui_components_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsUiComponents.java"
).read_text(encoding="utf-8")
if "card.setOnClickListener(view -> host.openPage(page));" not in ui_components_source:
    sys.exit("Appearance cards must dispatch taps to the requested page ID.")
for marker in (
        "PAGE_APPEARANCE_CLASS_STYLES, \"6 KEY CLASSES\"",
        "PAGE_APPEARANCE_INDIVIDUAL,"):
    if marker not in appearance_source:
        sys.exit("Appearance overview is missing an editor entry card: " + marker)

for marker in (
        'host.addPageHeader(root, "Appearance"',
        'host.addPageCard(root, "◉", "Colors & palettes"',
        'void buildAppearanceDetail(LinearLayout root, String page)',
        "addAppearancePreview(root)",
        'host.addPageHeader(root, "Key typography"',
        'host.addPageHeader(root, "Keycap geometry"'):
    if marker not in appearance_source:
        sys.exit("Appearance page content is missing its builder: " + marker)

appearance_pages_with_preview = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearancePages.java"
).read_text(encoding="utf-8")
for marker in (
        "setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES)",
        "setVisibility(View.VISIBLE)",
        "setMinimumHeight(host.dp(150))"):
    if marker not in appearance_pages_with_preview:
        sys.exit("Live keyboard appearance preview must be accessible and have a measurable size: "
                 + marker)

motion_demo_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysMotionDemoView.java"
).read_text(encoding="utf-8")
theme_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewView.java"
).read_text(encoding="utf-8")
mode_line_preview_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysThemePreviewModeLineRenderer.java"
).read_text(encoding="utf-8")
for marker in (
        "void draw(SoulKeysThemePreviewView view, Canvas canvas, Keyboard keyboard,",
        "key.soulKeysModeLineComponentId == null",
        "key.soulKeysModeLineDisplay == null",
        "SoulKeysModeLineKeyRenderer.draw(view, canvas, key, 0, 0,"):
    if marker not in mode_line_preview_source:
        sys.exit("Live mode-line keyboard preview is missing: " + marker)
if "modeLineRenderer.draw(this, canvas, keyboard, theme," not in theme_preview_source:
    sys.exit("Keyboard preview must delegate mode-line rendering to its focused renderer.")

for marker in (
        "private RuntimeException previewFailure;",
        "private void drawPreview(Canvas canvas)",
        "private void drawPreviewFailure(Canvas canvas)",
        "Keyboard preview model returned no keys.",
        "SoulKeysThemePreview",
        "Keyboard preview unavailable: "):
    if marker not in theme_preview_source:
        sys.exit("The live keyboard preview must fail visibly instead of drawing a blank surface: "
                 + marker)

appearance_audit_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsAppearanceLayoutAudit.java"
).read_text(encoding="utf-8")
direct_page_host_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsDirectPageHost.java"
).read_text(encoding="utf-8")
for marker in (
        "View directAppearanceEditorRoot;",
        "final SoulKeysSettingsDirectPageHost directAppearancePages =",
        "directAppearancePages.restorePageContainer();",
        "if (appearanceEditorPage) {",
        "directAppearancePages.show(page, root, restoreScrollY)",
        "settingsPageCache.install(page, root, restoreScrollY);",
        "final boolean appearanceEditorPage = appearanceLayoutAudit.isAppearanceEditorPage(page)",
        "final int restoreScrollY = appearanceEditorPage && !samePage ? 0"):
    if marker not in activity_source:
        sys.exit("Appearance editor direct-page routing is missing: " + marker)
for marker in (
        "host.settingsScrollView.addView(root, new ScrollView.LayoutParams(",
        "host.directAppearanceEditorRoot = root;",
        "host.appearanceLayoutAudit.auditAppearanceEditorLayout(page, root)",
        "host.settingsScrollView.addView(host.settingsPageContainer,"):
    if marker not in direct_page_host_source:
        sys.exit("Appearance editors must attach directly to the visible scroll container: " + marker)
for marker in (
        "root.getParent() != host.settingsScrollView",
        "host.directAppearanceEditorRoot != root"):
    if marker not in appearance_audit_source:
        sys.exit("Appearance layout audit must verify the directly attached editor root: " + marker)
for marker in (
        "boolean isAppearanceEditorPage(String page)",
        "private void collectAppearanceEditorLayout(",
        "void auditAppearanceEditorLayout(",
        "Appearance editor controls OK page=",
        "Appearance editor layout incomplete page="):
    if marker not in appearance_audit_source:
        sys.exit("Appearance editor layout audit is missing: " + marker)

smoke_source = (base / "scripts/smoke-settings-emulator.sh").read_text(encoding="utf-8")
for marker in (
        "visible_text_exists()",
        "assert_visible_text()",
        "scroll_page_until_visible()",
        "scroll_page_until_visible_optional()",
        'tap_text "Key classes & individual keys"',
        'tap_text "Key classes"',
        'tap_text "Individual keys"',
        'assert_visible_text "KEY CLASS"',
        'assert_visible_text "INDIVIDUAL KEY OVERRIDE"',
        'scroll_page_until_visible_optional "Live keypress preview"'):
    if marker not in smoke_source:
        sys.exit("Android UI smoke test does not exercise the key-style control pages: " + marker)
if smoke_source.count('if ! scroll_page_until_visible_optional "Live keypress preview"; then') != 2:
    sys.exit("Both keypress previews must remain optional in the Android UI smoke test.")
if 'if ! scroll_page_until_visible_optional "Live preview rendered from the selected seven-row"; then' not in smoke_source:
    sys.exit("Keyboard preview content must remain optional in the Android UI smoke test.")

for marker in (
        "boolean controlsBuilt = metrics[1] > 0 && metrics[3] == 1;",
        "boolean themePreviewAvailable =",
        "boolean keypressPreviewAvailable =",
        "layoutPass == 0",
        "root.requestLayout()",
        "Preview unavailable",
        "root.addView(banner, 0)",
        "host.renderPage(page)"):
    if marker not in appearance_audit_source:
        sys.exit("Appearance audit must preserve usable controls when previews fail: " + marker)
if "root.removeAllViews()" in appearance_audit_source:
    sys.exit("Appearance editor audit must never wipe the successfully built page.")
if ("new SoulKeysSettingsKeyStylePages(host).buildKeyClassEditor(root)" in appearance_source
        or "new SoulKeysSettingsKeyStylePages(host).buildIndividualKeyEditor(root)" in appearance_source):
    sys.exit("Appearance editors must only be built through SettingsActivity.renderPage.")
for marker in (
        "visible-to-user",
        'node.get("hint", "")',
        'scroll_page_until_visible "Key classes & individual keys"',
        'scroll_page_until_visible "Key classes"',
        'scroll_page_until_visible "Visible key label or code"'):
    if marker not in smoke_source:
        sys.exit("Appearance UI smoke test must interact with visible on-screen controls: " + marker)

for marker in (
        "private RuntimeException renderFailure;",
        "private void drawRenderFailure(Canvas canvas)",
        "Unable to render the keypress appearance preview",
        "Keypress preview unavailable: ",
        "Live keypress preview. Tap to replay the current keypress effect."):
    if marker not in motion_demo_source:
        sys.exit("Animated keypress preview must report drawing failures visibly: " + marker)
