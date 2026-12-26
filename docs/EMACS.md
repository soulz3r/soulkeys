# SoulKeys Emacs command contract

SoulKeys Emacs is a deliberately bounded Android editing profile. Its command names and behavior are part of the app's own contract. It does not claim complete GNU Emacs compatibility, execute Elisp, expose a minibuffer, or provide desktop buffer/window/file commands.

This is the normative behavior reference for 0.0.8.3. The binding registry, executor, in-app guide, fake-editor tests and prepared IME integration must agree with it. A shortcut being consumed is not proof that its operation succeeded.

## Input notation and state

- `C-` means Ctrl. `M-` means Meta, supplied by the SoulKeys Alt modifier.
- A sequence such as `C-x C-s` is two separately entered chords. Release the prefix before the second chord.
- Point is the active cursor. Mark is a saved anchor. A region is the non-empty range between mark and point, unless the host reports an explicit native selection.
- Storage and Android selection offsets use UTF-16. Character movement/deletion use Unicode code points and never split a surrogate pair.
- Word characters are Unicode letters and digits, underscore, dollar sign, connector punctuation, and combining marks. Other code points are separators.
- A logical line ends at LF, CR, or CRLF. Vertical movement follows the host editor's visual-line behavior and should retain its preferred horizontal column.
- Paragraphs are separated by blank lines. Sentence boundaries are the first `.`, `!`, or `?`; abbreviations and language-specific grammar are not parsed.
- Numeric arguments are signed and bounded to 10,000. Repeated editor operations are additionally bounded to 100 actions per command.

## Default bindings

| Shortcut | Command |
| --- | --- |
| C-a / C-e | beginning-of-line / end-of-line |
| C-b / C-f | backward-char / forward-char |
| C-p / C-n | previous-line / next-line |
| C-v / M-v | scroll-up / scroll-down |
| C-d / C-Backspace | delete-char / backward-delete-char |
| C-k / C-w | kill-line / kill-region |
| C-y / M-y | yank / rotate-yank |
| C-t | transpose-chars |
| C-g | keyboard-quit |
| C-r / C-s | isearch-backward / isearch-forward |
| C-/ / C-_ / C-? | undo |
| C-Space / C-@ | set-mark |
| C-o / C-j / C-Enter / C-Tab / C-q | open-line / newline-and-indent / newline / indent-tab / quoted-insert |
| M-b / M-f | backward-word / forward-word |
| M-d / M-Backspace | kill-word / backward-kill-word |
| M-t / M-u / M-l / M-c | transpose-words / upcase-word / downcase-word / capitalize-word |
| M-w / M-@ / M-h | copy-region / mark-word / mark-paragraph |
| M-a / M-e | beginning-of-sentence / end-of-sentence |
| M-{ / M-} | backward-paragraph / forward-paragraph |
| M-\\ / M-^ | delete-horizontal-space / delete-indentation |
| M-< / M-> | beginning-of-buffer / end-of-buffer |
| M-- / M-0…M-9 | negative-argument / digit-argument |
| C-x C-x / C-x h / C-x u | exchange-point-and-mark / select-buffer / undo |
| C-x C-_ / C-x C-/ / C-x C-u / C-x C-l / C-x C-o / C-x C-t | undo / undo / upcase-region / downcase-region / delete-blank-lines / transpose-lines |
| C-h b | describe-bindings |
| M-g g / M-g M-g / M-g n | goto-line |

The registry also accepts custom bindings for `redo` and `backward-kill-line`. `unix-word-rubout` remains a Readline identifier and is not part of the default Emacs map. A disabled binding is displayed but never executed.

## Cursor and document movement

