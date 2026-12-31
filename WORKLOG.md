## 2026-12-30 — Align suggestion-press prepared-source guard

- Investigated Source/JVM run 52778368982. Host foundation/JVM tests passed; prepared-source integration stopped at `suggestion_settings.py` with the generic pressed-slot assertion. The assertion still expected the old two-argument pointer update after the implementation began passing the immutable display snapshot as a third argument.
- Updated the regression guard to verify the current three-argument `update(pointerId, pressedIndex, displaySnapshot)` call.
- New Source/JVM run 52779881167 was observed in progress on commit `5b2792a48a4ad875859714919b418901bfa856d1`; outcome and Android build status are not yet known.
- This only repairs a stale test assertion; it does not prove runtime behavior. FreeBSD local build and physical-device acceptance remain outstanding.

## 2026-12-30 — Harden suggestion press snapshot lifecycle

- Removed duplicate `displayForPointer()` and `slotForPointer()` declarations from `SoulKeysModeLineSuggestionPresses`.
- Fixed `pointer_tracker.py`: a second assignment to `up_replacement` overwrote the earlier callback that captures the immutable suggestion display/slot before `detectAndSendKey()`. The single retained replacement captures the snapshot before dispatch and releases pointer state afterward.
- Added a prepared-source regression guard requiring exactly one release replacement and enforcing snapshot → key dispatch → pointer release ordering.
- Source-only edits are committed on `0.0.9-suggestions`; no FreeBSD local build or physical-device test has been performed. The previous Source/JVM validation predates these edits, so rerun the local gate before installing.

## 2026-12-30 — 0.0.9 contextual suggestions and runtime hardening verified

