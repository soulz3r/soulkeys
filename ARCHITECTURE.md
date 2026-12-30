# SoulKeys architecture

## Product boundary

The active application exposes two editing modes: Standard and Readline. Keyboard layouts remain independent from editing behaviour. Readline is the default editing mode for new installs and for legacy profile values that are no longer supported.

Emacs and Vim implementations are preserved in the source tree for future work. They are not selectable in Settings, searchable as guides, restorable from profiles, or part of the current application workflow. Legacy saved values are normalized to Readline before the editor mode is used.

## Retained Android foundation

The upstream revision is pinned in `UPSTREAM.md`. The project retains selected Hacker's Keyboard components for Android keyboard geometry, drawing, hit testing, pointer tracking and IME lifecycle.

The upstream checkout is fetched into a disposable directory. `scripts/prepare-source.py` creates the prepared build tree and applies SoulKeys-owned overlays and transformations. Never edit the fetched checkout directly.

## Input pipeline

Android exposes separate entry points for touch input and physical keyboard events. Both are normalized by `SoulKeysInputController` before the active editing path receives them.

- `SoulKeysSoftInputAdapter` translates touch-renderer press, repeat, release and cancellation callbacks.
- The hardware adapter translates Android key codes and modifier masks into normalized key events.
- `SoulKeysInputState` owns Ctrl/Alt tap-to-latch, lock, unlock and cancellation state.
- Input-session boundaries clear transient modifier and command state.

The renderer remains responsible for drawing, hit testing and pointer tracking. It is an adapter, not a second owner of editing state.

## Active editing behaviour

### Standard

Standard is the everyday typing path. It uses the selected keyboard layout and Android's regular text input behaviour.

### Readline

Readline uses `SoulKeysReadlineKeymap` as its active preset and the shared normalized key-sequence dispatcher for modifier chords and prefix state.

Its command algorithms are isolated in `SoulKeysReadline`, allowing host-JVM tests to verify Unicode-safe movement, deletion, search and line operations independently from Android views. `SoulKeysReadlineGuide` generates the visible Settings reference from the same binding map.

The app's preference and profile boundaries use `SoulKeysModes.EditorEngine.normalizeForApplication`. Unsupported legacy engine values are converted to Readline, so a stale preference or imported profile cannot activate a deferred editor path.

## Android editor boundary and privacy

`LatinIME` owns the Android input-method lifecycle and the `InputConnection` boundary. Editor operations must respect host capabilities rather than assuming every field behaves like a complete text document.

- Password fields and fields marked `IME_FLAG_NO_PERSONALIZED_LEARNING` are restricted. Their surrounding or extracted text is not read for editing commands.
- Terminal-owned `TYPE_NULL` fields remain terminal-controlled.
- Full-buffer operations require a complete, bounded extracted-text snapshot.
- Unsupported host capabilities produce explicit unsupported results instead of pretending an operation succeeded.

## Verification

The repository uses three complementary checks:

- Host-JVM tests verify normalized input state, Readline commands, Unicode boundaries, profile migration and editor operation results.
- Prepared-source checks verify that the generated application contains the expected routes, resources and Settings surface.
- Android build and physical-device acceptance verify the actual IME in representative editors.

A passing source test or Android build is not a substitute for testing touch input, hardware input, editor compatibility and lifecycle behavior on a physical device.
