# Architecture

How Kuki Labu is built, and how it is tested (§8). Why each choice
was made: docs/DECISIONS.md.

## 1. Shape

One Gradle module (`app`), one activity, layered packages — the app
is too small for a multi-module split (D-8). CI's "Layer rules" step
enforces two rules: `domain/` has no `import android.*`, and nothing
under `ui/` touches a Room database or DAO — `HymnRepository` is the
only door to storage.

```
app/src/main/java/com/kukilabu/     source root (applicationId:
  MainActivity.kt                    com.kukilabu.app — D-17)
  KukiLabuApp.kt                     Application; owns the AppContainer
  ui/                                Compose screens + ViewModels
    theme/        library/  reader/  search/  favourites/  settings/
  domain/                            PURE Kotlin — no Android, no I/O
    model/        Normalize.kt  SearchRank.kt  NumberJump.kt
  data/
    HymnRepository.kt                the only door (see §3)
    db/           HymnDb, UserDb, HymnFtsSchema
    pack/         HymnPack models, PackImporter, pack key (D-195)
    prefs/        SettingsStore (DataStore)
  di/AppContainer.kt                 manual DI, constructor injection
app/src/main/cpp/                   libkukipackkey: recombines the
                                     pack key natively (D-196)
```

`AppContainer` builds the databases, the importer and the repository;
screens get the container but call only the repository and the
settings store.

## 2. Data model: Work / Text / Entry

- A **Work** is the hymn as a composition (canonical title, tune,
  meter, scripture, topics, writer/composer as `{name, alsoKnownAs}`
  person objects — D-20).
- A **Text** is one singable version of a work: the lyrics as printed
  (repeat marks included, D-199), with a stable, never-reused ID,
  `<book>-<number>` since data schema 2 (D-198). One JSON file per
  text in `data/books/<book>/songs/`.
- An **Entry** places a text in a book at a printed number
  (`book.json` entries). One text can have entries in several books.
- An **EntryKey** — (bookId, number) — is the identity used by
  navigation, favourites, history, setlists and sync (D-19). The text
  ID names the words, not the place: keyed on it, a text in two books
  opened the wrong one.

Source of truth: the per-song JSON files. `tool/pack_data.py` merges
them into one `hymns-pack.json` (books + entries + deduplicated
texts + the normalization map) — a build artifact, generated per
variant by the Gradle `pack<Variant>Hymns` tasks into
`app/build/generated/hymnpack-plain/<variant>/` and never committed (D-27).
`tool/PackSeal.java` then seals it into `hymns-pack.klp` in
`app/build/generated/hymnpack/<variant>/`, the asset the APK carries
(docs/DATA.md, "Sealed packs").
Release variants always pack settled books only; debug (`.dev`) packs
everything. The Android app is the only front end: the companion PWA
was discontinued (D-37).

## 3. Runtime data flow

```
assets/hymns-pack.klp
  → MainActivity: loadBundledPack() (BundledPack → PackCipher: decrypt,
    check the header, parse; failure → container.importError,
    app opens on existing data, About screen shows the failure)
  → AppContainer.importBundledPackIfChanged()
  → HymnRepository.importIfChanged(pack, storedImportKey)
    (key = contentHash + INDEX_FORMAT, D-28; skipped when unchanged)
  → PackImporter.import(): one Room transaction —
      clear hymns+books, insert books, insert hymns
      (normalizedBody computed here: title + first line + all lines +
       writer/composer names and aliases, normalized)
  → hymns.db (content)          user.db (favourites + collections, history, setlists, own chords)
  → HymnRepository flows/queries → ViewModels (StateFlow) → screens
    (collected with lifecycle-aware Compose adapters)
```

Settings (theme, text step, keep-screen-on, imported data version)
live in DataStore via `SettingsStore`, not in either database.

The content database is a **cache of the pack**: it can be dropped
and rebuilt at any time without losing anything the user made. The
user database is the opposite: content updates never touch it (D-12).

## 4. Databases

