#!/usr/bin/env python3
"""Run each prepared-source check as an isolated package module."""

from importlib import import_module

modules = (
    "layout_assets",
    "mode_line_assets",
    "mode_line_geometry",
    "mode_line_consistency",
    "ime_command_dispatch",
    "runtime_foundation",
    "keyboard_rendering",
    "animation_rendering",
    "keyboard_height",
    "live_appearance_refresh",
    "readline_editor",
    "settings_pages",
    "suggestion_settings",
    "settings_command_runtime",
    "appearance_page_lifecycle",
    "key_customization",
    "keycap_geometry",
    "popup_geometry",
    "settings_guide_walkthrough",
    "settings_controls",
    "settings_defaults",
    "settings_guides",
    "practice_input",
    "editor_connection_safety",
    "sound_assets",
)
for module in modules:
    import_module(f".{module}", package="prepared_layout_checks")

print("[OK] Prepared layout checks passed.")
