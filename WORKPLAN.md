# SoulKeys 0.1.0 Roadmap

## Active development target

- Repository: `soulz3r/soulkeys`
- Authorized working branch: `0.0.9-suggestions` (isolated development branch)
- Tracked VERSION on this branch: `0.0.9` (development, not released)
- Latest published pre-release: `v0.0.8.9`
- Public version ceiling: `0.1.0`
- The prior `0.1.0-development` branch is inactive and must not be used unless the user explicitly changes direction again.
- Do not modify or merge to `main`.
- This is an internal development roadmap toward one stable public `0.1.0` release. Milestones do not require public version bumps.

Development currently proceeds on `0.0.9-suggestions`, created from the audited `0.0.9` starting commit so `main` and the original `0.0.9` ref remain untouched. This branch implements contextual three-button suggestions as part of the 0.1.0 product roadmap.

## Product goal

Deliver a complete, polished Android keyboard with a powerful editor-inspired mode-line, excellent Standard QWERTY, useful emoji/Unicode and clipboard systems, offline dictionary and word completion, a polished Settings experience, and deep customization. Standard and Terminal layouts should have feature parity wherever the feature makes sense.

Quality is measured by working behavior, reliability, accessibility, privacy, test coverage, performance, and user acceptance. Do not inflate code volume to reach an arbitrary line count.

## Active task — 0.0.9 contextual suggestions

The user's request is to preserve the current mode-line design and make the existing center Suggestions component three equal, tappable candidate buttons. Customization must be connected to the actual keyboard, preview, profiles, backup and reset paths.

### Implementation checklist

- [x] Isolate work on `0.0.9-suggestions`; align `VERSION` to 0.0.9 / versionCode 9000 without changing `main` or the original `0.0.9` ref.
- [x] Keep the current mode-line panel, sections, presets and row geometry unchanged; model exactly three stable slots.
- [x] Reuse the pinned Hacker's Keyboard Suggest engine for in-progress-word candidates and dictionary/user bigrams for next-word predictions.
- [x] Keep editor command hints as a separate source; add Contextual, Words-only and Commands-only modes.
- [x] Add source-aware dispatch, gap/inset-aware touch mapping, stale-snapshot rejection, secure-field suppression and guarded next-word acceptance.
- [x] Add the dedicated Suggestions Settings page and shared live/preview button renderer with shape, surface, colors, inset, spacing, radius, border, text scale/weight and inactive opacity.
- [x] Persist source and style options in named mode-line profiles and Settings backup/restore; reset current mode-line settings without deleting saved profiles.
- [x] Add host slot/touch/snapshot tests and prepared-source checks for the new runtime and Settings surfaces.
- [x] Pass source/JVM validation and the CI-only 0.0.9 test APK build on signing-fix commit `bafaf96e0fac161aba29c2a92685326a88a1a0eb` (runs `52964278855` and `52964278826`); the uploaded APK uses the isolated CI test key and is not release-update compatible.
- [x] Require the persistent release keystore for ordinary builds, reject missing credentials/aliases before compilation, remove automatic debug-key generation, and keep CI test signing separate.
- [x] Publish `v0.0.9-rc.1` from the authorized branch using the existing release key; validate package identity, versionCode 9000, apksigner, 16 KB ZIP alignment and SHA256SUMS (release run `52972575915`, source commit `9e9fd4e26eb1c09b25f73e2897b02777999c2897`).
- [x] Compare signing fingerprints: published `v0.0.8.9`, known-good `v0.0.8.7`, and candidate `v0.0.9-rc.1` all match certificate SHA-256 `5c7e793491dad844c6bcadd5f99f07fd2891fa3a9a5225c29f89bc250522eb27`; signing mismatch is not the installation cause.
- [ ] Complete manual installation and feature acceptance for `v0.0.9-rc.1` on the Realme C71; no ADB session required.
- [ ] Run the complete local FreeBSD gate (`bash scripts/test-local.sh`) and resolve any build/test defects.
- [ ] Install the resulting APK on the physical Android device and verify typing, next-word learning/casing, command hints, stale touches, privacy, styles, profiles and backup/restore.
- [x] Update the worklog with exact CI test/build outcomes. Do not tag or publish until the local/device gates pass and the user approves.
## Previous task — 0.0.8.9 whole-keyboard consistency and QA

