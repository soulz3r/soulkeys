#!/usr/bin/env python3
"""Verify the prepared compact keyboard keeps slash and backslash distinct."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1] / "build/work/res/xml/kbd_compact.xml"
if not root.is_file():
    sys.exit("Missing prepared layout. Run ./build.sh --no-serve first.")

layout = ET.parse(root).getroot()
ns = "{http://schemas.android.com/apk/res-auto}"
keys = list(layout.iter("Key"))
backslash_label = chr(92) * 2
backslashes = [
    key for key in keys
    if key.get(ns + "keyLabel") == backslash_label
]
slashes = [key for key in keys if key.get(ns + "keyLabel") == "\\"]
slashes = [key for key in keys if key.get(ns + "keyLabel") == "/"]

if len(backslashes) != 1:
    sys.exit(f"Expected one backslash key, found {len(backslashes)}")
if backslashes[0].get(ns + "shiftLabel") is not None:
    sys.exit("Backslash must not have a shifted hint")
if len(slashes) != 1:
    sys.exit(f"Expected one forward-slash key, found {len(slashes)}")
if not slashes[0].get(ns + "shiftLabel"):
    sys.exit("Forward slash must retain its shifted question-mark hint")

print("Prepared layout passed: backslash hint removed; forward slash and shifted hint preserved.")
