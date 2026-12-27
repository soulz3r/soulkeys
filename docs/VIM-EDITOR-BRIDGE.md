# SoulKeys Vim Editor Viewport Bridge

SoulKeys cannot reliably infer wrapped visual rows from an Android `InputConnection`. A cooperating editor can publish a cached visual-layout map through the optional `SoulKeysVimViewportBridge` Binder contract. Editors without the bridge need no changes; viewport-dependent commands remain safely unsupported.

## Attach the bridge

Attach a subclass Binder to the `EditorInfo` returned for the same input connection:

```java
if (outAttrs.extras == null) outAttrs.extras = new Bundle();
outAttrs.extras.putBinder(
        SoulKeysVimViewportBridge.EXTRA_KEY,
        new MyVimViewportBridge(...));
```

The snippet assumes the editor's normal InputConnection creation is complete. The bridge is opt-in and does not change behavior for other editors.

## Provider contract

Implement `getViewport(Request request)` using an already-computed immutable layout snapshot. Verify that the live document length, selection start/end and document fingerprint still match the request. Return null if any value changed or the cached layout is stale.

The Binder call is synchronous. It must be a fast cache read: do not measure or lay out a view, wait for the UI thread, move the cursor, edit text or perform I/O. Never include document text, composing text, surrounding text or private metadata in the response.

The request carries document length, selection offsets and a 64-bit FNV-1a fingerprint over UTF-16 code units. The fingerprint is a consistency token, not a cryptographic privacy or security boundary.

## Layout model

All offsets are UTF-16 indices into the exact complete snapshot, and every selectable offset must be an extended-grapheme boundary. Coordinates are editor-local pixels.

Each `VisualRow` represents one displayed row after wrapping. Rows are ordered top-to-bottom and in document order. `startOffset` is inclusive; `endOffset` is exclusive and excludes logical line terminators. First/last caret stops must match those endpoints. Adjacent wrapped rows may share the wrap-boundary offset. Empty rows contain one caret stop.

Each `CaretStop` maps a selectable offset to its canonical caret X. Stops are ordered by document offset, not X, so bidirectional text is representable. The host chooses one canonical caret position for offsets with multiple bidi affinities because InputConnection selection addresses offsets, not visual affinity.

The viewport also contains a layout revision, editor bounds, the row containing the active caret and the first/last visible row indices. Include visible rows plus a bounded prefetch band for counted vertical motions. Limits are 512 rows, 4096 stops per row and 65536 total stops. SoulKeys rejects malformed, stale, oversized and incomplete maps.

## Motion semantics

- `gj` / `gk`: move by visual rows while preserving desired X; characterwise, exclusive operator motions.
- `g0` / `g^`: first caret position / first non-blank on the current visual row; exclusive.
- `gm`: nearest caret to half an editor width right of the row's first caret position; exclusive.
- `g$`: final grapheme on the current or counted visual row; inclusive.
- `H` / `M` / `L`: first non-blank position on the count-selected top / middle / bottom visible row; linewise.

A target outside the bounded row map is unsupported. The host should include enough adjacent rows to handle ordinary count values without exporting the entire document layout.

## Layout sources and lifecycle

Classic Android text editors can derive visual rows and caret X positions from their own `Layout`. Compose editors can use their current `TextLayoutResult`; custom code editors should use their authoritative layout engine. SoulKeys does not reconstruct host-specific wrapping, bidi, font metrics or inline-span behavior.

SoulKeys requests a map only after its existing privacy checks accept a complete document snapshot. Password, terminal-owned and no-personalized-learning fields remain excluded. Return null after focus, text, selection or layout changes until the new cached map is consistent. Viewport state is not persisted across editor sessions.
