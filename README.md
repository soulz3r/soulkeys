# SoulKeys

SoulKeys is an Android keyboard for terminal and power users.

The default is Hacker's Keyboard's **five-row compact layout**, with the Material Dark keyboard theme selected by default. The application keeps the upstream IME and key-processing implementation for the initial bring-up while the custom renderer and C keyboard core are developed.

## Versioning

The current development version is **0.0.1**. The canonical version is stored in the root `VERSION` file.

SoulKeys follows the Neovim Android release convention:

- Application version: `0.0.1`, `0.0.2`, `0.1.0`, etc.
- Stable Git tag: `v0.0.1`, `v0.0.2`, etc.
- Release candidates: `v0.0.1-rc.1`, `v0.0.1-rc.2`, etc.
- Android `versionCode`: derived monotonically from MAJOR.MINOR.PATCH.
- APK filename: `soulkeys-<version>.apk`.

Use `scripts/version.sh` to query validated version metadata. Do not create a release tag until the APK is validated on a physical device.

## Source management

The upstream Hacker's Keyboard source is pinned to the commit recorded in [UPSTREAM.md](UPSTREAM.md) and fetched into `third_party/hackerskeyboard`.

```sh
./setup.sh
```

The upstream checkout is disposable and is never modified in place. `scripts/prepare-source.py` creates a branded build copy and applies the initial SoulKeys compatibility changes.

## Build

The build is a standalone shell script. It does not use Gradle, Android Studio, or CMake.

```sh
./build.sh
```

The script fetches the pinned source, prepares the Android application, compiles the existing native dictionary JNI library with the Android NDK, compiles resources with AAPT2, compiles Java and converts it with D8, packages and signs the APK, verifies the signature, prints the SHA-256 checksum, and starts a local HTTP server on port 8000.

Open `http://<PC-IP>:8000/soulkeys-0.0.1.apk` on the Android phone while it is connected to the same network. Stop the server with Ctrl+C.

Use `./build.sh --no-serve` to build without starting the HTTP server. The output is written to `build/soulkeys-<version>.apk`.

## Build host requirements

- FreeBSD amd64 with Linuxulator, or Linux x86_64.
- Bash, Git, Python 3, Java/JDK, zip, unzip, and a downloader.
- Android SDK Platform 36.
- Android Build Tools 36.0.0 (or an explicit `ANDROID_BUILD_TOOLS` path).
- Android NDK r27c (27.2.12479018).

The default paths match the Neovim Android build environment. `ANDROID_HOME`, `ANDROID_NDK_HOME`, `ANDROID_BUILD_TOOLS`, `LINUX_BASH`, `SERVER_PORT`, and signing password variables may be overridden. On FreeBSD, NDK Linux-host tools and Android Build Tools run through Linuxulator.

The default signing key is a local debug key stored outside the repository at `$ANDROID_HOME/keystores/soulkeys-debug.jks`. It is generated automatically on first build. Do not use this debug key for a public production release.

## Initial APK scope

The first APK is a working-source bring-up, not the finished Termux Launcher-inspired redesign. It uses:

- Hacker's Keyboard's five-row compact layout by default in portrait and landscape.
- The Material Dark upstream keyboard view by default.
- The original Android IME service and InputConnection implementation.
- The existing native dictionary JNI library.
- The upstream application settings and language resources.
- No legacy alternate-character mini-keyboard popups.

The custom Canvas key renderer, C keyboard state/gesture core, final SoulKeys branding, and full device validation are subsequent milestones. Android compatibility and runtime behavior must be confirmed on a physical device before tagging a release.

## Architecture direction

```
app/
  Java Android layer: IME service, lifecycle, settings, Canvas UI
native/
  C keyboard engine: key state, modifiers, gestures, repeat, layouts
third_party/
  Hacker's Keyboard: pinned source, fetched at setup/build time
patches/
  reviewed upstream adaptations
scripts/
  fetch-upstream.sh
  prepare-source.py
  version.sh
build.sh
```

New keyboard behavior belongs in C. Java owns Android framework integration and rendering. Small upstream C++ components may remain where they provide existing functionality such as the dictionary engine.

## Licensing

SoulKeys project files are MIT-licensed. The fetched Hacker's Keyboard source remains under Apache-2.0. Its license and copyright notices are retained in the APK under `assets/third-party/HACKERS-KEYBOARD-LICENSE.txt`. See [UPSTREAM.md](UPSTREAM.md).
