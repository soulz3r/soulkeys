# SoulKeys architecture boundary

## Keep

The pinned Hacker's Keyboard source is a base implementation, not the product UI. Retain the parts that already implement the hard keyboard fundamentals:

- `kbd_compact.xml` and `kbd_compact_fn.xml`: six-row SoulKeys compact default and Fn layer.
- `Keyboard` and `LatinKeyboard`: keyboard data model, row/key geometry and layout behavior.
- `LatinKeyboardBaseView` and `LatinKeyboardView`: Canvas drawing, input hit-testing, touch/pointer tracking, swipe processing and repeat behavior.
- `KeyDetector`, `PointerTracker` and supporting classes: the input/rendering pipeline.
- `LatinIME`: Android `InputMethodService` and `InputConnection` implementation.

## Replace or remove from the product

- Upstream theme chooser and unused alternate theme variants.
- Upstream tutorial and settings-heavy launcher.
- In-keyboard settings key.
- Upstream settings and preference screens as the user-facing settings experience.
- Voice and predictive suggestion UI defaults.
- Legacy alternate-character mini-keyboard popup behavior (the independent pressed-key preview remains enabled).

## SoulKeys-owned layers

- Application screen and settings: fullscreen Java activity using Android framework APIs; the height slider writes the IME's portrait/landscape height preferences, and a prefilled text field lets users test the Emacs/Readline key bindings in place.
- SoulKeys-owned editor-mode preferences and Emacs command dispatch: Java at the IME/InputConnection boundary for the current milestone.
- Future keyboard state, key mapping, modifier state, repeat policy and gesture engine: C, behind the Java IME/JNI boundary.
- Keyboard presentation: retain the upstream Gingerbread keycap renderer, with borderless SoulKeys-owned MinMax Phosphor surfaces and a screen-relative height percentage. A zero fixed key-height resource lets the upstream model divide the selected display percentage across the active layer; the final row is normalized so normal and Fn layouts have exactly the same total height. The Termux Launcher influence is visual only; its GPL-3.0 Unexpected Keyboard port is not copied.
- Android integration: Java IME service and JNI boundary.

## Build model

The upstream revision is pinned in `UPSTREAM.md`. `setup.sh` fetches it. `scripts/prepare-source.py` creates a throwaway working copy and applies deterministic transformations. `build.sh` compiles and packages the result without Gradle or CMake. Never edit the downloaded upstream checkout directly.


## 0.0.5 ownership boundaries

SoulKeys now owns the configuration vocabulary and editing-mode adapter around the retained upstream keyboard engine:

- `SoulKeysModes`: stable keyboard-layout and editing-engine identifiers. Layout and editor are separate dimensions.
- `SoulKeysPreferences`: typed preference access and migration from the legacy Default/Emacs strings.
- `SoulKeysProfile`: immutable, validated profile snapshot covering independent portrait/landscape height, layout, editing engine, appearance, animation, sound and haptics; persistence UI and profile switching remain future work.
- `SoulKeysReadline`: pure line, word and Unicode-code-point boundary calculations used by the Readline adapter.
- `LatinIME`: Android IME lifecycle, key-event dispatch and `InputConnection` adapter. Stable mode identifiers, preference migration and Readline text-boundary calculations are delegated to SoulKeys-owned helpers.

The current runtime still uses the six-row Terminal layout. The Standard layout and Vim engine identifiers are architectural foundations, not claims that those user experiences are already implemented. The existing Hacker's Keyboard key model, touch tracking, rendering and repeat machinery remain retained until a later milestone can replace a responsibility with tested parity.

## 0.0.5 verification

The foundation model is tested on the host JVM for mode identifiers, unknown-value fallbacks, line and word boundaries, supplementary Unicode deletion lengths, profile validation, bounds and map round-tripping. The normal Android build additionally compiles every SoulKeys overlay and the generated upstream integration.
