# SoulKeys architecture boundary

## Keep

The pinned Hacker's Keyboard source is a base implementation, not the product UI. Retain the parts that already implement the hard keyboard fundamentals:

- `kbd_compact.xml` and `kbd_compact_fn.xml`: six-row SoulKeys compact default and Fn layer.
- `Keyboard` and `LatinKeyboard`: keyboard data model, row/key geometry and layout behavior.
- `LatinKeyboardBaseView` and `LatinKeyboardView`: Canvas drawing, input hit-testing, touch/pointer tracking, swipe processing and repeat behavior.
- `KeyDetector`, `PointerTracker` and supporting classes: the input/rendering pipeline.
- `LatinIME`: Android `InputMethodService` and `InputConnection` implementation.

## Replace or remove from the product

- Upstream theme chooser and all alternate theme layout variants.
- Upstream tutorial and settings-heavy launcher.
- In-keyboard settings key.
- Upstream settings and preference screens as the user-facing settings experience.
- Voice and predictive suggestion UI defaults.
- Legacy alternate-character mini-keyboard popup behavior.

## SoulKeys-owned layers

- Application screen and settings: Java, using Android framework APIs.
- SoulKeys-owned editor-mode preferences and Emacs command dispatch: Java at the IME/InputConnection boundary for the current milestone.
- Future keyboard state, key mapping, modifier state, repeat policy and gesture engine: C, behind the Java IME/JNI boundary.
- Keyboard presentation: begin with one retained base renderer, then replace its styling/renderer with the SoulKeys Termux Launcher-inspired design.
- Android integration: Java IME service and JNI boundary.

## Build model

The upstream revision is pinned in `UPSTREAM.md`. `setup.sh` fetches it. `scripts/prepare-source.py` creates a throwaway working copy and applies deterministic transformations. `build.sh` compiles and packages the result without Gradle or CMake. Never edit the downloaded upstream checkout directly.
