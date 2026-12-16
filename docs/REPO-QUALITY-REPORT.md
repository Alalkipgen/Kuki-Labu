# Repo quality report (2026-12)

This report closes the production audit (`docs/AUDIT.md`, Step 3). It
rates the repo, explains what holds it back from a senior-level
standard, and gives a plan. It draws on four sources: a read of every
Kotlin, resource, build, tool and workflow file; the audit's findings
tables (IDs such as `R2` or `W1` refer to rows there); local Gradle
runs (lint, unit tests, builds); and the CI history. Numbers are taken
from `main` on 2026-12-17, after #149 and #151.

## 1. Summary

Kuki-Labu is ready for a v1.0 offline release. The code is small for
what it does: 26 k lines of Kotlin, layered the way
`docs/ARCHITECTURE.md` describes. For a one-person project, its tests
and release rules are unusually careful. The audit found **no P0**
(crash at start, data loss, security hole). All **8 P1s** (wrong
behaviour a user meets) are fixed, and so are **14 of the 15 P2s**.
Each fix came with a test. The last P2 (T1) waits on an owner
decision.

What is left is mostly **consistency** rather than correctness:

1. Use one pattern for screen state.
2. Move user text out of data and domain code.
3. Split the few very large files.
4. Make the doc set lighter and current.
5. Make CI quieter: one run per push, and a guard against emulator
   flakes.

None of these blocks a release. Together they decide how cheap the
next year of changes will be.

| Area | Grade | Why |
| --- | --- | --- |
| Architecture | A− | Clear `ui` → `HymnRepository` / `SettingsStore` → Room / DataStore layering; manual DI a reader can follow; layer rules now checked in CI. Screen state is held three different ways (§4) |
| Data and storage | A | Rebuildable book data and user data in separate databases; strict `user.db` migrations against exported schemas; pack import in one transaction; settings file and write path now fail safe (W1, W2, B1) |
| Security | A | One exported activity, no cleartext traffic, FileProvider not exported. The updater checks HTTPS host on every hop, size, SHA-256, package, versionCode and signer (U3). CI token is now read-only (F1) |
| UI correctness | A− | 8 P1s fixed (A1, L1, V1, R1, R2, R17, G16, W1). Two screenshot tours at fs 1.0 and 2.0 pass. State lost on rotation or process death remains (V7, R15, G9, Q3) |
| Accessibility | B+ | Slider values, labels and 48 dp custom controls fixed (C1, C2, K2, V6, G4). Several controls are drawn under 48 dp and rely on Compose's touch-target padding (C5, Q4, R9, G14). R13 needs a TalkBack check on a device |
| Design system | B | A rich style spec, but 29 literal `sp` sizes and ~70 literal colours outside `ui/theme`, and ~80 user-visible names live in data / domain enums (G6) |
| Performance | A− | Lazy lists keyed, Room flows remembered (L2, G2), disk and bitmap work off the main thread. Small per-frame costs noted (T2, X3, R12) |
| Tests | A− | 277 JVM tests and 155 device tests on API 24 and 36, a golden-search gate, Python data and release rules. Gaps: the updater's network path and a failed first-launch import (Z1) |
| CI and release | B+ | Strong gates; the release workflow pins actions by SHA. Each PR push runs twice (F2). Emulator download flakes and a hung API 24 run cause failures. `main` has no branch protection |
| Docs | B | Thorough (117 decisions, HARNESS, DESIGN) but heavy: 4.6 k lines. `PLAN.md` is stale; a research roadmap sits at the repo root |
| Code hygiene | B+ | No lint errors; a dozen style warnings, 3 compiler warnings (Y4), and 73 merged branches still on the remote |

*A* = production standard · *B* = good, with known gaps ·
*C* = needs work before a release.

## 2. What the audit changed

