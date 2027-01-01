# SoulKeys

SoulKeys is an Android keyboard for terminal and power users.

**The product is SoulKeys. Hacker's Keyboard is the engine foundation.**

We retain the upstream pieces that already solve difficult keyboard problems:

- SoulKeys' six-row compact layout as the default in portrait and landscape, with the former swipe-up extension row permanently visible.
- Its keyboard model, key geometry, touch tracking, hit testing, rendering pipeline, and key-repeat machinery.
- Its Android `InputMethodService` and `InputConnection` integration.
- The compact Fn layer and the key maps that make the layout useful for terminal work.
- Printable keys repeat while held instead of opening alternate-character popups.
- The ampersand has its own visible key in the permanent top row; Shift is not required.
- Ctrl+A uses the Readline beginning-of-line behavior by default.
- The Ctrl and Alt modifiers send real modifier key events for terminal shortcuts.

We do **not** retain the upstream product UI. The build removes the extra theme choices and theme layout variants, removes the in-keyboard settings key, and replaces the upstream tutorial/options launcher with a small SoulKeys setup screen. Our own theme, renderer refinements, and settings UI will be built as SoulKeys components.

## Versioning

The current development version is **0.0.2**. The canonical version is stored in the root `VERSION` file.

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

The upstream checkout is disposable and is never modified in place. `scripts/prepare-source.py` creates a branded build copy and applies the SoulKeys-specific source reduction.

## Build

The build is a standalone shell script. It does not use Gradle, Android Studio, or CMake.

```sh
./build.sh
```

The script fetches the pinned source, prepares the reduced SoulKeys application, compiles the existing native dictionary JNI library with the Android NDK, compiles resources with AAPT2, compiles Java and converts it with D8, packages and signs the APK, verifies the signature, prints the SHA-256 checksum, and starts a local HTTP server on port 8000.

Open `http://<PC-IP>:8000/soulkeys-0.0.2.apk` on the Android phone while it is connected to the same network. Stop the server with Ctrl+C.

Use `./build.sh --no-serve` to build without starting the HTTP server. The output is written to `build/soulkeys-<version>.apk`.

## Build host requirements

- FreeBSD amd64 with Linuxulator, or Linux x86_64.
- Bash, Git, Python 3, Java/JDK, zip, unzip, and a downloader.
- Android SDK Platform 36.
- Android Build Tools 36.0.0 (or an explicit `ANDROID_BUILD_TOOLS` path).
- Android NDK r27c (27.2.12479018).

The default paths match the Neovim Android build environment. `ANDROID_HOME`, `ANDROID_NDK_HOME`, `ANDROID_BUILD_TOOLS`, `LINUX_BASH`, `SERVER_PORT`, and signing password variables may be overridden. On FreeBSD, NDK Linux-host tools and Android Build Tools run through Linuxulator.

The default signing key is a local debug key stored outside the repository at `$ANDROID_HOME/keystores/soulkeys-debug.jks`. It is generated automatically on first build. Do not use this debug key for a public production release.

## 0.0.2 priorities

The 0.0.2 work now includes the persistent editor-mode selector and the first SoulKeys-owned Emacs command layer. The next major milestone is the Vim modal state machine, followed by keyboard sizing and configurable vibration feedback.

## Editing modes

SoulKeys exposes three editing modes in its launcher/settings screen:

- **Default** keeps the standard six-row keyboard behavior and forwards modifier shortcuts to the focused application.
- **Emacs** handles common Emacs/Readline commands in SoulKeys. In normal text fields, cursor movement and deletion use Android's InputConnection so Android cannot reinterpret Alt+B as word selection. In raw terminal fields, SoulKeys sends the canonical Ctrl control bytes and Alt/Meta escape sequences to the terminal's Readline implementation, which owns its command-line buffer and kill ring.
- **Vim** is reserved in the selector for the next implementation milestone. It is not enabled yet.

Emacs mode currently implements:

| Shortcut | Action |
|---|---|
| Ctrl+A / Ctrl+E | Beginning / end of current line |
| Ctrl+B / Ctrl+F | Backward / forward one character |
| Alt+B / Alt+F | Backward / forward one word |
| Alt+D / Alt+Backspace | Kill next / previous word |
| Ctrl+D / Ctrl+H | Delete character at / before cursor |
| Ctrl+K / Ctrl+U | Kill to end / beginning of current line |
| Ctrl+W | Kill previous word |
| Ctrl+Y | Yank the last text killed by Ctrl+K, Ctrl+U, Ctrl+W, Alt+D or Alt+Backspace |

Ctrl+P/N history navigation, Ctrl+L redraw, Ctrl+C interrupt and other terminal-specific commands are intentionally passed through to the focused app. The editor mode preference is shared between the launcher/settings screen and the IME and persists across restarts.

## Current scope: keyboard foundation

The first APK is an engine-preservation milestone, not the final visual redesign.

| Retain from Hacker's Keyboard | Remove from the product |
|---|---|
| Six-row compact layout and compact Fn layer | Theme chooser and alternate theme layouts |
| Keyboard model and geometry | Upstream tutorial and settings-heavy launcher |
| Base view drawing and touch processing | In-keyboard settings key |
| Key hit-testing, pointer tracking and repeat | User-facing layout/theme selectors |
| Android IME service and input connection | Upstream preference screens as the product settings UI |

The build currently selects one base renderer so input and layout behavior can be tested without carrying the old theme system. It is a temporary presentation layer. The final Termux Launcher-inspired keycap styling will replace it without throwing away the compact key layout or the existing upstream input pipeline.

## Architecture direction

```
app/
  Java Android layer: IME service, lifecycle, application shell and future UI
native/
  C keyboard engine: SoulKeys-owned key state, modifiers, gestures and repeat
third_party/
  Hacker's Keyboard: pinned keyboard model, input renderer and IME foundation
patches/
  reviewed upstream adaptations
scripts/
  fetch-upstream.sh
  prepare-source.py
  version.sh
build.sh
```

The long-term goal is to move keyboard state and key behavior into C. Java currently owns Android framework integration, application UI and the first editor-mode command dispatch at the InputConnection boundary. Existing upstream Java/C++ infrastructure remains the proven input/rendering base while the native engine is developed.

## Licensing

Original SoulKeys materials are governed by the SoulKeys Proprietary License: you may use official, unmodified builds, but may not modify or redistribute SoulKeys-owned source or binaries. The fetched Hacker's Keyboard source remains under Apache-2.0. Its license and copyright notices are retained in the APK under `assets/third-party/HACKERS-KEYBOARD-LICENSE.txt`. See [UPSTREAM.md](UPSTREAM.md).
