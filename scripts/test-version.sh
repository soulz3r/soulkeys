#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
TEMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TEMP_DIR"' EXIT
TEST_VERSION_FILE="$TEMP_DIR/VERSION"

fail() {
  printf '[FAIL] %s\n' "$1" >&2
  exit 1
}

expect_version() {
  local version="$1"
  local expected_code="$2"
  printf '%s\n' "$version" > "$TEST_VERSION_FILE"

  [[ "$(SOULKEYS_VERSION_FILE="$TEST_VERSION_FILE" "$ROOT/scripts/version.sh" --name)" == "$version" ]] ||
    fail "Version name mismatch for $version"
  [[ "$(SOULKEYS_VERSION_FILE="$TEST_VERSION_FILE" "$ROOT/scripts/version.sh" --code)" == "$expected_code" ]] ||
    fail "Android versionCode mismatch for $version"
  [[ "$(SOULKEYS_VERSION_FILE="$TEST_VERSION_FILE" "$ROOT/scripts/version.sh" --tag)" == "v$version" ]] ||
    fail "Git tag mismatch for $version"
  [[ "$(SOULKEYS_VERSION_FILE="$TEST_VERSION_FILE" "$ROOT/scripts/version.sh" --apk)" == "soulkeys-$version.apk" ]] ||
    fail "APK filename mismatch for $version"
}

expect_invalid() {
  local version="$1"
  printf '%s\n' "$version" > "$TEST_VERSION_FILE"
  if SOULKEYS_VERSION_FILE="$TEST_VERSION_FILE" "$ROOT/scripts/version.sh" --all >/dev/null 2>&1; then
    fail "Invalid version was accepted: $version"
  fi
}

expect_version "0.0.8" "8000"
expect_version "0.0.8.0" "8000"
expect_version "0.0.8.1" "8001"
expect_version "0.0.8.2" "8002"
expect_version "0.0.8.3" "8003"
expect_version "0.0.8.4" "8004"
expect_version "0.0.8.5" "8005"
expect_version "0.0.8.6" "8006"
expect_version "0.0.8.7" "8007"
expect_version "0.0.8.8" "8008"
bash "$ROOT/scripts/check-build-ref.sh" "0.0.8.3" "0.0.8.3" >/dev/null
bash "$ROOT/scripts/check-build-ref.sh" "0.0.8.3" "v0.0.8.3" >/dev/null
bash "$ROOT/scripts/check-build-ref.sh" "0.0.9" "0.0.9-suggestions" >/dev/null
bash "$ROOT/scripts/check-build-ref.sh" "0.0.8.3" "main" >/dev/null
if bash "$ROOT/scripts/check-build-ref.sh" "0.0.8.3" "0.0.8.2" >/dev/null 2>&1; then
  fail "Mismatched milestone branch was allowed to build another version"
fi
expect_version "0.0.8.9" "8009"
expect_version "0.0.9" "9000"
expect_version "0.1.0" "1000000"
expect_version "1.0.0" "100000000"
expect_version "21.0.0" "2100000000"

expect_invalid "0.0"
expect_invalid "0.0.8."
expect_invalid "0.0.08"
expect_invalid "0.0.8.01"
expect_invalid "22.0.0"
expect_invalid "0.100.0"
expect_invalid "0.0.1000"
expect_invalid "0.0.8.1000"
expect_invalid "0.0.0"

printf '[OK] Version names, Android version codes, tags, APK names and invalid inputs.\n'
