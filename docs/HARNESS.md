# Harness — how AI-written code stays trustworthy

The owner directs, AI writes, the harness verifies. This document is
the project's immune system: every gate that exists, whether it is
armed today, and the lessons that built it. Plan context: docs/PLAN.md
§8. Decisions: docs/DECISIONS.md.

## 1. Test layers and gate status

| Layer | What | Where | Status (2026-12-02) |
|-------|------|-------|---------------------|
| Unit (JVM) | Normalize, NumberJump, SearchRank tiers, Snippet, DidYouMean, SetlistOrder, SetlistRun, ShareText, golden search, DailyHymn coverage + fixed picks (D-33), updater release parsing — strict asset URLs and rate-limit messages (D-34), contrast floors for every theme preset and lyrics-page background (`ContrastTest`, D-57); the book bar's full, mixed and short names at large text and the short names themselves (`BarLabelsTest`, D-74); which move each change of screen makes — a slide to open and for Back, from a tab to the Library too, a fade for a tab tap and for one hymn to the next (`NavMotionTest`, D-87) | `app/src/test` | **Armed** — run-state coverage includes empty, one-item, first, middle, last, and missing-current cases; setlist writes are also covered against a real database by `SetlistTransactionsInstrumentedTest` (fault injection, D-31) |
| Data validation | Corpus schema + integrity (see §3) | `tool/validate_data.py` | **Armed** — CI runs it on every push/PR, both modes exercised locally |
| Release rule | Release packs keep settled books only; the pack inside a built APK is checked | `tool/test_release_rule.py` (mixed fixture) + `tool/check_release_pack.py` on the release variant pack (CI) and on the built APK (release.yml) | **Armed** (2026-12-12, D-27). The committed-pack freshness check is retired: the pack is no longer committed. Since D-32 the check also fails a `hymns-pack.meta.json` sidecar that does not describe its pack (fixture covers matching, APK and stale cases). |
| Pack sealing | Apps carry the pack sealed (AES-256-GCM, per-channel key id); any changed byte, the wrong key or key id is refused; manifest signatures verify (D-171) | `tool/test_pack_seal.py` (CI) + `PackCipherTest` (JVM, committed PackSeal vector) + debug-APK check (CI) + `check_release_pack.py --key-env` (test-apk.yml, release.yml) | **Armed** (2026-12-19) |
| Hymn updates | A published update is only what an app accepts: signed manifest (ECDSA P-256) checked against the public key the app carries, channel, key id, tag, file name, size, SHA-256, pack header and books equal to the manifest, production holding settled books only, newer dataVersion only, minimum app version; hymn numbers never change between updates; an app release never bundles data older than the published update (D-172) | `HymnDataPolicyTest`, `ManifestSignatureTest` (committed vector, also verified by `test_pack_seal.py`), `HymnDataUpdaterTest` (JVM, fake GitHub: tampered, oversized, wrong-key and older updates refused, nothing left behind) + `tool/test_publish_pack.py` (CI: publish refusals and the release guard) + `verify_published.py` (after each publish, and `--compare-bundled` in release.yml) | **Armed** (2026-12-19) — the install path (import, keep, fall back to the bundled pack) has no instrumented test yet |
| Chord rule | Optional ChordPro chords must strip back to their exact lyric lines (same stanzas, lines and words), keys look like G, Bb or F#m; the reader draws chords over the right syllables and TalkBack reads only the lyrics (D-64) | `tool/test_chord_rule.py` (fixture, CI) + `validate_data.py` + `ChordProTest` (JVM) + `ReaderChordsTest` (instrumented) | **Armed** (2026-12-14) — no book has chords yet; the corpus stays valid |
| Website | `site/` — the home page and privacy policy Google's sign-in consent screen links to — loads nothing from another site, every local link and image exists, the home page links the policy, and the policy still names the `drive.appdata` scope, the sync file, history and settings never synced, Sign out, Delete cloud backup and the Limited Use statement | `tool/test_site.py` (with fixtures that must fail; CI and `pages.yml` before each deploy) | **Armed** (2026-12-17) |
| Bundled fonts | Every font is subset to Latin (no letters of other scripts), has a notice in `res/raw/ofl_1_1.txt`, and has every Latin letter and punctuation mark the hymns and UI strings use; families with a Reserved Font Name stay as published (D-55) | `tool/subset_fonts.py --check` (CI) | **Armed** (2026-12-14) — the subset run itself also fails if a font loses a used character, a name record, or `tnum` / `kern` / `liga` |
| Lint | Android lint, errors fail the build | CI `./gradlew lint` | **Armed** — and it has earned its keep (runs #7, #8) |
| Golden search | Query → expected top-3 against the real ranking path | `test-data/golden-search.tsv` + JVM harness | **Armed** (2026-12-02) — `GoldenSearchTest` runs in CI with `./gradlew test`, 43 queries against the real development corpus (Houbungla / Ladeilhen / Lachom), ≥ 90% top-3 gate asserted. Since D-30 it also checks that broad queries (`jesu`, `pakai`, `pathen`) are uncapped and that every book filter returns exactly that book's matches in the unfiltered order. Limits: the SQLite FTS step is emulated — see §2 |
| Instrumented (Compose UI + on-device data) | Compose UI smoke (Library → Reader → Saved/Favourites, incl. favourite persistence); the Go to hymn number keypad, its swipe between books keeping the typed number (`NumberPadTest`, D-40, D-67), and the lyrics page's keypad opening another book's hymn, its books in the Library's order (`ReaderTopBarTest`, D-67, D-84); scrolling to the last of 517 hymns, per-book scroll position, and a swipe on the list turning to the next book with the tab following (`LibraryScrollTest`, D-41, D-69); a swipe on Search's results or Saved's lists moving to the next filter or tab with the bar or tab following (`CategorySwipeTest`, D-70); the bar picking the page a swipe heads for while the finger is still down, and a short drag handing it back (`CategoryPagerTest`, D-85); a book's segment 48 dp tall and the same height on the Library, in the keypad sheet and on Search, one book bar everywhere (`BookBarTest`, D-72, D-73); at double font size the book bar fits a 320 dp phone in all 20 styles without scrolling, every segment at least 48 dp and named in full, and its labels grow with the font size (`BookBarLargeTextTest`, D-74); the book bar's Pills 8 dp apart and compact 40 dp segments in every style, other large tracks staying 48 dp bars (`BookBarOptionsTest`, D-113); hymn lists as one panel or separate cards 8 dp apart, editorial rows staying flat (`HymnListLayoutTest`, D-112); App text size at 130 % drawing text as tall as a phone with a 1.3× font size, also in a dialog and never twice, the lyrics keeping their size (`AppTextScaleTest`, D-114); the sheet header's title a heading at the start, or just after the ←, its × 48 dp in all 20 styles, and a long title wrapping at double font size (`SheetTitleBarTest`, D-75, D-78); no close-only buttons — Text & spacing and Auto-scroll close with the × and have no Done, About has no Close, More options has its heading and no Cancel (`SettingsScreenTest`, `LibraryReaderSmokeTest`, D-76); Settings without a Preview card, the Text & spacing sheet keeping its own (`SettingsScreenTest`, D-86); dialog buttons side by side in equal halves, stacked full width with the action on top at double font size, one button full width, and the title a heading with Cancel dismissing in all 20 styles (`AppDialogTest`, D-77); every text role at the Material 3 type scale's size and line height, with the app's weight, no added letter spacing but the spaced capitals' and the picked font (`AppTypeTest`, D-81); the bottom bar's labels 12 sp Medium whether chosen or not, growing with the font size only to 20 dp (`BottomBarLabelTest`, `TextRolesInUseTest`, D-82); Settings' rows, the Font sheet's rows and the theme cards' names on their text roles (`TextRolesInUseTest`, D-82); the big numbers on the display and headline roles — the Auto-scroll time, the keypad's typed number and keys — and More options' number held at 24 dp, 22 dp from three digits, at any font size (`BigNumbersTest`, `TextRolesInUseTest`, D-83); golden queries through the real on-device FTS path (see §2); malformed-pack last-known-good safety; re-import when pack content changes at the same dataVersion, with user data kept (D-28); the launch fast path skips only when the meta sidecar's key and the rows match (D-32); every golden query × every book filter equal to an uncapped reference, with fallback-in-book, cross-line phrase, writer tier and > 60 hits on a synthetic corpus (D-30); atomic setlist delete/remove/move/import under an injected fault, and oversized imports rejected without writes (D-31); a missing hymn shows not-found with Back, never endless loading (D-35); reader action semantics; setlist auto-advance counts down and the next hymn keeps scrolling (`ReaderSetlistAdvanceTest`, D-62); dragging a setlist row saves the new order (`SetlistReorderTest`, D-61); the lyrics page's sideways swipe turns to the next and previous hymn, a short drag springs back, the first hymn has nothing before it, and the first tap on a freshly opened hymn counts (`ReaderSwipeTest`, D-68; the follow and settle arithmetic in `PageSwipeTest`); slider taps and the value bubble (`StyledSliderTest`, D-59); the splash gives way to the first screen and the style's canvas (`SplashTest`, D-58); from Android 13 the next launch screen asked for by the style — night for a dark style, day for a light one, the phone's for Dynamic (`LaunchLookTest`, D-123) | `app/src/androidTest` on API 24 + 36 emulators | **Armed** (2026-12-02) — four tests run in the CI `ui-tests` jobs. Compose StateFlows now use lifecycle-aware collection (2026-12-05), `PackImportSafetyTest` verifies malformed input is rejected before it can replace the current content (2026-12-06), `PackReimportInstrumentedTest` verifies a smaller pack with the same dataVersion replaces the library and search rows while favourites and setlists survive (2026-12-12, D-28), instrumented tests use the non-deprecated Compose v2 Android rule (2026-12-06), and the reader smoke asserts spoken Back, Share, Add-to-setlist, favourite, and setlist run actions. Reader clipping at max text (40 sp) + 200% font scale is covered by `ReaderFontScaleTest` (D-63). Still uncovered from the original list: the 600-item scroll test (waits on the spike corpus), and the number-jump flow |
| Room migration | Migrate from every shipped schema version | `app/schemas/` + migration test | **Armed for UserDb** (2026-12-02) — `UserDbMigrationTest` builds v2 from the committed schema (MigrationTestHelper + BundledSQLiteDriver, D-25), seeds a favourite and a history row, runs MIGRATION_2_3, and asserts the rows survive, the setlist tables exist and are empty, and the migrated schema validates against the committed v3 bundle. HymnDb is still v1 — nothing to migrate yet. Schemas are committed (HymnDb v1, UserDb v2 and v3, from the green runs' `room-schemas` artifacts, 2026-12-02); CI still uploads them as the `room-schemas` artifact after each green build |
| Manual device pass | §5 checklist on a real old phone | Before every release tag | **Not yet run** — no release has been cut |

A gate that is not armed is written here as not armed. A green CI run
must never be described as covering a layer that has no tests in it.

## 2. The golden-search gate

- File: the data root's `test-data/golden-search.tsv` (docs/DATA.md) —
  one row per query, then the expected top-3 entry keys (bookId/number)
  in order; an empty expectation means the query must return nothing.
  Converted from the legacy top-1 text-ID format when the harness
  landed (2026-12-02). There are two sets, each matching its corpus:
  the real one lives with the private hymns in Kuki-Labu-Data (the
  numbers below), and `fixtures/test-data/golden-search.tsv` is
  written by `tool/make_fixture.py` for the synthetic fixture that
  pull requests and `ci.yml` test against. Gradle passes the path of
  the matching set (`kukilabu.goldenSearch`) and adds it to the
  instrumented tests' assets.
- Current size: **43 queries** against the real development corpus (the three
  books that landed with the corpus import) — the ≥ 40 target is met,
  including Aw/O spelling variants: the corpus itself attests both
  spellings (`awgin` in 7 hymns / `ogin` in 5, `awnem` in 3 / `onem`
  in 2), so `data/normalization.json` carries its first entries
  (`awgin` → `ogin`, `awnem` → `onem`) and six golden rows query one
  spelling against hymns printed with the other. The set still grows
  with every `normalization.json` change (same PR) and every book
  that lands.
- The harness is a JVM test (`GoldenSearchTest` in `app/src/test`):
  it builds a fixture corpus from the committed pack exactly as
  PackImporter builds it (shared `PackImporter.searchBodyText`), runs
  the same Normalize + SearchRank path the app uses (shared
  `SearchRank.matchedLine`), and asserts top-3 per row plus the
  ≥ 90% gate. The one step that cannot run on the JVM is SQLite's
  FTS5 trigram MATCH itself: for a quoted phrase — the only query
  shape the repository issues — trigram MATCH is substring
  containment over the normalized body, so the harness selects
  candidates that way. Within a ranking tier the app orders by
  SQLite's rank, which the JVM cannot reproduce, so golden rows are
  written with tier-determined order.
- Release gate: **≥ 90% top-3** on the current set. Below that, the
  release does not ship and the failures are triaged into ranking
  fixes or normalization data — never into quietly editing the
  expected results.
- Hymn of the day (D-33): the JVM `DailyHymnTest` reads
  `test-data/daily-hymn.tsv` (size, day, step, picked entry), so a
  change to the step rule cannot slip in unnoticed, and checks that a
  full cycle visits every entry for several corpus sizes.
- The web version and its checks (web golden search, PWA update
  contract, daily parity) were removed with the PWA (D-37).
- The on-device half landed 2026-12-02: `FtsSearchInstrumentedTest`
  (in the instrumented suite, §1) imports the committed pack through
  the real PackImporter into a real HymnDb and runs every golden
  query through `HymnRepository.search` — the real FTS5 trigram
  MATCH the JVM harness has to emulate — asserting each expected key
  appears in the top 3. The assertion is membership, not sequence:
  within a tier the device orders by SQLite's rank, which the golden
  rows never depended on. The JVM limitation above is now covered on
  device, not just documented.

## 3. Data validation (`tool/validate_data.py`)

Runs in CI on every push/PR (not only when the data changes — cheap
and stronger): on `fixtures/` in this repository (which must also be
exactly what `tool/make_fixture.py` writes), and on the real corpus in
Kuki-Labu-Data's own workflow. Checks: manifest shape; per-book duplicate numbers;
numbering-gap report (warning); entries ↔ files bijection; orphan
songs; duplicate text IDs across the repo; required song fields;
non-empty verses; writer/composer person-object shape (D-20);
`proofread` range. In `--release` mode: unsettled books are
**excluded, not errors** (D-21), and every song in a settled book must
be at proofread 1 or higher (tool/release_rule.py). Exit 0 = clean; warnings never fail.

`tool/pack_data.py` always validates first and refuses to pack a
broken corpus. Release packs (`--release`, used automatically by
every release variant since D-27) exclude unsettled books and songs
only they reference.

## 4. CI pipeline (as it actually runs)

**ci.yml** (push to main + PRs):
1. `validate_data.py`
2. Release rule on a mixed fixture (`tool/test_release_rule.py`),
   including the D-28 `packMode`/`contentHash` checks, then the
   chord rule fixture (`tool/test_chord_rule.py`, D-64), then the
   instrumented test runner's rules with a fake Gradle and adb
   (`tool/test_connected_tests.py`, D-119), then the website rule
   (`tool/test_site.py`); the pack sealing rule
   (`tool/test_pack_seal.py`, D-171) runs right after the release rule
3. Bundled fonts: `tool/subset_fonts.py --check` (fontTools pinned,
   in a venv; D-55)
4. `./gradlew lint test assembleDebug packReleaseHymns` (the wrapper,
   validated by setup-gradle), then
   `check_release_pack.py --allow-empty` on the release variant pack,
   and the debug APK must carry `hymns-pack.klp` (no plain pack) that
   opens to the built pack (D-171)
5. Upload `app/schemas/` as the `room-schemas` artifact (7 days). No
   APK is uploaded here (D-27); phone test builds come from
   test-apk.yml (D-50)
6. `ui-tests` matrix (API 24, API 36; `google_apis` + `x86_64`):
   `./gradlew connectedDebugAndroidTest` — runs the instrumented suite
   in §1 (armed 2026-12-02; before that the suite was empty and
   these jobs passed vacuously), through `tool/connected_tests.sh`.
   A run that gets no result within 20 min is stopped, the test it
   was on is named from the emulator log (or that none had started),
   the emulator's processes and last log lines are folded into the
   job log, and the run is repeated once on a freshly booted emulator;
   a second hang is red and says where again (D-119). A run lost to an
   emulator crash is also repeated once; a failing test never is. Each
   job stops after 60 min (D-62, D-119)

One run per pushed commit: a work branch is checked by its pull
request only, main after every merge (D-119).

**release.yml** (tag `vMAJOR.MINOR.PATCH` only; D-29; runs in the
`release` environment — owner approval, main and `v*` tags only,
D-169): tag → version name and code (MAJOR*10000 + MINOR*100 + PATCH)
→ top CHANGELOG section must be that version → check out the private
hymn data (`DATA_DEPLOY_KEY`, D-170) → validate → release-pack guard
(`--require-real`) →
`./gradlew test` → decode keystore (whitespace-stripped; every signing
secret must be set) → `./gradlew assembleRelease -PappVersionName=…`
→ shipped-pack check on the APK → package/version check (`aapt2 dump
badging`) and signer check (`apksigner`, against the repository
variable `RELEASE_CERT_SHA256`; unset = fail with the digest printed)
→ release notes from CHANGELOG.md → SHA-256 → draft GitHub Release.
Actions are pinned by commit SHA and the job has only
`contents: write`. The owner
publishes the draft after the device pass (§5).

**test-apk.yml** (push to main + manual *Run workflow* on any branch;
D-50, D-51, D-170): check out the private hymn data into
`private-data/` with the read-only `DATA_DEPLOY_KEY` → decode the TEST
keystore (every `TEST_*` secret must be set; the production secrets are
never read) → `./gradlew assembleRelease -PtestApk=true
-PtestBuildNumber=<run>` (release build type, test signing config,
version `…-test.<run>`, the full pack with every real book, D-51;
Gradle refuses the fixture) → the APK must carry every book in
`private-data/data/manifest.json` with hymns → package/version check
and signer check (must not be `RELEASE_CERT_SHA256`; must be the
variable `TEST_CERT_SHA256` when set) → push the APK, its SHA256SUMS
and a README as one commit to branch `latest` of the private
Kuki-Labu-Test-Builds repository with the write `BUILDS_DEPLOY_KEY`
(no workflow artifact: public-repository artifacts are downloadable by
anyone signed in). Pinned by commit SHA, `contents: read`.

**screenshot-tour.yml** (manual *Run workflow* on any branch only;
D-71): one API 36 emulator (`pixel_6` profile by default) runs
`tool/screenshot_tour.sh`, which runs the `ScreenshotTour` instrumented
class once per system font scale (default `1.0 1.3 2.0`; optional
`style` input = a `UiStyle` name; optional `options` input = layout
choices `cards pills compact text90 text115 text130`, i.e. hymn lists as
separate cards, the book bar as pills or 40 dp, and Settings › App text
size). The tour walks every screen, sheet
and dialog — Library, keypad, lyrics page with its sheets, focus mode,
auto-scroll and a setlist run, Search, Saved, every Settings sheet,
Theme, Style Customizer, About and licences, app update, the dialogs
and the undo snackbars — and saves a full-screen `screencap` PNG of
each (status bar in demo mode). The first test shows a fresh
install's empty states; the rest seed favourites, history, a setlist
and recent searches. A step that cannot find what it must tap fails
its own test only. Pictures and each scale's test results go to the
`screenshot-tour` artifact, kept one day because the pictures show
hymn texts whose rights are unsettled: download, then delete the
artifact. Normal `ui-tests` runs skip the class (it needs the
instrumentation argument `tour=true`). Locally, with one emulator
connected: `FONT_SCALES="1.0 2.0" bash tool/screenshot_tour.sh`.

**pages.yml** (push to main touching `site/` + manual *Run workflow*):
`tool/test_site.py`, then GitHub Pages publishes `site/` at
<https://alalkipgen.github.io/Kuki-Labu/> — the home page and the
privacy policy (`privacy.html`) on Google's sign-in consent screen.
Token: `contents: read`, `pages: write`, `id-token: write`; actions
pinned by commit SHA; never builds the app or reads a key. One-time
setup: Settings → Pages → Source: GitHub Actions.

Standing tasks: commit the CI-generated Room schemas under
`app/schemas/` whenever the schema version changes; keep this
document's status table honest in the same commit as any harness
change.

## 5. Manual device pass (before every release tag)

Oldest available phone · airplane mode · bright sunlight + dim room ·
elder checklist: find hymn 1; find a hymn by a called-out number;
search a remembered lyric line; star it; set text size to max and read
a full hymn; kill and relaunch (favourites and history intact); check
About (app version, data version, per-book credits). Any failure
blocks the tag and becomes a task.

## 6. The CI lessons (runs #1–#9, 2026-12-01/02)

CI failed eight times in a row, each time further than the last, and
the instrumented suite's first run caught a real app bug (#9). Every
lesson is encoded where the next session will see it — this table is
the index; AGENTS.md carries the short form.

| Run | Failure | Lesson | Encoded in |
|-----|---------|--------|-----------|
| #1 | AGP 9.5 built-in Kotlin vs the Kotlin Android plugin; packData relative path | AGP ≥ 9 applies Kotlin itself — never apply `org.jetbrains.kotlin.android`; Exec tasks use rootProject-absolute paths | Comments in `app/build.gradle.kts` |
| #2/#3 | KSP MissingType on the FTS entity | Room 2.x has **no `@Fts5`** (Room 3.0 feature) → raw DDL + `@RawQuery` | DECISIONS D-16; comment in `HymnDb.kt` |
| #4 | `ignoreUnknownFields` unresolved; missing `sp` import | kotlinx-serialization's property is `ignoreUnknownKeys`; Compose sizes use the `.sp` extension property | Comment in `AppContainer.kt`; code |
| #5 | `sp(...)` called as a function; emulator `default;x86_64` image missing for API 36 | `.sp` is an extension, not a function; emulator matrix uses `google_apis` + `x86_64` | Code; comment in `ci.yml` |
| #6 | `kotlin.test` unresolved in the Gradle unit-test compile | Unit tests use JUnit 4 imports; the kotlin-test dependency was removed so the mistake cannot recur | Code; catalog (entry removed) |
| #7 | Lint MissingClass on manifest entries | Manifest class names are fully qualified **because** namespace (`com.kukilabu.app`) ≠ source root (`com.kukilabu`) | DECISIONS D-17; manifest |
| #8 | Lint `StateFlowValueCalledInComposition` at LibraryScreen | Collect StateFlows (`collectAsState`), never read `.value` in composition; side effects belong in `LaunchedEffect` | Code; AGENTS.md |
| #9 | `androidx.room.withTransaction` throws `IllegalStateException` (no SupportSQLiteOpenHelper.Factory) on a BundledSQLiteDriver database | The legacy top-level `withTransaction` calls `beginTransaction()`, which requires the Support path. Driver-era transactions are `db.useWriterConnection { it.immediateTransaction { … } }`. Caught by the on-device FTS test before any device pass — and it explained the smoke test failing at the same time: the app's first-launch import threw (MainActivity catches it), so the Library was empty | `PackImporter.kt`; AGENTS.md |
| #10 | On-device FTS test fails `no such table: hymns_fts` — the Support `RoomDatabase.Callback` never created the FTS schema | Room 2.8.5 does **not invoke the Support callback** on a database built with a SQLiteDriver, even though it is registered. The FTS table + triggers are now created by the driver-era `HymnFtsSchema.ensure(db)` (`useWriterConnection` + the `execSQL` extension on the `Transactor` — a `Transactor` has no `prepare` method, which the first attempt at this fix learned from a compile error), called before the first import and before the first MATCH — so a search on a fresh database returns empty instead of throwing. This was a real app bug, not a test bug: search in the app itself would have thrown the same way. The Support callback stays registered for any Support-path open | `HymnDb.kt` (`HymnFtsSchema`); `PackImporter.kt`; `HymnRepository.kt`; AGENTS.md |
| — | (Process) | A red main blocks everything: check CI after every push; build fixes may land directly on main | DECISIONS D-24; AGENTS.md |
| — | (Infra, run for `8dcac17`) | `ui-tests (24)` failed inside the emulator-runner step while installing the Android Emulator SDK package ("Error reading Zip content from a SeekableByteChannel") — the emulator never booted, Gradle never ran, zero tests executed. A job that dies before the Gradle step is an infra flake, not a test result: check where the job failed before touching code. The #9 fix's on-device verification rides the next full run | This table |
| — | (Flake, API 24) `LibraryReaderSmokeTest` failed on its Back key: "Injecting to another application requires INJECT_EVENTS permission" while the sheet's window was still taking focus | A key injected during a window focus change can be refused on old emulators — retry it briefly instead of failing the run | `pressBack()` in `LibraryReaderSmokeTest.kt` |
| — | (Flake, API 24) `ui-tests (24)` went red mid-run with "Test run failed to complete. Expected 124 tests, received 43. System has crashed." after "Can't find service: package" — the emulator's system server died; the test that was running (`LibraryReaderSmokeTest`, once `SettingsScreenTest`) was not at fault; once on API 36 the emulator dropped off adb mid-run ("adb: device offline", `SettingsScreenTest` running, no app crash in logcat) | When the emulator itself crashes or goes offline, wait for it to come back and run the instrumented tests once more; a test that fails on its own is never retried. An emulator that dropped off adb did not return within 5 minutes (run for `bc946ce`, `SettingsScreenTest` running again), so after a minute it is booted again from the same AVD. API 36 then died on 6 of 8 runs, always on screens full of blurred glass (`SettingsScreenTest`'s Customizer and Theme grid tests; "device 'emulator-5554' not found"): a vanished emulator also counts as a crash. `-feature -Vulkan` did not help (run for `b3f6564`: the emulator segfaulted on the same Customizer test twice, and the repeat failed on favourites left by the first run because Gradle could not uninstall the app from the offline emulator): the API 36 emulator now draws with `-gpu lavapipe` (Mesa) instead of the deprecated SwiftShader mode, the repeat uninstalls the app first, and the warning names the host CPU. API 24 stays on SwiftShader: on lavapipe it hung twice with no output until the 30-minute timeout (runs for `770a687` and PR #137) | `tool/connected_tests.sh`, called by `ci.yml` |
| — | (Flake, API 24) `ui-tests (24)` sat in its test step with no output until the job's 30-minute timeout or a cancel (runs for `770a687`, PR #137, PR #152's push run) while the same commit passed elsewhere — the job ended with no test named and no result | A run gets a time limit (20 min, about three times a normal run); when it runs out the run is stopped, the last test the emulator log says started is named, and the run is repeated once; a second hang is red with the name. On the same emulator the repeat hung at the same point, before the first test (run for `81a4b3a`), so the repeat now boots the emulator again first, and the emulator's state at the hang goes to the log. The rule is proven without an emulator by `tool/test_connected_tests.py` (D-119) | `tool/connected_tests.sh`, `ci.yml` |

## 7. Definition of done (per task)

Plan section referenced · code + tests in the same change · CI green ·
PLAN.md checkboxes updated in the same commit · docs that describe
the changed behaviour updated (PLAN / ARCHITECTURE / DESIGN /
HARNESS / DATA as applicable) · no TODO without an issue reference ·
data changes carry validator output in the PR description.
