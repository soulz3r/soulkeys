#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
HOST_OS="$(uname -s)"
ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
ANDROID_PLATFORM=36
MIN_API=21
TARGET_API=28
ABI=arm64-v8a
APPLICATION_ID=com.soulz3r.soulkeys
SERVER_PORT="${SERVER_PORT:-8000}"
SERVE_AFTER_BUILD="${SERVE_AFTER_BUILD:-1}"

VERSION_NAME="$("$ROOT/scripts/version.sh" --name)"
VERSION_CODE="$("$ROOT/scripts/version.sh" --code)"
APK_NAME="$("$ROOT/scripts/version.sh" --apk)"

if [[ -n "${ANDROID_NDK_HOME:-}" ]]; then
  NDK="$ANDROID_NDK_HOME"
elif [[ "$HOST_OS" == "FreeBSD" && -d "$ANDROID_HOME/ndk/android-ndk-r27c" ]]; then
  NDK="$ANDROID_HOME/ndk/android-ndk-r27c"
elif [[ -d "$ANDROID_HOME/ndk/27.2.12479018" ]]; then
  NDK="$ANDROID_HOME/ndk/27.2.12479018"
else
  NDK="$ANDROID_HOME/ndk/android-ndk-r27c"
fi

if [[ -n "${ANDROID_BUILD_TOOLS:-}" ]]; then
  BUILD_TOOLS="$ANDROID_BUILD_TOOLS"
elif [[ "$HOST_OS" == "FreeBSD" && -d "$ANDROID_HOME/downloads/build-tools-temp/android-16" ]]; then
  BUILD_TOOLS="$ANDROID_HOME/downloads/build-tools-temp/android-16"
else
  BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
fi

if [[ -n "${LINUX_BASH:-}" ]]; then
  LINUX_BASH="$LINUX_BASH"
elif [[ "$HOST_OS" == "FreeBSD" ]]; then
  LINUX_BASH=/compat/linux/bin/bash
else
  LINUX_BASH="$(command -v bash)"
fi

BUILD="$ROOT/build"
UPSTREAM="$ROOT/third_party/hackerskeyboard"
WORK="$BUILD/work"
CLASSES="$BUILD/classes"
GEN_JAVA="$BUILD/generated"
DEX="$BUILD/dex"
NATIVE="$BUILD/native"
APK_EXTRA="$BUILD/apk-extra"
RESOURCES="$BUILD/resources.zip"
UNSIGNED="$BUILD/unsigned.apk"
ALIGNED="$BUILD/aligned.apk"
if [[ "${SOULKEYS_RELEASE_BUILD:-0}" == "1" ]]; then
  APK="$BUILD/$APK_NAME"
else
  APK="$BUILD/${APK_NAME%.apk}-debug.apk"
fi
ANDROID_JAR="$ANDROID_HOME/platforms/android-$ANDROID_PLATFORM/android.jar"
AAPT2="$BUILD_TOOLS/aapt2"
D8_JAR="$BUILD_TOOLS/lib/d8.jar"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"
if [[ "${SOULKEYS_RELEASE_BUILD:-0}" == "1" ]]; then
  KEYSTORE="${SOULKEYS_KEYSTORE:-}"
  KEYSTORE_PASSWORD="${SOULKEYS_KEYSTORE_PASSWORD:-}"
  KEY_PASSWORD="${SOULKEYS_KEY_PASSWORD:-}"
  if [[ -z "$KEYSTORE" ]]; then
    printf '[ERROR] SOULKEYS_KEYSTORE must explicitly point to the persistent release keystore.\\n' >&2
    exit 1
  fi
else
  KEYSTORE="${SOULKEYS_KEYSTORE:-$ANDROID_HOME/keystores/soulkeys-debug.jks}"
  KEYSTORE_PASSWORD="${SOULKEYS_KEYSTORE_PASSWORD:-android}"
  KEY_PASSWORD="${SOULKEYS_KEY_PASSWORD:-android}"
fi
KEY_ALIAS="${SOULKEYS_KEY_ALIAS:-soulkeys}"
NDK_HOST="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
NDK_SYSROOT="$NDK_HOST/sysroot"
CLANGXX="$NDK_HOST/bin/clang++"
LIBCXX_SHARED="$NDK_SYSROOT/usr/lib/aarch64-linux-android/libc++_shared.so"
LLVM_READELF="$NDK_HOST/bin/llvm-readelf"