| PR | Area | Fixed (each with a test) |
| --- | --- | --- |
| #142 | Shared components | TalkBack reads slider values ("22 sp") and labels (C1–C3); dead code removed (C4) |
| #143 | App shell | Readable system bars on Android 7 (A1); predictive back opt-in (A2) |
| #144 | Library | Keypad digits at 200 % font (L1); Room flows no longer re-queried per recomposition (L2); keypad TalkBack (L3) |
| #145 | Search | Fast typing could drop letters (Q1); the field has a label (Q2) |
| #146 | Saved | Undo when removing a setlist hymn (V1); dialogs survive rotation, plurals, midnight rollover, 48 dp close (V2–V6) |
| #147 | Reader | Focus mode no longer jumps a verse (R1); double taps no longer open two readers or pop the Library (R2); a failed lyric card no longer crashes (R3); R4–R6 |
| #148 | Cards, Settings, Resources | Colour names in strings, 48 dp chips, failed compress caught (K1–K4); typed text size replaces the old one (G1); G2–G4 |
| #149 | Core, data, CI | A damaged settings file no longer crashes every launch (W1); all 41 fire-and-forget writes outlive their screen and log errors (W2); book DB fallback (B1); read-only CI token and run cancellation (F1) |
| #150 | Report | CI "Layer rules" step (§4.3) |
| #151 | Reader, Customizer | Found by the verification tour: the setlist banner opened under the top bar (R17, a regression from R1 that never shipped); Customizer card titles one letter per line at 200 % (G16) |

The findings tables hold 94 rows. By severity: P0 0 · P1 8 (all
fixed) · P2 15 (14 fixed; T1 waits on the owner) · P3 59 (16 fixed;
the rest are noted, and most are planned in §12) · 12 rows read with
nothing to change.

## 3. Inventory

| Layer (`app/src/main/java/com/kukilabu/`) | Files | Lines |
| --- | ---: | ---: |
| `ui/` | 51 | 21,416 |
| `domain/` | 30 | 2,220 |
| `data/` | 8 | 2,115 |
| `di/` | 1 | 189 |
| `MainActivity.kt`, `KukiLabuApp.kt` | 2 | 201 |
| **Total** | **92** | **26,141** |

Largest files: `ui/settings/StyleCustomizerScreen.kt` 1,839 ·
`ui/reader/ReaderScreen.kt` 1,631 · `ui/theme/UiStyleSpec.kt` 1,423 ·
`ui/settings/SettingsScreen.kt` 955 · `ui/search/SearchScreen.kt` 868 ·
`ui/reader/ReaderSheets.kt` 835 · `ui/favourites/FavouritesScreen.kt`
792 · `ui/setlists/SetlistsScreen.kt` 762.

| Tests | Files | `@Test` | Lines |
| --- | ---: | ---: | ---: |
| JVM (`app/src/test`) | 56 | 277 | 4,323 |
| Device (`app/src/androidTest`, API 24 and 36 in CI) | 56 | 155 | 6,701 |
| Python rules (`tool/test_*.py`, `validate_data.py`, `subset_fonts.py --check`, `check_release_pack.py`) | — | — | run in CI |

Docs: `DECISIONS.md` 1,965 lines · `DESIGN.md` 506 · `PLAN.md` 497 ·
`REFERENCE-RESEARCH-ROADMAP.md` (repo root) 394 · `AUDIT.md` ~400 ·
`CHANGELOG.md` 230 · `HARNESS.md` 198 · `ARCHITECTURE.md` 172 ·
`AGENTS.md` 105 · `DATA.md` 85 · `README.md` 80 · `GLOSSARY.md` 31.

CI: a `main` run takes 6.4–7.1 min of wall time (last five runs); the
build job takes 3–4 min. Of the last 40 CI runs, 34 passed, 2 failed
(emulator image download), 1 was cancelled at the 30 min timeout (the
hung API 24 run) and 3 were still running.

Remote: 86 branches. 73 belong to merged PRs, 2 to closed PRs, and 8
have no PR (samples, mockups). The repo setting "Automatically delete
head branches" is off, and `main` is not protected.

## 4. Architecture and module boundaries

### 4.1 Shape

`MainActivity` → `AppNav` (Navigation Compose, `ui/AppNav.kt`) →
screens under `ui/*`. `KukiLabuApp` owns `di/AppContainer`, which
builds `HymnDb` (book data, rebuilt from the bundled pack),
`UserDb` (favourites, history, setlists; real migrations),
`HymnRepository` (the only door to both), `SettingsStore` (DataStore)
and `AppUpdater`. `domain/` is pure Kotlin: search ranking and
normalisation, number jump, setlist order and runs, ChordPro and solfa
lines, the daily hymn, auto-scroll maths, update formatting and the
style-variant models.

**What is right:** the split between the two databases puts each
under its true owner (data the app can rebuild vs data only the user
has). One repository keeps every query in one place. Manual DI with
about 190 lines is easier to follow than a framework at this size
(D-8). Pure domain code is why 277 JVM tests run in seconds.

### 4.2 Screen state is held three ways

