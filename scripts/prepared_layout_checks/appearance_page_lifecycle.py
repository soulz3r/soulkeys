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

for marker in (
        'host.addPageHeader(root, "Appearance"',
        'host.addPageCard(root, "◉", "Colors & palettes"',
        'void buildAppearanceDetail(LinearLayout root, String page)',
        "buildKeyClassEditor(root)",
        "buildIndividualKeyEditor(root)",
        'host.addPageHeader(root, "Key typography"',
        'host.addPageHeader(root, "Keycap geometry"'):
    if marker not in appearance_source:
        sys.exit("Appearance page content is missing its builder: " + marker)