**hymns.db** (Room, version 1, BundledSQLiteDriver):
- `books(id PK, title, edition, rightsStatus, hymnCount)`
- `hymns(rowid PK autoincrement, id, bookId, number, title, firstLine,
  writer, normalizedBody, bodyJson)` — one row **per entry**; the text
  `id` is intentionally non-unique (§2). `bodyJson` is the full pack
  song, decoded by the repository when an entry is opened.
- `hymns_fts` — FTS5 **external-content** virtual table over
  `normalizedBody`, `tokenize='trigram'`, created by raw DDL from a
  Room callback (`HymnFtsSchema`, idempotent on every open) with
  insert/update/delete triggers keeping it in sync. Raw DDL because
  Room 2.x has no `@Fts5` (D-16); a Room 3.0 migration
  would revisit this (D-22). Search queries it via `@RawQuery` — Room
  cannot validate a query against a table outside its schema.

**user.db** (Room, version 6, BundledSQLiteDriver):
- `favourites(bookId, number, addedAt)` PK (bookId, number) —
  read in book + number order (the acceptance rule, D-19)
- `history(bookId, number, viewedAt)` PK (bookId, number) —
  read most-recent-first, pruned to 100
- `setlists(id, name, createdAt)` + `setlist_entries(setlistId,
  bookId, number, position)` PK (setlistId, bookId, number) — play
  order is position order; ordering rules live in
  `domain/SetlistOrder`
- `collections(id, name, createdAt, syncId)` + `collection_entries(
  collectionId, bookId, number)` PK (collectionId, bookId, number) —
  groups inside Favourites, without an order of their own. Every hymn
  in a collection is a favourite: `HymnRepository` favourites a hymn
  added to one, un-favouriting takes it out of all of them, and a sync
  or restore favourites any it left without
- `user_chords(bookId, number, chordPro, updatedAt)` PK (bookId,
  number) — the reader's own chords for an entry as one ChordPro
  document (`domain/ChordSheet`: key, then each verse and the chorus
  between start/end markers). Read back only when every line strips
  to the hymn's words, so chords never sit over the wrong syllables
- Migrations keep user data and are tested (§8): 2→3 adds setlists,
  3→4 `user_chords`, 4→5 `setlists.syncId` (the ID a setlist shares
  across phones), 5→6 collections. (1→2, before any release, rebuilt
  the tables.) Schemas are exported to `app/schemas/`.

**Backup file** (`domain/Backup`, `data/UserBackup`): everything the
reader made, as one versioned JSON text (`app: "kuki-labu"`,
`format: 1`, or 2 when it holds collections) — favourites, their
collections, history, setlists with their entries,
`user_chords` and the backed-up settings (`SettingsStore.Keys.backedUp`;
never import state). `HymnRepository.backupRows` / `restoreRows` read
and add the rows in one user-db transaction; `SettingsStore`
`backupValues` / `restoreBackupValues` do the settings. Parsing is
pure and bounded (8 M characters, 20 000 rows, 64 KB per chord sheet)
and drops unusable rows; a file from a newer format is refused, not
half-read. A restore only adds: favourites and history the phone
lacks, setlists it does not already have (same name and hymns), chord
sheets newer than the phone's, and per-hymn auto-scroll times, saved
themes and recent searches the phone has none of. Only the looks and
reading settings, one value each, follow the backup — and only when it
holds settings at all. No account and no network; where the file goes
is the reader's choice.
Settings › Backup (`ui/settings/BackupFiles`) uses the system's
document picker, so the app needs no storage permission.

**Drive sync** (D-141 – D-148). The reader's phones share one file,
`kuki-labu-sync.json`, in their Google Drive app folder: favourites with
their collections, setlists (each with a shared ID), `user_chords` and
per-hymn auto-scroll times — never history or the looks and reading
settings.