The user's complete request is authoritative: audit from the source/preparation stage through the real Android keyboard, make Settings and every preview accurately represent runtime output, cover realistic use and edge cases for every connected feature, fix confirmed defects, and test each layer. Do not stop after a visual-only change or claim perfection without evidence.

### Ordered audit and implementation queue

- [ ] **0.8.9-A — Establish source-of-truth and baseline.** Inventory all preparation inputs, generated Java substitutions, runtime renderers, key layouts, Settings pages, preview views, profile/backup paths, migration/default/reset behavior, docs and tests. Confirm branch/version identity and inspect current changes before edits. Build a feature-to-runtime matrix marking each item implemented, partial, missing or unverified.
- [ ] **0.8.9-B — Canonical key geometry and keycap rendering.** Define and verify one consistent geometry contract for key bounds, keycap inset, fill, opacity, radius, shape, border, shadow, clipping, primary labels, secondary hints and padding. Check every key class and individual key; long labels, Unicode, icons, dead keys, action keys, modifiers, cursor keys, shifted symbols; portrait/landscape, compact/terminal/function/symbol layouts; narrow widths, small and large density, font scale, and theme changes. Prevent styles from shrinking hit targets or overflowing neighboring keys.
- [ ] **0.8.9-C — Press states and animation behavior.** Trace down, hold, repeat, release, cancel, pointer handoff, multi-touch, key invalidation, layout/theme changes while active, animation replacement, off/reduced-motion, and destruction/recreation. Make per-key animation style/speed/intensity/effect color match the live key and the Settings preview. Bound glow/ripple to visible safe regions and avoid clipping, overdraw, stale animators, allocations per frame or unbounded work.
- [ ] **0.8.9-D — Character/key-press popup sizing and placement.** Treat the popup as its own component, not as a miniature physical key. Derive automatic width from text plus configured surface padding, never from the pressed key's full width. Respect optional fixed width, height, content inset, font/weight, shape/radius, fill, border, shadow, opacity and colors without inflating the glyph or popup. Fit long printable/special labels. Verify above/center positions, fallback below/adjacent placement, offsets, left/right/top/bottom clamping, system bars, keyboard edge keys, landscape, large font scale and small screens. Settings/Motion Lab preview must reproduce the runtime's content and geometry or state clearly which environment-specific placement cannot be previewed.
- [ ] **0.8.9-E — Full preview/runtime parity.** Compare the live keyboard renderer, theme/whole-keyboard preview, keypress animation preview, character popup preview and Motion Lab. Every shared setting must use the same normalized value, clamping, font metrics, geometry and color semantics. Do not let previews silently use unrelated hard-coded dimensions or placeholder styling.
- [ ] **0.8.9-F — Controls, persistence and compatibility.** Audit every advertised customization control, option, slider, picker, preset, reset and individual-key selector. Verify defaults, limits, labels, inheritance precedence, validation, malformed/old values, profile create/duplicate/update/apply/delete, backup export/import, old backup migration and upgrade behavior. Confirm immediate runtime updates and no stale page-cache/rendered snapshots.
- [ ] **0.8.9-G — Whole-keyboard integration.** Exercise all visible layouts and layers, modifiers, mode-line row, hints, key previews/popups, sound and haptics interactions, accessibility descriptions/touch targets, reduced motion, input-method lifecycle, orientation/window resize and theme switching. Audit performance and memory on repeated presses and rapid layout changes.
- [ ] **0.8.9-H — Regression coverage and verification.** Add focused host-JVM tests for pure geometry/size/placement calculations, state transitions and normalization; prepared-source assertions for every generated contract; tests for persistence and migrations. Run syntax, source-structure, foundation, prepared-source and full Android build checks where execution is available. Record actual results. Physical device typing/visual acceptance remains a separate required gate; never infer it from source checks or CI.
- [ ] **0.8.9-I — Final defect sweep and checkpoint.** Revisit the feature matrix, search for stale/duplicate constants and dead controls, inspect every changed path, check diff/module limits and version consistency, update docs/worklog/state, and leave explicit unresolved blockers rather than claiming zero issues without complete verification.

