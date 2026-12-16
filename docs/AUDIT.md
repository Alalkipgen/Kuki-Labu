# Production audit (2026-12)

The owner asked for a senior-engineer audit before v1.0: read every
line, fix what is wrong, test it, and report on the repo. This file is
the plan and the running log, so the work can be picked up by anyone
(or any agent) at the point where it stopped. **Each step's plan is
pushed before that step starts; each fix lands as its own PR.**

Status legend: `[ ]` not started · `[~]` in progress · `[x]` done
(with the PR that did it).

## How to resume

1. Read this file top to bottom; the first unchecked item is next.
2. Findings go in the step's *Findings* table as they are found
   (ID, file:line, severity, what, fix/PR). Severity: **P0** crash,
   data loss, security · **P1** wrong behaviour a user meets ·
   **P2** standard/accessibility/performance gap · **P3** polish,
   cleanup.
3. Fixes follow AGENTS.md: branch `work/audit-<area>`, commit
   `phase3(<area>): …`, ≤ ~400 changed lines, tests with every fix,
   CHANGELOG under Unreleased when a user would notice, DECISIONS
   entry when a rule changes.
4. Tests: local checks first (below), then CI (`ci.yml`: lint, unit
   tests, debug build, ui-tests on API 24 and 36). Merge only when the
   PR's own checks are green. Rerun only clear infrastructure flakes.
5. After merging, tick the item here (with the PR number) and push.

### What runs where

| Check | Local (this sandbox) | CI |
| --- | --- | --- |
| `tool/validate_data.py`, `test_release_rule.py`, `test_chord_rule.py`, `subset_fonts.py --check` | yes (Python 3 + fontTools) | yes |
| Static scans (grep rules below, shellcheck, workflow lint) | yes | — |
| `./gradlew lint test assembleDebug` | yes since 2026-12-17: the owner asked for the JDK 17 and Android SDK to be installed in the sandbox (`source /data/dev-tools/env.sh`); a reset sandbox needs them again | yes |
| Instrumented tests (API 24, 36) | compiled only (`assembleDebugAndroidTest`); no emulator here | yes (`tool/connected_tests.sh`) |
| Screenshot tour (fs 1.0 / 1.3 / 2.0, options) | no | on demand (`screenshot-tour.yml`) |

## Step 1 — UI audit (every UI file, every line)

**Scope:** `app/src/main/java/com/kukilabu/ui/**` (52 files, ~21.5k
lines), `MainActivity.kt` (window, insets, intents into the UI),
`res/values*/` (strings, themes, colours), `res/xml`, `res/drawable`,
and the UI tests that guard them.

**What every file is read for** (the checklist per file):

- **Bugs & state:** wrong state ownership, state lost on rotation /
  process death (`remember` vs `rememberSaveable`), stale lambdas,
  effects keyed wrongly (`LaunchedEffect(Unit)` that should restart),
  `.value` read in composition, flows not collected with lifecycle,
  races between snackbars/undo and navigation, back handling, empty /
  error / loading states, withdrawn hymns, very long titles.
- **Accessibility:** content descriptions (icons that act have one,
  decorative ones have null), roles and state descriptions on custom
  controls, 48 dp touch targets, focus order and headings, TalkBack
  labels that make sense alone, contrast (4.5:1 text, 3:1 UI),
  200 % font size and App text size 130 % (nothing clipped, nothing
  unreachable), reduced motion respected.
- **UI standard:** Material 3 / Android guidance — edge-to-edge
  insets (status, navigation, IME, display cutout), predictive back,
  sheet and dialog behaviour, dark theme, consistent spacing / type
  roles from the theme instead of literals, strings only in
  `strings.xml`, plurals where counts vary, no truncated labels.
- **Performance & smoothness:** work in composition that belongs in
  `remember`/ViewModel, missing keys in lazy lists, unstable
  parameters causing recomposition, `derivedStateOf` where state
  changes every frame (scroll), heavy blur/shadow layers, bitmap work
  on the main thread, animation specs and frame drops.
- **User trust & UX:** destructive actions have confirm or Undo,
  messages are clear, nothing surprising happens (no data change
  without the user asking), the update check is user-started only.

