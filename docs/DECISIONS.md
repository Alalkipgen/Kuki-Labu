# Decisions

Numbered, dated, append-only. A decision is superseded by a newer entry
that names it — never edited away. Mirrors the decision table in
docs/PLAN.md §2.

- **D-1 (2026-12-01)** Framework: Kotlin + Jetpack Compose, native Android.
  Flutter was considered and dropped once iOS became browser-only: its
  cross-platform advantage no longer applies, and native gives the
  smallest APK and best performance on the target devices.
- **D-2 (2026-12-01)** Platforms: Android app now; a plain-web PWA later
  sharing the same hymn data. No App Store (publishing unavailable to the
  owner); no Flutter Web.
- **D-3 (2026-12-01)** Distribution is GitHub-first: signed APK on GitHub
  Releases, PWA on GitHub Pages. Play Store is optional and undecided.
- **D-4 (2026-12-01)** minSdk 24 (reach old phones), targetSdk 36,
  compileSdk 37.1 (keeps a future Play submission possible).
- **D-5 (2026-12-01, amended same day)** Versions pinned in
  gradle/libs.versions.toml: Compose BOM 2026.11.01, AGP 9.5.3,
  Room 2.8.5, sqlite-bundled 2.7.1 (last stable), DataStore 1.3.0,
  Navigation Compose 2.10.2, kotlinx-serialization 1.10.0.
  Kotlin is **2.3.21 with KSP 2.3.14**, not 2.4.21: KSP's current release
  line is 2.3.x, and Kotlin/KSP must move together. Revisit when a KSP
  release pairs with Kotlin 2.4.
- **D-6 (2026-12-01)** Storage: Room + FTS5 with BundledSQLiteDriver
  (guarantees FTS5 on old devices) and the trigram tokenizer (true
  substring search over lyric lines).
- **D-7 (2026-12-01)** Fonts: one bundled open-license Latin font.
  Thadou-Kuki orthography is basic Latin only (doubled vowels, digraphs),
  so no Latin Extended and no runtime font download.
- **D-8 (2026-12-01)** Architecture: single Gradle module, layered
  packages (ui / domain / data), MVVM + StateFlow, manual DI. Multi-module
  would be over-engineering at this size; layer purity rules still apply.
- **D-9 (2026-12-01)** Data layout: one JSON file per hymn text +
  manifest.json + per-book book.json; simplified Work/Text/Entry model
  (after Zaideih). A Gradle task packs data/ into one asset at build time.
- **D-10 (2026-12-01)** Licenses: code Apache-2.0 (LICENSE at repo root).
  Lyrics are NOT covered by the code license; every book carries a
  rightsStatus and only settled books (permission / public-domain) are
  bundled in release builds.
- **D-11 (2026-12-01)** Signing: one release keystore, kept offline with
  two backups. GitHub distribution has no Play App Signing safety net —
  losing the key means installed users can never update.
- **D-12 (2026-12-01)** Hymn content and user data live in two separate
  Room databases (hymns.db replaced transactionally on data updates;
  user.db never touched by content updates). A staging-file swap remains
  a Phase 0 spike hardening task (import-spike).
- **D-13 (2026-12-01)** UI language: English UI, Thadou content; all UI
  strings in resources so a Thadou UI can be added without code changes.
- **D-14 (2026-12-01)** Package name: com.kukilabu.app (owner can rename
  before the first release; after v1.0 it is permanent).
- **D-15 (2026-12-01)** Release builds ship with R8 minification disabled
  until the Phase 2 reader passes the manual device pass; enabling R8 is
  a named pre-v1.0 task, not a default. (Keeps the first CI green while
  the app is a skeleton; recorded here so it is not forgotten.)
- **D-16 (2026-12-01)** The FTS5 table is created by raw DDL
  (HymnFtsSchema callback + triggers, DAO access via @RawQuery), not by
  a Room entity. Room 2.x has no @Fts5 annotation — FTS5 support via
  @Fts5 only arrives in Room 3.0 (verified against the Room 2.8.5
  artifact and the Room 3.0 release notes after CI runs #2 and #3 failed
  at kspDebugKotlin with a MissingType on the FTS entity). D-6's intent
  is unchanged: FTS5, trigram tokenizer, BundledSQLiteDriver. Migrating
  to Room 3.0 for the annotation is a separate, later decision.
- **D-17 (2026-12-02)** Package identity — supersedes the wording of
  D-14. The applicationId stays `com.kukilabu.app`: it is the permanent
  store/release identity and is already consistent everywhere it matters
  (namespace, applicationId, signing). The source package root is
  `com.kukilabu` and stays: applicationId and source package are
  independent in modern AGP, and a repo-wide rename would buy nothing.
  Because the roots differ, manifest class names stay fully qualified
  (the CI run #7 lesson: relative names resolve against the namespace
  and fail lint).
- **D-18 (2026-12-02)** Versions — supersedes the same-day amendment in
  D-5. Kotlin is **2.4.21 with KSP 2.3.14**: since KSP 2.3.0 the KSP and
  Kotlin version lines are decoupled, and KSP 2.3.14 supports KGP
  2.3.20–2.4.x, so the earlier "must move together" reason no longer
  holds. kotlinx-serialization moves to **1.13.0** (built on Kotlin
  2.4.10, the matched pairing). Gradle wrapper moves to **9.9.3** —
  AGP 9.6 will raise the Gradle floor to 9.8.2, which 9.9.3 already
  satisfies. AGP stays 9.5.3 (newest stable). `ignoreUnknownKeys` remains
  the correct serialization property name.
- **D-19 (2026-12-02)** Entry identity: navigation, favourites and
  history key on the entry — (bookId, number) — never on the bare text
  ID. The same text can appear in several books, and a bare ID opened
  whichever row the database happened to return. user.db moves to
  schema v2 (the migration drops and recreates both tables; the app has
  never been released, so no user data exists to preserve). Favourites
  read in book + number order, as the plan's acceptance criteria always
  required. Reader Prev/Next step to the adjacent existing entry, over
  numbering gaps.
- **D-20 (2026-12-02)** Writer and composer are person objects —
  `{name, alsoKnownAs}` — end to end: source JSON, pack, and app models
  agree (the pack previously flattened them to strings and silently
  dropped alsoKnownAs). The UI displays `name`; the importer folds
  `alsoKnownAs` variants into the normalized search text so a writer is
  findable by any of their name forms.
- **D-21 (2026-12-02)** Release-rule mechanics: exclusion, not failure.
  An unsettled book may live in the repo at any time. The validator in
  --release mode skips unsettled books instead of erroring; release
  builds pack with `-PreleasePack`, which makes pack_data.py exclude
  unsettled books and their exclusive songs. Releases are cut by the
  release workflow, which always passes the property; a local release
  build without it packs everything and must not be distributed.
  *Superseded in part by D-27: the property is gone and every release
  variant is settled-only.*
- **D-22 (2026-12-02)** Room 3.0 migration is its own gated phase
  (Plan v3, Phase 8), not a drive-by upgrade. Room 3.0 is stable
  (3.0.3), but the migration renames artifacts to androidx.room3, makes
  every DAO function suspend, moves callbacks and migrations to
  SQLiteConnection, and replaces @RawQuery's SupportSQLiteQuery with
  RoomRawQuery — the D-16 search path is rewritten in the process.
  Gates: the golden-search harness green before and after, a database
  migration test, and full CI. Until that phase runs, Room 2.8.5 with
  the D-16 raw-DDL design stands; 2.x is maintenance-only, so the
  migration is scheduled, not optional-forever.
- **D-23 (2026-12-02)** The bundled font of D-7 is Noto Sans (Regular
  and Bold, SIL Open Font License 1.1; license text in
  docs/licenses/). Neutral letterforms, complete basic-Latin coverage.
  The design owner may replace the two TTF files without code changes;
  Theme.kt references weights, not a visual identity.
- **D-24 (2026-12-02)** Workflow, amended for a one-maintainer + AI
  project: feature work still uses work/<slug> branches and PRs, but
  build fixes that unblock a red CI may land directly on main (a red
  main blocks everything, and the eight CI-fix commits of 2026-12-01/02
  already worked this way). PLAN.md checkboxes are updated in the same
  commit as the work they describe — the rule existed and silently
  lapsed; it is restated here and in AGENTS.md.
- **D-25 (2026-12-02)** `room-testing` returns early — for the UserDb
  migration test, not at Phase 8 as §6.6 originally parked it. The
  migration gate (docs/HARNESS.md) can be armed now: user.db already
  carries a real migration (2→3, the setlist tables) whose data
  preservation was asserted nowhere, and the `ui-tests` CI jobs were
  passing on an empty suite. The dependency is androidTest-only
  (MigrationTestHelper, driven by BundledSQLiteDriver against the
  committed schemas); the Phase 8 Room 3.0 tests reuse it.

- **D-26 (2026-12-12)** Dual-Audience Final Plan, CI architecture
  guardrails, and R8 release minification. `docs/PLAN.md` is updated to
  reflect the real 755-hymn baseline and a dual-audience design: default
  elder-friendly WCAG AAA themes remain untouched, while opt-in Youth
  Theme Studio, Custom-Time Auto-Scroll (`user.db` v4), Focus Mode,
  Lyric Image Card sharing, and Collections are added on top of the
  existing single-module layered architecture. CI now enforces
  architecture grep checks (`domain/` has no `android.*` imports; `ui/`
  has no Room/DAO imports), and `release` builds enable R8
  (`isMinifyEnabled = true`, `isShrinkResources = true`) with explicit
  keep rules in `app/proguard-rules.pro`.
- **D-27 (2026-12-12)** Containment of unsettled content. The public
  Pages site and 170 public CI artifacts (debug and test-release APKs)
  carried all three unsettled books. Response: (1) the hymn pack is
  generated per variant under `app/build/generated/hymnpack/<variant>/`
  and is no longer committed; every release variant packs with
  `--release` automatically, so even a plain local `assembleRelease`
  is settled-only; (2) debug builds use the application ID suffix
  `.dev`, so a full-corpus dev build can never update, or be updated
  by, a production install; (3) public CI uploads no APKs, and the
  remaining artifacts keep 7 days; full-corpus test builds are built
  locally as the `.dev` app and stay on the owner's devices; (4) the
  release workflow checks the pack inside the built APK
  (`tool/check_release_pack.py`), and CI proves the release rule on a
  mixed fixture (`tool/test_release_rule.py`); (5) Pages deploys an
  empty pack only on an explicit owner dispatch (`holding=true`); push
  deploys stay strict. Whether the repository itself should keep the
  texts public (and its history) is an open owner decision.

- **D-28 (2026-12-12)** Re-import on content change, not only on a
  higher dataVersion. Before this, an install skipped the bundled pack
  when its `dataVersion` was not higher than the imported one, so a
  settled-only release pack installed over a full-corpus build with the
  same `dataVersion` left the unsettled rows in the library and search.
  Now `tool/pack_data.py` writes `packMode` (`release`/`dev`) and
  `contentHash` (SHA-256 of the canonical normalization + books +
  songs), and the app stores an import key
  `<contentHash>:<INDEX_FORMAT>` (`HymnRepository.importKey`; packs
  without a hash fall back to `v<dataVersion>`). Any change of content
  or of the derived search index (`INDEX_FORMAT`, bumped whenever
  `PackImporter` derives rows differently) re-imports in one immediate
  transaction; user data (favourites, history, setlists) lives in the
  separate UserDb and is untouched. `dataVersion` stays as a
  human-facing label in Settings. Proven by
  `PackReimportInstrumentedTest` and the hash checks in
  `tool/test_release_rule.py`. An empty library now says that no hymn
  books are available yet instead of showing a blank list.

- **D-29 (2026-12-12)** Release builds take their version from the tag.
  Only `vMAJOR.MINOR.PATCH` tags release (the shape the in-app updater
  parses: major ≤ 999, minor/patch ≤ 99); `versionName` is the tag
  without `v` and `versionCode` = MAJOR×10000 + MINOR×100 + PATCH, passed
  as `-PappVersionName`. Local builds without it are `0.0.0` (code 1;
  debug `0.0.0-dev`), so a hand-built APK never passes for a published
  release, and Settings shows the installed version or "unknown" instead
  of a hard-coded fallback. Before publishing, release.yml checks the
  APK's package (`com.kukilabu.app`), version, and signing certificate;
  the expected certificate SHA-256 is the repository variable
  `RELEASE_CERT_SHA256`, which only the owner can confirm — until it is
  set, the release job prints the digest and stops. The job also checks
  that the top CHANGELOG section is the tagged version, strips
  whitespace from the base64 keystore secret, fails early on a missing
  signing secret, runs the validated Gradle wrapper instead of the
  runner's Gradle, pins its actions by commit SHA, and declares
  `permissions: contents: write`.

- **D-30 (2026-12-12)** Search filters by book in SQL and ranks before
  any cap. The book chips used to filter the first 60 FTS rows after the
  query, so a broad word in one book lost most of its hits ("jesu" in
  Ladeilhen showed a handful of its 52). Now `HymnRepository.search(query,
  bookId)` filters in SQL, the phrase search and its loosened fallback
  both run inside the selected book, and the `LIMIT 60` is gone: every
  match is ranked by tier, then SQLite's rank (snippets are decoded for
  the first 150 hits; later hits show their first line). Writer/composer
  names no longer count as lyrics when ranking (`SearchRank.lyricText`),
  so a writer-only hit finally reaches the writer tier and shows its
  first line instead of normalized text — the PWA already ranked this
  way. The indexed body deliberately stays one normalized string: a
  line-by-line index was tried and dropped because a phrase could then no
  longer match across a line break (the golden query "hihen Pakai" lost
  two of its three expected hymns), so `INDEX_FORMAT` stays 1. A bare
  number jumps within the selected book, and an unknown book code jumps
  nowhere instead of opening the first book (Android and PWA). Proven by
  `GoldenSearchTest` (broad queries uncapped and filtered),
  `SearchLyricsWriterTest`, and `FtsSearchInstrumentedTest` (every golden
  query × every book filter equals an uncapped reference from the pack,
  plus a synthetic corpus for fallback-in-book, cross-line phrase,
  writer tier and > 60 hits).

- **D-31 (2026-12-12)** Setlist writes are atomic and shared setlists
  are bounded. Delete (entries + row), remove (delete + resequence),
  move (two position writes), add (read + write) and import (setlist +
  entries) each run in one immediate transaction on the user database,
  so a failure part-way leaves the setlist exactly as it was. Import
  looks entries up in batches of at most 900 keys (also used by the
  favourites/history resolvers) instead of one query per entry, keeps
  the shared order and still reports unknown keys. Shared text over
  64 KB is rejected before parsing, more than 500 distinct entries is
  rejected with its own message, and names are trimmed and cut to 100
  characters (`SetlistShare.MAX_*`; these bounds are the proposal for
  owner decision D7 and are easy to change). A foreign key with
  `ON DELETE CASCADE` is deferred: it needs a versioned UserDb migration
  (v3 → v4) with orphan cleanup, never a destructive one. Proven by
  `SetlistShareTest` (bounds; a 50,000-entry paste is rejected in
  milliseconds) and `SetlistTransactionsInstrumentedTest` (a TEMP
  trigger aborts one statement part-way through each write).
- **D-32 (2026-12-12)** The startup import runs once per process and
  launch skips the full pack when nothing changed. `AppContainer` owns a
  process-lifetime scope (`SupervisorJob` + IO); `MainActivity` only
  calls `startStartupImport()` (idempotent) and shows the library when
  `startup` is `Ready`, so rotating mid-import neither cancels nor
  restarts it, and a later success clears the About-screen error.
  Imports are serialized by a mutex. `pack_data.py --meta` writes
  `hymns-pack.meta.json` beside the pack (dataVersion, packMode,
  contentHash, normalization, songCount); when its key equals the stored
  key and the table has rows, the repository adopts its normalization and
  the ~1 MB pack is not parsed. A missing or unreadable sidecar falls back
  to the full pack; `check_release_pack.py` fails a sidecar that does not
  describe its pack. `HymnFtsSchema.ensure` now runs its DDL once per
  database instance (a search no longer takes the writer connection),
  and the Support `RoomDatabase.Callback` — never invoked on a
  driver-built database — was removed. Coroutine cancellation is
  rethrown, never reported as an update or import error.
- **D-33 (2026-12-12)** The hymn of the day covers every entry for any
  corpus size. The daily step is the first number from 264 up that is
  coprime with the number of entries (264 stays for today's 755, so
  current picks are unchanged); the fixed 264 covered only
  size / gcd(264, size) entries — a third of a 756-entry corpus. Android
  (`DailyHymn.stepFor`) and the PWA (`dailyStep`) read one parity
  fixture, `test-data/daily-hymn.tsv`. Search highlights fold ’ ‘ ʼ to '
  one char for one char, so a query typed with ' highlights a line
  written with ’ (it already matched, but showed no highlight).
- **D-34 (2026-12-12)** Updater URLs are parsed, not prefix-matched. A
  release asset URL must be exactly
  `https://github.com/Alalkipgen/Kuki-Labu/releases/download/<tag>/<asset>`
  with plain segments (letters, digits, `. _ + -`; never `.`/`..`), so
  dot segments, percent-encoding, queries, fragments and extra segments
  are rejected, and the segments must name the release's own tag and
  the asset's own name. Every connection (including redirect hops)
  rejects credentials in the URL and non-443 ports, on top of the
  HTTPS + host allowlist. A non-200 answer now says why: 403 with
  `X-RateLimit-Remaining: 0` or 429 is shown as GitHub's rate limit with
  the wait from `Retry-After` / `X-RateLimit-Reset` when present, and a
  missing checksum file (404) stays "missing checksum". After the
  SHA-256 matches and before the installer opens, the APK itself is
  checked (`UpdateArchiveCheck`): same package name, a higher
  versionCode, and a signing certificate shared with the installed app
  (`GET_SIGNING_CERTIFICATES` on API 28+, best effort below — the
  system installer still refuses a different key); otherwise the file is
  deleted with the reason shown. Separate debug and release update
  channels (flavors) wait for owner decision D2.
- **D-35 (2026-12-12)** The reader ends every open in a state. A key the
  installed pack does not carry (an old shared link, a setlist entry from
  a book this edition leaves out — likely once release packs carry only
  settled books) shows "not in this version of the hymn book" with a
  Back button instead of "Loading…" for ever; a failed read shows its
  reason, also with Back. History is recorded only for hymns that
  opened. Proven by `ReaderNotFoundTest`.
- **D-36 (2026-12-12)** Sliders save once, on release. `StyledSlider`
  gained `onValueChangeFinished` (tap up, drag end or cancel); the
  settings sliders (text size, line spacing, auto-scroll duration) and
  the reader's per-song duration keep the dragged value in local state
  and write the preferences once, instead of one DataStore write — and
  one full settings re-emission to every screen — per drag frame. The
  value pill follows the finger; the reader picks the new size up on
  release. Splitting settings into smaller flows and blur defaults wait
  for measurements on low-end devices.
- **D-37 (2026-12-12)** The companion PWA is discontinued, and the
  repository is private for now (owner decisions). The hymn texts were
  scanned from a book the church hands out free; free distribution of
  the printed book is not permission to republish it, so the rights
  stay unsettled until the publisher agrees in writing (D1 in the
  2026-12-12 plan). Removed: `web-pwa/`, the Pages workflow, the CI
  `web-search` job and the PWA pack step, and the web-only tools
  (`check_public_pack.py`, `web_search_test.mjs`,
  `pwa_update_test.mjs`, `web_daily_test.mjs`). GitHub Pages is
  unpublished. Android keeps every gate it had: the golden search
  (`GoldenSearchTest`, `FtsSearchInstrumentedTest`), the daily-hymn
  fixture (`DailyHymnTest`), the release rule and the shipped-pack
  check. This supersedes the Pages holding deploy in D-27 (5) and the
  PWA parity parts of D-30 and D-33. While the repository is private,
  its GitHub Releases are not reachable by users, so the in-app update
  check finds no release; distribution resumes when the repository is
  public again, from a separate public releases repository, or through
  Play (owner decision D2).
- **D-38 (2026-12-12)** New logo, and the repository is public again
  (owner decisions). The owner-supplied logo (glowing open book with a
  music note on deep navy) replaces the placeholder book mark; its
  source lives in `docs/brand/`, and the launcher icon is generated
  from the SVG (adaptive foreground with the artwork inside the safe
  zone, background `#00031F`, a monochrome layer for themed icons, and
  square/round PNG fallbacks so Android 7.x gets a real icon instead of
  the system default). The repository was made public again after a
  short private period, so GitHub Releases and the in-app update check
  work again; the separate code-only repository considered while it
  was private was not kept. The hymn rights are still unsettled (D-37),
  so the release rule still keeps every unsettled book out of release
  builds.
