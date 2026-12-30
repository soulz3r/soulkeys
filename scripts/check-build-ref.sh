#!/usr/bin/env bash
set -Eeuo pipefail

expected_version="${1:-}"
build_ref="${2:-}"

if [[ -z "$expected_version" || -z "$build_ref" ]]; then
  printf '[ERROR] Usage: scripts/check-build-ref.sh VERSION BRANCH_OR_TAG\n' >&2
  exit 2
fi

case "$build_ref" in
  main|"$expected_version"|"v$expected_version"|"$expected_version"-*)
    printf '[OK] Build ref %s matches VERSION %s.\n' "$build_ref" "$expected_version"
    ;;
  *)
    printf '[ERROR] Build ref %s does not match VERSION %s. Switch to %s before building.\n' \
      "$build_ref" "$expected_version" "$expected_version" >&2
    exit 1
    ;;
esac
