"""Shared XML factory for the real, independently tappable mode-line keys."""

from .common import ET, keyboard_attr


COMPONENTS = (
    "brand", "mode", "status", "engine", "layout", "detail",
    "suggestions", "position", "selection", "search", "prefix",
    "modifiers", "custom", "language",
)


def create_mode_line_row() -> ET.Element:
    """Create a row containing one real Android Key for every stable component."""
    row = ET.Element("Row", {
        keyboard_attr("verticalGap"): "0px",
        keyboard_attr("horizontalGap"): "0px",
    })
    for component in COMPONENTS:
        row.append(ET.Element("Key", {
            keyboard_attr("codes"): f"@integer/soulkeys_keycode_mode_line_{component}",
            keyboard_attr("keyWidth"): "1%p",
        }))
    return row