step() { printf '\n==> %s\n' "$1"; }
info() { printf '[INFO] %s\n' "$1"; }
die() { printf '\n[ERROR] %s\n' "$1" >&2; exit 1; }
require_cmd() { command -v "$1" >/dev/null 2>&1 || die "Missing command: $1"; }
require_file() { [[ -f "$1" ]] || die "Missing file: $1"; }
require_exec() { [[ -x "$1" ]] || die "Missing executable: $1"; }

verify_build_ref() {
  require_cmd git
  local current_ref="${GITHUB_HEAD_REF:-${GITHUB_REF_NAME:-}}"
  if [[ -z "$current_ref" ]]; then
    current_ref="$(git -C "$ROOT" symbolic-ref --quiet --short HEAD || true)"
  fi
  if [[ -z "$current_ref" ]]; then
    current_ref="$(git -C "$ROOT" describe --tags --exact-match 2>/dev/null || true)"
  fi
  bash "$ROOT/scripts/check-build-ref.sh" "$VERSION_NAME" "$current_ref"
}

on_error() {
  local line="$1" status="$2"
  trap - ERR
  printf '\n[ERROR] Build failed at line %s (exit %s).\n' "$line" "$status" >&2
  exit "$status"
}
trap 'on_error "$LINENO" "$?"' ERR

download_file() {
  local url="$1" destination="$2"
  if command -v fetch >/dev/null 2>&1; then
    fetch -o "$destination" "$url"
  elif command -v curl >/dev/null 2>&1; then
    curl --fail --location --retry 5 --retry-all-errors --retry-delay 2 \
      --output "$destination" "$url"
  else
    die "A downloader is required (FreeBSD fetch or curl)"
  fi
}

sha256_file() {
  if command -v sha256 >/dev/null 2>&1; then
    sha256 -q "$1"
  elif command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | awk '{print $1}'
  else
    die "Missing SHA-256 utility (sha256 or sha256sum)"
  fi
}

check_host() {
  step "Checking build host and Android SDK"
  if [[ "${SOULKEYS_RELEASE_BUILD:-0}" == "1" ]]; then
    [[ -n "$KEYSTORE_PASSWORD" ]] || die "SOULKEYS_KEYSTORE_PASSWORD is required for release builds."
    [[ -n "$KEY_PASSWORD" ]] || die "SOULKEYS_KEY_PASSWORD is required for release builds."
    [[ -n "${SOULKEYS_EXPECTED_CERT_SHA256:-}" ]] || die "SOULKEYS_EXPECTED_CERT_SHA256 is required for release builds."
  fi
  for cmd in git python3 javac java keytool zip unzip awk find xargs; do require_cmd "$cmd"; done
  if [[ "$HOST_OS" == "FreeBSD" ]]; then
    require_cmd fetch
    require_cmd sha256
  else
    require_cmd curl
    require_cmd sha256sum
  fi

  require_file "$ANDROID_JAR"
  require_file "$D8_JAR"
  require_exec "$AAPT2"
  require_exec "$ZIPALIGN"
  require_file "$APKSIGNER"
  require_exec "$LINUX_BASH"

  info "Host: $HOST_OS"
  info "Version: $VERSION_NAME (versionCode $VERSION_CODE)"
  info "Target: Android API $TARGET_API; min API $MIN_API; ABI $ABI"
  info "Build tools: $BUILD_TOOLS"
  info "NDK: $NDK"
}

prepare_ndk() {
  step "Preparing Android NDK r27c"
  if [[ ! -x "$CLANGXX" ]]; then
    local archive="$ANDROID_HOME/downloads/android-ndk-r27c-linux.zip"
    mkdir -p "$ANDROID_HOME/downloads" "$ANDROID_HOME/ndk"
    if [[ ! -f "$archive" ]]; then
      info "Downloading Android NDK r27c Linux host tools"
      download_file https://dl.google.com/android/repository/android-ndk-r27c-linux.zip "$archive"
    fi
    unzip -q -o "$archive" -d "$ANDROID_HOME/ndk"
  fi
  require_exec "$CLANGXX"
  require_file "$LIBCXX_SHARED"
  require_exec "$LLVM_READELF"
  "$CLANGXX" --version >/dev/null
}

prepare_source() {
  step "Fetching pinned Hacker's Keyboard source"
  bash "$ROOT/setup.sh"
  require_file "$UPSTREAM/app/src/main/AndroidManifest.xml"

  step "Preparing SoulKeys application sources"
  rm -rf "$WORK"
  mkdir -p "$WORK"
  python3 "$ROOT/scripts/prepare-source.py" "$UPSTREAM" "$WORK" "$APPLICATION_ID"
}