### Acceptance contract

A customization is complete only when its value is normalized, displayed correctly in Settings, persisted, restored, applied to the intended physical key/popup, compatible with all applicable keyboard layouts/orientations, safe at bounds, accessible, and covered by regression checks. For geometry, distinguish physical key dimensions from popup surface/content dimensions. If Android/device behavior cannot be verified in this environment, mark it unverified and provide the exact device scenario needed.

## Ordered roadmap

### 0.1.0-01 — Baseline and architecture audit
- [ ] Inventory source overlays, prepared-source pipeline, runtime paths, settings, persistence, migrations, backup/restore, tests and build constraints.
- [ ] Record existing features accurately and distinguish implemented, partial, missing and unverified behavior.
- [ ] Confirm current branch/version consistency before every build or release operation.
- Acceptance: feature matrix and worklog accurately identify connected surfaces, tests and outstanding risks.

### 0.1.0-02 — Mode-line interaction and action architecture
- [ ] Define a stable action registry for visible mode-line components.
- [ ] Every interactive component must have a real, accessible action; no decorative or inert buttons.
- [ ] Globe tap opens SoulKeys mode-line settings; globe long-press opens Android's IME picker.
- [ ] Preserve reliable hit targets, touch cancellation, press timing, keyboard lifecycle and restricted-field privacy.
- [ ] Ensure the mode-line works on Standard, Terminal and symbol layouts.
- Acceptance: action mapping tests, prepared-source checks, no overlapping hit targets, and physical-device verification.

### 0.1.0-03 — Section-based mode-line builder, presets and profiles
- [ ] Use one canonical section configuration for the live IME snapshot, keyboard geometry, preview, Settings, profiles and backup/restore.
- [ ] Implement three independent regions: Left edge, true Center, and Right edge. Empty regions collapse; narrow-screen overflow must be deterministic and must never reorder components across regions.
- [ ] Make the Settings editor show all three regions, with explicit cross-region moves, in-region ordering, visibility and real component tap actions.
- [ ] Use a quiet Neovim-style default: Mode and conditional Status on the left, temporary Prefix/Search/Selection/Suggestions in Center only when populated, and Position plus the pinned globe on the right.
- [ ] Keep advanced visual effects opt-in and separate from the minimal default. Preserve the advanced preset collection, but group it separately from minimal statuslines.
- [ ] Allow component sizing, row height/width, spacing, surface geometry, typography, colors and action configuration to affect actual rendered keyboard geometry.
- [ ] Persist named profiles and include section membership, order and appearance in backup/restore with idempotent legacy migration.
- Acceptance: section layout and interaction tests, prepared-source checks, profile/backup round-trips, narrow-screen bounds, responsive Settings preview, local build and physical-device verification.

### 0.1.0-04 — Optional mode-line pets
- [ ] Add optional selectable/loadable pets with distinct animation states.
- [ ] Keep pets opt-in, accessible, battery-conscious and within the APK size budget.
- [ ] Define asset limits and graceful fallback behavior.
- Acceptance: disable/enable, selection, animation and low-resource behavior verified.

### 0.1.0-05 — Standard QWERTY improvement
- [ ] Audit key geometry, spacing, typography, touch targets, long-press alternatives, symbol layers and layouts.
- [ ] Improve key feedback, sound/haptics, accessibility and customization.
- [ ] Preserve fast, reliable typing and compatibility with editor modifiers.
- Acceptance: automated layout/input tests and physical-device typing acceptance.

