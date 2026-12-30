# SoulKeys Vim command contract

**Target milestone:** 0.0.8.5  
**Status:** normative implementation contract  
**Product scope:** a focused, serious modal text-editing profile for SoulKeys

SoulKeys Vim is its own editing engine. It is not a collection of Vim-inspired shortcuts routed through the Emacs executor, and it is not a terminal emulator for the desktop Vim program. The engine owns modal state, key grammar, motion semantics, operators, text objects, registers, search, marks, change replay and its own undo history.

This document is the source of truth for 0.0.8.5. A key sequence is not supported merely because it is recognized or consumed. It is supported only when its state transition, text effect, cursor/selection result, register/history effect and cancellation behavior match this contract and have behavioral tests.

The supported SoulKeys Vim profile is intentionally bounded. It aims to make the core Vim editing model dependable on Android, not to claim full compatibility with every desktop Vim command, option, plugin, script or Ex feature.

## 1. Architecture and invariants

The implementation is split into independent layers:

- SoulKeysVimKeymap owns the default command and motion vocabulary.
- SoulKeysVimEngine owns the pure-Java modal state machine and parses normalized key tokens.
- The command executor calculates motions, text objects and edit plans against a small editor interface.
- Register, search, mark, repeat and undo collaborators own their own state and rules.
- The Android editor adapter is the only layer allowed to inspect or mutate InputConnection.
- The IME input path sends both touch and physical-keyboard input through the existing normalized input boundary before Vim resolution.

Vim mode selection is a product-level choice. Normal, Insert, Visual and Operator-pending are states inside Vim mode. Selecting Emacs or Standard is not a Vim mode transition.

Required invariants:

1. Vim never dispatches through SoulKeysEmacsEngine or the Emacs command executor.
2. The pure engine has no Android imports and is deterministic under host-JVM tests.
3. The same normalized key token produces the same engine transition regardless of touch or hardware input.
4. Every pending sequence can be completed, cancelled with Escape, or rejected without modifying text.
5. An invalid or failed operation never reports success and never partially changes the document.
6. Cursor and edit offsets use the host's UTF-16 indexing, but character motions and destructive boundaries never split a Unicode grapheme cluster.
7. A partial extracted-text window is never treated as a complete document.
8. Terminal-owned fields, password fields and no-personalized-learning fields are never inspected by Vim.
9. A host capability that is unavailable is reported as unsupported; the engine does not pretend that a command worked.
10. All transient Vim state is reset at an editor-session boundary and cannot leak into another app or editing profile.

## 2. Modal state model

The engine exposes these user-visible states:

| State | Meaning |
| --- | --- |
| Normal | Interpret keys as motions, operators, text objects, registers or editing commands. |
| Insert | Send text to the editor. Do not interpret ordinary printable characters as Normal commands. |
| Visual character | Maintain an anchored characterwise selection. |
| Visual line | Maintain a linewise selection. |
| Visual block | Maintain a rectangular selection over logical lines and columns. |
| Operator-pending | Hold an operator and its count while waiting for a motion or text object. |
| Replace | Replace one existing grapheme cluster for each inserted grapheme cluster until Escape. |

Search input, register selection, find-character input and multi-key prefixes are pending parser states owned by the engine. They are not separate product profiles.

### Mode entry and exit