- **ViewModel**, defined inside the screen file: Reader, Search,
  Favourites (`viewModel { XViewModel(container) }`).
- **Composable state plus direct `container` calls:** Library,
  Setlists, Settings, the Customizer.
- **A process-wide object:** `ui/reader/ReaderSetlist.kt`
  `SetlistAutoAdvance` (R11) carries the hand-off between two reader
  screens.

No screen uses `SavedStateHandle`. That is why a typed query (Q3), an
offered Undo (V7), focus mode and open sheets (R15), and Settings
popups (G9) are lost on rotation or process death. ViewModels also
receive the whole `AppContainer` when they need only one or two
services.

**Recommendation:** use one pattern. Each screen gets `XScreen.kt`
(UI only) and `XViewModel.kt` (state, saved state, writes through
`container.write`), built with
`viewModel { XViewModel(container.repository, container.settingsStore, createSavedStateHandle()) }`.
Move a screen when it is next touched; do not rewrite everything at
once. Start with Setlists (dialogs, writes) and Settings (popups), and
replace `SetlistAutoAdvance` with a nav argument. Each move is one PR
with the screen's existing device tests as the safety net.

### 4.3 Layer rules

`ARCHITECTURE.md` §1 and `PLAN.md` §3.2 state two mechanical checks:
`domain/` has no Android imports, and `ui/` never touches Room or
`data.db`. `PLAN.md` said they were "enforced in CI", but `ci.yml`
did not run them. Both hold today. **#150 adds them** as the CI step
"Layer rules", so a PR that breaks either rule fails.

### 4.4 Modules: keep one, know when to split

Keep the single `app` module (D-8). With 26 k lines, a 3–4 min CI
build and one regular contributor, extra modules would add Gradle
configuration and slower IDE sync without buying isolation that the
layer rules don't already give. Split when one of these becomes true:

1. A second target needs the domain code (a web or KMP build). Then
   create `:core:domain` as a pure Kotlin/JVM module (no Android
   plugin, faster tests).
2. A clean CI build passes ~6 min, or incremental builds feel slow.
   Then `:core:data` (Room, DataStore, pack, updater) is the next
   seam.
3. A second regular contributor owns an area.

Feature modules (`:feature:reader`, …) are not worth it at this size.

## 5. Design system

**Pieces:** `ui/theme/UiStyleSpec.kt` (`AppStyleSpec` per style:
colours, surfaces, badges, backdrop, dock), `UiVariantResolver`
(user overrides over a style), `AppType` (type roles scaled by App
text size), `StyleShapes` / `StyleMetrics` / `DecorColors`, and the
token tables in `DESIGN.md` §4. The Customizer and screenshot tour show
the system works across styles.

**Gaps:**

- **Type roles.** There are 29 literal `sp` sizes outside `ui/theme`,
  mostly in the reader (R10: drop cap, step buttons, chorus label,
  header picker). They skip App text size and make a style change
  touch screen code.
- **Colours.** There are ~70 `Color(0x…)` literals outside `ui/theme`.
  14 of them are `ReaderPageColors.kt`, which is a palette and is
  fine. The rest sit in the Customizer, Reader, `AppUpdateSheet`,
  `ReaderSheets` and `ReaderDock`.
- **User text in data and domain code.** About 80 option names and
  subtitles live in `UiStyle`, `FontPreset` and
  `domain/UiVariantModels.kt` (G6). Updater messages and raw
  `e.message` appear in `AppUpdater` (U1), an "unknown" version in
  Settings (G8), and raw startup-import errors on About and in the
  reader (I3, R7). They break the "every UI string in `strings.xml`"
  rule and block a translation.
- **`styleSpecFor`** is one ~1,300-line function in `UiStyleSpec.kt`.
- **T1** (owner question): Legacy Dynamic colour keeps a light
  backdrop under a dark palette.

**Recommendations:**

1. Add the missing reader roles to `AppType` (for example
   `readerDropCap`, `readerStepButton`, `readerChorusLabel`) and
   replace the literals. Check with a screenshot tour at fs 1.0 and
   2.0.
2. Map each option enum to a `@StringRes` in `ui/` (one function per
   enum family, with a unit test that every value has a string). Give
   updater and import errors typed results in `data/`, mapped to
   strings in `ui/`, and log the detail.
3. Move the remaining literal colours into `AppStyleSpec` or named
   constants in `ui/theme`.
