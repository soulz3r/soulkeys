"""Editor source preparation facade."""

from .common import Path
from .editor_activity import prepare_main_activity
from .editor_mode_pipeline import prepare_editor_modes as _prepare_editor_modes
from .repeatable_keys import prepare_repeatable_character_keys
from .shift_behavior import prepare_shift_behavior


def prepare_editor_modes(java_dir: Path) -> None:
    """Prepare the SoulKeys editor integration without the retired suggestion panel."""
    _prepare_editor_modes(java_dir)
