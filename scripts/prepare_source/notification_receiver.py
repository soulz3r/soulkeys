"""Notification receiver source integration."""

from .common import *


def prepare_notification_receiver(java_dir: Path) -> None:
    """Keep notification actions inside the SoulKeys application."""
    path = java_dir / "org/pocketworkstation/pckeyboard/NotificationReceiver.java"
    text = path.read_text(encoding="utf-8")

    old = "            context.startActivity(new Intent(mIME, LatinIMESettings.class));"
    new = (
        '            Intent settingsIntent = new Intent(mIME, Main.class);\n'
        '            settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);\n'
        '            context.startActivity(settingsIntent);'
    )
    if text.count(old) != 1:
        fail("Could not redirect the notification settings action to SoulKeys Main")
    path.write_text(text.replace(old, new), encoding="utf-8")