| Part | Job |
|---|---|
| `domain/SyncMerge`, `SyncFile` | Three-way merge of the phone's rows, the Drive file and the base (the copy both last agreed on): whatever differs from the base is a change, so removals travel without markers. Bounded and cleaned like a backup file. |
| `data/SyncRows` | Reads the phone's rows and writes a merge's changes in one transaction, refusing if the reader changed something meanwhile. |
| `data/sync/DriveAppFolder` | Drive's REST API over `HttpURLConnection`, app folder only; a fresh token per call; Drive's refusals as typed failures. |
| `data/sync/GoogleDriveAccess`, `SyncSignIn` | Play services' `AuthorizationClient`: pick an account and allow the app folder in one step; a refusal says why (D-188). `SyncAccountStore` (outside Android backup) records the account and whether the next sync merges or replaces after an account switch. |
| `data/sync/DriveSync` | One sync: download unless unchanged, merge with the base (`SyncBaseStore`), write the phone's changes, upload only if Drive did not change meanwhile, save the base. A race starts it over; a deleted cloud copy signs the other phones out. |
| `SyncTriggers`, `DriveSyncWorker` | WorkManager runs a sync at sign-in, Sync now, on leaving the app with changes, on opening after 15 minutes, and daily, with back-off. |
| `ui/settings/AccountCard` | The Sync with Google row and sheet: status, sign in, Merge or Replace, Sync now, Sign out, Delete cloud backup. |

## 5. Search pipeline

1. **Number-jump first**: `domain/NumberJump` parses `[book-code]
   number` / bare numbers; a hit becomes tier 0.
2. **Normalize** (`domain/Normalize`): lowercase, punctuation
   stripped, variant map applied (data-driven, `data/normalization.json`).
3. **FTS candidates**: the normalized query as a quoted phrase against
   `hymns_fts` (trigram substring matching), `ORDER BY rank LIMIT 60`.
   Queries under 3 normalized characters return nothing (trigram
   floor) — number-jump covers that case.
4. **Rank** (`domain/SearchRank`, pure Kotlin): tiers — number,
   title, first line, lyric line, writer/composer metadata — stable within a tier.
   Known debt: no BM25 hand-off
   (`ftsScore` is a placeholder 0.0), no line-start-distance
   tiebreak, phrase matching is strict about word order.
5. **Snippet** (`domain/Snippet`): the first original line with the
   whole query (else with any query word of 3+ letters), and the
   ranges to highlight in it (D-42).

Everything except step 3's SQL is pure Kotlin and unit-tested on the
JVM; the golden-search gate (§8) holds the whole pipeline to ≥ 90% top-3.

## 6. Startup and failure behaviour

The startup import runs once per process in the application scope
(`AppContainer.startStartupImport`) while the activity shows a loading screen
(`StartupState.Importing`). It imports the hymn data when its content
key (contentHash + INDEX_FORMAT, D-28) differs from the stored one; when
the sidecar says nothing changed, the full pack is not even parsed. The
hymn data is the downloaded hymn update (Settings › Hymn updates,
docs/DATA.md) when its dataVersion is greater than the bundled pack's,
else the bundled pack. The import is one transaction; its budget
is < 3 s on an old phone. Failures never crash or brick the app:
a downloaded update that does not open or import is deleted and the
bundled pack imported instead, and a bundled-pack failure is surfaced
on the About screen.

## 7. What is deliberately not here

- No background network except the opt-in Drive sync
  (`data/sync/DriveAppFolder`; D-141, D-144 — the reader's Drive app
  folder on googleapis.com only, and only after the reader signs in).
  Apart from Drive sync, `INTERNET` serves two user-started GitHub
  Releases checks in Settings, both through one HTTPS host allowlist
  (`data/update/GitHubHttps`):
  - the app update (`data/update/AppUpdater`; D-29, D-34 — strict
    asset URLs, SHA-256 from `SHA256SUMS.txt`, package / versionCode /
    signer check, then the system installer; never a silent install),
    the only user of `REQUEST_INSTALL_PACKAGES`;
  - hymn updates (`data/update/HymnDataUpdater`; D-172 — a manifest
    signed with ECDSA P-256 from the public Kuki-Labu-hymns releases,
    and a sealed pack checked for size, SHA-256 and header before it
    is imported; never checked or downloaded on its own).
  A Google Play build would need a flavor without the app updater and
  without the install permission.
- No DI framework, no image loader, no analytics: the dependencies
  are in `gradle/libs.versions.toml`, and additions need a DECISIONS entry.
- No multi-module split. (The discontinued PWA was plain JS over the
  same pack JSON, so there was never a shared KMP module; D-37.)

