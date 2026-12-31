#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
BUILD_SCRIPT="$ROOT/build.sh"

fail() {
  printf '[FAIL] %s\n' "$1" >&2
  exit 1
}

grep -Fq 'KEYSTORE="${SOULKEYS_KEYSTORE:-$ANDROID_HOME/keystores/soulkeys-release.jks}"' "$BUILD_SCRIPT" ||
  fail "The default build keystore must be the persistent release keystore."
grep -Fq 'KEYSTORE_PASSWORD="${SOULKEYS_KEYSTORE_PASSWORD:-}"' "$BUILD_SCRIPT" ||
  fail "The store password must not have a built-in fallback."
grep -Fq 'KEY_PASSWORD="${SOULKEYS_KEY_PASSWORD:-}"' "$BUILD_SCRIPT" ||
  fail "The key password must not have a built-in fallback."
grep -Fq 'check_signing_key' "$BUILD_SCRIPT" ||
  fail "The build must validate the existing signing key before compilation."
grep -Fq 'prompt_secret()' "$BUILD_SCRIPT" ||
  fail "Interactive local builds must prompt for missing passwords."
grep -Fq 'read -r -s REPLY < /dev/tty' "$BUILD_SCRIPT" ||
  fail "Password prompts must hide input and read from the controlling terminal."
grep -Fq 'keytool -list' "$BUILD_SCRIPT" ||
  fail "The build must validate the configured keystore alias."
if grep -Fq 'keytool -genkeypair' "$BUILD_SCRIPT"; then
  fail "The normal build must never generate a replacement signing key."
fi
if grep -Fq 'soulkeys-debug.jks' "$BUILD_SCRIPT"; then
  fail "The release build must not default to a debug keystore."
fi

printf '[OK] Persistent signing key is required; no debug-key fallback or automatic key generation.\n'
