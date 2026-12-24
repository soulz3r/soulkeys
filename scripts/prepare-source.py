#!/usr/bin/env python3
"""Create a disposable, branded build tree from the pinned Hacker's Keyboard source."""

from __future__ import annotations

import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

UPSTREAM_PACKAGE = "org.pocketworkstation.pckeyboard"
ANDROID_NS = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID_NS)


def fail(message: str) -> None:
    raise SystemExit(f"[ERROR] {message}")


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


def prepare_manifest(path: Path, application_id: str) -> None:
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        fail(f"Cannot parse upstream AndroidManifest.xml: {exc}")

    root = tree.getroot()
    root.set("package", application_id)
    app = root.find("application")
    if app is None:
        fail("Upstream manifest has no application element")

    app.set(android_attr("label"), "@string/english_ime_name")
    app.set(android_attr("backupAgent"), f"{UPSTREAM_PACKAGE}.LatinIMEBackupAgent")
    app.set(android_attr("hardwareAccelerated"), "true")

    activities = {
        "Main": ("Main", True),
        "LatinIMESettings": ("LatinIMESettings", False),
        "InputLanguageSelection": ("InputLanguageSelection", False),
        "PrefScreenActions": ("PrefScreenActions", False),
        "PrefScreenView": ("PrefScreenView", False),
        "PrefScreenFeedback": ("PrefScreenFeedback", False),
    }

    found_service = False
    for child in list(app):
        if child.tag == "service" and child.get(android_attr("name")) == "LatinIME":
            child.set(android_attr("name"), f"{UPSTREAM_PACKAGE}.LatinIME")
            child.set(android_attr("exported"), "true")
            found_service = True
        elif child.tag == "activity":
            name = child.get(android_attr("name"), "")
            short_name = name.rsplit(".", 1)[-1]
            if short_name in activities:
                _, exported = activities[short_name]
                child.set(android_attr("name"), f"{UPSTREAM_PACKAGE}.{short_name}")
                child.set(android_attr("exported"), "true" if exported else "false")
                if short_name == "Main":
                    child.set(android_attr("label"), "@string/english_ime_name")

    if not found_service:
        fail("Could not find the upstream LatinIME service in the manifest")

    tree.write(path, encoding="utf-8", xml_declaration=True)


def prepare_strings(res_dir: Path) -> None:
    string_files = list(res_dir.glob("values*/strings.xml"))
    if not string_files:
        fail("No values*/strings.xml resources were found")

    for path in string_files:
        try:
            tree = ET.parse(path)
        except ET.ParseError as exc:
            fail(f"Cannot parse {path}: {exc}")
        root = tree.getroot()
        changed = False
        for item in root.findall("string"):
            name = item.get("name")
            if name == "english_ime_name":
                item.text = "SoulKeys"
                changed = True
            elif name == "english_ime_settings":
                item.text = "SoulKeys settings"
                changed = True
        if changed:
            tree.write(path, encoding="utf-8", xml_declaration=True)

    for path in res_dir.rglob("size-defaults.xml"):
        text = path.read_text(encoding="utf-8-sig")
        text, pcount = re.subn(
            r'(<string\s+name="default_keyboard_mode_portrait">)\s*[^<]*(</string>)',
            r'\g<1>1\g<2>', text)
        text, lcount = re.subn(
            r'(<string\s+name="default_keyboard_mode_landscape">)\s*[^<]*(</string>)',
            r'\g<1>1\g<2>', text)
        if pcount > 1 or lcount > 1:
            fail(f"Duplicate compact defaults found in {path}")
        if path.parent.name == "values" and (pcount != 1 or lcount != 1):
            fail(f"Base compact defaults are incomplete in {path}")
        if pcount or lcount:
            path.write_text(text, encoding="utf-8")