## 8. Tests and CI

Shared test vectors (D-208) check the Kotlin behaviour used by the separate
iPhone web app. `SharedVectorsTest` compares generated JSON to committed
synthetic vectors; `fixtures/test-vectors/README.md` gives the update command.

A gate is listed here only if tests back it; a green run never counts
for a layer with no tests in it.

| Gate | What it proves | Where |
|---|---|---|
| Unit (JVM) | Pure rules: normalization, number-jump, ranking, snippets, setlists, sync merge, update parsing, contrast of every theme, layout arithmetic | `app/src/test` |
| Instrumented | The real UI and on-device data on API 24 and 36: Library → Reader → Saved, keypad, swipes, sheets and dialogs in all 20 styles at 2× font size, pack import safety, setlist transactions under injected faults, Room migrations | `app/src/androidTest` (CI `ui-tests`) |
| Golden search | Fixed queries → expected top 3, ≥ 90 % to pass | `GoldenSearchTest` (JVM) + `FtsSearchInstrumentedTest` (device) |
| Data validation | Corpus schema and integrity | `tool/validate_data.py` |
| Release rule | Release packs keep settled books only; the pack in a built APK is checked | `tool/test_release_rule.py`, `tool/check_release_pack.py` |
| Pack sealing, hymn updates | Sealed packs refuse any changed byte or wrong key; a published update is only what an app accepts | `tool/test_pack_seal.py`, `tool/test_publish_pack.py`, `tool/verify_published.py`, `HymnDataUpdaterTest` |
| Chord rule | Chords strip back to the exact lyrics | `tool/test_chord_rule.py`, `ChordProTest`, `ReaderChordsTest` |
| Fonts | Every bundled font is subset to Latin and has every character the hymns and UI use | `tool/subset_fonts.py --check` |
| Website | `site/` loads nothing from elsewhere, names the app Kuki Labu, links and policy text intact | `tool/test_site.py` |
| Lint | Android lint errors fail the build | `./gradlew lint` |

**Golden search.** Each corpus has its own set: the real one beside the
private hymns (Kuki-Labu-Data), and `fixtures/test-data/golden-search.tsv`
from `tool/make_fixture.py` for pull requests. A row is a query and its
expected top-3 entry keys. The JVM test builds the corpus as
`PackImporter` does and runs the app's Normalize + SearchRank path;
SQLite's trigram MATCH is emulated as substring containment, so rows
rely on tier order only. The device test runs every query through the
real FTS5 index. Below 90 % the release does not ship: fix ranking or
normalization data, never the expected results.

**Data validation.** `validate_data.py` runs on every pull request
(on `fixtures/`, which must equal what `make_fixture.py` writes) and in
Kuki-Labu-Data's own workflow: manifest shape, duplicate numbers,
entries ↔ files, orphan songs, required fields, person objects,
`proofread`. With `--release`, unsettled books are left out, not
errors, and settled books need proofread ≥ 1. `pack_data.py` validates
before it packs.

**Workflows** (each file's comments hold the details):

| Workflow | When | What |
|---|---|---|
| `ci.yml` | pull requests, push to main | the tool rules above, fonts, `./gradlew lint test assembleDebug`, then `ui-tests` on API 24 and 36 via `tool/connected_tests.sh` (a hung run is named and retried once; a failing test never is) |
| `release.yml` | tag `vX.Y.Z`, owner approval | signed release APK, draft release (docs/RELEASE.md) |
| `test-apk.yml` | push to main, manual | test-signed APK with every real book, pushed to the private Kuki-Labu-Test-Builds repository |
| `screenshot-tour.yml` | manual | `ScreenshotTour` on one emulator at several font scales: every screen, sheet and dialog as PNGs (artifact kept one day — the pictures show hymn texts) |
| `pages.yml` | push to main touching `site/` | `test_site.py`, then GitHub Pages publishes the website |

Locally: `./gradlew lint test assembleDebug`; one emulator:
`./gradlew connectedDebugAndroidTest`, or
`FONT_SCALES="1.0 2.0" bash tool/screenshot_tour.sh`. Commit the Room
schemas under `app/schemas/` whenever a schema version changes.
