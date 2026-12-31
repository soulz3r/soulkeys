#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$ROOT"

BUILD_REF="$(git symbolic-ref --quiet --short HEAD || git describe --tags --exact-match 2>/dev/null || true)"
bash scripts/check-build-ref.sh "$(scripts/version.sh --name)" "$BUILD_REF"

ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$ANDROID_HOME/build-tools/36.0.0}"
HOST_OS="$(uname -s)"
if [[ -n "${LINUX_BASH:-}" ]]; then
  LINUX_BASH="$LINUX_BASH"
elif [[ "$HOST_OS" == "FreeBSD" ]]; then
  LINUX_BASH=/compat/linux/bin/bash
else
  LINUX_BASH="$(command -v bash)"
fi
export ANDROID_HOME ANDROID_BUILD_TOOLS="$BUILD_TOOLS"

printf '\n== SoulKeys %s: local verification ==\n' "$(scripts/version.sh --name)"
bash -n build.sh setup.sh scripts/fetch-upstream.sh scripts/version.sh \
  scripts/check-build-ref.sh scripts/test-version.sh scripts/test-signing-policy.sh scripts/smoke-settings-emulator.sh scripts/test-foundation.sh scripts/test-local.sh
python3 -m py_compile scripts/prepare-source.py scripts/soulkeys_motion.py \
  scripts/soulkeys_sound.py scripts/test-prepared-layout.py scripts/test-prepare-structure.py
python3 -m compileall -q scripts/prepare_source scripts/prepared_layout_checks
python3 scripts/test-prepare-structure.py

printf '\n== Version tests ==\n'
bash scripts/test-version.sh

printf '\n== Signing policy tests ==\n'
bash scripts/test-signing-policy.sh

printf '\n== Foundation tests ==\n'
bash scripts/test-foundation.sh

printf '\n== Build APK ==\n'
./build.sh --no-serve

printf '\n== Prepared keyboard layout ==\n'
python3 scripts/test-prepared-layout.py

APK="build/$(scripts/version.sh --apk)"
test -s "$APK"
test -f "$BUILD_TOOLS/apksigner"
test -x "$LINUX_BASH"
test -x "$BUILD_TOOLS/aapt2"
test -x "$BUILD_TOOLS/zipalign"
"$LINUX_BASH" "$BUILD_TOOLS/apksigner" verify --verbose "$APK"
"$BUILD_TOOLS/zipalign" -c -P 16 -v 4 "$APK"

BADGING="$("$BUILD_TOOLS/aapt2" dump badging "$APK")"
EXPECTED_PACKAGE="package: name='com.soulz3r.soulkeys' versionCode='$(scripts/version.sh --code)' versionName='$(scripts/version.sh --name)'"
if ! grep -Fq "$EXPECTED_PACKAGE" <<< "$BADGING"; then
  printf '[ERROR] APK package metadata does not match %s.\n' "$(scripts/version.sh --name)" >&2
  exit 1
fi

printf '\nPASS: local source, foundation, layout and APK verification.\n'
printf 'APK: %s\n' "$APK"

if [[ "${1:-}" == "--emulator" ]]; then
  printf '\n== Android emulator settings smoke test ==\n'
  bash scripts/smoke-settings-emulator.sh
fi