| Command | Exact behavior | Argument |
| --- | --- | --- |
| `beginning-of-line` | Move to the first position of the current logical line. | Signed repetition; negative repeats toward a previous line start. |
| `end-of-line` | Move after the last character of the current logical line, before its terminator. | Signed repetition; negative repeats toward a previous line end. |
| `backward-char` / `forward-char` | Move by Unicode code points, clamped at document edges. | Signed; negative reverses direction. |
| `previous-line` / `next-line` | Move one visual line and retain the preferred horizontal column where the host supports it. | Signed; negative reverses direction. |
| `scroll-up` / `scroll-down` | Request page-down / page-up cursor movement from the host editor. | Signed; negative reverses direction. |
| `backward-word` | Move to the beginning of the previous word, skipping separators before it. | Signed; negative behaves as forward-word. |
| `forward-word` | Move to the end of the next word, skipping leading separators. | Signed; negative behaves as backward-word. |
| `beginning-of-sentence` | Move to the start after the nearest preceding sentence punctuation and following whitespace. | Signed repetition. |
| `end-of-sentence` | Move immediately after the next `.`, `!`, or `?`, preserving following whitespace. | Signed repetition. |
| `backward-paragraph` / `forward-paragraph` | Move to the current/previous paragraph start or next paragraph start across blank-line separators. | Signed; negative reverses direction. |
| `beginning-of-buffer` / `end-of-buffer` | Move to the start / end of the complete exposed document. | No argument; requires a complete, safe buffer. |
| `goto-line` | With an argument, move to the start of the 1-based line. Without one, open the line prompt; Enter accepts and C-g cancels. | Positive 1-based line; negative is interpreted by magnitude. Requires complete text. |

## Deletion, regions and kill ring

| Command | Exact behavior | Argument |
| --- | --- | --- |
| `delete-char` | Delete the code point at point. | Positive deletes forward; negative deletes backward. |
| `backward-delete-char` | Delete the code point before point. | Positive deletes backward; negative deletes forward. |
| `kill-line` | Kill from point to logical line end; at line end kill the terminator. Positive counts kill that many lines; negative counts kill backward. | Signed line count. |
| `backward-kill-line` | Kill from the start of the current logical line to point. | Custom-only command; no argument. |
| `kill-word` / `backward-kill-word` | Kill the next / previous word and the separators traversed to its boundary. | Signed; negative reverses direction. |
| `set-mark` | Save point as mark without moving point or editing text. | None. |
| `mark-word` | Select the word containing point; on separators, select the next word. Mark is selection start and point its end. | None. |
| `mark-paragraph` | Select the complete paragraph containing point; mark is start and point is end. | None; requires complete text. |
| `exchange-point-and-mark` | Move point to saved mark and save the former point as mark; keep the region selected. | None. |
| `select-buffer` | Select the complete host-exposed buffer; mark at start, point at end. | None; requires complete text. |
| `kill-region` | Kill an explicit host selection or the non-empty mark/point range and push the removed text to the kill ring. No region returns NO_OP. | None. |
| `copy-region` | Copy an explicit selection or mark/point region to the kill ring without deleting it. No region returns NO_OP. | None. |
| `yank` | Insert the newest kill-ring entry at point. Empty ring returns NO_OP. | Positive count repeats insertion, bounded to 100. |
| `rotate-yank` | Immediately after a successful yank, replace exactly that yank with the next distinct older ring entry. Otherwise return NO_OP. | Repeated rotation bounded to 100; any unrelated command invalidates the target. |

The kill ring holds 16 entries. New kills become newest. Duplicate contents remain separate entries in insertion order, while yank rotation skips entries equal to the current yank and selects the next distinct older string. Copy and kill preserve Unicode text. Rotation replaces only the prior yank, not later text.

## Search

| Command | Exact behavior |
| --- | --- |
| `isearch-forward` | Start case-insensitive incremental search from point toward the end of the complete buffer. Printable code points extend the query; C-s advances to the next match. |
| `isearch-backward` | Start case-insensitive incremental search from point toward the beginning. C-r advances to the previous match. |
| Search Backspace | Remove the last Unicode code point from the query and recompute from the original search origin. |
| Search Enter | Accept the current match and leave point at its end. With no match, restore the search origin. |
| Search C-g | Cancel and restore the original cursor/selection. |
| Search limits | Requires a complete safe buffer. Query length is limited to 128 code points. A missing match does not move point and is reported once until the query changes. |

## Insertion and formatting

