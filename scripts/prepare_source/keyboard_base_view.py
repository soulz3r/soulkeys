"""Coordinator for LatinKeyboardBaseView rendering transformations."""

from .common import *
from .keyboard_base_setup import prepare_base_view_setup
from .keyboard_key_rendering import prepare_keyboard_key_rendering
from .keyboard_popup_preview import prepare_keyboard_popup_preview


def prepare_keyboard_base_view(java_dir: Path) -> None:
    base_view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    base_text = base_view.read_text(encoding="utf-8")
    base_text = prepare_base_view_setup(base_text)
    base_text = prepare_keyboard_key_rendering(base_text)
    base_text = prepare_keyboard_popup_preview(base_text)
    base_view.write_text(base_text, encoding="utf-8")