verify_16k_elf_alignment() {
  local library="$1"
  local alignments
  alignments="$("$LLVM_READELF" -lW "$library" | awk '$1 == "LOAD" { print $NF }')"
  [[ -n "$alignments" ]] || die "Could not read ELF LOAD segments: $library"

  while IFS= read -r alignment; do
    [[ "$alignment" =~ ^0x[[:xdigit:]]+$ ]] ||
      die "Unexpected ELF LOAD alignment '$alignment' in $library"
    local bytes=$((alignment))
    (( bytes >= 16384 && bytes % 16384 == 0 )) ||
      die "ELF LOAD segment is not 16 KB aligned ($alignment): $library"
  done <<< "$alignments"

  info "Verified 16 KB ELF alignment: $(basename "$library")"
}

build_native() {
  step "Building Android ARM64 native dictionary library"
  rm -rf "$NATIVE" "$APK_EXTRA"
  mkdir -p "$NATIVE" "$APK_EXTRA/lib/$ABI"

  "$CLANGXX" \
    --target="aarch64-linux-android$MIN_API" \
    --sysroot="$NDK_SYSROOT" \
    -std=c++17 -O2 -fPIC -shared \
    -I"$WORK/cpp" \
    "$WORK/cpp/org_pocketworkstation_pckeyboard_BinaryDictionary.cpp" \
    "$WORK/cpp/dictionary.cpp" \
    "$WORK/cpp/char_utils.cpp" \
    -Wl,-soname,libjni_pckeyboard.so \
    -Wl,-z,max-page-size=16384 \
    -Wl,-z,common-page-size=16384 \
    -llog \
    -o "$NATIVE/libjni_pckeyboard.so"

  require_file "$NATIVE/libjni_pckeyboard.so"
  verify_16k_elf_alignment "$NATIVE/libjni_pckeyboard.so"
  verify_16k_elf_alignment "$LIBCXX_SHARED"
  cp "$NATIVE/libjni_pckeyboard.so" "$APK_EXTRA/lib/$ABI/"
  cp "$LIBCXX_SHARED" "$APK_EXTRA/lib/$ABI/"
}

compile_resources() {
  step "Compiling Android resources"
  rm -rf "$GEN_JAVA"
  mkdir -p "$GEN_JAVA"

  # AAPT2 is a Linux binary under FreeBSD Linuxulator. Give its Java
  # generator a path relative to the build working directory instead of an
  # absolute FreeBSD /home/... path. All input/output paths remain absolute.
  (
    cd "$BUILD"
    "$AAPT2" compile --dir "$WORK/res" -o "$RESOURCES"
    "$AAPT2" link -o "$UNSIGNED" \
      --manifest "$WORK/AndroidManifest.xml" \
      --java "generated" \
      --custom-package org.pocketworkstation.pckeyboard \
      -I "$ANDROID_JAR" \
      -R "$RESOURCES" \
      -A "$WORK/assets" \
      --auto-add-overlay \
      --min-sdk-version "$MIN_API" \
      --target-sdk-version "$TARGET_API" \
      --version-code "$VERSION_CODE" \
      --version-name "$VERSION_NAME"
  )

  require_file "$UNSIGNED"
  require_file "$GEN_JAVA/org/pocketworkstation/pckeyboard/R.java"
}

compile_java() {
  step "Compiling Java sources and converting to DEX"
  rm -rf "$CLASSES" "$DEX"
  mkdir -p "$CLASSES" "$DEX"

  local sources=()
  while IFS= read -r -d '' file; do sources+=("$file"); done < <(
    find "$WORK/java" "$GEN_JAVA" -type f -name '*.java' -print0
  )
  (("${#sources[@]}" > 0)) || die "No Java source files found"

  javac --release 8 -Xlint:-options -encoding UTF-8 \
    -classpath "$ANDROID_JAR:$WORK/libs/voiceimeutils.jar" \
    -d "$CLASSES" "${sources[@]}"

  local class_files=()
  while IFS= read -r -d '' file; do class_files+=("$file"); done < <(
    find "$CLASSES" -type f -name '*.class' -print0
  )
  (("${#class_files[@]}" > 0)) || die "Java compilation produced no class files"

  java -cp "$D8_JAR" com.android.tools.r8.D8 \
    --lib "$ANDROID_JAR" \
    --min-api "$MIN_API" \
    --output "$DEX" \
    "${class_files[@]}" "$WORK/libs/voiceimeutils.jar"
  require_file "$DEX/classes.dex"
}

