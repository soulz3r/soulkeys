# SoulKeys Emacs Guide

SoulKeys Emacs is an editor-focused command profile with its own keymap and a shared command dispatcher. It implements the documented SoulKeys command set; it is not a promise of complete desktop GNU Emacs compatibility.

## In-app walkthroughs

Open Settings → Emacs guide. Start with **Try your first Emacs command** and move through the region and kill-ring example:

1. Place the cursor just before **quick**.
2. Tap Ctrl, then Space to save the mark. The cursor stays in place.
3. Tap Alt, then F twice. The two **M-f** commands move across **quick brown** and extend the region.
4. Tap Ctrl, then W to kill the active region.
5. Tap Ctrl, then Y to yank the saved text back.

Every live binding card includes the on-screen key sequence and an animated editor preview. Visible previews play once, return to the beginning when finished, and can be replayed with **Play demo**. The vertical caret marker (▏) shows point; highlighted text shows the active region.

The practice editor is a separate local text field. Focus it and try the real Emacs shortcuts with SoulKeys enabled to test the active input engine.

## Shortcut notation and modifiers

- **C-** means Ctrl.
- **M-** means Meta, provided by Alt on the SoulKeys keyboard.
- On-screen Ctrl and Alt behave like Shift: one tap enables the modifier for the next key, a slow second tap cancels it, a quick double-tap locks it, and a tap while locked unlocks it. For a multi-key sequence, release after the first chord and press the next chord separately.
- A held modifier chord on a physical keyboard uses the same command dispatcher.

## Emacs-specific behavior

**C-w kills the active region.** Set the mark with C-Space, move the cursor to select text, then press C-w. It does not mean delete the previous word. Use M-Backspace to kill the previous word or M-d to kill the next word.

**C-y yanks** the newest entry in the kill ring. Press M-y immediately after a yank to rotate to another saved entry.

**C-x starts a prefix sequence.** Press Ctrl+X, release it, then press the next key. The second key chooses the command. C-g cancels a pending prefix, numeric argument, quoted insertion, line prompt, or active search.

C-s starts forward incremental search; C-r starts reverse search. Enter accepts a search and C-g cancels it. Numeric arguments can repeat supported commands, for example C-u followed by C-f.

## Editor compatibility

Commands use Android's active InputConnection. Search, buffer-wide movement, region operations, undo and redo depend on what the host editor exposes. Password and no-personalized-learning fields are protected from surrounding-text reads. Terminal-owned fields receive terminal control sequences instead of having their command buffer inspected.
