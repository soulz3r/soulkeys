# SoulKeys

SoulKeys is a compact Android keyboard for terminal and power users.

The default is Hacker's Keyboard's **five-row compact layout**, presented with a custom Termux Launcher-inspired visual design and interaction model.

## Project direction

- Preserve the familiar Hacker's Keyboard five-row compact key arrangement as the default.
- Retain proven Android IME integration where useful.
- Replace the legacy key rendering and popup interaction with a custom renderer.
- Put deterministic keyboard behavior in a small C core.
- Keep Android lifecycle, InputMethodService, InputConnection, and Canvas rendering in Java.
- Use JNI only at the C/Java boundary.
- Build with a standalone `build.sh`; no Gradle, Android Studio, or CMake project is required.
- Keep upstream source pinned and update it explicitly.

## Versioning

The current development version is **0.0.1**. The canonical version is stored in the root `VERSION` file.

SoulKeys follows the Neovim Android version convention:

- Application version: `0.0.1`, `0.0.2`, `0.1.0`, etc.
- Stable Git tag: `v0.0.1`, `v0.0.2`, etc.
- Release candidates: `v0.0.1-rc.1`, `v0.0.1-rc.2`, etc.
- Android `versionCode`: derived monotonically from MAJOR.MINOR.PATCH (for example, `0.0.1` becomes `1`, `0.0.2` becomes `2`, and `0.1.0` becomes `1000`).
- APK filename: `soulkeys-<version>.apk`, for example `soulkeys-0.0.1.apk`.

Use `scripts/version.sh` to query validated version metadata. The future standalone `build.sh` must consume this script rather than hardcoding a second copy of the version. A version tag and GitHub release are created only when that version has a buildable, validated APK; the current `0.0.1` is a development baseline, not a published release.

## Source management

The upstream Hacker's Keyboard source is fetched into `third_party/hackerskeyboard` at the exact revision recorded in [UPSTREAM.md](UPSTREAM.md).

```sh
./setup.sh
```

The upstream checkout is disposable and must not be edited directly. SoulKeys changes belong in this repository and its patch series.

## Build

The standalone Android packaging pipeline is being brought up in stages. The source bootstrap is available now; `build.sh` will be added once the app source integration and native build inputs are in place. Do not use Gradle as a fallback.

## Planned architecture

```
app/
  src/                  Java Android application and IME layer
native/
  keyboard/             C keyboard state, layout and event engine
patches/
  hackerskeyboard/      Small, reviewable patches to pinned upstream
third_party/
  hackerskeyboard/      Pinned upstream checkout (not committed)
scripts/
  fetch-upstream.sh     Reproducible source bootstrap
  version.sh            Validated application/release version metadata
tests/
  native/               Host-runnable C tests
```

## License

SoulKeys project files are MIT-licensed. The fetched Hacker's Keyboard source remains under its upstream Apache-2.0 license. Its license and copyright notices must be preserved in distributions containing that source. See [UPSTREAM.md](UPSTREAM.md).
