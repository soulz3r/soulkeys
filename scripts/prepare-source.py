#!/usr/bin/env python3
"""Prepare a disposable SoulKeys source tree from pinned upstream sources."""

from __future__ import annotations

from prepare_source.common import Path, re, sys, copy_required, fail
from prepare_source.resources import (
    overlay_project_resources, overlay_project_assets, prepare_launcher_icon,
    prepare_monkeytype_sound_assets, overlay_project_java, prepare_manifest,
    prepare_strings,
)
from prepare_source.keyboard_layouts import prepare_keyboard_defaults, prepare_standard_layouts
from prepare_source.editor_modes import (
    prepare_main_activity, prepare_editor_modes, prepare_repeatable_character_keys,
    prepare_shift_behavior,
)
from prepare_source.keyboard_view import prepare_keyboard_view
from prepare_source.ime_navigation_bar import prepare_ime_navigation_bar
from prepare_source.appearance import prepare_keyboard_appearance, prepare_mode_line_renderer
from prepare_source.platform import (
    prepare_haptics, prepare_notification_receiver, prepare_platform_notifications,
    validate_java_braces,
)
from soulkeys_motion import prepare_motion
from soulkeys_sound import prepare_sound


def main() -> None:
    if len(sys.argv) != 4:
        fail("Usage: prepare-source.py UPSTREAM_DIR WORK_DIR APPLICATION_ID")

    upstream = Path(sys.argv[1]).resolve()
    work = Path(sys.argv[2]).resolve()
    application_id = sys.argv[3]

    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+", application_id):
        fail(f"Invalid Android application ID: {application_id}")

    main_source = upstream / "app/src/main"
    work.mkdir(parents=True, exist_ok=True)

    for name in ("AndroidManifest.xml", "java", "res", "cpp", "assets"):
        source = main_source / name
        destination = work / name
        if source.exists():
            copy_required(source, destination)
        elif name == "assets":
            destination.mkdir(parents=True, exist_ok=True)
        else:
            fail(f"Required upstream application source is missing: {source}")

    copy_required(upstream / "app/libs/voiceimeutils.jar", work / "libs/voiceimeutils.jar")
    notices = work / "assets/third-party"
    notices.mkdir(parents=True, exist_ok=True)
    copy_required(upstream / "LICENSE", notices / "HACKERS-KEYBOARD-LICENSE.txt")

    overlay_project_resources(work / "res")
    prepare_launcher_icon(work / "res")
    overlay_project_java(work / "java")
    overlay_project_assets(work / "assets")
    prepare_monkeytype_sound_assets(work / "assets")
    prepare_manifest(work / "AndroidManifest.xml", application_id)
    prepare_strings(work / "res")
    prepare_keyboard_defaults(work / "java", work / "res")
    prepare_standard_layouts(work / "java", work / "res")
    prepare_repeatable_character_keys(work / "res")
    prepare_main_activity(work / "java")
    prepare_editor_modes(work / "java")
    prepare_shift_behavior(work / "java")
    prepare_keyboard_view(work / "java")
    prepare_motion(work / "java")
    prepare_keyboard_appearance(work / "java")
    prepare_mode_line_renderer(work / "java")
    prepare_sound(work / "java")
    prepare_haptics(work / "java")
    prepare_ime_navigation_bar(work / "java")
    prepare_notification_receiver(work / "java")
    prepare_platform_notifications(work / "java")
    validate_java_braces(work / "java/org/pocketworkstation/pckeyboard/LatinIME.java")

    print("[OK] Prepared SoulKeys application sources.")
    print("[INFO] Package: " + application_id)
    print("[INFO] Base keyboard: SoulKeys six-row compact (portrait and landscape)")
    print("[INFO] Default mode line: dedicated seventh row")
    print("[INFO] Former swipe-up extension row: permanently visible at the top")
    print("[INFO] Printable character keys: hold-to-repeat; modifiers excluded")
    print("[INFO] Ampersand: Shift+7; no dedicated ampersand key")
    print("[INFO] Ctrl+A: Readline beginning-of-line enabled by default")
    print("[INFO] Renderer: Gingerbread keycaps with compact SoulKeys dimensions")
    print("[INFO] Legacy Fn resource retained internally for compatibility; no main-layer Fn key is exposed")
    print("[INFO] Shift transitions: configurable morph, flip and cascade animations")
    print("[INFO] Key presses: configurable spring and soft press/release animation")
    print("[INFO] Character-only animated previews: printable keys only; alternate-character mini keyboards: disabled")
    print("[INFO] Character-key hold repeat: enabled (400 ms start, 50 ms interval)")

if __name__ == "__main__":
    main()
