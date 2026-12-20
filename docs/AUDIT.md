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
  ("Ocean", "Midnight", …) — a user sees them; moved to strings in 1.8
  (K1). 1.9 found the same in the theme, font and Customizer option
  names (G6).
- S2 `collectAsState` without lifecycle: `LibraryScreen.kt` (books,
  history keys, one more), `NumberPadSheet.kt` — 1.4.
- S3 `LaunchedEffect(Unit)`: `SettingsScreen.kt` dialog focus — 1.9: the
  right pattern for a dialog that opens once (G5).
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
- [x] 1.7 Reader (R1–R16, #147; R17 #151) — `ReaderScreen`, `ReaderHeader`, `ReaderVerses`,
      `ReaderTopBar`, `ReaderDock`, `ReaderSheets`,
      `ReaderShareSheets`, `ReaderSetlist`, `ReaderPageColors`,
      `LyricsHeaderPicker`
- [x] 1.8 Lyric cards (K1–K6, #148) — `ui/share/*`
- [x] 1.9 Settings (G1–G15, #148; G16 #151) — `SettingsScreen`, `SettingsSheetParts`,
      `ReadingSettingsSheets`, `StyleCustomizerScreen`,
      `LayoutSketches`, `MiniPreview`, `PresetDefaults`,
      `AboutSheets`, `AppUpdateSheet`
- [x] 1.10 Resources (X1–X5, #148; nothing to fix) — `strings.xml`, `themes.xml`, `colors.xml`,
      `res/xml`, launcher icons
- [x] 1.11 Verification (#151) — full CI green on every PR (#142–#151);
      screenshot tours on main at fs 1.0 and 2.0, default options (run
      49888748224) and `cards pills compact text130` (run 49892826162),
      268 pictures checked by eye. Found R17 and G16 (fixed in #151). At
      fs 2.0 × App text 130 % (260 %) many labels truncate and the empty
      Saved card's button sits under the dock: the open text-size
      question. The `12c` picture is taken before the book filter's
      first results arrive (blank in one run): a tour timing gap

### Step 1 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |
| T1 | `theme/Theme.kt` `baseStyleFor`, `theme/DecorColors.kt` `StandardDark` | P2 | Legacy Dynamic colour keeps the style's backdrop (Liquid's light mesh) while the palette turns dark, so dark-mode text can sit on a light mesh | Backdrop and glass follow a palette of the other mode (D-122) — #156 |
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
| R1 | `reader/ReaderScreen.kt` lyrics `LazyColumn` | P1 | Items had index keys: in a setlist, focus mode removes the banner above the lyrics and the list kept its index, so the page jumped one verse ahead | Every item keyed (`setlist_banner`, `header`, `verse/n`, `setlist_next`); `ReaderFocusKeepsPlaceTest` — #147 |
| R2 | `AppNav.kt` hymn taps, ← on the reader, Theme and Customizer | P1 | A quick double tap on ← popped the Library too (blank window); a double tap on a hymn opened two readers | `rememberWhenResumed`: a navigation runs only while its screen is resumed (reader → next hymn in a setlist is left as is); `NavDoubleTapTest` — #147 |
| R3 | `reader/ReaderScreen.kt` lyric card Share image | P2 | A full disk or out-of-memory while drawing the 1080 px card crashed the app | Caught (cancellation rethrown) → "Couldn't make the image. Try again." snackbar — #147 |
| R4 | `reader/ReaderScreen.kt` finished-setlist card | P3 | "Name · n hymns" joined in code | `reader_setlist_finished_meta` string — #147 |
| R5 | `reader/ReaderSheets.kt` `ReaderSheet` close | P3 | A double tap on Share / Copy in the verse sheet ran the action twice while the sheet was closing | `closing` flag: the first tap wins — #147 |
| R6 | `reader/ReaderScreen.kt` `ReaderUnavailable` | P3 | "Loading…" flashed for a frame as each hymn slid in | Shown only after 400 ms — #147 |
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
| R17 | `reader/ReaderScreen.kt` setlist banner | P1 | Regression from R1 (#147, never in a release), found by the 1.11 tour (`11a_reader_setlist_run`): the setlist run loads after the first frame and keyed items keep the header in place, so the banner and its Exit button opened hidden under the top bar | At the top of the page the arriving banner is scrolled into view (`requestScrollToItem`); `ReaderFocusKeepsPlaceTest.setlistBannerOpensBelowTheTopBar` — #151 |
| K1 | `share/LyricCardRenderer.kt` `LyricCardStyle` | P3 | The eight colour names ("Ocean" … "Neon") were English literals shown in the sheet, its preview description and TalkBack | `@StringRes nameRes` per colour (`lyric_card_colour_*`); `LyricCardLayoutTest`, `LyricCardSheetTest` — #148 |
| K2 | `reader/ReaderShareSheets.kt` section chips | P2 | 40 dp tall custom `selectable` boxes (no Material minimum) | 48 dp; `LyricCardSheetTest.sectionChipsAreFullTouchTargets` — #148 |
| K3 | `reader/ReaderShareSheets.kt` size chips | P3 | TalkBack label "4:5 Post" joined in code | `lyric_card_size_option` string — #148 |
| K4 | `share/LyricCardRenderer.kt` `renderToCacheFile` | P3 | `Bitmap.compress` returning false was ignored, so a broken file could be shared | Throws `IOException` → the R3 message — #148 |
| K5 | `share/LyricCardRenderer.kt` wordmark | P3 | "Kuki Labu" drawn from a literal | Noted: the brand name, the same in every language |
| K6 | `reader/ReaderShareSheets.kt` `LyricCardPreview` | P3 | A failed preview render (out of memory on `Dispatchers.Default`) is not caught | Noted: the preview bitmap is small (scaled to the 318 dp box) |
| G1 | `settings/SettingsScreen.kt` `CustomTextSizeDialog` (Settings and the reader) | P2 | The field opened with the cursor before "22": a first digit made three digits and was silently ignored (the field takes two) | Size selected on open, so typing replaces it; `rememberSaveable` keeps the typing on rotation; `CustomTextSizeDialogTest` — #148 |
| G2 | `settings/SettingsScreen.kt` About | P3 | `books()` (a new Room flow) was called on every recomposition | Flow remembered (as L2) — #148 |
| G3 | `settings/StyleCustomizerScreen.kt` corner tiles | P3 | "12dp" built in code | `customizer_corner_value` string — #148 |
| G4 | `settings/AppUpdateSheet.kt` `UpdateLink` | P3 | 44 dp tall custom clickable | 48 dp — #148 |
| G5 | `settings/SettingsScreen.kt` dialog focus (scan S3) | — | `LaunchedEffect(Unit) { focus.requestFocus() }` | No change: right for a dialog that opens once |
| G6 | `data/prefs/SettingsStore.kt` `UiStyle`, `FontPreset`; `domain/UiVariantModels.kt` option enums | P3 | About 80 option names and subtitles shown in Settings, Theme and the Customizer are English literals in data / domain code (against "every UI string in strings.xml") | Step 3: map each enum to `@StringRes` in `ui/` (font family names stay literal) |
| G7 | `settings/*` writes | P2 | Every settings write is `scope.launch { store.setX() }` in a composable scope with no error handling: a DataStore `IOException` crashes the app, and leaving the screen can cancel a write | Step 2 (settings write path, with V8) |
| G8 | `settings/SettingsScreen.kt` version | P3 | The "unknown" version fallback is an English literal | Noted (Step 3 strings sweep) |
| G9 | `settings/*` popups, Customizer discard dialog | P3 | `remember` state: rotating closes an open sheet or dialog | Noted (as R15) |
| G10 | `settings/AppUpdateSheet.kt` download | P3 | The download lives in the sheet's scope: rotating or leaving Settings cancels it without a word | Step 2 (`AppUpdater`) |
| G11 | `settings/AppUpdateSheet.kt` errors and links | P3 | Shows `Error.message` / `Failed.message` from the updater as is, and opens `releasePageUrl` taken from the network | Step 2: check the messages are user text and the URL is on github.com |
| G12 | `settings/AboutSheets.kt` `AboutSheet` | P3 | Seeds the first open book by writing state during composition | Noted: one extra recomposition, guarded by `seeded` |
| G13 | `settings/AboutSheets.kt` `LicenceBody` | P3 | A failed read of a bundled licence leaves the spinner up | Noted (bundled raw resource) |
| G14 | `settings/SettingsSheetParts.kt` `SoftPill` (34 dp) | P3 | Drawn under 48 dp (as C5) | Noted |
| G15 | `settings/AboutSheets.kt` `openWebPage` | P3 | Fails silently when no browser can open the link | Noted |
| G16 | `settings/StyleCustomizerScreen.kt` `CustomizerCard` title row | P1 | Found by the 1.11 tour (`fs2.0/23a_style_customizer_surface`): at a 200 % font the preset note ("Preset default · Liquid Glass") took the whole row and squeezed the card title to one letter a line | Title and note in a `FlowRow`: the note moves under the title when they do not fit; `CustomizerLargeTextTest` — #151 |
| X1 | `res/values*/themes.xml` launch theme | P3 | No night variant: on a phone in dark mode the launch screen flashes the light logo sky before a dark app | Night launch theme and splash, logo on its sky disc (D-121) — #155; from Android 13 it follows the chosen style (D-123) — #157 |
| X2 | `res/values/strings.xml` (lint `PluralsCandidate` ×6) | — | `%d` followed by words | No change: these counts are never 1 (font families, import cap, ±10 s steps) or need no plural ("and 2 more") |
| X3 | `favourites/FavouritesScreen.kt` segment bar (lint `UseOfNonLambdaOffsetOverload`) | P3 | Animated `offset`/`width` read in composition: the row recomposes each frame of a 300 ms slide | Noted (Step 3 performance list) |
| X4 | lint `UseKtx` ×6, `ModifierFactoryExtensionFunction` (`NumberPadSheet.kt`) | P3 | Style warnings | Step 3 code cleanup |
| X5 | lint `OldTargetApi`, `InlinedApi` (`AppUpdater`), `ChromeOsAbiSupport`, version updates | — | Build-level warnings | Step 2 |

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

**Plan** (written 2026-12-17, before the Step 2 work; one area at a
time, each: read → findings (prefix per area) → fix PR with tests →
tick). Items already routed here from Step 1 are named in brackets.

- [x] 2.1 Domain (`D`; D1, #149) — `domain/*`, `domain/model/*`: pure Kotlin (no
      Android imports), edge cases (empty, huge, non-ASCII input),
      every file has a JVM test; user text kept out of domain code
      [G6, `UpdateArchiveCheck` / updater messages].
- [x] 2.2 Databases (`B`; B1–B2, #149) — `data/db/*`: `HymnDb` has no migration or
      destructive fallback (its rows are rebuilt from the pack — a
      fallback is safe because an empty table re-imports); `UserDb`
      migrations 1→2→3 against the exported schemas
      (`UserDbMigrationTest`); indices, FTS, transactions.
- [x] 2.3 Repository and import (`I`; I1–I3, #149) — `HymnRepository` (caches,
      `@Volatile` fields, transactions, the doubled KDoc above
      `isImported`), `data/pack/*` (pack validation, size limits,
      `PackImportSafetyTest`), the startup import and its error text
      (shown raw on About) [R7 reader `Failed` message].
- [x] 2.4 Settings store and the write path (`W`; W1–W2, #149) — DataStore has no
      `corruptionHandler` and its `data` flow no `catch`: a corrupt or
      unreadable `settings.preferences_pb` would crash every launch.
      UI writes run in composable scopes with no error handling
      [G7, V8]: move them to the container's process scope with one
      error path.
- [x] 2.5 Updater (`U`; U1–U4, #149) — `data/update/AppUpdater`: HTTPS + host
      allowlist on every hop, size + SHA-256 + package/versionCode/
      signer checks (read: sound); user-facing messages are English
      literals and raw `e.message` [G11]; the download dies with the
      sheet [G10]; `ACTION_MANAGE_UNKNOWN_APP_SOURCES` on API 24–25
      (lint `InlinedApi`); progress written from the IO thread.
- [x] 2.6 App shell and DI (`H`; H1, #149) — `KukiLabuApp`, `di/AppContainer`,
      `MainActivity` (deep links: the `kukilabu://` scheme is
      BROWSABLE, so any web page can open it — only `search` and
      `favourites` may do anything) [A3].
- [x] 2.7 Manifest and platform security (`M`; M1, #149) — exported components,
      permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`), FileProvider
      paths (`shared_cards/`, `updates/`), backup and data-extraction
      rules (user.db with its WAL, the settings file), cleartext
      default, `enableOnBackInvokedCallback`.
- [x] 2.8 Build (`Y`; Y1–Y4, #149) — R8 keep rules (serialization, Room,
      bundled SQLite), signing configs and secrets, version code
      scheme, `targetSdk 36` vs `compileSdk 37` (lint `OldTargetApi`),
      release ABI filter (lint `ChromeOsAbiSupport`, D- note),
      deprecations (R16 `rememberModalBottomSheetState`), dependency
      updates lint lists (no new deps without a DECISIONS entry).
- [x] 2.9 Tools (`O`; O1, #149) — `tool/*.py`, `tool/*.sh`: input validation,
      exit codes, path handling, are their tests run in CI.
- [x] 2.10 Workflows (`F`; F1–F2, #149; F3 found in Step 3) — `ci.yml` has no `permissions:` block
      (default token scope) and runs twice per PR push (`push` on
      `work/**` + `pull_request`); action pinning (release / test-apk
      pin SHAs, ci / tour use tags); secrets only in release jobs;
      artifact retention; the hung API 24 run (open question).
- [x] 2.11 Test coverage (`Z`; Z1, #149) — map unit vs device tests per
      area, list gaps, add tests where a Step 2 fix lands.
- [x] 2.12 Verification (#149) — local `lint test assembleDebug`, CI green,
      findings table complete, Step 2 ticked.

- [x] Step 2 plan pushed
- [x] Step 2 audit and fixes (#149)

### Step 2 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |
| W1 | `data/prefs/SettingsStore.kt` DataStore | P1 | No `corruptionHandler` and no `catch` on reads: a settings file that cannot be parsed (torn write, bad restore) or an I/O error on read crashed every launch | `ReplaceFileCorruptionHandler` → empty settings (the defaults); reads catch `IOException`; `SettingsCorruptionTest` (JVM) — #149 |
| W2 | UI writes (`ui/settings`, `ui/reader`, `ui/setlists`, `ui/favourites`, `ui/search`) [G7, V8] | P2 | User writes ran in composable scopes with no error handling: a storage error (full disk) crashed the app, and leaving the screen right after a tap could cancel the write | `AppContainer.write`: process scope on `Main.immediate` (writes keep their order), errors logged; every fire-and-forget write uses it (41: the Settings, Reader and Setlists screens and the Favourites, Reader and Search ViewModels, whose scope also ends with the screen); `AppWritesTest` (device). Launches that need a result on screen (Reset's Undo, new / imported setlist, Play, Customizer Apply then back) stay in the screen scope — #149 |
| B1 | `data/db/HymnDb.kt` | P2 | No migration path and no fallback: a future version bump without a migration would crash at open | `HymnDb.open` with `fallbackToDestructiveMigration(dropAllTables = true)` — safe because an empty table re-imports at start; user.db keeps strict migrations; `HymnDbFallbackTest` (device) — #149 |
| F1 | `.github/workflows/ci.yml` | P2 | No `permissions:` block: the job token had the repository's default scope | `contents: read`; `concurrency` cancels a superseded run on the same branch (never on main) — #149 |
| F2 | `.github/workflows/ci.yml` triggers | P3 | `push` on `work/**` plus `pull_request` runs every PR push twice (double emulator time; a flaky emulator download in one copy turns the PR red) | `push` on main only; PRs run once (D-119) — #153 |
| F3 | `.github/workflows/test-release-build.yml` | P3 | Disabled in the repository settings and obsolete by its own comment, yet it reads the release keystore secrets with tag-pinned actions and no `permissions:` block | Deleted at the owner's request (D-118) — #152 |
| D1 | `domain/*` | — | Pure Kotlin (no Android imports); every file has a JVM test | No change; user text in domain code is G6 / U1 |
| B2 | `data/db/UserDb.kt` | — | Migrations 1→2→3 checked against exported schemas (`UserDbMigrationTest`), no destructive fallback | No change (right for user data) |
| I1 | `data/HymnRepository.kt` | P3 | Two KDoc blocks stacked above `isImported` (the first describes `importIfChanged`) | Step 3 doc cleanup |
| I2 | `data/pack/PackImporter.kt` | — | Bundled pack only (no outside import); one immediate transaction; FTS ensured first | No change |
| I3 | `di/AppContainer.kt` startup import, `reader/ReaderScreen.kt` `ReaderLoad.Failed` [R7] | P3 | Raw exception text shown to the user (About, reader) | Noted: shown only on failure paths; map to plain messages in Step 3 strings sweep |
| U1 | `data/update/AppUpdater.kt`, `domain/AppUpdateModels.kt` [G11] | P3 | Updater messages are English literals in data / domain code plus raw `e.message` | Noted (Step 3 strings sweep); `releasePageUrl` is already limited to this repo's releases page |
| U2 | `data/update/AppUpdater.kt` (lint `InlinedApi`) | — | `ACTION_MANAGE_UNKNOWN_APP_SOURCES` exists from API 26 | No change: `canRequestPackageInstalls()` is true below API 26, so the intent is never sent there |
| U3 | `data/update/AppUpdater.kt` | — | HTTPS only, host allowlist on every redirect hop, no credentials / odd ports, size cap, SHA-256 from `SHA256SUMS.txt`, then package + higher versionCode + shared signer; system installer only | No change (sound) |
| U4 | `settings/AppUpdateSheet.kt` download [G10] | P3 | The download lives and dies with the sheet | Noted: a download that outlives the screen needs a foreground service or WorkManager (a new dependency → DECISIONS entry first) |
| H1 | `MainActivity.kt`, `AppNav.kt` deep links | — | The `kukilabu://` scheme is BROWSABLE; `handleDeepLink` acts only on the two declared links (search, favourites) | No change |
| M1 | `AndroidManifest.xml`, `res/xml/*` | — | One exported activity (launcher + deep links); FileProvider not exported, two cache paths; cleartext off by default (target ≥ 28); backup = user.db + settings only | No change. Check a real restore once with `bmgr` (user.db in WAL mode) — owner device task |
| Y1 | `app/build.gradle.kts`, `proguard-rules.pro` | — | Release: R8 + resource shrinking, keep rules for serialization / Room / bundled SQLite; signing from env or `keystore.properties`; version code from `appVersionName` | No change |
| Y2 | `app/build.gradle.kts` (lint `OldTargetApi`) | P3 | `targetSdk 36` while `compileSdk 37` | Owner decision: move to 37 after a device pass on Android 17 |
| Y3 | lint `NewerVersionAvailable`, `GradleDependency`, `AndroidGradlePluginVersion` | P3 | Kotlin 2.5.0, Compose BOM 2026.12.00, Haze 2.3.0, Gradle 9.9.4 are out | One update PR per dependency, each with CI (Step 3 plan) |
| Y4 | Kotlin compiler warnings [R16] | P3 | The value-based `BasicTextField` (Search field) and `rememberModalBottomSheetState` are deprecated in the current Compose; one always-false condition (`SearchScreen`), one needless `!!` (`LyricCardRenderer`) | Step 3 plan: move the Search field to `TextFieldState` with `SearchFieldTest` guarding Q1; the rest in a warning sweep |
| O1 | `tool/*` | — | `validate_data`, `test_release_rule`, `test_chord_rule`, `subset_fonts --check`, `check_release_pack` run in CI; `pack_data` runs in the Gradle build; `ocr_import.py` is an offline helper without a test | Noted (P3) |
| Z1 | tests | P3 | JVM tests cover every domain file and the codecs; device tests cover FTS, pack import safety / re-import, user.db migrations, setlist transactions and about 60 UI flows. Gaps: the updater's network path (no fake server), the startup import failure path | Noted for Step 3 test plan |

## Step 3 — Repo quality report

The detailed plan is written and pushed here before Step 3 starts.
Outcome: `docs/REPO-QUALITY-REPORT.md` (English) — architecture,
design system, module boundaries, core, docs cleanup, code cleanup,
test strategy, CI — with a prioritised plan and recommendations; a
Burmese summary goes to the owner in chat.

**Plan** (written 2026-12-17, before the Step 3 work; the report is
written from the Step 1 and 2 findings plus fresh measurements, every
claim names its file or number so it can be checked):

- [x] 3.1 Inventory — lines per layer (`ui`, `domain`, `data`, `di`),
      the largest files, unit / device test counts, docs sizes, CI
      job times (from the last green runs).
- [x] 3.2 Architecture and module boundaries — one `app` module, manual
      DI (`AppContainer`), `ui` → `HymnRepository` / `SettingsStore` →
      Room / DataStore, Navigation Compose; is a module split worth it
      now (build time, ownership) or later.
- [x] 3.3 Design system — `UiStyleSpec` / variants / tokens, type
      roles vs literal sizes [R10], user text in data / domain enums
      [G6, U1], the open theme question [T1], `T2`.
- [x] 3.4 Core — state ownership (ViewModel vs composable), saved state
      [V7, R15, Q3], `SetlistAutoAdvance` singleton [R11], the write
      path (W1, W2), error messages [I3, R7], A3.
- [x] 3.5 Big files — split candidates (Customizer, Reader, UiStyleSpec,
      Settings, Search, ReaderSheets) and how to split without
      behaviour change.
- [x] 3.6 Docs cleanup — what each doc is for, size of `DECISIONS.md`,
      files outside `docs/`, duplicated or stale text [I1].
- [x] 3.7 Code cleanup — dead code [C4], lint ignores, compiler
      warnings [Y4, R16], small-target controls [C5, Q4, R9].
- [x] 3.8 Tests and CI — coverage map and gaps [Z1], flake sources
      (emulator image download, hung API 24 run), double runs [F2],
      dependency update routine [Y3], targetSdk [Y2].
- [x] 3.9 Security, performance, accessibility — one summary each
      from Steps 1–2 (U3, M1, H1, W1; T2, X3, R12; 48 dp, R13).
- [x] 3.10 Plan — Now / Next / Later with size and risk, plus the
      owner questions; the report links back to the findings here.
- [x] 3.11 Verification — `markdownlint-cli2` on the report, every
      file path in it exists, PR CI green.

- [x] Step 3 plan pushed
- [x] Report written and pushed (`docs/REPO-QUALITY-REPORT.md`, #150)

## Step 4 — Delta audit (#157–#209)

Before hymn updates ship (2026-12-19): everything merged since the
Step 1–3 audit (#157–#205: launch screen, icons, reader dock, chords,
backup, Drive sync, Aa sheet, Customize, app icon) and the hymn data
work (#206 release environment, #207 private data, #208 sealed packs,
#209 hymn updates). Method: static scans (network code outside the
allowed files, `runBlocking` / `GlobalScope`, hardcoded UI text, `!!`
and unguarded `first()`, logging of tokens or accounts, exported
components, backup rules), lint (0 errors), full JVM suite, and a line
read of the data-safety paths: backup parse and restore, the Drive
client and one sync, the startup import, and all hymn update code.

- [x] 4.1 Scans and lint — no network code outside `AppUpdater`,
      `HymnDataUpdater` / `GitHubHttps` and `DriveAppFolder`; no
      `runBlocking`, hardcoded UI text or token logging; the `!!` and
      `first()` found are guarded; four unused strings (N3).
- [x] 4.2 Backup and Drive sync read (#174, #175, #178, #180) — no change.
- [x] 4.3 Hymn data and updates read (#206–#209) — N1, N2.
- [x] 4.4 Verification — `./gradlew test assembleDebug packReleaseHymns
      lintDebug` and `assembleRelease` local, tool tests, CI green (#209).

### Step 4 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |
| N1 | `data/HymnRepository.kt` `importIfChanged` | P2 | Search switched to the new pack's normalization before the import ran; with Settings › Hymn updates an import can fail after the app is running (full disk), and search then normalized queries with the failed pack's map over the old rows | Normalization set only after the import commits; `PackImportSafetyTest.failedImport_keepsRowsAndTheirSearchNormalization` — #209 |
| N2 | `di/AppContainer.kt` `installHymnUpdate` | P3 | Failing to keep the downloaded copy after a successful import reported "Couldn't add the new hymns — unchanged" although the hymns had changed, and the new import key was never saved | Import key saved right after the import; keeping the copy is best effort (logged; the next start then uses the bundled pack and the update can be downloaded again) — #209 |
| N3 | `res/values/strings.xml` | P3 | Four strings left unused by #162, #190 and #192 (`reader_header`, `reader_theme`, `reader_repeat_chorus`, `lyric_card_colour`; lint `UnusedResources`) | Removed — #209 |
| I1 | `data/HymnRepository.kt` | P3 | (Step 2, still open) two KDoc blocks stacked above `isImported` | `importIfChanged`'s KDoc moved to it — #209 |
| N4 | Backup (`domain/Backup.kt`, `data/UserBackup.kt`) | — | Size and row caps before parsing; only whitelisted settings travel (never the import key); a restore only adds | No change |
| N5 | Drive (`data/sync/DriveAppFolder.kt`, `DriveSync.kt`) | — | Fixed HTTPS base, no redirects, capped replies, token fetched per call and never logged; the file is listed again before upload, a deleted marker stops other phones, a newer format stops | No change |
| N6 | Manifest and backup rules | — | Launcher aliases exported only for their LAUNCHER filters; FileProvider not exported; `hymns.db` and the kept hymn update (`noBackupFilesDir`) never backed up | No change |
| N7 | Lint `PluralsCandidate` | — | The counts flagged are a font-family total, 10-second steps and a version number — never a singular | No change |

## Step 5 — Review of the external audit, before v1.0

Before tagging v1.0 (2026-12-20): an outside audit (22 findings) was
checked line by line against `4975eb6` (#222), and a second read of
the update, restore, share and navigation code added five more
(S12–S16). Confirmed findings are fixed below, one PR per area;
everything else is recorded with the reason it stays.

- [x] 5.1 Update downloads: one tap cancels, a missing signature is refused (S1, S2) — #223
- [x] 5.2 Chord share and settings restore (S5, S6, S12) — #224
- [x] 5.3 Search caches publish as one value (S3, S4) — #225
- [x] 5.4 One read transaction for sync and backup rows (S7) — #226
- [x] 5.5 Polish: account card, storage message, debug shortcuts, version comment (S8–S11) — #227
- [x] 5.6 Verification — local `./gradlew lintDebug test assembleDebug`
      on main after #228 (482 JVM tests, lint 0 errors); CI build and
      ui-tests (API 24, 36) green on #223–#228.

### Step 5 findings

| ID | Where | Sev | Finding | Fix |
| --- | --- | --- | --- | --- |
| S1 | `update/GitHubHttps`, `update/AppUpdater`; `settings/HymnDataSheet`, `AppUpdateSheet` | P1 | Cancellation was checked only before each blocking read, and progress was set from the download's thread: a report after Cancel put the sheet back to Downloading | Check after each read; progress applied on the sheet's scope only while the download runs — #223 |
| S2 | `update/HymnDataUpdater` `check` | P2 | A missing `manifest.json.sig` (404) read as Up to date and hid a publishing mistake (never installed: fail-closed) | Missing signature → `Refused(NOT_SIGNED)`; missing manifest stays Up to date — #223 |
| S3 | `domain/Normalize` | P2 | Sorted-variant cache published as two `@Volatile` fields: an import and a search could pair one map with the other's entries | One immutable holder — #225 |
| S4 | `data/HymnRepository` vocabulary, no-space index | P3 | Vocabulary tagged with the map read after building it; both cache pairs published as two fields | Holders; `didYouMean` snapshots the map once — #225 |
| S5 | `reader/ChordFiles` `share` | P2 | A write error (full disk) crashed the app | Share reports failure; snackbar — #224 |
| S6 | `prefs/SettingsStore` `restoreBackupValues` | P3 | A backup with no known setting still reset looks and reading | Nothing changes unless one known setting has its type — #224 |
| S7 | `data/HymnRepository` `syncRows`, `backupRows` | P3 | Rows read outside one transaction: a write in between could give a torn snapshot | One transaction — #226 |
| S8 | `settings/AccountCard` | P3 | Delete cloud backup ran in the card's scope; the account picker was lost on rotation; Sign out stayed enabled while busy | App scope; saved picker; Sign out disabled while busy — #227 |
| S9 | `update/AppUpdater` | P3 | A full disk while saving the APK said the connection dropped | Own message — #227 |
| S10 | `src/debug/res/xml/` | P3 | No debug copy of `shortcuts_book_music.xml` (the dev build's package) | Added — #227 |
| S11 | `gradle/libs.versions.toml` | P3 | Comment says Kotlin is held at 2.3; it is 2.4 with KSP 2.3 | Comment — #227 |
| S12 | `prefs/SettingsStore` `restoreBackupValues` | — | Reported: a backup without per-hymn auto-scroll times wipes the phone's. Not so: the reset skips that key (`Keys.resettable - Keys.perSongAutoScroll`) | No change; pinned by a test — #224 |
| S13 | `update/HymnDataUpdater` `download` | P3 | The pack (≤ 8 MB) is read whole into memory to open it; fine for today's pack, worth streaming if packs grow | After v1.0 |
| S14 | `settings/AboutSheets` `openWebPage` | — | Reported: no browser crashes "View release". It is wrapped in `runCatching` | No change |
| S15 | `AppNav` reader `onOpenHymn` / `onJumpToHymn` | — | Reported: a double tap on ⏭ navigates twice. Both pop the reader first (`popUpTo(READER) inclusive`), so the stack stays one reader deep; at worst the same hymn opens twice | No change; device check after v1.0 |
| S16 | Workflows | P3 | `release.yml`, `test-apk.yml`, `pages.yml` pin v4 actions, `ci.yml` v5 | After v1.0, with a test-APK dry run |
| — | Auto Backup (WAL), `lowercase()`, `SyncRows.write`, `HymnDataStore.save`, `AppTextScaleFade`, `BackupFiles` size, `songCount` | — | Checked: Android adds `-wal`/`-journal` to database includes; Kotlin's `lowercase()` is locale-invariant; the rest are by design or measured first | No change (`songCount` display after v1.0) |

## Open questions for the owner (not acted on until answered)

- ~~**App text size above Android's 200 %.**~~ Answered 2026-12-17: cap
  the product at 200 %; App text size never lowers the phone's own size
  (D-120) — #154.
- ~~**A hung instrumented run.**~~ Answered 2026-12-17: stop the run
  after a time limit (20 min), name the last test started, run once
  more; red with the test's name if it hangs again (D-119) — #153.
- ~~**Local Android SDK.**~~ Answered 2026-12-17: the owner asked for
  the JDK and Android SDK to be installed; local Gradle runs first, CI
  stays the merge gate.
- ~~**Launch screen in dark mode (X1).**~~ Answered 2026-12-17: a dark
  launch background in `values-night` and `values-night-v31`, the logo
  kept on its own sky as a round disc (D-121) — #155.
- ~~**CI runs twice per PR push (F2).**~~ Answered 2026-12-17: drop
  `work/**` from `push`; PRs run once, main still runs on push
  (D-119) — #153.