### 0.1.0-06 — Emoji and Unicode system
- [ ] Build a searchable emoji/Unicode catalog with recent, favorite and pinned items.
- [ ] Support user-managed favorites/sets and reliable insertion.
- [ ] Make the panel usable in Standard and Terminal layouts.
- Acceptance: search, pin/unpin, recents, persistence, insertion and layout parity tests.

### 0.1.0-07 — System clipboard and copy/paste
- [ ] Integrate Android ClipboardManager with a keyboard-accessible clipboard UI.
- [ ] Support copy, cut, paste and bounded clipboard history where Android permits.
- [ ] Respect password/restricted fields, privacy, retention and Android clipboard access rules.
- [ ] Keep snippets/macros distinct from actual system clipboard history.
- Acceptance: editor integration tests, restricted-field tests, retention tests and device acceptance.

### 0.1.0-08 — Offline dictionary and word completion
- [ ] Implement an offline lexical dictionary and prefix-completion engine.
- [ ] Add ranking, accept/dismiss behavior, language controls and user dictionary support where feasible.
- [ ] Make suggestions available in Standard and Terminal layouts without confusing them with editor command-chord hints.
- [ ] Keep operation local, fast and memory-bounded.
- Acceptance: dictionary correctness, ranking, latency, memory, privacy and layout parity tests.

### 0.1.0-09 — Settings UX overhaul
- [ ] Audit navigation and reorganize settings into clear subpages.
- [ ] Add previews, coherent controls, smooth transitions and accessibility support.
- [ ] Ensure every control is persisted and connected to actual runtime behavior.
- Acceptance: navigation/persistence tests and end-to-end settings verification.

### 0.1.0-10 — Customization platform
- [ ] Expand customization across themes, fonts, key shapes, colors, sounds, haptics, layouts and layers.
- [ ] Add profile export/import and safe validation/migration.
- [ ] Keep advanced customization discoverable without overwhelming defaults.
- Acceptance: round-trip profile tests, malformed import handling and UI/runtime consistency.

### 0.1.0-11 — Cross-feature integration
- [ ] Verify Standard/Terminal feature parity for mode-line, emoji/Unicode, clipboard and completion.
- [ ] Audit lifecycle transitions, editor privacy, profiles, backup/restore and settings dependencies.
- [ ] Fix cross-feature regressions and stale documentation.
- Acceptance: connected-surface regression suite and device scenarios.

### 0.1.0-12 — QA, performance and release hardening
- [ ] Run host tests, foundation tests, prepared-source checks and full local build.
- [ ] Audit accessibility, privacy, performance, crash behavior, compatibility and upgrade migrations.
- [ ] Keep final APK below 50 MiB.
- [ ] Verify version consistency and set public version to exactly 0.1.0 only when release-ready.
- [ ] Obtain physical-device acceptance; never infer it from a successful build.
- Acceptance: all required tests pass, APK size is below budget, device scenarios pass, release docs are complete.

### 0.1.0-13 — Release preparation
- [ ] Prepare prerelease-style notes with features, fixes, known limitations and upgrade notes.
- [ ] Verify checksums, artifacts, version metadata and repository cleanliness.
- [ ] Do not tag, publish or merge to main without explicit approval.

## Execution rules

- Work only on `0.0.9-suggestions` for the active 0.0.9 development task. Keep `main` and the original `0.0.9` ref untouched.
- Do not wait for GitHub Actions before continuing independent work; inspect completed runs as one verification source.
- Use `bash scripts/test-local.sh` on the user's FreeBSD PC and manual physical-device scenarios for acceptance.
- CI debug APKs are validation artifacts only. Do not tag, publish, merge, or distribute a release without explicit user approval.
- Do not claim tests, builds, CI or device checks passed unless actually performed.
- Keep each task's implementation, tests, docs, settings and persistence connected.
- Checkpoint after meaningful changes in `WORKLOG.md` and `.work/state.json`.
- The public version ceiling remains `0.1.0`; do not create a public version beyond it.
