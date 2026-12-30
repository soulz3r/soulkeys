"""Editor source preparation facade."""

from .common import Path
from .editor_activity import prepare_main_activity
from .editor_mode_pipeline import prepare_editor_modes as _prepare_editor_modes
from .repeatable_keys import prepare_repeatable_character_keys
from .shift_behavior import prepare_shift_behavior
from .suggestion_engine import prepare_suggestions
from .suggestion_presentation import prepare_suggestion_presentation


def prepare_editor_modes(java_dir: Path) -> None:
    """Prepare the upstream prediction engine before editor-mode integration."""
    prepare_suggestions(java_dir)
    _prepare_editor_modes(java_dir)
    prepare_suggestion_presentation(java_dir)