**Automated scans run first** (results logged below, then each hit
read in context):

1. Hard-coded UI text: `Text("…")`, `contentDescription = "…"`.
2. `.value` reads in composable bodies; `collectAsState(` without
   lifecycle.
3. Icon buttons / clickables without a content description or role.
4. Fixed `height(`/`size(` under 48 dp on clickables.
5. `LaunchedEffect(Unit|true)`, `remember {` capturing parameters
   without keys, `GlobalScope`, `runBlocking`, `Thread.sleep`.
6. Lazy `items(` without `key =`.
7. Literal colours / text sizes outside `ui/theme`.
8. Unused strings / resources (Android lint `UnusedResources` in CI).

**Scan results** (each hit is read in context in its area):

- S1 Hard-coded text: `share/LyricCardRenderer.kt` background labels
  ("Ocean", "Midnight", …) — check in 1.8 whether a user sees them.
- S2 `collectAsState` without lifecycle: `LibraryScreen.kt` (books,
  history keys, one more), `NumberPadSheet.kt` — 1.4.
- S3 `LaunchedEffect(Unit)`: `SettingsScreen.kt` dialog focus — 1.9.
- S4 Lazy lists without `key`: only `ReaderScreen.kt` (banner, header,
  verses). First read as harmless (a fixed list per hymn), but focus
  mode removes the setlist banner above the verses — keyed in 1.7 (R1).
  The Search and Library lists have keys.
- No `GlobalScope`, `runBlocking` or `Thread.sleep` in `ui/`.

**Order** (one area at a time; each area: read → findings → fix PR →
tick):

- [x] 1.1 Theme system (read; T1 waits on the owner, T2 noted) — `ui/theme/*` (Theme, AppType, AppTextScale,
      UiStyleSpec, UiVariantResolver, StyleDecorations, PanelSurface,
      StyleShapes, StyleMetrics, StyleType, DecorColors, AppIcons)
- [x] 1.2 Shared components (C1–C5, #142) — `ui/components/*` (HymnComponents,
      ScreenParts, SegmentedTrack, StyledSlider, AppDialog,
      SheetTitleBar, CategoryPager, FitRow, DockInset, Haptics,
      ReduceMotion)
