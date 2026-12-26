# SoulKeys Readline Guide

SoulKeys Readline is a dedicated editing profile for line-oriented text entry. It shares familiar movement and editing commands with Emacs, but owns a separate keymap and distinct command semantics.

This is the SoulKeys Readline-style Android editing profile, not a claim to implement every GNU Readline terminal or shell feature. History navigation, completion, macro recording, and terminal screen controls are not exposed as text-field commands. C-p and C-n move between lines in the current Android editor rather than navigating shell history.

## In-app walkthroughs

The Settings → Readline guide starts with a step-by-step Ctrl+W and Ctrl+Y demonstration. Each live binding card explains how to press its shortcut on the on-screen keyboard and includes an animated editor preview. Visible previews play once, return to the beginning when finished, and can be replayed with **Play demo**. The vertical caret marker (▏) shows the insertion point; highlighted text shows a marked region. These examples are instructional previews, not edits to the user's document.

The practice editor is a separate local text field. Focus it and try the real Readline shortcuts with SoulKeys enabled to test the active input engine. Android editors can expose different amounts of text or optional capabilities.

**C-x is a prefix, not a finished command.** Press Ctrl+X, release it, then press the next key. In Readline, C-x C-x exchanges point and mark. Ctrl+G cancels a pending sequence.

## Shortcut notation

- On-screen Ctrl and Alt work like Shift: one tap enables the modifier for the next key, a slow second tap cancels it, a quick double-tap locks it, and a tap while locked unlocks it. Holding a modifier with another key still works.
- **C-** means Ctrl.
- **M-** means Meta, provided by Alt in SoulKeys.
- Meta digits build a numeric argument. For example, **M-4 C-f** moves four characters forward.
- **M--** makes the next numeric argument negative.

## Line and character movement

| Shortcut | Command | Behavior |
| --- | --- | --- |
| C-a | beginning-of-line | Move to the start of the line. |
| C-e | end-of-line | Move to the end of the line. |
| C-b | backward-char | Move one character left. |
| C-f | forward-char | Move one character right. |
| C-p | previous-line | Move up one visual line in the current field. |
| C-n | next-line | Move down one visual line in the current field. |
| M-< | beginning-of-buffer | Move to the available buffer start. |
| M-> | end-of-buffer | Move to the available buffer end. |

## Deletion and kill ring

| Shortcut | Command | Behavior |
| --- | --- | --- |
| C-d | delete-char | Delete the character at the cursor. |
| C-h | backward-delete-char | Delete the character before the cursor. |
| C-k | kill-line | Delete to the end of the current line. |
| C-u | backward-kill-line | Delete from the start of the current line to the cursor. |
| C-w | unix-word-rubout | Delete backward to the previous whitespace boundary. |
| M-d | kill-word | Delete forward through the next word. |
| M-Backspace | backward-kill-word | Delete backward through the previous word. |
| C-y | yank | Insert the most recently killed text. |
| M-y | rotate-yank | Rotate the last yank to another saved entry. |

**The important Ctrl+W distinction:** in Readline, Ctrl+W deletes backward to a whitespace boundary. It is not Emacs region killing. In Emacs mode, Ctrl+W kills the active region; use Alt+Backspace to delete the previous word.

## Word movement and transformations

| Shortcut | Command | Behavior |
| --- | --- | --- |
| M-b | backward-word | Move backward by word. |
| M-f | forward-word | Move forward by word. |
| C-t | transpose-chars | Swap adjacent characters. |
| M-t | transpose-words | Swap adjacent words. |
| M-u | upcase-word | Uppercase the next word. |
| M-l | downcase-word | Lowercase the next word. |
| M-c | capitalize-word | Capitalize the next word. |
| M-w | copy-region | Copy the selected or marked region. |

## Insertion and selection

| Shortcut | Command | Behavior |
| --- | --- | --- |
| C-j, C-Enter | newline | Insert a newline in the current field. |
| C-q, C-v | quoted-insert | Insert the next printable key literally. |
| C-Space | set-mark | Set the selection anchor. |
| C-x C-x | exchange-point-and-mark | Exchange the cursor and mark. |

## Search, undo, cancellation, and arguments

| Shortcut | Command | Behavior |
| --- | --- | --- |
| C-r | isearch-backward | Incremental backward search in the current document. |
| C-s | isearch-forward | Incremental forward search in the current document. |
| C-_ | undo | Request undo if the host editor exposes it. |
| C-g | keyboard-quit | Cancel a pending argument or active search. |
| M-0 through M-9 | digit-argument | Build a numeric argument from Meta digits. |
| M-- | negative-argument | Negate the next numeric argument. |

Search requires a readable, complete text snapshot. Password and no-personalized-learning fields remain protected. Undo is available only when the Android host editor explicitly exposes it.

## Profile boundaries

SoulKeys keeps Readline distinct from Emacs even where commands overlap. Readline owns Ctrl+W word rubout and Ctrl+U backward line deletion. Emacs keeps Ctrl+W for region killing and Ctrl+U for universal arguments.