| Key | Normal-mode behavior |
| --- | --- |
| i | Enter Insert before the cursor. |
| a | Enter Insert after the cursor. |
| I | Enter Insert at the first non-blank character of the logical line. |
| A | Enter Insert at the end of the logical line. |
| o / O | Create a new line below / above and enter Insert. |
| v | Enter Visual character mode. |
| V | Enter Visual line mode. |
| Ctrl-v | Enter Visual block mode. |
| R | Enter Replace mode. |
| Esc or Ctrl-[ | Cancel pending input or return to Normal. |

Escape from Insert or Replace ends the current change transaction and places the Normal cursor on the last inserted/replaced grapheme when the line is non-empty. Escape from Visual returns to Normal and clears the active selection. Escape during an incomplete operator, register, text-object, find-character or search sequence cancels the sequence without applying an edit.

In Insert mode, printable text, Space, punctuation, Enter, Tab, Backspace and Delete are insertion/editor actions, not Normal commands. The on-screen keyboard must expose an accessible Escape action; Vim use must not require a physical keyboard.

## 3. Counts and command grammar

A count is an unsigned decimal integer from 1 through 9,999. No count means 1. 0 with no active count is the 0 motion; after a non-zero count it is a digit.

Counts apply to motions, operators, text objects and repeatable commands. An operator count and a motion count multiply: 2d3w acts on six words. d3w and 3dw each act on three words. Counts are checked for overflow before multiplication. A command is bounded by the document length and a fixed implementation safety limit; a huge count must not freeze the IME.

The parser must distinguish a complete command, a valid incomplete prefix, an invalid sequence and a cancelled sequence. For example, g, f, F, t, T, r, double quote, m, apostrophe and an operator are pending until their required next token arrives. Timeout must not silently execute an incomplete Vim command.

## 4. Motion contract

All character movement is grapheme-cluster aware. A grapheme is a user-perceived character boundary: surrogate pairs, combining sequences, variation selectors, skin-tone modifiers, regional-indicator flags and joined emoji sequences must not be split by h, l, deletion, replacement or text-object boundaries. The implementation may store UTF-16 offsets, but every offset returned by a motion must be a valid grapheme boundary.

Word classes:

- A small word contains Unicode letters, numbers, combining marks and underscore. Punctuation separates small words.
- A WORD is a maximal non-whitespace run.
- Whitespace includes Unicode whitespace and line terminators.
- Motions never classify half of a surrogate pair or grapheme as a word.

| Motion | Exact behavior |
| --- | --- |
| h / l | Move one grapheme cluster left / right. Never move beyond the first or last character of a non-empty logical line in Normal mode. |
| j / k | Move to the same preferred display-cell column on the next / previous logical line, clamped to its final character. Repeated movement keeps the goal column until another cursor movement, edit or external cursor reposition. As an operator motion, these are linewise. |
| gj / gk | Move by displayed visual rows while preserving horizontal screen position. They remain characterwise operator motions. |
| g0 / g^ / g$ / gm | Move to the start, first non-blank, end or half-screen-width position of the current displayed row. g$ includes its destination; the others are exclusive. |
| gM | Move to the midpoint of the current logical line's text. A count selects the corresponding percentage of the line. |
| w / W | Move to the beginning of the next small word / WORD. |
| e / E | Move to the end of the current or next small word / WORD. |
| b / B | Move to the beginning of the previous small word / WORD. |
| ge / gE | Move to the end of the previous small word / WORD. |
| 0 | Move to the first grapheme position of the logical line. |
| ^ | Move to the first non-blank grapheme of the logical line. |
| $ | Move to the final grapheme of the logical line. A count moves to the final grapheme of that many logical lines down. |
| gg / G | Move to the first line / final line. A count selects that 1-based line. |
| f{char} / F{char} | Find the next / previous matching grapheme on the current line. f is inclusive; F is exclusive. |
| t{char} / T{char} | Find the next / previous matching grapheme on the current line and land before / after it. t is inclusive; T is exclusive. |
| ; / , | Repeat the last f, F, t or T in the same / opposite direction. |
| % | Jump between matching (), [] or {} delimiters using nesting-aware matching in the complete document. |
| { / } | Move to the previous / next paragraph boundary. Paragraphs are separated by one or more blank logical lines. |
| ( / ) | Move to the previous / next sentence boundary. Sentence punctuation is ., ! or ?, followed by optional closing punctuation and whitespace. |
| + / - | Move to the first non-blank grapheme of the next / previous logical line. |
| _ | Move to the first non-blank grapheme of the current line plus the counted number of lines downward. |
| \| | Move to the counted display-cell column, 1-based, on the current logical line. |
| H / M / L | Move to the first non-blank position of the count-selected top / middle / bottom visible logical line. These are linewise motions. |
| [( / [{ / ]) / ]} | Move to the previous unmatched opening or next unmatched closing parenthesis / brace. Nested delimiters are balanced and the motion is characterwise exclusive. |
| [m / [M / ]m / ]M | Move to previous / next method boundaries. These require a cooperating editor's structural-motion provider and never guess from braces alone. |

Normal-mode horizontal motions do not cross logical line boundaries. Visual-row motions use the optional editor-owned bridge described in [VIM-EDITOR-BRIDGE.md](VIM-EDITOR-BRIDGE.md). Editors without the bridge, or with stale/incomplete layout data, report unsupported and leave the cursor unchanged. The map is checked against document length, selection and a document fingerprint; it contains offsets and caret geometry, never document text. gM remains a separate logical-line motion. Linewise motions and operators use logical line terminators and preserve the document's newline convention where the host exposes it. The cursor is clamped safely on empty lines and at end of document.

### Operator inclusivity

Every motion reports a typed range: characterwise inclusive, characterwise exclusive, or linewise. Operators do not guess from a target offset.

- w, W, b, B, 0, ^, gg and G are exclusive characterwise motions, except when the motion crosses a line boundary in a way that selects complete intervening lines.
- e, E, ge, gE, f, F, t and T use their documented inclusive landing point.
- $ is inclusive through the final grapheme of the line.
- j, k, +, -, _, and doubled line operators are linewise.
- h and l are exclusive one-grapheme motions for operator ranges.
- An operator at a boundary may produce a valid no-op; it must never delete an unrelated grapheme.

## 5. Operators and editing commands

| Operator / command | Behavior |
| --- | --- |
| d{motion} | Delete the motion range into the selected registers. |
| c{motion} | Delete the motion range, then enter Insert as one change transaction. |
| y{motion} | Yank the motion range without modifying text. |
| >{motion} / <{motion} | Indent / dedent the selected logical lines by one configured indentation unit. |
| ={motion} | Normalize leading indentation using the host-independent indentation rule defined by the active indentation setting. If the setting is unavailable, return unsupported. |
| gu{motion} / gU{motion} / g~{motion} | Lowercase / uppercase / toggle case for the selected range using locale-independent Unicode casing. |
| dd / cc / yy | Delete / change / yank counted logical lines. |
| >> / << / == | Indent / dedent / re-indent counted logical lines. |
| D / C / Y | Delete to end of line / change to end of line / yank the whole line. |
| x / X | Delete the grapheme under / before the cursor. |
| s / S | Substitute the grapheme under cursor / change the current logical line and enter Insert. |
| r{char} | Replace the grapheme under cursor with one grapheme and return to Normal. |
| J | Join the current line with the next line using one separating space when both sides contain non-whitespace text. |
| ~ | Toggle the case of the grapheme under the cursor and advance. |
| p / P | Put the selected register after / before the cursor, respecting characterwise versus linewise content. |
| u / Ctrl-r | Undo / redo one SoulKeys Vim change transaction. |
| . | Replay the last successful change recipe, including its operator, motion/text object, count and inserted text. A count overrides the saved repetition count. |

A doubled operator is equivalent to applying it linewise. An invalid motion or text-object sequence cancels the operator and leaves the document untouched. A failed host edit must not leave half an operator applied.

### Insert and Replace transactions

An Insert transaction begins on entry to Insert and ends on Escape. All text typed in that session, including Backspace/Delete and newline edits, is one undo step and one repeatable change recipe. o/O, c, C, s and S include their initiating operation in the same transaction.

Replace mode replaces one existing grapheme cluster for each inserted grapheme cluster. Newline and cursor movement terminate Replace mode only where documented by the engine; Escape always returns to Normal.

## 6. Text objects

Text objects are valid after an operator and in Visual mode. i selects the inner object; a selects the object plus its surrounding delimiter or separator.

| Object | Inner | Around |
| --- | --- | --- |
| Small word | iw | aw |
| WORD | iW | aW |
| Double quote | i" | a" |
| Single quote | i' | a' |
| Backtick quote | i-backtick | a-backtick |
| Parentheses | i( / i) | a( / a) |
| Square brackets | i[ / i] | a[ / a] |
| Braces | i{ / i} | a{ / a} |
| Paragraph | ip | ap |

Delimiter objects use the nearest enclosing balanced pair around the cursor and account for nesting. Quote objects use the nearest matching unescaped delimiter on the same logical line. An unmatched delimiter, missing word or missing paragraph returns a no-op and does not move the selection.

aw includes the adjacent separator when one exists: prefer trailing whitespace, otherwise leading whitespace. iw excludes surrounding whitespace. Paragraph objects include all non-blank lines in the paragraph; ap additionally includes one adjacent blank-line separator when available.

## 7. Visual selection

- v selects characterwise; V selects complete logical lines; Ctrl-v selects a rectangular region by grapheme column.
- The first cursor position is the anchor; movement changes the active endpoint.
- o swaps the active endpoint and anchor without losing the selected range.
- gv restores the previous Visual range when the document has not been externally changed in a way that invalidates it.
- d, c, y, >, <, =, gu, gU and g~ operate on the active selection with the same semantics as Normal-mode operators.
- I and A in block Visual mode insert at the start/end of each selected row only when the editor adapter can apply the entire multi-line edit atomically. Otherwise return unsupported and preserve the selection.
- Escape exits Visual mode without changing the selected text.

The visual selection model stores anchor, active endpoint, selection kind and goal column separately from the host selection. The adapter synchronizes the host selection only after a complete valid range has been calculated.

## 8. Registers

The register prefix is double quote followed by one register name. The default is the unnamed register. Supported registers:

- a through z: named registers; writing replaces the prior value.
- A through Z: append to the corresponding lowercase named register.
- 0: most recent yank.
- 1 through 9: numbered linewise delete/change history, newest first.
- -: most recent small delete that did not include a line break.
- _: black-hole register; discard the written text without changing other registers.
- The unnamed register receives the most recent yank or delete/change unless the black-hole register was selected.

Register values retain characterwise or linewise type and exact Unicode text. p and P paste the selected register; a missing/empty register is a no-op. Repeated puts repeat the complete register value. Clipboard registers + and * are not silently emulated; they remain unavailable until the Android adapter exposes an explicit, privacy-safe clipboard capability.

A failed delete/change must not update registers. A yank must not change the document or invalidate undo history. Repeating a change must use the recorded original register-independent edit recipe, not whatever a register happens to contain later.

## 9. Marks

m{a-z} sets a named mark at the current grapheme boundary. Apostrophe followed by a mark jumps to the first non-blank position of the marked logical line; backtick followed by a mark jumps to the exact marked position. Two apostrophes and two backticks return to the previous context position.

Marks belong to the active editor session. Edits before a mark adjust its offset; a mark inside deleted text moves to the start of the replaced range. Marks are cleared on input-session change, editor identity change or when an external whole-buffer replacement makes their positions unreliable.

## 10. Search

| Key | Behavior |
| --- | --- |
| / | Begin forward search. |
| ? | Begin backward search. |
| Enter | Accept the current match; point lands on its first grapheme. |
| Esc | Cancel and restore the original cursor and selection. |
| Backspace | Remove one grapheme from the search query and recompute from the original search origin. |
| n / N | Repeat the last search in the same / opposite direction. |
| * / # | Search forward / backward for the small word under the cursor. |

Search is case-sensitive by default, wraps once across the complete document, and never mutates text. The query is bounded to 256 graphemes. A missing match leaves the cursor at the search origin and is reported as no-op. A new search replaces the previous search recipe only after it is accepted.

## 11. Undo and repeat

Vim owns an independent bounded undo journal because Android does not provide a universal editor undo API.

- One Normal-mode mutation is one transaction.
- One Insert session is one transaction from mode entry to Escape.
- One Replace session is one transaction.
- Undo/redo stores exact text and selection snapshots with a bounded memory budget.
- A new mutation after undo discards the redo branch.
- Motions, searches, yanks, register selection and mode switches do not create text undo steps.
- A failed or unsupported edit does not enter history.
- The journal verifies that the current document still matches the state it expects before restoring a snapshot. If another app/editor mutation made the history unsafe, Vim clears or invalidates its journal and reports unsupported instead of overwriting unrelated user text.
- Dot repeat stores the last successful change recipe. Failed, cancelled, read-only and no-op commands do not replace it.

The implementation must not report native host undo as Vim undo or assume Ctrl-z means the same thing in every editor.

## 12. Android editor and privacy contract

The Vim adapter requires a complete, safe document snapshot for document-wide motions, text objects, operators, visual ranges, search, registers and engine-owned undo. A partial extracted-text result is unsupported. A safe command is applied atomically where the host allows it; if the host rejects an edit, the engine reports failure and restores its pre-command state when possible.

Vim must not read text from terminal-owned TYPE_NULL connections, password or visible-password fields, IME_FLAG_NO_PERSONALIZED_LEARNING fields, or any editor that does not expose the complete snapshot required by the requested command.

Terminal input remains owned by the terminal. Restricted fields never pass through Vim's text snapshot or register path. The engine must not copy data to clipboard registers by reaching around the editor adapter.

Capabilities are explicit. Unsupported viewport movement, host clipboard access, atomic multi-line edits or document snapshots must remain visibly unsupported rather than silently approximated with destructive fallbacks.

## 13. 0.0.8.5 completion gate

0.0.8.5 is not complete until all of these are true:

- A separate Vim engine, keymap and executor exist; no Vim command depends on the Emacs executor.
- Normal, Insert, Visual character, Visual line, Visual block, Operator-pending and Replace transitions are deterministic and tested.
- Every motion, operator, text object, register operation, search action, mark action, undo/redo and dot-repeat behavior in this document has behavioral tests.
- Tests assert final document text, cursor, selection, modal state, pending parser state, registers, marks, undo history and repeat recipe.
- Grapheme tests cover supplementary-plane characters, combining marks, variation selectors, skin-tone sequences, flags and ZWJ emoji.
- Touch and physical input enter the same normalized grammar; the on-screen keyboard can reach all required commands without hardware.
- Vim's mode-line status reflects Normal/Insert/Visual/Operator-pending state and any pending count/operator/search.
- Mode switching and session cleanup do not leak Vim state into Readline, Emacs or Standard.
- Prepared-source checks verify the generated IME routes Vim to the independent engine and adapter.
- Local host-JVM, prepared-source and Android build gates pass.
- The user verifies the exact candidate on a physical Android device in at least two different editor apps and records host limitations.

0.0.8.6 owns the beginner-friendly Vim guide, generated command reference, keybinding configuration and interactive practice curriculum. The engine contract and engine tests belong to 0.0.8.5; the guide must be generated from the same canonical registry in the later milestone.


## Reference differential testing

Run the foundation suite first, then compare the text-based motion resolver against
an installed Vim or Neovim:

```sh
bash scripts/test-foundation.sh
python3 scripts/test-vim-reference.py
```

The differential corpus covers representative word, line, find-character, count,
and unmatched-block motions using ASCII fixtures so Vim byte columns and Java UTF-16
offsets are directly comparable. The regular foundation suite remains responsible
for Unicode graphemes, operator ranges, Visual selections and editor-provider
validation. Viewport-dependent motions require a cooperating editor and are tested
through the viewport bridge fixtures instead of this terminal reference runner.