def prepare_keyboard_defaults(java_dir: Path, res_dir: Path) -> None:
    switcher = java_dir / "org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
    text = switcher.read_text(encoding="utf-8")
    old = 'public static final String DEFAULT_LAYOUT_ID = "0";'
    new = 'public static final String DEFAULT_LAYOUT_ID = "4"; // Material Dark'
    if text.count(old) != 1:
        fail("KeyboardSwitcher default layout anchor changed upstream")
    switcher.write_text(text.replace(old, new), encoding="utf-8")

    prefs = res_dir / "xml/prefs_view.xml"
    try:
        prefs_tree = ET.parse(prefs)
    except ET.ParseError as exc:
        fail(f"Cannot parse {prefs}: {exc}")
    matches = [
        item for item in prefs_tree.getroot().iter()
        if item.get(android_attr("key")) == "pref_keyboard_layout"
    ]
    if len(matches) != 1:
        fail("Could not find exactly one pref_keyboard_layout preference")
    matches[0].set(android_attr("defaultValue"), "4")
    prefs_tree.write(prefs, encoding="utf-8", xml_declaration=True)


def prepare_keyboard_view(java_dir: Path) -> None:
    view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardView.java"
    text = view.read_text(encoding="utf-8")
    anchor = "        final Resources res = getResources();"
    replacement = (
        "        // SoulKeys v0.0.1: use the primary key on hold; do not create "
        "legacy mini-keyboard popups.\n"
        "        mPopupLayout = 0;\n"
        "        previewLayout = 0;\n"
        "        a.recycle();\n\n"
        + anchor
    )
    if text.count(anchor) != 1:
        fail("LatinKeyboardView constructor anchor changed upstream")
    view.write_text(text.replace(anchor, replacement), encoding="utf-8")


def prepare_platform_notifications(java_dir: Path) -> None:
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")
    text = text.replace("import android.support.v4.app.NotificationCompat;\n", "")
    text = text.replace("import android.support.v4.app.NotificationManagerCompat;\n", "")
    if "import android.app.Notification;\n" not in text:
        anchor = "import android.app.NotificationChannel;\n"
        if text.count(anchor) != 1:
            fail("Could not locate NotificationChannel import")
        text = text.replace(anchor, anchor + "import android.app.Notification;\n")

    old_builder = '''            NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false) //Make this notification automatically dismissed when the user touches it -> false.
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification, getString(R.string.notification_action_settings),
                            configPendingIntent)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
'''
    new_builder = '''            Notification.Builder mBuilder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mBuilder = new Notification.Builder(this, NOTIFICATION_CHANNEL_ID);
            } else {
                mBuilder = new Notification.Builder(this);
            }
            mBuilder.setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false)
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification,
                            getString(R.string.notification_action_settings), configPendingIntent)
                    .setPriority(Notification.PRIORITY_DEFAULT);
'''
    if text.count(old_builder) != 1:
        fail("LatinIME notification builder anchor changed upstream")
    text = text.replace(old_builder, new_builder)

    old_manager = '''            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);

            // notificationId is a unique int for each notification that you must define
            notificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    new_manager = '''            // Use the Android framework notification manager; no support-library runtime is needed.
            mNotificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    if text.count(old_manager) != 1:
        fail("LatinIME notification manager anchor changed upstream")
    text = text.replace(old_manager, new_manager)
    ime.write_text(text, encoding="utf-8")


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

    prepare_manifest(work / "AndroidManifest.xml", application_id)
    prepare_strings(work / "res")
    prepare_keyboard_defaults(work / "java", work / "res")
    prepare_keyboard_view(work / "java")
    prepare_platform_notifications(work / "java")

    print("[OK] Prepared SoulKeys application sources.")
    print("[INFO] Package: " + application_id)
    print("[INFO] Default layout: Hacker's Keyboard five-row compact")
    print("[INFO] Default view theme: Material Dark")
    print("[INFO] Legacy alternate-key popups: disabled")


if __name__ == "__main__":
    main()
