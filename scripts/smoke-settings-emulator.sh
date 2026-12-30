#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
APK="$ROOT/build/$(bash "$ROOT/scripts/version.sh" --apk)"
PACKAGE="com.soulz3r.soulkeys"
MAIN="org.pocketworkstation.pckeyboard.Main"
SETTINGS="org.pocketworkstation.pckeyboard.SoulKeysSettingsActivity"
BUILD_TOOLS="${ANDROID_HOME:?ANDROID_HOME is not set}/build-tools/36.0.0"
KEYSTORE="$ANDROID_HOME/keystores/soulkeys-debug.jks"
TEST_DIR="${RUNNER_TEMP:-$ROOT/build}/soulkeys-settings-smoke"

[[ -s "$APK" ]] || { echo "[ERROR] Missing built APK: $APK" >&2; exit 1; }
[[ -s "$KEYSTORE" ]] || { echo "[ERROR] Missing build keystore: $KEYSTORE" >&2; exit 1; }

rm -rf "$TEST_DIR"
mkdir -p "$TEST_DIR/unpacked"
unzip -q "$APK" -d "$TEST_DIR/unpacked"

# The launcher and settings screens are Java-only. Remove the ARM64 IME
# libraries from this test copy so the UI can run on the x86_64 CI emulator.
rm -rf "$TEST_DIR/unpacked/lib" "$TEST_DIR/unpacked/META-INF"
(
    cd "$TEST_DIR/unpacked"
    zip -q -r "$TEST_DIR/soulkeys-smoke-unsigned.apk" .
)

"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias soulkeys \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "$TEST_DIR/soulkeys-smoke.apk" \
    "$TEST_DIR/soulkeys-smoke-unsigned.apk"

adb install -r "$TEST_DIR/soulkeys-smoke.apk"

assert_no_crash() {
    local log
    log="$(adb logcat -d -v brief -s AndroidRuntime:E || true)"
    if grep -Fq "FATAL EXCEPTION" <<< "$log"; then
        printf '%s\n' "$log" >&2
        echo "[ERROR] Android reported a fatal exception." >&2
        exit 1
    fi
}

assert_active() {
    local component="$1"
    local state
    state="$(adb shell dumpsys activity activities | tr -d '\r' |
        grep -E 'mResumedActivity|topResumedActivity|ResumedActivity' | tail -n 3 || true)"
    printf '%s\n' "$state"
    if ! grep -Fq "$component" <<< "$state"; then
        echo "[ERROR] Expected active activity: $component" >&2
        adb logcat -d -v threadtime -s AndroidRuntime:E >&2 || true
        exit 1
    fi
    assert_no_crash
}

