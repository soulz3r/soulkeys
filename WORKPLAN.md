# SoulKeys 0.1.0 Roadmap

## Active development target

- Repository: `soulz3r/soulkeys`
- Authorized working branch: `0.0.8.8` (created from `0.0.8.7`)
- Tracked VERSION on this branch: `0.0.8.8` (development, not released)
- Latest published pre-release: `v0.0.8.6`
- Public version ceiling: `0.1.0`
- The prior `0.1.0-development` branch is inactive and must not be used unless the user explicitly changes direction again.
- Do not modify or merge to `main`.
- This is an internal development roadmap toward one stable public `0.1.0` release. Milestones do not require public version bumps.

Development currently proceeds on `0.0.8.8`, created from `0.0.8.7`, following the user's latest direction. `0.0.8.7` remains the baseline/release candidate branch; `main` is untouched. The separate `0.1.0-development` branch remains inactive and untouched.

## Product goal

Deliver a complete, polished Android keyboard with a powerful editor-inspired mode-line, excellent Standard QWERTY, useful emoji/Unicode and clipboard systems, offline dictionary and word completion, a polished Settings experience, and deep customization. Standard and Terminal layouts should have feature parity wherever the feature makes sense.

Quality is measured by working behavior, reliability, accessibility, privacy, test coverage, performance, and user acceptance. Do not inflate code volume to reach an arbitrary line count.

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

- Work on `0.0.8.8` only unless the user explicitly authorizes another branch.
- Do not wait for GitHub Actions before continuing independent work.
- Use the local PC build/test workflow and the user's physical phone for device acceptance.
- Do not build or provide APKs unless explicitly requested.
- Do not claim tests, builds, CI or device checks passed unless actually performed.
- Keep each task's implementation, tests, docs, settings and persistence connected.
- Checkpoint after meaningful changes in `WORKLOG.md` and `.work/state.json`.
- The requested 12-hour target cannot override platform session limits or guarantee an uninterrupted background loop.