| Command | Exact behavior | Argument |
| --- | --- | --- |
| `open-line` | Insert a line terminator at point and leave point before it. | Positive count; bounded to 100. |
| `newline` | Insert a line terminator and leave point after it. | Positive count; bounded to 100. |
| `newline-and-indent` | Insert one newline followed by the current line's leading spaces and tabs. | One insertion. |
| `indent-tab` | Insert a literal tab. | Positive count; bounded to 100. |
| `quoted-insert` | Arm a one-character operation; the next printable code point is inserted literally, not dispatched as a command. | One code point; C-g cancels. |
| `delete-horizontal-space` | Delete contiguous spaces/tabs immediately before and after point; never delete line terminators. | None. |
| `delete-indentation` | Join the current line to the previous line, remove the line break and current-line indentation, and add one separating space only when both adjacent fragments are non-whitespace. | None. |
| `delete-blank-lines` | Collapse adjacent blank lines around point; on a nonblank line remove following blank lines. | None; requires complete text. |
| `transpose-lines` | Swap the current line with the previous line, preserve terminators and keep point at the same column in the moved current line. | None; requires complete text. |

## Text transformation

| Command | Exact behavior | Argument |
| --- | --- | --- |
| `transpose-chars` | Swap the code point before point with the code point at point. At document end, swap the final two code points. | None. |
| `transpose-words` | Swap adjacent words around point while preserving the separator text between them. | None. |
| `upcase-word` | Convert the next word to locale-independent Unicode uppercase. | Positive count repeats forward; negative repeats backward. |
| `downcase-word` | Convert the next word to locale-independent Unicode lowercase. | Positive count repeats forward; negative repeats backward. |
| `capitalize-word` | Uppercase the first code point of the next word and lowercase the remainder. | Positive count repeats forward; negative repeats backward. |
| `upcase-region` / `downcase-region` | Convert the active native selection or mark/point region with locale-independent Unicode casing. No region returns NO_OP. | None. |

## Arguments, undo and cancellation

- `universal-argument` (C-u): first invocation starts at 4; each repeat multiplies the active value by 4.
- `digit-argument` (M-0…M-9): append a decimal digit. Digits after C-u replace the default 4 before accumulating.
- `negative-argument` (M--): toggle the sign; without an active argument, begin at -1.
- Absolute argument is capped at 10,000; actual repetitions may be clamped to 100.
- `undo`: request host undo only when `com.soulz3r.soulkeys.extra.SUPPORTS_UNDO` is explicitly true.
- `redo`: request host redo only when `com.soulz3r.soulkeys.extra.SUPPORTS_REDO` is explicitly true. It is registered for custom bindings, not bound by default.
- `describe-bindings` (C-h b): show effective bindings, including custom overrides and disabled entries.
- `keyboard-quit` (C-g): cancel pending prefix, argument, quote, goto-line prompt or search; restore search origin when cancelling search; invalidate yank rotation. With nothing pending, it is a consumed no-op.
- A new input session clears temporary point/mark, prefix, search, argument, quote, goto-line and yank-rotation state.

## Capability, privacy and result contract

Every editor command returns one explicit `SoulKeysCommandResult`:

| Result | Meaning |
| --- | --- |
| `NOT_HANDLED` | This executor does not own the command. |
| `PENDING` | The command is waiting for further input. |
| `EXECUTED` | The host accepted the requested operation. |
| `NO_OP` | The command was valid but had no effect. |
| `UNSUPPORTED` | The host does not expose the required safe capability. |
| `FAILED` | The host rejected an operation. |
| `CANCELLED` | A pending interaction was cancelled. |

- Terminal-owned fields are handled by the terminal adapter. The Emacs text executor must never inspect, select, delete or rewrite a terminal command buffer.
- Password fields and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields must never be read through surrounding-text or extracted-text APIs. A host-reported selection may be deleted only without reading its contents; copying is unsupported.
- Partial extracted text must never be treated as a complete document. Buffer, paragraph, search, line-prompt and full-region operations require the documented capability.
- Undo/redo are explicit opt-in host capabilities. Missing support returns `UNSUPPORTED`; a rejected host operation returns `FAILED`.
- A command must not return `EXECUTED` merely because its shortcut was consumed. State transitions and editor calls must be checked.

## In-app guide and scope

Open Settings → Emacs guide. The guide must enumerate every default binding and explain custom-only commands separately. Its animated previews are illustrative; the practice editor exercises the real runtime path. This profile does not imply arbitrary GNU Emacs compatibility, Lisp evaluation, file/buffer management, window management, macros, registers, major/minor modes, or a universal undo stack across Android apps.
