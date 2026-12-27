"""Coordinate focused keyboard default preparation steps."""

from pathlib import Path

from .keyboard_switcher import prepare_keyboard_switcher
from .ime_defaults import prepare_ime_defaults
from .keyboard_preferences import prepare_keyboard_preferences
from .compact_layout_defaults import prepare_compact_layout_defaults
from .fn_layout_defaults import prepare_fn_layout_defaults
from .keyboard_model_defaults import prepare_keyboard_model_defaults
from .input_method_defaults import prepare_input_method_defaults


def prepare_keyboard_defaults(java_dir: Path, res_dir: Path) -> None:
    prepare_keyboard_switcher(java_dir)
    prepare_ime_defaults(java_dir)
    prepare_keyboard_preferences(res_dir)
    prepare_compact_layout_defaults(res_dir)
    prepare_fn_layout_defaults(res_dir)
    prepare_keyboard_model_defaults(java_dir, res_dir)
    prepare_input_method_defaults(res_dir)
