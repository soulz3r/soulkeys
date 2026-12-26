#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
VERSION_FILE="${SOULKEYS_VERSION_FILE:-$ROOT/VERSION}"

die() {
  printf '[ERROR] %s\n' "$1" >&2
  exit 1
}

[[ -f "$VERSION_FILE" ]] || die "Missing VERSION file: $VERSION_FILE"
IFS= read -r VERSION_NAME < "$VERSION_FILE" || true

[[ "$VERSION_NAME" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(\.(0|[1-9][0-9]*))?$ ]] ||
  die "VERSION must use MAJOR.MINOR.PATCH or MAJOR.MINOR.PATCH.REVISION form."

major=$((10#${BASH_REMATCH[1]}))
minor=$((10#${BASH_REMATCH[2]}))
patch=$((10#${BASH_REMATCH[3]}))
revision=$((10#${BASH_REMATCH[5]:-0}))

(( major <= 21 )) || die "Major version must be between 0 and 21."
(( minor <= 99 )) || die "Minor version must be between 0 and 99."
(( patch <= 999 )) || die "Patch version must be between 0 and 999."
(( revision <= 999 )) || die "Revision version must be between 0 and 999."

# Fixed decimal slots keep Android versionCode monotonic across all four components.
VERSION_CODE=$((major * 100000000 + minor * 1000000 + patch * 1000 + revision))
(( VERSION_CODE > 0 && VERSION_CODE <= 2100000000 )) ||
  die "Derived Android versionCode is outside Android's supported range."

case "${1:---all}" in
  --name) printf '%s\n' "$VERSION_NAME" ;;
  --code) printf '%s\n' "$VERSION_CODE" ;;
  --tag)  printf 'v%s\n' "$VERSION_NAME" ;;
  --apk)  printf 'soulkeys-%s.apk\n' "$VERSION_NAME" ;;
  --all)
    printf 'VERSION_NAME=%s\n' "$VERSION_NAME"
    printf 'VERSION_CODE=%s\n' "$VERSION_CODE"
    printf 'GIT_TAG=v%s\n' "$VERSION_NAME"
    printf 'APK_NAME=soulkeys-%s.apk\n' "$VERSION_NAME"
    ;;
  *)
    die "Usage: scripts/version.sh [--name|--code|--tag|--apk|--all]"
    ;;
esac
