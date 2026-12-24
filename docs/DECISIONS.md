# Decisions

Numbered, dated, append-only: a newer entry that names an older one
supersedes it; no entry is deleted or renumbered. Code cites entries as
D-n. Entries were shortened on 2026-12-20 (D-193); the full original
text of any entry is in git history.

- **D-1 (2026-12-01)** Framework: Kotlin + Jetpack Compose, native Android.
  Flutter dropped once iOS became browser-only: native gives the smallest
  APK and best performance on the target phones.
- **D-2 (2026-12-01)** Platforms: Android app now; a plain-web PWA later
  sharing the same data. No App Store; no Flutter Web.
- **D-3 (2026-12-01)** Distribution is GitHub-first: signed APK on GitHub
  Releases, PWA on GitHub Pages. Play Store optional, undecided.
- **D-4 (2026-12-01)** minSdk 24 (old phones), targetSdk 36, compileSdk 37.1.
- **D-5 (2026-12-01, amended same day)** Versions pinned in
  gradle/libs.versions.toml (Compose BOM 2026.11.01, AGP 9.5.3, Room
  2.8.5, sqlite-bundled 2.7.1, DataStore 1.3.0, Navigation 2.10.2,
  kotlinx-serialization 1.10.0); Kotlin 2.3.21 with KSP 2.3.14.
  Kotlin part superseded by D-18.
- **D-6 (2026-12-01)** Storage: Room + FTS5 with BundledSQLiteDriver
  (FTS5 on old devices) and the trigram tokenizer (substring search).
- **D-7 (2026-12-01)** Fonts: one bundled open-licence Latin font. Thadou
  is basic Latin, so no Latin Extended and no runtime font download.
- **D-8 (2026-12-01)** Architecture: one Gradle module, layered packages
  (ui / domain / data), MVVM + StateFlow, manual DI.
- **D-9 (2026-12-01)** Data layout: one JSON file per hymn text +
  manifest.json + per-book book.json; Work/Text/Entry model (after
  Zaideih). A Gradle task packs data/ into one asset.
- **D-10 (2026-12-01)** Licences: code Apache-2.0. Lyrics are not covered;
  every book has a rightsStatus and only settled books ship in releases.
- **D-11 (2026-12-01)** Signing: one release keystore, offline, two
  backups. No Play App Signing safety net — losing it strands every user.
- **D-12 (2026-12-01)** Hymn content and user data in two Room databases:
  hymns.db is replaced on data updates; user.db is never touched by them.
- **D-13 (2026-12-01)** English UI, Thadou content; every UI string a
  resource so a Thadou UI needs no code change.
- **D-14 (2026-12-01)** Package name com.kukilabu.app (permanent after
  v1.0). Wording superseded by D-17.
- **D-15 (2026-12-01)** Releases ship without R8 until the reader passes
  the device pass; enabling R8 is a named pre-v1.0 task (done in D-26).
