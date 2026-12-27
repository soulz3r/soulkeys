"""Shared imports and prepared-source context for isolated layout checks."""

from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

base = Path(__file__).resolve().parents[2]


def read_prepared_source(relative_path: str, description: str) -> str:
    path = base / relative_path
    try:
        return path.read_text(encoding="utf-8")
    except OSError as error:
        sys.exit(
            f"Missing {description}: {path}. "
            f"Run ./build.sh --no-serve first. ({error})"
        )


# These sources are shared inputs, not state passed between test suites.
prepare_source = read_prepared_source(
    "scripts/prepare-source.py", "source-preparation entry point"
)
view_source = read_prepared_source(
    "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java",
    "prepared keyboard renderer",
)
ime_source = read_prepared_source(
    "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java",
    "prepared input-method implementation",
)
renderer_source = view_source
manifest_source = read_prepared_source(
    "build/work/AndroidManifest.xml", "prepared Android manifest"
)
manifest = ET.fromstring(manifest_source)
application = manifest.find("application")
if application is None:
    sys.exit("Prepared Android manifest has no application element.")
