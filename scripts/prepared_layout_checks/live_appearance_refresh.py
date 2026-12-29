"""Live keyboard appearance preference refresh checks."""

from .common import *

settings_activity = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
settings_source = settings_activity.read_text(encoding="utf-8")