package_apk() {
  step "Packaging, aligning and signing SoulKeys $VERSION_NAME"
  (cd "$DEX" && zip -q "$UNSIGNED" classes.dex)
  (cd "$APK_EXTRA" && zip -q -r "$UNSIGNED" lib)

  "$ZIPALIGN" -P 16 -f -v 4 "$UNSIGNED" "$ALIGNED"
  "$ZIPALIGN" -c -P 16 -v 4 "$ALIGNED"

  if [[ "${SOULKEYS_RELEASE_BUILD:-0}" == "1" ]]; then
    [[ -f "$KEYSTORE" ]] || die "Release signing keystore is missing: $KEYSTORE. Refusing to generate a replacement key."
    keytool -list -keystore "$KEYSTORE" \
      -storepass "$KEYSTORE_PASSWORD" \
      -alias "$KEY_ALIAS" >/dev/null 2>&1 ||
      die "Release keystore cannot be opened with alias '$KEY_ALIAS'. Check the existing persistent release key and credentials."
  else
    mkdir -p "$(dirname "$KEYSTORE")"
    if [[ ! -f "$KEYSTORE" ]]; then
      step "Creating local SoulKeys debug signing key"
      keytool -genkeypair -noprompt \
        -keystore "$KEYSTORE" \
        -storepass "$KEYSTORE_PASSWORD" \
        -keypass "$KEY_PASSWORD" \
        -alias "$KEY_ALIAS" \
        -dname "CN=SoulKeys Debug,O=soulz3r" \
        -keyalg RSA -keysize 2048 -validity 10000
      chmod 600 "$KEYSTORE"
    fi
  fi

  "$LINUX_BASH" "$APKSIGNER" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEYSTORE_PASSWORD" \
    --key-pass "pass:$KEY_PASSWORD" \
    --out "$APK" "$ALIGNED"
  "$LINUX_BASH" "$APKSIGNER" verify --verbose "$APK"
  require_file "$APK"
  "$ZIPALIGN" -c -P 16 -v 4 "$APK"

  if [[ "${SOULKEYS_RELEASE_BUILD:-0}" == "1" ]]; then
    expected_cert="${SOULKEYS_EXPECTED_CERT_SHA256:-}"
    [[ -n "$expected_cert" ]] || die "SOULKEYS_EXPECTED_CERT_SHA256 is required for release builds."
    actual_cert="$("$LINUX_BASH" "$APKSIGNER" verify --print-certs "$APK" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ { print tolower($2); exit }')"
    expected_cert="$(printf '%s' "$expected_cert" | tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]')"
    actual_cert="$(printf '%s' "$actual_cert" | tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]')"
    [[ -n "$actual_cert" && "$actual_cert" == "$expected_cert" ]] ||
      die "Release APK certificate does not match the known-good SoulKeys signing certificate."
    info "Verified persistent SoulKeys release certificate."
  fi

  step "Verifying APK identity"
  "$AAPT2" dump badging "$APK" | grep -F "package: name='$APPLICATION_ID' versionCode='$VERSION_CODE' versionName='$VERSION_NAME'"
}

summary_and_serve() {
  step "SoulKeys $VERSION_NAME build complete"
  printf 'APK: %s\n' "$APK"
  printf 'Size: '; du -h "$APK" | awk '{print $1}'
  printf 'SHA-256: '; sha256_file "$APK"

  if [[ "$SERVE_AFTER_BUILD" != "1" ]]; then
    printf '\n'
    return 0
  fi

  printf '\nOpen http://<PC-IP>:%s/%s on your phone.\n' "$SERVER_PORT" "$APK_NAME"
  printf 'Press Ctrl+C to stop the server.\n'
  exec python3 -m http.server "$SERVER_PORT" --bind 0.0.0.0 --directory "$BUILD"
}

main() {
  if [[ "${1:-}" == "--no-serve" ]]; then
    SERVE_AFTER_BUILD=0
    shift
  fi
  (("$#" == 0)) || die "Usage: ./build.sh [--no-serve]"
  verify_build_ref
  check_host
  prepare_ndk
  prepare_source
  build_native
  compile_resources
  compile_java
  package_apk
  summary_and_serve
}

main "$@"
