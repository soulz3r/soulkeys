"""Keyboard-view preparation orchestration."""

from .common import *
from .pointer_tracker import prepare_pointer_tracker
from .keyboard_view_surface import prepare_keyboard_view_surface
from .keyboard_base_view import prepare_keyboard_base_view


def prepare_keyboard_view(java_dir: Path) -> None:
    prepare_pointer_tracker(java_dir)
    prepare_keyboard_view_surface(java_dir)
    prepare_keyboard_base_view(java_dir)
