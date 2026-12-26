#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$ROOT"

ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$ANDROID_HOME/build-tools/36.0.0}"
export ANDROID_HOME ANDROID_BUILD_TOOLS="$BUILD_TOOLS"

printf '\n== SoulKeys %s: local verification ==\n' "$(scripts/version.sh --name)"
bash -n build.sh setup.sh scripts/fetch-upstream.sh scripts/version.sh \
  scripts/smoke-settings-emulator.sh scripts/test-foundation.sh scripts/test-local.sh
python3 -m py_compile scripts/prepare-source.py scripts/soulkeys_motion.py \
  scripts/soulkeys_sound.py scripts/test-prepared-layout.py

printf '\n== Foundation tests ==\n'
bash scripts/test-foundation.sh

printf '\n== Build APK ==\n'
./build.sh --no-serve

printf '\n== Prepared keyboard layout ==\n'
python3 scripts/test-prepared-layout.py

APK="build/$(scripts/version.sh --apk)"
test -s "$APK"
test -x "$BUILD_TOOLS/apksigner"
"$BUILD_TOOLS/apksigner" verify --verbose "$APK"

printf '\nPASS: local source, foundation, layout and APK verification.\n'
printf 'APK: %s\n' "$APK"

if [[ "${1:-}" == "--emulator" ]]; then
  printf '\n== Android emulator settings smoke test ==\n'
  bash scripts/smoke-settings-emulator.sh
fi
