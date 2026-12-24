#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
UPSTREAM_URL="https://github.com/klausw/hackerskeyboard.git"
UPSTREAM_COMMIT="9202d9d8b1d379f1a20edf08ed7e7149038c8e43"
UPSTREAM_DIR="$ROOT/third_party/hackerskeyboard"

info() { printf '[INFO] %s\n' "$1"; }
die() { printf '[ERROR] %s\n' "$1" >&2; exit 1; }

mkdir -p "$ROOT/third_party"

if [[ -d "$UPSTREAM_DIR/.git" ]]; then
  current="$(git -C "$UPSTREAM_DIR" rev-parse HEAD 2>/dev/null || true)"
  if [[ "$current" != "$UPSTREAM_COMMIT" ]]; then
    info "Resetting upstream checkout to pinned revision $UPSTREAM_COMMIT"
    git -C "$UPSTREAM_DIR" fetch --depth 1 origin "$UPSTREAM_COMMIT"
    git -C "$UPSTREAM_DIR" checkout --detach "$UPSTREAM_COMMIT"
    git -C "$UPSTREAM_DIR" reset --hard "$UPSTREAM_COMMIT"
  else
    info "Pinned Hacker's Keyboard source is already present."
  fi
elif [[ -e "$UPSTREAM_DIR" ]]; then
  backup="$UPSTREAM_DIR.incomplete-$(date +%Y%m%d-%H%M%S)"
  printf '[WARN] Preserving incomplete checkout as %s\n' "$backup"
  mv "$UPSTREAM_DIR" "$backup"
  git clone --filter=blob:none --no-checkout "$UPSTREAM_URL" "$UPSTREAM_DIR"
  git -C "$UPSTREAM_DIR" fetch --depth 1 origin "$UPSTREAM_COMMIT"
  git -C "$UPSTREAM_DIR" checkout --detach "$UPSTREAM_COMMIT"
else
  info "Cloning Hacker's Keyboard upstream."
  git clone --filter=blob:none --no-checkout "$UPSTREAM_URL" "$UPSTREAM_DIR"
  git -C "$UPSTREAM_DIR" fetch --depth 1 origin "$UPSTREAM_COMMIT"
  git -C "$UPSTREAM_DIR" checkout --detach "$UPSTREAM_COMMIT"
fi

actual="$(git -C "$UPSTREAM_DIR" rev-parse HEAD)"
[[ "$actual" == "$UPSTREAM_COMMIT" ]] || die "Expected $UPSTREAM_COMMIT, got $actual"

for required in \
  LICENSE \
  app/src/main/AndroidManifest.xml \
  app/src/main/java/org/pocketworkstation/pckeyboard/LatinIME.java \
  app/src/main/res/xml/kbd_compact.xml \
  app/src/main/res/xml/kbd_compact_fn.xml; do
  [[ -f "$UPSTREAM_DIR/$required" ]] || die "Pinned source is missing required path: $required"
done

info "Hacker's Keyboard pinned at $actual"
info "Default layout baseline: app/src/main/res/xml/kbd_compact.xml"
