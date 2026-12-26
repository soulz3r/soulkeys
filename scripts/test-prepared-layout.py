#!/usr/bin/env python3
"""Run the focused prepared-source verification suites."""

from pathlib import Path
import subprocess
import sys

base = Path(__file__).resolve().parents[1]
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
    subprocess.run(
        [sys.executable, "-m", f"prepared_layout_checks.{module}"],
        cwd=base / "scripts",
        check=True,
    )

print("[OK] Prepared layout checks passed.")