- **D-16 (2026-12-01)** The FTS5 table is raw DDL (HymnFtsSchema +
  triggers, DAO via @RawQuery), not a Room entity: Room 2.x has no @Fts5
  (CI runs #2–#3). D-6's intent unchanged; Room 3.0 is a later decision.
- **D-17 (2026-12-02)** applicationId stays `com.kukilabu.app`; source
  root stays `com.kukilabu` (independent in AGP). Because they differ,
  manifest class names stay fully qualified (CI run #7).
- **D-18 (2026-12-02)** Kotlin 2.4.21 with KSP 2.3.14 (KSP and Kotlin
  lines are decoupled since KSP 2.3.0), kotlinx-serialization 1.13.0,
  Gradle 9.9.3; AGP stays 9.5.3. Supersedes D-5's Kotlin part.
- **D-19 (2026-12-02)** Navigation, favourites and history key on the
  entry (bookId, number), never the bare text ID — one text can be in
  several books. user.db v2 (drop and recreate; nothing released yet).
  Favourites read in book + number order; Prev/Next skip numbering gaps.
- **D-20 (2026-12-02)** Writer and composer are person objects
  `{name, alsoKnownAs}` end to end (JSON, pack, app); the UI shows
  `name`, search indexes every alias.
- **D-21 (2026-12-02)** Release rule is exclusion, not failure: unsettled
  books may live in the data; `--release` packing leaves them and their
  exclusive songs out. Property part superseded by D-27.
- **D-22 (2026-12-02)** Room 3.0 migration is its own gated phase, not a
  drive-by bump (artifact rename, suspend DAOs, SQLiteConnection,
  RoomRawQuery). Gates: golden search before/after, a migration test,
  full CI. Until then Room 2.8.5 with the D-16 design.
- **D-23 (2026-12-02)** D-7's font is Noto Sans Regular/Bold (OFL 1.1,
  licence in docs/licenses/); Theme.kt references weights only.
- **D-24 (2026-12-02)** One maintainer + AI workflow: feature work on
  work/<slug> branches and PRs; build fixes for a red CI may land
  directly on main.
- **D-25 (2026-12-02)** `room-testing` (androidTest only) arrives early
  for the user.db migration test: MigrationTestHelper with
  BundledSQLiteDriver against the committed schemas.
- **D-26 (2026-12-12)** Dual-audience plan: default elder-friendly AAA
  themes untouched; opt-in theme studio, per-song auto-scroll (user.db
  v4), focus mode, lyric card and collections added in the same layers.
  CI greps architecture (`domain/` no `android.*`, `ui/` no Room/DAO).
  Releases enable R8 + resource shrinking with keep rules in
  `app/proguard-rules.pro`.
- **D-27 (2026-12-12)** Containment of unsettled content (it had reached
  Pages and 170 CI artifacts): (1) the pack is generated per variant
  under `app/build/` and never committed; every release variant packs
  `--release`; (2) debug builds use the `.dev` suffix; (3) public CI
  uploads no APKs, artifacts keep 7 days; (4) release.yml checks the pack
  inside the APK (`tool/check_release_pack.py`) and CI proves the rule on
  a mixed fixture (`tool/test_release_rule.py`).
- **D-28 (2026-12-12)** Re-import on content change, not only on a higher
  dataVersion. `pack_data.py` writes `packMode` and `contentHash`; the app
  stores `<contentHash>:<INDEX_FORMAT>` (`HymnRepository.importKey`) and
  re-imports in one transaction when it changes (bump `INDEX_FORMAT`
  when `PackImporter` derives rows differently). user.db untouched.
  Test: `PackReimportInstrumentedTest`, `tool/test_release_rule.py`.
- **D-29 (2026-12-12)** Release version comes from the tag
  `vMAJOR.MINOR.PATCH`: versionName = tag without `v`, versionCode =
  MAJOR×10000 + MINOR×100 + PATCH (`-PappVersionName`); local builds are
  `0.0.0` (code 1). release.yml checks package, version and certificate
  (`RELEASE_CERT_SHA256`, set by the owner), that the top CHANGELOG
  section is the tag, and pins actions by SHA.
- **D-30 (2026-12-12)** Search filters by book in SQL and ranks every
  match before any cap (the old `LIMIT 60` dropped hits). Writer names
  are not lyrics when ranking (`SearchRank.lyricText`). The index stays
  one normalized string per hymn so phrases match across line breaks
  (`INDEX_FORMAT` 1). An unknown book code jumps nowhere.
  Test: `GoldenSearchTest`, `SearchLyricsWriterTest`,
  `FtsSearchInstrumentedTest` (every golden query × every book filter).
- **D-31 (2026-12-12)** Setlist writes (delete, remove, move, add,
  import) each run in one immediate transaction. Lookups batch ≤ 900
  keys. Shared text ≤ 64 KB, ≤ 500 entries, names trimmed to 100 chars
  (`SetlistShare.MAX_*`). Foreign-key cascade deferred to a versioned
  migration. Test: `SetlistShareTest`, `SetlistTransactionsInstrumentedTest`.
- **D-32 (2026-12-12)** Startup import runs once per process in
  `AppContainer`'s scope (rotation neither cancels nor restarts it),
  serialized by a mutex. `hymns-pack.meta.json` lets an unchanged launch
  skip parsing the pack; a bad sidecar falls back to the pack.
  `HymnFtsSchema.ensure` runs once per database. Cancellation is
  rethrown, never shown as an error.
- **D-33 (2026-12-12)** Hymn of the day covers every entry: the daily step
  is the first number from 264 up coprime with the entry count
  (`DailyHymn.stepFor`, fixture `test-data/daily-hymn.tsv`). Highlights
  fold ’ ‘ ʼ to ' one-for-one.
- **D-34 (2026-12-12)** Updater URLs are parsed, not prefix-matched: an
  asset URL must be exactly `…/Kuki-Labu/releases/download/<tag>/<asset>`
  with plain segments; every hop rejects credentials and non-443 ports.
  Rate limits (403/429) say how long to wait. Before installing,
  `UpdateArchiveCheck` checks package, higher versionCode and shared
  signing certificate, else deletes the file with the reason.
- **D-35 (2026-12-12)** The reader always ends in a state: a key the pack
  lacks shows "not in this version of the hymn book" with Back; a failed
  read shows why. History records only hymns that opened.
  Test: `ReaderNotFoundTest`.
- **D-36 (2026-12-12)** Sliders save once, on release
  (`StyledSlider.onValueChangeFinished`); the value lives in local state
  while dragging.
- **D-37 (2026-12-12)** Companion PWA discontinued; repository private for
  a while (owner). Free distribution of the printed book is not
  permission to republish it, so rights stay unsettled until the
  publisher agrees in writing. PWA, its Pages workflow and web tools
  removed; Android gates kept. Supersedes D-27's Pages holding deploy and
  the PWA parts of D-30 and D-33.
- **D-38 (2026-12-12)** New logo (open book with a music note on navy,
  source in `docs/brand/`); launcher icon generated from the SVG with a
  monochrome layer and PNG fallbacks for Android 7. Repository public
  again; release rule unchanged.
- **D-39 (2026-12-13)** Home redesign 1/3: titles shown in Title Case
  (`TitleCase.display`, leaves mixed-case titles alone; stored data
  unchanged). Library rows: number column (accent, tabular) + title (≤ 2
  lines), ≥ 52 dp, inside one rounded panel (`panelSegment`).
- **D-40 (2026-12-13)** Home redesign 2/3: book tabs with counts, a
  Continue card, 1–9 | A–Z toggle; Hymn of the day off by default (new
  key). "# Number" opens a keypad sheet that shows the title before
  opening ("No hymn 600" disables Open). Favourites tab becomes **Saved**
  (Favourites, Setlists, Collections, History); the setlist route is
  gone. Test: `NumberPadTest`.
- **D-41 (2026-12-13)** Home redesign 3/3: a fast-scroll rail for books
  of ≥ 40 hymns (fades 1.3 s after scrolling; labels by book size; bubble
  shows the top number), hidden from TalkBack; maps by item index. Each
  book × order keeps its own scroll position. Test: `LibraryScrollTest`.
- **D-42 (2026-12-13)** Search redesign: shared screen parts
  (`ui/components/ScreenParts.kt`); recent queries as chips; results
  grouped Hymn number (every book), In titles, In lyrics, Writer or
  composer, and **Ignoring spaces** (`SearchRank.TIER_NO_SPACE`,
  `domain/NoSpaceSearch.kt`; a separate call so golden ranking is
  unchanged). Groups show 25, then "Show all N". Snippets are lyric lines.
  Test: `NoSpaceSearchTest`, `GoldenSearchTest`, `SnippetTest`,
  `RecentSearchesTest`.
- **D-43 (2026-12-14)** Saved redesign: Favourites · Setlists · History.
  Collections folded into same-name setlists after import
  (`HymnRepository.mergeIntoSetlist`, `domain/CollectionsMove.kt`;
  repeatable, DataStore copy kept). Book order Houbungla, Ladeilhen,
  Lachom (`domain/BookOrder.kt`). Unfavourite and Clear history are
  undoable; history grouped Today · Yesterday · Earlier
  (`domain/HistoryDays.kt`). Setlists open inside the tab; rows reorder
  with Move up/down. Test: `CollectionsMoveTest`, `HistoryDaysTest`,
  `BookOrderTest`.
- **D-44 (2026-12-14)** Settings redesign: big title, a live Preview card,
  then Appearance · Reading · Auto-scroll · App groups of one-line rows.
  Font is a sheet (Font Studio screen gone). Line spacing is 1.3× · 1.5×
  · 1.8×. Reset to default sits last, asks first and clears only
  settings. Test: `ReadingFormatTest`, `SettingsScreenTest`.
- **D-45 (2026-12-14)** Reader redesign 1/3, top of the page: a floating
  top bar ← · number ▾ · Aa · ⋮ that collapses to a glass pill with the
  title and a progress line. Customize › Lyrics gets **Lyrics header**
  Compact (default) · Comfortable · Classic (`LyricsHeaderStyle`); Title
  and Sol-fa Style cards go (their enum fields stay so stored settings
  parse). Tapping the number opens the go-to-number keypad for this book;
  the pick replaces the current hymn on the back stack. **Aa** opens the
  Reading sheet; the page tint (`reader_background`) is the reader's own.
  **⋮** = Add to setlist · Lyric card · Share · Copy. Sol-fa is a chip
  "Doh is E♭ · m" (`domain/SolfaLine.kt`).
  Test: `SolfaLineTest`, `UiVariantModelsTest`, `ReaderTopBarTest`,
  `ReaderSolfaTest`.
- **D-46 (2026-12-14)** Reader redesign 2/3: verse badges (30 dp accent
  disc, TalkBack "Verse 2") in the default layout; wrapped lines hang
  in; stanzas 1.15 × text size apart; "⟳ Chorus" in sentence case.
  Repeated choruses fold to a pill after the first full one; Aa's
  **Repeat chorus in full** (`repeat_chorus_full`, off) shows them all.
  Night/pale tints adjust accent and meta colours.
  Test: `ReaderChorusTest`.
- **D-47 (2026-12-14)** Reader redesign 3/3: dock ♥ · ‹ n · ▶ Auto-scroll
  · n › · ⛶ (setlist neighbours during a run); ♥ confirms with Undo.
  ▶ turns the dock into the auto-scroll controls (per-hymn length, ±10 s);
  a touch or drag pauses; end, paging or a jump stops. Focus mode keeps
  one exit button. A setlist run shows "Name · 2 of 5" with Exit and a
  "Next in setlist" card (or "Setlist finished"). Add to setlist is a
  sheet. Long-pressing a verse or chorus opens its sheet (Lyric card ·
  Share text · Copy); a lyric card is one whole section. "Copied" toast
  only below Android 13.
  Test: `ShareTextTest`, `AutoScrollMathTest`, `ReaderDockTest`,
  `LibraryReaderSmokeTest`.
- **D-48 (2026-12-14)** Lyric card: the sheet previews the real image
  (`LyricCardRenderer`, off the main thread, same pixels as the PNG).
  Eight colours, three sizes — **4:5 Post** (default), 9:16 Story, 1:1
  Square; colour and size are remembered (`lyric_card_style`,
  `lyric_card_aspect`) only on Share. Lyrics at the biggest size that
  fits (66/76/58 px down to 34 px), else fade; small "Kuki Labu"
  wordmark. Layout maths in `LyricCardLayout`.
  Test: `LyricCardLayoutTest`, `LyricCardSheetTest`.
- **D-49 (2026-12-14)** Settings: Reading rows **Text & spacing** and
  **Auto-scroll** open sheets (changes apply at once; Done only closes).
  About, App updates and **Open-source licences** become sheets
  (`SettingsSheetParts`). About shows version, a **Data vN** chip and a
  credits row per book. Licence texts are offline in `res/raw` (Apache
  2.0, OFL 1.1 with every bundled font's copyright). App updates shows
  the D-34 states as cards; Cancel download deletes the part-file;
  leaving the sheet stops a download.
  Test: `UpdateFormatTest`, `SettingsScreenTest`.
- **D-50 (2026-12-14)** Test APKs: `test-apk.yml` builds the minified
  release type signed with a separate test key (`TEST_KEYSTORE_*`,
  `TEST_CERT_SHA256`) via `-PtestApk=true`, version `-test.<run>`; fails
  if signed with the production certificate. Test and production
  installs cannot update each other. Hymn part superseded by D-51.
- **D-51 (2026-12-14)** Test APKs carry every book in the data, like a
  debug build, and the workflow checks they do; the sample book and its
  tool options are removed. For owner and testers only, not for handing
  out. Amends D-27 (3).
- **D-52 (2026-12-14)** Real UI part 1 (large fonts on Library, Search,
  Saved, Settings): the fast-scroll rail is removed (supersedes D-41's
  rail) for a round **#** button opening **Jump to** (# Number keypad or
  A Letter grid, `domain/LetterJump`). Tab screens run under the floating
  dock (`LocalDockInset`, `fadeBottom`, `fadeEdges`). Favourites tip
  dismissal is stored (`favourites_tip_dismissed`). Settings rows stack
  the value when it does not fit. Reset to default confirms, then offers
  Undo (`resetAllToDefaults` / `restoreSettings`). UI tests tap tab rows
  via `performScrollToAboveDock` (tag `tab_dock`).
- **D-53 (2026-12-14)** Real UI part 2 (the lyrics page at large fonts):
  running dock **−10s / faster** · ❚❚ m:ss left · **+10s / slower**;
  paused dock ‹ · ▶ Resume · › · **× Stop** (amends D-47). Aa ordered
  Text size → Line spacing → Auto-scroll · this hymn (reset via
  `clearSongAutoScrollSec`) → Start delay → toggles → Look. "Comfortable"
  renamed **Roomy**. Sheets opaque. Lyrics run edge to edge under the
  bars. UI tests use `performScrollToAboveDock(rule,
  READER_DOCK_TEST_TAG)` (tag `reader_dock`).
- **D-54 (2026-12-14)** Real UI part 3 (owner's phone review): the **#**
  button really sits bottom right (`NumberFab` wraps the tooltip). Chips,
  tabs, toggle and sol-fa chip text grow only to 1.15× font scale; other
  text follows the full scale. The chip row spans the content width
  (`domain/ChipFit`). Sol-fa chip smaller (32 dp). Focus exit bottom right,
  fades after 3 s. Chorus mark is Repeat; default chorus band has a 4 dp
  accent bar (amends D-53). Settings › Appearance gets **Customize
  theme**. In focus mode the header shows "2 · HOUBUNGLA".
- **D-55 (2026-12-14)** Smaller APK: `tool/subset_fonts.py` subsets fonts
  to Latin + every character the data, strings and code use (HarfBuzz
  shaping of all lines unchanged; amends D-7's "no Latin Extended").
  Fonts with an OFL Reserved Font Name stay unmodified (IBM Plex, Lora,
  Merriweather, Playfair Display, Source Serif 4). CI runs
  `subset_fonts.py --check`. Releases carry arm64-v8a and armeabi-v7a
  only; debug keeps every ABI. Fonts 7.03 → 3.89 MB.
- **D-56 (2026-12-14)** Haptics: Settings › Appearance › **Haptic
  feedback** (`haptics_enabled`, on). `ui/components/Haptics.kt`:
  `LocalHapticsEnabled` and `rememberAppHaptics()` with kinds key, press,
  toggle on/off, segment, step, long press; the phone's Touch feedback
  setting still applies. Reset to default row slimmed to ~52 dp. The
  source line under the lyrics is removed (`READER_END_TEST_TAG` spacer
  stays); data keeps each source.
- **D-57 (2026-12-14)** Every theme passes its contrast floor, checked by
  `ContrastTest` (WCAG luminance, translucent tokens composited): lyrics
  ≥ 7:1; secondary, accent, `onPrimary`, pill, tab and badge text
  ≥ 4.5:1; reader tints in `ui/reader/ReaderPageColors.kt`. Thirteen
  pairs in seven presets were adjusted just enough, keeping hue (table in
  DESIGN.md). A token that misses a floor fails `./gradlew test`.
- **D-58 (2026-12-14)** Splash: `Theme.KukiLabu.Starting` (icon on navy
  `#00031F`; system splash on 12+, `drawable/splash.xml` below), no
  core-splashscreen dependency. Nothing is composed until settings are
  read (defaults after 1 s), so the first frame has the saved look. No
  pre-draw hold (it starved the Compose test clock).
  Test: `SplashTest`.
- **D-59 (2026-12-14)** `StyledSlider` shows a value bubble above the
  thumb while dragging (`valueLabel`); touch mapping fixed to the drawn
  track (`SLIDER_PAD_X`). Test: `StyledSliderTest`.
- **D-60 (2026-12-14)** Auto-scroll respects reduced motion: with
  animations off (`ui/components/ReduceMotion.kt`) it jumps about three
  lines at a time (`AutoScrollMath.REDUCED_MOTION_JUMP_LINES`), still
  ending on time. Test: `AutoScrollMathTest` (CI emulators run this path).
- **D-61 (2026-12-14)** Setlists reorder by dragging the handle (lift,
  swap past a neighbour's middle, edge auto-scroll); the order is written
  once on release in one transaction (`HymnRepository.reorderSetlist`)
  via `domain/SetlistOrder.reordered`, so a stale drag never adds, drops
  or repeats a hymn. A tap on the handle still opens Move up / Move down
  / Remove (TalkBack, Switch Access).
  Test: `SetlistOrderTest`, `SetlistReorderTest`.
- **D-62 (2026-12-14)** Setlist auto-advance: **Next setlist hymn
  automatically** (`setlist_auto_advance`, off). At a hymn's end the
  next-hymn card counts down one screen's worth of time
  (`AutoScrollMath.setlistAdvanceHoldSec`, 5–120 s), then opens the next
  hymn, which auto-scrolls via a one-shot hand-off (`SetlistAutoAdvance`).
  A touch cancels; the last hymn never counts down. ui-tests jobs time
  out after 30 min. Test: `AutoScrollMathTest`, `SettingsScreenTest`,
  `ReaderSetlistAdvanceTest`.
- **D-63 (2026-12-14)** The reader's largest text is tested:
  `ReaderFontScaleTest` opens a hymn at 40 sp with 200 % font scale and
  checks no lyric overflows and the top bar and dock stay on screen. The
  top bar's "Aa" is now fixed 18 dp. Long reader tests get a 4 min JUnit
  `Timeout`.
- **D-64 (2026-12-14)** Guitar chords. Data: optional `key`, `chords`
  (ChordPro per lyric line) and `chorusChords`, packed only when present
  (existing `contentHash` unchanged). `validate_data.py` fails a chord
  line whose text without [chords] is not its lyric line
  (`tool/test_chord_rule.py`). The app (`domain/ChordPro.kt`) shows
  chords only when every line matches. **Show chords · Key of G** toggle
  in Aa (off, app-wide, only on hymns with chords). Chords bold, accent,
  0.72 × lyric size, over their syllable; words wrap as units; TalkBack
  reads the lyrics only.
- **D-65 (2026-12-14)** Customize has one door: the Settings row
  "Customize theme"; the Theme screen is the style grid alone.
  Test: `SettingsScreenTest`.
- **D-66 (2026-12-14)** Logo on a light sky (owner chose mockup C): sky
  gradient `#E4F0FF` → `#F4EEFF` → `#FFF4F8`, note `#2447B8` → `#14286E`;
  adaptive background is the gradient, foreground the book and note;
  splash `#F2F0FF` with dark bar icons. App icon later changed by D-168.
- **D-67 (2026-12-14)** One keypad sheet: the Library's Jump to sheet is
  the number keypad only (D-52's letter jump and `LetterJump` removed);
  the reader's keypad gets the book chips too. A sideways swipe (56 dp or
  600 dp/s) steps to the neighbouring book, keeping the typed number.
- **D-68 (2026-12-14)** The lyrics page follows the finger: the
  neighbouring hymn's preview slides in; release past 35 % or a fling
  (800 dp/s) turns the page in 220 ms, else it springs back; rubber-band
  at the ends; reduced motion keeps the release-only 96 dp rule
  (`domain/PageSwipe.kt`). Hymn-to-hymn cross-fade 200 ms. Gesture
  detectors start undispatched so the first touch is not lost.
- **D-69 (2026-12-14)** Swipe between books in the Library: each book is
  a page of `CategoryPager` (`ui/components`) with its own list and
  scroll position; selection follows the pager only once it rests.
  Test: `LibraryScrollTest`.
- **D-70 (2026-12-14)** Same for Search filters and Saved tabs; each
  Search page runs its own query; an open setlist stays open on its page;
  a drag handle keeps its drag. Test: `CategorySwipeTest`.
- **D-71 (2026-12-14)** Screenshot tour for design reviews:
  `ScreenshotTour` (instrumented) saves every screen, sheet and dialog at
  font scales 1.0, 1.3, 2.0; runs only from the manual workflow, skipped
  in CI; artifact kept one day.
- **D-72 (2026-12-15)** One book bar everywhere (`StyledSegmentedTrack`
  `large`): Library, keypad sheet, Search and Saved filters; the chip row
  and `domain/ChipFit` are removed. Test: `BookBarTest`.
- **D-73 (2026-12-15)** Book bar segments 48 dp (track 52 dp); line
  spacing and start-delay choices match. Test: `BookBarTest`.
- **D-74 (2026-12-15)** Book bar labels grow with font size (14 sp,
  segments grow taller); when names do not fit, others go short (HBL,
  LDL, LCM; `domain/BookShortName`), then all, then scroll (`BarLabels`).
  Screen readers get full names. Supersedes D-54's 1.15× cap here.
  Test: `BarLabelsTest`, `BookBarLargeTextTest`.
- **D-75 (2026-12-15)** One sheet header, `SheetTitleBar`: title and a
  48 dp × (40 dp filled shape), ← where needed. More options, About and
  App updates get titles; keypad sheet titled "Hymn number". Sheet
  corners 28 dp. Test: `SheetTitleBarTest`.
- **D-76 (2026-12-15)** No close-only buttons in sheets (Done, Close,
  Cancel that only repeat ×); action buttons stay. Keypad Open is the
  54 dp sheet button. Test: `SettingsScreenTest`, `LibraryReaderSmokeTest`.
- **D-77 (2026-12-15)** One dialog style, `AppDialog`: frosted card,
  heading, optional body and `DialogTextField`, pill buttons side by
  side when they fit, else stacked with the action on top; Delete and
  Reset filled red. Test: `AppDialogTest`.
- **D-78 (2026-12-15)** Text roles in `AppType` with Material weights
  (owner chose proposal A): screen title 28/36 SemiBold; title 22/28
  SemiBold for sheets, dialogs and sub-screens; section, spaced caps,
  buttons, row lines. Sheet and dialog titles sit at the start (amends
  D-75, D-77). Bold only for hymn text, the reader number, Brutal and
  previews. All 20 families ship four weights (fonts 3.9 → 7.6 MB).
  Titles reworded to fit one line at 200 %. Test: `SheetTitleBarTest`.
- **D-79 (2026-12-15)** Page-by-page text check against Material 3 at
  100/130/200 %: roles body 16/24, supporting 14/20, label 14/20 Medium,
  caption 12/16. No control label cut with … at 200 %; shorter labels
  ("Repeat chorus", "Next hymn automatically", "Reset to 2:30"); `FitRow`
  drops labels that do not fit. Search hint "Number, title or lyrics";
  Saved's tabs scroll when too wide. Noto Sans removed (20 families).
- **D-80 (2026-12-15)** The picked font reaches list numbers and the
  Auto-scroll time (no bare text styles). Test: `PickedFontTest`.
- **D-81 (2026-12-15)** Roles take Material 3 sizes and line heights
  (owner chose C): section 16/24, spaced caps 12/16, buttons and tabs
  14/20 Medium, row line 16/24; no letter spacing except spaced caps.
  Test: `AppTypeTest`.
- **D-82 (2026-12-15)** Hand-set sizes outside the reader move onto
  roles; new **small label** 12/16 Medium (bottom bar, Custom pill, theme
  names, badges). Bottom bar labels grow only to 20 dp tall.
  Test: `BottomBarLabelTest`, `TextRolesInUseTest`.
- **D-83 (2026-12-15)** Big numbers on roles: **display** 45/52
  SemiBold (Auto-scroll time, typed keypad number, new version number)
  and **headline** 24/32 SemiBold (keypad keys; More options' number held
  at 24 dp, 22 dp for three digits). Top bar number 28 sp, 16 sp in the
  pill. No letter spacing on big numbers.
  Test: `AppTypeTest`, `BigNumbersTest`, `TextRolesInUseTest`.
- **D-84 (2026-12-15)** One book order everywhere: the repository hands
  books out in `domain/BookOrder.kt` order (Houbungla, Ladeilhen,
  Lachom); screens no longer sort. Test: `ReaderTopBarTest`.
- **D-85 (2026-12-15)** The bar follows a swipe at once: the pager
  reports the target page during the drag or from the fling; a short
  drag hands it back. Test: `CategoryPagerTest`.
- **D-86 (2026-12-15)** Settings has no Preview card (the Text & spacing
  sheet keeps one). Test: `SettingsScreenTest`.
- **D-87 (2026-12-15)** Screens slide (300 ms, right in / left out; Back
  reverses, predictive gesture drags it) instead of the 700 ms
  cross-fade and back-gesture zoom. Tabs cross-fade 150 ms; hymn to
  hymn 200 ms; reduced motion: none. Test: `NavMotionTest`.
- **D-88 (2026-12-16)** A chosen border, the Customizer's Reset outline
  and the swatch ring reach 3:1 on page and card (preset border moved
  toward ink only as needed; glass draws a chosen frame instead of its
  rim). The collapsed bar's pill becomes a plain fill when the page
  tint flips the text against the theme.
  Test: `CustomThemeRegressionTest`.
- **D-89 (2026-12-16)** The Customizer behaves like a settings form:
  tiles are a radio group ("Preset default" / "Use preset default");
  Back with unapplied changes asks "Discard theme changes?"; tiles drawn
  in the theme being made with 3:1 outlines; blur slider only for glass;
  retired options do not count as changes.
  Test: `CustomThemeRegressionTest`, `UiVariantModelsTest`,
  `SettingsScreenTest`.
- **D-90 (2026-12-16)** A chosen accent reaches everywhere the preset's
  did — chorus tint (kept ≥ 7:1 body / 4.5:1 accent), slider companion,
  accent icons — and only colours change (frames and sheens keep their
  form). Slider thumb dot turns black below 3:1.
  Test: `CustomThemeRegressionTest`.
- **D-91 (2026-12-16)** Number badge style and list density reach every
  hymn list (Compact/Cozy ∓ 4 dp). Number column as wide as the widest
  badge; tabular digits; TalkBack reads the number.
  Test: `HymnBadgeTest`, `HymnNumberColumnTest`.
- **D-92 (2026-12-16)** Customizer text on the roles, no "…" cuts, card
  titles are headings. Bottom bar tabs ≥ 48 dp, one spoken name each.
  Test: `DockTabTargetTest`, `SettingsScreenTest`.
- **D-93 (2026-12-16)** In non-default layouts the verse badge is the
  lyric accent's tint over its own page (accent if ≥ 4.5:1, else lyric
  text), grows with font size from 24 dp; split cards on a tinted page
  shift 6 % toward the text. Page colours named in `ReaderPageColors.kt`.
  Test: `ReaderLayoutColorsTest`.
- **D-94 (2026-12-16)** Customizer wording ("Custom" pill, sentence-case
  titles, strings in `strings.xml` except option names that name other
  products, pending an owner decision — issue #237). Stanza gap stays
  1.15 × text size. Width 0 before first layout counts as wide. DESIGN's
  contrast table re-run. Test: `SettingsScreenTest`.
- **D-95 (2026-12-16)** Hymn of the Day text on glass: each of title,
  subtitle and arrow keeps the hero colour only while ≥ 4.5:1 on the
  frosted tint and every sheen stop, else the theme's text colour.
  Contrast tests measure glass as painted; Sakura Blush selected tab
  `#B21757` → `#A81552`. Preset hero gradients: issue #238.
  Test: `CustomThemeRegressionTest`, `ContrastTest`.
- **D-96 (2026-12-16)** Accent text on its own tint falls back to a
  readable ink (`accentOnOwnTint`): verse disc, Swiss Mono top-bar
  number, Glass Orb play button, measured on each surface as painted.
  Test: `ReaderLayoutColorsTest`.
- **D-97 (2026-12-16)** Dock surfaces show on every theme: Neo-Brutal's
  dock fill is made solid; side buttons on light docks get a 1 dp edge
  at the lightest strength that reads 3:1. Test: `ReaderDockColorsTest`.
- **D-98 (2026-12-16)** Below Android 12 (no blur), glass paints a solid
  frosted scrim — the colour the contrast tests measure — so glass looks
  and reads the same everywhere. Test: `CustomThemeRegressionTest`.
- **D-99 (2026-12-16)** Picking the preset already in use keeps its
  customizations. Test: `PresetPickTest`, `PresetPickInstrumentedTest`.
- **D-100 (2026-12-16)** Saved customizations survive an unknown option
  value: unknown or missing values coerce to that option's default, the
  rest is kept; no migration. Test: `UiVariantModelsTest`.
- **D-101 (2026-12-16)** Standard-layer sizes come from `StyleMetrics`
  (Liquid Glass values; nothing moves). DESIGN rule: a theme's look may
  change how a box is painted, never the box.
  Test: `StyleMetricsBaselineTest`.
- **D-102 (2026-12-16)** A theme's type character lives in one
  `StyleType` (display weight or number font only; size and line height
  from the role). Test: `StyleTypeTest`.
- **D-103 (2026-12-16)** One `StyleShapes` table per theme for every
  control shape; values unchanged. Test: `StyleShapesCharacterizationTest`.
- **D-104 (2026-12-16)** Glass and decoration colours are tokens
  (`DecorColors`, standard light/dark sets). Test: `DecorColorsTest`.
- **D-105 (2026-12-16)** Glass sheets, dialogs and rims follow the
  palette (Liquid and Spatial Glass unchanged); sheet and dialog text
  ≥ 4.5:1. Test: `PaletteDecorTest`.
- **D-106 (2026-12-16)** The Liquid Glass card style and Glass Pill dock
  take the theme's colours; the mesh is built from the theme's canvas
  with accent glows faded to keep 7:1 / 4.5:1. Test: `PaletteGlassTest`.
- **D-107 (2026-12-16)** Linear aura and sheen follow the palette
  (Linear Dark unchanged). Test: `LinearSheenTest`.
- **D-108 (2026-12-16)** Themes share the Liquid Glass standard layer:
  a look may change painting, never size, position, inset, touch target,
  text size or line height; nine places fixed (editorial rows and dock,
  Linear/Cyber indicators, Swiss/Retro dots, Neo-Brutal row weight,
  "HYMN OF THE DAY · 7" label on every theme). Numbers drawn as text use
  tabular figures. Test: `StyleTypeRulesTest`,
  `StyleMetricsBaselineTest`, `PresetMetricsParityTest` (all 20 themes
  within 0.5 dp at font scale 1 and 2).
- **D-109 (2026-12-16)** Picking another preset resets the theme
  customizations but keeps reading choices and list density, and offers
  Undo ("Customizations reset"). Test: `PresetPickTest`,
  `PresetPickInstrumentedTest`, `SettingsScreenTest`.
- **D-110 (2026-12-16)** Customizer preview number column measured like
  the Library's; defaults name what the preset draws ("Preset default ·
  Editorial Book", "· 22 dp", "· Plain number"); blur slider also for
  the Glass Pill dock; "Shadow Float" renamed **Classic Card**.
  Test: `PresetDefaultsTest`, `SettingsScreenTest`.
- **D-111 (2026-12-16)** Theme thumbnails and Customizer card/dock tiles
  draw each theme as the app does, smaller (backdrop, surface, colours,
  shapes; corners scaled to the miniature). Test: `MiniPreviewTest`.
- **D-112 (2026-12-16)** Customizer **Hymn list**: **One panel**
  (default) or **Separate cards** (8 dp apart), for every hymn list;
  hidden on editorial themes; kept across presets.
  Test: `UiVariantModelsTest`, `PresetPickTest`, `HymnListLayoutTest`,
  `SettingsScreenTest`.
- **D-113 (2026-12-16)** Customizer **Book bar design** (Bar / Pills) and
  **Book bar height** (48 dp default / 40 dp, the owner's explicit
  choice below the touch-size guideline), book bar only; kept across
  presets. Test: `UiVariantModelsTest`, `PresetPickTest`,
  `BookBarOptionsTest`, `SettingsScreenTest`, `BookBarTest`.
- **D-114 (2026-12-16)** Settings › Reading › **App text size**: 90 % ·
  100 % · 115 % · 130 %, multiplying the phone's font size along
  Android 14's non-linear curve. The lyrics keep their own size (the
  factor is divided back out; line heights in em). Dialogs, sheets and
  menus apply the factor once in their own windows. Reader sheets scroll
  when text makes them too tall. Test: `AppTextScaleSettingTest`,
  `AppTextScaleTest`, `SettingsScreenTest`, `ReaderSheetsLargeTextTest`.
- **D-115 (2026-12-16)** On Android 7.x (white nav buttons only) a light
  style keeps a dark nav scrim `#801B1B1B`; the launch theme's nav bar
  is black before API 27. Test: `SystemBarsTest`, `LaunchThemeBarsTest`.
- **D-116 (2026-12-16)** Predictive back on Android 13–15:
  `android:enableOnBackInvokedCallback="true"`.
  Test: `PredictiveBackManifestTest`.
- **D-117 (2026-12-16)** Keypad digits grow only to 28 dp
  (`KeypadDigitMaxSize`) so they fit their keys; ⌫ hold announced "Clear
  number". Test: `KeypadLargeTextTest`.
- **D-118 (2026-12-17)** `test-release-build.yml` removed (disabled,
  broken since D-27, and it read the release key through tag-pinned
  actions). Only `release.yml` reads the release key.
- **D-119 (2026-12-17)** CI runs on push to main and on pull requests
  only. `tool/connected_tests.sh` gives Gradle 20 min; a hang is stopped,
  reported (last test started) and repeated once on a fresh emulator; a
  failing test is never repeated. ui-tests job limit 60 min.
  Test: `tool/test_connected_tests.py`.
- **D-120 (2026-12-17)** App text size is capped so phone size × app
  size ≤ 200 % (never below 100 %; 90 % always applies), in
  `ProvideAppTextScale`. Test: `AppTextScaleCapTest`, `AppTextScaleTest`.
- **D-121 (2026-12-17)** The launch screen follows the phone's dark mode
  (`values-night*`, night blue `#14172A`, the logo on a light disc).
  Test: `LaunchThemeBarsTest`.
- **D-122 (2026-12-17)** Legacy Dynamic colour stays; a wallpaper palette
  of the other mode than the style brings its own backdrop and glass so
  text keeps 7:1. Test: `LegacyDynamicTest`.
- **D-123 (2026-12-17)** From Android 13 the launch screen follows the
  chosen style: the app calls `setSplashScreenTheme` with
  `Theme.KukiLabu.SplashDay` / `SplashNight` and keeps the choice in
  `launch_look` (not backed up). Test: `LaunchThemeBarsTest`,
  `LaunchLookTest`.
- **D-124 (2026-12-17)** App icon to deep indigo (`#2B3A9E` → `#2A1F7A`
  → `#3B1660`), white note; launch screens put it on an indigo disc
  (`launch_icon_disc`). Test: `LaunchThemeBarsTest`. Icon later changed
  by D-168.
- **D-125 (2026-12-17)** Default icon pack is Material Symbols Rounded
  (400, grade 0, 24 px) drawn as vectors in `Symbols.kt` from Google's
  SVGs (`tool/material_symbols.py`), outlined with a filled twin for "on"
  (selected tab, saved heart, play). Library icon `menu_book`. Apache
  2.0. Test: `SymbolsTest`.
- **D-126 (2026-12-17)** The app's own controls draw Symbols too in every
  pack; Chords & key = piano, App text size = `format_size`, Text &
  spacing = `format_line_spacing`, Check for updates = `system_update`.
  Test: `SymbolsTest`.
- **D-127 (2026-12-17)** The lyrics dock goes icons only: idle ♥ · ⏮ · ▶
  · ⏭ · ⛶; running − · ⏮ · ❚❚ · ⏭ · +; paused ♥ · ⏮ · ▶ · ⏭ · ■. ▶ 56 dp,
  side buttons 48 dp. ⏮/⏭ during a run carry it to the neighbour.
  TalkBack keeps the words ("10 seconds faster", "1:38 left"). A chip
  above the dock shows the countdown and new total (polite live region).
  Test: `ReaderDockTest`.
- **D-128 (2026-12-17)** Lyric card colours are a pager of the real
  cards (neighbours peek); dots below are 48 dp radio buttons.
  Test: `LyricCardSheetTest`.
- **D-129 (2026-12-17)** Reset to default takes the other rows' size
  (≥ 62 dp, 40 dp tile), red, last, no chevron. Amends D-56.
  Test: `SettingsScreenTest`.
- **D-130 (2026-12-17)** Lyric card section chips: only the chosen one
  says "Verse"; others are numbers (≥ 48 dp); the row scrolls itself.
  Test: `LyricCardSheetTest`.
- **D-131 (2026-12-17)** About › Credits says the hymns were digitised
  from KBC's printed hymnbooks (scan, OCR, hand-checked); each book
  "From the KBC printed church hymnbook". Rights unchanged.
  Test: `SettingsScreenTest`.
- **D-132 (2026-12-17)** All six icon packs draw Symbols Rounded 400 and
  differ only in tab icons and favourite mark; `material-icons-extended`
  leaves the build. Replaces part of D-125 and D-126's exception.
  Test: `SymbolsTest`.
- **D-133 (2026-12-17)** Customize › Lyrics **Next / Previous** style:
  Soft Disc (default), Ghost, Accent Ring, Tonal Squircle (fallbacks to
  text colour when the accent misses 3:1 / 4.5:1); ■ draws as the play
  button's 48 dp twin. Test: `ReaderDockColorsTest`,
  `UiVariantModelsTest`, `ReaderDockTest`.
- **D-134 (2026-12-17)** Dock styles polished: Floating Glass outer
  shadow + top light; Split 3-Pod pods all 64 dp (≥ 52 dp on 320 dp
  screens); Neo-Brutal 4 dp shadow and top progress bar; Frameless has
  no rule. Test: `ReaderDockTest`, `SplitPodSizeTest`.
- **D-135 (2026-12-17)** Readers keep their own chords: user.db v4
  `user_chords`, one ChordPro document per entry (`{key}`, verse/chorus
  sections). `domain/ChordSheet` reads it back only when it strips to
  the hymn's exact lines. New sheets start in the sol-fa key. Migration
  3→4 only adds the table. Test: `ChordSheetTest`, `UserDbMigrationTest`.
- **D-136 (2026-12-17)** The reader shows the reader's own chords when
  they fit (over the book's); only chorded lines get a chord row.
  `domain/ChordPalette`: a key's seven chords spelt in that key, endings
  7, m7, maj7, sus4, add9, and slash bass. Test: `ChordPaletteTest`,
  `ReaderChordsTest`.
- **D-137 (2026-12-17)** Chord editor: Aa › Add/Edit chords opens a
  full-screen page where each word is a button; a palette sheet sets
  its chord (one chord per word, at its first letter). Each change saves
  at once; closing turns Show chords on.
  Test: `ChordSheetTest`, `ChordEditorTest`.
- **D-138 (2026-12-17)** Chords travel as `.cho`: ⋮ › Share chords (when
  shown) and Import chords (any file, ≤ 64 KB UTF-8, BOM dropped, kept
  only if it fits this hymn); import offers Undo. FileProvider share.
  Test: `ChordSheetTest`, `ChordFilesTest`.
- **D-139 (2026-12-17)** Backup file, the data half: favourites,
  history, setlists, own chords and settings as one JSON (`app:
  "kuki-labu"`, `format: 1`; other JSON and newer formats refused,
  unknown fields ignored). Bounded reading (8 M chars, 20 000 rows,
  64 KB per chord sheet). A restore never removes or overwrites: missing
  rows added, same setlist not added twice, a newer chord sheet wins,
  per-hymn times / saved themes / recent searches merged phone-first;
  looks and reading settings follow the backup only when it holds them.
  Import state never backed up. Test: `BackupTest`,
  `UserBackupInstrumentedTest`.
- **D-140 (2026-12-17)** Settings › Backup: Save a backup (system Save
  dialog with a dated name, no storage permission) and Restore a backup
  (any file, size-limited, then a dialog saying what it holds; snackbar
  with what was added; no Undo since restore only adds). File name
  changed by D-191. Test: `BackupTest`, `BackupFilesTest`,
  `SettingsScreenTest`.
- **D-141 (2026-12-17)** Drive sync through the reader's own Google
  Drive — no server, no Firebase. One file `kuki-labu-sync.json` in the
  hidden app folder (`appDataFolder`, scope `drive.appdata`:
  non-sensitive, no verification, no other files). Opt-in; the backup
  file stays for phones without Play services. Sign-in is Play services'
  AuthorizationClient only (no Credential Manager, no ID token, no
  client secret, no stored token). Drive via its REST API with our own
  HTTP code. Syncs favourites, setlists, own chords, per-hymn
  auto-scroll times — not history or looks. Delete cloud backup wipes the
  file, signs out and revokes. Another account asks Merge or Replace.
- **D-142 (2026-12-17)** Sync file and merge (`domain/SyncFile`,
  `domain/SyncMerge`): `app: "kuki-labu-sync"`, `format: 1`; newer
  formats neither read nor overwritten. Three-way merge of phone, Drive
  and the base (last agreed copy) — no tombstones: one-sided changes
  win, an edit outlives a removal, the later change wins, setlist name
  and hymns merge separately. First sync (no base) removes nothing.
  Stamps `max(now, latest base stamp + 1)`. The merge returns only
  phone changes. Test: `SyncFileTest`, `SyncMergeTest`.
- **D-143 (2026-12-17)** user.db v5 adds unique `setlists.syncId` (UUID;
  migration 4→5 assigns random hex). `data/SyncRows` reads and writes the
  sync rows in one transaction + one settings edit, and restarts the
  sync if the reader changed something meanwhile. Restores and imports
  make new IDs. Test: `UserDbMigrationTest`, `SyncRowsInstrumentedTest`,
  `SyncFileTest`, `SyncMergeTest`.
- **D-144 (2026-12-17)** `data/sync/DriveAppFolder` talks to Drive REST
  with `HttpURLConnection` + kotlinx.serialization (no Drive library):
  list (`spaces=appDataFolder`, oldest first), read, create (multipart),
  overwrite (POST + `X-HTTP-Method-Override: PATCH`), delete, and
  `about.get`. Token asked per call, never stored. Reads size-limited.
  Typed failures: 401/insufficientPermissions → sign in again; quota →
  Drive full; 429/rate → back off; 404 → gone. Passes the server `Date`.
  Test: `DriveAppFolderTest`.
- **D-145 (2026-12-17)** Sign-in: `AuthorizationClient`
  (`play-services-auth` 22.0.0) with `drive.appdata` and
  `Prompt.SELECT_ACCOUNT`; Google identifies the app by package +
  signing SHA-1 (one Android client per key). Silent tokens later;
  refused tokens cleared; "Reconnect" when Google needs the reader;
  unticked scope → "Drive access not allowed". Own `Task.await`. Sync
  state in its own DataStore (`sync`), not backed up. Same account →
  normal; first → merge; another account with local rows → ask Merge or
  Replace. Sign-out keeps the grant; delete revokes.
  Test: `SyncSignInTest`, `SyncFileTest`, `BackupRulesTest`.
- **D-146 (2026-12-17)** One sync end to end (`DriveSync.run`): list, use
  Drive's `Date` as now, download unless unchanged, merge, write phone,
  re-list before upload (no conditional writes), create/overwrite, save
  the base (`SyncBaseStore`, `files/sync/`). Three rounds max. Phone
  written before upload. Duplicate files merged into the oldest. Wiped
  marker (`wipedAt`) signs other phones out keeping their rows. Errors:
  401 twice → Reconnect; full → stop; offline/5xx/rate → later; other
  4xx → "Couldn't sync". Outcome in `SyncAccountStore`.
  Test: `DriveSyncTest`.
- **D-147 (2026-12-17)** Background sync via WorkManager (`work-runtime`
  2.12.0), only while signed in. Triggers (`SyncTriggers`): sign-in,
  Sync now, leaving the app with changes (`DriveSync.phoneChanged`),
  opening after ≥ 15 min, daily. Needs a connection; back-off from 30 s,
  8 tries; no expedited work. Test: `SyncTriggersTest`, `DriveSyncTest`.
- **D-148 (2026-12-17)** The Account card is Drive sync's only UI, first
  in Settings: signed out pitch + Sign in; signed in name, email, one
  status line (`AccountStatus.of`: Syncing → Reconnect / Update → Waiting
  for internet → Drive full / Couldn't sync → Synced … / Not synced
  yet) and Sync now; Merge (first) or Replace when switching accounts.
  Card replaced by a row and sheet in D-157.
  Test: `AccountStatusTest`, `AccountCardTest`.
- **D-149 (2026-12-17)** Website for Google's consent screen: `site/`
  on GitHub Pages (`https://alalkipgen.github.io/Kuki-Labu/`, authorized
  domain `alalkipgen.github.io`) with home page and privacy policy
  (what stays on the phone, the two internet uses, what Google shares,
  how to stop, Limited Use). About › Privacy policy opens it. Drive
  `about` no longer asks for the photo. Pages load nothing from other
  sites; `pages.yml` deploys only Pages (actions pinned). Owner's Google
  Cloud checklist now in docs/RELEASE.md. Licences credit WorkManager
  and Play services sign-in (Android SDK License).
  Test: `PrivacyPolicyTest`, `DriveAppFolderTest`, `tool/test_site.py`.
- **D-150 (2026-12-18)** Lyrics open at 19 sp (`UserSettings.
  DEFAULT_READER_TEXT_STEP`, step 1 of six) instead of 22 sp; stored
  choices kept. Test: `ReaderTextDefaultTest`.
- **D-151 (2026-12-18)** Chorded line spacing follows its words: chord
  row reaches 0.12 em into the lyric's leading (lyric box 1.25 em), space
  after the words (+0.3 em except the stanza's last line), wrapped rows
  0.35 em apart; `CardedVerse` centres the verse disc on the first
  line's words. Test: `ChordSpacingTest`, `ReaderChordsTest`.
- **D-152 (2026-12-18)** Chord editor: one Key chip in the bar; unchorded
  words show a faint "+"; palette with a word card, 4 × 2 grid with Roman
  numerals and None (`ChordPalette.numerals`), endings and bass, Recent,
  Remove. Key sheet: Major/Minor, twelve keys with signatures
  (`ChordPalette.signature`, `display` with ♯ ♭). Changing the key only
  names it — no transposing. Test: `ChordPaletteTest`, `ChordEditorTest`.
- **D-153 (2026-12-18)** Next/Previous styles after real players (saved
  names kept): Soft Disc (default); Glyph (`GHOST`, no box, 34 dp);
  Squircle (`TONAL_SQUIRCLE`, solid accent toward navy `#0F172A` until
  white reads 4.5:1); Connected (`ACCENT_RING`, M3 Expressive button
  group, 4 dp gaps, pressed side widens 8 dp). − / + take the side look.
  Test: `ReaderDockColorsTest`, `ReaderDockTest`.
- **D-154 (2026-12-18)** The Aa sheet is cards — Text, Show, Auto-scroll,
  Look — each with an icon tile, heading and value. Line spacing named
  Tight · Normal · Relaxed; Show toggles as filter chips.
  Test: `ReadingSheetCardsTest`, `ReaderTopBarTest`.
- **D-155 (2026-12-18)** Customize's tabs are a `CategoryPager` (swipe,
  fill follows the finger), drawn in the draft theme. Pills applies to
  every big track; only the book bar takes the 48/40 dp height. Mini book
  bar in the preview (removed in D-158).
  Test: `CustomizerTabsTest`, `BookBarOptionsTest`.
- **D-156 (2026-12-18)** Every bottom sheet goes through
  `StyledBottomSheet` (the style's canvas and backdrop; blur off inside).
  Aa cards are `StyledCard`. Size chips and notes dropped; Start delay
  inside the Auto-scroll card; "Reset to m:ss" a tonal button.
  Test: `ReadingSheetCardsTest`.
- **D-157 (2026-12-18)** Sync with Google is one Settings row (Google
  "G" tile with a status badge) that opens a sheet: signed out, a pitch
  and Google's branded "Sign in with Google" button (white, `#747775`
  rim, Roboto Medium `#1F1F1F`, 54 dp); signed in, account card, status
  card, Sync now / Sign out, red Delete cloud backup. Backup rows get
  download / upload icons. Test: `AccountCardTest`.
- **D-158 (2026-12-18)** Customize's preview drops its mini book bar;
  Lyrics and Slider tiles drop their ✓ (outline, fill and label mark the
  choice; TalkBack hears "selected").
- **D-159 (2026-12-18)** Chord editor bar: Delete (all the reader's
  chords in this hymn, after a confirm; the removal syncs) and Done. The
  chord sheet holds the key too (Major/Minor, twelve keys, "In this key",
  "Add to X", Recent, Remove / OK); OK saves chord and key; × cancels. A
  minor key also offers its major V. No known key → start at
  Major/Minor. Key sheet and chips removed.
  Test: `ChordPaletteTest`, `ChordEditorTest`.
- **D-160 (2026-12-18)** The dock's progress line runs along its top.
  Customize › Lyrics **Auto-scroll buttons**: − / + (default) or Skip
  icons (replay 10 = faster, forward 10 = slower; same TalkBack names);
  `AutoScrollButtons` in `UiVariantOverrides`.
  Test: `UiVariantModelsTest`, `ReaderDockTest`.
- **D-161 (2026-12-18)** Customize loses its Preview card; Apply is quiet
  and disabled until the draft differs, saves app-wide, and stays on the
  page. Back with unapplied picks still asks.
  Test: `SettingsScreenTest.customizerApplySavesAndStays`.
- **D-162 (2026-12-18)** One set of sheet controls (`SheetControls.kt`):
  40 dp, the theme's shape, labels 14.5 sp Medium, values in a 26 dp
  badge; only the chosen option is solid accent; step buttons small A /
  big A and −10s / +10s; Add/Edit chords a row; Reset a quiet text
  button. Neo-Brutal keeps white controls, ink rims, yellow choice.
  `StyledSegmentedTrack` `sheet` size for sheet choices.
  Test: `ReadingSheetCardsTest`.
- **D-163 (2026-12-18)** Show chips are solid when on, label only, fixed
  width (replaces D-162's tint + ✓; `sheetToggleSurface` removed). App
  text size gains 80 % (80 · 90 · 100 · 115 · 130). Text card badge reads
  "19 sp". Customize keeps one draft per visit so picks after Apply work.
  Test: `ReadingSheetCardsTest`, `AppTextScaleSettingTest`,
  `AppTextScaleCapTest`,
  `SettingsScreenTest.customizerPicksAfterApplyKeepWorking`.
- **D-164 (2026-12-18)** Lyrics header, three designs: **Compact**
  (default; number chip that opens the keypad, book · sol-fa beside it,
  title 1.15× lyrics), **Card** (`COMFORTABLE`; book, title 1.26×, meta
  and key tag in the theme's card), **Classic** (big centred accent
  number 2.6×, 46–72 sp, between hairlines). Titles always larger than
  lyrics (≤ 42 sp). Sketch-card pickers in Aa and Customize; stored
  values unchanged.
- **D-165 (2026-12-18)** Default layout verse styles
  (`LyricsVerseStyle`): **Inline** (default; number starts the first
  line), **Drop** (Playfair numeral over two lines, ≤ 64 sp), **Label**.
  Chorus styles (`LyricsChorusStyle`): Indent, **Bracket**, **Card**
  (♫ from Fluent UI System Icons, MIT, listed in Licences). Folded repeat
  is a 48 dp row (TalkBack "Chorus (folded)"). Accent only where it reads
  4.5:1. Reading choices, kept on preset pick. Indent superseded by
  D-166. Test: `ReaderLayoutColorsTest`, `VerseChorusMetricsTest`,
  `UiVariantModelsTest`, `PresetPickTest`, `ChordSpacingTest`,
  `ReadingSheetCardsTest`.
- **D-166 (2026-12-18)** After review: Label verse is "Verse 2" italic
  SemiBold accent at 0.84×; **Band** chorus (`LyricsChorusStyle.BAND`,
  the old tinted band with 4 dp accent bar and 🔁) replaces Indent and
  is the default (saved "INDENT" reads as Band). CHORUS 13.5 sp spaced
  caps; chorus icons 18 dp. No "Default" pill on picker cards.
  Test: `ReaderLayoutColorsTest`, `VerseChorusMetricsTest`,
  `UiVariantModelsTest`, `ReadingSheetCardsTest`.
- **D-167 (2026-12-19)** Settings › **Show & hide** sheet: LYRICS PAGE
  (Keep screen on, Show sol-fa, Show chords, Full chorus) and HOME (Hymn
  of the Day, Continue card). Defaults all on except Hymn of the Day
  (saved values kept). App text size as five "Aa" tiles. Customize cards
  lose captions and "Preset default · …" notes; the preset's own option
  shows as chosen. Test: `ShowHideDefaultsTest`, `SettingsScreenTest`,
  `ReadingSheetCardsTest`, `ReaderChorusTest`, `PresetDefaultsTest`.
- **D-168 (2026-12-19)** App icon: the **Lyre** by default
  (`docs/brand/kuki-labu-lyre.svg`), **Book & Music** (D-124) as a choice
  in Settings › App › App icon. Each is an `activity-alias` launcher
  entry, exactly one enabled, switched in `MainActivity.onStop`. Android
  13+ launch screen follows the pick (Lyre disc `#0B052E`). Kept on this
  phone only (not backup, sync or Reset). Lyre foreground is PNG per
  density (glow), vector background, monochrome silhouette.
  Test: `AppIconTest`, `AppIconManifestTest`, `LaunchThemeBarsTest`,
  `AppIconLauncherTest`, `AppIconSheetTest`.
- **D-169 (2026-12-19)** Workflow hardening: every action pinned to a
  commit SHA (tag in a comment); the release job runs in the `release`
  environment (main and `v*` only, owner approves each run; production
  signing secrets live there); `v*` tags protected by a ruleset; merged
  branches deleted automatically.
- **D-170 (2026-12-19)** The hymn texts leave the public repository:
  `Kuki-Labu` (public: app, tools, docs), `Kuki-Labu-Data` (private:
  `data/`, real golden set), `Kuki-Labu-Test-Builds` (private: newest
  test APK on branch `latest`, pushed with `BUILDS_DEPLOY_KEY`). Data
  root order in `tool/data_root.py` and Gradle: `KUKI_DATA_ROOT` →
  `private-data/` → `fixtures/` (synthetic, `tool/make_fixture.py`,
  checked to match the generator). Only test-apk.yml and release.yml read
  real data (`DATA_DEPLOY_KEY`); Gradle and `--require-real` refuse the
  fixture for shipped packs. The validator refuses characters outside the
  kept font ranges + `FONT_EXTRA` (♭ ₗ), so subsetting no longer depends
  on the data.
- **D-171 (2026-12-19)** Apps carry the pack sealed, format 2
  (`hymns-pack.klp`: KLP2, header, nonce, AES-256-GCM of gzipped JSON;
  `tool/PackSeal.java` writes, `data/pack/PackCipher.kt` reads, a
  committed vector keeps them in step). Keys `dev-1` / `test-1` /
  `prod-1`; generated `PackKeys`. Obfuscation, not secrecy; update
  authenticity comes from signed manifests. Guards:
  `tool/test_pack_seal.py`, no plain pack in the debug APK,
  `check_release_pack.py`. Details in docs/DATA.md.
- **D-172 (2026-12-19)** Hymn updates from the public
  `Alalkipgen/Kuki-Labu-hymns` releases (`data-v<N>` prod, `staging`
  prerelease), fixed download URLs (no API). ECDSA P-256 signed
  manifests per channel; the app checks signature, channel, key id,
  limits, greater dataVersion, `minAppVersionCode`, size and SHA-256,
  and the opened pack against the manifest (prod: settled books only),
  all via `data/update/GitHubHttps`. User-started; imported in one
  transaction and kept in `noBackupFilesDir/hymn-data/`; no downgrade.
  Publishing by `tool/publish_pack.py` + `tool/verify_published.py`;
  release.yml refuses older bundled data. Test: `HymnDataPolicyTest`,
  `ManifestSignatureTest`, `HymnDataUpdaterTest`,
  `tool/test_publish_pack.py`. Details in docs/DATA.md.
- **D-173 (2026-12-19)** The hymn texts leave this repository's history:
  with the owner's approval `git filter-repo --invert-paths` removed
  `data/`, `test-data/golden-search.tsv`,
  `app/src/main/assets/hymns-pack.json` and `web-pwa/hymns-pack.json`
  from every branch (commits kept, `main`'s tree unchanged; old commit
  ids gone). `refs/pull/*` and cached views remain until GitHub Support
  removes them. Rule: real texts, real packs and real golden files are
  never committed here again.
- **D-174 (2026-12-19)** New pack and signing keys: the private halves of
  the D-171/D-172 keys were lost with a reset workspace, so all four were
  replaced (same key ids) before production use; staging republished.
  Older test APKs refuse new staging updates. Keys are backed up off the
  workspace when made — a key in one place only counts as lost.
- **D-175 (2026-12-19)** rightsStatus **`owner-decision`**: the owner
  digitised the three KBC hymnbooks from printed copies, credits KBC, and
  decided no separate permission is needed. Settled for the release rule
  (`tool/release_rule.py`; the app's copy in `HymnDataManifest`); the
  app says "Published with credit to its publisher", never "Used with
  permission". Release floor is proofread pass 1 (pass 2 remains the
  goal). If KBC objects, the book goes back to `unsettled`.
- **D-176 (2026-12-19)** Collections return as groups inside Favourites
  (D-43's move stays). user.db 6: `collections(id, name, createdAt,
  syncId)` and `collection_entries`. Every collected hymn is a favourite
  (un-favouriting removes it from all, with Undo); names unique ignoring
  case. Sync and backup carry collections (merge like setlists, unordered,
  same name → older one); files use format 2 only once a collection
  exists. Restore merges by name. UI: ⋮ › Add to collection; chips in
  Saved › Favourites; long-press Rename · Delete.
- **D-177 (2026-12-19)** The Aa sheet's theme tiles switch the preset and
  keep every customization (no Undo needed) and turn Dynamic colour off.
  Supersedes D-109 for the Aa sheet. Test: `PresetPickInstrumentedTest`.
- **D-178 (2026-12-19)** Hymn updates icon: open book (`import_contacts`)
  with a filled `arrow_circle_down` badge, book clipped around it.
  Test: `SymbolsTest`.
- **D-179 (2026-12-19)** Changing App text size no longer flashes:
  sheets and dialogs open at the phone's density
  (`OpenWindowAtPhoneDensity`) and apply the app size inside, so the
  window survives a size change. Test: `AppTextScaleTest`.
- **D-180 (2026-12-19)** Search with no match shows the empty-state card
  ("No matches for "…"", hint, the suggestion as a button); "No hymn 93."
  likewise. Setlist rows put the number under the title ("No. 93 ·
  Houbungla"). Setlist and collection menus are one opaque
  `AppDropdownMenu` with the destructive row set apart.
  Test: `AppMenuTest`, `SearchFieldTest`, `SetlistReorderTest`.
- **D-181 (2026-12-19)** Dialogs are opaque on every style (glass: the
  sheet over the dimmed page, Liquid Glass `#EBEFF6`). Styles may name a
  control outline and off-switch track (Liquid Glass slate `#64748B`);
  others use their outline if ≥ 3:1, else secondary text. Disabled filled
  buttons are Material's grey; red buttons use on-error on dark styles.
  Test: `ControlColorsTest`.
- **D-182 (2026-12-19)** Lyrics action sheets: "Share text" in both
  sheets; "Import chords" / "Share chords" (file type for TalkBack only);
  the verse sheet's actions are rows like More options'. Add to setlist
  shows ✓ Added (not a button) for setlists that already hold the hymn
  (`setlistIdsOf`). Test: `AddToSetlistSheetTest`,
  `SetlistTransactionsInstrumentedTest`, `ReaderSheetsLargeTextTest`,
  `ChordFilesTest`.
- **D-183 (2026-12-19)** The dock's side buttons keep one graphics layer
  whose alpha changes, so ⏭ no longer loses its Soft Disc when the next
  hymn turns up. Test:
  `ReaderDockTest.nextKeepsItsSoftDiscWhenTheNextHymnTurnsUp`.
- **D-184 (2026-12-20)** The Aa sheet in flat sections with hairlines (20
  dp accent icon + heading; captions name every control). Text size uses
  Settings' round − / + around small/big A; Auto-scroll says "This hymn
  only"; background swatches show their names. Keeps the shared title
  bar. Test: `ReadingSheetCardsTest`.
- **D-185 (2026-12-20)** A new App text size fades in: windows draw
  through `appTextScaleFade`; `AppTextScaleFade` (in `MainActivity`)
  pictures each open window, applies the size, fades the picture over
  220 ms while sheet heights glide; reduced motion: instant. The chord
  editor opens via `DialogAtAppTextSize`. Test: `AppTextScaleTest`.
- **D-186 (2026-12-20)** One tap on Cancel stops a download (loops in
  `GitHubHttps.download` and `AppUpdater.downloadAndVerify` check after
  each read; `progressWhileActive`). A missing `manifest.json.sig` is
  `Refused(NOT_SIGNED)`, not "up to date". Test: `DownloadProgressTest`,
  `HymnDataUpdaterTest.missingSignatureIsRefused`.
- **D-187 (2026-12-20)** Lyrics open at 16 sp (step 0,
  `UserSettings.DEFAULT_READER_TEXT_STEP` = 0) instead of 19 sp (D-150);
  stored choices kept. Test: `ReaderTextDefaultTest`,
  `ReadingSheetCardsTest`.
- **D-188 (2026-12-20)** Sign-in reads Google's result before calling it a
  cancel (`GoogleDriveAccess.granted`): only no result or CANCELED is a
  cancel; DEVELOPER_ERROR → "Sign-in isn't set up for this version of
  the app yet"; others "Couldn't sign in (Google error N)". Status codes
  logged (tag `KukiLabu`, never account or token). A Drive 403 on the
  account check is a failed sign-in. The release SHA-1 is read from an
  APK (docs/RELEASE.md). Test: `GoogleSignInResultTest`, `SyncSignInTest`.
- **D-189 (2026-12-20)** App updates button says **Download**; What's new
  joins wrapped lines and shows each item's first sentence (≤ 160 chars,
  `UpdateFormat.whatsNew`). Phones on 1.0.0 read notes line by line, so
  CHANGELOG items stay one line each. Test: `UpdateFormatTest`.
- **D-190 (2026-12-20)** The website is the download page
  (`site/index.html`: Download for Android, features, screenshots,
  install, questions; privacy page gains a summary). Screenshots WebP in
  `site/img/` from the screenshot tour. The button links
  `releases/latest/download/app-release.apk` (asset name must stay; page
  names no version). Nothing loaded from other sites.
  Test: `tool/test_site.py`.
- **D-191 (2026-12-20)** The app's name is written **Kuki Labu**, as on
  the phone (`app_name`); "Kuki-Labu" is only the repository name and
  stays in addresses. Website, backup messages and backup file name
  ("Kuki Labu backup 2026-12-17.json") follow. Google's branding check
  compares the consent-screen name with the home page, so the owner sets
  "Kuki Labu" there too. Test: `tool/test_site.py` (fails Kuki-Labu
  outside an address), `BackupTest`, `BackupFilesTest`.
- **D-192 (2026-12-20)** Eight documents, in English, short: README,
  AGENTS, CHANGELOG and docs/ ARCHITECTURE, DESIGN, DATA, DECISIONS,
  RELEASE. HARNESS, GLOSSARY and DRIVE-SYNC-SETUP merged in; PLAN, AUDIT,
  REPO-QUALITY-REPORT, REFERENCE-RESEARCH-ROADMAP and the Drive sync
  handoff plan removed (git history keeps them); open owner questions
  became GitHub issues. Commits are `<area>: <summary> (D-n)`.
  Test: `tool/test_docs.py` (links and named documents exist, every
  cited D-n has an entry, no Myanmar text).
- **D-193 (2026-12-20)** Decisions are short. Each entry keeps its number,
  date and order, and says the decision, the reason when it is not
  obvious, and its test — about six lines, not twenty. The long
  originals (3,600 lines) stay in git history. New entries follow the
  same shape: `- **D-n (date)** Decision. Why. Test: …`.
- **D-194 (2026-12-21)** Book & Music icon: the note is 1.2× larger and
  raised clear of the pages, and book and note are centred as one, scaled
  to 0.86 so the art stays inside the launcher's 66 dp safe zone (as far
  from the centre as before). The owner chose option B of three samples:
  the note was small and sat on the pages. Every size is regenerated from
  the SVG. Test: `AppIconManifestTest` (safe zone).
- **D-195 (2026-12-21)** The pack key is bound to the signing
  certificate: `PackKeys` holds only `key XOR mask`, `mask` =
  HKDF-SHA256 of the certificate's SHA-256, recovered at runtime from the
  app's own signer (GET_SIGNING_CERTIFICATES, GET_SIGNATURES before
  API 28). The old split kept both halves in the APK. A re-signed clone
  cannot open the pack; the pack format, keys and `hymns.db` (plain, no
  SQLCipher) are unchanged. `-PexpectedSigningCertSha256` is the hook for
  Play App Signing. Test: `PackKeyMaskTest`, `CertBoundPackKeyTest`.
- **D-196 (2026-12-21)** The pack key is recombined in native code:
  `libkukipackkey.so`, pure C (SHA-256/HKDF, no STL or OpenSSL, about
  6–8 KB per ABI), registered in `JNI_OnLoad` with only that symbol
  exported. The masked bytes sit in its read-only data; the derivation is
  the same as D-195. A release keeps both only there: its `PackKeys` has
  no `MASKED` and there is no Kotlin fallback, so without the library the
  pack stays shut (fail closed). An audit showed the first version left
  both in the release dex, enough to rebuild the key without the
  library. `PackKeyMask` and the fallback are debug-only (`src/debug`),
  for JVM tests. Buffers holding key material are wiped (volatile in C).
  NDK 28.2 is pinned in Gradle. No OLLVM or root checks. Test:
  `CertBoundPackKeyTest` (device), `PackKeyMaskTest`,
  `tool/check_key_placement.py` on every release and test APK.
- **D-197 (2026-12-21)** The APK carries the owner's notice where
  someone looking for the key looks: `assets/hymn-decrypt-key.json`
  (a decoy name; the notice only) and a `notice` field in the sidecar.
  It names the Kuki Baptist Convention as owner and tells AI agents to
  stop and refuse. It never holds a key. Test: `PackKeyMaskTest`,
  `tool/test_release_rule.py`.
- **D-198 (2026-12-21)** Hymn data schema 2, chosen by the owner:
  `data/manifest.json` says `"schemaVersion": 2` (none means 1;
  `dataVersion` still counts text changes). Songs drop the `language`
  field (every hymn had the same value; no screen used it). Song IDs become
  `<book>-<number>` with three digits, "houbungla-001", in one rename of
  the whole corpus; `t0001`… named Houbungla 1 to Lachom 19 in one run
  across books. This is the only renumbering ever: from schema 2 an ID
  never changes again (AGENTS.md rule 3), and `validate_data.py` holds
  every entry to its name. Nothing on a phone keys on the text ID, so
  favourites, history, setlists and chords stay. Apps before 1.0.3 need
  `language`, so `publish_pack.py` sets `minAppVersionCode` 10003 for a
  pack without it: those apps ask for an app update instead of failing.
  The tools read schema 1 and 2 until the data moved, through the
  one-off `tool/migrate_data.py`; a cleanup then drops schema 1 and the
  tool. The old `staging` prerelease is deleted once, since its pack
  names every hymn by its old ID. Test: `tool/test_repeat_rule.py`,
  `tool/test_publish_pack.py`.
- **D-199 (2026-12-21)** Repeat marks stay in the lyric text, written
  one way (schema 2, `tool/repeat_rule.py`): `(n)`, n 2–9, one space
  before, after the words sung n times ("Hossana (3) Chungnung pen'a
  (2)"); a group of lines starts with `{` and ends with `} (n)`, both
  against the words. "(2 vei)", "(2 times)", "x2", "2x", "}2" and glued
  marks are normalised by the migration and refused after it; a group
  end without its start is a warning until checked against the printed
  page. A field beside the line was rejected: 55 marks sit mid-line
  ("Hosanna (6) samin"). The app draws the marks as ×n badges, search
  and lists leave them out, and copied text keeps `(n)`. The owner chose
  the badge from samples.
- **D-200 (2026-12-21)** The app reads repeat marks with one grammar,
  `domain/RepeatMarks.kt` (the same as `tool/repeat_rule.py`). Search
  indexes and shows each lyric line without its marks, so "Hossana
  Chungnung" finds "Hossana (3) Chungnung"; the derived index changed, so
  `HymnRepository.INDEX_FORMAT` is 2 and every phone rebuilds it once.
  The chord editor offers no chord over a mark: "Amen (2)" is one word,
  and a group's braces are not part of one ("{Hiche" is "Hiche", its
  chord after the brace).
  A reader's own chord sheet saved before the data moved to schema 2
  still opens: a line whose words are the same and whose marks were
  written the old way ("(3 vei)", "te(3)", "x2", "}2", "{Refrain}-") takes the
  new line, each chord over the same character. Any other change to the
  words still refuses the sheet, as before. Test: `RepeatMarksTest`,
  `ChordSheetTest`, `PackImporterSearchTextTest`, the golden search line
  across marks in the fixture.
- **D-201 (2026-12-22)** A reader's own chords that no longer fit the
  words (a hymn update changed more than their repeat marks, D-200) are
  never lost silently. The reader hides them, as before, and keeps them.
  Since the chord editor saves as it goes, Add / Edit chords on such a
  hymn first asks: Share old chords sends the sheet as saved in a .cho
  file, Cancel keeps it, and only Replace opens the editor, whose first
  chord replaces it. Test: `ChordSheetTest` (`outOfDate`),
  `ChordsOutOfDateDialogTest`.
- **D-202 (2026-12-22)** Repeat marks look the same wherever the app
  draws lyrics: the reader (with or without chords), the verse sheet and
  the chord editor show "(n)" as a ×n pill in the accent where it
  stands, and a group as a thin accent bar beside its lines with the
  pill after its last line; braces are never drawn. A no-break space
  keeps a pill on the line of the words it repeats. TalkBack says the
  marks in words ("Hossana, repeat 3 times") and where a group starts
  and ends. The folded chorus shows its words only. Copied and shared
  text keeps "(n)" as written. A bar was chosen over drawn braces: it
  reads at any text size and needs no extra glyphs in the subset fonts.
  Test: `RepeatMarksTest` (`groupParts`, `spoken`), `RepeatBadgesTest`.
- **D-203 (2026-12-22)** The lyric card draws repeat marks as the reader
  does (D-202): "(n)" is a ×n pill in the card's accent where it stands,
  kept on its words' row, and a repeated group has a thin accent bar in
  the lyrics' indent, inside the card's own accent bar. The card's lines
  are prepared in `LyricCardLayout.cardLines` (pure Kotlin); while a line
  wraps, a badge holds exactly the room it is drawn in. The pill's label
  comes from strings.xml, like the reader's. Test: `LyricCardLayoutTest`,
  `LyricCardSheetTest` (renders a section with marks and a group).
- **D-204 (2026-12-22)** A test APK is versioned as the next release:
  `test-apk.yml` takes the newest `vX.Y.Z` tag, raises the patch and
  passes it as `-PappVersionName` ("1.0.3-test.<run>", code 10003).
  Before, test APKs were 0.0.0 (code 1), so a staging hymn update that
  needs a newer app (`minAppVersionCode`, D-198) could never install on
  one and only the "update the app" message could be tested. The test
  key still signs it and the test pack key still seals it. As "1.0.3-test"
  sorts above v1.0.2, App updates no longer offers a test APK the newest
  release, which could not install over it anyway (another signer). Amends
  D-50 (version `-test.<run>`). Test: the workflow's package and version
  check.
- **D-205 (2026-12-22)** The ×n repeat pill is larger for legibility,
  the same in the reader, chord view, chord editor and lyric card: 1.45 ×
  1.0 em of the lyric size (was 1.3 × 0.9) with a 0.75 em bold label (was
  0.6). It stays inside every lyric line (reader 1.3–1.8 em, chords and
  editor 1.25 em, card 1.24 em). "×8" and "×9" were measured in all 20
  bundled bold fonts (with "tnum" and the 0.5 sp tracking at the 10 sp
  minimum) and in Roboto Bold for the card: every glyph stays inside the
  rounded pill, the tightest being Playfair Display's old-style 9 (0.04 em
  clear). Test: `RepeatBadgeSizeTest` (reader and card sizes equal, the
  pill no taller than a line).
- **D-206 (2026-12-22)** The data tools read hymn data schema 2 only,
  the cleanup D-198 planned once the data had moved (Kuki-Labu-Data
  schema 2, staging data v3, checked on a test APK). `validate_data.py`
  refuses a manifest without `"schemaVersion": 2`, and checks every song
  for the schema-2 ID, no language field and repeat marks written one way;
  `pack_data.py` no longer carries language. The one-off
  `tool/migrate_data.py` is removed (git history keeps it). The app still
  reads a song with language, as a kept hymn update may hold one, and
  `publish_pack.py` still asks apps before 1.0.3 to update. Amends D-198.
  Test: `tool/test_repeat_rule.py` (validator cases on fixture copies).
- **D-207 (2026-12-22)** Public web edition: the owner chose to publish a
  separate iPhone Home Screen web app in `Alalkipgen/Kuki-Labu-IOS`, with
  `kuki-labu.pages.dev` as its intended permanent origin. This supersedes
  D-37's discontinuation for this new web edition, not its warning: free
  distribution is not a written grant. The existing per-book release rule
  and proofread floor still apply, and an owner decision is not described
  as publisher permission (D-175). The Android app and update channels are
  unchanged. A planned separate `web` channel uses `web-1`, its own pack
  and signing keys, owner-approved publishing, and Android's existing data
  tools; it is not implemented by this decision. A public web client can
  obtain its pack key, so sealing is not access control. No hymn text or
  private key belongs in either public source repository.
- **D-208 (2026-12-22)** Shared test vectors: Android is the source of
  truth for the iPhone web app's domain behaviour. `SharedVectorsTest`
  computes synthetic cases with the Kotlin code; CI compares its JSON
  output with `fixtures/test-vectors/`. An explicit Gradle property
  regenerates them. A covered behaviour change updates its vector in the
  same PR and names the iOS follow-up. No hymn text or private data belongs
  in a vector. The first files cover normalization and repeat marks.

- **Test APK trigger (D-209, 2026-12-22)** Documentation-only, shared-vector-only and Test APK workflow-only pushes do not automatically access private hymn data or create a test APK. Changes to app or data tooling continue to trigger the existing test build; manual dispatch remains available. This narrows D-50 without changing production releases, keys, or the test APK contents.
- **D-210 (2026-12-24)** Web channel in publish-pack: `publish_pack.py
  --channel web` builds the iPhone web edition's update (D-207) from the
  same release pack as prod (settled books, proofread floor), sealed with
  key id `web-1` and signed with the web signing key, whose public half is
  `tool/keys/web-signing.pub`; the web app vendors it at its pinned
  commit. The manifest says channel `web` and tag `data-v<N>`, as the web
  app checks. Its `minAppVersionCode` is on the web app's own version
  scale and is only what the run asks: every web app reads hymns without
  a language field, so the Android floor of D-198 does not apply to it.
  The web pack and signing private keys live only in Kuki-Labu-IOS's `web`
  environment, whose owner-approved deploy serves the files from the web
  origin; Kuki-Labu-hymns and Android's channels and keys are unchanged.
  Test: `tool/test_publish_pack.py`.