- **Branch/version:** `0.0.9-suggestions`; source head `cd66b24db62e72efbabdec94299b963acb8e1dbc`; VERSION `0.0.9`; Android versionCode `9000`. `main` and the original `0.0.9` ref remain unchanged at `5fd2d81f2567bb8123345aa227aa77e23124bb39`.
- **Mode-line fidelity:** Restored the `0.0.8.9` live/preview appearance while retaining the current three-button width and hit-target contract. Three fixed logical slots remain equally spaced; empty ones render as dim inactive slots and cannot be tapped. The whole panel still collapses when empty or when the available center lane cannot fit its 96 dp minimum.
- **Geometry parity:** Aligned drawing, touch hit-testing and TalkBack virtual bounds to the same 5 dp horizontal inset plus the component's configured padding. Fixed stale touch targets that had extended 3 dp beyond the drawn button bounds on each side.
- **Suggestion acceptance:** Sentence-ending contexts, including closing quotes/brackets, suppress next-word predictions without breaking previous-word extraction. Candidate snapshots are rechecked before dispatch. Stale/failed candidate selections do not animate as accepted. Manual word history is recorded after the upstream acceptance call; next-word bigrams are learned only after the normal acceptance path succeeds. Contacts-derived candidates are not queried.
- **Input lifecycle:** Guarded editor reads/mutations through `SoulKeysEditorAdapter`; audited all generated editor fragments for unguarded host operations. Key press/release/cancel, modifier sync and mode-line refresh tolerate a detached switcher/view/model. Synthetic Ctrl/Alt command hints release modifiers in a `finally` path even when dispatch throws.
- **Persistence:** Extracted saved mode-line profile migration into a pure helper. Old profiles retain explicit cursor-format/language-order choices; missing fields receive the `line-column` / `globe-code` defaults. Host tests cover explicit legacy values, missing defaults and current-schema preservation.
- **Documentation:** Corrected the plan/changelog to state that contacts are excluded and bigram learning happens after successful acceptance.
- **CI verification:** Source/JVM run [52776225987](https://github.com/soulz3r/soulkeys/actions/runs/52776225987) passed on `cd66b24db62e72efbabdec94299b963acb8e1dbc`. It passed branch/version validation, shell/Python compilation, source-structure validation, host-JVM tests, pinned upstream fetch, source preparation, prepared-source integration, Android SDK setup, debug APK build, APK identity/signature/alignment checks, checksum generation and artifact upload.
- **APK:** `com.soulz3r.soulkeys`, versionName `0.0.9`, versionCode `9000`; SHA-256 `65d4375aa78ac6671ece475ddc0b4b2f0be32bc67475a95ab60b75f72051e764`. Artifact [18252485255](https://github.com/soulz3r/soulkeys/actions/runs/52776225987/artifacts/18252485255), 4,446,904 bytes, expires 2027-01-13. This is a CI debug validation artifact, not a public release.
- **Still required:** No FreeBSD `bash scripts/test-local.sh` run and no physical Realme C71 installation, typing, profile/backup, TalkBack, orientation or other device acceptance has been performed from this connection. Do not mark 0.0.9 accepted until those gates pass.
- **Release state:** No tag, release, merge or publication. The public version remains below the 0.1.0 ceiling.

## 2026-12-30 — Full 0.0.9 runtime hardening checkpoint

- **Branch/version:** Active branch `0.0.9-suggestions`, app `0.0.9`, Android versionCode `9000`. Current source head after the audited changes: `d72fc56c3847888ccb236446251be2ac08cbec3e`.
- **Hot-path persistence:** Added a pure `readStoredPreferences` path and moved live IME status refresh, keyboard geometry, renderer divider lookup and keyboard preview away from the migrating preference reader. Rendering and input-triggered refresh no longer migrate preferences or capture active profiles.
- **Editor-host safety:** Centralized guarded Android `InputConnection` reads and mutations in `SoulKeysEditorAdapter`; updated active generated command templates to use it. Host editor exceptions now fail closed for text reads, selections, commits, deletions, navigation and shortcuts. Added checks against direct unguarded calls in active templates.
- **Input lifecycle:** Guarded the key-release callback against a detached or replaced keyboard view before accessing its keyboard object.
- **Suggestion acceptance/privacy:** Guarded next-word lookups and commits, made batch-edit cleanup best effort, record history only after successful acceptance, and train the personal bigram only after the normal acceptance path. Added sentence-ending suppression, including closing quotes/brackets, with separate previous-word extraction tests.
- **Three fixed inner slots:** Corrected the live renderer, Settings preview and hit geometry so the Suggestions panel always contains three equal fixed positions while any candidate is present. Empty candidates render as dim inactive slots; empty slots and gaps do not accept touches. The whole panel still collapses when all candidates are empty or the center lane cannot fit the 96 dp minimum.
- **Profile migration:** Extracted a pure migration helper. Older saved profiles preserve explicit cursor-format/language-order choices and only receive `line-column` / `globe-code` when those fields are absent. Host tests cover explicit, missing and current-schema values.
- **CI verification:** Source and JVM workflow run [52770752711](https://github.com/soulz3r/soulkeys/actions/runs/52770752711) passed on commit `d72fc56c3847888ccb236446251be2ac08cbec3e`. It passed branch/version checks, shell/Python validation, host-JVM tests, pinned upstream fetch, source preparation, prepared-source integration, Android SDK installation, debug APK build, APK identity/signature/alignment verification, checksum generation and artifact upload.
- **Not performed:** No FreeBSD local `bash scripts/test-local.sh` run from this connection and no physical Android install, typing, TalkBack, orientation or settings round-trip acceptance. CI is not a substitute for those checks.
- **Release state:** No tag, release, merge or publication. `main` and the original `0.0.9` ref remain unchanged at `5fd2d81f2567bb8123345aa227aa77e23124bb39`.

## 2026-12-30 — Fix validation guard syntax

- The prepared-source run caught a missing closing parenthesis in the newly added active-marker assertion. Corrected the Python syntax; runtime code is unchanged by this fix.

## 2026-12-30 — Guard active marker drawing bounds

- Restored 0.0.8.9 insets can leave a very narrow active segment when custom component padding is large. The active marker now clamps its width and draws only when both width and height are positive.
- Added a prepared-source assertion for the guard. This is defensive rendering hardening; actual device crash confirmation remains unavailable without device-side diagnostics.

## 2026-12-30 — Keep persistence out of mode-line rendering

- The renderer's right-divider lookup called `SoulKeysModeLinePreferenceReader.fromPreferences()`. That reader may migrate settings and capture a profile, which writes SharedPreferences. The lookup runs from the draw path, including redraws caused by key presses.
- Replaced it with the equivalent pure configuration parsing from the stored section/legacy keys. This preserves the component visibility/order calculation but prevents migration and profile writes while drawing.
- Added a prepared-source regression guard forbidding preference migration in the renderer's right-panel lookup.
- This is a code-path hardening change based on inspection; it has not yet been reproduced on the user's phone. Physical-device verification remains necessary.

## 2026-12-30 — Align renderer cursor-format source guard

- The next prepared-source run passed foundation/JVM but caught a second stale guard that still expected the renderer to default to `column-only`.
- Updated it to require the restored `line-column` default. Optional `column-only` formatting remains available as a user-selected setting.
- This updates validation only; no additional runtime behavior changed. Device and FreeBSD tests remain pending.

## 2026-12-30 — Align prepared-source guard with appearance migration

- The latest workflow passed the host-JVM suite, then found the prepared-source guard still hard-coded `CONFIG_VERSION = 4` after the appearance restoration migration advanced it to 5.
- Updated only that guard to expect config version 5; the cursor-readout and alignment checks remain in place.
- No runtime behavior changed in this correction. FreeBSD and physical-device acceptance remain pending.

## 2026-12-30 — Preserve current narrow-screen mode-line geometry

- The first visual restoration changed component width metrics that are part of the current suggestion-strip hit-target contract. Host-JVM tests caught a globe target below 44 dp and then wider-than-contract side panels.
- Kept the restored 0.0.8.9 renderer/preview appearance, but restored the established 0.0.9 component width table. The globe retains its required 44 dp minimum/preferred width; the Suggestions panel retains 96 dp minimum and 168 dp preferred width.
- This isolates the visual restoration from the current 3-button responsive geometry. The prior layout tests remain authoritative: narrow suggestion lane + globe target, plus compact 106 dp / 104 dp side panels.
- Validation of the updated head is pending. No non-mode-line product behavior was changed.

## 2026-12-30 — Restore 0.0.8.9 mode-line appearance

- User requested the mode-line visual presentation from `0.0.8.9` on `0.0.9-suggestions`, without changing other feature behavior.
- Restored the live segment renderer and Settings preview to the `0.0.8.9` insets, text bounds, component scale, centered labels, active markers, separator geometry, globe size/placement and full `Ln · Col` cursor readout.
- Restored the earlier preferred/minimum widths for existing components. The new three-button Suggestions panel retains its 96 dp minimum and 168 dp preferred width, and its current hit geometry, animation, accessibility and collapse logic remain unchanged.
- Restored `line-column` as the cursor-format default for preset application and Settings, with config migration version 5 to correct existing `0.0.9` installs. Restored `globe-code` (globe + code) as the default language-control arrangement.
- Changed only mode-line rendering, preview, component sizing, cursor-format migration/defaults, the related prepared-source assertions, and this work-log entry. No suggestions engine, command routing, IME input, key appearance, settings navigation, app version, tag, release, or `main` changes.
- The first Source/JVM run caught one stale host test that still expected migration version 4; the test now expects version 5 and names the restored cursor-readout migration. The optional `column-only` formatter remains covered as an available user-selected style.
- Validation is pending on this final branch head. No FreeBSD local gate or physical Realme C71 acceptance has been run in this checkpoint.

# SoulKeys Work Log

## 2026-12-30 — Final Source/JVM and APK gate passed

- Final code head: `34550e4edb15d65363f0bafb79d845cfe8947585` on `0.0.9-suggestions`. VERSION `0.0.9`, Android versionCode `9000`.
- GitHub Actions Source and JVM validation: PASS, run [52752926095](https://github.com/soulz3r/soulkeys/actions/runs/52752926095). Passed branch/version, shell syntax, Python compilation, source-preparation structure, host-JVM regression tests, pinned upstream fetch, disposable source preparation, prepared-source integration, Android SDK setup, debug APK build, APK identity/signature/alignment verification, checksum generation and artifact upload.
- APK identity: `com.soulz3r.soulkeys`, versionName `0.0.9`, versionCode `9000`. APK SHA-256: `20a629e4c6d37b16387a2f54911f15d15dbabb60f2b40713b30a08fc3ae46ab3`.
- Installable debug artifact: [Actions artifact 18241762069](https://github.com/soulz3r/soulkeys/actions/runs/52752926095/artifacts/18241762069), containing `soulkeys-0.0.9.apk` and `SHA256SUMS`; expires 2027-01-13.
- Appearance audit remains at 160 lines, does not call `removeAllViews()`, and only requires visible title + controls. Direct editor builders are routed through `SettingsActivity.renderPage`; no duplicate Key classes / Individual keys page-builder calls remain in `SoulKeysSettingsAppearancePages`.
- No FreeBSD `bash scripts/test-local.sh` run was possible from this environment. No physical Realme C71 install, UI, TalkBack, or orientation/device acceptance was performed. Use the device checklist below before treating this as accepted.
- No merge, tag or release was created. `main` and plain `0.0.9` remain unchanged at `5fd2d81f2567bb8123345aa227aa77e23124bb39`.

## 2026-12-30 — Scope the duplicate-route check to editor builders

- Narrowed the Appearance validator so it rejects only duplicate calls to `buildKeyClassEditor(root)` or `buildIndividualKeyEditor(root)` from `SoulKeysSettingsAppearancePages`.
- Other legitimate helper usage in that class, such as applying Appearance presets or opening color dialogs, remains valid. The direct editor routes stay exclusively in `SoulKeysSettingsActivity.renderPage`.
- The latest prepared-source run passed through the suggestion animation contract and stopped only on this overly broad duplicate-route check.

## 2026-12-30 — Accept-animation contract correction

- Corrected the prepared-source animation contract to match the actual `final int slot` method signature and assert progress forwarding as separate tokens instead of relying on fragile multiline string matching.
- The animation is implemented in the injected IME pipeline with a 150 ms duration, live renderer progress fields, and cancellation/reset on session cleanup.

## 2026-12-30 — Direct Appearance route contract

- Adjusted the remaining page-ID assertions to check that the overview cards still reference each editor ID while `SettingsActivity` owns the `.equals(page)` routing. The overview no longer needs dead duplicate route branches.
- This keeps the direct-page navigation contract testable without restoring the broken duplicate builder path.

## 2026-12-30 — Appearance routing validator alignment

- Updated both prepared-source validators that still expected `SoulKeysSettingsAppearancePages` to instantiate key-style editors. They now assert that `SoulKeysSettingsActivity.renderPage` dispatches class and individual pages to the direct host and that the overview has no duplicate editor construction.
- Adjusted the emulator smoke test so preview presence/content is warning-only. It now fails on missing editor titles or core controls, not on an absent preview description.
- The most recent Source/JVM workflow failed in prepared-source integration solely on the stale routing assertion; rerun against this branch tip after the validator updates.
- Physical-device checks and the FreeBSD local test remain unperformed.

## 2026-12-30 — Prepared-source matcher escape correction

- Corrected the animation progress matcher to interpret the wrapped Java assignment as a newline in the Python check. This does not loosen the source contract.
- The narrow-lane test now compares the Suggestions panel against the actual section gap, not its internal component gap.
- The Source/JVM workflow for this updated head is the final validation gate currently in progress; no local FreeBSD or physical-device run has occurred.

## 2026-12-30 — Narrow-lane assertion correction

- Follow-up to `5252b5b`: the first JVM run reached the new narrow-lane assertion and showed that the test compared against the suggestion component's internal item gap rather than the actual center-to-right section gap. The test now uses the layout's section gap.
- Updated the prepared-source animation check to match the wrapped assignment in the Java template. The earlier run stopped in host-JVM tests before prepared-source validation; this aligns the check without weakening its requirement.
- No FreeBSD local build or physical-device test was performed.

## 2026-12-30 — Narrow layout, acceptance feedback and validation follow-up

- Branch: `0.0.9-suggestions`; starting head: `3e0be43751f1548210c5faad5408f9bf92b27cac`. VERSION remains `0.0.9`; Android versionCode remains `9000`.
- Kept the Appearance audit within the 160-line source-module cap and aligned the prepared-source assertion with its `Appearance editor controls OK` diagnostic. The audit requires the page title and at least one visible control, not preview dimensions.
- Fixed suggestion layout budgeting to measure the actual left/right side groups when the center contains Suggestions. The old symmetric reservation could suppress a 96 dp panel despite the real lane fitting it. The globe now reserves a 44 dp minimum/preferred hit width; the Suggestions strip collapses when its 96 dp panel no longer fits.
- Added JVM regressions for a narrow asymmetric layout that still fits the strip and for deterministic collapse while retaining a tappable globe. Added privacy/source checks for contacts exclusion and sentence-boundary regression coverage.
- Completed the existing 150 ms accepted-slot feedback path: candidate acceptance starts a short inset/opacity animation, the live renderer receives per-frame progress, and input-session cleanup cancels/resets it. Settings preview remains static.
- TalkBack virtual buttons for populated suggestion slots were added at the preceding head `caea8e0`; their separate virtual nodes and word/command descriptions are retained. This has source-level checks, not physical TalkBack verification.
- Remaining deferred polish: broader low-contrast shape/style combinations and a more capable prediction-ranking model. Current ranking remains the pinned dictionary/bigram search with frequency, length and lexical ordering. Contacts remain excluded; personal dictionary/bigram learning remains opt-in.
- The previous Source/JVM run on `3e0be43` failed because the audit file was 161 lines against a 160-line cap. This commit corrects that one-line excess and the test's expected audit log marker; rerun validation on this commit.
- Not performed: no FreeBSD `bash scripts/test-local.sh` run and no physical-device acceptance on the Realme C71. See the device checklist below; do not treat CI as device acceptance.

### Remaining device acceptance checklist

- Open Key classes and Individual keys; verify neither page is replaced by an audit diagnostic.
- Change a key-class style and confirm the live keyboard updates without an IME restart.
- Apply an individual-key override and confirm only that key changes.
- Exercise suggestions while typing, after sentence punctuation, in command-hint and word modes, with Suggestions disabled, in password/restricted fields, and with a stale slot tap.
- Check portrait, landscape, high-density scaling and 180% mode-line row height.
- Switch named profiles and verify mode-line suggestion and key-style settings survive backup/restore.
- Verify TalkBack exposes each populated suggestion as its own action and describes command-vs-word acceptance accurately.

## 2026-12-30 — Appearance editor audit correction

- Branch: `0.0.9-suggestions`; starting head: `4c95f65a3e8b20d8c84c69ca42adf9c7e95d8912`. VERSION remains `0.0.9`; Android versionCode remains `9000`.
- Changed the key-class and individual-key layout audit so the exact page title and at least one visible control are the required page contract. Preview count and dimensions, root dimensions, and scroll viewport dimensions are diagnostics only.
- When optional previews are absent or still have zero bounds, the audit retries after a second layout pass, then adds a non-destructive `Preview unavailable` banner. Existing controls are never removed. Existing builder-level preview warnings are recognized to avoid duplicate banners. A zero-control/title failure also retains the current page and offers Retry through `host.renderPage(page)`.
- Removed duplicate editor construction from `SoulKeysSettingsAppearancePages.buildAppearanceDetail`; `SoulKeysSettingsActivity.renderPage` remains the only builder route, and `SoulKeysSettingsDirectPageHost.show` remains the display host.
- Updated the emulator smoke script to require actual editor controls while reporting missing previews as warnings.
- Source/JVM validation is pending for this correction. The FreeBSD local gate and physical-device acceptance have not been run.

## Current checkpoint — 2026-12-30: 0.0.9 suggestions

- Active branch: `0.0.9-suggestions`, isolated from both `main` and the original `0.0.9` ref.
- App version: `0.0.9`; Android versionCode: `9000`; APK name: `soulkeys-0.0.9.apk`.
- Latest published pre-release: `v0.0.8.9`; 0.0.9 remains development-only.
- Implementation: three fixed center suggestion slots; pinned Hacker's Keyboard word and bigram candidate engine; contextual command hints; source selector; privacy gates; stale-snapshot protection; guarded next-word commit and bigram learning; shared live/preview button renderer; dedicated source/style controls; custom colors; profile and backup/restore persistence; reset preserving named profiles.
- Regression coverage: pure-Java slot/hit/snapshot tests plus prepared-source checks for prediction, touch dispatch, rendering, Settings, reset, profile and backup wiring.
- CI history: source-validation exposed two repository structure limits (prepared-layout module over 500 lines; shared Settings controls over 420 lines). The checks and reset behavior have been split into `suggestion_settings.py` and `SoulKeysSettingsModeLineReset.java`. The latest source-validation run for the current head still needs confirmation.
- Not performed: no FreeBSD local test/build, no APK generation on the user's PC, and no physical Android device acceptance. These remain explicit gates.
- Next: verify the current source-validation result; then run `bash scripts/test-local.sh` on FreeBSD and test the candidate on the Realme C71. No tag, release or merge to `main`.

---
## Current checkpoint

- State: updated release candidate prepared, pending workflow installation, local and physical-device acceptance
- Authorized branch: `0.0.8.8`
- Latest published pre-release: `0.0.8.6`
- Branch VERSION: `0.0.8.8` (candidate, not released)
- Android versionCode: `8008`
- Public version ceiling: `0.1.0`
- Current task: `0.0.8.8` release acceptance
- Implementation status: section-based mode-line layout, minimal Neovim default, enabled muted whole-row border (1 dp / 65% opacity / 6 dp radius), per-component and Off options, component tuning, right-panel controls, pinned responsive Settings previews, profile/backup persistence, migration and release checklist are committed. Release workflow is prepared on the feature branch and requires a workflow-only PR to `main`.
- Verification status: source-level consistency checks were performed, but no local FreeBSD build or physical-device acceptance has been performed. Tag `v0.0.8.8` was pushed prematurely to the pre-border-update commit; no GitHub Release exists because the workflow was absent from the default branch. The tag must be replaced only after all release gates pass.
- Next action: merge the workflow-only PR to `main`, pull the updated `0.0.8.8` branch, pass `./scripts/test-local.sh`, test the candidate APK on the Realme C71, verify signing secrets, then replace the premature tag and trigger the prerelease. Begin keyboard customization on `0.0.8.9` only after publication.

## 2026-12-28 — 0.0.8.8 release-candidate preparation

- Added release identity and acceptance files for version 0.0.8.8 / versionCode 8008, plus the signed tag-triggered prerelease workflow.
- Removed the stale CI workaround that treated the tracked 0.0.8.8 branch as version 0.0.8.7.
- Added the muted enabled whole-row border default (1 dp, 65% opacity, muted palette color) and an independent 6 dp border-radius setting. Updated live rendering, pinned preview, preset application, one-time migration for old borderless defaults, profiles, backup/restore, and host regression coverage.
- Updated prepared-source assertions and release documentation for the bordered default, separate radius, default-branch workflow PR, premature tag recovery and signing-secret checks.
- Tag `v0.0.8.8` exists but points to the pre-border-update commit. GitHub has no Release for it because the workflow is missing from `main`. A workflow-only PR to `main` is the required infrastructure fix.
- Workflow-only PR #13 is open: https://github.com/soulz3r/soulkeys/pull/13. It adds the missing release workflow to `main` without merging feature code.
- Added migration for legacy named profiles that predate the border-scope field: non-custom profiles adopt the muted default, while custom profiles that had no border scope remain borderless.
- Release remains blocked on merging PR #13, local FreeBSD automated build, physical-device acceptance and confirmation of the existing signing secrets. No APK was built in this session.

## 2026-12-28 — Mode-line border and panel refinement

- Added a single full-row outline that spans the visible mode-line components, with row / per-component / off modes, adjustable width, opacity, inset and color.
- Added per-component label, text scale, horizontal inset, color and weight options.
- Added Right-panel spacing and edge inset, cursor formats, language control modes, globe scale and divider.
- Updated the live preview, keyboard layout, named mode-line profile snapshots, settings backup/restore and prepared-source assertions.
- Verification remains pending on the user's FreeBSD build host and physical Android device; no APK, tag, release or merge to `main`.

## 2026-12-28 12:14 +06:00 — returned to 0.0.8.7

- **User direction:** Stop using the separate `0.1.0-development` branch and return to `0.0.8.7`, continuing the 0.1.0 product roadmap.
- **Branch verification:** `0.0.8.7` exists at `669d14dbea1a50c47bb5e65d9ba286eba0638164`. `0.1.0-development` remains at `76afdee43e05779c9fa84a78505615e922267128`. `main` remains at `7641aefebc71881cd62c062c72cb4204a2c575f1`.
- **Changes:** Replaced the placeholder `WORKPLAN.md` on `0.0.8.7` with the full 13-step 0.1.0 roadmap. Updated `.work/state.json` to authorize `0.0.8.7` and resume task `0.1.0-01`.
- **Branch handling:** No merge, deletion, tag, release or change to `main`. The separate `0.1.0-development` branch is left untouched and is no longer the active work branch.
- **Verification:** Read the current workplan, worklog, state, continuation guide, agent instructions and 0.0.8.7 milestone plan from the selected branch before updating. The 0.0.8.7 branch still has public version `0.0.8.7`.
- **Tests/build/device:** No local test, build, APK generation or physical-device test was performed in this branch-switch checkpoint.
- **12-hour target:** The original target end remains 12:25:44 +06:00. The current time is close to that deadline; this does not imply a continuous background process was running.
- **Next:** Continue the baseline audit and roadmap implementation on `0.0.8.7`.

## Verified starting point

- The 0.0.8.7 branch contains the mode-line implementation documented in `docs/0.0.8.7-PLAN.md`.
- The project uses a custom Android source-preparation/build pipeline rather than a conventional Gradle project.
- Do not edit disposable fetched upstream source or generated build output instead of the SoulKeys-owned preparation/overlay sources.
- Keep local PC builds and real-phone testing as the acceptance loop.

## Rules

- Never record an unrun test as passed.
- Never infer physical-device acceptance from a successful build.
- Do not wait for GitHub Actions before continuing independent work.
- Do not generate or provide APKs unless explicitly requested.
- Keep `main` untouched unless the user explicitly authorizes a merge or release operation.

## 2026-12-28 — 0.0.8.8 mode-line interaction checkpoint

- **User direction:** Continue development on branch 0.0.8.8; do not use main, merge or publish a release.
- **Branch:** All implementation changes in this checkpoint are on 0.0.8.8, based on the existing 0.0.8.7 development baseline. The tracked public VERSION remains 0.0.8.7; CI uses an ephemeral 0.0.8.8 build version.
- **Globe behavior:** Tap opens the SoulKeys mode-line settings page. Long-press opens Android's keyboard picker. The globe remains drawn and hit-testable when its optional language label is hidden. Press timing is captured on the real keyboard press callback and cleared on cancellation and input lifecycle transitions.
- **Hit testing:** Suggestion chips reserve the globe region. Globe, suggestion and component action coordinates include the keyboard view's left padding to match canvas drawing.
- **Action architecture:** Added stable component action IDs, per-component tap-action settings, visible tappable pills, runtime dispatch, and reusable action lookup. Actions persist in named profiles and settings backups. Only actions with actual runtime destinations are exposed; the character-panel action remains deferred until a runtime panel exists.
- **Regression coverage:** Added host-JVM tests for action defaults/overrides, reserved components, malformed mappings, action-table resolution and bounded hit targets. Prepared-source checks verify action dispatch, press timing, globe visibility/hit testing, persistence and real action destinations.
- **CI verification:** GitHub Source/JVM workflow run 52244581895 passed on source commit 7d3e531c128e26c554f0136dc8974e498ac49b25, including source validation, host-JVM tests, prepared-source integration, debug APK compilation, APK verification and checksum generation.
- **Not yet verified:** Local FreeBSD build and physical-device interaction, profile/backup round-trip on device, and TalkBack behavior. CI success does not replace those checks.
- **Release state:** No 0.0.8.8 release/tag was created. No changes to main.
- **Next:** Pull 0.0.8.8 on the user's PC, run the local build gate with the ephemeral version override, then test globe tap/hold, suggestion-chip isolation, custom actions, profiles/backup and accessibility on the real phone.

## 2026-12-28 — individual-key mode-line and real row geometry

- **User direction:** The mode-line must be a real row of individual tappable keys, match normal key height by default, grow when configured, and use genuinely distinct animated design presets.
- **Component-key architecture:** The seventh row uses fourteen independent Android key objects and distinct component keycodes. Rendering, pressed state, labels, action dispatch and accessibility hints are attached to each real key. The old single-wide-key/x-coordinate overlay approach is no longer the interaction architecture.
- **Actual row placement:** Moved the generated mode-line row to the bottom of Compact Terminal, full Terminal, Standard QWERTY, Terminal symbols, Standard symbols, and function-layer resources. Each layout now preserves its own normal keyboard rows and appends the mode-line as the seventh/last row.
- **Height behavior:** The 100% baseline is the normal keyboard row height. The user-controlled scale supports 100–180%. The row-height setting rebuilds the keyboard; the keyboard model recalculates its total measured height so larger keycaps are not clipped. The mode-line's touch geometry is invalidated only when component key geometry changes.
- **Full Terminal parity:** Added `kbd_full_seventh.xml` and switched full Terminal mode to that resource. Prepared-source checks require the full Terminal base/variant pair and fourteen-key bottom row.
- **Preset gallery:** The 27-preset catalogue uses different component arrangements, palettes, shapes, surfaces, typefaces, dimensions and animations. Preset cards display miniature independent keycaps and descriptive names; the live preview row baseline was increased to reflect real keycap height.
- **Action system:** Component tap actions are configurable and dispatched by component keycode. Globe tap/hold and completion-chip execution keep dedicated handlers. Per-key accessibility hints describe the actual action.
- **Validation structure:** Split mode-line visual/preset checks into `scripts/prepared_layout_checks/mode_line_assets.py`; the general layout check is now within the repository's module size limit. The prepared-layout runner and repository structure guard both require the new module.
- **CI:** Source/JVM workflow run `52257071081` completed successfully on commit `99f67bd58b63b77e313b29aa6579c7c3833d44f0`. It passed source validation, host-JVM tests, prepared-source integration, Android debug APK compilation, APK verification, checksum generation and artifact upload.
- **Branch/version:** Active branch `0.0.8.8`; tracked `VERSION` remains `0.0.8.7` and CI uses an ephemeral `0.0.8.8` build version. `main` remains at `7641aefebc71881cd62c062c72cb4204a2c575f1`. No tag or release was created.
- **Not yet verified:** Local FreeBSD build and real-phone acceptance, including keypress hit behavior at multiple row heights, profile/backup round-trip, animation smoothness, restricted fields and TalkBack. CI success does not replace device acceptance.
- **Next:** Pull the current `.8.8` branch on the user's PC, run the local build gate with the temporary version file, then test the actual bottom-row keys at 100%, 120%, 150% and 180%, all layouts, custom actions, presets and accessibility.


## 2026-12-28 — section-based mode-line implementation checkpoint

- **User direction:** Finish the actual Left / Center / Right mode-line architecture on `0.0.8.8`; do not stop after adding the section data model.
- **Live configuration:** Added a canonical `fromPreferences` loader. The IME status snapshot and Android keyboard geometry now both load the persisted section model, while legacy flat settings remain readable for migration.
- **Layout engine:** Added a section-aware layout policy that anchors Left and Right to the row edges, centers the Center group around the real midpoint, collapses empty sections, preserves the pinned Language control and trims temporary Center context before persistent edge controls. Removed priority-based component placement from the component identity and prepared renderer.
- **Settings:** Replaced the flat global component list with distinct Left, Center and Right editors. Components can be reordered within their region or moved explicitly to another region; visibility and per-component tap-action controls remain available.
- **Default:** Made Neovim the clean default: monospaced, square, flat, no animation, zero component gap. Mode and conditional Status stay on the left, contextual Prefix/Search/Selection/Suggestions are enabled but appear only when populated, and Position plus the pinned globe stay on the right. Advanced presets remain available separately.
- **Migration and persistence:** Added one-time section migration, preserved custom layouts, synchronized the legacy flattened order with semantic regions, and included the section keys/version in settings backup. Updated profile defaults and migration for untouched legacy Neovim/Phosphor profiles.
- **Preview:** Changed the live default preview to remain idle/minimal rather than showing fabricated search, selection and completion activity. Advanced preset cards may still use illustrative context.
- **Regression coverage:** Updated tests for section ordering, true group centering, empty-center collapse, default visibility, pinned Language and visible component actions. Updated prepared-source guards for section rendering, component-key creation, actions, globe press/hold and profile/backup persistence.
- **Documentation:** Updated `CHANGELOG.md`, `ROADMAP.md` and `WORKPLAN.md` to describe the section-based implementation and its acceptance requirements.
- **Branch/version:** Changes are on `0.0.8.8`; tracked `VERSION` is `0.0.8.8` for development. The latest published pre-release remains `v0.0.8.6`. No tag, release, APK build or merge to `main` was performed.
- **Not verified:** No source/JVM test suite, prepared-source checks, FreeBSD build or physical-device acceptance was run for these changes. The source checks may still reveal corrections; the feature must not be marked complete until local verification and device testing pass.


## 2026-12-28 — settings subpages, pinned previews and responsive controls

- **Navigation:** Broke the mode-line editor into an overview plus dedicated Presets, Section layout, Components, Appearance & geometry, and Motion & effects pages. Back navigation returns to the Mode line overview; settings actions remain on the current subpage where appropriate.
- **Pinned previews:** Added a dedicated preview container above the persistent settings ScrollView. Mode-line, keyboard appearance, motion and character-preview style pages move their preview into this container, while the settings controls scroll independently. The page cache stores and restores each page's preview view.
- **Responsive layout:** Typography scales using current display metrics, while layout dimensions and touch targets continue to use Android density-independent pixels. Long option tiles and palette labels wrap, their height is content-driven, and shared settings columns/cards no longer clip children. Character-preview sizing and palette controls use the same responsive text scale.
- **Regression checks:** Updated prepared-source checks to assert the focused mode-line routes, pinned-preview lifecycle, responsive text sizing and wrapping rather than expecting the former one-page editor.
- **Not verified:** GitHub source updates are committed on `0.0.8.8`, but these prepared checks have not been executed, and no local host tests, FreeBSD build or physical-device test has been run. Preview positioning, caching, narrow-screen wrapping and touch-target behavior still require the local build and phone acceptance loop.


## 2026-12-29 — 0.0.8.9 whole-keyboard customization audit started

- User requested an end-to-end project pass: each customization must match the real Android keyboard, including actual key sizes, popup geometry, all edge cases and complete testing.
- Confirmed branch `0.0.8.9`, tracked VERSION `0.0.8.9`, current branch HEAD before audit `2e5d329680085a6c07a6f142b78e84e85dd30b16`. No main/release/tag operations are authorized.
- Corrected stale project workplan/state that still described `0.0.8.8` as active. Added an ordered checklist from source-of-truth through runtime geometry, press states, popup placement, preview parity, persistence, integration, tests and device acceptance.
- Initial source trace: `scripts/prepare_source/keyboard_popup_preview.py` injects the real character popup sizing/positioning into the prepared `LatinKeyboardBaseView`; keycap drawing and per-key press effects are injected by `keyboard_key_rendering.py`, `keyboard_appearance.py` and the motion templates.
- Confirmed source-level defect candidate: automatic popup width currently takes `max(mPreviewText.getMeasuredWidth(), key.width + horizontal text padding)`. This couples the popup surface width to the physical pressed key width, even though the popup is a separately customizable text surface. It can make the popup surface as wide as or wider than a wide physical key before custom padding/border is considered. Fix and add regression coverage before assessing further popup edge cases.
- Verification status at checkpoint: repository/source inspection only. No local FreeBSD build, Android build, full test suite or physical-device test has been run for this audit. Continue to record exact test outcomes and do not claim device acceptance.


## 2026-12-31 — Release signing identity hardening

- Confirmed the published `v0.0.8.9` release workflow run `52702669243` completed successfully, including **Import persistent release signing key** and **Build signed release APK**.
- Root cause in the normal PC build path: `build.sh` defaulted to `soulkeys-debug.jks` and automatically generated a new debug key when that file was missing. That signature differs from the persistent release identity and can make Android reject an in-place update.
- On authorized branch `0.0.9-suggestions`, changed the default to `$ANDROID_HOME/keystores/soulkeys-release.jks`; the existing keystore, alias and passwords are now required and validated before compilation. Removed automatic key generation entirely.
- Added `scripts/test-signing-policy.sh` and wired it into the local gate, source/JVM validation and the 0.0.9 CI build workflow.
- Signing-fix commit: `bafaf96e0fac161aba29c2a92685326a88a1a0eb`. Source/JVM run `52964278855` and CI test APK run `52964278826` both passed. The uploaded artifact is signed by the separate CI-only test key and must not be used to update a release-signed installation.
- Prepared `.github/workflows/release-0.0.9.yml` and `docs/releases/0.0.9.md`. The release job imports the existing protected key, runs the full build gate, compares the new certificate SHA-256 with the published `v0.0.8.9` APK, and refuses to publish on mismatch. Updated `RELEASING.md` with the exact candidate identity and procedure.
- Renamed CI artifacts to make the test-signing identity explicit. Latest branch checkpoint: `b3dae6c7b3ec912ed337ee5a58703497f6e48699`.
- No local FreeBSD `scripts/test-local.sh` build or physical-device acceptance was run from this session. The `v0.0.9` tag does not exist and no release has been published. Do not claim installation is fixed until the release-signed candidate is installed successfully.
- `main` and the original `0.0.9` branch were not targeted by any write operation.


## 2026-12-31 — Local signing prompt usability correction

- User ran the updated FreeBSD local gate and it stopped at preflight with `SOULKEYS_KEYSTORE_PASSWORD is required`. This was not a certificate mismatch; the existing keystore file was found, but the local shell had not exported the password variables.
- Corrected `build.sh` on `0.0.9-suggestions` to securely prompt through `/dev/tty` for the keystore password and key password when they are not already provided through environment variables. Input is silent (not echoed), not stored in source or command history, and the prompts are skipped in CI/non-interactive runs where protected environment variables are supplied.
- Removed the redundant local `RELEASING.md` instructions that required users to pre-export passwords, and added signing-policy regression assertions for hidden terminal prompts.
- Fix commit: `a510b5d0d44d98a6524ba2101d3c4e637267ea72`.
- Next: user must fast-forward this one additional commit, then rerun `./scripts/test-local.sh`. The build will prompt for both existing credentials. If keystore or alias validation fails after password entry, investigate the actual keystore/password pair; do not generate a replacement.
- Local FreeBSD run after this correction and physical-device installation remain pending. No tag or release was created.


## 2026-12-31 — 0.0.9 signed install candidate published

- User reported that downloading the published GitHub release still produced Android's “package appears invalid” message. Checked GitHub Releases and confirmed the only published release at that point was still `v0.0.8.9`; no `v0.0.9` release/tag existed. Thus the downloaded “latest” APK was still the same 0.0.8.9 package.
- Built and published a fresh release candidate from authorized branch `0.0.9-suggestions`: GitHub pre-release `v0.0.9-rc.1`, URL https://github.com/soulz3r/soulkeys/releases/tag/v0.0.9-rc.1.
- Release workflow run `52972575915` completed successfully. It passed the full test-local gate, imported the existing persistent release keystore, built `soulkeys-0.0.9.apk`, verified its APK signature, 16 KB ZIP alignment, package identity, version metadata, generated SHA256SUMS and uploaded both assets.
- Candidate identity: package `com.soulz3r.soulkeys`, versionName `0.0.9`, versionCode `9000`; APK SHA-256 `51248ce210a62a59893505767af80466c81601b32338711793224847ac68a346`.
- Crucial diagnostic: candidate signer SHA-256 `5c7e793491dad844c6bcadd5f99f07fd2891fa3a9a5225c29f89bc250522eb27` matches the last known-good `v0.0.8.7` APK. The published `v0.0.8.9` APK has the same signer fingerprint. Therefore signing-certificate mismatch is **not** the reason the user saw the generic install error.
- Candidate versionCode 9000 is higher than the published 0.0.8.9 versionCode 8009. The new candidate is a fresh release build, not the old 0.0.8.9 artifact and not the CI-only test-signed APK.
- Source/JVM run `52972575701` and CI test APK run `52972575700` also passed on candidate source commit `9e9fd4e26eb1c09b25f73e2897b02777999c2897`.
- **Still unverified:** manual installation of `v0.0.9-rc.1` on the Realme C71. No ADB session was used. Do not claim the install problem is fixed until the phone accepts this exact candidate.
- `main` and the original `0.0.9` ref remain untouched.