- [x] 1.3 App shell (A1–A4, #143) — `MainActivity.kt`, `AppNav.kt`, `NavMotion.kt`
- [x] 1.4 Library (L1–L4, #144) — `LibraryScreen.kt`, `NumberPadSheet.kt`
- [x] 1.5 Search (Q1–Q4, #145) — `SearchScreen.kt`
- [x] 1.6 Saved (V1–V8, #146) — `FavouritesScreen.kt`, `SetlistsScreen.kt`
- [~] 1.7 Reader — `ReaderScreen`, `ReaderHeader`, `ReaderVerses`,
      `ReaderTopBar`, `ReaderDock`, `ReaderSheets`,
      `ReaderShareSheets`, `ReaderSetlist`, `ReaderPageColors`,
      `LyricsHeaderPicker`
- [ ] 1.8 Lyric cards — `ui/share/*`
- [ ] 1.9 Settings — `SettingsScreen`, `SettingsSheetParts`,
      `ReadingSettingsSheets`, `StyleCustomizerScreen`,
      `LayoutSketches`, `MiniPreview`, `PresetDefaults`,
      `AboutSheets`, `AppUpdateSheet`
- [ ] 1.10 Resources — `strings.xml`, `themes.xml`, `colors.xml`,
      `res/xml`, launcher icons
- [ ] 1.11 Verification — full CI, screenshot tour at fs 1.0 and 2.0
      (default options and `cards pills compact text130`), pictures
      checked by eye

### Step 1 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |
| T1 | `theme/Theme.kt` `baseStyleFor`, `theme/DecorColors.kt` `StandardDark` | P2 | Legacy Dynamic colour keeps the style's backdrop (Liquid's light mesh) while the palette turns dark, so dark-mode text can sit on a light mesh | Owner question (PLAN, "Legacy Dynamic colour"); not changed |
| T2 | `theme/StyleDecorations.kt` `AmbientStyleBackdrop`, `applyGlassOrStyleSurface` | P3 | A `Brush` is built on every draw / composition | Left: small; revisit only if a frame trace shows it (Step 3) |
| C1 | `components/StyledSlider.kt` semantics | P2 | TalkBack read a bare percentage, not the value the bubble shows ("22 sp", "4:30") | `stateDescription` from `valueLabel`; `StyledSliderTest` — #142 |
| C2 | `reader/ReaderSheets.kt` text-size slider | P2 | No label for TalkBack (the other sliders have one) | `contentDescription` = "Text size" — #142 |
| C3 | `settings/StyleCustomizerScreen.kt` blur slider | P3 | Bubble text built as `"…dp"` in code | `customizer_blur_value` string — #142 |
| C4 | `components/HymnComponents.kt` `HymnListRow`, `StyledBookTagChip` | P3 | Dead code (no callers since the card rows) | Removed — #142. `AppType.tagLabel` and `StyleShapes.bookTag` are now used only by tests → Step 3 cleanup |
| C5 | `components/HymnComponents.kt` `StyledCircleButton` (34 dp), reader top bar (46 dp) | P3 | Drawn under 48 dp; relies on Compose's minimum touch target | Noted; the reader's own small controls are R9 |
| A1 | `MainActivity.kt` `enableEdgeToEdge` (light styles), `res/values/themes.xml` launch theme | P1 | On Android 7.x (API 24–25) the 3-button navigation bar was transparent with white buttons over light styles, and the launch theme put white buttons on the light sky before API 27 | Dark scrim before API 26, black launch bar before API 27 (`values-v27` keeps the sky); `SystemBarsTest` (device), `LaunchThemeBarsTest`; D-115 — #143 |
| A2 | `AndroidManifest.xml` | P2 | No predictive back opt-in: the NavHost's predictive transitions only ran on Android 16 | `enableOnBackInvokedCallback="true"`; `PredictiveBackManifestTest`; D-116 — #143 |
| A3 | `MainActivity.kt` `pendingDeepLink` | P3 | A shortcut's deep link is lost if the activity is recreated before the first-launch import finishes (the intent is replaced so it is not handled twice) | Noted: rare (shortcut + rotation during the first import) |
| A4 | `AppNav.kt` `DockTabRow` | P3 | Tapping the tab you are on does nothing (many apps scroll that list to the top) | Noted for the Step 3 UX list |
| L1 | `library/NumberPadSheet.kt` `DigitKey` | P1 | At a 200 % font size the keypad digits were cut off at the bottom of their fixed-height keys (tour `fs2.0/02b_keypad_93`) | Digits capped at 28 dp drawn (`keypadDigitStyle`); `KeypadLargeTextTest`; D-117 — #144 |
| L2 | `library/LibraryScreen.kt` books / history | P2 | `books()` and `historyKeys()` (new Room flows per call) were called in composition, so every recomposition (book picked, sort changed) re-ran both queries; collected without lifecycle | Flows remembered, `collectAsStateWithLifecycle` (also the book page and the keypad's list) — #144; behaviour covered by the existing Library tests |
| L3 | `library/NumberPadSheet.kt` | P3 | TalkBack read the faded placeholder "0"; holding ⌫ (clear) had no label | Placeholder hidden from TalkBack; "Clear number" long-press label — #144 |
| L4 | `library/LibraryScreen.kt` Continue / Hymn of the day | P3 | Both load after the list's first frame; Compose keeps the first visible row when a card is inserted above it, so on a slow load the card could sit just above the top. The tour shows it in place | Noted; fix only with evidence (e.g. `requestScrollToItem(0)` while at the top) |
| Q1 | `search/SearchScreen.kt` `SearchViewModel.query` | P2 | The field's text came back through a `StateFlow` collected as state, a frame after each keystroke — the pattern Android's text-field guidance warns can drop letters or reset a word the keyboard is composing | `query` is Compose state (the results still debounce through `snapshotFlow`); `SearchFieldTest` (typing a letter at a time keeps every letter and finds the hymn) — #145 |
| Q2 | `search/SearchScreen.kt` `SearchField` | P2 | The hint was a separate text beside the field: TalkBack read an unlabelled edit box | Hint drawn in the field's `decorationBox`, which the field's semantics merge (Compose's `CoreTextFieldSemanticsModifier` merges descendants); `SearchFieldTest` — #145 |
| Q3 | `search/SearchScreen.kt` | P3 | The typed query is not kept across process death (ViewModel only) | Noted |
| Q4 | `search/SearchScreen.kt` clear ✕ (38 dp), recent chip ✕ (36 dp) | P3 | Drawn under 48 dp; Compose widens a pointer target to 48 dp where there is room | Noted |
| V1 | `setlists/SetlistsScreen.kt` entry menu › Remove | P1 | Removing a hymn from a setlist happened at once with no Undo or confirm (every other removal in the app has Undo) | Undo snackbar puts it back at its old place: `HymnRepository.restoreToSetlist`, `SetlistOrder.restored` (`SetlistOrderTest`), `SetlistReorderTest.aRemovedHymnComesBackInItsPlaceOnUndo` — #146 |
| V2 | `setlists/SetlistsScreen.kt` New / Import / Rename / Delete dialogs | P3 | Dialog state and typed text were `remember`: lost on rotation | `rememberSaveable` — #146 |
| V3 | `res/values/strings.xml` `setlist_import_result` | P3 | "1 hymns added"; "0 not in the book data" always shown | `setlist_import_added` plural; the unknown count only when > 0, formatted in composition — #146 |
| V4 | `favourites/FavouritesScreen.kt` `HistoryList` | P3 | Today / Yesterday were computed once per list change: left open past midnight, yesterday's rows stayed under "Today" | Midnights re-read on resume (`LifecycleEventEffect`) — #146 |
| V5 | `favourites/FavouritesScreen.kt` History subtitle | P3 | "Book · time" built in code | `history_row_subtitle` string — #146 |
| V6 | `favourites/FavouritesScreen.kt` `FavouritesTip` close | P2 | A plain `clickable` Box of 40 dp (not a Material button, so no 48 dp minimum) | 48 dp — #146 |
| V7 | `favourites/FavouritesScreen.kt`, `setlists/SetlistsScreen.kt` Undo | P3 | The Undo snackbar is `remember` state: rotating during its 4 s drops the offer (the change itself is kept) | Noted (same as Library / Reader) |
| V8 | `setlists/SetlistsScreen.kt` writes | P3 | Writes run in the composable's scope: leaving the setlist the instant after a tap could cancel the write | Noted for Step 2 (move setlist writes behind a ViewModel / app scope) |
| R1 | `reader/ReaderScreen.kt` lyrics `LazyColumn` | P1 | Items had index keys: in a setlist, focus mode removes the banner above the lyrics and the list kept its index, so the page jumped one verse ahead | Every item keyed (`setlist_banner`, `header`, `verse/n`, `setlist_next`); `ReaderFocusKeepsPlaceTest` — audit-reader PR |
| R2 | `AppNav.kt` hymn taps, ← on the reader, Theme and Customizer | P1 | A quick double tap on ← popped the Library too (blank window); a double tap on a hymn opened two readers | `rememberWhenResumed`: a navigation runs only while its screen is resumed (reader → next hymn in a setlist is left as is); `NavDoubleTapTest` — audit-reader PR |
| R3 | `reader/ReaderScreen.kt` lyric card Share image | P2 | A full disk or out-of-memory while drawing the 1080 px card crashed the app | Caught (cancellation rethrown) → "Couldn't make the image. Try again." snackbar — audit-reader PR |
| R4 | `reader/ReaderScreen.kt` finished-setlist card | P3 | "Name · n hymns" joined in code | `reader_setlist_finished_meta` string — audit-reader PR |
| R5 | `reader/ReaderSheets.kt` `ReaderSheet` close | P3 | A double tap on Share / Copy in the verse sheet ran the action twice while the sheet was closing | `closing` flag: the first tap wins — audit-reader PR |
| R6 | `reader/ReaderScreen.kt` `ReaderUnavailable` | P3 | "Loading…" flashed for a frame as each hymn slid in | Shown only after 400 ms — audit-reader PR |
| R7 | `reader/ReaderScreen.kt` `ReaderLoad.Failed` | P3 | Shows the raw exception message to the user | Noted for Step 2 (map to a plain message, log the detail) |
| R8 | `reader/ReaderShareSheets.kt` Add to setlist | P3 | Says "Added" even when the hymn is already in that setlist | Noted (the repository keeps one copy, so no data harm) |
| R9 | `reader/ReaderDock.kt` `DockCircleButton` (44 dp), `StepPill` (38 dp), setlist banner Exit (36 dp), chorus fold (44 dp) | P3 | Drawn under 48 dp (as C5); Compose widens pointer targets where there is room | Noted |
| R10 | `reader/*` | P3 | Literal text sizes outside the type roles (drop cap 30 sp, zen 12 sp, chorus label 12 sp, step button 15/11 sp, header 13.5 sp, folded chorus 15.5 sp, header picker 10/15 sp) | Step 3 type-role cleanup |
| R11 | `reader/SetlistAutoAdvance` | P3 | A process-wide mutable singleton carries the hand-off between two reader screens | Step 3 (pass through the nav arguments or a saved-state handle) |
| R12 | `reader/ReaderScreen.kt` auto-scroll | P3 | Speed is re-estimated every frame from the visible items' heights, so it can drift a little where verse heights differ | Noted; no user report |
| R13 | `reader/ReaderDock.kt` pause pill | P3 | Its `stateDescription` changes every second, which TalkBack may announce repeatedly | Noted; check with TalkBack on a device |
| R14 | `share/LyricCardRenderer.kt` `renderToCacheFile` | P3 | One fixed file name: a second share within seconds overwrites the image the first target may still be reading | Noted |
| R15 | `reader/ReaderScreen.kt` focus mode, open sheets | P3 | `remember` state: rotating leaves focus mode and closes a sheet | Noted (as V7) |
| R16 | `reader/ReaderSheets.kt` | P3 | `rememberModalBottomSheetState` is deprecated in the current Material 3 | Step 2 build-warning sweep |

## Step 2 — Everything else (core, data, security, build)

The detailed plan is written and pushed here before Step 2 starts.
Outline: `domain/*` (pure logic and its tests), `data/*` (Room
databases and migrations, `HymnRepository`, DataStore settings, pack
import), `data/update/AppUpdater` (network, integrity of what is
downloaded, what the user is asked), `di/`, `KukiLabuApp`,
`AndroidManifest.xml` (exported components, permissions, backup and
data-extraction rules, network security), Gradle build (R8/minify,
signing, versions), `tool/*.py` and shell scripts, GitHub workflows
(permissions, action pinning, secrets, artifacts and the data rules),
unit and instrumented test coverage.

- [ ] Step 2 plan pushed
- [ ] Step 2 audit and fixes

### Step 2 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |

## Step 3 — Repo quality report

The detailed plan is written and pushed here before Step 3 starts.
Outcome: `docs/REPO-QUALITY-REPORT.md` (English) — architecture,
design system, module boundaries, core, docs cleanup, code cleanup,
test strategy, CI — with a prioritised plan and recommendations; a
Burmese summary goes to the owner in chat.

- [ ] Step 3 plan pushed
- [ ] Report written and pushed

## Open questions for the owner (not acted on until answered)

- **App text size above Android's 200 %.** Phone font 200 % × App text
  size 130 % = 260 %; Compose scales linearly above 200 %, so a 32 sp
  heading draws at ~83 dp. Cap the product at 200 %, or keep it
  uncapped?
- **A hung instrumented run.** API 24 runs sometimes stop producing
  output until the job's 30-minute timeout (seen with both renderers).
  Stop a run after a time limit, name the last test started, and run
  once more — or only name the test and stay red?
- ~~**Local Android SDK.**~~ Answered 2026-12-17: the owner asked for
  the JDK and Android SDK to be installed; local Gradle runs first, CI
  stays the merge gate.
