# SoulKeys

<p align="center"><img src="assets/soulkeys-logo.svg" alt="SoulKeys keyboard logo" width="480"></p>

SoulKeys is an Android keyboard for terminal and power users.

**The product is SoulKeys. Hacker's Keyboard is the engine foundation.**

We retain the upstream pieces that already solve difficult keyboard problems:

- SoulKeys' six-row compact layout as the default in portrait and landscape, with the former swipe-up extension row permanently visible.
- Its keyboard model, key geometry, touch tracking, hit testing, rendering pipeline, and key-repeat machinery.
- Its Android `InputMethodService` and `InputConnection` integration.
- A selectable compact Space-key or dedicated seventh-row editor status line.
- The Emacs status identity is rendered as Unicode λ; the Standard identity uses the SoulKeys `>_` mark.
- The status line tracks safe cursor position, mark/search/argument state and shows dynamically resolved next-key hints for multi-key prefixes.
- The Emacs/Readline engine provides common Emacs movement, region, kill/yank, search, transpose, case, numeric-argument and line-editing commands where the Android host supports them.
- Printable keys repeat while held instead of opening alternate-character popups.
- Ampersand remains on Shift+7; there is no dedicated ampersand key.
- Ctrl+A uses the Readline beginning-of-line behavior by default.
- The Ctrl and Alt modifiers send real modifier key events for terminal shortcuts.

We do **not** retain the upstream product UI. The build removes the theme chooser and unused theme variants, removes the in-keyboard settings key, and replaces the upstream tutorial/options launcher with a small SoulKeys setup screen. SoulKeys owns the compact sizing, pressed-key preview and preview animations layered over the retained Gingerbread renderer.

## Versioning

The current development version is **0.0.7**. The canonical version is stored in the root VERSION file. The 0.0.7 branch adds a broader Emacs/Readline editing map, guarded incremental search and region operations, Unicode-safe editing, terminal-owned Ctrl/Meta forwarding, customizable multi-key keymaps, a live keyboard status line with dynamic prefix hints, and explicit host opt-in for undo/redo. It implements the Emacs editing commands that an Android IME can safely own, not desktop Emacs facilities such as Lisp evaluation, files, windows or application-owned buffers. It is not released yet. Do not create a v0.0.7 tag until the Android CI checks and physical-device regression tests pass.

SoulKeys follows the Neovim Android release convention:

- Application version: `0.0.1`, `0.0.2`, `0.1.0`, etc.
- Stable Git tag: `v0.0.1`, `v0.0.2`, etc.
- Release candidates: `v0.0.1-rc.1`, `v0.0.1-rc.2`, etc.
- Android `versionCode`: derived monotonically from MAJOR.MINOR.PATCH.
- APK filename: `soulkeys-<version>.apk`.

Use `scripts/version.sh` to query validated version metadata. Do not create a release tag until the APK is validated on a physical device.

See [ROADMAP.md](ROADMAP.md) for milestone status and [ARCHITECTURE.md](ARCHITECTURE.md) for the editor-engine and Android integration boundaries.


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

Open `http://<PC-IP>:8000/$(scripts/version.sh --apk)` on the Android phone while it is connected to the same network. Stop the server with Ctrl+C.

Use `./build.sh --no-serve` to build without starting the HTTP server. The output is written to `build/soulkeys-<version>.apk`.

## Build host requirements

- FreeBSD amd64 with Linuxulator, or Linux x86_64.
- Bash, Git, Python 3, Java/JDK, zip, unzip, and a downloader.
- Android SDK Platform 36.
- Android Build Tools 36.0.0 (or an explicit `ANDROID_BUILD_TOOLS` path).
- Android NDK r27c (27.2.12479018).

The default paths match the Neovim Android build environment. `ANDROID_HOME`, `ANDROID_NDK_HOME`, `ANDROID_BUILD_TOOLS`, `LINUX_BASH`, `SERVER_PORT`, `SOULKEYS_KEYSTORE`, `SOULKEYS_KEY_ALIAS`, and signing password variables may be overridden. On FreeBSD, NDK Linux-host tools and Android Build Tools run through Linuxulator.