- **D-39 (2026-12-13)** Home redesign, step 1 of 3: hymn titles in
  Title Case, and the Library list as one grouped panel (owner
  decisions; the owner's "Option A" mockup). Titles are stored in
  capitals; every screen that *displays* a title (Library, Search,
  Reader header, Setlists, Continue/Recent) now shows it in Title Case
  through `TitleCase.display`, which leaves a title alone when it
  already has lower-case letters (the Lachom book is sentence case).
  Lyrics, shared text and stored data are not changed, so search,
  sharing and backups behave exactly as before. The list rows drop the
  first line and the chevron: number (accent colour, tabular figures,
  one fixed-width column sized to the book's largest number) and title
  (up to two lines, three at very large font scales), at least 52 dp
  tall, with inset dividers, inside one rounded panel that follows the
  active style's card surface, border and shadow (`panelSegment`; each
  row draws its own slice so the list stays lazy). Editorial styles
  keep a flat list with dividers. Steps 2 and 3 (header, number
  keypad, Saved tab, fast scroll) follow in their own decisions.
- **D-40 (2026-12-13)** Home redesign, step 2 of 3: the Home header,
  the "# Number" keypad and the Saved tab (owner decisions; the
  owner's "Option A" mockup). The small icon buttons (sort menu,
  number jump, setlists) and the "517 HYMNS" / "ALL HYMNS" captions
  are gone. The book tabs show each book's hymn count; a Continue
  card replaces the Recently viewed strip (it shows the last hymn
  read, in any book, and keeps that switch's stored setting); "All
  hymns" sits beside a 1–9 | A–Z toggle. Hymn of the day is now off
  by default and stays available as a switch (Settings → Style →
  Home sections); its setting moved to a new storage key so the old
  stored default does not switch it back on. The number dialog is
  replaced by a "# Number" button that opens a keypad sheet: pick
  the book, tap the digits, and the sheet shows the hymn's title
  before opening it, or "No hymn 600" with Open disabled, so a
  misheard number is caught before the reader opens. The Favourites
  tab becomes **Saved** (bookmark icon) with Favourites, Setlists,
  Collections and History; setlists moved there from the Library,
  and the old Setlists screen route is gone (the
  `kukilabu://favourites` deep link still opens the tab). Segment
  tracks now fit-or-scroll instead of cutting labels short, which
  four segments on a small phone need. Tests: `NumberPadTest` (93 →
  title → Open → reader; 600 → message, Open disabled), and the smoke
  tests reach favourites and setlists through Saved.
- **D-41 (2026-12-13)** Home redesign, step 3 of 3: long lists
  (owner decision; the owner's "Option A" mockup). A fast-scroll
  rail sits on the Library list's right edge for books of 40 hymns
  or more: it appears while the list moves and fades 1.3 s after it
  stops; touching or dragging it jumps the list with `scrollToItem`,
  so Houbungla's 1 → 517 is one drag. Labels follow the book's size
  (every 100 above 300 hymns, every 50 above 120, every 10 below,
  initial letters in A–Z order) and are dropped where they would
  crowd; a bubble beside the thumb shows the number, or letter, at
  the top of the list. The strip is 48 dp wide and hidden from
  accessibility services: TalkBack users scroll the list directly,
  and a second, invisible control would only add noise. The rail
  maps positions by item index (estimated from the rows on screen),
  not by pixel height, so it needs no measuring pass over 517 rows.
  The book tabs fold their count line away once the list has
  scrolled past its first item. Each book × order (1–9 or A–Z) now
  keeps its own scroll position, saved with the screen's state, so
  switching books, opening a hymn or rotating the phone returns to
  the same place; and switching books no longer flashes the empty
  state while the new book loads. Test: `LibraryScrollTest` swipes,
  drags the rail to the bottom (#517 "Lapi"), checks the counts
  folded away, then visits Ladeilhen and comes back to the same
  place.
- **D-42 (2026-12-13)** Search · Saved · Settings redesign, step 1
  of 3: Search (owner decision; the owner's mockup package). The
  screen gets the shared layout the other tabs will use: a big
  36 sp title, section headers, result-group headers with a count
  pill, grouped panel rows, 40 dp filter chips and an Undo snackbar
  (`ui/components/ScreenParts.kt`). The book chips shrink their
  padding to fit all four on a 360 dp phone and scroll only when a
  large font makes that impossible. Before typing, recent queries
  are chips (Clear is undoable) and the last four opened hymns are
  listed. Results are grouped by why they matched: Hymn number (a
  bare number now lists that number in **every** book, not just the
  first), In titles, In lyrics, Writer or composer, and a new
  **Ignoring spaces** group: Thadou is written apart or together
  ("kalen na", "ka lenna", "kalenna"), so after the normal search
  the query and each line are compared with spaces and punctuation
  removed (per line, at least 4 letters, never a bare number), and
  hymns found only that way are listed last (`SearchRank.TIER_NO_SPACE`,
  `domain/NoSpaceSearch.kt`). It is a separate repository call, so
  the normal results and their ranking, and the golden gate, are
  unchanged; all three spellings now find the same eight hymns.
  Groups show 25 rows, then "Show all N". A lyric hit's snippet is
  now a lyric line (the title is tried last), trimmed to start near
  the match. Ranking and snippets run off the main thread.
  Tests: `NoSpaceSearchTest`, `GoldenSearchTest` (three spellings),
  `SnippetTest` (window), `RecentSearchesTest` (Undo restore), and
  the instrumented FTS test checks the space-free group on device.
- **D-43 (2026-12-14)** Search · Saved · Settings redesign, step 2
  of 3: Saved (owner decision; the owner's mockup package). The tab
  gets the big "Saved" title and three equal segments: Favourites ·
  Setlists · History. **Collections are folded into setlists**: a
  collection was a named group of hymns, which a setlist already is,
  with Play, Share, Import and reordering on top. After the startup
  import each collection is merged into the setlist of the same name
  (created when there is none), skipping hymns it already holds, in
  one transaction per collection (`HymnRepository.mergeIntoSetlist`,
  `domain/CollectionsMove.kt`); a DataStore flag then marks the move
  done. The merge is safe to repeat, so a crash part-way loses
  nothing, and the collections stay in DataStore untouched (no user
  data is deleted); the Reader's setlist picker drops its collection
  chips. Favourites and History rows are the Search panel rows
  (accent number, Title Case title on up to two lines, book below);
  their book chips use the quieter soft style and the Search order
  (Houbungla, Ladeilhen, Lachom; `domain/BookOrder.kt`), and
  favourites follow that book order, then number. Tapping a heart
  removes the favourite with an Undo snackbar; Undo puts it back in
  the same place. History is grouped Today · Yesterday · Earlier
  (`domain/HistoryDays.kt`, midnights from the device calendar) with
  the time (or date, for Earlier) on each row; Clear history is
  undoable and restores the original times. Empty states are a card
  with an icon, a title and one line on what to do (Favourites adds
  Browse Library). Setlists are cards (count, first two hymns, a
  round Play button) under New setlist and Import; a setlist opens
  inside the tab ("← All setlists", name, count, Play, the hymns
  with a play-order badge, then Share · Rename · Delete), so the
  separate setlist route is gone. Each hymn's handle opens Move up ·
  Move down · Remove, which TalkBack reaches like any button; drag
  to reorder is left for later. Tests: `CollectionsMoveTest`,
  `HistoryDaysTest`, `BookOrderTest`; the shortcut test now waits
  for "No favourites yet".
- **D-44 (2026-12-14)** Search · Saved · Settings redesign, step 3
  of 3: Settings (owner decision; the owner's mockup package). The
  tab gets the big "Settings" title, and a small title bar fades in
  once it scrolls away. A **Preview** card comes first: two real
  hymn lines in the chosen font, size and line spacing, with
  "Inter · 16 sp · 1.5×" below; it follows the size slider while it
  is dragged. Then four groups of one-line rows (icon tile, title,
  value, chevron; a switch row toggles from anywhere on the row):
  **Appearance** — Theme opens the style grid, with Customize as its
  first card, and Font opens a sheet listing every font in its own
  face (the separate Font Studio screen is gone); **Reading** — Text
  size is a slider between a small and a big "A" (each steps one sp)
  and a value pill that opens the type-a-size dialog, Line spacing
  is three buttons (1.3× · 1.5× · 1.8×) because there are only
  three steps, then Keep screen on and Show sol-fa; **Auto-scroll**
  — Duration and Start delay; **App** — Check for updates (with the
  version) and About. **Reset to default** moves to the very bottom
  as a red text button, away from everyday controls, and asks first
  in a sheet that says favourites, setlists and history stay (it
  only clears the DataStore settings; user.db is untouched). Every
  label is a string resource. Sliders still save once, on release
  (D-36). Tests: `ReadingFormatTest`; the instrumented
  `SettingsScreenTest` (a line spacing button changes the Preview;
  Reset keeps favourites, setlists and history).
- **D-45 (2026-12-14)** Reader redesign, step 1 of 3: the top of the
  lyrics page (owner decision; the owner's mockup package and his
  recommendations). A floating top bar ← · number ▾ · Aa · ⋮
  replaces the old row and its overflow menu; when the title
  scrolls under it, it turns into a glass pill with a smaller number,
  the title and a reading-progress line. **Customize › Lyrics** now
  starts with **Lyrics header** — Compact (default), Comfortable or
  Classic (`LyricsHeaderStyle`, stored with the other overrides) —
  and the **Top Bar Number** card shows only for Compact and
  Comfortable (Classic puts the number in the header). The Title
  Style and Sol-fa Style cards are gone: the header decides both, so
  the combinations to check drop from 192 to 9. Their enum fields
  stay in `UiVariantOverrides`, unused, so stored settings still
  parse. **Tapping the number** (Classic: the big number or the
  collapsed "2 · Title" pill) opens the Library's go-to-number
  keypad with only this hymn's book, so its book tabs are hidden;
  the keypad already says "No hymn N". The picked hymn replaces the
  current one on the back stack (a keypad jump leaves a setlist
  run); picking the same number just closes it. **Aa** opens one
  Reading sheet: text size, line spacing, header, theme, background
  and Show sol-fa. The theme cards are the app-wide presets (picking
  one keeps the lyrics header choice); the background tint
  (`reader_background`, Auto · Sky · Lavender · Cream · Mint ·
  Night) is the lyrics page's own and is not reset by a theme
  change. **⋮** opens a sheet with Add to setlist · Lyric card ·
  Share · Copy. The sol-fa shows as a chip, "Doh is E♭ · m"
  (`domain/SolfaLine.kt` reads the books' many spellings; a line
  that is not a key is shown as written). The ten lyrics page
  layouts stay; the remaining items in the package — verse badges,
  the chorus card that folds after its first time with a "Repeat
  chorus in full" switch, the source line, the new dock with
  auto-scroll controls, the setlist banner and the share sheets —
  follow in steps 2 and 3. Tests: `SolfaLineTest`,
  `UiVariantModelsTest`; the instrumented `ReaderTopBarTest`
  (number → keypad → jump within the book; Aa → Reading sheet);
  `ReaderSolfaTest` now looks for the chip.
- **D-46 (2026-12-14)** Reader redesign, step 2 of 3: verses, chorus
  and source line (owner decision; the owner's mockup package). In
  the default lyrics page layout each verse starts with one verse
  badge — a 30 dp accent disc, TalkBack "Verse 2" — beside its
  first line; the other nine layouts keep their own numbering. In
  every layout a line that wraps hangs 1 em in (centred layouts
  excepted), and stanzas sit 1.15 × the text size apart. The chorus
  label is "⟳ Chorus" in sentence case, no longer capitals in
  italics. When a hymn repeats its chorus after each verse, the
  chorus after verse 1 is shown in full and the repeats fold to a
  pill with the chorus's first line; tapping it opens that chorus in
  place, ⌃ folds it again, and the opened ones are remembered while
  the page is open. The mockup folded repeats to save scrolling;
  a congregation still sings each repeat, so Aa gets a **Repeat
  chorus in full** switch (`repeat_chorus_full`, off by default)
  that brings back the old behaviour. The source line drops the
  bracketed note ("owner-provided JSON, date"; `domain/SourceLine.kt`)
  and is centred in italics. On the Night background the accent
  and meta colours turn light, and on the pale tints deep, so the
  badge, chorus and header stay readable. Tests: `SourceLineTest`;
  the instrumented `ReaderChorusTest` (Houbungla 2: a repeat opens
  and folds again; with the switch on there are no pills).
- **D-47 (2026-12-14)** Reader redesign, step 3 of 3: dock,
  auto-scroll, setlist run and share sheets (owner decision; the
  owner's mockup package). The bottom dock is ♥ · ‹ n · ▶ Auto-scroll
  · n › · ⛶, the neighbours named by number (the setlist's
  neighbours during a run, looked up once when the hymn opens); it
  keeps the Customize › Lyrics Player Dock Style and Play Button
  choices, restyled. ♥ shows a snackbar ("Added to favourites" /
  "Removed from favourites") with Undo. Auto-scroll has no separate
  speed tray any more: ▶ turns the dock itself into − · ❚❚ m:ss
  left · + with "Auto-scroll · 2:30" above it; − makes the run
  slower (+10 s) and + faster (−10 s), saved per hymn as before;
  the top bar steps aside and a 3 dp progress line runs along the
  top. A touch on the page or a drag pauses it (a touch no longer
  also turns the page), and the dock returns with "Resume · m:ss";
  reaching the end, paging or a keypad jump ends the run. ▶ with
  the end already in view starts again from the top. Focus mode
  keeps only a 44 dp exit button at 80 % opacity. A setlist run
  shows a banner "Name · 2 of 5" with Exit (Exit reopens this hymn
  outside the run) and, after the source line, a "Next in setlist"
  card with the next hymn and Next ›, or "Setlist finished" and
  Done on the last one — replacing "Setlist item n of m · Next: … ·
  Advance". Add to setlist is a sheet (each setlist with its hymn
  count; "+ New setlist" opens a name field in place) and confirms
  with "Added to Name". Long-pressing a verse or the chorus opens a
  sheet with its lines and Lyric card · Share text · Copy, and
  tints that section while open; the lyric card sheet previews the
  4:5 image with a chip per section (Verse 1 · Chorus · Verse 2 …)
  and four colours, then Share image. These replace the old
  "Share Studio" dialog (`SpotifyLyricShareDialog`, removed) and
  its 1–5 line picker: a card is one whole section. Copy shows
  "Copied" only below Android 13, which confirms copies itself.
  Tests: `ShareTextTest` (sections), `AutoScrollMathTest`
  (remaining time); the instrumented `ReaderDockTest` (▶ → dock
  controls and no top bar, −/+ change the length, ❚❚ → Resume) and
  `LibraryReaderSmokeTest` (banner, Next card, Setlist finished).
- **D-48 (2026-12-14)** Lyric card redesign (owner decisions; the
  owner's "lyric card + settings sheets v2" package). The sheet's
  preview is the shared image itself: `LyricCardRenderer` draws it
  off the main thread at the preview box's pixel size, so the
  preview and the PNG cannot drift apart (the old preview was a
  separate Compose mock-up). The sheet offers all eight colours the
  renderer already had (Ocean · Midnight · Emerald · Sunset · Rose ·
  Velvet · Parchment · Neon) in a sideways row with names, and three
  sizes — **4:5 Post** (default; whole in feeds and chats), 9:16
  Story and 1:1 Square. The colour and size are remembered
  (`lyric_card_style`, `lyric_card_aspect` in settings) only when
  Share image is tapped, so trying a colour does not change the
  default; the section is never remembered. The card: the number
  badge, the title on up to two lines (ellipsised at a word, no
  longer cut at 30 characters), "BOOK · SECTION" in the accent, the
  lyrics at the biggest size that fits (from 66/76/58 px down to
  34 px in 2 px steps, centred; a section that still does not fit
  starts at the top and fades out instead of being cut) beside an
  accent bar, then a divider, the sol-fa pill ("Doh is C · m", left
  out when the hymn has none) and a small "Kuki Labu" wordmark at
  55 % opacity — so a shared card names the app without the old
  big ♪ badge competing with the hymn. The layout numbers live in
  `LyricCardLayout` (plain Kotlin). Tests: `LyricCardLayoutTest`;
  the instrumented `LyricCardSheetTest` (preview follows section,
  colour and size; Share image returns exactly those; each size is
  1080 wide and the preview is the same image scaled).
- **D-49 (2026-12-14)** Settings redesign (owner decisions; the
  owner's "lyric card + settings sheets v2" package). The Reading
  group is four rows: **Text & spacing** ("16 sp · 1.5×") and
  **Auto-scroll** ("2:30 · No delay" / "2:30 · 5s delay") open
  sheets, Keep screen on and Show sol-fa stay toggles; the separate
  Auto-scroll group is gone. The Text & spacing sheet has its own
  preview (two hymn lines and, with Show sol-fa on, a "Doh is B♭ ·
  sₗ" chip) above the size slider (10–40 sp, −/+ by 1 sp, the "16 sp"
  pill still opens the type-a-size dialog) and the 1.3× · 1.5× ·
  1.8× buttons, with "Also on the lyrics page › Aa"; the Auto-scroll
  sheet has the default duration as −/m:ss/+ (10 s steps) over a
  0:30–10:00 slider, and Start delay Off · 5s · 10s · 15s. Changes
  apply at once (no Save); Done only closes. About, App updates and
  the new **Open-source licences** page are bottom sheets in the
  same style (`SettingsSheetParts`: 28 dp corners, a 40 dp ✕,
  54 dp buttons with the main one 1.45× wider), replacing the old
  dialogs. About shows the app version and a **Data v1** chip (the
  pack's data version, so a data-only update is visible), Free ·
  Offline, a credits row per book (hymn count; opens to the edition
  or the rights status; **See book** closes Settings' sheet and
  opens that book in the Library tab), Source code on GitHub and
  Open-source licences. The licences sheet works offline: the
  Apache 2.0 text and the SIL OFL 1.1 text live in `res/raw`, the
  OFL file listing all 21 bundled font families with each one's
  copyright line, and four library groups (Compose · Material 3;
  AndroidX · Room · DataStore; Haze; Kotlin · kotlinx.serialization)
  point to the Apache text. App updates keeps the updater states and
  checks (D-34) but shows them as cards — Checking, You're up to date,
  New version (size · release date, up to three "What's new" lines
  from the release notes, View release on GitHub), Downloading
  (percent and MB, "checked (SHA-256) before it installs"), Ready to
  install, Allow app installs (coming back from Android's page with
  the switch on goes straight to Ready), You're offline, Couldn't
  check, Download didn't finish. While downloading the sheet cannot
  be swiped away; Cancel download stops it, deletes the part-file
  and returns to the New version card, and leaving the sheet in any
  other way stops it too. Tests: `UpdateFormatTest`; the instrumented
  `SettingsScreenTest` (Text & spacing and Auto-scroll sheets update
  the rows, About → licences → OFL text and back, Reset).
- **D-50 (2026-12-14)** Test APKs for checking changes on a phone
  (owner decision). New workflow `test-apk.yml` (every push to main,
  and *Run workflow* on any branch) builds the **release** build type
  — minified like a real release — but signs it with a separate
  **test key** (`TEST_KEYSTORE_B64`, `TEST_KEYSTORE_PASSWORD`,
  `TEST_KEY_ALIAS`, `TEST_KEY_PASSWORD`; its certificate digest is the
  variable `TEST_CERT_SHA256`), and uploads it as the artifact
  `kuki-labu-test-apk-<run>` for 7 days. The production key and
  secrets are never read: Gradle's `-PtestApk=true` switches the
  release build type to the `test` signing config (environment
  variables `TEST_KEYSTORE_PATH`, …) and adds `-test.<run>` to the
  version name; without the property nothing changes, and release.yml
  does not pass it. The workflow fails if the APK is signed with the
  production certificate. Every test APK uses the same key, so a newer
  one installs over an older one; a test install and a production
  install cannot update each other (different signatures) — uninstall
  first when switching. Hymns: the rights of all three books are still
  unsettled, so a release-type pack has none, and D-27 keeps unsettled
  text out of public artifacts. A test APK therefore packs the settled
  books (none yet) plus **Sample Hymns** — twelve made-up texts in
  `sample-data/` (book id `ui-sample`; verses, choruses, sol-fa, a long
  title, long lines, a hymn without sol-fa), written for this project
  and marked public domain so they pass the release rule. This amends
  D-27 (3): public CI may upload an APK only when it carries no
  unsettled text. `pack_data.py --sample DIR` adds the sample book
  (and `validate_data.py --data DIR` checks it); `check_release_pack.py`
  fails a pack carrying `ui-sample` unless `--allow-sample` (only the
  test workflow passes it), so a production release can never ship
  the sample book. `tool/test_release_rule.py` covers both. The Test
  Release Build workflow stays disabled.
- **D-51 (2026-12-14)** Test APKs carry the real hymn texts (owner
  decision; supersedes the hymn part of D-50). A test APK packs every
  book in `data/`, like a debug build: `-PtestApk=true` also turns off
  `--release` for the release build type's pack, and the Test APK
  workflow checks that the APK carries every book in
  `data/manifest.json` with its hymns. The made-up `sample-data/` and
  its tool options (`--sample`, `--allow-sample`, `--data`) are
  removed. The texts are already public in this repository; their
  rights are still unsettled (D-37), so test APKs are for checking on
  the owner's and testers' phones, not for handing out, and public CI
  may now upload full-corpus APKs only from this workflow (amends
  D-27 (3)). Unchanged: release builds without the property are
  settled-only, release.yml still checks the shipped pack, test APKs
  are signed only with the test key and kept 7 days, and a test
  install and a production install cannot update each other.
- **D-52 (2026-12-14)** Real UI Part 1 — Library, Search, Saved and
  Settings fixed for large font sizes (owner's design pack "Real UI
  Part 1": screenshots at 1.35×, mockup, README F1–F14). Layout only:
  every style, colour and font stays. (1) The fast-scroll rail and its
  bubble are removed (they covered titles and the sort toggle;
  supersedes the rail part of D-41, per-book scroll positions stay):
  the "# Number" pill becomes a round 56 dp **#** button (**A** in A–Z
  order, glyph sized in dp, long-press tooltip) that opens a **Jump
  to** sheet with **# Number** (the D-40 keypad, restyled: blank · 0 ·
  ⌫ and a full-width Open) and **A Letter** (A–Z grid; letters no
  title starts with are disabled; a letter switches to A–Z and jumps
  to its first title). The Reader's number keypad keeps its "Go to
  hymn number" title and has no letter tab. `FastScrollRail`,
  `FastScrollMarks` and their test are deleted; `domain/LetterJump`
  replaces them. (2) Book tabs show names only; the count moves
  beside "All hymns" ("All hymns 517"); a book tab keeps at least
  12 dp each side and the track scrolls rather than squeeze. (3) Tab
  screens run under the floating dock (`LocalDockInset`): lists end
  with dock + 26 dp of room and fade out beneath it (`fadeBottom`);
  chip rows run edge to edge and fade on a side they can scroll to
  (`fadeEdges`). (4) Saved uses underline tabs instead of a pill
  track; History and Search › Recently opened put "Book · time" /
  the book under the title. (5) The Favourites hint becomes a tip
  card with ×; closing it is stored (`favourites_tip_dismissed`) and
  Reset to default does not bring it back. (6) Settings rows measure
  title + value and stack the value under the title when they do not
  fit (no more mid-word cuts); the collapsed title bar gets a
  hairline. (7) Reset to default becomes a red card row; it confirms
  in a dialog and then offers Undo (`SettingsStore.resetAllToDefaults`
  returns what it cleared, `restoreSettings` puts it back) — amends
  D-44's sheet. (8) Because rows can now stop behind the dock, UI
  tests tap tab-screen rows via `performScrollToAboveDock` (scrolls
  on past the dock, tagged `tab_dock`); a plain `performScrollTo()`
  tapped the dock instead on the API 24 emulator.
- **D-53 (2026-12-14)** Real UI Part 2 — the lyrics page fixed for
  large font sizes (owner's design pack "Real UI Part 2": screenshots
  at 1.5×, mockup, README R1–R13). The phone runs Android 14's
  non-linear font scale, so the lyrics (22 sp → about 27 dp) keep
  their size; the fixes are layout, labels and a few styles. (1) The
  running dock reads **−10s / faster** · ❚❚ m:ss left · **+10s /
  slower** under "Auto-scroll · total m:ss" (the old − and + meant the
  opposite of the Aa sheet); a step at 0:30 or 10:00 is disabled, and
  "m:ss left" is worked out again on every change. (2) Paused, the
  dock reads ‹ · ▶ Resume · › · **× Stop** under "Paused · m:ss
  left"; ♥ steps aside until the run ends and Stop brings the normal
  dock back (amends D-47). The play pill says only "Auto" / "Resume"
  (the time lives in the caption). (3) Only the dock's progress line
  shows while auto-scroll is active; the top bar's line shows only
  when nothing runs. (4) Aa opens at half height and is ordered Text
  size (A− / A+) → Line spacing → **Auto-scroll · this hymn** (m:ss,
  −10s / +10s and a 0:30–10:00 slider in 10 s steps, saved on
  release; "Reset to default (m:ss)" clears this hymn's own length via
  `SettingsStore.clearSongAutoScrollSec`) → Start delay (global, "all
  hymns") → toggles → **Look**: Header, Theme, Page colour
  ("Background" renamed). (5) Header layout "Comfortable" is renamed
  **Roomy** ("More space"), in the Aa sheet and in Customize alike;
  its captions wrap to two lines. (6) ⋮ More: the title wraps to two
  lines and the actions are list rows (40 dp icon tile, label, ›).
  (7) Sheets are fully opaque. (8) The collapsed top bar is one row,
  number + title, for every style. (9) The lyrics run edge to edge:
  under the status bar and under a floating dock, fading out beneath
  both; the list keeps room to scroll its end clear of the dock. The
  reader route is no longer padded by the NavHost; every other
  destination clears the system bars itself. (10) Lyrics: book label
  letter spacing 1.2 sp, sol-fa chip outlined at the row's end, soft
  24 dp verse numbers, 0.6 em hanging indent, and the chorus as a
  tinted band with ⟳ and a small "CHORUS" label instead of the side
  bar and card. (11) UI tests tap lyrics-page items through
  `performScrollToAboveDock(rule, READER_DOCK_TEST_TAG)`; the dock is
  tagged `reader_dock`. Not done: the slider has no value bubble (the
  m:ss chip beside the heading shows the live value).
- **D-54 (2026-12-14)** Real UI Part 3 — polish from the owner's
  phone review of Parts 1 and 2 (seven points, mockups agreed in
  chat). (1) The **#** button really sits bottom right now: its
  `.align` was handed to Material 3's `TooltipBox`, which puts the
  modifier on a Box of its own, so the alignment was lost and the
  button drew top left. `NumberFab` wraps the tooltip in a Box that
  takes the caller's modifier. (2) Chips and tabs never run off the
  screen at a large font size: the Search/Saved book chips are 34 dp,
  13.5 sp, 6 dp apart (the row stays 40 dp tall, so touch targets
  reach past the pill); the Library book tabs are 14 sp SemiBold with
  at least 6 dp a side (was 12 dp, amends D-52) in a fixed 44 dp track
  (40 dp segments, a 1.2× line height; it was 52 dp at the owner's
  1.5× font), and the 1–9 | A–Z toggle is a fixed 38 dp (34 dp
  segments; was 46 dp). Text in the chips, the book tabs, the toggle
  and the sol-fa chip grows with the phone's font size only up to
  1.15× — lyrics and every other text still follow the full system
  scale. (3) The chip row is
  exactly as wide as the search field, the Saved tabs and the cards:
  chips keep their text widths and the spare room is shared out as
  equal side padding (`domain/ChipFit`, no upper cap — the old 16 dp
  cap left the row ending short), laid out SpaceBetween so the last
  chip ends on the 14 dp line. Below 8 dp a side the row scrolls as
  before. Not equal-width chips: the owner wants the row's edges to
  line up, with "Houbungla" still longer than "All". (4) The sol-fa
  chip is smaller and quieter: 32 dp tall (34 dp in Roomy; it was
  41 dp at 1.5×), 12.5 sp SemiBold (13.5 sp in Roomy) capped as above,
  ♪ 13 dp (15 dp), 1.2× line height, outline at 25 %. (5) Focus mode's Exit (⤡) moves to bottom right, where it no
  longer covers the sol-fa chip; it fades to 40 % after 3 s and any
  tap on the page brings it back, and the lyrics keep 80 dp under
  their last line. (6) The chorus mark is Repeat (🔁) instead of
  Autorenew (⟳, which reads as "refresh"; ♪ already means sol-fa).
  In the default layout the chorus band is lighter (6 % / 8 % on
  dark) with a 4 dp accent bar down its start edge, so a long chorus
  is still recognisable mid-scroll — amends D-53 (10), which had
  dropped the side bar; no cards. (7) Settings › Appearance gets a
  **Customize theme** row between Theme and Font (with the "Custom"
  pill once anything is changed); Theme keeps its Customize card, and
  both open the same Style Customizer. (8) Focus mode hides the top
  bar and with it the hymn number, so the Compact and Roomy headers
  lead the book label with the number in the accent colour:
  "2 · HOUBUNGLA" (Classic already shows it big). The normal page
  keeps the number in the top bar only.
- **D-55 (2026-12-14)** A smaller APK: the bundled fonts are subset
  to Latin and release builds carry phone ABIs only. (1)
  `tool/subset_fonts.py` (fontTools, pinned in ci.yml; a build tool,
  not shipped) keeps Basic Latin, Latin-1, Latin Extended-A, the
  spacing accents, General Punctuation and € ™ −, plus any other
  character used in data/, the UI strings, the Kotlin sources or
  res/raw when the font has it. The hymns use ASCII plus ’ ‘ “ ” … ₗ
  ♭ only, so nothing visible changes: shaping all 17,282 distinct
  hymn and UI lines with HarfBuzz gives the same glyphs and positions
  before and after, with and without `tnum`. Layout features,
  hinting and every name record stay; file names, family names and
  the font XML do not change. A character a font lacks is drawn by
  the system font, as before (♭ is in none of the 21 families).
  Latin Extended-A stays in every font (amends D-7's "no Latin
  Extended"). (2) Families with an OFL Reserved Font Name stay as
  published, because a modified copy may not use the reserved name
  and the app keeps the names: IBM Plex Sans ("Plex"), Lora,
  Merriweather, Playfair Display and Source Serif 4. The tool reads
  reserved names from `res/raw/ofl_1_1.txt` and from each font's
  copyright record; IBM Plex's notice there now names "Plex", as its
  upstream OFL.txt does. (3) CI runs `subset_fonts.py --check`: a
  font that is not subset, has no notice in ofl_1_1.txt, or lacks a
  letter the hymns or UI strings use fails the build. A new or
  replaced font goes through the tool before it is committed. (4)
  Release builds (store and test APKs) carry arm64-v8a and
  armeabi-v7a native code only. The bundled SQLite library is about
  1.2 MB per ABI; x86 and x86_64 serve emulators and a few x86
  Chromebooks, which can no longer install a release APK. Debug
  builds keep every ABI for the x86_64 emulator tests. (5) 32 of the
  42 font files are subset: fonts 7.03 → 3.89 MB on disk.
- **D-56 (2026-12-14)** Real UI Part 4 — Haptic feedback, a shorter
  Reset to default row, and no source line under the lyrics (owner's
  request; mockups agreed in chat). (1) **Settings › Appearance ›
  Haptic feedback**, a switch row like Keep screen on, last in the
  group, **on by default** (`haptics_enabled`; Reset to default puts
  it back on and its dialog now names it). Off, the app never
  vibrates; on, the phone's own Touch feedback setting still applies,
  as the feedback goes through the view. `ui/components/Haptics.kt`:
  `ProvideAppHaptics` at the root provides the setting as
  `LocalHapticsEnabled` — a local of the app's own, because bottom
  sheets and dialogs run in windows that provide `LocalHapticFeedback`
  afresh — and swaps `LocalHapticFeedback` for a silent one in the
  main window when off, which quiets the framework's own feedback
  there (text handles). `rememberAppHaptics()` gives six kinds: key
  (keypad digits, letters, ⌫), press (Open, auto-scroll ▶ / ❚❚ / × /
  −10s / +10s, ‹ › to an existing previous or next hymn), toggle on /
  off (switches; ♥ on the lyrics page; removing a favourite in Saved),
  segment (another tab, filter chip or lyrics header picked), step
  (a slider passing a step under the finger: callers snap to 1 sp,
  10 s or 2 dp, so the value only changes at a step; a tap ticks once)
  and long press (verse or chorus long press; ⌫'s long press, which
  clears — its `combinedClickable` framework buzz is turned off so the
  setting governs it). (2) **Reset to default** is the red tile and
  title only: the caption "Theme, font and reading settings" is gone
  (the confirm dialog says what is reset), the tile is 36 dp and the
  row has 8 dp above and below, about 52 dp instead of 62–108 dp,
  never under the 48 dp touch target. (3) The lyrics page no longer
  ends with "Source: Houbungla, hymn 1" (D-46): it repeated on every
  hymn, while the book and number are in the top bar and each book's
  source is in Settings › About. A 16 dp end spacer
  (`READER_END_TEST_TAG`) keeps the setlist's next card apart and
  gives tests a place to scroll to; `domain/SourceLine.kt` and its
  test went with the line. The data keeps each text's source.
- **D-57 (2026-12-14)** Every theme passes its contrast floor, checked
  by a JVM test instead of by hand (DESIGN.md's open "re-run the
  contrast table" item). `ContrastTest` measures every `UiStyle`
  preset with the WCAG relative-luminance formula, laying translucent
  tokens over what they sit on (card on canvas, dock on canvas, active
  tab on dock) first: lyrics (`onSurface`) on the page and on cards
  ≥ 7:1; secondary and accent text, `onPrimary` on `primary`, pill,
  tab and badge labels ≥ 4.5:1; and the lyrics page's five chosen
  backgrounds (Sky, Lavender, Cream, Mint, Night) with their lyric,
  accent and meta colours, now named in `ui/reader/ReaderPageColors.kt`
  instead of literals in the reader. Thirteen pairs in seven presets
  were under 4.5:1 and are darkened or lightened just enough, keeping
  each hue: Bento Vibrant's coral `#EA4C59` → `#CF3045` (primary,
  active pill and tab; 3.50 → 4.77:1 on the canvas) and its active
  tab gradient now starts from `navActiveTint`, so the white label
  keeps 4.5:1 across it; Cyberpunk Synth's `onPrimary` white → ink
  `#14061F` on its pink primary (3.67 → 5.32:1) and its active pill
  `#EC4899` → `#D61F70` (3.53 → 4.90:1); the inactive tab label in
  Linear Dark `#64748B` → `#708198` (3.86 → 4.62:1), Nordic Zen
  `#64748B` → `#606F85` and Soft Clay `#7D7469` → `#776E64`; the
  active tab label in Liquid Glass (Light) `#1D4ED8` → `#1C4CD4`,
  Soft Clay `#A85438` → `#9B4D34` and Sakura Blush `#BE185D` →
  `#B21757`. A new or changed token that misses a floor fails
  `./gradlew test`.
- **D-58 (2026-12-14)** A splash screen, and the app opens in its saved
  look (DESIGN.md's "the splash screen is a Phase 0 remainder"). (1)
  The manifest launches MainActivity in `Theme.KukiLabu.Starting`:
  the launcher icon's foreground centred on its navy `#00031F`, no
  text. Android 12+ draws it as the system splash
  (`windowSplashScreenBackground` + `windowSplashScreenAnimatedIcon`,
  `values-v31`); Android 7–11 show the same as the window background
  (`drawable/splash.xml`). No new dependency: the platform attributes
  do it, not `androidx.core:core-splashscreen`. (2) Nothing is
  composed until the saved settings have been read, so the splash
  background shows through and the first screen starts in the saved
  theme, font and style instead of drawing the defaults for a frame or
  two first; then the window background becomes the style's canvas. If
  the settings file is slow, the defaults are used after 1 s rather
  than a long splash. No frame is held back: a first try kept the
  first frame with a pre-draw listener, and CI showed every test that
  launches MainActivity timing out — a cancelled draw schedules the
  next one at once, so the main thread never goes idle, and the
  Compose test clock that would load the settings only runs once it
  has. (3) `SplashTest` (instrumented) checks the launch theme and
  that the splash gives way to the style's canvas within 15 s.
- **D-59 (2026-12-14)** Sliders show their value while dragged, and land
  where the finger is. (1) `StyledSlider` takes an optional
  `valueLabel`; while a drag is in progress a bubble with that text
  sits 6 dp above the thumb, centred on it and clamped to the track's
  width, drawn outside the slider's own 34 dp height so rows do not
  grow. Text size ("22 sp"), auto-scroll duration ("4:30", in the
  lyrics page's Aa sheet and Settings › Auto-scroll) and the Style
  Customizer's glass blur use it. The bubble has no semantics of its
  own (the slider already reports its value to TalkBack) apart from a
  test tag. (2) Bug fix: a touch was mapped with a fixed 28 px inset
  while the track is drawn 12 dp in, so on most phones (12 dp ≈ 31–48
  px) the drawn ends were not the range's ends and a finger on the
  thumb moved it. Both now use one `SLIDER_PAD_X`. (3)
  `StyledSliderTest` (instrumented): taps on the track's ends give
  the range's ends and the middle gives the middle; the bubble exists
  only between finger down-and-drag and up.
- **D-60 (2026-12-14)** Auto-scroll respects reduced motion
  (DESIGN.md §5's "reduced-motion respected by auto-scroll"). When
  Android's Remove animations is on (animator duration scale 0, read
  once per lyrics page by `ui/components/ReduceMotion.kt`), auto-scroll
  no longer glides a pixel or two every frame: the distance it owes is
  held back and scrolled in one jump once it reaches about three lyric
  lines (`AutoScrollMath.REDUCED_MOTION_JUMP_LINES` × text size × line
  spacing). Everything owed goes in each jump, so the run still ends
  when its duration says. Countdown, pause, a finger on the page and
  the dock's controls work as before. No new setting: the phone's own
  accessibility switch decides. `AutoScrollMathTest` covers the
  hold-back; the CI emulators run with animations off, so the
  instrumented auto-scroll tests run the stepping path.
- **D-61 (2026-12-14)** Setlists reorder by dragging (the research
  roadmap's "reorder controls in addition to drag", now the other way
  round: the menu existed, drag did not). In an open setlist the row's
  handle starts a drag: the row lifts (z above its neighbours, 2 %
  larger, opaque canvas fill, accent outline) with a long-press buzz,
  follows the finger, and swaps with a neighbour as soon as its middle
  passes into it (a segment tick each time); dragging past the list's
  top or bottom edge scrolls it. Letting go glides the row into its
  slot and writes the whole order once, in one transaction
  (`HymnRepository.reorderSetlist`), only if it changed. The order
  written is `domain/SetlistOrder.reordered(current, wanted)`: the
  dragged order as far as it names entries still there, then any
  entry added meanwhile, so a stale drag never adds, drops or repeats
  a hymn. A tap on the handle still opens Move up / Move down /
  Remove, the path TalkBack and Switch Access use. Tests:
  `SetlistOrderTest` (`moved`, `reordered`) and `SetlistReorderTest`
  (instrumented: a drag of about one row moves the first hymn below
  the second and saves it; a tap still opens the menu).
- **D-62 (2026-12-14)** Setlist auto-advance (PLAN.md Phase 2's
  "connect optional setlist auto-advance with setlist run mode").
  Settings › Auto-scroll gains **Next setlist hymn automatically**, a
  switch row under Start delay, **off by default**
  (`setlist_auto_advance`; Reset to default turns it off). When it is
  on and a run in a setlist reaches the end of a hymn that has a next
  one, the next-hymn card's action reads "Next in n s" and counts
  down: n is how long one more screen of lyrics would take at the
  run's pace (`AutoScrollMath.setlistAdvanceHoldSec`, 5 s to 120 s),
  because the last screen is still being sung when the scroll stops.
  At 0, or on a tap on the card, the next hymn opens and starts
  auto-scrolling by itself after the usual start delay (a one-shot
  hand-off, `SetlistAutoAdvance`, keyed on the entry, so a hymn opened
  any other way never starts on its own). A finger on the page cancels
  the countdown and stays; ▶ again starts a new run. The last hymn in
  a setlist never counts down. Tests: `AutoScrollMathTest` (the hold),
  `SettingsScreenTest` (the switch saves both ways),
  `ReaderSetlistAdvanceTest` (instrumented: a run's end counts down,
  the next hymn opens and is auto-scrolling). The test jumps to the
  end (`performScrollToKey` on the end spacer, now keyed; not
  animated, so it needs no frames while the test holds the clock)
  instead of playing 30 s of frames by hand — on the API 24 emulator
  that took long enough that the job sat for over half an hour — and
  pauses the new run before it ends. The
  ui-tests jobs now stop after 30 min (`timeout-minutes`) instead of
  GitHub's 6 h default.

- **D-63 (2026-12-14)** The reader's largest text is tested: the
  last open item of the original harness list that the app can
  already meet. `ReaderFontScaleTest` (instrumented, API 24 and 36)
  opens Houbungla 2 at the 40 sp maximum with the system font scale
  overridden to 200% (`DeviceConfigurationOverride.FontScale`), then
  checks, at the top of the hymn and after scrolling to its end, that
  every wrapping lyric text lays out without visual overflow and
  inside the screen's width, and that the top bar's number and the
  dock stay on screen. DESIGN.md's "not yet armed" note on the reader
  scale is replaced by the test. Its first run found one clipped
  text: the top bar's "Aa" (18 sp in the 46 dp circle) spilled out at
  200%. "Aa" is that button's icon, so it is now 18 dp, fixed like the
  icons beside it and the verse number in its disc. The two long
  reader tests (this one and `ReaderSetlistAdvanceTest`) also get a
  4 min JUnit `Timeout` that reports the stuck thread: the API 24
  emulator job sat until its 30 min limit more than once with no
  clue which test was waiting. The auto-advance test now clears an
  untaken hand-off when it ends, so a failure there cannot start a
  later test's hymn scrolling by itself.
- **D-64 (2026-12-14)** Guitar chords over the lyrics, the PLAN's
  "Optional Guitar Chords / Key Toggle" (Phase 4). (1) Data: a song
  may carry `key` ("G", "Bb", "F#m"), `chords` — one list of ChordPro
  lines per stanza, "[G]Tonsot a [C]Pathen" — and `chorusChords` for
  the chorus. They are optional and travel in the pack only when a
  song has them, so every existing song, the pack and its
  `contentHash` are unchanged. `validate_data.py` fails a chord line
  that, with its [chords] removed, is not exactly its lyric line (or
  holds a broken bracket or a non-chord such as [Verse]), and a key
  of another shape; `tool/test_chord_rule.py` proves the rule on a
  fixture in CI. (2) The app parses chords with `domain/ChordPro.kt`
  and shows them only when every line of every stanza matches — a
  hymn whose chords drifted from its words shows plain lyrics rather
  than chords over the wrong syllables. (3) Show chords is a toggle
  in the reader's Aa sheet, beside Show sol-fa, off by default and
  app-wide; it appears only on a hymn with chords and names the key
  ("Show chords · Key of G"). The PLAN put a Chords chip in the top
  bar; the top bar already holds the number, title and actions, and
  a chip there would show on no hymn today, so the toggle sits with
  the other reading toggles. (4) Each chord is bold, in the accent
  colour, at 0.72 × the lyric size over the syllable it falls on; a
  word is one unit (chord-over-syllable columns) and words wrap like
  text, so a chord never sits over the wrong word after a wrap. A
  chord wider than its syllable widens that column, as on a printed
  chord sheet. TalkBack reads the lyric line, never "G" or "C".
  No book has chords yet; they arrive with the data.
- **D-65 (2026-12-14)** Customize has one door: the Settings row
  "Customize theme". The Theme screen opened with a Customize card
  above the style grid, so the same Style Customizer sat behind two
  entries a row apart; the owner asked for one. The card and its
  strings are gone and Theme is the style grid alone — the Settings
  row keeps the "Custom" pill that shows once something is changed.
  Test: `SettingsScreenTest` opens Theme and finds no Customize card.
- **D-66 (2026-12-14)** The logo moves to a light sky. The owner saw
  three mockups of the same book and note — (A) as it was, glowing on
  navy `#00031F`; (B) flat on white; (C) the colourful pages kept,
  the navy and the glow gone, a light sky behind (`#E4F0FF` →
  `#F4EEFF` → `#FFF4F8`) and the note deep blue (`#2447B8` →
  `#14286E`) so it still reads on the light ground — and chose C.
  (1) `docs/brand/kuki-labu-logo.svg` and the 512 px PNG are the new
  art; every launcher size is regenerated from it. (2) The adaptive
  icon's background is now the sky gradient as a vector drawable and
  the foreground is the book and note alone (it was the whole art,
  navy included); the monochrome layer is unchanged. (3) The splash
  colour is the sky as one flat colour, `#F2F0FF`, and the launch
  theme asks for dark status and navigation bar icons on it (the
  first edge-to-edge call too), since white icons vanish on a light
  splash; once the first screen draws, the style sets its own bars as
  before.
- **D-67 (2026-12-14)** One keypad sheet, every book, a swipe between
  them. The owner asked for three changes, seen in mockups first.
  (1) The Library's Jump to sheet loses its "# Number | A Letter" row
  and the A–Z grid (D-52's letter jump): the sheet is the number
  keypad alone, titled "Go to hymn number" like the lyrics page's,
  and the round button always reads "#". The 1–9 | A–Z order toggle
  stays; an A–Z list is scrolled by hand. The row tint the letter
  jump used and the `LetterJump` helper go with it. (2) The lyrics
  page's keypad, which offered only the open book, gets the same
  book chips, opening on the current book; the picked hymn of any
  book opens in place of this one. (3) On either sheet a horizontal
  swipe steps to the next or previous book, as tapping the
  neighbouring chip would: 56 dp or a fling (600 dp/s) on release,
  mirrored right-to-left, nothing past either end. The typed number
  stays, so "3" then a swipe previews hymn 3 of the next book. The
  number and its title lean with the finger (0.3 × the drag) and
  ease back; with Remove animations on they hold still. A drag that
  starts on a key does not type it.
- **D-68 (2026-12-14)** The lyrics page follows the finger. A
  sideways swipe used to do nothing until release, then open the next
  or previous hymn past 96 dp. Now (the owner's item 3, seen in a
  mockup first) the page moves with the finger and the neighbouring
  hymn — its header and first three verses, laid out where its own
  page will put them — comes in beside it, 16 dp apart. On release
  the page turns past 35 % of the width or on a fling (800 dp/s) in
  the direction dragged: it slides the rest of the way in 220 ms and
  that hymn opens; otherwise it springs back. In a setlist run the
  neighbours are the setlist's, as for ‹ ›. Towards a side with no
  hymn (the first or last of the book or setlist) the page moves 0.3 ×
  the drag, at most 12 % of the width, and springs back. With Remove
  animations on the page holds still and the old release-only 96 dp
  rule applies. The arithmetic is `domain/PageSwipe.kt`. Hymn to
  hymn, navigation's 700 ms cross-fade is now 200 ms (for ‹ ›, the
  keypad and edge taps too): after a swipe the neighbour is already in
  place, and a long fade showed two pages at once. The drawn
  neighbour is only a picture — TalkBack and taps never reach it.
  The first touch on a freshly opened hymn used to be lost — a tap
  or a swipe did nothing until it was repeated: Compose starts the
  page's gesture block on that touch and hands it over once the block
  suspends, and the tap and drag detectors were launched after that.
  Both now start undispatched, so they are listening in time. The
  smoke test's system Back goes through UiAutomation, which the API 24
  emulator does not refuse while a popup's window takes focus.
- **D-69 (2026-12-14)** Swipe between books in the Library. The
  owner asked that a sideways swipe change the category on the
  Library, Search and Saved screens, with the chips still tappable
  and always in agreement with the page. The Library goes first:
  each book is a page of a `HorizontalPager` (`CategoryPager` in
  `ui/components`, shared with the other two screens once they
  follow), with its own hymn list and its own saved scroll position
  (D-41). A tap on a book tab slides the pager there (jumps with
  Remove animations on); a swipe that comes to rest on another page
  selects that book. The selection follows the page only once the
  pager rests, so a tap's slide past a middle book never selects it
  on the way. Up and down stays the list's own scroll: the pager
  only takes a mostly sideways drag. Only the page on screen is
  composed, and its neighbour during a swipe. While the books are
  still loading the Library stays blank instead of flashing "no
  books". Test: `LibraryScrollTest` swipes to Ladeilhen and back,
  the tab following, Houbungla still at its last hymn.
- **D-70 (2026-12-14)** Swipe between Search filters and Saved tabs,
  the rest of the owner's sideways-swipe request (D-69). Search: each
  book filter — All, Houbungla, Ladeilhen, Lachom — is a page of the
  same `CategoryPager`, under the field and the chips. Each page asks
  for its own results and its own Recently opened, so the page swiped
  in shows that filter's hits rather than the old filter's; only the
  pages being composed run a search, and the selected filter's hits
  still decide whether Search on the keyboard records the query. The
  did-you-mean correction now travels with the results it belongs to
  instead of in a separate value. Saved: Favourites, Setlists and
  History are the three pages; the tab bar slides to the page swiped
  to. An open setlist stays open on its page, Back and a second tap on
  Setlists still return to all setlists, and a setlist row's drag
  handle keeps its drag (it takes the touch before the pager can).
  As in the Library, a tap on a chip or tab slides there (jumps with
  Remove animations on) and a swipe selects only once the pager
  rests. Test: `CategorySwipeTest` swipes Search from All to
  Houbungla and back, and Saved from Favourites to History and back,
  the chip or tab following each time, then taps one.
- **D-71 (2026-12-14)** A screenshot tour for design reviews, step 1
  of the owner's default-UI consistency plan. Before tokens, chip sizes
  or sheet shapes change, the owner reviews pictures of the real app,
  not mockups: the `ScreenshotTour` instrumented class walks every
  screen, sheet and dialog in the default style and saves a PNG of
  each, at system font scales 1.0, 1.3 and 2.0, so mismatched chips,
  labels and sheets show side by side and a later change can be
  compared before and after. It runs only from the manual Screenshot
  tour workflow (any branch, optional other style), never in CI's
  `ui-tests`, which skip it. It asserts nothing about behaviour beyond
  being able to reach each screen. The artifact lives one day and is
  deleted after download, since the pictures show unsettled hymn
  texts.
- **D-72 (2026-12-15)** One book bar everywhere, the first of the
  owner's step 2 decisions from the screenshot tour (D-71). Choosing a
  book and filtering by book used two components — the Library's
  joined bar of tabs and Search's and Saved's separate chips, Saved's
  in a softer fill, the keypad sheet's tabs a size smaller — so the
  same four names looked different on every screen. Now they are one
  component at one size: the Library's book bar (`StyledSegmentedTrack`
  with `large`) on the Library, in the Go to hymn number sheet, and as
  the All · Houbungla · Ladeilhen · Lachom filter on Search and on
  Saved's Favourites and History, the selected one in the solid accent
  everywhere. The owner chose this over chips everywhere and over bars
  for choosing with chips for filtering, after pictures of each drawn
  by the real app. The bar keeps its rules: equal widths when they
  fit, natural widths when not, sideways scroll as a last resort, and
  the selected segment kept in view. The separate filter chip row,
  its width-sharing helper (`domain/ChipFit`) and the edge fade only
  it used are removed. Test: `BookBarTest` checks a book's segment is
  the same height on the Library, in the keypad sheet and on Search.
- **D-73 (2026-12-15)** The book bar's segments are 48 dp tall, up
  from 40 dp (the track 52 dp, up from 44 dp), the owner's second step 2
  decision after pictures of 40 dp and 48 dp side by side. 48 dp is the
  touch size Android recommends, so every book, filter and choice in
  the bar is easy to hit; the cost is 8 dp less list under each bar,
  which the owner accepted. The labels stay
  14 sp SemiBold, so the extra height is free space around them. The
  other choices that share the bar's size — line spacing and the
  auto-scroll delay in the reading sheets — grow with it, so they
  still match the book bar. Test: `BookBarTest`
  also checks a book's segment is 48 dp tall at the default font size.
- **D-74 (2026-12-15)** The book bar's labels grow with the phone's
  font size and go short when they must, the owner's third step 2
  decision after pictures at 100%, 130% and 200% of capped labels,
  growing labels that scroll, and growing labels with short names.
  The labels were capped at 1.15× (D-54) to keep the bar from
  scrolling, which left them small for the readers who had asked for
  large text.
  Now they are 14 sp at any font size and the segments, at least
  48 dp, grow taller with them. When the full names no longer fit,
  the selected book keeps its full name and the others go to short
  names — HBL, LDL, LCM — else every name goes short, and only then
  does the bar scroll (`BarLabels`). The short names live in
  `domain/BookShortName` beside `BookOrder`, which already knows the
  three books; another book gets its title's first three letters
  until the book data carries a short name of its own. A shortened
  segment still tells a screen reader the full name. Line spacing and
  the auto-scroll delay, which share the bar's size, grow the same way
  without short names. Tests: `BarLabelsTest` (the choice and the
  names), `BookBarLargeTextTest` (at double font size the bar fits a
  320 dp phone in every style without scrolling, every segment at
  least 48 dp and named in full; the labels grow with the font size).
- **D-75 (2026-12-15)** One sheet header on every sheet, the first
  half of the owner's fourth step 2 decision (the second, no
  close-only buttons, is its own change). The sheets had three
  headers: the keypad sheet a 21 sp title, the lyrics page's sheets
  26 sp with no title on More options, and Settings' 26 sp, with an
  icon on Auto-scroll and no title at all on About and App updates
  (their × floated over a hero). Now one `SheetTitleBar` draws them
  all: the title centred and 26 sp Bold, wrapping rather than cut, and
  a stronger × — a 40 dp shape filled with the text colour at 10 %
  around a 24 dp icon, 48 dp to touch, its shape following the style
  — that the owner chose over a "✕ Close" chip, which would read
  like Search's removable filter. An empty space as wide as the × on
  the other side keeps the title truly centred; Open-source licences
  puts its ← there. More options is titled "More options", About
  "About" and App updates "App updates"; App updates' hero (tile,
  title, installed version) becomes a line "Installed v…" under the
  header, and no title carries an icon. The keypad sheet's title is
  "Hymn number" — the # button's long-press and screen-reader label
  stay "Go to hymn number". The lyrics page's sheets take Settings'
  28 dp corners (were 32 dp). Test: `SheetTitleBarTest` (the title a
  heading centred with and without ←, the × 48 dp in all 20 styles; a
  long title at double font size wraps instead of being cut).
- **D-76 (2026-12-15)** No close-only buttons in sheets, the second
  half of the owner's fourth step 2 decision (the first is D-75).
  With the stronger × in every sheet header, a Done, Close or Cancel at
  the bottom only repeated it and pushed real content down, so they
  are gone: Done on Text & spacing, Auto-scroll and Open-source
  licences, Close on About, Cancel on More options, and Done beside
  Check again (up to date) and Try again (offline, error) on App
  updates. Buttons that act stay: Check again and Try again now take
  the full width alone; Later beside Download stays, being the other
  half of a choice, and so does Cancel while checking, which stops
  the check. The keypad sheet's Open becomes the same 54 dp sheet
  button as Settings' (it was its own 48 dp key-shaped pill), as in
  the pictures the owner approved, and keeps its press haptic. Tests:
  `SettingsScreenTest` closes Text & spacing and Auto-scroll with the
  × and checks there is no Done there and no Close on About;
  `LibraryReaderSmokeTest` checks More options has its heading and no
  Cancel.
- **D-77 (2026-12-15)** One dialog style, the owner's fifth step 2
  decision, after pictures of the same dialog in the three styles the
  app had: the plain Material dialog with text buttons (the five
  setlist dialogs), the frosted card with text buttons (Reset to
  default) and the frosted card with pill buttons (Custom text size).
  The owner chose the frosted card with pill buttons — big, easy to
  hit, the action in the accent or red so it reads at once, and in
  keeping with the 48 dp bars and the 54 dp sheet buttons — with the
  title centred at 21 sp Bold like the sheets' centred titles. Now
  `AppDialog` draws every dialog: the centred heading, an optional
  body and text field (`DialogTextField`), and the buttons in two
  equal halves when every label fits, else stacked full width with the
  action on top, so no label is ever cut (the owner saw "Delete
  setlist" stack even at 100%). The confirming Delete and Reset are
  filled red. Test: `AppDialogTest` (side by side in equal halves;
  stacked with the action on top at double font size; one button full
  width; the title a heading and Cancel dismissing in all 20 styles).
- **D-78 (2026-12-15)** One set of text roles with Material weights,
  the owner's text round. The owner asked why Search, Saved and
  Settings' titles look too big, wanted the sheet and dialog titles
  back at the start (amends D-75 and D-77's centring), bold only where
  Material uses it, and no title wrapping at large font sizes; then
  chose, from pictures of every screen, sheet and dialog at font sizes
  1.0, 1.3 and 2.0, proposal A (the Material 3 sizes) over B (a step
  larger). Found before: 29 different fixed sizes, the Theme and Style
  Customizer screens' titles (16 sp) smaller than the sheets' (26 sp),
  Bold on 109 texts — titles, every button, tabs, numbers, row names —
  and the bundled fonts carrying only Regular and Bold, so SemiBold
  drew Bold and Medium drew Regular. Now the roles live in `AppType`:
  screen title 28/36 sp SemiBold (Search, Saved, Settings; was 36 sp
  Bold; Bold in Brutal, which had Black); title 22/28 sp SemiBold for
  every sheet, dialog, sub-screen (Theme, Customize), an open
  setlist's name, the small title bar shown on scroll and the empty
  states (were 26, 21, 16, 26, 17.5 and 20 sp Bold); section 18/24 sp
  SemiBold for section headers and labels over a control (were 17–20
  sp Bold), also the app's name in About so it no longer competes with
  the sheet's title; spaced capitals 12.5 sp SemiBold; buttons 16/22 sp
  Medium; a row's main line 16 sp Regular, Medium when it names
  something you open. Titles of sheets, dialogs and the small title bar
  sit at the start, a ← before the title when there is one. Search's
  group headers ("In titles 65") gain Medium. Bold stays for the hymn
  text, the hymn number on the lyrics page, the Brutal style and the
  Style Customizer's previews. Fonts: the owner chose all 20 families
  with four weights over keeping the titles in Inter, because a font
  picked in Settings must change the titles too, accepting a bigger
  app (fonts 3.9 → 7.6 MB). Each family adds Medium and SemiBold from
  the same Google Fonts files as its Regular and Bold (for the
  reserved-name families the shipped Regular and Bold are
  byte-identical to them); reserved-name families stay as published,
  the rest are subset (D-55). Titles worded to fit one line at 200 %:
  Licences (the About row keeps "Open-source licences"), Import
  setlist, Reset settings?, Custom size, Customize, and the licence
  texts SIL OFL 1.1 and Apache 2.0 (the rows keep the full names).
  Still shortened with … at 200 % in every proposal, left for later:
  the Favourites tab and the Search hint. An app-wide text size
  setting comes after this round, on these roles. The pictures'
  branch `samples/text-round` is kept, never merged; the repository
  is to become private, so the owner asked that nothing be deleted.
  Test: `SheetTitleBarTest` checks the title starts at the sheet's
  start, or just after the ←, in every style.
- **D-79 (2026-12-15)** A page-by-page text check of Library, Lyrics,
  Search, Saved and Settings against Material 3, at 100 %, 130 % and
  200 % font size, the owner's step after D-78. Four more roles in
  `AppType`: body 16/24 sp Regular (messages, empty states),
  supporting 14/20 sp Regular (a row's second line, notes, tips,
  captions under a control), label 14/20 sp Medium (chips, small
  buttons, value bubbles, counts) and caption 12/16 sp Regular
  (footnotes, slider ends); the five pages' hand-set sizes (10–18.5
  sp, many SemiBold) now use the roles. Medium whether chosen or not
  on the book bar, 1–9 | A–Z, line spacing, start delay and Saved's
  tabs, so nothing shifts when the choice changes; list numbers 16 sp
  Medium; Search's group headers in spaced capitals. At 200 % no
  label on a control is cut with … any more. Shorter labels: Aa's
  "Auto-scroll · this hymn" → "Auto-scroll", "Reset to default
  (2:30)" → "Reset to 2:30", "Repeat chorus in full" → "Repeat
  chorus", Settings' "Next setlist hymn automatically" → "Next hymn
  automatically" (its caption shortened too), a setlist entry's
  "Remove from setlist" → "Remove", the reset dialog's body and
  About's footnote shortened. Where wording is not enough: the
  Continue card falls back to the book's short name ("Continue · HBL
  #1"); the setlist bar reads "1 of 3 · Sunday service", the place
  first; the dock's ▶ pill drops its label, and a lyric card size
  chip its name and then its outline, when they do not fit
  (`FitRow`); the verse sheet's tiles take two lines; colour names
  under the lyric card's dots get their full width; "Next in
  setlist" puts Next › under the title from 150 %. The owner picked
  from two proposals (pictures on the kept, never-merged branch
  `samples/text-check`): the Search hint "Number, title or lyrics"
  (B, over "Search hymns": it tells what can be searched and fits at
  200 %), and Saved's tabs that keep the user's text size and scroll
  sideways when too wide (A, Material's scrollable tabs, over
  capping the labels at 150 %), and "Auto-scroll" (A, the dock's and
  Settings' word, over "Scroll time"). Noto Sans, bundled by D-23
  but drawn nowhere since Inter became the default, is removed with
  the owner's leave (its font files, `noto_sans.xml` and
  `docs/licenses/NotoSans-OFL.txt`): the licences list 20 font
  families. The Style Customizer's texts are left for the round of
  the 19 styles.
- **D-80 (2026-12-15)** The font picked in Settings reaches the list
  numbers and the Auto-scroll time, the first fix the owner chose from
  the text-size audit after D-79. Three texts set a bare text style,
  which replaces the theme's and so drew the system font whatever font
  was picked, against D-78's rule that a font picked in Settings
  changes every text: a Library row's hymn number, the number column
  of the Search, Saved and setlist panels (a second, identical private
  style) and the big time in the Auto-scroll sheet. The two number
  styles are now one that carries the picked font; the number column
  is measured in that font, and measured again when the font changes,
  so the titles still line up. Sizes, weights and spacing are
  unchanged. Test: `PickedFontTest` checks that the numbers and the
  time are drawn in the picked font (Lora).
- **D-81 (2026-12-15)** The text roles take the Material 3 type
  scale's sizes and line heights, the owner's next step from the
  text-size audit after D-80. D-78's proposal A had kept three sizes
  the scale does not have and a shorter line: section 18 sp, spaced
  capitals 12.5 sp, buttons 16/22 sp and a row's main line 16/22 sp.
  From pictures of every screen, sheet and dialog at font sizes 1.0,
  1.3 and 2.0 the owner chose C (Material 3's sizes with the app's
  weights) over A (as D-78) and B (Material 3 exactly: Regular titles
  and Material's letter spacing). Now section 16/24 sp SemiBold
  (titleMedium's size), spaced capitals 12/16 sp SemiBold, still 1 sp
  apart (labelMedium's size), buttons and Saved's tabs 14/20 sp Medium
  (labelLarge), a row's main line 16/24 sp, Regular or Medium
  (bodyLarge). Titles stay SemiBold, and no role but the spaced
  capitals adds letter spacing: in B, Material's 0.5 sp on body text
  wrapped more row titles onto two lines and at 200 % cut a setlist
  entry's title with …. Seen in the pictures: at 200 % Saved's three
  tabs fit without scrolling (they still scroll when too wide, D-79),
  and the Continue card's title fits one line at 100 %. The sizes set
  by hand outside the roles are the next step. The pictures' branch
  `samples/type-scale` is kept, never merged. Test: `AppTypeTest`
  checks every role's size and line height against the Material 3
  type scale, its weight, its letter spacing and that it carries the
  picked font.
- **D-82 (2026-12-15)** The sizes still set by hand outside the
  reader move onto the text roles, the owner's next step after D-81.
  From pictures of the Library, keypad, Search, Settings, Font sheet,
  Theme and Auto-scroll sheet at font sizes 1.0, 1.3 and 2.0 the owner
  chose B, the nearest role, everywhere, and C for the theme cards'
  names. A new role, small label 12/16 sp Medium (Material's
  labelMedium size), serves the bottom bar's tabs, the "Custom" pill,
  the theme cards' names and the counts in badges (Search's group
  counts and a setlist entry's place, which drew the same before).
  Now: the bottom bar's labels 12 sp Medium whether chosen or not (were
  10 sp, SemiBold when chosen), growing with the font size only until
  their letters are 20 dp tall — today's size at 200 % — so the four
  labels still fit; the count by "All hymns" body 16/24 sp; a recent
  search chip label 14/20 sp Medium like every chip (was 16 sp, and the
  three chips now fit one line at 100 %); the theme cards' names small
  label 12/16 sp (B, label 14 sp, wrapped "Liquid Glass" at 200 %) and
  their second line caption 12/16 sp (was 11 sp); the keypad's hint
  and the hymn's book and number supporting 14/20 sp, the matching
  title 16/24 sp Medium (was 16.5 sp SemiBold), "No hymn …" supporting
  14/20 sp (was SemiBold); Settings' rows on the row role 16/24 sp, so
  the 0.5 sp letter spacing they inherited is gone and at 200 % "Theme
  · Liquid Glass" stays on one line; the Font sheet's rows 16 sp (were
  17 sp); the Font row's "Aa" fixed at 17 dp like an icon, so it no
  longer overflows its tile at 200 %; the Auto-scroll slider's ends
  caption 12/16 sp, as the role says; the # button's tooltip caption
  (was 13 sp); a dialog's body supporting and the Library's empty
  state body, without Material's letter spacing. The keypad's number,
  its keys and the other big numbers are left for the next step. The
  theme cards' second line still ends in … at 200 %, as before. The
  pictures' branch `samples/hand-set-sizes` is kept, never merged.
  Tests: `BottomBarLabelTest` checks the label's role and its 20 dp
  limit; `TextRolesInUseTest` checks the bottom bar's labels, a
  Settings row, the Font sheet's rows and a theme card's name in the
  app.
- **D-83 (2026-12-15)** The big numbers move onto text roles, the
  step D-82 left for later. From pictures of the Auto-scroll sheet, the
  keypad, the lyrics page and More options at font sizes 1.0, 1.3 and
  2.0 (A as now, B the nearest Material 3 size each, C one display
  size for the big three) the owner chose: the Auto-scroll time C, the
  keypad's typed number 45 sp, its keys 24 sp, the lyrics page's top
  bar number 28 sp and 16 sp in the pill, and More options' number B
  held in dp; for a new version's number, asked for advice, the
  recommended 45 sp, so the three big numbers share one size. Two new
  roles: display 45/52 sp SemiBold (Material's displayMedium size) for
  the Auto-scroll time (was 56/64 sp, −1 sp apart; it keeps its
  even-width digits), the keypad's typed number (was 42/48 sp, +1 sp
  apart; it keeps the monospace option) and a new version on the
  update sheet (was 40/48 sp, −1 sp apart); headline 24/32 sp SemiBold
  (headlineSmall's size) for the keypad's keys (were 23 sp) and the
  number in More options' 56 dp tile, held at 24 dp, 22 dp from three
  digits (were 24 sp and 20 sp, growing with the font size), so it
  stays inside the tile at 200 %. No big number adds letter spacing
  any more. The top bar's number drops from 31 sp to 28 sp, and from
  19 sp to 16 sp in the pill shown on scroll; its boxed styles scale
  from it as before. The pictures' branch `samples/big-numbers` is
  kept, never merged. Tests: `AppTypeTest` checks the two roles;
  `BigNumbersTest` checks the Auto-scroll time and More options'
  number at font sizes 1.0 and 2.0; `TextRolesInUseTest` checks the
  keypad's keys and typed number in the app.
- **D-84 (2026-12-15)** One book order everywhere. The keypad opened
  from the lyrics page listed Houbungla, Lachom, Ladeilhen — the
  database's alphabetical order — while the Library, Search and Saved
  each sorted their own copy into Houbungla, Ladeilhen, Lachom. The
  owner asked for the Library's order there too. The repository now
  hands the books out in that order (`domain/BookOrder.kt`), so every
  book bar and the keypad from either place agree, and the screens'
  own sorting (the Library kept a second copy of the rule) is gone.
  Test: `ReaderTopBarTest` checks the order of the books in the keypad
  opened from the lyrics page.
- **D-85 (2026-12-15)** The bar follows a swipe at once. On the
  Library, Search and Saved a sideways swipe moved the page but the
  book bar, filter bar or tabs changed only once the page had come to
  rest, which the owner saw as a delay. The pager now hands the bar the
  page it is heading for as soon as it knows it: during the drag, a
  short way past the start, or from the fling on release. A drag let
  go short of a page springs back and hands the bar back. A tap on a
  chip still slides past the pages between without picking them. The
  keypad's swipe between books already switched on release and is
  unchanged. Test: `CategoryPagerTest` checks that the next page is
  picked while the finger is still down, and that a short drag hands
  the bar back.
- **D-86 (2026-12-15)** Settings has no Preview card. The card at the
  top of Settings (a hymn line in the chosen font, size and line
  spacing, the sol-fa line, "Font · 16 sp · 1.5×") repeated the preview
  the Text & spacing sheet already has, and the owner asked for it to
  go. Settings now opens on its groups; the sheet keeps its preview.
  The card's two strings are removed. Test: `SettingsScreenTest`
  checks that the screen shows no Preview card; tests that waited for
  "PREVIEW" to know Settings was open wait for "APPEARANCE".
- **D-87 (2026-12-15)** Screens slide instead of cross-fading. Every
  move between screens used Navigation's default: a 700 ms cross-fade,
  so on Back from the lyrics page or Settings both pages showed on top
  of each other for most of a second, and the Back gesture shrank the
  page to 70 % over the one behind — the "zoom" and lag the owner saw.
  The owner asked for a left-right slide. Now opening a screen slides
  it in from the right and the one before out to the left, side by
  side, in 300 ms; Back (key, ← or gesture, which drags the same slide
  with the finger) slides the other way, from any screen, a tab to the
  Library too. A tap on a tab cross-fades in 150 ms — the owner agreed
  to keep tabs a quick fade — and one hymn to the next keeps its
  200 ms fade. A tap on Library pops back to it just as Back does, so
  the last tab tap is remembered to tell the two apart. With Remove
  animations on nothing moves; right-to-left mirrors the slides.
  Test: `NavMotionTest` checks which move each change of screen makes.
- **D-88 (2026-12-16)** A border the owner picks is one they can see,
  and the collapsed lyrics-page bar always reads on its page. Two
  custom-theme fixes failed on glass themes. (1) Hairline and Bold
  Frame kept the preset's own border colour, which on Liquid Glass is
  white on a pale blue page (1.06:1), and glass cards drew their white
  rim whatever the colour; the Customizer's Reset outline and the
  accent-swatch ring used the same white. A chosen frame, the Reset
  outline and the swatch ring now reach 3:1 (the WCAG non-text floor)
  on the page and on the card, moving the preset's border colour toward
  its ink only as far as needed, and glass draws a chosen frame (or the
  search field's focus ring) in that colour instead of the rim. Without
  a chosen weight the preset's border is unchanged. (2) The collapsed
  bar's pill took a fill matched to the page text, but a glass surface
  paints its frosted tint and ignores the fill, so on Night with Liquid
  Glass the title sat at 1.03:1. When the page flips the text against
  the theme, the pill is now a plain dark or light fill, not glass.
  Test: `CustomThemeRegressionTest` measures each chosen frame on every
  preset, card style and accent, the Reset and swatch outlines, and the
  pill title on every page as it is painted (frosted tint and sheen on
  glass).
- **D-89 (2026-12-16)** The Customizer behaves like a settings form.
  (1) Its option tiles are a radio group, so a tap only selects; a
  second tap used to clear the choice back to the preset's without
  saying so. Each card with such a choice now says "Preset default"
  while the preset's own is in use and otherwise shows a "Use preset
  default" button (48 dp tall) that clears it. (2) Back, the ← button
  or the gesture, with changes not yet applied asks "Discard theme
  changes?" first; Apply saves once and leaves, even on a double tap.
  (3) The tiles and samples below the preview are drawn in the theme
  being made, as the preview is, not in the saved one, and an
  unselected tile keeps a 3:1 outline on its card, Borderless
  included. (4) The glass blur slider shows only when the theme being
  made is glass, and starts from the preset's blur, not the saved one.
  (5) Two retired lyrics options no longer count as a change, so an
  old saved value does not keep the "MODIFIED" tag on.
  Test: `CustomThemeRegressionTest` measures the tile outline on every
  preset, card style and border weight; `UiVariantModelsTest` checks
  the retired options; `SettingsScreenTest` (device) taps a tile twice,
  clears it and checks Back asks before discarding.
- **D-90 (2026-12-16)** A chosen accent reaches every place the
  preset's accent was, and only colours change. Before, the chorus
  band and a chosen Customizer tile kept the preset's tint, the
  capsule slider blended the new accent into the preset's second hue,
  and Soft Tactile kept its indigo icons. Now a chosen accent also
  tints the chorus (its soft tint, made fainter only if body text would
  drop below 7:1 or the accent below 4.5:1, on the page and on a card),
  gives the slider a deeper or lighter shade of itself as its second
  colour, and recolours icons that were drawn in the preset's accent;
  icons drawn in ink (Neo-Brutal, Monochrome, Kindle) stay ink. An
  accent alone no longer changes the frame: Soft Tactile and Retro Y2K
  keep their clay rim and the linear-sheen themes keep their top light,
  which takes the accent's colour. Without a chosen accent nothing
  changes. The white dot on a slider's thumb turns black when white
  would read below 3:1 on the accent (light accents on dark themes,
  e.g. Linear Dark). Bento's selected tab keeps a 4.5:1 label also when
  a card style shades the accent (it already did; now it is checked).
  Test: `CustomThemeRegressionTest` checks the chorus, companion colours
  and icons on every preset, accent and card style, the frame rule, the
  slider dots and the Bento tab.
- **D-91 (2026-12-16)** The Customizer's number badge style and list
  density reach every hymn list. Before, they changed only the
  Library; Search, Saved, History and setlists kept the plain number
  and their own spacing. Now every hymn row draws its number in the
  chosen badge, and Compact or Cozy takes 4 dp from or adds 4 dp to
  each row's top and bottom padding there as in the Library (Balanced
  is unchanged everywhere). The number column is as wide as the
  widest badge in the list, so titles start in one column at any font
  size (the badge used to set its own width per row). Badge numbers
  use the text roles with tabular digits (label 14/20 sp Medium in a
  box, the list number's 16 sp Medium when text-only, D-79, D-82), and
  TalkBack reads the number, not "[07]". A Filled Pill is a full pill
  at any font size; the other badges keep their own shapes, which the
  Corner radius choice (for cards and tiles) does not change. The
  Customizer says where the choices show: "Every hymn list" under
  badge and density, and "Also the tab bar and the lyrics page bar"
  under border weight, which those use too.
  Test: `HymnBadgeTest` (labels, density steps); `HymnNumberColumnTest`
  (device) checks the title column and the spoken number for every
  badge style at double font size.
- **D-92 (2026-12-16)** The Customizer's text follows the text roles,
  and the bottom bar's tabs are full targets. In the Customizer the
  "Base:" line and descriptions use the supporting role, the blur label
  the body role and the values in the corner and border samples the
  small label role (they were Material's bodySmall/bodyMedium and a
  hand-set 12 sp Bold, D-81, D-82); the sample boxes grow with the
  text instead of a fixed 30 dp; option names and notes are no longer
  cut with "…" at large font sizes (DESIGN: no control label is cut);
  the screen title and each card's title are headings for TalkBack.
  Each tab in the bottom bar is now at least 48 dp tall (about 44 dp
  with labels and 36 dp icon-only before), and TalkBack hears its name
  once: the icon carries the name only when the bar shows icons alone.
  Tests that found a tab by its icon's description find it by its
  label.
  Test: `DockTabTargetTest` (device) checks each tab's height and
  single name; `SettingsScreenTest` checks the Customizer headings.
- **D-93 (2026-12-16)** The lyrics layouts' verse badges and split
  cards follow the page they are on. In the layouts other than the
  default (Centered, Hymnbook Page, Split Cards, Glow, Full-Bleed,
  Stage, Manuscript) the verse badge is the lyric accent's tint over
  the page (or the split card) behind it, with the accent on it while
  that reads 4.5:1, else the lyric text colour. It used the theme's
  hymn-list badge colours, which stayed the theme's on a chosen page
  tint or the Manuscript paper. The theme's badge outline shows only
  on the theme's own page. The badge's number uses the small label
  role and the badge grows with the font size from 24 dp (it was a
  fixed 24 dp box with a 12 sp number, cut at large sizes). On a page
  tint a split card is the page moved 6% toward the lyric text, so the
  card shows (it was the page's own colour). The Full-Bleed, Stage and
  Manuscript page colours are named once in `ReaderPageColors.kt`.
  Test: `ReaderLayoutColorsTest` checks the badge number on every
  preset, accent, card style, layout and page, and the split card on
  every page tint.
- **D-94 (2026-12-16)** Customizer wording, the verse gap and the
  Customizer's first frame; the docs catch up with D-88 – D-93. The
  Customizer's "MODIFIED" pill says "Custom", the word Settings shows
  for the same state. "Preview" is sentence case in `strings.xml` and
  drawn in capitals, with the word for TalkBack, like the group
  headers. Card titles are sentence case like the rest of the app
  ("Accent color", "Lyrics page layout (10 designs)", now a plural).
  The blur slider's description reuses "Backdrop blur radius" instead
  of a second copy, and its value ("16 dp") comes from `strings.xml`.
  Option names and notes stay in Kotlin for now: several name other
  companies' products, and they move to `strings.xml` once the owner
  decides on those names (PLAN.md Open Questions, with the legacy
  Dynamic colour question). Stanzas stay 1.15 × the text size apart
  (D-46); the gap follows the system font size with the text, and
  DESIGN's "0.75 em" was out of date. The Customizer counts a window
  width of 0, read before the first layout, as wide, so its tiles no
  longer start in one column and jump to two. DESIGN's contrast table
  is re-run with rows for the Customizer's choices, and CHANGELOG
  gains an Unreleased section.
  Test: `SettingsScreenTest` (device) checks the "Custom" pill; the
  contrast tests give the table, `ReaderLayoutColorsTest` now prints
  its lowest ratio.
- **D-95 (2026-12-16)** The Hymn of the Day card's text reads on
  glass, and the contrast tests measure glass as it is painted. On a
  glass theme, or with the Liquid Glass card style, the blur shows the
  theme's frosted tint and ignores the hero gradient the hero's colours
  were chosen for: Sakura Blush's white title sat at 1.05:1, and with
  the Liquid Glass card style M3 Expressive, Nothing Swiss, Bento
  Vibrant and Minimal Mono were at 1.00–1.02:1. The card stays frosted;
  each of its title, subtitle and arrow keeps the hero colour while it
  reads 4.5:1 on the frosted tint and every sheen stop, else it takes
  the theme's text colour (the arrow: the accent button). Liquid Glass
  keeps its own colours. The tab dock is measured the same way, so
  Sakura Blush's selected tab moves from `#B21757` to `#A81552`
  (4.39:1 on its frosted dock, now 4.7:1). The custom-theme review
  plan's step list is in PLAN.md (Phase 3 — Theme standard layer); the
  presets' own hero gradients that miss 4.5:1 at one end are an open
  question there.
  Test: `CustomThemeRegressionTest` checks the hero on every preset,
  accent and card style on the painted surface; `ContrastTest` checks
  the tab labels on the painted dock.
- **D-96 (2026-12-16)** Accent text on the accent's own tint falls
  back to a readable ink. Three places drew the accent on a pale wash
  of itself and missed 4.5:1 on some themes: the default lyrics
  layout's verse disc (Nothing Swiss 3.61:1 up to Retro Y2K 4.37:1,
  and 4.38:1 on the Lavender page on every theme), the Swiss Mono
  top-bar number (Nothing Swiss 3.86:1, Bento Vibrant, Nordic Zen,
  iOS Aura Pastel), and the Glass Orb play button (12 of 20 presets,
  Nothing Swiss 3.40:1 up to Liquid Glass 4.30:1 on its frosted dock).
  One helper, `accentOnOwnTint`, keeps the accent wherever it reads
  4.5:1 on the tint over everything it can sit on and otherwise uses
  the text colour of that surface (the lyric text, the dock's
  `onSurface`). The wash, size and position do not change. It is
  measured on the surface as painted: the top of the page for the open
  top bar (Spotify's lightest blue, Apple Glow's accent glow), the
  collapsed pill (glass: frosted tint, sheen and plain fill), and each
  dock style. Liquid Glass's verse disc and Swiss Mono number keep the
  accent; its Glass Orb label turns to the dock's text colour, an
  accessibility fix.
  Test: `ReaderLayoutColorsTest` checks the verse disc on every page,
  the Swiss Mono number open and collapsed on every layout and page,
  and the Glass Orb on every dock style, for every preset, accent and
  card style.
- **D-97 (2026-12-16)** The lyrics page dock's own surfaces show on
  every theme. The Neo-Brutal dock painted the card colour, which is
  see-through on glass themes and with the Liquid Glass card style, so
  its offset black shadow showed through the dock; it now paints the
  card colour made solid over the page. The side buttons (‹ n, n ›,
  −10s, +10s) are white at 85% on light docks, which on a white dock
  is 1.0:1, so the button vanished and only its text showed. On light
  docks they get a 1 dp edge in the dock's text colour at the lightest
  strength that stands 3:1 from the dock and from the button's fill,
  on every colour the dock shows (glass as painted). Dark docks keep
  their 10% white fill without an edge. Sizes and positions do not
  change.
  Test: `ReaderDockColorsTest` checks the solid Neo-Brutal fill and the
  side-button edge on every dock style, preset, accent and card style,
  and that the edge is the lightest one that reads.
- **D-98 (2026-12-16)** Glass paints a solid frosted scrim where the
  blur is off. The blur library blurs only on Android 12 and later; on
  Android 7–11 it paints a fallback colour instead, by default the
  glass tint made a little stronger: 45–66% for the four glass presets
  and the Liquid Glass card style. So glass docks, pills and cards were
  partly see-through there, whatever scrolled underneath showed
  through, and their text was not on the colour the contrast tests
  measure. Glass now gives the library a
  fallback of its frosted colour, the glass tint over the canvas: the
  colour the blur shows behind the sheen on newer phones and the one
  the contrast tests measure glass on, so glass looks and reads the
  same on every supported Android version.
  Test: `CustomThemeRegressionTest` checks that the scrim is solid and
  is the colour the contrast tests use, on every preset, accent and
  card style.
- **D-99 (2026-12-16)** Picking the theme preset already in use keeps
  its customizations. Tapping the selected preset in the theme grid
  again, or the current theme in the lyrics page's Reading sheet, went
  through the same path as switching presets and cleared every
  customization except the lyrics page's reading choices, with no way
  back. Picking the preset in use now keeps them (with dynamic colour
  on, the grid still turns it off and shows that preset); picking
  another preset is unchanged.
  Test: `PresetPickTest` checks the rule and that no saved theme counts
  as Liquid Glass; `PresetPickInstrumentedTest` (device) checks it in
  the settings store.
- **D-100 (2026-12-16)** Saved customizations survive one option value
  this version does not know. They are stored as one JSON record; a
  single value saved by a newer version (say, a new dock style, after
  restoring a backup or going back a version) failed the whole record,
  so every customization, and with the saved custom themes every
  saved theme, fell back to the defaults. The record is now read with
  unknown values (and a missing required value) coerced to that
  option's default, so only that one option resets; the others are
  kept. Nothing about how the record is written changes, so no
  migration is needed. This makes it safe to add new option values
  later.
  Test: `UiVariantModelsTest` checks an unknown value in a nullable and
  a defaulted option, a null required option, and a saved theme with
  an unknown value.
- **D-101 (2026-12-16)** The standard layer's sizes have one source.
  The sizes every theme shares (the screen title's padding, list rows,
  the floating dock, the Hymn of the Day and Continue cards, the verse
  disc) are read from `StyleMetrics` instead of literals spread over
  the screens, and the three sizes still set by hand (the Hymn of the
  Day label and title, the book tag) are text roles. Every value is the
  one Liquid Glass was drawn with, so nothing moves; the few places
  where a theme still changes a size keep their own value until the
  themes are brought onto the shared sizes. DESIGN.md gains "Standard
  layer and signature": a theme's look may change how a box is
  painted, never the box.
  Test: `StyleMetricsBaselineTest` checks every shared size and that
  the new roles give the style the hand-set sizes drew.
- **D-102 (2026-12-16)** Theme typography character in one place.
  The few type choices a theme still makes (Neo-Brutal's heavier screen,
  Hymn of the Day, Continue and panel row titles; the monospace number
  font on Linear Dark, Nothing Swiss, AMOLED Mint, Cyberpunk Synth and
  Retro Y2K, or under a monospace number badge) are read from one
  `StyleType` per theme instead of checks spread over the screens. Size
  and line height always come from the text role; a theme may only pick
  a display weight or the number font. Values are today's, so nothing
  changes; the Neo-Brutal row weight moves to the role weight when the
  themes are brought onto the shared sizes.
  Test: `StyleTypeTest` checks every preset under every Card style
  against the old per-screen rules.
- **D-103 (2026-12-16)** One shape table per theme.
  Each theme's control shapes (chips, segmented track and segment, sheet
  and round icon buttons, value pill, book tag, number button, search
  field, number pad keys, settings tiles, Customizer buttons, verse disc,
  tab dock and its selected tab, panel slices) are read from one
  `StyleShapes` table instead of a table at each screen. Shapes stay per
  theme (Swiss squares, Neo-Brutal blocks, Cyber chamfers, round ends
  elsewhere); every value is today's, so nothing changes. Each old
  table lived at its one call site, so routing the site removed it: no
  duplicate is left for a later clean-up.
  Test: `StyleShapesCharacterizationTest` checks every shape for every
  surface and dock kind against a frozen copy of the old tables.
- **D-104 (2026-12-16)** Glass and decoration colours are tokens.
  The fixed colours drawn besides the palette (glass sheet and dialog
  fills and rims, the glass card rim, the Linear sheen border, the
  collapsed title bar's line and shadow, the Liquid mesh backdrop) move
  from literals at each screen into one `DecorColors` set on the style.
  Every theme uses the standard light or dark set, so nothing changes;
  themes can now get their own set from their palette. Dynamic colour
  takes the standard set for the system's light or dark mode, as the
  literals did.
  Test: `DecorColorsTest` checks the standard sets against the old
  literals and that every preset under every Card style uses them.
- **D-105 (2026-12-16)** Glass sheets, dialogs and rims follow the palette.
  iOS Aura Pastel and Sakura Blush drew the Liquid Glass blue-white
  sheets and blue dialog rims; the Liquid Glass card style drew them
  (navy sheets and sky-blue rims on dark themes) on every theme. Now a
  glass sheet is the theme's canvas lifted halfway to white (light) or
  8% (dark), a dialog is that sheet nearly opaque, and rims are white on
  light palettes and the accent, lightened, on dark ones. Liquid Glass
  and Spatial Glass keep their colours exactly.
  Test: `PaletteDecorTest` checks Liquid and Spatial unchanged, iOS Aura
  and Sakura sheets closer to their canvas, the card style taking each
  theme's palette, and sheet and dialog text at 4.5:1 or better on
  every glass look.
- **D-106 (2026-12-16)** The Liquid Glass card style and the Glass Pill dock take the theme's colours.
  The card style tinted every theme's glass with Liquid Glass's white or
  Spatial's navy, drew a sky-blue border on dark themes, and swapped a
  plain backdrop for the blue Liquid mesh (or the Spatial aurora). Now
  glass themes keep their own glass; on other themes the tint is the
  theme's card colour at Liquid Glass's 47–80% opacity, the dark border
  is the accent, and a plain backdrop becomes a mesh of the theme's
  canvas with accent glows, each glow faded just enough that body text
  keeps 7:1 and secondary text 4.5:1 through the glass. The Glass Pill
  dock is tinted with the theme's own nav colour (glass themes keep
  theirs), and each sheen stop is faded just enough that both tab
  colours keep 4.5:1. A Customizer tile outline now also reads on a
  glass card's frosted tint.
  Test: `PaletteGlassTest` checks glass themes unchanged, the card
  style's tint and mesh from the theme, text over every part of the
  mesh, and both tab colours on the Glass Pill dock of every theme.
- **D-107 (2026-12-16)** The Linear aura and sheen follow the palette.
  The Linear aura backdrop always painted Linear Dark's near-black and
  indigo glow, so Royal Gold sat on an indigo haze, and Royal Gold's and
  Sunset Ember's cards drew Linear's indigo top-edge sheen. Now the aura
  paints the theme's canvas with a glow in its accent, and the sheen's
  top edge is the accent, faint, with sides tinted a little from the
  card toward the accent. Linear Dark keeps its colours exactly; the
  Liquid Glass card style keeps the theme's own aura.
  Test: `LinearSheenTest` checks Linear Dark unchanged, Royal Gold's and
  Sunset's sheen and Royal Gold's aura from their palettes, and body and
  secondary text at 7:1 and 4.5:1 where the aura is strongest.
- **D-108 (2026-12-16)** Themes share the Liquid Glass standard layer;
  signatures stay per theme. A theme's look may change how a box is
  painted, never the box: its size, position, inset, touch target, text
  size or line height. Decorations are drawn behind or over a box, or in
  its existing padding. Nine places broke this and now follow it: the
  editorial flat rows start their text at the panel rows' 14 dp (the
  hairline keeps its 6 dp inset); the full-width editorial dock keeps its
  background and hairline but puts its tabs where the floating dock puts
  them (30 dp sides, 65 dp tall, as decided by the owner); the Linear tab
  indicator and the Cyber underline are drawn over the chosen tab instead
  of pushing its icon 2.5 dp down or 2 dp up; the Swiss and Retro accent
  dots are drawn at the selected segment label's top end (or centred
  below it when the end padding is too narrow) and in the Hymn of the
  Day card's start padding, so the label is centred and starts where it
  does elsewhere; the editorial hero bar is drawn in the card's padding;
  Neo-Brutal's panel row title takes the row role's Normal weight (only
  the screen, Hymn of the Day and Continue titles stay heavier, and drop
  to the role's weight if the heavier one would be cut short); and the
  Hymn of the Day label reads "HYMN OF THE DAY · 7" from the string
  resources on every theme instead of "007 · DAILY HYMN" on the five
  monospace themes, which keep their monospace numbers. Numbers drawn
  as text (that label, the value pill, the keypad display, the verse
  number) use tabular figures.
  Test: `StyleTypeRulesTest` checks a theme can only choose display
  weights and the number font; `StyleMetricsBaselineTest` the flat dock's
  sizes; `PresetMetricsParityTest` (device) all 20 themes and the
  Editorial Book, Neo-Brutal and Cyber Cut card styles and the Flat Bar
  dock against Liquid Glass within 0.5 dp at font scale 1 and 2.
- **D-109 (2026-12-16)** Picking another theme preset resets the theme
  customizations, keeps the list density, and offers Undo. As decided by
  the owner, a preset's own looks (card style, border weight, corners,
  dock, number badge, accent, and the rest of the Customizer's theme
  options) give way to the new preset's, while the lyrics page's reading
  choices and the list density, a size the user chose rather than a
  look, stay. The density used to reset too. When the pick did reset
  something, the theme grid shows "Customizations reset" with Undo
  above its bottom edge, and the lyrics page's Reading sheet shows it
  under its themes; Undo puts the previous theme and its customizations
  back exactly as they were stored (in the grid, dynamic colour too, if
  the pick turned it off). Nothing to reset, or the preset already in
  use (D-99), shows no snackbar.
  Test: `PresetPickTest` checks what is kept and reset;
  `PresetPickInstrumentedTest` (device) the store's Undo;
  `SettingsScreenTest` (device) the grid's no-op re-tap, reset, kept
  density and Undo.
- **D-110 (2026-12-16)** The Customizer's preview, labels and options
  match the app. (1) The live preview's number column is as wide as the
  Library's for a book of hundreds of hymns, measured like the Library's
  (with the chosen badge), instead of a fixed 32 dp. (2) A card on its
  preset default names what the preset draws when one of its options
  matches: "Preset default · Editorial Book", "· Soft", "· Bold Frame",
  "· Flat Bar"; corners and borders no option matches show their size
  ("· 22 dp"); a number badge's default says "· Plain number", which is
  what hymn lists show without one. A look no option matches (Linear's
  sheen, the Swiss grid, Bento, Spotify rows, a theme's own accent)
  keeps the plain "Preset default". (3) The glass blur slider also shows
  when the dock is the Glass Pill, which blurs on any card style;
  otherwise it still shows only for glass cards (D-89). (4) The "Shadow
  Float" card style is "Classic Card": the app draws it without a
  shadow, so its tile no longer shows one. (5) The screenshot tour's
  example theme name is `NEO_BRUTAL`, a name the script accepts.
  Theme and option names that name other companies' products stay an
  open question for the owner (PLAN.md §10).
  Test: `PresetDefaultsTest` checks the names, sizes, blur rule and the
  renamed card style; `SettingsScreenTest` (device) the Nordic Zen card
  default and no blur slider on a flat theme.
- **D-111 (2026-12-16)** Theme thumbnails and the Customizer's card and
  dock tiles draw each theme the way the app does, only smaller: its own
  backdrop (the mesh, aurora or dots behind the screens), its card
  surface (glass sheen and rim, clay highlight and shadow, Linear's
  sheen edge, Neo-Brutal's hard shadow), its colours and its shapes
  (a chamfer stays a chamfer), with corners scaled to the miniature's
  height so a sharp theme stays sharp and a round one round. The card
  tiles used hand-picked blue and pink gradients and fixed corners
  whatever the theme; the dock tiles drew every dock in the current
  theme's colours; thumbnails drew every theme's rows with the same
  4 dp corners. The dock tile now shows the dock the app would draw
  with that choice: the flat bar with its hairline, or the floating
  dock in its material, shape and shadow, in the theme's tab colours.
  Test: `MiniPreviewTest` checks the corner scaling for every theme;
  the Theme screen and Customizer device tests still render every
  thumbnail and tile.
- **D-112 (2026-12-16)** The Customizer's Sliders tab has a **Hymn
  list** choice: **One panel** (the default, every row a slice of one
  grouped panel with hairlines between them, as before) or **Separate
  cards** (each hymn a whole card in the theme's surface, 8 dp apart,
  no hairline). It applies to every hymn list — Library, Search, Saved
  and setlists — through the two shared rows, so no screen draws its
  own. Editorial themes have no cards, so their rows stay flat and the
  choice is hidden while the draft theme is editorial. Like list
  density it is a layout the owner chose, not a theme look: picking
  another preset keeps it, Reset clears it. Saved customizations from
  before the choice read as One panel.
  Test: `UiVariantModelsTest` (default and round trip), `PresetPickTest`
  (kept across presets), `HymnListLayoutTest` (device: no gap with one
  panel, 8 dp with separate cards, flat on editorial),
  `SettingsScreenTest` (device: Apply saves the choice).
- **D-113 (2026-12-16)** The Customizer's Sliders tab has **Book bar
  design** — **Bar** (the default: every book a segment of one track,
  2 dp apart) or **Pills** (no track; each book a pill in the track's
  surface, shape and border, 8 dp apart, Neo-Brutal's hard shadow under
  each) — and **Book bar height** — **48 dp** (the default) or **40 dp**.
  They apply to the book bar only (the Library's tabs, Go to hymn
  number, Search and Saved's book filter): the other large choice
  tracks (Reader and Settings sheets, the Customizer's own tabs) stay
  48 dp bars. 40 dp is below the 48 dp recommended touch size
  (DESIGN.md principle 3, D-72/D-73); it is the owner's explicit
  choice, never a default, and the segments still grow with the
  phone's font size. Like list density, both survive picking another
  preset and Reset clears them.
  Test: `UiVariantModelsTest` (defaults, round trip), `PresetPickTest`
  (kept across presets), `BookBarOptionsTest` (device: 48 dp and 2 dp
  by default; 40 dp and 8 dp in every style with Pills and 40 dp;
  other large tracks stay 48 dp bars), `SettingsScreenTest` (device:
  Apply saves both); `BookBarTest` still checks the default 48 dp on
  every screen.
- **D-114 (2026-12-16)** Settings › Reading › **App text size**, just
  after Text & spacing: **90 % · 100 % (default) · 115 % · 130 %**. It
  multiplies the phone's own font size for every label, title, button
  and list in the app: the app draws as if the phone's font size were
  that much larger, along the same curve Android 14 uses for a large
  font size (small text grows by the full step, big text less). The
  density is provided at 100 % too, so changing the size keeps every
  screen, open sheet and scroll position. The lyrics keep the size chosen in Text &
  spacing: the lyric lines, the stanza gap, the header's title and
  number that follow the lyric size, the reduced-motion scroll step
  and the Text & spacing preview divide the factor back out; their line
  heights are set in em (a multiple of the lyric size), because Compose
  sets an sp line height in proportion to the font size it was written
  for whenever the scale is non-linear, which would open the lyric
  lines up at 130 % (caught on API 24: 24 → 27 dp). Dialogs,
  sheets, menus and tooltips are windows of their own that start from
  the phone's density, so each applies the factor again inside it
  (applying it twice never scales twice). Reset to default clears it
  to 100 %; a stored value that is not a step reads as 100 %. Layout
  safety at 130 % rests on the existing 200 % font-scale rules: every
  size that must hold (the bottom bar labels, big numbers, capped chip
  labels) is capped by the combined scale. The lyrics page's verse,
  Add to setlist and More sheets scroll when large text makes them
  taller than the screen (caught by the tour at a 200 % phone font
  size × 130 %: the verse sheet's actions fell off the screen and it
  kept recomposing).
  Test: `AppTextScaleSettingTest` (unit: steps, default, only a step
  read back), `AppTextScaleTest` (device: at 130 % text is as tall as
  on a phone with a 1.3× font size, also in a dialog and never twice;
  lyrics unchanged), `SettingsScreenTest` (device: the row after Text &
  spacing, and its sheet staying open while it saves 130 %),
  `ReaderSheetsLargeTextTest` (device: at twice the text size the
  verse sheet's and More sheet's Copy can be scrolled to and used).
- **D-115 (2026-12-16)** Navigation buttons stay readable on Android
  7.x (production audit). Android 7.0–7.1 (API 24–25) can only draw
  white navigation buttons; the app's light styles passed a transparent
  scrim for that case, so the 3-button bar was white on a light page.
  Over a light style the bar now keeps AndroidX's default dark scrim
  (`#801B1B1B`) on API 24–25; Android 8 and later still get a clear bar
  with dark buttons, and dark styles are unchanged. The launch theme
  follows: before API 27 (where a theme cannot ask for dark navigation
  buttons) its navigation bar is black, and `values-v27` puts it on the
  sky with dark buttons as before (D-66's splash, otherwise unchanged).
  Test: `SystemBarsTest` (device, runs on API 24 and 36: the scrim, or
  dark buttons, over a light style), `LaunchThemeBarsTest` (unit).
- **D-116 (2026-12-16)** Predictive back on Android 13–15 as well
  (production audit): the manifest sets
  `android:enableOnBackInvokedCallback="true"`. Android 16 already does
  this for an app targeting it, which is where the NavHost's predictive
  transitions ran until now: the Back gesture drags the lyrics page,
  Theme or Customize back with the finger, and Back from the Library
  previews the home screen. Back handlers that must catch Back first
  (unapplied Customizer changes, an open setlist in Saved) keep working
  through the same dispatcher.
  Test: `PredictiveBackManifestTest` (unit: the manifest opts in).
- **D-117 (2026-12-16)** The Go to hymn number keypad's digits grow
  with the font size only until their letters are **28 dp** tall
  (`KeypadDigitMaxSize`), their line height kept in proportion, so a
  digit always fits its 48 / 54 dp key (production audit: at a 200 %
  phone font size the tour showed every digit cut off at the bottom of
  its key). The keys keep their height, so the sheet does not grow.
  Like the bottom bar labels, the cap is on the drawn size, so App text
  size cannot push past it either. TalkBack: the faded 0 shown before
  the first digit is no longer read (the hint below is), and holding ⌫
  is announced as "Clear number".
  Test: `KeypadLargeTextTest` (device: at 200 % × 130 % no digit
  overflows its key).
- **D-118 (2026-12-17)** `test-release-build.yml` is removed. It was
  already disabled in the repository settings and, since the
  per-variant pack (D-27), could no longer build the full-corpus APK it
  was made for; yet it still read the release keystore secrets through
  tag-pinned actions with the default token scope, so re-enabling it
  would have handed the release key to whatever those tags point at.
  The release key is now read only by `release.yml`; test APKs keep
  their separate key (`test-apk.yml`). Production audit F3.
- **D-119 (2026-12-17)** CI runs once per pushed commit, and a hung
  instrumented run is stopped and repeated once. `ci.yml` runs on
  `push` to main and on `pull_request` only: a work branch is checked
  by its pull request (before, each push to an open PR ran the build
  and both emulators twice, and a flaky download in either copy turned
  the PR red). In the `ui-tests` jobs, `tool/connected_tests.sh` gives
  the Gradle run 20 minutes (about three times a normal run); when it
  runs out, the run is stopped, the last test the emulator log says
  started is named in a warning (or that none had started), the
  emulator's processes and last log lines go to the job log, and the
  run is repeated once on a freshly booted emulator (on the same one
  the repeat hung at the same point, before the first test). A second
  hang is red and says where again.
  A failing test is still never repeated, and a run lost to an
  emulator crash keeps its one repeat. The job's own limit rises from
  30 to 60 minutes so two limited runs and a reboot fit. The rules are
  proven in the build job without an emulator by
  `tool/test_connected_tests.py` (fake Gradle and adb). Production
  audit F2 and the hung-run owner question.
- **D-120 (2026-12-17)** App text size stops at twice the standard
  size. On top of the phone's own font size it is lowered so the two
  together stay within 200 % (Android's largest font size; above it
  Compose grows text in a straight line, so at 200 % × 130 % a 32 sp
  heading drew about 83 dp tall). It never goes below 100 %, so a phone
  already at 200 % or more keeps its own size, and 90 % always applies.
  The cap lives in the one place the size is applied
  (`ProvideAppTextScale`); the lyrics are unaffected. The Settings
  caption says so. Tests: `AppTextScaleCapTest` (JVM), and
  `AppTextScaleTest` (device: at 180 % and 200 % the app's text at
  130 % is as tall as the phone's 200 %). Production audit owner
  question.
- **D-121 (2026-12-17)** The launch screen follows the phone's dark mode.
  On a phone in dark mode (`values-night`, `values-night-v31`,
  `drawable-night/splash.xml`) it is night blue `#14172A`, from the
  logo's own navy, with light bar icons; MainActivity starts with light
  bar icons to match until the first screen picks the style's own.
  The logo is unchanged: its navy note would vanish on a dark ground,
  so it sits on its own light sky as a round disc (Android 12+ draws it
  from `windowSplashScreenIconBackgroundColor`, older phones from the
  layer list), like the round launcher icon. Android picks the launch
  theme before the app runs, so it can follow only the phone's mode,
  not the chosen style (which decides the app's light or dark, D-58):
  on a dark phone with a light style the dark launch gives way to the
  light app, one change of brightness where a dark style used to get
  two. Test: `LaunchThemeBarsTest` (night bars, splash background and
  icon disc, night splash layers, the bar-icon rule). Production audit
  X1.
- **D-122 (2026-12-17)** Legacy Dynamic colour stays, and a wallpaper
  palette of the other mode than the style brings its own backdrop and
  glass. Settings saved while "Dynamic" was in the theme picker lay the
  wallpaper's light or dark colours over the chosen style; a dark
  palette on Liquid Glass kept its light mesh and white glass, so light
  text sat on a light ground (and a light palette on a dark style the
  reverse). Now, when the palette's mode differs from the style's, the
  Liquid mesh is drawn in the palette's colours with its glows faded
  until glass text reads, the Linear aura draws on the palette's
  canvas, and a backdrop painted in the style's fixed colours gives way
  to the palette's plain canvas; glass sheets, dialogs and rims come
  from the palette (as in D-105) and glass is tinted with the card
  colour. A palette of the style's own mode keeps the style's backdrop
  as before. The style's chorus band, badges, pills and hero keep their
  own colours, each with its own text colour. Test:
  `LegacyDynamicTest` (every preset in a palette of each mode: text at
  7:1 on canvas, mesh and glass; own-mode palettes unchanged).
  Production audit T1 and the PLAN owner question.
- **D-123 (2026-12-17)** From Android 13 the launch screen follows the
  chosen style. D-121 could follow only the phone's dark mode, so a
  dark phone with a light style (the default) opened dark and turned
  light. Android 13 lets an app ask for its next launch screen
  (`setSplashScreenTheme`, kept by Android): whenever the style's light
  or dark is known, the app asks for `Theme.KukiLabu.SplashDay` or
  `SplashNight` (the same items as the values-v31 and
  values-night-v31 launch themes), and keeps the same answer in a
  small preferences file (`launch_look`), read at start so the window
  behind the splash and the bar icons match it from the first frame.
  Legacy Dynamic colour follows the phone, so it asks for the phone's
  own again. Neither the answer nor Android's copy is backed up, so
  they cannot part on a new phone. A change shows from the next start;
  before Android 13 nothing changes. Tests: `LaunchThemeBarsTest`
  (the two styles match the launch themes; which look shows and which
  is asked for), `LaunchLookTest` (device, API 33+: dark style, light
  style, Dynamic). Owner request after D-121.
- **D-124 (2026-12-17)** The app icon moves to deep indigo. The light
  sky of D-66 blended into light wallpapers, so the icon hardly stood
  out on most home screens. Of five mockups (the sky, indigo, night
  blue, blue to violet, a deeper sky) the owner chose indigo
  (`#2B3A9E` → `#2A1F7A` → `#3B1660`); the book is unchanged and the
  note turns white (`#FFFFFF` → `#DCE4FF`) with a darker shadow. Every
  size is regenerated from `docs/brand/kuki-labu-logo.svg` (adaptive
  foreground, square and round fallbacks, the 512 px PNG); the
  monochrome themed icon is unchanged. A white note would vanish on the
  light launch screen, so both launch screens put the logo on an
  indigo disc (`launch_icon_disc`, `#2A2A8A`): Android 12+ through
  `windowSplashScreenIconBackgroundColor`, older phones in
  `splash.xml`; the pale sky and the night blue stay behind it, so the
  bar icons do not change. Test: `LaunchThemeBarsTest` (the disc on
  every launch screen; white on the disc at 4.5:1, the disc on the
  sky at 3:1). Owner choice after the design review.
- **D-125 (2026-12-17)** The default icon pack moves to Material
  Symbols Rounded (weight 400, grade 0, optical size 24). Music Studio
  mixed the older Material Icons Rounded set, whose strokes and corners
  differ from icon to icon. Symbols are drawn as vectors in
  `Symbols.kt` from Google's 24 px SVGs (`tool/material_symbols.py`
  downloads them; the font's 960-unit grid sits above the baseline, so
  each icon moves down by 960), not as an icon font: no font file, no
  text shaping, and only the icons the app uses. Outlined by default;
  the filled twin shows a state that is on — the selected bottom tab
  (`AppIconSet` gains a selected icon per tab, which other packs leave
  equal to the plain one), the saved heart and the play controls.
  Library becomes an open book (`menu_book`), since the app is a hymn
  book, not a music player. Directional icons keep mirroring in
  right-to-left layouts. The other five packs are their own looks and
  keep their families. Material Symbols is Apache 2.0, listed under
  Licences. The app's own controls follow in the next change. Test:
  `SymbolsTest` (every icon 24 dp on the 960 grid and inside its box;
  only directional icons mirror; Music Studio is all Symbols with the
  filled tabs; the other packs unchanged). Owner choice after the design
  review.
- **D-126 (2026-12-17)** The app's own controls draw Material Symbols
  too, in every icon pack: close, back, the play and pause
  buttons, the sheets, the setlist editor, the update sheet and the
  Settings rows used Material Icons (Rounded, Filled and Outlined
  mixed). They follow D-125: outlined, with play and pause filled. Four
  icons change meaning to say what the row does: Chords & key becomes
  a piano (it was the music library icon, now the open book of the
  Library tab), App text size takes `format_size` (it had the text
  field icon), Text & spacing takes `format_line_spacing` (it had the
  text size icon) and Check for updates takes `system_update` (other
  Refresh buttons keep refresh). The About badge keeps its music
  library icon, filled. Test: `SymbolsTest` (no source file but
  `AppIcons.kt` imports Material Icons). Owner choice after the design
  review.
- **D-127 (2026-12-17)** The lyrics page dock goes icons only. Its
  pill (▶ Auto, ❚❚ 1:38 left, ▶ Resume), the ‹ n / n › number buttons,
  the −10s / faster labels and the caption above it ("Auto-scroll ·
  total 2:30", "Paused · 1:38 left") made the dock read like a form,
  and the caption took a line of lyrics. Now: idle ♥ · ⏮ · ▶ · ⏭ · ⛶,
  running − · ⏮ · ❚❚ · ⏭ · +, paused ♥ · ⏮ · ▶ · ⏭ · ■ (the paused ♥
  stays; ■ takes ⛶'s place, where × used to take ♥'s). ▶ is a 56 dp
  circle in every Play Button style (Squircle Studio a squircle); the
  side buttons are 48 dp, ⏮ ⏭ − + on the soft disc with the edge of
  D-53. ⏮ / ⏭ stay while a run goes: they open the neighbour and its
  run starts after the start countdown, through the hand-off setlist
  auto-advance already uses. TalkBack keeps the words the labels gave:
  "Previous hymn, 1", "10 seconds faster", and ❚❚'s state "1:38 left"
  or "Starting in 3". What still needs showing goes in a chip just
  above the dock that takes no room: the countdown number, and for
  1.5 s after − or + the new total with a timer icon (another tap
  keeps it up); it is a polite live region. Tests: `ReaderDockTest`
  (the three docks, the total coming and going, Stop; ⏭ during a run
  carries it to the next hymn after its countdown). Owner choice after
  the design review.
- **D-128 (2026-12-17)** The lyric card's colours become cards to
  swipe. The row of eight 44 dp circles showed a colour as a dot, not
  as the card it makes, and scrolled sideways under a preview that
  showed only the chosen one. Now the preview is a pager of the eight
  cards, each the shared image itself, the neighbours peeking in at
  92 % and 60 % opacity; the page a swipe settles on is the colour, so
  there is no separate pick. Each page is as large as fits 298 dp tall
  with 40 dp beside it, so a 9:16 card shows more of its neighbours
  than a square one. Only the cards on screen (the chosen one and its
  two neighbours) are drawn. A dot per colour, in its own gradient,
  shows the place and jumps on a tap; the dots are radio buttons named
  by colour, 48 dp tall, and only the chosen card is described to
  TalkBack. Section and size apply to every card; the sheet still
  opens on the last shared colour and size, and Share image is the only
  way to share. Test: `LyricCardSheetTest` (a dot picks the colour, a
  swipe picks the next one and Share hands it back, the dots are 48 dp
  and the last shared colour is selected). Owner choice after the
  design review.
- **D-129 (2026-12-17)** Reset to default takes the other rows' size.
  D-56 let the row hug its one line (a 36 dp tile, 8 dp above and
  below, about 52 dp), which next to the 62 dp rows above it read as
  a smaller, lesser control. It now has their minimum height (62 dp),
  padding, 40 dp tile with a 22 dp icon and the row title style; it
  stays red, alone on its card at the very bottom, without a chevron,
  and still confirms in a dialog. The rest of D-56 stands. Test:
  `SettingsScreenTest` (the row has no caption and is as tall as the
  About row, at least 62 dp). Owner choice after the design review.
- **D-130 (2026-12-17)** The lyric card's section chips show numbers.
  Every chip said "Verse N", so a hymn of four verses and a chorus ran
  past the sheet's edge and the later parts were only found by
  dragging. Now only the chosen chip carries the word: Verse 1 · Chorus
  · 2 · 3 · 4, then 1 · Chorus · Verse 2 · 3 · 4 once verse 2 is
  chosen; the chorus keeps its name. Number chips are at least 48 dp
  wide and tall, and each chip's content description is its whole label,
  so TalkBack still says "Verse 2". When the parts still do not fit
  (many verses, large text), the row scrolls itself, not the sheet, so
  the chosen chip stands clear of the edge, and the edge it can scroll
  on fades over 24 dp. Tests: `LyricCardSheetTest` (numbers until
  chosen, the chorus's name, 48 dp chips, the last of ten parts opening
  in view). Owner choice after the design review.
- **D-131 (2026-12-17)** About says where the hymn texts come from.
  Credits listed each book with a rights label, but not where its texts
  came from or how they became digital. A note now opens Credits:
  "These hymns were digitised from KBC's printed church hymnbooks: each
  page was scanned, read with OCR (optical character recognition) and
  checked by hand against the printed copy. If you spot a mistake,
  please let us know." Each book's edition note, shown when its row
  opens, now reads "From the KBC printed church hymnbook" in place of
  "Printed edition not yet recorded…"; the songs keep their own source
  notes, and rights status is unchanged (all three books stay
  unsettled and out of release builds). Edition years can be added to
  the same field when known. Test: `SettingsScreenTest` (About shows
  the note). Owner's wording after the design review.
- **D-132 (2026-12-17)** The five other icon packs draw Material
  Symbols too. Library Classic, Reading Room, Scholar, Collector,
  Sanctuary and Vinyl mixed Material Icons (Filled, Outlined, Rounded)
  with the Symbols controls, so one screen showed two drawing styles.
  Now every pack draws Symbols Rounded 400, outlined with a filled twin
  when selected, and differs only in its tab icons and favourite mark
  (Library Classic: open book and gear; Reading Room: reading book and
  sliders; Scholar: book and compass; Collector: star and dashboard;
  Sanctuary: church and caring hands; Vinyl: disc and artist palette).
  The forty-three new icons come from `tool/material_symbols.py` like
  the rest, and `material-icons-extended` leaves the build. This
  replaces the part of D-125 that let the other packs keep their own
  families and the `AppIcons.kt` exception of D-126. Test:
  `SymbolsTest` (every pack's icons are Symbols with filled twins,
  tabs differ per pack, and no source imports Material Icons). Owner
  choice after the design review.
- **D-133 (2026-12-17)** The lyrics dock's side buttons get their own
  style, and Stop follows the play button. Customize › Lyrics gains
  Next / Previous: Soft Disc (the white disc as before, the default),
  Ghost (no disc, a 28 dp icon), Accent Ring (a 1.75 dp ring and icon
  in the accent where it stands 3:1 from every colour the dock shows,
  else in the dock's text colour) and Tonal Squircle (a 14 dp-corner
  square in the accent's 14 % tint, the accent on it where it reads
  4.5:1, else the text colour). The style covers ⏮ / ⏭ and − / +
  while a run goes; each stays a 48 dp target and dims to 40 % when it
  can't act. The Auto-scroll play button card becomes Play / Pause /
  Stop: ■ was a plain icon beside a styled ▶, so it now draws as the
  play button's 48 dp twin. Play and Pause stay one button. Tests:
  `ReaderDockColorsTest` (every side icon reads 3:1 in every theme,
  dock and style; Soft Disc is unchanged; a pale accent's ring falls
  back), `UiVariantModelsTest` (old saves read Soft Disc; a theme
  choice) and `ReaderDockTest` (all sixteen pairings keep their sizes,
  the dimmed ⏮ and the taps). Owner choice after the design review.
- **D-134 (2026-12-17)** The four lyrics dock styles are polished.
  Floating Glass gets a soft shadow drawn only outside the bar (so the
  colours that show through the glass, which the play button and side
  buttons are measured on, do not change) and a 1 dp light along its
  top; Clay keeps its own shadows instead. Split 3-Pod's pods are one
  height, 64 dp: the side pods were 48 dp circles beside a 64 dp pill,
  and the progress line moves into the pill's foot instead of a row
  below. On a screen too narrow for that (320 dp, Android's narrowest
  phone width) all three shrink together, to no less than 52 dp, so
  the pill still holds ⏮ ▶ ⏭ at full size; before, ⏭ was squeezed to
  36 dp there. Neo-Brutal's hard shadow goes from 3.5 to 4 dp and its
  progress becomes a 5 dp bar along the top edge, over the frame.
  Frameless drops its rule: the lyrics already fade out above the
  dock, so the line only boxed in a style meant to have none. The
  Customize previews follow. Test: `ReaderDockTest` (every dock style
  keeps ▶ at 56 dp and the other buttons at 48 dp; Split 3-Pod's three
  pods are one height, 64 dp, or 58 dp on a 320 dp screen;
  `SplitPodSizeTest`). Owner choice after the design review.
- **D-135 (2026-12-17)** Readers keep their own chords on the phone,
  step 1 of the chords plan (the owner's mockup: players add their
  own; the book is never changed). user.db goes to version 4 with
  `user_chords`, one row per entry (book + number) holding a ChordPro
  document: `{key: …}`, then `{start_of_verse: n}` … `{end_of_verse}`
  for each verse and `{start_of_chorus}` … `{end_of_chorus}`, a line
  per lyric line with its chords in brackets and unchorded lines as
  the plain words. One text is both what is stored and what a .cho
  share will hold, so there is no second format to keep in step.
  `domain/ChordSheet` writes it and reads it back only when its verses
  and chorus strip to exactly the hymn's lines (another hymn's chords
  or changed words read as none, as D-64 does for the book's chords);
  short directives (`sov`, `eoc`), Windows line ends, a title and
  comments are accepted, and a key of the wrong shape is dropped. The
  key a new sheet starts in comes from the sol-fa line ("Doh is B♭.
  sₗ" → B♭); 511 of 711 sol-fa lines name one. Migration 3→4 only
  adds the table. Tests: `ChordSheetTest`, `UserDbMigrationTest`
  (3→4 keeps favourites and setlists, adds an empty table). The
  reader, the editor and sharing follow in their own changes.
- **D-136 (2026-12-17)** The lyrics page shows the reader's own
  chords, step 2 of the chords plan. Where a hymn has a `user_chords`
  sheet that fits its words and holds at least one chord, it takes the
  place of the book's chords (none yet) and the Show chords row names
  its key; a sheet that no longer fits is ignored, never drawn over
  the wrong words. A line gets a chord row only when it has a chord:
  D-64 gave every line of a chorded stanza an empty row, which a
  half-finished sheet (verse 1 only) would turn into gaps down the
  page; the mockup keeps unchorded lines at their normal spacing. The
  editor's palette is worked out here too: `domain/ChordPalette` gives
  a key's seven chords spelt as the key spells them (B♭: Bb Cm Dm Eb F
  Gm Adim; a minor key i ii° III iv v VI VII), the endings 7, m7,
  maj7, sus4 and add9, and a bass note (C/E); a double sharp a rare
  key would need falls back to the plain note. Tests:
  `ChordPaletteTest` (twenty keys, every offered chord one the reader
  can show), `ReaderChordsTest` (an unchorded line is plain text and
  shorter; a saved sheet shows on the lyrics page and the chord is not
  spoken).
- **D-137 (2026-12-17)** Readers write chords in a chord editor, step
  3 of the chords plan, after the owner's mockup. Aa gets Add chords
  (Edit chords when the hymn has some); it opens a full-screen page of
  the verses and chorus where each word is a button and its chord sits
  above it. A tap opens a palette sheet for that word: the key's seven
  chords (`ChordPalette`), endings and a bass note for the chord the
  word has, the last four chords used and Remove; the Key chip changes
  the key the palette offers and the sheet records. A chord belongs to
  a word: it goes at the word's first letter and replaces any chord
  inside the word (an imported mid-word chord included), which keeps
  the editor to one tap per chord; the reader still shows chords
  anywhere in a line. Each change is saved at once (a sheet with no
  chord left is deleted), so there is no unsaved state and Back never
  asks; closing turns Show chords on, since the reader just wrote
  them. A chord tap closes the palette (the common case is one chord
  per word); an ending applies to the word's chord. Tests:
  `ChordSheetTest` (words own the chords inside them; one chord per
  word, the chorus too), `ChordEditorTest` (a word takes Eb in B♭,
  then Eb7, then loses it; each change is handed back; Done closes).
- **D-138 (2026-12-17)** Chords travel as a .cho file, step 4 of the
  chords plan. The ⋮ sheet gets Share chords (.cho) whenever the hymn
  shows chords (the reader's own, else the book's) and Import chords
  (.cho) always. Sharing writes `ChordSheet`'s ChordPro text, with the
  key and a `{title: 2. …}` line, to one cache file named by number and
  title (only that file is kept) and hands it to the share sheet
  through the app's FileProvider. Importing opens the system picker for
  any file, because chord sheets arrive as .cho, .txt or untyped; it
  reads at most 64 KB as UTF-8 (a byte-order mark dropped) and keeps
  the chords only when `ChordSheet.read` lines them up with this
  hymn's verses and chorus; otherwise it says they don't fit, and an
  unreadable file says so. An import replaces the reader's own chords,
  turns Show chords on and offers Undo, which puts the old sheet back
  (or removes the new one). Tests: `ChordSheetTest` (a shared file is
  named by number and title), `ChordFilesTest` (a picked file reads
  back without its byte-order mark, a file over the limit or missing
  gives nothing; ⋮ offers Share chords only when there are chords, and
  Import chords always).
- **D-139 (2026-12-17)** A backup file, the data half: favourites,
  history, setlists, the reader's own chords and settings go out as one
  JSON text and come back on any phone, without an account or the
  network. The file says `app: "kuki-labu"` and `format: 1` (neither has
  a default, so other JSON — a shared setlist — is never taken for a
  backup); a later format is refused rather than half-read, and unknown
  fields are ignored so format 1 can grow. Reading is bounded (8 M
  characters, 20 000 rows, 64 KB per chord sheet, setlist names and
  lengths as for a shared setlist) and drops unusable rows. A restore
  never removes or overwrites what the reader made on this phone:
  favourites and history it lacks are added, a setlist with the same
  name and hymns in the same order is not added twice, a chord sheet
  replaces the phone's only when it is newer, and per-hymn auto-scroll
  times, saved themes (by name) and recent searches are merged with
  the phone's kept first. The looks and reading settings hold one value
  each, so they follow the backup (one it does not hold goes back to its
  default, as Reset to default would) — but a backup without settings
  leaves them alone. Import state is never backed up, so a restore
  cannot make the app skip or repeat a hymn-pack import. Settings go
  back by type, a value of the wrong type is skipped, and every value
  is still clamped where it is read. Tests: `BackupTest` (a backup
  reads back as written; other JSON, a newer format and a huge file are
  refused; unusable rows dropped; settings keep their types; a setlist
  is not added twice; a newer chord sheet wins; per-hymn times, saved
  themes and recent searches keep the phone's), and
  `UserBackupInstrumentedTest` (a backup restores on another phone and
  twice adds nothing; a backup without settings leaves the phone's
  alone and the phone's own times stay).
- **D-140 (2026-12-17)** Settings › Backup saves and restores the
  backup file (D-139), the settings half. The group sits between
  Reading and App with two rows, Save a backup and Restore a backup.
  Saving opens the phone's own Save dialog with a dated name
  ("Kuki-Labu backup YYYY-MM-DD.json"), so the reader picks the folder,
  Drive or a USB stick and the app needs no storage permission.
  Restoring opens the phone's file picker for any file (backups sent
  by chat often lose their type), reads at most the backup size limit,
  and only then asks: a dialog says what the file holds and that
  nothing is removed — and, when the file holds settings, that the
  looks and reading settings become the backup's. Restore says in a
  snackbar what was added, or that the phone already had everything;
  there is no Undo, because a restore only adds. A file that is not a
  backup, from a newer app, too large or unreadable changes nothing
  and says which. Tests: `BackupTest` (a file's counts),
  `BackupFilesTest` (a file written over reads back; one past the limit
  is given up on, a missing one is unreadable; the offered name carries
  the date) and `SettingsScreenTest` (the Backup rows sit
  between Reading and App).
- **D-141 (2026-12-17)** Drive sync: the reader's favourites, setlists,
  own chords and per-hymn auto-scroll times follow them to another phone
  through their own Google Drive — no server of ours, no Firebase. This
  supersedes the v2.0 "Supabase or Firebase" row of docs/PLAN.md §6.1: a
  backend would hold readers' data and need securing; the reader's own
  Drive holds it instead. One file, `kuki-labu-sync.json`, lives in the
  Drive app folder (`appDataFolder`), hidden from the reader's Drive and
  readable by this app only, under the `drive.appdata` scope — Google's
  non-sensitive scope for an app's own data, so no Google verification
  and no access to any other file. Signing in is opt-in (Settings ›
  Account); without it the app works as before, and the backup file
  (D-139, D-140) stays for phones without Google Play services and
  readers without Google. Sign-in is Google Play services'
  AuthorizationClient alone — one account picker and consent, the name,
  email and picture read from Drive's `about` call — not Credential
  Manager: with no server there is no ID token to check, and a second
  step could settle on another account. The app keeps no client secret
  and no token; Play services holds the grant. Drive is reached through
  its REST API with the app's own HTTP code, not Google's Drive library.
  This is the one network use besides update-check, and the only one in
  the background: it runs only while signed in, and only against the
  Drive app folder. Not synced: history (privacy, and a write for every
  hymn opened) and the looks and reading settings (a phone and a tablet
  want different ones). Delete cloud backup writes a wiped file, signs
  out and revokes the grant, so the reader's other phones stop instead
  of writing their data back. Signing in with another account than the
  last one asks whether to merge this phone's data into it or replace
  it with that account's. The libraries sign-in and background sync
  need get their own entries when they land.
- **D-142 (2026-12-17)** The sync file and its merge (`domain/SyncFile`,
  `domain/SyncMerge`; D-141), pure Kotlin. The file says
  `app: "kuki-labu-sync"` and `format: 1` (no defaults, so a backup file
  or a shared setlist is never taken for it); a later format is neither
  read nor overwritten, and reading is bounded like a backup file. Rows
  the file cannot carry are dropped — and the phone's own rows go
  through the same cleaning, so such a row is neither sent nor ever
  removed from the phone; a setlist without a name still syncs, since
  dropping it would remove it everywhere. A setlist carries an ID every
  phone shares. Each sync is a three-way merge of the phone, the Drive
  file and the base — the copy this phone and Drive last agreed on —
  instead of keeping deleted rows as markers: a removal on one phone is
  a removal on all, and a phone away for any length of time cannot
  bring removed rows back. A change only one side made wins; an edit
  outlives a removal on the other side; when both edited the same thing
  the later change wins, a setlist's name and hymns being separate
  changes, with hymns either side added kept and hymns either side
  removed gone. No Drive file means nothing was removed. A first sync
  (no base) removes nothing: both sides add up, a setlist with the same
  name and hymns as one on Drive becomes that one, and where they
  disagree a chord sheet goes by its edit time, a setlist's hymns add
  up and Drive's name or auto-scroll time stays. The phone's own
  changes are stamped `max(now, latest stamp in the base + 1)`, so a
  fast clock cannot outvote later changes and a slow one still beats
  what its phone had seen; setlists keep no edit time, so their changes
  are stamped when a sync finds them, while chord sheets keep their own.
  The merge returns only what changes on the phone, and the data layer
  writes only that. Tests: `SyncFileTest` (the file reads back as
  written, a wiped one too; other JSON, a newer format and a huge file
  are refused; cleaning drops unusable rows, keeps a nameless setlist
  and orders every list) and `SyncMergeTest` (a first sync adds up; a
  removal on one phone is a removal on all; a missing Drive file
  removes nothing; an edit outlives a removal; the later change wins; a
  phone's change comes after what it had seen; a setlist's name and
  hymns merge apart and hymns added on two phones both stay; the same
  setlist on a first sync is one; rows the file cannot carry stay on
  the phone; the phone's rows as the base take Drive's copy; a second
  sync right after changes nothing).
- **D-143 (2026-12-17)** Setlists carry a shared ID, and the phone's
  rows go in and out of a sync (D-141, D-142). user.db 5 adds
  `setlists.syncId`, unique: a new setlist gets a random UUID, and
  migration 4 → 5 gives each existing one 16 random bytes in hex, so a
  setlist is the same one on every phone while each phone keeps its own
  row ID. `data/SyncRows` reads favourites, setlists (hymns in order)
  and chords from the user database and per-hymn auto-scroll times from
  the settings, as the sync file holds them, and writes a merge's
  changes back — only those, a setlist found by its shared ID and its
  hymns rewritten in order — in one user-db transaction and one
  settings edit. Each first checks its rows are still what the sync
  read: when the reader changed something meanwhile, nothing more is
  written and the sync starts again from a fresh read. Per-hymn times
  from another phone go in as the oldest, so this phone's own count as
  the most recent. A backup restore, a shared-setlist import and
  folding collections into setlists make new setlists, with new shared
  IDs. Tests: `UserDbMigrationTest` (4 → 5 keeps every row; each
  setlist gets its own ID), `SyncRowsInstrumentedTest` (the rows read
  as the file holds them; a merge's changes are written, a setlist
  found by its shared ID; nothing is written when the reader changed
  something meanwhile), `SyncFileTest` (per-hymn times as the file's
  rows) and `SyncMergeTest` (a sync's times keep their place, new ones
  go in first).
- **D-144 (2026-12-17)** Drive sync talks to Drive's REST API
  directly, with no Google Drive library (D-141).
  `data/sync/DriveAppFolder` uses `HttpURLConnection` and the existing
  kotlinx.serialization, like the update check: the five calls sync
  needs — list the sync files in the app folder (`spaces=appDataFolder`,
  oldest first, so a second file made by two phones at once is found),
  read one, create one (one multipart upload with `appDataFolder` as
  parent), overwrite one and delete one — plus `about.get` for the
  account's name, email and `permissionId`, which the `drive.appdata`
  scope allows, so sign-in needs no profile scope. The Drive Java
  client would add megabytes and its own HTTP stack for these. PATCH,
  which `HttpURLConnection` cannot send, goes as POST with Google's
  `X-HTTP-Method-Override: PATCH`. The access token is asked for on
  every call and never stored here. A read stops past the backup file
  size limit (TooLarge) instead of loading whatever Drive returns.
  Refusals become typed failures the sync can act on: 401 or a token
  without the Drive scope (`insufficientPermissions`) → sign in again;
  `storageQuotaExceeded` → Drive full; 429 and the rate-limit reasons →
  back off; 404 → gone (deleting a file already gone succeeds); any
  other → failed with Drive's code and reason. The listing passes on
  the server's `Date`, so the sync can correct a phone clock that is
  wrong. AGENTS.md's network rule now names this client next to the
  update check. Tests: `DriveAppFolderTest` against a local HTTP server
  (each call's method, path, query, token and body; the multipart
  upload; the PATCH override; the size limit; the failure mapping).
- **D-145 (2026-12-17)** Sign-in for Drive sync uses Google Play
  services' `AuthorizationClient` (`play-services-auth` 22.0.0, the
  one new dependency; min SDK 24, like the app) and nothing else: no
  Credential Manager, no ID token, no web OAuth client, no client
  secret — Google recognises the app by package and signing-key SHA-1,
  so the owner registers one Android client per signing key (release
  and Test APK). One request asks for `drive.appdata` with
  `Prompt.SELECT_ACCOUNT`, so the reader always picks the account;
  Drive's `about.get` then says whose it is (D-144), so no profile
  scope is asked. Later tokens are asked silently for that account; a
  token Drive refuses is cleared so the next one is fresh, and when
  Google needs the reader again the sync says "Reconnect". A result
  without the scope (the reader unticked it) is refused as "Drive
  access not allowed". The coroutine adapter for Play services tasks
  comes only transitively, so a ten-line `Task.await` keeps the code
  off an undeclared dependency. Phones
  without Play services cannot sign in (`DriveAccess.available`); the
  app works as before. The account, the account the phone last
  finished a sync with, and how the next sync starts live in their own
  DataStore (`sync`), which Android backup does not name: a restored
  phone signs in again and its first sync merges. Starting: signing in
  to the account last synced uses the agreed copy as usual; a first
  sign-in merges; another account's Drive while the phone still holds
  rows asks the reader Merge or Replace, and nothing is stored until
  they answer (switching back to an account ignores its old agreed
  copy, which no longer matches the phone). Plain sign-out keeps the
  access so signing back in needs no new consent; deleting the cloud
  backup also revokes it. Tests: `SyncSignInTest` (first sign-in
  merges, the same account starts as usual, another account asks and
  stores nothing until answered, a phone with nothing to lose just
  merges, a sync finishing after a switch changes nothing, missing
  Drive access and a closed screen sign nobody in, revoke, token
  renewal), `SyncFileTest` (rows to sync), `BackupRulesTest` (sync
  files stay out of Android backup).
- **D-146 (2026-12-17)** One Drive sync, end to end (D-142, D-144,
  D-145). `data/sync/DriveSync.run`: list the sync files; take Drive's
  clock from the reply's `Date` as the merge's "now", so a phone set to
  the wrong time still stamps right; download the file unless it is
  the very file and version the base was saved with (then the base is
  Drive's copy); merge — the base is the saved one as usual, none for a
  merge start, the phone's rows for replace (D-145); write the phone's
  changes (a refusal, because the reader changed something, starts the
  sync over); then, when Drive's copy should change, list once more
  and start over if anything moved (Drive has no conditional write;
  this narrows the race to a moment), create or overwrite, and save
  the result with the new version as the base (`SyncBaseStore`, one
  file per account in `files/sync/`, which Android backup does not
  name; a damaged one reads as none, so that sync only adds up). Three
  rounds at most, then try later. The phone is written before the
  upload: if the upload fails the next three-way merge sees both sides
  already agree, so nothing is lost or doubled. Two files made by two
  phones at once are merged into the oldest and the others deleted; a
  file that is not a sync file is overwritten; one from a newer format
  stops the sync with nothing written ("Update the app"). Deleting the
  cloud copy overwrites the file with a deleted marker (`wipedAt`),
  removes duplicates, clears this account's base, signs out and
  revokes the access; another phone that finds the marker clears its
  base and signs out with "deleted on another phone", keeping its rows
  — unless it is the first sync after the reader signed in again
  (`fresh`), which starts the cloud copy over from that phone. Errors:
  401 once → clear the token and repeat once, twice → "Reconnect";
  storage full → stop until a later sync works; no connection, rate
  limits, 5xx, a file gone mid-read → try later; other 4xx → "Couldn't
  sync". The outcome is kept in `SyncAccountStore` (last sync time,
  problem) for the Account card. Tests: `DriveSyncTest` — two phones
  on one in-memory folder: first sync, adding up, a removal travelling,
  no download or upload when nothing changed, newer file, deleted
  cloud copy and signing in again, duplicate files, another phone
  writing mid-sync, the reader editing mid-sync, token renewal and
  reconnect, offline and full Drive, replace, damaged base, Drive's
  clock.
- **D-147 (2026-12-17)** Drive sync runs in the background through
  WorkManager (`work-runtime` 2.12.0, min SDK 24 like the app; the
  second new dependency of Drive sync, D-141): it waits for a
  connection, retries with back-off and survives the app being closed,
  which a coroutine in the app cannot. Only while signed in — signed
  out, nothing is scheduled and the daily run cancels itself. When
  (`SyncTriggers`): at sign-in and on Sync now (replacing a waiting or
  running sync); when the reader leaves the app (the activity stops,
  not for a rotation) and the phone changed something since its last
  sync (`DriveSync.phoneChanged`: the three-way merge against the base
  would upload); when the app opens and the last sync is 15 minutes
  old or more, to bring in the other phones' changes; and about once a
  day. These keep a sync already waiting or running. The automatic
  ones hold off while the reader must act — sign in again or update
  the app — and Sync now still tries. Every run needs a connection;
  no connection, a busy Drive or rows that kept changing retry with
  exponential back-off from 30 s, up to 8 tries, after which the next
  trigger tries again. No expedited work: below Android 12 it would
  need a foreground notification. The Account card reads Syncing
  (a run under way) and Waiting (asked for, not yet run) from the
  work's state. Tests: `SyncTriggersTest` (nothing while signed out;
  opening after 15 minutes; leaving only with changes; holding off for
  Reconnect and Update app; sign-in and sign-out; the card's activity
  from the work's state), `DriveSyncTest` (changes to send until
  synced).
- **D-148 (2026-12-17)** Settings' Account card is Drive sync's only
  UI (D-141), first in Settings under "Sync" — no avatar chip
  elsewhere. Signed out: "Sync with Google Drive", one line on what it
  keeps the same, and Sign in with Google; without Play services it
  says sync needs them and offers nothing; after another phone deleted
  the cloud backup it says so (this phone signed out and keeps
  everything). Signed in: the account's initial, name and email, ⋮
  (Sign out; Delete cloud backup, in red, behind "Delete the cloud
  backup?"), and one status line with Sync now. The line, in order
  (`AccountStatus.of`): Syncing… while a run is under way; Reconnect
  Google (Sync now becomes Reconnect, which runs sign-in again) or
  Update the app when the reader must act; Waiting for internet when a
  sync is asked for but not running; Google Drive is full or Couldn't
  sync for the last run's problem; else Synced just now / Synced
  5 minutes ago, or Not synced yet. Sync now is off while syncing. The
  switch question — "Use b@… on this phone?" — offers Merge (chosen
  first: keep this phone's rows and add them to the account) and
  Replace (keep only the account's), Continue or Cancel; Cancel signs
  nobody in. Closing Google's screen says nothing; other sign-in
  failures say why in the snackbar (no internet; Drive access not
  allowed; sign-in not set up for this build — the owner's Cloud
  clients; or try again). Signing out and deleting say so too.
  WorkManager is asked for the card's activity only while signed in.
  Strings in strings.xml; CHANGELOG under Added. Tests:
  `AccountStatusTest` (unit: the line's order, Reconnect, signed out
  with and without Play services) and `AccountCardTest` (UI: sign in,
  no Play services, account and Synced just now, the ⋮ menu, Reconnect
  replacing Sync now and Syncing disabling it, Merge first or
  Replace).
- **D-149 (2026-12-17)** Drive sync's privacy policy and home page
  are a two-page website in the repository, `site/`, published with
  GitHub Pages at `https://alalkipgen.github.io/Kuki-Labu/` — Google's
  consent screen needs a home page, a privacy policy link and an
  authorized domain (`alalkipgen.github.io`) before the app can leave
  Testing, and a page on github.com cannot be an authorized domain of
  ours. No domain to buy or renew, and the policy changes through pull
  requests like the code. About › Privacy policy opens
  `privacy.html`. The policy says what stays on the phone, the two
  uses of the internet (the update check; Drive sync only after
  signing in), exactly what Google shares (name, email, account ID, the
  app folder only) and what the file holds (never history or settings),
  how to stop (Sign out, Delete cloud backup, or the Google account's
  third-party access), and the Limited Use statement Google asks of
  apps using its APIs. To match it, Drive's `about` call no longer
  asks for the account's photo, which nothing showed (D-141 named it).
  The pages load nothing from another site, and `tool/test_site.py`
  (CI, and the Website workflow before each deploy) holds them to that
  and to what the policy must name. The Website workflow
  (`pages.yml`) may deploy Pages and nothing else, its actions pinned
  by commit SHA. `docs/DRIVE-SYNC-SETUP.md` is the owner's Google
  Cloud checklist with its status: project, Drive API, Pages, branding
  without a logo (no brand review) with the three addresses, the
  non-sensitive `drive.appdata` scope (no verification), one Android
  client per signing key (release and Test APK SHA-1; debug builds,
  `.dev`, need their own), Testing with test users until the branding
  is in, then In production, keystore backups; and the snackbar that
  means the SHA-1 does not match. `docs/handoff/drive-sync-final-plan.md`
  keeps the plan the owner approved, what changed while building it,
  and where each step stands. Open-source licences now credit
  WorkManager (AndroidX) and Google Play services' sign-in, which is
  under the Android SDK License rather than Apache 2.0, so the
  credits' "all Apache 2.0" note became "unless the line says
  otherwise". Tests: `PrivacyPolicyTest` (the About link is this
  repository's Pages address; the setup guide gives Google the same
  addresses, the scope and the package; the policy page names the sync
  file and scope the code uses), `DriveAppFolderTest` (the account
  call asks for name, email and ID only), `tool/test_site.py`.
- **D-150 (2026-12-18)** The lyrics open at 19 sp (step 1 of the six-step
  reader scale) instead of 22 sp. At 22 sp a four-line stanza of a long
  hymn filled most of a phone's screen and long lines wrapped often;
  19 sp keeps a whole stanza and its chorus in view and reads like a
  printed hymn book, and the reader can still go up to 34 sp (or a
  custom size up to 40 sp). Only the default moves: the scale is
  unchanged, and a step or custom size already chosen is kept, since it
  is stored. Reset to default now gives 19 sp. `UserSettings.
  DEFAULT_READER_TEXT_STEP`; test: `ReaderTextDefaultTest`.
- **D-151 (2026-12-18)** A chorded line's spacing follows its words. The
  chord row sat about as far from its own syllable as from the line
  above, so a chord seemed to belong to either line; the gap after a
  lyric was tighter than between plain lines, so the lower half looked
  cramped; a wrapped line got no gap; and in the default layout the
  verse disc lined up with the chord row, not the words. Now the chord
  row reaches 0.12 em into the lyric's top leading (the lyric's box is
  1.25 em), the space comes after the words (the chosen line height's
  leading beyond 1.25 em, plus 0.3 em unless it is the stanza's last
  line), wrapped rows are 0.35 em apart, and `CardedVerse` centres the
  disc on the first line's words: the chord row's height plus half the
  lyric box when that line has chords, else half the line height. A
  stanza with chords grows about 5 % at the default line height. Plain
  lines, the chorus's 🔁 (beside its label) and the other layouts'
  numbers are unchanged. Tests: `ChordSpacingTest` (disc within 2 dp
  of the first line's words with chords on and off; the chorded line's
  height and the 0.55 em after it), `ReaderChordsTest`.
- **D-152 (2026-12-18)** The chord editor names the key once and shows
  where chords can go. Every stanza header repeated "· Key G", and the
  key was a 24-row menu in the palette; a word without a chord looked
  like plain text, so it was not clear that it could be tapped. Now the
  editor's bar holds the one Key chip; unchorded words show a faint "+"
  over a dotted underline and the edited word is a solid accent pill.
  The palette opens with a card of the word and its chord (and a Key
  chip), the key's chords in a 4 × 2 grid with Roman numerals and a
  None cell (`ChordPalette.numerals`), "Add to G" for endings and
  / bass, Recent as outlined chips, and Remove. The Key sheet replaces
  the menu: Major / Minor (the book bar's segmented track), twelve
  keys in a 4 × 3 grid with their signatures (`ChordPalette.signature`,
  counted from the key's own scale; names printed with ♯ and ♭,
  `ChordPalette.display`), and the key's first six chords; a tap sets
  the key and closes it, over the palette when opened from there.
  Changing the key still only names it — chords are not transposed. A
  Key chip in the lyrics page's top bar was left out: from there it
  could only rename the key, which would mislabel the chords. Tests:
  `ChordPaletteTest` (numerals, signatures of all twelve major keys,
  display), `ChordEditorTest` (the Key sheet sets major and minor keys
  and the palette follows; None).
- **D-153 (2026-12-18)** The Next / Previous styles follow the music
  players people know, and each looks unlike the others. Ghost and Tonal
  Squircle were the same icon with or without a faint tint, and Accent
  Ring was a thin outline that read as disabled. Now (saved names kept,
  so a chosen style stays chosen): Soft Disc (Spotify, Android's media
  controls) unchanged and still the default; Glyph (Apple Music,
  `GHOST`): ◀◀ ▶▶ drawn as two rounded triangles with no bar, 34 dp, in
  the text colour, no box, the 48 dp target unseen; Squircle (Android
  13's media squircle, `TONAL_SQUIRCLE`): solid, the accent mixed half
  way to navy #0F172A (further for a pale accent, until the white icon
  reaches 4.5:1), 16 dp corners, so ▶ stays the brightest colour; Connected
  (Material 3 Expressive's connected button group, `ACCENT_RING`):
  ⏮ ▶ ⏭ sit 4 dp apart as one group, the side segments 48 dp in the
  accent's 13 % tint with 24 dp outer and 8 dp inner corners, and a
  pressed side widens 8 dp outward (inner corners 14 dp, tint 22 %)
  without moving its neighbours or its 48 dp target. ▶ keeps the
  Play / Pause / Stop style in every one — that is its own choice —
  and − / + during a run take the side look (a rounded pill in
  Connected). Customizer tiles show ⏮ · ▶ · ⏭ instead of ⏮ ⏭ and a dim
  ⏭. Tests: `ReaderDockColorsTest` (every icon 3:1 on its fill in every
  theme and dock; what each style draws), `ReaderDockTest` (48 / 56 dp
  sizes and taps in every pair of styles; Connected's 4 dp gaps).
- **D-154 (2026-12-18)** The Aa sheet is four cards — Text, Show,
  Auto-scroll, Look — like iOS Settings groups, instead of one long
  column of labels and switches. Each card has a 30 dp accent icon
  tile, a heading (TalkBack heading) and its current value at the end
  ("19 sp · 1.5×", "3:00"). Text adds one-tap chips for the six reader
  sizes; the sample showed 17 sp, but the chips use the reader's own
  scale (16–34) so a chip and the Settings › Text & spacing steps
  agree, and the slider and A− / A+ stay for any size. Line spacing is
  named Tight · Normal · Relaxed (TalkBack adds the multiplier). Show
  turns the three switches into filter chips (filled with a ✓ when on)
  so the options read at a glance; the chords chip still appears only
  on a hymn with chords and names its key. The Start delay becomes
  chips on one line with "all hymns" under its label, and the "Page
  colour" label is gone — the swatches explain themselves under Look.
  Tests: `ReadingSheetCardsTest` (the four headings, 19 sp and Normal
  chosen by default, chips save size, spacing and Full chorus),
  `ReaderTopBarTest` (Aa opens the cards).
- **D-155 (2026-12-18)** Customize's tabs swipe, and Bar / Pills is one
  look app-wide. The tabs were a plain switch over four contents, so a
  swipe did nothing, and their track sat outside the draft theme, so it
  changed only after Apply; Bar / Pills touched only the book bar, which
  the preview did not show, so picking Pills seemed to do nothing. Now
  the four tabs are a `CategoryPager` (the Library's): a swipe turns the
  page and the tab follows at once; the selected fill slides with the
  finger (the pager's page plus its offset, read while drawing), a tap
  still jumps, and each tab keeps its own scroll. The track and pages
  are drawn in the draft theme. Pills now applies to every big track —
  the book bar, Customize's tabs, the Aa sheet's and the Key sheet's,
  Settings' — one pill per segment, 8 dp apart; only the book bar takes
  the 48 / 40 dp height. The preview gains a mini book bar (Houbungla ·
  Ladeilhen · Lachom, silent for TalkBack) so both choices show live.
  Tests: `CustomizerTabsTest` (a swipe left selects Sliders; Pills parts
  the tab track before Apply), `BookBarOptionsTest` (other big tracks
  take Pills, stay 48 dp).
- **D-156 (2026-12-18)** Every sheet is the style's own page, and the Aa
  sheet is shorter. Sheets were filled with the glass sheet tint or the
  raised surface colour, which on many themes equals the card fill, so
  the Aa sheet's cards and the other sheets' cards could not be seen.
  Now every bottom sheet (Aa, More, Chord, Key, the Settings sheets, Go
  to number) goes through one `StyledBottomSheet`: the style's canvas
  with its backdrop drawn behind the content and the drag handle, the
  screen's blur switched off inside (a sheet is its own window, so
  glass takes its frosted fill). The Aa sheet's cards are the style's
  own card (`StyledCard`: fill, outline, corners, Brutal shadow). The
  owner's sample also drops the one-tap size chips (A− / slider / A+
  stay), the "faster" / "slower" notes and "all hymns"; the Start delay
  moves inside the Auto-scroll card under a divider, with its own
  hourglass heading (the cards' heading style) and the segmented track
  Settings uses, and "Reset to m:ss" becomes a full-width tonal button
  at the end of that card. Tests: `ReadingSheetCardsTest` (five
  headings, no size chips or notes, A+ saves 20 sp, 10s saves the
  delay, Reset shown).
- **D-157 (2026-12-18)** Sync with Google is one Settings row, and the
  rest moves into its own sheet. The Account card took a third of the
  Settings page with a pitch and a big button. Now the Sync group is a
  Settings row like the others: Google's four-colour "G" on a white tile
  and "Sync with Google", with a small badge on the G once signed in (a
  green ✓ synced, the accent's sync symbol while syncing or waiting, a
  red ! when sync needs the reader; TalkBack reads the status line). The
  row opens the "Sync with Google" sheet. Signed out: a card with the
  pitch (or "needs Google Play services") and Google's own "Sign in with
  Google" button as its branding asks — white, a 1 dp #747775 rim, the
  colour G, Roboto Medium (the system font) in #1F1F1F, a pill, at the
  sheet buttons' 54 dp. Signed in: the account card (initial, name,
  email, a small G), a status card (cloud ✓ / sync / warning icon, the
  status line, "Favourites · Setlists · Chords"), Sync now (Reconnect
  when Google needs the reader) beside Sign out, and a red Delete cloud
  backup under them; the ⋮ menu is gone. Sign-in, Merge / Replace and
  the delete confirmation work as before. A message (signed out,
  deleted, a sign-in error) slides the sheet away first, so its snackbar
  is seen. The Backup rows take filled download / upload icons (Save a
  backup ↓, Restore a backup ↑) for the floppy disk and the restore
  clock. Tests: `AccountCardTest` (the row opens, shows no sign-in and a
  "Synced just now" badge once signed in; Sign out and Delete cloud
  backup are buttons in the sheet).
- **D-158 (2026-12-18)** Customize's preview loses its mini book bar,
  and the Lyrics and Slider tiles their ✓. The owner found the book bar
  over the example hymn (D-155) more noise than help — the Library shows
  the real one — so the preview is the example hymn's row alone, and the
  "customizer_preview_books" names go. On the Lyrics tab (top-bar
  number, player dock style, Next / Previous, Play / Pause / Stop, the
  lyrics page layouts) and the Slider bar style tiles, the small ✓ next
  to the chosen label is gone: the accent outline, the tinted fill and
  the accent label already mark it, and TalkBack still hears "selected".
  Accent colour, the nav dock and the badge keep theirs. "Lyrics page
  layout (10 designs)" is now just "Lyrics page layout", like the other
  card titles.
- **D-159 (2026-12-18)** The chord editor gets Delete, and the chord
  sheet is one flow saved by OK. The bar's "Editing chords" pill said
  what the screen already shows, and the Key chips (bar and palette)
  sent the reader to a second sheet. Now the bar holds Delete — every
  chord the reader added to this hymn — and Done. Delete is grey while
  the hymn has none of the reader's own chords; it asks first in the
  app's dialog ("Delete all chords in this hymn?", Cancel / Delete in
  red; the text says when the book's own chords show again), then
  removes the reader's chords for the hymn, closes the editor and says
  "Chords deleted". The row's removal reaches other phones like any
  removed row (SyncMerge: removed on this phone, gone unless changed
  elsewhere since). The chord sheet now holds the key too: Major /
  Minor, the twelve keys of that kind (2 × 6), "In this key", then
  "Add to X" once a chord is picked, Recent, and Remove / OK. A tap
  only picks; OK saves the chord and the key with it, so a key alone
  gives its I chord, and OK is grey only while no key is picked; ×,
  swipe or Back cancel. A minor key also offers its major V (B in E
  minor), the chord minor-key hymns resolve with; its numeral is V.
  With no key known (the sheet's, the book's or the sol-fa's) the sheet
  starts at Major / Minor instead of assuming C. The Key sheet, the Key
  chips and "A tap saves the chord" are gone. Tests: `ChordPaletteTest`
  (the minor V, the tonic), `ChordEditorTest` (OK saves chord and key,
  × cancels, a key alone, the kept key, Delete grey / confirm).
- **D-160 (2026-12-18)** The dock's progress line runs along its top,
  and auto-scroll's − / + can be skip icons. At the foot the line sat
  under the reader's thumb; now Floating Glass draws it inside the top
  edge (Neo-Brutal and Frameless already did) with the buttons 3 dp
  lower, and Split 3-Pod along the top of the player pill. Customize ›
  Lyrics gets "Auto-scroll buttons" before Lyrics page layout: − / +
  (the default) or Skip icons, which runs ⏮ · replay 10 · ❚❚ ·
  forward 10 · ⏭ like a music player. The icons are new, the jobs are
  not: replay 10 is − (10 s faster), forward 10 is + (10 s slower),
  with the same TalkBack names and the same total chip; paused and
  idle docks are the same in both. The choice is a Customize override
  (`AutoScrollButtons` in `UiVariantOverrides`), saved, reset and
  backed up with the others; saves from before it read − / +. Tests:
  `UiVariantModelsTest` (default, old saves, round trip),
  `ReaderDockTest` (Skip icons order and taps, − / + order, paused
  unchanged).
- **D-161 (2026-12-18)** Customize loses its preview, and Apply stays
  on the page. The "Preview" card with the example hymn's row took the
  top of the screen while the tabs and every tile are already drawn in
  the draft theme (D-155), so it said nothing new; it goes with its two
  strings, and the tabs move up. Apply used to be filled at all times,
  save, and leave Customize, so trying five things meant five trips in
  and out. Now Apply wears Reset's quiet look and does nothing (TalkBack
  "disabled") while the draft equals the saved choices; any change
  fills it; a tap saves for the whole app — the app behind is the
  preview now — and stays on the page, Apply going quiet again once
  the saved settings come back (never flashing filled in between; a
  second tap saves nothing twice). Back with unapplied picks still
  asks "Discard theme changes?"; with nothing unapplied it leaves at
  once. Reset is unchanged: it resets the draft, and Apply saves it.
  Test: `SettingsScreenTest.customizerApplySavesAndStays` (no Preview,
  Apply disabled → enabled → saved, still on Customize, disabled
  again, Back leaves without the dialog).
- **D-162 (2026-12-18)** The Aa sheet gets one set of parts, and every
  sheet's choices follow. It had five control heights (42 · 35 · 34 ·
  31 dp), three fixed shapes, step buttons in hard-coded white (grey
  boxes in dark themes), solid-accent on/off chips that fought the one
  real choice, a blue-link Add chords and a full-width outlined Reset —
  the loudest thing in the card. Same features in the same order; now
  (`SheetControls.kt`) every control is 40 dp tall in the theme's own
  shape from the shape table (round on most themes, Swiss / Brutal /
  Cyber corners on theirs), labels 14.5 sp Medium (SemiBold when
  chosen), card titles 16 sp SemiBold, values in a 26 dp badge with
  even-width digits. Only the chosen option wears the solid accent;
  unpicked ones are the text colour at 6 % (9 % in dark themes);
  on/off chips are an accent tint with a ✓; the step buttons are a
  small A / a big A (TalkBack still says Smaller / Larger text) and
  −10s / +10s in the same quiet button; Add / Edit chords is a normal
  row (icon tile · label · ›) under a divider; Reset to m:ss is a quiet
  centred text button; the Look card's header and theme tiles share
  the choices' tile (accent tint and 2 dp rim when chosen). Neo-Brutal
  keeps its white controls, 2 dp ink rims and hard shadows, the chosen
  option in its yellow (the dock's chosen tab) with ink text. Linear
  and E-Ink stay round: their shape in the table is round, not the
  sample's 10 dp.
  The segmented choices take a `sheet` size in `StyledSegmentedTrack`
  (40 dp pills 6 dp apart, or a 36 dp bar, following Book bar design),
  used by Line spacing and Start delay here and by Settings › Text &
  spacing, App text size and Auto-scroll and the chord sheet's Major /
  Minor; Customize's tabs keep their size. The Customizer's header
  cards keep their own look. Test: `ReadingSheetCardsTest` (small /
  big A, no A− / A+, the Edit chords row, the saved steps).
- **D-163 (2026-12-18)** Show chips solid when on, the Text card's
  value the size alone, App text size from 80 %, and Customize's picks
  working after Apply. Owner's approved sample.
  (1) The Aa sheet's Sol-fa · Chords · G · Full chorus chips are their
  label only: on, the sheet's chosen fill with its glow, exactly like
  Start delay's chosen Off (`sheetControlSurface`; Neo-Brutal: its
  yellow and hard shadow), off, the quiet fill; no ✓ and no icon in
  either state, so a chip never changes width when tapped (a hidden
  SemiBold copy of the label holds the width). Several chips may be on
  at once; the fill means "on", TalkBack still says checked / not
  checked. This replaces D-162's accent tint with a ✓, and its
  `sheetToggleSurface` goes.
  (2) App text size gains 80 %: 80 · 90 · 100 (default) · 115 · 130,
  in the same sheet and the same saved setting; sizes below 100 %
  always apply (D-120). When the five do not fit in one row (a very
  large phone font size at 130 %), the numbers drop their % sign, the
  chosen one first keeping it (the bar's usual short names, D-74);
  TalkBack still says the percent. At 80 % small captions draw about
  11 sp.
  (3) The Text card's badge reads "19 sp" only — Tight · Normal ·
  Relaxed under it already says the spacing — and sits at the card's
  end like Auto-scroll's 0:30 (one header part, so they line up).
  Settings › Text & spacing keeps "19 sp · 1.5×".
  (4) After Apply the next pick did nothing until Customize was left
  and opened again. The draft was kept with the saved choices as its
  key, so the save that Apply made threw it away and started a new
  one, while the tiles kept writing into the old one, which nothing
  drew. Now there is one draft for the whole visit; when the saved
  choices change (Apply, a restore) they are copied into it — unless
  it holds picks not yet applied, which stay — and unapplied picks
  still survive a rotation.
  Tests: `ReadingSheetCardsTest` (the badge "19 sp" with no "1.5×", a
  chip keeping its width when turned on), `AppTextScaleSettingTest`
  and `AppTextScaleCapTest` (80 %), and
  `SettingsScreenTest.customizerPicksAfterApplyKeepWorking` (pick →
  Apply → pick another → enabled → saved, five rounds on the Surface
  and Sliders tabs, still on Customize).
- **D-164 (2026-12-18)** Lyrics header: three new designs, one
  picker. Owner's approved sample (Design 1 default).
  (1) **Compact** (default, "Number chip"): the hymn number and ▾ in a
  44 dp chip — the accent's tint (20 % on a dark page, 12 % on a light
  one), Neo-Brutal on its own page its yellow with a 2 dp ink border —
  that opens the keypad (48 dp touch target, TalkBack "Hymn 2, go to
  number"), with "Houbungla · ♪ Doh is C · m" beside it (book in
  sentence case, 13.5 sp, capped at 1.15×; wraps under the chip when
  narrow), then the title at 1.15× the lyrics across the full width
  and the tune/meter/scripture line. The top bar no longer shows the
  number in Compact, so verse 1 starts about as high as before.
  (2) **Card** (`COMFORTABLE`, "Title in a card"; was Roomy): BOOK in
  spaced capitals, the title at 1.26×, the meta line and a "♪ Doh is
  C · m" tag inside a card. On the theme's own page the card is the
  theme's card (glass, clay, Neo-Brutal's border and hard shadow, its
  yellow tag); on Night, the tints, Manuscript and the dark layouts it
  takes the setlist card's colours. The number stays in the top bar;
  in focus mode the book line reads "2 · HOUBUNGLA".
  (3) **Classic** ("Big number"): always centred — a big accent number
  ▾ (2.6× the lyrics, 46–72 sp; it opens the keypad) between two
  hairlines that give way to a long number, BOOK · ♪ key, the title at
  1.2× and a small ◆ ornament.
  (4) Every title is larger than the lyrics at every text size
  (capped at 42 sp, the largest lyrics being 40 sp); the header uses
  the page's own text, accent and meta colours and the layout's
  centring (Compact and Card follow Worship Centered and Stage).
  (5) The picker (Aa sheet and Customize › Lyrics): three sketch cards
  — Compact (bar without a number, the tinted "2" chip), Card ("2" in
  the bar, a framed box) and Classic (── 2 ──, ornament dot) — named
  Compact · Card · Classic with the captions Number chip · Title in a
  card · Big number, and a "Default" pill on Compact's top edge
  (Neo-Brutal: yellow, ink border; TalkBack reads it with the card).
  Customize drops the Lyrics header description, and its Top bar number
  card shows only for Card, the one style with the number in the bar.
  The setting and its stored values are unchanged.
- **D-165 (2026-12-18)** Default lyrics layout: three verse styles
  and three chorus styles, picked like the lyrics header. Owner's
  approved sample (Verse 3 and Chorus 3, A the default of each; the
  Card chorus's icon Fluent UI's Music Note 2).
  (1) **Verse** (`LyricsVerseStyle`): **Inline** (default, "Number in
  line") — the bold accent number at the lyric size starts the first
  line, on its baseline, an en space before the words, replacing the
  24 dp verse disc; **Drop** ("Big numeral") — a Playfair Display
  accent numeral from the first line's cap top to the second line's
  baseline (at most 64 sp; every numeral 0.78× in a hymn of ten verses
  or more) in a column as wide as the widest, the verse text after it;
  **Label** ("Verse heading") — "— VERSE 2" in 11.5 sp spaced capitals
  (capped), the number in the accent, over the lines. TalkBack reads
  "Verse 2" in each; with chords the number stays on the first lyric
  (Inline on the lyric row, read with the line; Drop from the lyric's
  cap top under the chord row).
  (2) **Chorus** (`LyricsChorusStyle`): **Indent** (default, "Set in,
  tinted") — set in 1.2× the text size (at most 28 dp) past the verse
  text under "CHORUS" and a 25 % accent hairline, its lines Medium in
  the text colour mixed 50 % toward the accent, stepping back by 5 %
  while that falls under 7:1 (or under the plain text's own contrast);
  **Bracket** ("Side bracket") — a 1.75 dp accent [ with 9 dp hooks
  beside plain lines under "CHORUS" (in the Drop numerals' column when
  there is one; mirrored right to left); **Card** ("In a card") — the
  theme's card (glass, clay, Neo-Brutal's border and hard shadow; the
  setlist card's colours on Night and the tints) a little wider than
  the lyrics, under "♫ CHORUS", the lines in line with the verses. The
  folded repeat is a 48 dp row "CHORUS first line… ⌄" at 0.82× the
  lyrics in the same style (TalkBack "Chorus (folded)", action "Show
  chorus"); an opened repeat keeps its ⌃. The verse number and CHORUS
  take the accent while it reads 4.5:1 on the page or card, else the
  lyric colour. The old tinted band with its 4 dp accent bar is gone
  from the default layout; the other layouts keep their badge and
  band.
  (3) The pickers: three sketch cards each, like the lyrics header's
  (same card, sketch paper, Default pill, TalkBack "Inline, Number in
  line, Default") — Inline · Drop · Label (Number in line · Big
  numeral · Verse heading) and Indent · Bracket · Card (Set in, tinted
  · Side bracket · In a card). In the Aa sheet's Look card under small
  Lyrics header · Verse · Chorus headings; in Customize › Lyrics as
  Verse and Chorus cards under Lyrics header. Both show for the
  default layout only, the one they change. Like the header, they are
  reading choices: kept when a preset theme is picked, not counted as
  theme customizations; old saved settings read as Inline and Indent.
  (4) The music note is drawn from Fluent UI System Icons (MIT,
  Copyright (c) 2020 Microsoft Corporation); the Licences sheet lists
  it with the MIT text. The unused verse disc metrics left
  `StyleMetrics` and the parity fixture.
  Tests: `ReaderLayoutColorsTest` (verse number and CHORUS on page and
  card, Card chorus lines, Drop numeral 3:1, Indent ink ≥ its floor on
  every theme and page), `VerseChorusMetricsTest`, `UiVariantModelsTest`
  and `PresetPickTest` (defaults, old settings, kept on preset pick),
  `ChordSpacingTest` (Inline and Drop on the first lyric, chords on and
  off) and `ReadingSheetCardsTest` (pickers save, Default read, hidden
  for other layouts).
- **D-166 (2026-12-18)** Default lyrics layout, after the owner's
  review of D-165 (approved sample: Verse (a), Chorus (a), the old
  design, as the default).
  (1) **Label** verse ("Verse heading") is now "Verse 2" in italic
  SemiBold accent at 0.84× the lyric size over the lines, 1 dp above
  them; the "—" rule and the small spaced capitals are gone. Inter has
  no italic file, so the face is slanted. Inline and Drop are
  unchanged.
  (2) **Band** chorus ("Tinted band", `LyricsChorusStyle.BAND`)
  replaces Indent and is the default: the old tinted band — the
  accent at 6 % (8 % on a dark page) in the theme's 20 dp card shape
  (24 dp folded), 6 dp wider than the lyrics column each side, a 4 dp
  accent bar down its start edge (mirrored right to left), 🔁 (Repeat)
  before "CHORUS" and the lines 42 dp in from the band's edge, or in
  line with the verse text past wide Drop numerals. The folded repeat
  is a 48 dp band "🔁 CHORUS first line… ⌄"; an opened repeat keeps
  its ⌃. The lines keep the lyric colour. Indent (set in, tinted
  lines) is no longer offered; a saved "INDENT" reads as Band (an
  unknown value falls back to the default). Bracket and Card are
  unchanged.
  (3) CHORUS is 13.5 sp spaced capitals (was 11.5 sp; still capped at
  large font sizes) in every chorus style and its folded row, and the
  chorus icons, the Band's 🔁 and the Card's ♫, are 18 dp (♫ was
  14 dp).
  (4) Neither the Aa sheet nor Customize marks the default card with
  a "Default" pill any more; the selected card's outline is the only
  mark, and TalkBack reads each card's name and caption.
  Tests: `ReaderLayoutColorsTest` (Band lyrics and CHORUS on its tint
  ≥ 4.5:1 on every theme and page, replacing the Indent ink check),
  `VerseChorusMetricsTest` (Band text start), `UiVariantModelsTest`
  (Band default, saved "INDENT" reads as Band) and
  `ReadingSheetCardsTest` (Inline and Band selected by default, no
  "Default" pill).
- **D-167 (2026-12-19)** Settings › Show & hide, App text size tiles
  and a quieter Customize, after the owner's review of samples
  (Show & hide B, App text size A).
  (1) Settings › Reading's switches move into one **Show & hide ›**
  row (an eye icon) that opens a sheet of two captioned cards:
  LYRICS PAGE — Keep screen on, Show sol-fa, Show chords, Full chorus
  (the Aa sheet's chip, now also here) — and HOME — Show Hymn of the
  Day, Show Continue card (they were Customize › Surface's Home
  sections card, which is gone). Each switch saves at once.
  (2) **Defaults:** every switch is on but Show Hymn of the Day, so
  Show chords (D-64) and Full chorus are now on by default. A
  setting already saved keeps its value; Reset to default puts the
  new defaults back.
  (3) **App text size** is five tiles side by side, each an "Aa" drawn
  at a fixed size (15–29 dp, so it shows the steps whatever the text
  size) over its number; the chosen tile has the accent rim and tint
  of the sheets' picture tiles, Neo-Brutal its yellow. When the
  numbers do not fit they drop their % sign (TalkBack still says it),
  and on a phone too narrow even for that they shrink.
  (4) The captions under Text & spacing ("Also on the lyrics page ›
  Aa") and App text size are gone.
  (5) **Customize:** no card has a caption under its title (Card
  border weight, List density, Hymn list, Book bar design, Number
  badge style) or a "Preset default · …" note. A card on its preset
  shows the preset's own option as the chosen tile (Number badge
  style: none, a plain number); when the preset's value is not one of
  the tiles (Liquid Glass's border weight, some corner radii and
  accents), none is chosen. "Use preset default" still shows by the
  title once the card is changed.
  Tests: `ShowHideDefaultsTest` (the defaults), `SettingsScreenTest`
  (Show & hide order, groups and saving; App text size tile saves;
  the preset's tile chosen with no note), `ReadingSheetCardsTest`
  (Full chorus and Chords on by default), `ReaderChorusTest` (folding
  with Full chorus off), `PresetDefaultsTest`.
- **D-168 (2026-12-19)** App icon: the Lyre by default, Book & Music
  as a choice in Settings, after the owner's review of the sample.
  (1) **Two launcher icons.** The Midnight Neon Psalm Lyre
  (`docs/brand/kuki-labu-lyre.svg`) becomes the app icon; the open
  book with a music note (D-124) stays as the second, Book & Music.
  Each is a launcher entry of its own — an `activity-alias` of
  MainActivity with its icon, round icon and launcher shortcuts — and
  exactly one is on: the Lyre's until the reader picks the other.
  MainActivity keeps the deep links and is no launcher entry itself.
  Moving the launcher entry off MainActivity can drop a home-screen
  shortcut once, with the update that brings it; the app stays in the
  launcher's list.
  (2) **Settings › App › App icon ›**, above Check for updates: its
  tile shows the icon in use (no value text) and it opens a sheet of
  two picture tiles, Lyre and Book & Music — no captions, no ✓; the
  chosen one has the accent rim and tint of the sheets' picture
  tiles, and TalkBack says each name.
  (3) **When it applies.** The pick is saved and shown in Settings at
  once; the launcher switches when the reader leaves the app
  (MainActivity.onStop), because switching launcher entries while the
  app is on screen can close it on some phones. A launcher may take a
  few seconds to redraw.
  (4) **The launch screen follows** from Android 13: the app asks for
  the style's light or dark launch screen with the picked logo on its
  disc (the Lyre's midnight violet `#0B052E`, Book & Music's indigo
  `#2A2A8A`). Up to Android 12L Android draws the launch screen from
  the launch theme before the app runs, so it shows the Lyre whatever
  the pick.
  (5) **Kept on this phone only:** not in the backup, Drive sync or
  Reset to default — another phone keeps its own launcher, and the
  launcher entry itself is never backed up.
  (6) The Lyre icon is generated from its SVG like the book's (D-38):
  a foreground PNG per density with the whole logo in the middle two
  thirds (its glow cannot be a vector drawable), a vector background
  (the navy and its violet glows), a flat monochrome silhouette for
  themed icons, and square and round PNGs for Android 7.x.
  Tests: `AppIconTest`, `AppIconManifestTest`, `LaunchThemeBarsTest`,
  `AppIconLauncherTest` and `AppIconSheetTest` (device).
- **D-169 (2026-12-19)** Workflow hardening before hymn data leaves the
  public repository.
  (1) **Every action is pinned to a commit SHA**, in every workflow;
  the comment beside it names the tag the SHA came from. A moved tag
  can no longer change what a job runs. Bump a pin by looking up the
  new tag's commit (`gh api repos/<owner>/<action>/commits/<tag>`).
  (2) **The release job runs in the `release` environment.** Only
  `main` and `v*` tags may deploy to it, and the owner approves every
  run on the run's page. The production signing secrets (`KEYSTORE_B64`,
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) belong in that
  environment, not at repository level, so no other workflow or branch
  can read them; the owner moves them (secret values cannot be read
  back, only entered again).
  (3) **Release tags are protected:** a ruleset stops anyone moving or
  deleting a `v*` tag once it is pushed. Merged work branches are
  deleted automatically.
- **D-170 (2026-12-19)** The hymn texts leave the public repository.
  Their rights are not settled (data rule 2), and a public repository
  published every text to anyone, with or without a release.
  (1) **Three repositories.** `Kuki-Labu` (public) keeps the app, the
  tools and the docs. `Kuki-Labu-Data` (private) holds `data/` and the
  real golden-search set, with their git history carried over.
  `Kuki-Labu-Test-Builds` (private) receives the newest test APK.
  (2) **A data root, resolved in one order** by `tool/data_root.py` and
  `app/build.gradle.kts`: `--data-root` / `KUKI_DATA_ROOT`, else
  `private-data/` (a gitignored clone of Kuki-Labu-Data), else
  `fixtures/`. Every data tool takes it; pack, validate, release rule,
  font subsetting, OCR drafts (never into the fixture).
  (3) **A synthetic public fixture** (`tool/make_fixture.py`, fixed
  seed): the real books' ids, titles, hymn counts and song ids, with
  made-up verses from a small word list — no hymn text. A few entries
  are pinned to the short titles and opening lines the device tests
  already name, one stanza carries the punctuation the real corpus
  uses (so the font coverage check sees it), and its own golden set
  expects one hit per query. Pull requests, forks and `ci.yml` build
  and test on it with no secret, so no hymn text reaches a public log,
  test report or screenshot. CI checks the committed fixture is
  exactly what the generator writes.
  (4) **Only workflows that ship to phones read the real data**, with a
  read-only deploy key (`DATA_DEPLOY_KEY`): `test-apk.yml` and
  `release.yml`. Gradle refuses the fixture for a test APK
  (`-PtestApk`) or a versioned release (`-PappVersionName`), and
  `pack_data.py --require-real` refuses it for packs that leave CI.
  (5) **Test APKs are no longer workflow artifacts** (in a public
  repository anyone signed in can download those). `test-apk.yml`
  pushes the APK, its SHA256SUMS and a README as one commit to branch
  `latest` of Kuki-Labu-Test-Builds with a write deploy key
  (`BUILDS_DEPLOY_KEY`), replacing the previous build.
  (6) **Fonts no longer follow the data.** The validator refuses any
  character outside the fonts' kept ranges and `FONT_EXTRA` (♭ ₗ), and
  `subset_fonts.py` always keeps `FONT_EXTRA`; so the subset is the
  same with or without the private data, and hymns that reach phones
  later never need a glyph the installed fonts lack.
  (7) The old texts stay in this repository's git history until the
  owner approves rewriting it; the paths are `data/`,
  `test-data/golden-search.tsv`, `app/src/main/assets/hymns-pack.json`
  and `web-pwa/hymns-pack.json`.
- **D-171 (2026-12-19)** Apps carry the hymn pack sealed (pack format 2).
  Moving the texts to a private repository (D-170) still left every
  text in plain JSON inside each APK, and data updates (planned next)
  would put a plain pack on a public download page.
  (1) **Format.** `hymns-pack.klp`: "KLP2", a uint16 header length, a
  JSON header (format, keyId, dataVersion, contentHash, packMode), a
  12-byte nonce, AES-256-GCM of the gzipped pack JSON with the header
  as additional data. Written by `tool/PackSeal.java` (one file, the JDK
  only, no new dependency), read by `data/pack/PackCipher.kt`; a
  committed test vector keeps the two in step.
  (2) **Keys per channel.** `dev-1` (public, `tool/keys/dev-pack.key`)
  for debug and local builds; `test-1` (secret `TEST_PACK_KEY_B64`) for
  test APKs and staging updates; `prod-1` (secret `PROD_PACK_KEY_B64`
  in the release environment) for releases and production updates. A
  versioned release or a test APK refuses to build without its key.
  The build generates `PackKeys` (key id, channel, the key split into
  two masked halves).
  (3) **What it is not.** The key ships inside the app, so this is
  obfuscation: it keeps the texts out of plain sight in an unzipped APK
  and in downloadable updates, not away from someone who takes the app
  apart. Authenticity of downloaded updates comes from signed manifests
  (ECDSA P-256; public keys in `tool/keys/`, private keys only in
  GitHub secrets), not from the pack key.
  (4) **Guards.** The plain pack stays in
  `app/build/generated/hymnpack-plain/` for tests and checks only. CI
  runs `tool/test_pack_seal.py` (round trip, every tampered region,
  signatures), checks the debug APK has no plain pack and opens to the
  built pack, and `check_release_pack.py` opens the sealed pack inside
  test and release APKs with their key and key id.
- **D-172 (2026-12-19)** Hymn updates: signed manifests and sealed packs
  from a public releases repository. Corrections and new hymns should
  reach phones without a new app (plan §6, the opt-in static updater),
  without a server, and without putting hymn texts in plain sight.
  (1) **Where.** The public repository `Alalkipgen/Kuki-Labu-hymns`
  holds only release assets: `manifest.json`, `manifest.json.sig` and
  `hymns-v<N>-<hash8>.klp`. Production updates are releases `data-v<N>`
  (the latest one is current); staging updates for test APKs are one
  prerelease `staging`, replaced by each publish. Debug builds get none.
  A separate repository keeps update releases apart from app releases,
  and the app's checks fetch fixed `releases/…/download` URLs — no
  GitHub API, so no rate limit.
  (2) **Trust.** The manifest is signed with ECDSA P-256 (one key pair
  per channel; public halves in `tool/keys/`, built into `PackKeys`,
  private halves only in the hymns repository's environment secrets).
  The app checks the signature first, then the manifest's channel, key
  id, tag, file name and limits (manifest 64 KB, signature 1 KB, pack
  8 MB), a strictly greater dataVersion and `minAppVersionCode`, then
  the download's size and SHA-256, then that the pack opens with its
  pack key and its header, books, hymn counts and song count equal the
  manifest — and, for production, settled books only. Anything else is
  deleted and the hymns stay as they were. All requests go through
  `data/update/GitHubHttps`, the app updater's HTTPS host allowlist.
  (3) **Install.** User-started only (Settings › Hymn updates): check,
  then Download on the reader's choice; nothing in the background. The
  verified pack is imported in one transaction under the startup
  import's lock, then kept in `noBackupFilesDir/hymn-data/` (a backup
  restore never brings back a stale pack). At start the kept update wins
  only while its dataVersion is greater than the bundled pack's; an app
  update with the same or newer data replaces it, and a kept update that
  fails to open or import is deleted and the bundled pack used. No
  downgrade: an undo is a new update with a higher dataVersion.
  (4) **Publishing.** `tool/publish_pack.py`, run by the hymns
  repository's workflow (prod runs wait for the owner in the `release`
  environment), refuses the fixture, an empty or (prod) unsettled pack,
  a dataVersion not greater than the previous update's, a changed hymn
  number unless a whole book is withdrawn with `allow_book_removal`,
  and a signing key apps do not trust; it writes the three files only.
  `tool/verify_published.py` then checks the release as an app would.
  `release.yml` refuses an app release whose bundled data is older than
  the published update, or the same dataVersion with other hymns.
  (5) **Guards.** `HymnDataPolicyTest`, `ManifestSignatureTest`
  (committed vector, also verified by `test_pack_seal.py`) and
  `HymnDataUpdaterTest` (fake GitHub) on the JVM; `test_publish_pack.py`
  in CI. The privacy policy names the repository and what the requests
  carry.
- **D-173 (2026-12-19)** The hymn texts leave this repository's history
  too. D-170 moved them to the private `Kuki-Labu-Data`, but every
  earlier commit still carried them.
  (1) **Purge.** With the owner's approval, `git filter-repo
  --invert-paths` removed `data/`, `test-data/golden-search.tsv`,
  `app/src/main/assets/hymns-pack.json` and `web-pwa/hymns-pack.json`
  from every branch (a scan of the whole history found no other copy),
  keeping every commit (`--prune-empty never`), and all branches were
  force-pushed; `main`'s tree did not change. Commit ids before the
  purge no longer exist here.
  (2) **What GitHub still holds.** Pull-request refs (`refs/pull/*`)
  and cached commit views keep the old commits until GitHub Support
  removes them; old Actions artifacts (test APKs carry a pack) last
  until they expire or are deleted.
  (3) **Rule.** Hymn texts, packs built from the real data and golden
  files made from it are never committed here again (AGENTS.md data
  rules); fixtures stay synthetic apart from the few first lines the
  tests name.
- **D-174 (2026-12-19)** New pack and signing keys. The private halves
  of the D-171/D-172 keys were lost with a reset workspace (they lived
  only there and in write-only secrets), so all four were replaced
  before any production use, keeping their key ids.
  (1) `tool/keys/staging-signing.pub` and `prod-signing.pub` are new;
  the new `test-1` and `prod-1` pack keys and both signing keys are in
  the app's and the hymns repository's secrets and in the owner's
  offline key backup. The `staging` update was published again with
  them.
  (2) Test APKs built before this cannot install staging updates any
  more (their manifest key no longer matches, so the update is refused
  and the hymns stay as they are); install a new test APK. No
  production app or update used the old keys.
  (3) Keys are now backed up off the workspace when they are made: a
  key that exists in one place only is treated as already lost.
- **D-175 (2026-12-19)** Owner-decision rights status; releases need
  proofread pass 1. The owner digitised the three KBC hymnbooks
  (Houbungla, Ladeilhen, Lachom) himself from printed copies, credits
  KBC in the app (About › Credits) and has decided that no separate
  permission is needed to publish them.
  (1) That is recorded as it is: a new rightsStatus `owner-decision`
  next to `permission` (a written grant) and `public-domain`. All three
  count as settled for the release rule (tool/release_rule.py is the
  one list the data tools share; HymnDataManifest has the app's copy).
  The app labels such a book "Published with credit to its publisher",
  never "Used with permission", because no written grant exists.
  (2) The release floor is proofread pass 1 instead of 2: the texts were
  corrected by hand against the printed books (About says "checked by
  hand"), which is pass 1. Pass 2 stays the goal; corrections reach
  phones as hymn updates without an app release.
  (3) If KBC or a rights holder objects, the book goes back to
  `unsettled` and the next hymn update and release leave it out.
- **D-176 (2026-12-19)** Collections come back, as groups inside
  Favourites (the owner's v1 plan, option A). D-43 folded the old
  collections into setlists; that move stays as it is, and its old
  stored collections are not reused.
  (1) **Model.** user.db 6 adds `collections(id, name, createdAt,
  syncId)` and `collection_entries(collectionId, bookId, number)`.
  Every hymn in a collection is a favourite: adding one to a collection
  favourites it, un-favouriting takes it out of every collection (Undo
  puts both back), removing it from a collection keeps the favourite,
  and deleting a collection keeps its hymns as favourites. Names are
  unique ignoring case. Saved stays Favourites · Setlists · History.
  (2) **Sync.** The sync file carries `collections` (ID, name, hymns,
  the times the name and hymns changed); a collection merges like a
  setlist, by ID, except that its hymns have no order and two with the
  same name become the older one, with both sets of hymns. After every
  merge, any hymn a collection still holds is a favourite again, so
  adding a hymn to a collection on one phone wins over un-favouriting it
  on another (an edit outlives a removal, as for setlists).
  (3) **Format.** The sync file and the backup file go to format 2 for
  collections, but are written as format 1 while there are none, so a
  phone on an older app keeps syncing and restoring until the reader
  makes a collection (it then stops and asks for an app update, D-146).
  Both readers take formats 1 and 2; collections and their hymns count
  toward the row limit.
  (4) **Restore.** A backup's collection goes into the phone's one with
  the same name, or a new one; nothing is removed, and its hymns become
  favourites. Reset to defaults does not touch collections.
  (5) **Screens.** ⋮ › Add to collection ticks the hymn's collections
  (changes apply at once) and makes new ones. Saved › Favourites shows
  All favourites · <collections> chips once a collection exists; the
  book bar shows under All favourites only. A long press on a chip
  offers Rename · Delete (Undo); a collection's rows add Remove from
  <name> beside the heart. Un-favouriting says "Removed from favourites
  and 2 collections", and Undo puts it back in them.
- **D-177 (2026-12-19)** The lyrics page's Aa sheet changes the theme
  only. Its Look card's Light · Dark · Sepia · Aura tiles went through
  the theme grid's preset pick (D-109), so choosing Dark for an evening
  service reset the reader's card style, accent, corners, dock and the
  rest of the Customizer's theme options, with only a short Undo under
  the tiles. A tile now switches the preset and keeps every
  customization, so there is nothing to undo and the sheet's
  "Customizations reset" Undo is gone. Every pairing of a preset and
  customizations could already be made in the Customizer, and the
  accent's contrast is still checked against the new preset's
  background (D-90), so no new look appears. Like the theme grid and
  saved themes, a tile turns the old Dynamic colour off, which kept the
  phone's colours and light or dark so the tile seemed to do nothing,
  and with Dynamic colour on no tile shows as chosen. The theme grid in
  Settings is unchanged (D-99, D-109). Supersedes D-109 for the Aa sheet.
  Test: `PresetPickInstrumentedTest` (device) checks that a reader theme
  keeps every customization and turns Dynamic colour off.
- **D-178 (2026-12-19)** Settings › App › Hymn updates has its own icon:
  an open book (Material Symbols `import_contacts`) with a round
  download badge (`arrow_circle_down`, filled) at its lower end, the
  book cut back around the badge as Material draws a badge. Its music
  library icon was also the Vinyl Pop pack's Saved tab and said nothing
  about updates; the new one reads as hymns coming in and stays apart
  from Check for updates (a phone with an arrow), Sync (two arrows) and
  Save a backup (a plain arrow). Option B, a closed book with the same
  badge, was turned down: upright, it looks like Check for updates'
  phone. Both symbols come through `tool/material_symbols.py`.
  Test: `SymbolsTest` checks the icon is the two symbols, the book
  clipped and the badge inside the icon at the book's lower end.
- **D-179 (2026-12-19)** Changing App text size no longer flashes the
  screen. Material's sheet and Compose's dialog keep their window only
  while the density they are opened with stays the same; opened inside
  the app's text size (D-114), each new size closed the App text size
  sheet's window and opened another, so the dimmed screen behind it
  flashed and the sheet started over. Every sheet (`StyledBottomSheet`)
  and dialog (`StyledDialogSurface`) is now opened at the phone's own
  density (`OpenWindowAtPhoneDensity`); inside, the window starts from
  the phone's density anyway and applies App text size again, so its
  text still follows the size.
  Test: `AppTextScaleTest` (device) checks that an open sheet keeps one
  window through 100 % → 130 % → 80 % while its text grows and shrinks.
- **D-180 (2026-12-19)** Search's no-match message and Saved's pop-up
  menus, from the owner's approved Round 2 samples (Search & Saved).
  A search that found nothing showed one grey line ("No matches. Check
  the spelling, or try a shorter phrase.") with "Did you mean …?" as a
  small text link above it — easy to miss, and not reading as an
  answer. It is now the empty-state card Saved uses (D-43): a
  search-off icon in a soft circle, “No matches for “…”” as the title,
  the spelling hint under it, and the suggestion, only when there is
  one (D-42), as the card's one filled button. A number with no hymn
  ("No hymn 93.") gets the same card without the hint. An open
  setlist's rows showed the play-order badge and the hymn number side
  by side ("2  93"); the number now sits with the book under the title
  ("No. 93 · Houbungla"), so the badge is the only number at the
  start. The setlist row's Move up · Move down · Remove menu and a
  collection's Rename · Delete collection menu were Material's default
  menu, translucent on glass themes, so the drag handles showed
  through. Both are now one menu (`AppDropdownMenu`): opaque (a glass
  style's sheet colour, else its container colour on the page), in the
  style's corners, with a soft shadow and a hairline rim, the
  destructive last row set apart by a divider and Delete collection in
  red like the setlist's Delete pill. The menus' items, Move up's
  disabled look and Undo (D-176) are unchanged.
  Test: `AppMenuTest` checks every style's menu is opaque and its
  labels read on it; `SearchFieldTest` (device) that a misspelt search
  shows the card and its suggestion button takes the suggestion;
  `SetlistReorderTest` (device) the "No. 2 · Houbungla" line and the
  menu with Move up disabled on the first row.
- **D-181 (2026-12-19)** Dialogs and the controls on them, from the
  owner's approved Round 2 samples (Dialogs & fields). On glass styles
  the dialog was the frosted sheet at 92–94 % opacity, so the page
  showed faintly through the New setlist and Delete dialogs; it is now
  that sheet laid over the page as the window dims it (60 %), the same
  colour without the see-through (Liquid Glass #EBEFF6), and every
  other style lays its raised container colour over the page. An empty
  text field's edge and an off switch's thumb and rim used the palette
  outline, which on many palettes is a faint card border: Liquid
  Glass's is 80 % white and AMOLED Mint's a deep green, so New
  setlist's field and the Settings switches nearly vanished. A style
  may now name a control outline and an off-switch track (Liquid Glass:
  slate #64748B, white at 70 %); any other style keeps its palette
  outline where it reads at 3:1 on its dialog, else takes its existing
  secondary text colour (AMOLED Mint's sage #7AA393). Wallpaper colours
  drop the style's control outline and track for the wallpaper
  palette's own. A filled button that cannot be pressed yet (Create
  with no name) was the accent at 45 % — a washed-out blue that still
  looked pressable; it is now a quiet grey pill with a grey label
  (text colour at 12 % and 38 %, Material's disabled look), on dialogs
  and on the Add to setlist and Add to collection sheets. On dark
  styles a red Delete or Reset button's label is the palette's
  on-error tone instead of white, which on the light red of a dark
  palette read at under 2:1. Field corners (the style's 14 dp card
  corner), dialog layout and button sizes are unchanged.
  Test: `ControlColorsTest` checks every style's dialog is opaque and
  Liquid Glass's is #EBEFF6, dialog text, a resting field edge, a red
  button's label and a disabled label read on it, Liquid Glass's and
  AMOLED Mint's off switch reads on its track, and wallpaper colours
  drop the style's control outline.
- **D-182 (2026-12-19)** The lyrics page's action sheets, from the
  owner's approved Round 2 samples (More options, verse sheet, Add to
  setlist). More options' row read "Share" while the verse sheet's
  same action read "Share text", next to Lyric card, which also
  shares; both now say "Share text" (TalkBack still hears "Share
  hymn"). "Import chords (.cho)" and "Share chords (.cho)" put the
  file type in the label; the label is now "Import chords" / "Share
  chords", and TalkBack keeps the full name. (The sample's
  ".cho file (ChordPro)" line under the label was dropped on the
  owner's QA: a two-line row's label sat off the centre line every
  other row's label shares with its tile.) The verse sheet's Lyric card · Share text · Copy were
  three tiles whose labels broke onto two lines at large text; they
  are now More options' rows (40 dp tile, label, ›), and the rows'
  hairlines in both sheets start at the label, like Settings'. The
  tile composable they used is gone. Add to setlist showed ⊕ on every
  setlist, so there was no telling whether the hymn was already in
  one, and a tap on such a setlist silently did nothing (the
  repository skips a repeat); such a setlist now shows ✓ Added
  in the accent instead of ⊕ and is not a button. The sheet learns
  the setlists from a new `setlistIdsOf` query, as Add to collection
  learns its collections. ⊕, "+ New setlist" and the "Added to …"
  message are unchanged.
  Test: `AddToSetlistSheetTest` (device) checks a setlist the hymn is
  in says Added and has no tap action while another still adds;
  `SetlistTransactionsInstrumentedTest` that `setlistIdsOf` names
  every setlist holding the hymn; `ReaderSheetsLargeTextTest` and
  `ChordFilesTest` (device) still reach Copy and the chord rows by
  their names.
- **D-183 (2026-12-19)** The lyrics dock's ⏭ lost its Soft Disc (the
  owner's Round 2 QA note on screenshot 03a, Liquid Glass and AMOLED
  Mint): with the page at rest ⏮ had its disc and ⏭ showed a bare
  icon, while during a run and when paused both had theirs. The side
  buttons dimmed with `alpha()`, which adds a layer at 40 % and none at
  full strength. The page learns its neighbours a moment after it
  opens, so ⏭ is composed dimmed and turns on; dropping that layer then
  left its disc and edge undrawn (⏮ on hymn 1 stays dimmed, and a run's
  or a pause's dock is composed with ⏭ already on, so they kept
  theirs). The side buttons now keep one layer whose alpha changes, so
  nothing in the button's drawing comes or goes; the dimmed look (the
  whole button at 40 %) is unchanged, and so is every other Next /
  Previous style.
  Test: `ReaderDockTest.nextKeepsItsSoftDiscWhenTheNextHymnTurnsUp`
  (device) shows the dock at rest with no next hymn, then hymn 3, and
  checks AMOLED Mint's ⏭ is lighter inside its disc than the dock
  around it.
- **D-184 (2026-12-20)** The Aa sheet in sections, from the owner's
  sketch. Its four cards (a card per group, an icon tile on each
  heading) stacked boxes inside the sheet's own page; the groups are now
  flat sections with a hairline between them: a 20 dp accent icon and
  the heading, Text and Auto-scroll keeping their value badge. A small
  muted caption (TalkBack: a heading) names every control under it —
  Line spacing, Start delay, and in Look the Lyrics header (now shown in
  every layout), Verse, Chorus, Theme and Background — where before the
  theme and background rows had no name and Start delay had its own
  icon heading. The text size takes Settings › Text size's round − / +
  buttons around the small and big accent A (one control for one job in
  both places; TalkBack still hears Smaller / Larger text), and −10s /
  +10s are pills as tall as those buttons with their fill and rim.
  Auto-scroll says "This hymn only" under its heading, since its time is
  this hymn's alone. Reset to m:ss sits in line with the controls
  instead of centred. Add / Edit chords is a list row with a plain
  piano icon. Each background swatch shows its name under it (the chosen
  one's in the accent), so a colour is not a guess; the swatch and name
  are one choice for TalkBack. The sheet keeps the shared title bar
  (title and ×) of every other sheet rather than the sketch's Done, and
  the Text badge keeps the size in sp (D-163). The Lyrics header styles
  are unchanged.
  Test: `ReadingSheetCardsTest` (device) checks every section heading
  and caption, "This hymn only", the header caption in a layout without
  the verse and chorus rows, and that a background swatch is one named
  choice that saves its index.
- **D-185 (2026-12-20)** A new App text size fades in. D-179 kept the
  App text size sheet's window, but a new size still moved every label,
  row and button of the screen and of the sheet in one frame, the sheet
  jumping taller or shorter with them, and on a phone that still read as
  a flash, as if the app had reloaded. The app's root and every sheet
  now draw through a layer that can be pictured (`appTextScaleFade`).
  When the saved size changes, `AppTextScaleFade` (kept by
  `MainActivity`) has each open window take a picture of itself first,
  and only then gives the app the new size; until then the settings the
  screens see keep the old size, so the chosen tile and the row's value
  change under the picture too. The pictures fade out over 220 ms over
  the new layout while a sheet's height glides from the old height to
  the new one. A newer size chosen mid-fade keeps the first picture and
  fades on to the newest layout. With Remove animations on the size
  changes at once, as before. The chord editor's full-screen window, a
  plain `Dialog`, drew its labels at the phone's size whatever App text
  size was chosen; it now opens like every other window
  (`DialogAtAppTextSize`: at the phone's density, the size applied
  again inside).
  Test: `AppTextScaleTest` (device) changes 100 % → 130 % under a screen
  and an open sheet and checks that both windows are pictured before
  the new size is laid out under the pictures, that the pictures are
  gone after the fade and that the sheet keeps its window; and that a
  full-screen dialog's text grows with App text size.
- **D-186 (2026-12-20)** One tap on Cancel stops a download, and a hymn
  update without its signature is refused. The download loops checked
  for cancellation only before each read, so a read that blocked while
  the reader tapped Cancel still wrote and reported its bytes, and the
  report, set from the download's thread, could put the sheet back to
  Downloading after Cancel had set it to the update again. The loops
  (`GitHubHttps.download`, `AppUpdater.downloadAndVerify`) now check
  again after each read, and both sheets post progress to their own
  scope and apply it only while that download still runs
  (`progressWhileActive`). `HymnDataUpdater.check` took a missing
  `manifest.json.sig` (HTTP 404) for "no release yet" and said Up to
  date; only a missing manifest means that now, and a missing signature
  is `Refused(NOT_SIGNED)`, like one that does not verify.
  Test: `DownloadProgressTest` (JVM) drops a report that arrives after
  Cancel; `HymnDataUpdaterTest.missingSignatureIsRefused` (JVM) refuses
  a manifest with no signature and keeps other HTTP errors as errors.
- **D-187 (2026-12-20)** The lyrics open at 16 sp, the first step of the
  reader scale, instead of 19 sp (D-150). The owner asked for the
  smaller default: more of a hymn fits on the screen at once, and the
  reader can still step up to 34 sp or a custom size up to 40 sp. As
  in D-150 only the default moves: the scale is unchanged, a step or
  custom size already chosen is kept since it is stored, and Reset to
  default now gives 16 sp. `UserSettings.DEFAULT_READER_TEXT_STEP` = 0.
  Test: `ReaderTextDefaultTest` (JVM); `ReadingSheetCardsTest` (device)
  reads "16 sp" in the Text section and steps to 17 sp.
- **D-188 (2026-12-20)** Sign in with Google reads what Google's screen
  hands back before calling it a cancel. On 0.0.1 the account picker
  closed and nothing was said: the release client in Google Cloud had
  another key's SHA-1, and Google refused after the account was picked
  by closing its screen with RESULT_CANCELED and its status
  (DEVELOPER_ERROR) in the result. `GoogleDriveAccess.granted` took any
  result but OK for the reader backing out without reading it. Now only
  no result, or Google's CANCELED status, is a cancel;
  DEVELOPER_ERROR says "Sign-in isn't set up for this version of the
  app yet", and any other refusal "Couldn't sign in (Google error N)"
  with Google's code. Each refusal logs its status code (tag
  `KukiLabu`; never the account or a token). Drive answering the
  account check with an error (403 when the Drive API is off) is a
  failed sign-in with that code, not "no connection".
  `docs/DRIVE-SYNC-SETUP.md` names the release SHA-1 and says to read
  it from an APK, not a keystore file.
  Test: `GoogleSignInResultTest` (device) builds Google's result as
  Play services does and expects NotSetUp, Failed with its code, and a
  cancel only for no result or CANCELED; `SyncSignInTest` (JVM) — a
  Drive 403 is `Failed(403)` and signs nobody in.
- **D-189 (2026-12-20)** App updates: the main button says Download,
  and What's new shows whole sentences. With a large phone font
  "Download & install" was cut to "Download & ins…" (owner's screenshot,
  1.0.0 offered to 0.0.1); the owner chose the one word — Android's
  installer still opens by itself once the file is checked, and the
  sheet's Install button stays for a download that is ready. What's new
  read the notes line by line, so a hard-wrapped CHANGELOG paragraph
  became one bullet per line and an item stopped mid-sentence ("such
  as"). `UpdateFormat.whatsNew` now joins an item's wrapped lines and
  shows its first sentence (160 characters at most). Phones on 1.0.0
  still read notes line by line, so the 1.0.1 section keeps each item
  on one line.
  Test: `UpdateFormatTest` (JVM) — the 1.0.0 notes give three whole
  first sentences; an over-long item is cut with "…".
- **D-190 (2026-12-20)** The website is now the download page. The
  home page (`site/index.html`) leads with a Download for Android
  button, then features, screenshots, install steps and questions; the
  privacy policy keeps its wording and gains a short summary and an
  "On this page" list. Look: the app's night hero (Lyre logo,
  indigo → violet) above a Liquid Glass body; dark mode follows the
  phone. Screenshots are WebP from the screenshot tour
  (`screenshot-tour.yml`), in `site/img/` with the Lyre SVG; the old
  `site/logo.svg` is gone. Still nothing loaded from another site
  (`tool/test_site.py`), so no web fonts or analytics.
  The button links
  `releases/latest/download/app-release.apk`, so it always gives the
  newest published release without editing the site — the release
  asset must keep the name `app-release.apk`, and the page names no
  version or size ("Latest version"), so it can't go stale.
  Test: `tool/test_site.py` (CI and `pages.yml`) — pages
  self-contained, every local link and image exists, the policy still
  says what Drive sync keeps.
- **D-191 (2026-12-20)** The app's name is written **Kuki Labu**, as on
  the phone (`app_name`); "Kuki-Labu" is only the repository's name, so
  it stays in addresses (github.com/…/Kuki-Labu, the Pages path). The
  website, the backup messages and the backup file name ("Kuki Labu
  backup 2026-12-17.json") still said Kuki-Labu (owner: the download
  page must say Kuki Labu). Google's branding check compares the app
  name on the consent screen with the home page, so the setup guide
  now gives "Kuki Labu" — the owner changes it in Google Auth Platform
  → Branding if it still says Kuki-Labu.
  Test: `tool/test_site.py` — a page that calls the app Kuki-Labu
  outside an address fails (with a fixture); `BackupTest` (JVM) and
  `BackupFilesTest` (device) — the new file name.
- **D-192 (2026-12-20)** Eight documents. The owner asked for 7–8
  documents, in English, short. Kept: README, AGENTS, CHANGELOG and
  docs/ ARCHITECTURE, DESIGN, DATA, DECISIONS, RELEASE. Merged:
  HARNESS (tests and CI → ARCHITECTURE §8; definition of done →
  AGENTS; device pass → RELEASE), GLOSSARY (→ DESIGN §7, refreshed:
  no version labels, no features that were never built), and
  DRIVE-SYNC-SETUP (renamed RELEASE, which also gains the release
  steps, the signing key and the owner checklist). Removed — finished
  or point-in-time, kept in git history: PLAN (63 of 70 items done,
  its section numbers already stale in code comments; the only
  document with Myanmar text), AUDIT, REPO-QUALITY-REPORT,
  REFERENCE-RESEARCH-ROADMAP and the Drive sync handoff plan. Their
  open owner questions became GitHub issues; their open owner tasks are
  RELEASE's checklist. Code comments now point at ARCHITECTURE,
  DATA or a D-number. AGENTS' rules follow practice: commits are
  `<area>: <summary> (D-n)`, decisions are cited by number.
  Test: `tool/test_docs.py` (CI) — relative links and named documents
  exist (the two history logs may name removed ones), every D-n cited
  has its entry, documents have no Myanmar text; fixtures must fail.