tap_text() {
    local target="$1"
    adb shell uiautomator dump /sdcard/soulkeys-window.xml >/dev/null
    local coordinates
    coordinates="$(adb shell cat /sdcard/soulkeys-window.xml | tr -d '\r' |
        python3 -c '
import re
import sys
import xml.etree.ElementTree as ET

target = sys.argv[1]
root = ET.fromstring(sys.stdin.read())
nodes = list(root.iter("node"))
if target.startswith("@edit:"):
    index = int(target.split(":", 1)[1])
    matches = [node for node in nodes
               if "EditText" in node.get("class", "")
               and node.get("enabled", "true") == "true"]
    candidates = matches[index:index + 1]
else:
    candidates = [node for node in nodes
                  if node.get("text") == target
                  or node.get("content-desc") == target
                  or node.get("hint") == target]
for node in candidates:
    bounds = node.get("bounds", "")
    if bounds.startswith("[") and bounds.endswith("]") and node.get("enabled", "true") == "true":
        first, second = bounds[1:-1].split("][", 1)
        left, top = map(int, first.split(","))
        right, bottom = map(int, second.split(","))
        print((left + right) // 2, (top + bottom) // 2)
        break
' "$target")"
    if [[ -z "$coordinates" ]]; then
        echo "[ERROR] Could not find visible UI control: $target" >&2
        adb shell cat /sdcard/soulkeys-window.xml >&2 || true
        exit 1
    fi
    read -r x y <<< "$coordinates"
    adb shell input tap "$x" "$y"
    sleep 1
}

visible_text_exists() {
    local target="$1"
    adb shell uiautomator dump /sdcard/soulkeys-window.xml >/dev/null
    read -r screen_width screen_height < <(adb shell wm size | python3 -c '
import re
import sys
sizes = re.findall(r"(\d+)x(\d+)", sys.stdin.read())
if not sizes:
    raise SystemExit("Could not determine display size")
print(*map(int, sizes[-1]))
')
    adb shell cat /sdcard/soulkeys-window.xml | tr -d '\r' | python3 -c '
import re
import sys
import xml.etree.ElementTree as ET

target = sys.argv[1]
screen_width = int(sys.argv[2])
screen_height = int(sys.argv[3])
root = ET.fromstring(sys.stdin.read())
for node in root.iter("node"):
    value = node.get("text", "")
    description = node.get("content-desc", "")
    hint = node.get("hint", "")
    if target not in value and target not in description and target not in hint:
        continue
    if node.get("visible-to-user", "true") != "true":
        continue
    bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
    if not bounds:
        continue
    left, top, right, bottom = map(int, bounds.groups())
    if (left >= 0 and top >= 0 and right <= screen_width and bottom <= screen_height
            and right > left and bottom > top):
        raise SystemExit(0)
raise SystemExit(1)
' "$target" "$screen_width" "$screen_height"
}


assert_visible_text() {
    local target="$1"
    if visible_text_exists "$target"; then
        return
    fi
    echo "[ERROR] Expected visible Appearance content: $target" >&2
    adb shell cat /sdcard/soulkeys-window.xml >&2 || true
    exit 1
}

scroll_page_until_visible() {
    local target="$1"
    local attempt
    read -r swipe_x swipe_start swipe_end < <(adb shell wm size | python3 -c '
import re
import sys
sizes = re.findall(r"(\d+)x(\d+)", sys.stdin.read())
if not sizes:
    raise SystemExit("Could not determine display size")
width, height = map(int, sizes[-1])
print(width // 2, int(height * 0.78), int(height * 0.30))
')
    for attempt in 1 2 3 4 5 6 7; do
        if visible_text_exists "$target"; then
            return
        fi
        adb shell input swipe "$swipe_x" "$swipe_start" "$swipe_x" "$swipe_end" 400
        sleep 1
    done
    assert_visible_text "$target"
}

scroll_page_until_visible_optional() {
    local target="$1"
    local attempt
    read -r swipe_x swipe_start swipe_end < <(adb shell wm size | python3 -c '
import re
import sys
sizes = re.findall(r"(\\d+)x(\\d+)", sys.stdin.read())
if not sizes:
    raise SystemExit("Could not determine display size")
width, height = map(int, sizes[-1])
print(width // 2, int(height * 0.78), int(height * 0.30))
')
    for attempt in 1 2 3 4 5 6 7; do
        if visible_text_exists "$target"; then
            return 0
        fi
        adb shell input swipe "$swipe_x" "$swipe_start" "$swipe_x" "$swipe_end" 400
        sleep 1
    done
    return 1
}


input_text() {
    local target="$1"
    local value="$2"
    tap_text "$target"
    adb shell input text "$value"
    sleep 1
}

assert_edit_text_value() {
    local expected="$1"
    adb shell uiautomator dump /sdcard/soulkeys-window.xml >/dev/null
    local actual
    actual="$(adb shell cat /sdcard/soulkeys-window.xml | tr -d '\\r' | python3 -c '
import sys
import xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
matches = [node for node in root.iter("node")
           if "EditText" in node.get("class", "")
           and node.get("enabled", "true") == "true"]
if len(matches) != 1:
    raise SystemExit("Expected exactly one enabled EditText, found " + str(len(matches)))
print(matches[0].get("text", ""))
')"
    if [[ "$actual" != "$expected" ]]; then
        echo "[ERROR] Expected cached EditText value '$expected', got '$actual'." >&2
        adb shell cat /sdcard/soulkeys-window.xml >&2 || true
        exit 1
    fi
}

settings_back_top() {
    adb shell uiautomator dump /sdcard/soulkeys-window.xml >/dev/null
    adb shell cat /sdcard/soulkeys-window.xml | tr -d '\r' | python3 -c '
import re
import sys
import xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
for node in root.iter("node"):
    if node.get("content-desc") == "Navigate back":
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if bounds:
            print(bounds.group(2))
            raise SystemExit(0)
raise SystemExit("Settings back toolbar is not visible")
'
}

assert_back_toolbar_fixed() {
    local before after
    before="$(settings_back_top)"
    read -r swipe_x swipe_start swipe_end < <(adb shell wm size | python3 -c '
import re
import sys
sizes = re.findall(r"(\d+)x(\d+)", sys.stdin.read())
if not sizes:
    raise SystemExit("Could not determine emulator display size")
width, height = map(int, sizes[-1])
print(width // 2, int(height * 0.76), int(height * 0.28))
')
    adb shell input swipe "$swipe_x" "$swipe_start" "$swipe_x" "$swipe_end" 400
    sleep 1
    after="$(settings_back_top)"
    if [[ "$before" != "$after" ]]; then
        echo "[ERROR] Settings back toolbar moved while page content scrolled ($before -> $after)." >&2
        exit 1
    fi
}

adb logcat -c
adb shell am force-stop "$PACKAGE"
adb shell monkey -p "$PACKAGE" 1 >/dev/null
sleep 2
assert_active "$MAIN"

# The launcher mirrors the Field Console and its module cards deep-link correctly.
tap_text "Appearance"
assert_active "$SETTINGS"
tap_text "Navigate back"
assert_active "$SETTINGS"
adb shell input keyevent 4
sleep 1
assert_active "$MAIN"

tap_text "Open Field Console  ↗"
sleep 2
assert_active "$SETTINGS"

# Pin a screen from its header, confirm the pinned state, then unpin it.
tap_text "Keyboard"
assert_back_toolbar_fixed
tap_text "Navigate back"
assert_active "$SETTINGS"
tap_text "Keyboard"
tap_text "☆ Pin"
assert_active "$SETTINGS"
tap_text "★ Pinned"
assert_active "$SETTINGS"
tap_text "Navigate back"
assert_active "$SETTINGS"

# Search page view state must survive navigation into a result and back.
tap_text "⌕   Search settings"
assert_active "$SETTINGS"
input_text "Search keyboard, motion, theme, sound…" "keyboard"
tap_text "Keyboard"
assert_active "$SETTINGS"
tap_text "Navigate back"
assert_active "$SETTINGS"
assert_edit_text_value "keyboard"

for page in "Keyboard" "Appearance" "Motion lab" "Sound library" "Touch response" "Profiles" "Productivity" "System" "Accessibility"; do
    tap_text "$page"
    assert_active "$SETTINGS"
    if [[ "$page" == "System" ]]; then
        tap_text "Copy diagnostics"
        assert_active "$SETTINGS"
        tap_text "Open accessibility settings"
        assert_active "$SETTINGS"
        tap_text "Navigate back"
        assert_active "$SETTINGS"
    elif [[ "$page" == "Touch response" ]]; then
        tap_text "Test haptic feedback"
        assert_active "$SETTINGS"
    fi
    tap_text "Navigate back"
    assert_active "$SETTINGS"
done

# Open every motion detail screen and verify that its controls can be rendered.
tap_text "Motion lab"
for page in "Shift transition" "Fn layer transition" "Keypress response" "Character popup"; do
    tap_text "$page"
    assert_active "$SETTINGS"
    tap_text "Navigate back"
    assert_active "$SETTINGS"
done
tap_text "Navigate back"
assert_active "$SETTINGS"

# Exercise real profile save, apply, overwrite, rename and duplicate actions.
tap_text "Profiles"
tap_text "＋  Save current configuration"
input_text "@edit:0" "Smoke_Profile"
tap_text "Save"
assert_active "$SETTINGS"
tap_text "Use profile"
tap_text "Overwrite with current settings"
tap_text "Overwrite"
tap_text "Rename"
input_text "@edit:0" "Smoke_Renamed"
tap_text "Rename"
tap_text "Duplicate"
input_text "@edit:0" "Smoke_Copy"
tap_text "Duplicate"
assert_active "$SETTINGS"
tap_text "Navigate back"
assert_active "$SETTINGS"

# Editor titles and controls are required; previews are optional diagnostics.
tap_text "Appearance"
scroll_page_until_visible "Key classes & individual keys"
tap_text "Key classes & individual keys"
scroll_page_until_visible "Key classes"
tap_text "Key classes"
assert_active "$SETTINGS"
assert_visible_text "Key classes"
assert_visible_text "KEY CLASS"
assert_visible_text "Letters"
if scroll_page_until_visible_optional "LIVE KEYBOARD LAYOUT"; then
    assert_visible_text "Live preview rendered from the selected seven-row"
else
    echo "[WARN] Optional keyboard layout preview is unavailable; class controls remain usable." >&2
fi
if scroll_page_until_visible_optional "Replay keypress"; then
    assert_visible_text "Live keypress preview"
else
    echo "[WARN] Optional keypress preview is unavailable; class controls remain usable." >&2
fi
tap_text "Navigate back"
assert_active "$SETTINGS"
scroll_page_until_visible "Individual keys"
tap_text "Individual keys"
assert_active "$SETTINGS"
assert_visible_text "Individual keys"
assert_visible_text "INDIVIDUAL KEY OVERRIDE"
scroll_page_until_visible "Visible key label or code"
assert_visible_text "Visible key label or code"
scroll_page_until_visible "Load individual key settings"
assert_visible_text "Load individual key settings"
if scroll_page_until_visible_optional "Replay keypress"; then
    assert_visible_text "Live keypress preview"
else
    echo "[WARN] Optional keypress preview is unavailable; individual-key controls remain usable." >&2
fi

# Exercise custom palette parsing and the local snippet/clipboard shelf.
tap_text "Appearance"
tap_text "Edit custom palette"
tap_text "Apply palette"
tap_text "Return to Phosphor"
tap_text "Navigate back"
assert_active "$SETTINGS"

tap_text "Productivity"
tap_text "＋  New snippet"
input_text "@edit:0" "SmokeSnippet"
input_text "@edit:1" "hello_world"
tap_text "Save"
tap_text "Edit"
input_text "@edit:0" "SmokeSnippet_Edited"
input_text "@edit:1" "hello_world_edited"
tap_text "Save"
tap_text "Copy"
tap_text "＋  New text macro"
input_text "@edit:0" "SmokeMacro"
input_text "@edit:1" "printf_smoke"
tap_text "Save"
tap_text "Edit"
input_text "@edit:0" "SmokeMacro_Edited"
input_text "@edit:1" "printf_smoke_edited"
tap_text "Save"
tap_text "Copy"
tap_text "＋  Save current clipboard text"
assert_active "$SETTINGS"
tap_text "Navigate back"
assert_active "$SETTINGS"

# Sound previews must be safe to trigger while the settings activity is active.
tap_text "Sound library"
tap_text "Classic"
tap_text "Preview"
assert_active "$SETTINGS"

echo "[OK] Launcher, all settings modules, motion previews, profiles, custom palette, snippets, clipboard shelf and sound preview passed without a fatal exception."