4. Split `styleSpecFor` into one file per style family (data tables,
   no logic change). Check with the screenshot tour's `style` input for
   each style.

## 6. Core quality

- **Write path (done in #149).** Every fire-and-forget write goes
  through `AppContainer.write`: one process scope on
  `Dispatchers.Main.immediate` (writes keep their order) with a single
  logged error path. Writes that must show a result (Reset's Undo, a
  new or imported setlist, Play, Customizer Apply) stay in the screen
  scope on purpose.
- **Settings file (done in #149).** A corruption handler falls back to
  defaults, and reads catch `IOException`.
- **Databases.** `HymnDb` now falls back to a rebuild, which is safe
  because the pack re-imports. `UserDb` keeps strict migrations, which
  is right. `UserDbMigrationTest` covers 1→2→3.
- **Errors shown to users** (I3, R7, U1): see §5, recommendation 2.
- **Rare paths noted:** a shortcut's deep link can be lost on
  recreation during the first import (A3); an update download dies with
  its sheet (U4); a fixed share file name can be overwritten by a
  second share within seconds (R14). U4 would need WorkManager or a
  foreground service, which is a new dependency and needs a DECISIONS
  entry first. Until then, the sheet should say the download stops if
  it is closed.

## 7. Large files

The size alone is not the problem; the problem is single functions of
hundreds of lines that mix state, effects and layout.

| File | Lines | What makes it large | Split (no behaviour change) |
| --- | ---: | --- | --- |
| `ui/reader/ReaderScreen.kt` | 1,631 | `fun ReaderScreen` is ~1,200 lines (pager, auto-scroll, focus mode, sheets, setlist hand-off); `ReaderViewModel` lives here too | `ReaderViewModel.kt`; a `ReaderState` holder (`rememberReaderState`) for focus / sheets / auto-scroll; `ReaderPager.kt`; `ReaderSheetsHost.kt` |
| `ui/settings/StyleCustomizerScreen.kt` | 1,839 | Four tab bodies of 150–390 lines each | One file per tab (`CustomizerSurfaceTab.kt`, `…SlidersTab.kt`, `…IconsTab.kt`, `…LyricsTab.kt`) plus `CustomizerPreview.kt` |
| `ui/theme/UiStyleSpec.kt` | 1,423 | `styleSpecFor` is a ~1,300-line `when` | One file per style family; the enums and `AppStyleSpec` stay |
| `ui/settings/SettingsScreen.kt` | 955 | Holds a second screen, `UiStyleStudioScreen` (~220 lines) | `UiStyleStudioScreen.kt`; dialogs to `SettingsDialogs.kt` |
| `ui/search/SearchScreen.kt` | 868 | ViewModel, page, field, rows and highlighting in one file | `SearchViewModel.kt`, `SearchRows.kt` |
| `ui/reader/ReaderSheets.kt` | 835 | `ReadingSheet` ~270 lines and `MoreSheet` | `ReadingSheet.kt`, `MoreSheet.kt` |

Do one file per PR, as a pure move (no edits inside the moved code).
Confirm each split with the existing device tests and a diff that shows
only moves.

## 8. Docs

The docs are a strength: decisions are numbered and dated, and the
harness explains every CI lesson. Their weakness is weight and drift.

| Doc | Keep as | Action |
| --- | --- | --- |
| `README.md`, `AGENTS.md`, `CHANGELOG.md` | Entry points | Keep; rename `## [Unreleased]` to the release version when tagging (the release workflow requires it) |
| `docs/ARCHITECTURE.md`, `DATA.md`, `DESIGN.md`, `HARNESS.md`, `GLOSSARY.md` | Current truth | Keep; update with the code (#150 updated ARCHITECTURE §1 for the CI check) |
| `docs/DECISIONS.md` (117 entries, 1,965 lines) | Append-only log | Keep append-only, and add a one-page index at the top (ID, title, status: active / superseded by D-n) so readers do not scan 2 k lines |
| `docs/PLAN.md` | Plan | Stale: it mixes Burmese and English; it describes `web-pwa/` (dropped, D-37) and "22 branches"; it claimed CI guardrails that did not exist. Rewrite it as a short "what is next" list that links here, or mark the old sections as history |
| `REFERENCE-RESEARCH-ROADMAP.md` (repo root) | Research history | Move to `docs/research/` with its own note that the PWA parts are history (D-37) |
| `docs/AUDIT.md` | Audit log | Keep until its open items are planned elsewhere, then archive under `docs/research/` or `docs/history/` |
| `gradle/libs.versions.toml` header | Comment | Says Kotlin is held at 2.3; D-18 moved it to 2.4.21. Fix the comment |
| `data/HymnRepository.kt` `isImported` | KDoc | Two stacked KDoc blocks (I1); remove the misplaced one |

## 9. Code cleanup

- **Dead code:** `AppType.tagLabel` and `StyleShapes.bookTag` are used
  only by tests (C4).
- **Compiler warnings (Y4):** the value-based `BasicTextField` in the
  Search field is deprecated. Move it to `TextFieldState`, with
  `SearchFieldTest` guarding Q1. `rememberModalBottomSheetState` is
  also deprecated (R16). There is one always-false condition in
  `SearchScreen` and one needless `!!` in `LyricCardRenderer`.
- **Lint warnings:** `UseKtx` ×6 and `ModifierFactoryExtensionFunction`
  (`NumberPadSheet.kt`) (X4). `UseOfNonLambdaOffsetOverload`
  (Favourites segment bar, X3) is a free performance fix. The
  `UnusedAttribute` warnings (shortcuts on API 24, back callback below
  33) and `PluralsCandidate` (X2) are fine as they are; add them to
  `lint.xml` so new warnings stand out.
- **Small drawn controls** (C5, Q4, R9, G14): Compose pads their touch
  target to 48 dp where there is room, but neighbours can steal it.
  Draw them at 48 dp or add `minimumInteractiveComponentSize()`
  deliberately, one area per PR.
- **Remote branches:** delete the 73 branches of merged PRs and turn
  on "Automatically delete head branches". This is an owner action,
  because deletion cannot be undone from the UI.

## 10. Tests and CI

**Coverage map.** JVM tests cover every `domain/` file, the codecs,
setlist order, the settings corruption path and layout math. Device
tests cover FTS, pack import safety and re-import, `user.db`
migrations, setlist transactions, the write path, and about 60 UI
flows. Python covers data validation, the release and chord rules, and
font subsets.

**Screenshot tours.** Two runs on `main` (default options, and
`cards pills compact text130`) at fs 1.0 and 2.0 gave 268 pictures.
They found R17 and G16, both fixed in #151. A tour catches what unit
and device tests do not, so run one before each release, and after
any layout change, at fs 1.0 and 2.0. One timing gap: the `12c`
picture is taken before a book filter's first results arrive. Wait for
a result row there.

**Gaps (Z1):**

1. `AppUpdater`'s network path has no test with a fake server. A
   local `HttpURLConnection` fake or `MockWebServer` would need a
   DECISIONS entry (new test dependency). Cover redirects off the
   allowlist, a wrong SHA-256 and an oversized file.
2. The first-launch import failure (what About and the reader show).
3. Process death for the screens moved to `SavedStateHandle` (§4.2),
   tested with `StateRestorationTester`.

**CI:**

- **Double runs (F2, owner question).** `push` on `work/**` plus
  `pull_request` runs every PR push twice. That doubles emulator time,
  and one flaky copy turns the PR red.
- **Emulator flakes.** Two of the last 40 runs failed while
  downloading the system image. Cache the AVD
  (`actions/cache` on `~/.android/avd` plus the system image), and
  retry the download step once.
- **Hung API 24 run (owner question).** One run hung until the
  30-minute timeout. Add a `timeout-minutes` to the test step below
  the job's, and print the last test started so a hang names its test.
- **Branch protection.** Require the `build` and `ui-tests` checks on
  `main` (owner action), so a red PR cannot be merged by mistake.
- **Obsolete workflow with the release key.** `test-release-build.yml`
  is disabled in the repository settings and, by its own comment, can
  no longer produce the build it was made for. It still reads the
  release keystore secrets, uses tag-pinned actions and has no
  `permissions:` block. If someone re-enabled it, a moved tag could
  run with the release key. Delete it (F3).
- **Pinning.** `release.yml` and `test-apk.yml` pin actions by SHA.
  `ci.yml` and `screenshot-tour.yml` use tags (both now have a
  read-only token). Pin them too, and let Dependabot (GitHub's own,
  configured in `.github/dependabot.yml`) propose action updates.
- **Dependencies (Y3).** Kotlin, the Compose BOM, Haze and Gradle have
  newer versions. Update one per PR with CI and a tour.
- **targetSdk (Y2).** Move to 37 after a device pass on Android 17.

## 11. Security, performance, accessibility

**Security.** No findings above P3. The updater is the riskiest code
and it is careful (U3). It runs only when the user asks, uses HTTPS
only, applies a host allowlist on every redirect, rejects credentials
and odd ports, caps the size, checks SHA-256 against `SHA256SUMS.txt`,
then checks the package, a higher versionCode and the same signer
before handing the APK to the system installer. Deep links act only
on the two declared routes (H1). Backup covers `user.db` and the
settings file only (M1). One owner task remains: test a real restore
once with `bmgr`, because `user.db` runs in WAL mode. The release
signing key is used by `release.yml` and by the disabled
`test-release-build.yml`; `test-apk.yml` signs with a separate test
key.

**Performance.** No jank sources were found in normal use. Small costs
are noted: a `Brush` built per draw on glass styles (T2), the
segment-bar offset read in composition (X3), and auto-scroll speed
re-estimated per frame (R12). Check them with a frame trace
(`FrameTimeline` or Macrobenchmark) before changing anything. A
Baseline Profile would speed up the first launch on old phones; it
needs the `profileinstaller` dependency and a DECISIONS entry.

**Accessibility.** TalkBack labels and states are now in place on
custom controls. Left to do: the sub-48 dp drawn controls (§9), a
TalkBack pass on the reader dock's per-second pause label (R13), and
the App text size question above 200 % (owner question). Dark launch
screen (X1) is a comfort issue, not an accessibility failure.

## 12. Plan

Sizes: **S** < 1 day · **M** 1–3 days · **L** > 3 days. Risk is the
chance of a user-visible regression.

### Now (before tagging v1.0)

| # | Work | Size | Risk | Findings |
| --- | --- | --- | --- | --- |
| 1 | Answer the owner questions below, then act on them | S | low | T1, X1, F2, text size, hung run |
| 2 | Branch protection on `main`; delete merged branches; auto-delete on | S | none | §3 |
| 3 | CI: cache the AVD, retry the image download, test-step timeout | S | none | §10 |
| 4 | Delete `test-release-build.yml`; pin the remaining actions by SHA | S | none | F3, §10 |
| 5 | Device pass: TalkBack on the reader dock, a `bmgr` restore, Android 7 bars | S | none | R13, M1, A1 |
| 6 | Rename `## [Unreleased]` to `## [1.0.0]` and tag | S | low | — |

### Next (first releases after v1.0)

| # | Work | Size | Risk | Findings |
| --- | --- | --- | --- | --- |
| 7 | Strings sweep: enum labels, updater / import errors, version fallback | M | low | G6, U1, I3, R7, G8 |
| 8 | Reader type roles; literal colours into the theme | M | medium | R10, §5 |
| 9 | Setlists and Settings to ViewModel + `SavedStateHandle`; `SetlistAutoAdvance` out | M | medium | V7, R15, G9, Q3, R11 |
| 10 | Split the six large files, one pure-move PR each | M | low | §7 |
| 11 | Search field to `TextFieldState`; bottom-sheet deprecation; lint cleanup | S | medium | Y4, R16, X3, X4, C4 |
| 12 | Docs: DECISIONS index, rewrite PLAN, move the research roadmap, fix stale comments | S | none | §8, I1 |
| 13 | Tests: updater fake server (DECISIONS first), import failure | M | none | Z1 |

### Later (when there is a reason)

| # | Work | Trigger |
| --- | --- | --- |
| 14 | `:core:domain` module | A second target or slow builds (§4.4) |
| 15 | Update download that outlives the sheet (WorkManager) | Users report cancelled downloads (U4) |
| 16 | Baseline Profile | A slow first launch on a real device |
| 17 | Tab re-tap scrolls to top; Continue-card scroll fix | User request (A4, L4) |
| 18 | `targetSdk 37` | Android 17 device pass (Y2) |

## 13. Owner questions

These wait on the owner; the audit did not act on them.

1. **App text size above Android's 200 %:** cap the product at 200 %,
   or keep it uncapped (phone 200 % × App 130 % = 260 %)?
2. **Hung API 24 run:** time-limit the step, name the last test and
   retry once, or name it and stay red?
3. **Dark launch screen (X1):** add a dark launch background for
   phones in dark mode, or keep the brand sky everywhere?
4. **CI double runs (F2):** drop `work/**` from `push`, or keep both
   triggers?
5. **Legacy Dynamic colour (T1):** give the dark palette a dark
   backdrop, or keep the style's backdrop?
