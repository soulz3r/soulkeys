# SoulKeys Vim Editor Viewport Bridge

SoulKeys cannot reliably infer wrapped visual rows from an Android `InputConnection`. A cooperating editor can publish a cached visual-layout map through the optional `SoulKeysVimViewportBridge` Binder contract. Editors without the bridge need no changes; viewport-dependent commands remain safely unsupported.

## Attach the bridge

Attach a subclass Binder to the `EditorInfo` returned for the same input connection:

```java
private final SoulKeysVimViewportBridge.Cached viewportBridge =
        new SoulKeysVimViewportBridge.Cached();

// In onCreateInputConnection, after creating the connection:
if (outAttrs.extras == null) outAttrs.extras = new Bundle();
outAttrs.extras.putBinder(SoulKeysVimViewportBridge.EXTRA_KEY, viewportBridge);

// On the editor UI thread, after a fresh layout/selection snapshot is available:
viewportBridge.publish(buildViewportSnapshot());

// Clear it immediately whenever the cached map becomes stale:
viewportBridge.clear();
```

The snippet assumes the editor's normal InputConnection creation is complete. The bridge is opt-in and does not change behavior for other editors.

## Provider contract

Use `SoulKeysVimViewportBridge.Cached` when the host can compile against the shared Java API. Publish a freshly constructed immutable viewport on the editor UI thread after layout and selection settle; call `clear()` immediately when text, selection, focus or layout invalidates it. The Binder thread reads only the last published snapshot. A custom subclass may override `getViewport(Request request)` instead, but it must apply the same live-state checks.

The Binder call is synchronous. It must be a fast cache read: do not measure or lay out a view, wait for the UI thread, move the cursor, edit text or perform I/O. Never include document text, composing text, surrounding text or private metadata in the response.

The request carries document length, selection offsets and a 64-bit FNV-1a fingerprint over UTF-16 code units. The fingerprint is a consistency token, not a cryptographic privacy or security boundary.

## Wire protocol

The interface descriptor is `org.soulz3r.soulkeys.IVimViewportBridge`; the query transaction is `IBinder.FIRST_CALL_TRANSACTION` (code 1). The caller sends a synchronous transaction (flags 0) with the interface token followed by: `int documentLength`, `int selectionStart`, `int selectionEnd`, `long documentFingerprint`.

The reply begins with `writeNoException()`, then an `int` presence flag. Zero means no usable map. One is followed by this exact sequence:

1. `long layoutRevision`
2. `int documentLength`, `int selectionStart`, `int selectionEnd`, `long documentFingerprint`
3. `float editorLeft`, `float editorRight`, `float editorTop`, `float editorBottom`
4. `int cursorRow`, `int visibleFirstRow`, `int visibleLastRow`, `int rowCount`
5. For each row: `int startOffset`, `int endOffset`, `float top`, `float bottom`, `float baseline`, `int stopCount`
6. For each caret stop in that row: `int offset`, `float x`

The built-in `SoulKeysVimViewportBridge` implements this wire protocol for hosts that can compile against the shared Java API. A separate editor app that cannot depend on that class can implement the descriptor and transaction directly using the field order above. Reject unknown interface tokens, malformed requests and stale cached maps; return a null presence flag rather than approximating the geometry.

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
- `H` / `M` / `L`: first non-blank position on the count-selected top / middle / bottom visible logical line; linewise.

A target outside the bounded row map is unsupported. The host should include enough adjacent rows to handle ordinary count values without exporting the entire document layout. Visual Block mode currently rejects viewport-dependent motions because the block editing engine still represents logical-line rectangles, not wrapped display-row rectangles.

## Layout sources and lifecycle

Classic Android text editors can derive visual rows and caret X positions from their own `Layout`. Compose editors can use their current `TextLayoutResult`; custom code editors should use their authoritative layout engine. SoulKeys does not reconstruct host-specific wrapping, bidi, font metrics or inline-span behavior.

SoulKeys requests a map only after its existing privacy checks accept a complete document snapshot. Password, terminal-owned and no-personalized-learning fields remain excluded. Return null after focus, text, selection or layout changes until the new cached map is consistent. Viewport state is not persisted across editor sessions.


## Semantic motion bridge

Editors that understand their own syntax tree can optionally provide method-boundary
motions `[m`, `[M`, `]m` and `]M` through a second Binder attached to
`EditorInfo.extras` under `org.soulz3r.soulkeys.VIM_SEMANTIC_BRIDGE`.

The interface descriptor is
`org.soulz3r.soulkeys.IVimSemanticMotionBridge`; its first transaction resolves a
motion. The request parcel fields are, in order: document UTF-16 length, selection
start, selection end, FNV-1a document fingerprint, count, and the motion token.
The response fields are: supported, found, target UTF-16 offset, inclusive flag,
and linewise flag. Boolean values are encoded as integer 0 or 1.

No document text is sent over Binder. Results must be based on the exact document
fingerprint and selection in the request. The keyboard validates that a found target
is inside the document and on an extended-grapheme boundary before using it in
Normal, Operator-pending or Visual mode. Unsupported, stale or malformed results
leave the document unchanged.

`SoulKeysVimSemanticBridge.Cached` provides an immutable cache publisher. Publish
results after the editor's syntax parse settles, keyed by
`SoulKeysVimSemanticBridge.cacheKey(motion, count)`. Clear the cache whenever text,
selection, editor identity or syntax-tree state changes. A Binder request must only
read the cached result; it must not parse source, mutate the editor, measure layout
or wait for the UI thread. Without this bridge, method motions report unsupported.