The default signing key for local builds is a debug key stored outside the repository at $ANDROID_HOME/keystores/soulkeys-debug.jks; it is generated automatically on first build. The build also accepts SOULKEYS_KEYSTORE and SOULKEYS_KEY_ALIAS overrides. The tag-triggered release workflow imports the persistent release keystore from GitHub Actions secrets and uses that signing identity for the published APK. Never publish an APK signed with the automatically generated debug key.

## 0.0.4 customization and motion

The 0.0.4 branch adds a SoulKeys-owned appearance and motion screen. It keeps the MinMax Phosphor, Terminal Amber and Monochrome palettes, adjustable keycap geometry, and independent haptic/sound controls.

Motion can be tuned independently:
- Shift labels: Hint Morph, Vertical Flip, Cascade or Off. The faded alternate character moves into the main label position and returns to its corner when Shift is released.
- Fn layer changes: Cascade, Crossfade, Slide, Vertical Flip or Off. Matching key labels animate between the normal and Fn layouts.
- Key presses: Spring, Soft, Impact or Off. The keycap scales, its surface responds, and a restrained accent pulse reinforces the press/release.
- Character preview: Bounce, Soft or Off, with an animated handoff when the preview changes while a key is held.

Animations are interrupted and cleaned up when the layout or IME view changes. Touch hitboxes remain independent of the drawn keycap motion. Shader-based glow and blur remain out until frame time, battery use and thermal behavior can be measured on supported Android devices.

These features shipped in 0.0.4. The 0.0.5 architecture work must preserve this behavior, with continued CI and physical-device regression testing.

## Mechanical-switch recordings (0.0.4)

SoulKeys 0.0.4 introduced the original Monkeytype mechanical-switch WAV recordings. Its ten selectable packs were Akko Lavenders, Cherry MX Black ABS/PBT, Cherry MX Blue ABS/PBT, Cherry MX Brown PBT, Kailh Box White, Razer Green, Tealios V2 and Trust GXT 865. Those original packs contain ten recorded variants each.

The recordings are preserved byte-for-byte in the source bundles and reconstructed during build preparation. SoulKeys preloads clips through Android SoundPool on a background thread. Keypress playback performs no file I/O or audio decoding. A sample is selected from the active pack for each initial key-down, with immediate repeats avoided. Holding a key continues repeating the character without replaying the sound.

## Expanded sounds and Fn motion (0.0.5)

The 0.0.5 sound selector expands the library to **20 recorded packs and 148 original WAV recordings**:

- Ten classic Monkeytype packs: Click, Beep, Pop, NK Creams, Typewriter, osu!, Hitmarker, Fist Fight, Rubber Keys and Fart.
- Ten mechanical-switch packs: Akko Lavenders, Cherry MX Black ABS/PBT, Cherry MX Blue ABS/PBT, Cherry MX Brown PBT, Kailh Box White, Razer Green, Tealios V2 and Trust GXT 865.
- A Gboard-style Android system-click option, selected as the default sound pack.
- Six synthesized options: Sine, Sawtooth, Square, Triangle, Pentatonic and Wholetone.

The master **Key sounds** toggle remains off on a fresh installation. Select a pack and enable the toggle to hear it while typing. Sound-pack previews are available in settings. Original Monkeytype recordings retain their separate GPL-3.0 attribution and license; system clicks and generated tones are not Monkeytype recordings.

Fn switching now defaults to a keycap morph: matching keycaps fold and settle while their labels transition between layers. Cascade, Crossfade, Slide, Vertical Flip and Off remain selectable. The phone-focused Fn layer keeps Esc, F1-F12, Tab, Ctrl, Alt, Shift, arrows, Home/End, Page Up/Down, forward Delete and programming symbols. It removes desktop-only Break, SysRq, Scroll Lock, Num Lock, Insert, Meta and duplicate cursor-select keys, plus the browser/domain and legacy settings shortcuts. The four arrow keys are reduced to 10% width each. Shift-label morphing, keypress feedback and the Bounce/Soft/Off character preview remain independently configurable.

## 0.0.3 visual priorities

The 0.0.3 milestone focuses on a compact, cohesive keyboard surface:

- Size the normal and Fn layers to the exact same screen-height percentage. The default is 30% of the display, adjustable from 20% to 45% in the fullscreen SoulKeys app; final-row normalization removes one- or two-pixel rounding differences between layouts.
- Keep the Gingerbread input/rendering path and draw each key as an independent, inset 10dp rounded cap with no outline stroke. A 0.75dp inset creates visible separation without shrinking the touch targets.
- Use the exact MinMax Phosphor surfaces: keyboard background (#151822), normal key surface (#1B1F2A), function surface (#22283A), pressed state (#3A4057), foreground (#C6CAD8), muted hints (#777D99) and signature green (#B8E49B).
- Show one accent-colored character above the pressed key, with no card or keycap background. It appears immediately, stays visible for at least 180ms, then fades and lifts away. Modifier and action keys do not open previews.
- Keep alternate-character mini-keyboards disabled; printable keys still repeat while held.

The keyboard layout keeps six rows with no standalone ampersand key. The app opens fullscreen, and its 20–45% slider updates both portrait and landscape height preferences without changing the key hit-test geometry.

## Termux Launcher comparison

The visual feedback is inspired by Termux Launcher's embedded keyboard: rounded, separated keycaps and one pressed-character glyph above the key. The interaction model is intentionally not identical. Termux Launcher owns an in-app keyboard view and its own window-wide, per-pointer popup overlay; SoulKeys is a system Android IME and uses the Hacker's Keyboard touch engine plus an IME-owned PopupWindow. SoulKeys does not implement Termux's eight corner-swipe alternate values. Holding a printable key repeats that same key, and alternate-character mini-keyboards stay disabled by design.

## Editing modes

SoulKeys exposes three editing modes in its launcher/settings screen:

- **Default** keeps the standard six-row keyboard behavior and forwards modifier shortcuts to the focused application.
- **Emacs** handles common Emacs/Readline commands in SoulKeys. In normal text fields, cursor movement and deletion use Android's InputConnection so Android cannot reinterpret Alt+B as word selection. In raw terminal fields, SoulKeys sends the canonical Ctrl control bytes and Alt/Meta escape sequences to the terminal's Readline implementation, which owns its command-line buffer and kill ring.
- **Vim** is reserved in the selector for the next implementation milestone. It is not enabled yet.

The main keyboard offers two presentations of one adaptive, theme-aware editor status line: a compact overlay on the Space key (the default) or a dedicated seventh row. Emacs uses the Unicode `λ` identity; Standard uses the SoulKeys `>_` mark. The line tracks safe cursor position, search/mark state, numeric arguments, quoted insertion and pending prefixes. After a prefix, faded right-aligned next-key hints are generated from the active keymap, including custom bindings. `C-h b` opens the active binding reference. The main bottom row is Ctrl, Space, Alt. The permanent Fn key and dedicated main-layer arrows are no longer exposed. The legacy Fn resource remains internal for compatibility. Vim remains unavailable until its editing engine is implemented.

The mobile Emacs editing map implements these commands in normal, non-sensitive Android text fields:

| Shortcut | Action |
|---|---|
| C-a / C-e | Beginning / end of line |
| C-b / C-f | Backward / forward character |
| C-p / C-n | Previous / next line |
| C-v / M-v | Scroll down / up |
| M-b / M-f | Backward / forward word |
| M-a / M-e | Beginning / end of sentence |
| M-{ / M-} | Backward / forward paragraph |
| C-d / C-Backspace | Delete forward / backward |
| C-k | Kill to end of line; a numeric argument repeats by lines |
| C-w / M-w | Kill / copy the active region |
| M-d / M-Backspace | Kill forward / backward word |
| C-y / M-y | Yank / rotate the kill ring |
| C-t / M-t | Transpose characters / words |
| M-u / M-l / M-c | Uppercase / lowercase / capitalize next word |
| C-Space / C-@ | Set mark |
| C-x C-x / C-x h | Exchange point and mark / select the whole field |
| C-r / C-s | Incremental reverse / forward search |
| M-g g | Prompt for and jump to a line |
| C-o / C-j | Open line / newline and indent |
| C-m / C-Enter | Insert newline |
| C-i / C-Tab | Insert tab |
| C-q | Quote the next character |
| M-\\ / M-^ | Delete horizontal whitespace / join with previous line |
| C-x C-u / C-x C-l | Uppercase / lowercase region |
| C-x C-o / C-x C-t | Delete blank lines / transpose lines |
| M-< / M-> | Beginning / end of field |
| C-/ / C-_ / C-x u | Undo, only when the host explicitly advertises support |
| C-h b | Show the active built-in and custom keybindings |

C-u, M-- and M-0 through M-9 provide universal and numeric arguments for repeatable commands. C-g cancels a pending prefix, numeric argument, quoted insert or search. C-x and C-h prefixes show their next available chords on the status line; the hints reflect the active customized keymap. C-c is reserved for application-specific/custom multi-key bindings and shows hints only after such a binding is added.

C-w follows Emacs region semantics: first select text in the app or press C-Space to set the mark, move the cursor, then press C-w. It does not mean “delete the previous word”; use M-Backspace or M-d for word deletion. M-w copies the active region. In apps that do not expose selected text through Android's InputConnection, deleting a visible selection still uses its reported selection range, while copying requires readable selected text.

This is the complete set of editing commands SoulKeys owns at the Android IME boundary, not a port of desktop Emacs. File operations, Lisp evaluation, window management, and application-owned buffer switching remain the responsibility of the focused app. In terminal fields, SoulKeys forwards Ctrl/Meta sequences to the terminal, so Readline or the shell handles its own editing and history. The editor mode preference is shared between the launcher/settings screen and the IME and persists across restarts.

## Current scope: keyboard foundation

The first APK established the engine-preservation baseline. Version 0.0.3 begins the visual redesign while retaining that input foundation.

| Retain from Hacker's Keyboard | Remove from the product |
|---|---|
| Six-row compact layout and Gingerbread keycaps | Theme chooser and unused theme variants |
| Keyboard model and geometry | Upstream tutorial and settings-heavy launcher |
| Base view drawing, animated key preview and touch processing | In-keyboard settings key |
| Key hit-testing, pointer tracking and hold-to-repeat | User-facing layout/theme selectors |
| Android IME service and input connection | Upstream preference screens as the product settings UI |

The build now uses the Gingerbread keycap renderer with SoulKeys-owned compact dimensions and an animated key-preview bubble. The preview uses a short fade, scale and lift animation; the separate alternate-character mini-keyboard remains disabled so it cannot interfere with hold-to-repeat. This is an independent visual adaptation inspired by Termux Launcher's embedded keyboard, not a source-code port of its GPL-3.0 Unexpected Keyboard implementation.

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

SoulKeys application source files remain MIT-licensed. The fetched Hacker's Keyboard source remains under Apache-2.0, with its license and copyright notices retained in the APK under `assets/third-party/HACKERS-KEYBOARD-LICENSE.txt`.

The bundled Monkeytype mechanical-switch WAV recordings are a separate third-party asset collection distributed under the Monkeytype repository's GPL-3.0 license. Their original audio bytes are preserved unchanged, and their attribution and complete license text are retained in the APK under `assets/third-party/MONKEYTYPE-SOUNDS-NOTICE.txt` and `assets/third-party/MONKEYTYPE-GPL-3.0.txt`. The app's own MIT license does not replace the separate terms for those audio assets.


## 0.0.5 architecture foundation and release scope

Version 0.0.5 establishes explicit, independent identifiers for keyboard layouts and editing engines. It introduces a tested foundation around the existing Terminal keyboard; it does **not** ship the future Standard QWERTY layout, a functional Vim editor, saved-profile management or dictionary suggestions.

- Centralize layout/editor identifiers and safely migrate the existing soulkeys_editor_mode preference without losing Default or Emacs/Readline selections.
- Introduce an immutable, validated profile snapshot that captures layout, editing engine, appearance, animation, sound and haptic preferences, including independent portrait/landscape heights. Profile creation, persistence and switching are future work.
- Extract pure Readline line/word boundary calculations from the Android IME adapter so they can be tested without an Android runtime.
- Prevent custom Readline editing shortcuts from handling password and no-personalized-learning fields.
- Delete complete Unicode code points for Ctrl+H and Ctrl+D instead of risking a split surrogate pair.
- Clear the in-memory kill buffer whenever a new input view starts.
- Expand the Monkeytype sound selector to 20 recording packs (148 WAVs), add the Gboard-style default and six synthesized options.
- Remove the permanent Fn key and dedicated main-layer arrows; the bottom row is Ctrl, Space, Alt.
- Preserve the pinned Hacker's Keyboard touch, key-repeat and rendering pipeline while its ownership boundary remains explicit.

The CI build, automated foundation tests and generated-resource checks pass. Physical-device validation is still a release gate; see RELEASING.md.



