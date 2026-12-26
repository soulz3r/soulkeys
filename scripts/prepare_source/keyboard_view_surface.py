"""LatinKeyboardView preview-surface initialization."""

from .common import *


def prepare_keyboard_view_surface(java_dir: Path) -> None:
    view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardView.java"
    text = view.read_text(encoding="utf-8")
    anchor = "        final Resources res = getResources();"
    replacement = (
        "        // SoulKeys keeps the animated key preview but never opens the "
        "legacy alternate-character mini keyboard.\n"
        "        previewLayout = R.layout.key_preview;\n"
        "        mPopupLayout = 0;\n"
        "        a.recycle();\n\n"
        + anchor
    )
    if text.count(anchor) != 1:
        fail("LatinKeyboardView constructor anchor changed upstream")
    text = text.replace(anchor, replacement)
    preview_parent_anchor = "        if (previewLayout != 0) {"
    if text.count(preview_parent_anchor) != 1:
        fail("Could not locate preview popup initialization in LatinKeyboardView")
    text = text.replace(
        preview_parent_anchor,
        preview_parent_anchor + "\n            // The preview popup needs a valid attached window anchor even "
        "when alternate-key popups are disabled.\n"
        "            mMiniKeyboardParent = this;"
    )
    # Persist the keyboard-view constructor changes before editing the base preview renderer.
    view.write_text(text, encoding="utf-8")

    # LatinKeyboardBaseView replaces the preview layout background at runtime.
    # Pin that runtime assignment to the SoulKeys preview surface as well.
