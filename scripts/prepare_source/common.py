"""Shared imports, constants and small source-transformation primitives."""

from __future__ import annotations

import base64
import binascii
import copy
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from soulkeys_motion import prepare_motion
from soulkeys_sound import prepare_sound

UPSTREAM_PACKAGE = "org.pocketworkstation.pckeyboard"
ANDROID_NS = "http://schemas.android.com/apk/res/android"
KEYBOARD_NS = "http://schemas.android.com/apk/res-auto"
ET.register_namespace("android", ANDROID_NS)
ET.register_namespace("app", KEYBOARD_NS)

def fail(message: str) -> None:
    raise SystemExit(f"[ERROR] {message}")

def replace_once(source: str, before: str, after: str, label: str) -> str:
    count = source.count(before)
    if count != 1:
        fail(f"{label}: expected exactly one source marker, found {count}")
    return source.replace(before, after, 1)

def copy_required(source: Path, destination: Path) -> None:
    if not source.exists():
        fail(f"Required upstream path is missing: {source}")
    if source.is_dir():
        shutil.copytree(source, destination)
    else:
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)

def android_attr(name: str) -> str:
    return f"{{{ANDROID_NS}}}{name}"

def keyboard_attr(name: str) -> str:
    return f"{{{KEYBOARD_NS}}}{name}"

def load_template_fragments(name: str) -> str:
    """Load ordered Java method fragments used by the source preparation pipeline."""
    directory = Path(__file__).resolve().parent / "templates" / name
    fragments = sorted(directory.glob("*.javafrag"))
    if not fragments:
        fail(f"Required Java template fragments are missing: {directory}")
    return "\n".join(path.read_text(encoding="utf-8").rstrip() for path in fragments) + "\n"
