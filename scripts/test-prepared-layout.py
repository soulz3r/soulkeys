#!/usr/bin/env python3
"""Run the prepared-source checks in their original shared execution order."""

from pathlib import Path
import sys

import prepared_layout_checks.common as common

base = Path(__file__).resolve().parents[1]
namespace = dict(vars(common))
namespace["__name__"] = "__main__"
namespace["__package__"] = "prepared_layout_checks"
namespace["prepare_source"] = (base / "scripts/prepare-source.py").read_text(encoding="utf-8")

modules = (
    "layout_assets",
    "ime_command_dispatch",
    "runtime_foundation",
    "keyboard_rendering",
    "readline_editor",
    "settings_pages",
    "practice_input",
)
for module in modules:
    path = base / "scripts/prepared_layout_checks" / f"{module}.py"
    source = path.read_text(encoding="utf-8")
    import_line = "from .common import *"
    if import_line not in source:
        raise RuntimeError(f"{path.name} is missing its shared-context import")
    source = source.replace(import_line, "", 1)
    namespace["__file__"] = str(path)
    exec(compile(source, str(path), "exec"), namespace)

print("[OK] Prepared layout checks passed.")
