# SoulKeys

A compact Android keyboard for terminal and power users.

SoulKeys keeps Hacker's Keyboard's **five-row compact layout** as its default, while replacing the legacy keyboard presentation with a custom Termux Launcher-inspired visual design and interaction model.

## Project direction

- Preserve the familiar Hacker's Keyboard five-row compact key arrangement.
- Retain the proven Android IME integration where it is useful.
- Replace the legacy key rendering and popup interaction with a custom renderer.
- Put deterministic keyboard behavior in a small C core.
- Keep Android lifecycle, InputMethodService, InputConnection, and Canvas rendering in Java.
- Use JNI only at the C/Java boundary.
- Build with a standalone `build.sh`; no Gradle, Android Studio, or CMake project is required.
- Keep upstream source pinned and update it explicitly.

## Source management

The upstream Hacker's Keyboard source is fetched into `third_party/hackerskeyboard` at the exact revision recorded in [UPSTREAM.md](UPSTREAM.md).

```sh
./setup.sh
```

The upstream checkout is disposable and must not be edited directly. SoulKeys changes belong in this repository and its patch series.

## Build

The standalone Android packaging pipeline is being brought up in stages. The initial source bootstrap is available now; `build.sh` will be added once the app source integration and native build inputs are in place. Do not use Gradle as a fallback.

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
tests/
  native/               Host-runnable C tests
```

## License

SoulKeys project files are MIT-licensed. The fetched Hacker's Keyboard source remains under its upstream Apache-2.0 license. Its license and copyright notices must be preserved in distributions containing that source. See [UPSTREAM.md](UPSTREAM.md).
