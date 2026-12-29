#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
require_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    printf '[ERROR] Missing required command: %s\n' "$1" >&2
    exit 1
  }
}

require_cmd git
require_cmd bash

printf '\n==> Preparing SoulKeys source tree\n'
bash "$ROOT/scripts/fetch-upstream.sh"

printf '\n[OK] SoulKeys source is ready.\n'
printf '[INFO] Upstream source: %s\n' "$ROOT/third_party/hackerskeyboard"
